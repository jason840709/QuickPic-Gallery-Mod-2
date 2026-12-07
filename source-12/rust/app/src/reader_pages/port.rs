//! Literal record/folder writer control. Source effect order is explicit; a
//! storage adapter must preserve original virtual calls and alias/lifetime rules.
//! This staged cohort is not yet wired to the App or an authoritative page Vec.
#![forbid(unsafe_code)]
#[derive(Clone, Copy, Debug)]
pub enum FolderNumber {
    C,
    D,
    E,
    F,
    G,
}
#[derive(Clone, Copy, Debug)]
pub enum RecordText {
    Parent,
    Name,
}
#[derive(Clone, Copy, Debug)]
pub enum RecordNumber {
    D,
    E,
}
pub trait Environment {
    type O: Copy;
    type Error;
    fn mark(&self) -> usize;
    fn end(&mut self, mark: usize) -> Result<(), Self::Error>;
    fn release(&mut self, object: Self::O) -> Result<(), Self::Error>;
    fn null(&self) -> Self::O;
    fn is_null(&self, object: Self::O) -> bool;
    fn folder_number(&mut self, folder: Self::O, field: FolderNumber) -> Result<i32, Self::Error>;
    fn put_folder_number(
        &mut self,
        folder: Self::O,
        field: FolderNumber,
        value: i32,
    ) -> Result<(), Self::Error>;
    fn pages(&mut self, folder: Self::O) -> Result<Self::O, Self::Error>;
    fn children(&mut self, folder: Self::O) -> Result<Self::O, Self::Error>;
    fn put_children(&mut self, folder: Self::O, children: Self::O) -> Result<(), Self::Error>;
    fn size(&mut self, list: Self::O) -> Result<i32, Self::Error>;
    fn clear(&mut self, list: Self::O) -> Result<(), Self::Error>;
    fn remove(&mut self, list: Self::O, index: i32) -> Result<(), Self::Error>;
    fn add(&mut self, list: Self::O, index: i32, row: Self::O) -> Result<(), Self::Error>;
    fn add_all(&mut self, destination: Self::O, source: Self::O) -> Result<(), Self::Error>;
    fn alloc_children(&mut self) -> Result<Self::O, Self::Error>;
    fn init_children(&mut self, destination: Self::O, source: Self::O) -> Result<(), Self::Error>;
    fn selected_record(&mut self, folder: Self::O, index: i32) -> Result<Self::O, Self::Error>;
    fn record_at_checked(&mut self, list: Self::O, index: i32) -> Result<Self::O, Self::Error>;
    fn lookup(&mut self, folder: Self::O, row: Self::O) -> Result<i32, Self::Error>;
    fn copy_record_virtual(
        &mut self,
        destination: Self::O,
        source: Self::O,
    ) -> Result<(), Self::Error>;
    fn record_text(&mut self, row: Self::O, field: RecordText) -> Result<Self::O, Self::Error>;
    fn put_record_text(
        &mut self,
        row: Self::O,
        field: RecordText,
        text: Self::O,
    ) -> Result<(), Self::Error>;
    fn record_kind(&mut self, row: Self::O) -> Result<u16, Self::Error>;
    fn put_record_kind(&mut self, row: Self::O, kind: u16) -> Result<(), Self::Error>;
    fn record_number(&mut self, row: Self::O, field: RecordNumber) -> Result<i32, Self::Error>;
    fn put_record_number(
        &mut self,
        row: Self::O,
        field: RecordNumber,
        value: i32,
    ) -> Result<(), Self::Error>;
    fn put_record_f(&mut self, row: Self::O, value: i64) -> Result<(), Self::Error>;
}
type Step<B, T> = Result<T, <B as Environment>::Error>;
fn scoped<B: Environment, T>(b: &mut B, body: impl FnOnce(&mut B) -> Step<B, T>) -> Step<B, T> {
    let mark = b.mark();
    let result = body(b);
    b.end(mark)?;
    result
}
// d.<init>(String,String,CIIJ):46. Called after original Object.<init>.
pub struct RecordInit<O> {
    pub parent: O,
    pub name: O,
    pub kind: u16,
    pub value_d: i32,
    pub value_e: i32,
    pub value_f: i64,
}
pub fn init_record<B: Environment>(b: &mut B, row: B::O, args: RecordInit<B::O>) -> Step<B, ()> {
    let RecordInit {
        parent,
        name,
        kind,
        value_d,
        value_e,
        value_f,
    } = args;
    b.put_record_text(row, RecordText::Parent, parent)?;
    b.put_record_text(row, RecordText::Name, name)?;
    b.put_record_kind(row, kind)?;
    b.put_record_number(row, RecordNumber::D, value_d)?;
    b.put_record_number(
        row,
        RecordNumber::E,
        if value_e != 0 { value_e } else { value_d },
    )?;
    b.put_record_f(row, value_f)
}
// d.a(d):90. f is deliberately NOT copied. Reads and writes interleave.
pub fn copy_record<B: Environment>(b: &mut B, destination: B::O, source: B::O) -> Step<B, ()> {
    scoped(b, |b| {
        let parent = b.record_text(source, RecordText::Parent)?;
        b.put_record_text(destination, RecordText::Parent, parent)?;
        b.release(parent)?;
        let name = b.record_text(source, RecordText::Name)?;
        b.put_record_text(destination, RecordText::Name, name)?;
        b.release(name)?;
        let kind = b.record_kind(source)?;
        b.put_record_kind(destination, kind)?;
        let value_d = b.record_number(source, RecordNumber::D)?;
        b.put_record_number(destination, RecordNumber::D, value_d)?;
        let value_e = b.record_number(source, RecordNumber::E)?;
        b.put_record_number(destination, RecordNumber::E, value_e)
    })
}
// e.h(I):1462. Keep captured pre-remove size even if remove() reenters/mutates.
pub fn remove_index<B: Environment>(b: &mut B, folder: B::O, index: i32) -> Step<B, bool> {
    scoped(b, |b| {
        let list = b.pages(folder)?;
        let count = b.size(list)?;
        b.release(list)?;
        if index < 0 || index >= count {
            return Ok(false);
        }
        let list = b.pages(folder)?;
        b.remove(list, index)?;
        b.release(list)?;
        let remaining = count.wrapping_sub(1);
        if b.folder_number(folder, FolderNumber::C)? >= remaining {
            b.put_folder_number(folder, FolderNumber::C, remaining.wrapping_sub(1))?;
        } else if b.folder_number(folder, FolderNumber::C)? > index {
            let current = b.folder_number(folder, FolderNumber::C)?;
            b.put_folder_number(folder, FolderNumber::C, current.wrapping_sub(1))?;
        }
        Ok(true)
    })
}
// e.d(d):1218. Unlike h(index), this operation does NOT repair selected index.
pub fn remove_record<B: Environment>(b: &mut B, folder: B::O, row: B::O) -> Step<B, bool> {
    scoped(b, |b| {
        let index = b.lookup(folder, row)?;
        if index < 0 {
            return Ok(false);
        }
        let list = b.pages(folder)?;
        b.remove(list, index)?;
        Ok(true)
    })
}
// e.c(d):1058. Nonnegative search updates the EXISTING record object virtually.
pub fn insert_or_update<B: Environment>(b: &mut B, folder: B::O, row: B::O) -> Step<B, i32> {
    scoped(b, |b| {
        let index = b.lookup(folder, row)?;
        if index >= 0 {
            let list = b.pages(folder)?;
            let existing = b.record_at_checked(list, index)?;
            b.release(list)?;
            b.copy_record_virtual(existing, row)?;
            return Ok(index);
        }
        let insertion = index.wrapping_neg().wrapping_sub(1);
        let list = b.pages(folder)?;
        b.add(list, insertion, row)?;
        Ok(insertion)
    })
}
// e.k():1547. No I/O/metadata reload is inserted, and failure is not rolled back.
pub fn clear_folder<B: Environment>(b: &mut B, folder: B::O) -> Step<B, ()> {
    scoped(b, |b| {
        let list = b.pages(folder)?;
        b.clear(list)?;
        b.release(list)?;
        b.put_children(folder, b.null())?;
        b.put_folder_number(folder, FolderNumber::C, -1)?;
        b.put_folder_number(folder, FolderNumber::E, 0)?;
        b.put_folder_number(folder, FolderNumber::F, -1)
    })
}
// e.a(e,Z):662. Self-merge clears before addAll; old record is retained for lookup.
pub fn merge_folder<B: Environment>(
    b: &mut B,
    destination: B::O,
    source: B::O,
    replace: bool,
) -> Step<B, ()> {
    scoped(b, |b| {
        if b.folder_number(destination, FolderNumber::D)? == 0 {
            let flags = b.folder_number(source, FolderNumber::D)?;
            b.put_folder_number(destination, FolderNumber::D, flags)?;
        }
        for field in [FolderNumber::E, FolderNumber::F, FolderNumber::G] {
            let value = b.folder_number(source, field)?;
            b.put_folder_number(destination, field, value)?;
        }
        if replace {
            let index = b.folder_number(destination, FolderNumber::C)?;
            let old = b.selected_record(destination, index)?;
            let list = b.pages(destination)?;
            b.clear(list)?;
            b.release(list)?;
            let target = b.pages(destination)?;
            let origin = b.pages(source)?;
            b.add_all(target, origin)?;
            b.release(target)?;
            b.release(origin)?;
            let children = b.children(source)?;
            let has_children = !b.is_null(children);
            b.release(children)?;
            if has_children {
                let copy = b.alloc_children()?;
                let children = b.children(source)?;
                b.init_children(copy, children)?;
                b.release(children)?;
                b.put_children(destination, copy)?;
                b.release(copy)?;
            } else {
                b.put_children(destination, b.null())?;
            }
            if !b.is_null(old) {
                let index = b.lookup(destination, old)?;
                b.put_folder_number(destination, FolderNumber::C, index)?;
            }
        } else if b.folder_number(destination, FolderNumber::C)? == -1 {
            let index = b.folder_number(source, FolderNumber::C)?;
            b.put_folder_number(destination, FolderNumber::C, index)?;
        }
        Ok(())
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::collections::HashMap;
    #[derive(Clone, Default)]
    struct Row {
        a: u32,
        b: u32,
        c: u16,
        d: i32,
        e: i32,
        f: i64,
    }
    struct World {
        numbers: [[i32; 5]; 2],
        lists: [Vec<u32>; 2],
        children: [u32; 2],
        child_lists: HashMap<u32, Vec<u32>>,
        rows: HashMap<u32, Row>,
        trace: Vec<String>,
        fail: &'static str,
        remove_extra: bool,
        forced_lookup: Option<i32>,
    }
    impl World {
        fn new() -> Self {
            Self {
                numbers: [[2, 0, 5, 6, 7], [1, 9, 10, 11, 12]],
                lists: [vec![100, 101, 102], vec![101, 103]],
                children: [20, 21],
                child_lists: HashMap::from([(20, vec![1]), (21, vec![2, 3])]),
                rows: HashMap::from([
                    (
                        100,
                        Row {
                            a: 7,
                            b: 8,
                            c: 0x49,
                            d: 9,
                            e: 10,
                            f: 111,
                        },
                    ),
                    (
                        101,
                        Row {
                            a: 70,
                            b: 80,
                            c: 0x56,
                            d: 90,
                            e: 100,
                            f: 999,
                        },
                    ),
                    (102, Row::default()),
                    (103, Row::default()),
                ]),
                trace: Vec::new(),
                fail: "",
                remove_extra: false,
                forced_lookup: None,
            }
        }
        fn event(&mut self, name: &'static str) -> Result<(), &'static str> {
            self.trace.push(name.into());
            if self.fail == name { Err(name) } else { Ok(()) }
        }
        fn folder(f: u32) -> usize {
            (f - 1) as usize
        }
        fn list(l: u32) -> usize {
            (l - 10) as usize
        }
        fn field(f: FolderNumber) -> usize {
            f as usize
        }
    }
    impl Environment for World {
        type O = u32;
        type Error = &'static str;
        fn mark(&self) -> usize {
            0
        }
        fn end(&mut self, _: usize) -> Result<(), Self::Error> {
            self.event("end")
        }
        fn release(&mut self, _: u32) -> Result<(), Self::Error> {
            Ok(())
        }
        fn null(&self) -> u32 {
            0
        }
        fn is_null(&self, o: u32) -> bool {
            o == 0
        }
        fn folder_number(&mut self, f: u32, n: FolderNumber) -> Result<i32, Self::Error> {
            self.trace.push(format!("read:{f}:{n:?}"));
            Ok(self.numbers[Self::folder(f)][Self::field(n)])
        }
        fn put_folder_number(
            &mut self,
            f: u32,
            n: FolderNumber,
            v: i32,
        ) -> Result<(), Self::Error> {
            self.trace.push(format!("write:{f}:{n:?}:{v}"));
            self.numbers[Self::folder(f)][Self::field(n)] = v;
            Ok(())
        }
        fn pages(&mut self, f: u32) -> Result<u32, Self::Error> {
            self.trace.push(format!("pages:{f}"));
            Ok(f + 9)
        }
        fn children(&mut self, f: u32) -> Result<u32, Self::Error> {
            self.trace.push(format!("children:{f}"));
            Ok(self.children[Self::folder(f)])
        }
        fn put_children(&mut self, f: u32, c: u32) -> Result<(), Self::Error> {
            self.trace.push(format!("children.put:{f}:{c}"));
            self.children[Self::folder(f)] = c;
            Ok(())
        }
        fn size(&mut self, l: u32) -> Result<i32, Self::Error> {
            self.event("size")?;
            Ok(self.lists[Self::list(l)].len() as i32)
        }
        fn clear(&mut self, l: u32) -> Result<(), Self::Error> {
            self.lists[Self::list(l)].clear();
            self.event("clear")
        }
        fn remove(&mut self, l: u32, i: i32) -> Result<(), Self::Error> {
            self.lists[Self::list(l)].remove(i as usize);
            if self.remove_extra {
                self.lists[Self::list(l)].truncate(1);
            }
            self.event("remove")
        }
        fn add(&mut self, l: u32, i: i32, r: u32) -> Result<(), Self::Error> {
            self.trace.push(format!("add:{i}"));
            let rows = &mut self.lists[Self::list(l)];
            if i < 0 || i as usize > rows.len() {
                return Err("bounds");
            }
            rows.insert(i as usize, r);
            Ok(())
        }
        fn add_all(&mut self, d: u32, s: u32) -> Result<(), Self::Error> {
            let source = self.lists[Self::list(s)].clone();
            self.lists[Self::list(d)].extend(source);
            self.event("addAll")
        }
        fn alloc_children(&mut self) -> Result<u32, Self::Error> {
            self.event("allocate.children")?;
            self.child_lists.insert(30, Vec::new());
            Ok(30)
        }
        fn init_children(&mut self, d: u32, s: u32) -> Result<(), Self::Error> {
            self.event("init.children")?;
            self.child_lists.insert(d, self.child_lists[&s].clone());
            Ok(())
        }
        fn selected_record(&mut self, f: u32, i: i32) -> Result<u32, Self::Error> {
            self.event("selected")?;
            Ok(if i >= 0 {
                self.lists[Self::folder(f)]
                    .get(i as usize)
                    .copied()
                    .unwrap_or(0)
            } else {
                0
            })
        }
        fn record_at_checked(&mut self, l: u32, i: i32) -> Result<u32, Self::Error> {
            self.event("get.checked")?;
            Ok(self.lists[Self::list(l)][i as usize])
        }
        fn lookup(&mut self, f: u32, r: u32) -> Result<i32, Self::Error> {
            self.event("lookup")?;
            Ok(self.forced_lookup.unwrap_or_else(|| {
                self.lists[Self::folder(f)]
                    .iter()
                    .position(|x| *x == r)
                    .map(|i| i as i32)
                    .unwrap_or(-1)
            }))
        }
        fn copy_record_virtual(&mut self, d: u32, s: u32) -> Result<(), Self::Error> {
            self.event("copy.virtual")?;
            copy_record(self, d, s)
        }
        fn record_text(&mut self, r: u32, f: RecordText) -> Result<u32, Self::Error> {
            let row = &self.rows[&r];
            Ok(match f {
                RecordText::Parent => row.a,
                RecordText::Name => row.b,
            })
        }
        fn put_record_text(&mut self, r: u32, f: RecordText, v: u32) -> Result<(), Self::Error> {
            let row = self.rows.get_mut(&r).unwrap();
            match f {
                RecordText::Parent => row.a = v,
                RecordText::Name => row.b = v,
            };
            Ok(())
        }
        fn record_kind(&mut self, r: u32) -> Result<u16, Self::Error> {
            Ok(self.rows[&r].c)
        }
        fn put_record_kind(&mut self, r: u32, v: u16) -> Result<(), Self::Error> {
            self.rows.get_mut(&r).unwrap().c = v;
            Ok(())
        }
        fn record_number(&mut self, r: u32, f: RecordNumber) -> Result<i32, Self::Error> {
            Ok(match f {
                RecordNumber::D => self.rows[&r].d,
                RecordNumber::E => self.rows[&r].e,
            })
        }
        fn put_record_number(
            &mut self,
            r: u32,
            f: RecordNumber,
            v: i32,
        ) -> Result<(), Self::Error> {
            let row = self.rows.get_mut(&r).unwrap();
            match f {
                RecordNumber::D => row.d = v,
                RecordNumber::E => row.e = v,
            };
            Ok(())
        }
        fn put_record_f(&mut self, r: u32, v: i64) -> Result<(), Self::Error> {
            self.rows.get_mut(&r).unwrap().f = v;
            Ok(())
        }
    }
    #[test]
    fn record_constructor_keeps_signed_values_and_zero_only_fallback() {
        let mut w = World::new();
        init_record(
            &mut w,
            100,
            RecordInit {
                parent: 7,
                name: 8,
                kind: 0xffff,
                value_d: i32::MIN,
                value_e: 0,
                value_f: i64::MIN,
            },
        )
        .unwrap();
        assert_eq!(
            (w.rows[&100].d, w.rows[&100].e, w.rows[&100].f),
            (i32::MIN, i32::MIN, i64::MIN)
        );
        init_record(
            &mut w,
            100,
            RecordInit {
                parent: 7,
                name: 8,
                kind: 0x49,
                value_d: 1,
                value_e: -1,
                value_f: 2,
            },
        )
        .unwrap();
        assert_eq!(w.rows[&100].e, -1);
    }
    #[test]
    fn copy_updates_same_existing_record_and_deliberately_leaves_f() {
        let mut w = World::new();
        copy_record(&mut w, 100, 101).unwrap();
        let r = &w.rows[&100];
        assert_eq!((r.a, r.b, r.c, r.d, r.e, r.f), (70, 80, 0x56, 90, 100, 111));
        assert_eq!(w.lists[0], [100, 101, 102]);
    }
    #[test]
    fn indexed_remove_uses_captured_size_after_reentry() {
        let mut w = World::new();
        w.lists[0] = vec![100, 101, 102, 103, 100, 101];
        w.numbers[0][0] = 5;
        w.remove_extra = true;
        assert_eq!(remove_index(&mut w, 1, 1), Ok(true));
        assert_eq!(w.lists[0].len(), 1);
        assert_eq!(w.numbers[0][0], 4);
    }
    #[test]
    fn record_remove_does_not_repair_index() {
        let mut w = World::new();
        assert_eq!(remove_record(&mut w, 1, 101), Ok(true));
        assert_eq!(w.numbers[0][0], 2);
        assert_eq!(w.lists[0], [100, 102]);
    }
    #[test]
    fn insert_reuses_existing_identity_and_wraps_java_insertion_math() {
        let mut w = World::new();
        w.forced_lookup = Some(0);
        assert_eq!(insert_or_update(&mut w, 1, 101), Ok(0));
        assert_eq!(w.lists[0][0], 100);
        assert_eq!(w.rows[&100].b, 80);
        w.forced_lookup = Some(i32::MIN);
        assert_eq!(insert_or_update(&mut w, 1, 101), Err("bounds"));
        assert!(w.trace.iter().any(|s| s == "add:2147483647"));
    }
    #[test]
    fn failed_clear_keeps_metadata_after_collection_partial_change() {
        let mut w = World::new();
        let old = w.numbers[0];
        w.fail = "clear";
        assert_eq!(clear_folder(&mut w, 1), Err("clear"));
        assert!(w.lists[0].is_empty());
        assert_eq!(w.numbers[0], old);
        assert_eq!(w.children[0], 20);
    }
    #[test]
    fn self_merge_obeys_clear_before_add_all() {
        let mut w = World::new();
        assert_eq!(merge_folder(&mut w, 1, 1, true), Ok(()));
        assert!(w.lists[0].is_empty());
        assert_eq!(w.numbers[0][0], -1);
    }
    #[test]
    fn merge_allocation_failure_keeps_prior_flag_and_page_updates() {
        let mut w = World::new();
        w.fail = "allocate.children";
        assert_eq!(merge_folder(&mut w, 1, 2, true), Err("allocate.children"));
        assert_eq!(w.numbers[0], [2, 9, 10, 11, 12]);
        assert_eq!(w.lists[0], [101, 103]);
        assert_eq!(w.children[0], 20);
        assert!(!w.trace.iter().any(|s| s == "lookup"));
    }
}
