//! Literal d.equals/hashCode with on-demand effects, not a record snapshot.
//! In particular, a/b are re-read after unequal reference identity as smali does.
#![forbid(unsafe_code)]
use super::writers::{RecordNumber, RecordText};
pub trait Environment {
    type O: Copy;
    type Error;
    fn mark(&self) -> usize;
    fn end(&mut self, mark: usize) -> Result<(), Self::Error>;
    fn release(&mut self, value: Self::O) -> Result<(), Self::Error>;
    fn same_object(&mut self, a: Self::O, b: Self::O) -> Result<bool, Self::Error>;
    fn is_record(&mut self, object: Self::O) -> Result<bool, Self::Error>;
    fn number(&mut self, object: Self::O, field: RecordNumber) -> Result<i32, Self::Error>;
    fn text(&mut self, object: Self::O, field: RecordText) -> Result<Self::O, Self::Error>;
    fn text_equals(&mut self, left: Self::O, right: Self::O) -> Result<bool, Self::Error>;
    fn text_hash(&mut self, text: Self::O) -> Result<i32, Self::Error>;
}
type Step<B, T> = Result<T, <B as Environment>::Error>;
fn scope<B: Environment, T>(b: &mut B, f: impl FnOnce(&mut B) -> Step<B, T>) -> Step<B, T> {
    let mark = b.mark();
    let result = f(b);
    b.end(mark)?;
    result
}
fn same_text<B: Environment>(
    b: &mut B,
    left: B::O,
    right: B::O,
    field: RecordText,
) -> Step<B, bool> {
    let a = b.text(left, field)?;
    let c = b.text(right, field)?;
    let same = b.same_object(a, c)?;
    if same {
        b.release(a)?;
        b.release(c)?;
        return Ok(true);
    }
    // Original v2/v3 are overwritten by the second pair of iget-object before
    // String.equals, including another read of the right slot.
    let a2 = b.text(left, field)?;
    b.release(a)?;
    let c2 = b.text(right, field)?;
    b.release(c)?;
    let result = b.text_equals(a2, c2)?;
    b.release(a2)?;
    b.release(c2)?;
    Ok(result)
}
// d.equals(Object):120. instanceof and D comparison short-circuit null text.
pub fn equals<B: Environment>(b: &mut B, left: B::O, right: B::O) -> Step<B, bool> {
    scope(b, |b| {
        if b.same_object(left, right)? {
            return Ok(true);
        }
        if !b.is_record(right)? {
            return Ok(false);
        }
        let a = b.number(left, RecordNumber::D)?;
        let c = b.number(right, RecordNumber::D)?;
        if a != c {
            return Ok(false);
        }
        if !same_text(b, left, right, RecordText::Parent)? {
            return Ok(false);
        }
        same_text(b, left, right, RecordText::Name)
    })
}
// d.hashCode():186. Call String primitive in-place; read D after both hashes.
pub fn hash_code<B: Environment>(b: &mut B, row: B::O) -> Step<B, i32> {
    scope(b, |b| {
        let a = b.text(row, RecordText::Parent)?;
        let first = b.text_hash(a)?;
        b.release(a)?;
        let c = b.text(row, RecordText::Name)?;
        let second = b.text_hash(c)?;
        b.release(c)?;
        let partial = first.wrapping_add(second);
        let d = b.number(row, RecordNumber::D)?;
        Ok(partial.wrapping_add(d))
    })
}
#[cfg(test)]
mod tests {
    use super::*;
    struct World {
        trace: Vec<String>,
        null_a: bool,
        different_d: bool,
        same_row: bool,
        foreign: bool,
    }
    impl World {
        fn new() -> Self {
            Self {
                trace: vec![],
                null_a: false,
                different_d: false,
                same_row: false,
                foreign: false,
            }
        }
    }
    impl Environment for World {
        type O = u32;
        type Error = &'static str;
        fn mark(&self) -> usize {
            0
        }
        fn end(&mut self, _: usize) -> Result<(), Self::Error> {
            Ok(())
        }
        fn release(&mut self, _: u32) -> Result<(), Self::Error> {
            Ok(())
        }
        fn same_object(&mut self, a: u32, b: u32) -> Result<bool, Self::Error> {
            self.trace.push(format!("same:{a}:{b}"));
            Ok(self.same_row && a == 1 && b == 2)
        }
        fn is_record(&mut self, o: u32) -> Result<bool, Self::Error> {
            self.trace.push(format!("record:{o}"));
            Ok(!self.foreign)
        }
        fn number(&mut self, o: u32, n: RecordNumber) -> Result<i32, Self::Error> {
            self.trace.push(format!("number:{o}:{n:?}"));
            Ok(if self.different_d && o == 2 {
                4
            } else {
                i32::MAX
            })
        }
        fn text(&mut self, o: u32, n: RecordText) -> Result<u32, Self::Error> {
            self.trace.push(format!("text:{o}:{n:?}"));
            Ok(
                if self.null_a && o == 1 && matches!(n, RecordText::Parent) {
                    0
                } else {
                    o + 10
                },
            )
        }
        fn text_equals(&mut self, a: u32, b: u32) -> Result<bool, Self::Error> {
            self.trace.push(format!("equals:{a}:{b}"));
            if a == 0 { Err("NPE") } else { Ok(true) }
        }
        fn text_hash(&mut self, t: u32) -> Result<i32, Self::Error> {
            self.trace.push(format!("hash:{t}"));
            if t == 0 { Err("NPE") } else { Ok(1) }
        }
    }
    #[test]
    fn identity_precedes_instance_and_fields() {
        let mut w = World::new();
        w.same_row = true;
        assert_eq!(equals(&mut w, 1, 2), Ok(true));
        assert_eq!(w.trace, ["same:1:2"]);
    }
    #[test]
    fn foreign_short_circuits_fields() {
        let mut w = World::new();
        w.foreign = true;
        assert_eq!(equals(&mut w, 1, 2), Ok(false));
        assert_eq!(w.trace, ["same:1:2", "record:2"]);
    }
    #[test]
    fn d_precedes_both_text_slots() {
        let mut w = World::new();
        w.different_d = true;
        w.null_a = true;
        assert_eq!(equals(&mut w, 1, 2), Ok(false));
        assert!(!w.trace.iter().any(|s| s.starts_with("text:")));
    }
    #[test]
    fn unequal_string_identity_rereads_both_slots() {
        let mut w = World::new();
        assert_eq!(equals(&mut w, 1, 2), Ok(true));
        assert_eq!(
            &w.trace[4..10],
            [
                "text:1:Parent",
                "text:2:Parent",
                "same:11:12",
                "text:1:Parent",
                "text:2:Parent",
                "equals:11:12"
            ]
        );
    }
    #[test]
    fn null_left_parent_fails_before_name() {
        let mut w = World::new();
        w.null_a = true;
        assert_eq!(equals(&mut w, 1, 2), Err("NPE"));
        assert!(!w.trace.iter().any(|s| s.contains("Name")));
    }
    #[test]
    fn hashes_wrap_and_read_d_last() {
        let mut w = World::new();
        assert_eq!(hash_code(&mut w, 1), Ok(i32::MIN + 1));
        assert_eq!(
            w.trace,
            [
                "text:1:Parent",
                "hash:11",
                "text:1:Name",
                "hash:11",
                "number:1:D"
            ]
        );
    }
}
