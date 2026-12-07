//! Literal final a.e page accessors. Original list reads, File allocation and
//! temporary DTO lifetimes stay at their smali instruction positions.
#![forbid(unsafe_code)]
pub trait Backend {
    type Object: Copy;
    type Error;
    fn mark(&self) -> usize;
    fn end(
        &mut self,
        mark: usize,
        value: Option<Self::Object>,
    ) -> Result<Self::Object, Self::Error>;
    fn release_local(&mut self, object: Self::Object) -> Result<(), Self::Error>;
    fn entries(&mut self, folder: Self::Object) -> Result<Self::Object, Self::Error>;
    fn size(&mut self, entries: Self::Object) -> Result<i32, Self::Error>;
    fn get(&mut self, entries: Self::Object, index: i32) -> Result<Self::Object, Self::Error>;
    fn alloc_file(&mut self) -> Result<Self::Object, Self::Error>;
    fn name_checked(&mut self, record: Self::Object) -> Result<Self::Object, Self::Error>;
    fn kind_checked(&mut self, record: Self::Object) -> Result<u16, Self::Error>;
    fn init_file(
        &mut self,
        file: Self::Object,
        folder: Self::Object,
        name: Self::Object,
    ) -> Result<(), Self::Error>;
    fn uri_for_file(&mut self, file: Self::Object) -> Result<Self::Object, Self::Error>;
    fn empty_uri(&mut self) -> Result<Self::Object, Self::Error>;
}
type Step<B, T> = Result<T, <B as Backend>::Error>;
// a.e.j():1536. No cached length or prebuilt Rust page array.
pub fn count<B: Backend>(b: &mut B, folder: B::Object) -> Step<B, i32> {
    let mark = b.mark();
    let value = (|| {
        let list = b.entries(folder)?;
        b.size(list)
    })();
    b.end(mark, None)?;
    value
}
// a.e.d(I):1175. new-instance File precedes the SECOND i/get/name read.
pub fn uri<B: Backend>(b: &mut B, folder: B::Object, index: i32) -> Step<B, B::Object> {
    let mark = b.mark();
    let value = (|| {
        if index >= 0 {
            let list = b.entries(folder)?;
            let size = b.size(list)?;
            b.release_local(list)?;
            if index < size {
                let file = b.alloc_file()?;
                let list = b.entries(folder)?;
                let record = b.get(list, index)?;
                b.release_local(list)?;
                let name = b.name_checked(record)?;
                b.release_local(record)?;
                b.init_file(file, folder, name)?;
                b.release_local(name)?;
                let uri = b.uri_for_file(file)?;
                b.release_local(file)?;
                return Ok(uri);
            }
        }
        b.empty_uri()
    })();
    match value {
        Ok(uri) => b.end(mark, Some(uri)),
        Err(e) => {
            b.end(mark, None)?;
            Err(e)
        }
    }
}
// a.e.f(I):1302. A second list read/get is required after size() callbacks.
pub fn kind<B: Backend>(b: &mut B, folder: B::Object, index: i32) -> Step<B, u16> {
    let mark = b.mark();
    let value = (|| {
        if index >= 0 {
            let list = b.entries(folder)?;
            let size = b.size(list)?;
            b.release_local(list)?;
            if index < size {
                let list = b.entries(folder)?;
                let record = b.get(list, index)?;
                b.release_local(list)?;
                return b.kind_checked(record);
            }
        }
        Ok(0)
    })();
    b.end(mark, None)?;
    value
}

