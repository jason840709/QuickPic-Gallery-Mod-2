//! Literal dp Reader Host cohort, verified against pinned smali method bodies.
//! No cache/loader algorithm is guessed here: request/display/release are
//! fallible backend effects, so the whole caller can compose in one native event.
#![forbid(unsafe_code)]

pub trait Backend {
    type Object: Copy;
    type Error;
    fn mark(&self) -> usize;
    fn is_null(&self, object: Self::Object) -> bool;
    fn end(
        &mut self,
        mark: usize,
        result: Option<Self::Object>,
    ) -> Result<Self::Object, Self::Error>;
    fn release_local(&mut self, object: Self::Object) -> Result<(), Self::Error>;
    fn folder(&mut self, controller: Self::Object) -> Result<Self::Object, Self::Error>;
    fn current_uri(&mut self, controller: Self::Object) -> Result<Self::Object, Self::Error>;
    fn current_kind(&mut self, controller: Self::Object) -> Result<u16, Self::Error>;
    fn count(&mut self, folder: Self::Object) -> Result<i32, Self::Error>;
    fn index(&mut self, folder: Self::Object) -> Result<i32, Self::Error>;
    fn uri(&mut self, folder: Self::Object, index: i32) -> Result<Self::Object, Self::Error>;
    fn kind(&mut self, folder: Self::Object, index: i32) -> Result<u16, Self::Error>;
    fn put_uri(&mut self, controller: Self::Object, uri: Self::Object) -> Result<(), Self::Error>;
    fn put_kind(&mut self, controller: Self::Object, kind: u16) -> Result<(), Self::Error>;
    fn put_index(&mut self, folder: Self::Object, index: i32) -> Result<(), Self::Error>;
    fn request(
        &mut self,
        uri: Self::Object,
        kind: u16,
        request: i32,
        handler: Self::Object,
    ) -> Result<Self::Object, Self::Error>;
    fn old_frame(&mut self, controller: Self::Object) -> Result<Self::Object, Self::Error>;
    fn release_frame(&mut self, frame: Self::Object) -> Result<(), Self::Error>;
    fn clear_frame(&mut self, controller: Self::Object) -> Result<(), Self::Error>;
    /// Retain the original check-cast to b.h.j at this late source position,
    /// then the actual display(frame,true), including PageIndicator/frame.f().
    fn display_checked(
        &mut self,
        controller: Self::Object,
        frame: Self::Object,
    ) -> Result<(), Self::Error>;
}
type Step<B, T> = Result<T, <B as Backend>::Error>;
fn primitive<B: Backend, T>(b: &mut B, body: impl FnOnce(&mut B) -> Step<B, T>) -> Step<B, T> {
    let m = b.mark();
    let r = body(b);
    b.end(m, None)?;
    r
}
fn object<B: Backend>(
    b: &mut B,
    body: impl FnOnce(&mut B) -> Step<B, B::Object>,
) -> Step<B, B::Object> {
    let m = b.mark();
    match body(b) {
        Ok(value) => b.end(m, Some(value)),
        Err(error) => {
            b.end(m, None)?;
            Err(error)
        }
    }
}
// dp.smali:5103. Folder absence is count0, not an invented single-page list.
pub fn reader_count<B: Backend>(b: &mut B, host: B::Object) -> Step<B, i32> {
    primitive(b, |b| {
        let f = b.folder(host)?;
        if b.is_null(f) { Ok(0) } else { b.count(f) }
    })
}
// dp.smali:5155. No folder means selected index-1.
pub fn reader_index<B: Backend>(b: &mut B, host: B::Object) -> Step<B, i32> {
    primitive(b, |b| {
        let f = b.folder(host)?;
        if b.is_null(f) { Ok(-1) } else { b.index(f) }
    })
}
pub fn reader_uri<B: Backend>(b: &mut B, host: B::Object, index: i32) -> Step<B, B::Object> {
    object(b, |b| {
        if index >= 0 {
            let f = b.folder(host)?;
            if !b.is_null(f) {
                return b.uri(f, index);
            }
        }
        b.current_uri(host)
    })
}
pub fn reader_image<B: Backend>(b: &mut B, host: B::Object, index: i32) -> Step<B, bool> {
    primitive(b, |b| {
        let kind = if index >= 0 {
            let f = b.folder(host)?;
            if !b.is_null(f) {
                b.kind(f, index)?
            } else {
                b.current_kind(host)?
            }
        } else {
            b.current_kind(host)?
        };
        Ok(kind == 0x49)
    })
}
// dp.smali:5172. Preserve o/n reads before even checking the requested index;
// the backend may call the coarse Rust loader directly, never reenter Java ao.
pub fn reader_load<B: Backend>(
    b: &mut B,
    host: B::Object,
    index: i32,
    handler: B::Object,
) -> Step<B, B::Object> {
    object(b, |b| {
        let mut uri = b.current_uri(host)?;
        let mut kind = b.current_kind(host)?;
        if index >= 0 {
            let folder = b.folder(host)?;
            if !b.is_null(folder) {
                let page = b.uri(folder, index)?;
                b.release_local(uri)?;
                uri = page;
                kind = b.kind(folder, index)?;
            }
        }
        b.request(uri, kind, 5, handler)
    })
}
// dp.smali:5051. No rollback: URI/kind/index update before release/display.
pub fn reader_commit<B: Backend>(
    b: &mut B,
    host: B::Object,
    frame: B::Object,
    index: i32,
) -> Step<B, ()> {
    primitive(b, |b| {
        if index >= 0 {
            let folder = b.folder(host)?;
            if !b.is_null(folder) {
                let uri = b.uri(folder, index)?;
                b.put_uri(host, uri)?;
                b.release_local(uri)?;
                let kind = b.kind(folder, index)?;
                b.put_kind(host, kind)?;
                b.put_index(folder, index)?;
            }
        }
        let old = b.old_frame(host)?;
        if !b.is_null(old) {
            b.release_frame(old)?;
            b.clear_frame(host)?;
        }
        b.display_checked(host, frame)
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    #[derive(Default)]
    struct World {
        folder: u32,
        uri: u32,
        kind: u16,
        index: i32,
        old: u32,
        trace: Vec<String>,
        fail: &'static str,
        reenter_release: bool,
        replace_folder: bool,
    }
    impl World {
        fn event(&mut self, s: &str) -> Result<(), &'static str> {
            self.trace.push(s.into());
            if self.fail == s {
                Err(safe_error(s))
            } else {
                Ok(())
            }
        }
    }
    fn safe_error(s: &str) -> &'static str {
        match s {
            "page.kind" => "kind-fault",
            "frame.release" => "release-fault",
            _ => "fault",
        }
    }
    impl Backend for World {
        type Object = u32;
        type Error = &'static str;
        fn mark(&self) -> usize {
            0
        }
        fn is_null(&self, o: u32) -> bool {
            o == 0
        }
        fn end(&mut self, _: usize, r: Option<u32>) -> Result<u32, Self::Error> {
            Ok(r.map(|n| n + 1000).unwrap_or(0))
        }
        fn release_local(&mut self, o: u32) -> Result<(), Self::Error> {
            self.trace.push(format!("local.release{o}"));
            Ok(())
        }
        fn folder(&mut self, _: u32) -> Result<u32, Self::Error> {
            self.event("folder")?;
            Ok(self.folder)
        }
        fn current_uri(&mut self, _: u32) -> Result<u32, Self::Error> {
            self.event("current.uri")?;
            Ok(self.uri)
        }
        fn current_kind(&mut self, _: u32) -> Result<u16, Self::Error> {
            self.event("current.kind")?;
            Ok(self.kind)
        }
        fn count(&mut self, f: u32) -> Result<i32, Self::Error> {
            assert_eq!(f, 10);
            self.event("page.count")?;
            Ok(4)
        }
        fn index(&mut self, f: u32) -> Result<i32, Self::Error> {
            assert_eq!(f, 10);
            self.event("page.index")?;
            Ok(self.index)
        }
        fn uri(&mut self, f: u32, _: i32) -> Result<u32, Self::Error> {
            assert_eq!(f, 10);
            self.event("page.uri")?;
            if self.replace_folder {
                self.folder = 20;
            }
            Ok(100)
        }
        fn kind(&mut self, f: u32, _: i32) -> Result<u16, Self::Error> {
            assert_eq!(f, 10);
            self.event("page.kind")?;
            Ok(0x49)
        }
        fn put_uri(&mut self, _: u32, u: u32) -> Result<(), Self::Error> {
            self.event("put.uri")?;
            self.uri = u;
            Ok(())
        }
        fn put_kind(&mut self, _: u32, k: u16) -> Result<(), Self::Error> {
            self.event("put.kind")?;
            self.kind = k;
            Ok(())
        }
        fn put_index(&mut self, f: u32, n: i32) -> Result<(), Self::Error> {
            assert_eq!(f, 10);
            self.event("put.index")?;
            self.index = n;
            Ok(())
        }
        fn request(&mut self, u: u32, k: u16, r: i32, h: u32) -> Result<u32, Self::Error> {
            assert_eq!((u, k, r, h), (100, 0x49, 5, 77));
            self.event("request5")?;
            Ok(200)
        }
        fn old_frame(&mut self, _: u32) -> Result<u32, Self::Error> {
            self.event("old.frame")?;
            Ok(self.old)
        }
        fn release_frame(&mut self, _: u32) -> Result<(), Self::Error> {
            self.event("frame.release")?;
            if self.reenter_release {
                self.old = 999;
            }
            Ok(())
        }
        fn clear_frame(&mut self, _: u32) -> Result<(), Self::Error> {
            self.event("frame.clear")?;
            self.old = 0;
            Ok(())
        }
        fn display_checked(&mut self, _: u32, f: u32) -> Result<(), Self::Error> {
            assert_eq!(f, 300);
            self.event("display.same")
        }
    }
    #[test]
    fn no_folder_and_negative_uri_keep_original_sentinels() {
        let mut w = World {
            uri: 42,
            kind: 0x49,
            ..World::default()
        };
        assert_eq!(reader_count(&mut w, 1), Ok(0));
        assert_eq!(reader_index(&mut w, 1), Ok(-1));
        w.trace.clear();
        assert_eq!(reader_uri(&mut w, 1, -1), Ok(1042));
        assert_eq!(w.trace, ["current.uri"]);
        assert_eq!(reader_image(&mut w, 1, -1), Ok(true));
    }
    #[test]
    fn load_reads_current_before_branch_and_preserves_uri_last_use() {
        let mut w = World {
            folder: 10,
            uri: 42,
            ..World::default()
        };
        assert_eq!(reader_load(&mut w, 1, 2, 77), Ok(1200));
        assert_eq!(
            w.trace,
            [
                "current.uri",
                "current.kind",
                "folder",
                "page.uri",
                "local.release42",
                "page.kind",
                "request5"
            ]
        );
    }
    #[test]
    fn kind_error_keeps_partial_uri_update_and_does_not_release_old_frame() {
        let mut w = World {
            folder: 10,
            uri: 42,
            kind: 0x56,
            index: 1,
            old: 9,
            fail: "page.kind",
            ..World::default()
        };
        assert_eq!(reader_commit(&mut w, 1, 300, 2), Err("kind-fault"));
        assert_eq!((w.uri, w.kind, w.index, w.old), (100, 0x56, 1, 9));
        assert!(!w.trace.iter().any(|x| x == "frame.release"));
    }
    #[test]
    fn release_error_preserves_selected_metadata_and_skips_clear_display() {
        let mut w = World {
            folder: 10,
            uri: 42,
            index: 1,
            old: 9,
            fail: "frame.release",
            ..World::default()
        };
        assert_eq!(reader_commit(&mut w, 1, 300, 2), Err("release-fault"));
        assert_eq!((w.uri, w.kind, w.index, w.old), (100, 0x49, 2, 9));
        assert!(
            !w.trace
                .iter()
                .any(|x| x == "frame.clear" || x == "display.same")
        );
    }
    #[test]
    fn release_reentry_is_overwritten_by_original_clear_and_folder_capture_is_kept() {
        let mut w = World {
            folder: 10,
            uri: 42,
            index: 1,
            old: 9,
            reenter_release: true,
            replace_folder: true,
            ..World::default()
        };
        assert_eq!(reader_commit(&mut w, 1, 300, 2), Ok(()));
        assert_eq!((w.folder, w.index, w.old), (20, 2, 0));
        assert_eq!(
            &w.trace[w.trace.len() - 3..],
            ["frame.release", "frame.clear", "display.same"]
        );
    }
}
