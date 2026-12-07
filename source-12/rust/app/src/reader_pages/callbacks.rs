//! Remaining source callback/Collection control, separate from frozen 7-body
//! stage. Exact iterator and metadata constructor effects stay adapter-owned.
#![forbid(unsafe_code)]
pub struct RecordArgs<O> {
    pub parent: O,
    pub name: O,
    pub kind: u16,
    pub value_d: i32,
    pub value_e: i32,
    pub value_f: i64,
}
pub trait Environment {
    type O: Copy;
    type Error;
    fn mark(&self) -> usize;
    fn end(&mut self, mark: usize) -> Result<(), Self::Error>;
    fn release(&mut self, o: Self::O) -> Result<(), Self::Error>;
    fn is_null(&self, o: Self::O) -> bool;
    fn pages(&mut self, folder: Self::O) -> Result<Self::O, Self::Error>;
    fn children(&mut self, folder: Self::O) -> Result<Self::O, Self::Error>;
    fn file_path(&mut self, folder: Self::O) -> Result<Self::O, Self::Error>;
    fn alloc_record(&mut self) -> Result<Self::O, Self::Error>;
    fn init_record(&mut self, row: Self::O, args: RecordArgs<Self::O>) -> Result<(), Self::Error>;
    fn alloc_child(&mut self) -> Result<Self::O, Self::Error>;
    fn init_child(
        &mut self,
        child: Self::O,
        parent: Self::O,
        name: Self::O,
        value: i32,
    ) -> Result<(), Self::Error>;
    fn append(&mut self, list: Self::O, value: Self::O) -> Result<(), Self::Error>;
    fn iterator(&mut self, collection: Self::O) -> Result<Self::O, Self::Error>;
    fn has_next(&mut self, iterator: Self::O) -> Result<bool, Self::Error>;
    fn next(&mut self, iterator: Self::O) -> Result<Self::O, Self::Error>;
    fn is_record(&mut self, value: Self::O) -> Result<bool, Self::Error>;
    fn remove_record_virtual(&mut self, folder: Self::O, row: Self::O) -> Result<(), Self::Error>;
}
type Step<B, T> = Result<T, <B as Environment>::Error>;
fn scope<B: Environment, T>(b: &mut B, body: impl FnOnce(&mut B) -> Step<B, T>) -> Step<B, T> {
    let m = b.mark();
    let r = body(b);
    b.end(m)?;
    r
}
// e.a(C,I,J,String):608. Capture destination list before allocation/path getter.
pub fn add_entry<B: Environment>(
    b: &mut B,
    folder: B::O,
    kind: u16,
    value_d: i32,
    value_f: i64,
    name: B::O,
) -> Step<B, ()> {
    scope(b, |b| {
        if kind != 0x44 {
            let list = b.pages(folder)?;
            let row = b.alloc_record()?;
            let path = b.file_path(folder)?;
            b.init_record(
                row,
                RecordArgs {
                    parent: path,
                    name,
                    kind,
                    value_d,
                    value_e: value_d,
                    value_f,
                },
            )?;
            b.append(list, row)?;
        } else {
            let first = b.children(folder)?;
            let exists = !b.is_null(first);
            b.release(first)?;
            if exists {
                let list = b.children(folder)?;
                let child = b.alloc_child()?;
                // Original child e constructor includes its original string/storage/date
                // effects, including i(-1)->n(); do not prefetch/skip those here.
                b.init_child(child, folder, name, value_d)?;
                b.append(list, child)?;
            }
        }
        Ok(())
    })
}
// e.a(Collection):752. Use original live iterator; never collect() a snapshot.
pub fn remove_collection<B: Environment>(b: &mut B, folder: B::O, collection: B::O) -> Step<B, ()> {
    scope(b, |b| {
        let iterator = b.iterator(collection)?;
        let mut previous = None;
        loop {
            // v0 still holds previous object during invoke hasNext; move-result then
            // overwrites it. Preserve that lifetime even for a callback-capable iterator.
            let more = b.has_next(iterator)?;
            if let Some(row) = previous.take() {
                b.release(row)?;
            }
            if !more {
                break;
            }
            let row = b.next(iterator)?;
            previous = Some(row);
            if b.is_record(row)? {
                b.remove_record_virtual(folder, row)?;
            }
        }
        Ok(())
    })
}
#[cfg(test)]
mod tests {
    use super::*;
    struct World {
        trace: Vec<String>,
        pages: u32,
        children: u32,
        items: Vec<u32>,
        cursor: usize,
        previous_live: bool,
        fail: &'static str,
        reenter_path: bool,
        reenter_child_alloc: bool,
    }
    impl World {
        fn new() -> Self {
            Self {
                trace: vec![],
                pages: 10,
                children: 20,
                items: vec![100, 0, 999, 101],
                cursor: 0,
                previous_live: false,
                fail: "",
                reenter_path: false,
                reenter_child_alloc: false,
            }
        }
        fn event(&mut self, s: &'static str) -> Result<(), &'static str> {
            self.trace.push(s.into());
            if self.fail == s { Err(s) } else { Ok(()) }
        }
    }
    impl Environment for World {
        type O = u32;
        type Error = &'static str;
        fn mark(&self) -> usize {
            0
        }
        fn end(&mut self, _: usize) -> Result<(), Self::Error> {
            self.previous_live = false;
            self.event("end")
        }
        fn release(&mut self, o: u32) -> Result<(), Self::Error> {
            if o == 100 || o == 101 || o == 999 {
                self.previous_live = false;
            }
            self.trace.push(format!("drop:{o}"));
            Ok(())
        }
        fn is_null(&self, o: u32) -> bool {
            o == 0
        }
        fn pages(&mut self, _: u32) -> Result<u32, Self::Error> {
            self.event("pages")?;
            Ok(self.pages)
        }
        fn children(&mut self, _: u32) -> Result<u32, Self::Error> {
            self.event("children")?;
            Ok(self.children)
        }
        fn file_path(&mut self, _: u32) -> Result<u32, Self::Error> {
            self.event("path")?;
            if self.reenter_path {
                self.pages = 11;
            }
            Ok(30)
        }
        fn alloc_record(&mut self) -> Result<u32, Self::Error> {
            self.event("alloc.record")?;
            Ok(100)
        }
        fn init_record(&mut self, _: u32, a: RecordArgs<u32>) -> Result<(), Self::Error> {
            assert_eq!(
                (a.parent, a.name, a.value_d, a.value_e, a.value_f),
                (30, 40, -1, -1, i64::MIN)
            );
            self.trace.push(format!("record.kind:{}", a.kind));
            self.event("init.record")
        }
        fn alloc_child(&mut self) -> Result<u32, Self::Error> {
            self.event("alloc.child")?;
            if self.reenter_child_alloc {
                self.children = 21;
            }
            Ok(200)
        }
        fn init_child(
            &mut self,
            _: u32,
            parent: u32,
            name: u32,
            value: i32,
        ) -> Result<(), Self::Error> {
            assert_eq!((parent, name, value), (1, 40, -1));
            self.event("init.child")
        }
        fn append(&mut self, l: u32, o: u32) -> Result<(), Self::Error> {
            self.trace.push(format!("append:{l}:{o}"));
            self.event("append")
        }
        fn iterator(&mut self, _: u32) -> Result<u32, Self::Error> {
            self.event("iterator")?;
            Ok(50)
        }
        fn has_next(&mut self, _: u32) -> Result<bool, Self::Error> {
            if self.cursor > 0 && self.items[self.cursor - 1] != 0 {
                assert!(
                    self.previous_live,
                    "previous result released before original hasNext point"
                );
            }
            self.event("hasNext")?;
            Ok(self.cursor < self.items.len())
        }
        fn next(&mut self, _: u32) -> Result<u32, Self::Error> {
            self.event("next")?;
            let row = self.items[self.cursor];
            self.cursor += 1;
            self.previous_live = row != 0;
            Ok(row)
        }
        fn is_record(&mut self, o: u32) -> Result<bool, Self::Error> {
            self.trace.push(format!("instanceof:{o}"));
            Ok(o == 100 || o == 101)
        }
        fn remove_record_virtual(&mut self, _: u32, row: u32) -> Result<(), Self::Error> {
            self.trace.push(format!("remove:{row}"));
            self.event("remove.virtual")
        }
    }
    #[test]
    fn row_path_reentry_keeps_captured_list_and_raw_values() {
        let mut w = World::new();
        w.reenter_path = true;
        assert_eq!(add_entry(&mut w, 1, 0xffff, -1, i64::MIN, 40), Ok(()));
        assert_eq!(w.pages, 11);
        assert!(w.trace.iter().any(|s| s == "append:10:100"));
        assert_eq!(
            &w.trace[..4],
            ["pages", "alloc.record", "path", "record.kind:65535"]
        );
    }
    #[test]
    fn allocation_error_precedes_path() {
        let mut w = World::new();
        w.fail = "alloc.record";
        assert_eq!(
            add_entry(&mut w, 1, 0x49, -1, i64::MIN, 40),
            Err("alloc.record")
        );
        assert_eq!(w.trace, ["pages", "alloc.record", "end"]);
    }
    #[test]
    fn absent_children_skips_entire_constructor() {
        let mut w = World::new();
        w.children = 0;
        assert_eq!(add_entry(&mut w, 1, 0x44, -1, 0, 40), Ok(()));
        assert_eq!(w.trace, ["children", "drop:0", "end"]);
    }
    #[test]
    fn child_allocation_reentry_keeps_second_captured_list() {
        let mut w = World::new();
        w.reenter_child_alloc = true;
        assert_eq!(add_entry(&mut w, 1, 0x44, -1, 0, 40), Ok(()));
        assert_eq!(w.children, 21);
        assert!(w.trace.iter().any(|s| s == "append:20:200"));
        assert!(!w.trace.iter().any(|s| s == "path"));
    }
    #[test]
    fn live_iterator_skips_foreign_and_null_and_retains_previous_through_hasnext() {
        let mut w = World::new();
        assert_eq!(remove_collection(&mut w, 1, 10), Ok(()));
        assert_eq!(
            w.trace
                .iter()
                .filter(|s| s.starts_with("remove:"))
                .cloned()
                .collect::<Vec<_>>(),
            ["remove:100", "remove:101"]
        );
    }
    #[test]
    fn iterator_error_is_not_swallowed_or_replaced_with_snapshot() {
        let mut w = World::new();
        w.fail = "next";
        assert_eq!(remove_collection(&mut w, 1, 10), Err("next"));
        assert_eq!(w.trace, ["iterator", "hasNext", "next", "end"]);
    }
}