#[cfg(test)]
mod tests {
    use super::*;
    #[derive(Default)]
    struct World {
        trace: Vec<String>,
        fail: &'static str,
        list: u32,
        swap: bool,
        allocated: usize,
    }
    impl World {
        fn event(&mut self, s: &str) -> Result<(), &'static str> {
            self.trace.push(s.into());
            if self.fail == s { Err("fault") } else { Ok(()) }
        }
    }
    impl Backend for World {
        type Object = u32;
        type Error = &'static str;
        fn mark(&self) -> usize {
            0
        }
        fn end(&mut self, _: usize, v: Option<u32>) -> Result<u32, Self::Error> {
            self.trace
                .push(if v.is_some() { "end.some" } else { "end.none" }.into());
            self.allocated = 0;
            Ok(v.map(|x| x + 1000).unwrap_or(0))
        }
        fn release_local(&mut self, o: u32) -> Result<(), Self::Error> {
            self.trace.push(format!("drop{o}"));
            Ok(())
        }
        fn entries(&mut self, _: u32) -> Result<u32, Self::Error> {
            self.trace.push(format!("entries{}", self.list));
            Ok(self.list)
        }
        fn size(&mut self, _: u32) -> Result<i32, Self::Error> {
            self.event("size")?;
            if self.swap {
                self.list = 10;
            }
            Ok(1)
        }
        fn get(&mut self, l: u32, _: i32) -> Result<u32, Self::Error> {
            self.trace.push(format!("get{l}"));
            self.event("get")?;
            Ok(if l == 10 { 20 } else { 2 })
        }
        fn alloc_file(&mut self) -> Result<u32, Self::Error> {
            self.event("allocate")?;
            self.allocated += 1;
            Ok(4)
        }
        fn name_checked(&mut self, _: u32) -> Result<u32, Self::Error> {
            self.event("name")?;
            Ok(3)
        }
        fn kind_checked(&mut self, r: u32) -> Result<u16, Self::Error> {
            self.event("kind")?;
            Ok(if r == 20 { 0x56 } else { 0x49 })
        }
        fn init_file(&mut self, _: u32, _: u32, _: u32) -> Result<(), Self::Error> {
            self.event("construct")
        }
        fn uri_for_file(&mut self, _: u32) -> Result<u32, Self::Error> {
            self.event("uri")?;
            Ok(5)
        }
        fn empty_uri(&mut self) -> Result<u32, Self::Error> {
            self.event("empty")?;
            Ok(6)
        }
    }
    #[test]
    fn file_allocation_precedes_record_read_and_temporaries_end_at_last_use() {
        let mut w = World {
            list: 1,
            ..World::default()
        };
        assert_eq!(uri(&mut w, 9, 0), Ok(1005));
        assert_eq!(
            w.trace,
            [
                "entries1",
                "size",
                "drop1",
                "allocate",
                "entries1",
                "get1",
                "get",
                "drop1",
                "name",
                "drop2",
                "construct",
                "drop3",
                "uri",
                "drop4",
                "end.some"
            ]
        );
        assert_eq!(w.allocated, 0);
    }
    #[test]
    fn allocation_failure_happens_before_get_and_scope_is_cleaned() {
        let mut w = World {
            list: 1,
            fail: "allocate",
            ..World::default()
        };
        assert_eq!(uri(&mut w, 9, 0), Err("fault"));
        assert_eq!(
            w.trace,
            ["entries1", "size", "drop1", "allocate", "end.none"]
        );
    }
    #[test]
    fn callback_get_failure_cleans_already_allocated_file() {
        let mut w = World {
            list: 1,
            fail: "get",
            ..World::default()
        };
        assert_eq!(uri(&mut w, 9, 0), Err("fault"));
        assert_eq!(w.allocated, 0);
        assert!(w.trace.iter().any(|x| x == "allocate"));
        assert_eq!(w.trace.last().map(String::as_str), Some("end.none"));
        assert!(!w.trace.iter().any(|x| x == "construct"));
    }
    #[test]
    fn invalid_and_negative_paths_have_no_file_or_record_effect() {
        let mut w = World {
            list: 1,
            ..World::default()
        };
        assert_eq!(uri(&mut w, 9, -1), Ok(1006));
        assert_eq!(w.trace, ["empty", "end.some"]);
        w.trace.clear();
        assert_eq!(kind(&mut w, 9, 1), Ok(0));
        assert_eq!(w.trace, ["entries1", "size", "drop1", "end.none"]);
    }
    #[test]
    fn kind_reloads_entries_after_virtual_size_reentry() {
        let mut w = World {
            list: 1,
            swap: true,
            ..World::default()
        };
        assert_eq!(kind(&mut w, 9, 0), Ok(0x56));
        assert_eq!(
            w.trace,
            [
                "entries1",
                "size",
                "drop1",
                "entries10",
                "get10",
                "get",
                "drop10",
                "kind",
                "end.none"
            ]
        );
    }
}
