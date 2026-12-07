//! Shared state, fallible allocation and platform contracts. Date decisions live in port.rs.
#![forbid(unsafe_code)]
use std::cell::{Ref, RefCell, RefMut};
use std::collections::{HashMap, HashSet};
use std::hash::Hash;
use std::rc::Rc;
pub type Text = Vec<u16>;
pub type Dates = HashMap<Text, i64>;
pub type Step<T> = Result<T, Failure>;
pub type Handle = usize;
#[derive(Clone, Copy, Default, PartialEq, Eq)]
pub enum IoFlavor {
    #[default]
    Jdk25,
    Android,
}
#[derive(Clone, Copy, PartialEq, Eq)]
pub enum Kind {
    Io,
    Runtime,
    Security,
    Linkage,
    Error,
    Exception,
    OutOfMemory,
}
#[derive(Clone)]
pub struct Failure {
    pub kind: Kind,
    pub class: &'static str,
    pub message: String,
    pub id: Option<String>,
    pub suppressed: Vec<Failure>,
    pub throwable: Option<usize>,
}
impl Failure {
    pub fn oom() -> Self {
        Self {
            kind: Kind::OutOfMemory,
            class: "java.lang.OutOfMemoryError",
            message: String::new(),
            id: None,
            suppressed: Vec::new(),
            throwable: None,
        }
    }
    pub fn io(message: &str) -> Self {
        let mut value = String::new();
        if value.try_reserve_exact(message.len()).is_err() {
            return Self::oom();
        }
        value.push_str(message);
        Self {
            kind: Kind::Io,
            class: "java.io.IOException",
            message: value,
            id: None,
            suppressed: Vec::new(),
            throwable: None,
        }
    }
    pub fn java(kind: Kind, index: usize) -> Self {
        Self {
            kind,
            class: "java.lang.Throwable",
            message: String::new(),
            id: None,
            suppressed: Vec::new(),
            throwable: Some(index),
        }
    }
    pub fn runtime(&self) -> bool {
        matches!(self.kind, Kind::Runtime | Kind::Security)
    }
    pub fn optional_io(&self) -> bool {
        self.kind == Kind::Io || self.runtime()
    }
    pub fn suppress(&mut self, other: Self) -> Step<()> {
        self.suppressed.try_reserve(1).map_err(|_| Self::oom())?;
        self.suppressed.push(other);
        Ok(())
    }
}
pub fn copy_text(value: &[u16]) -> Step<Text> {
    let mut out = Vec::new();
    out.try_reserve_exact(value.len())
        .map_err(|_| Failure::oom())?;
    out.extend(value);
    Ok(out)
}
pub fn utf16(value: &str) -> Step<Text> {
    let mut out = Vec::new();
    out.try_reserve_exact(value.len())
        .map_err(|_| Failure::oom())?;
    out.extend(value.encode_utf16());
    Ok(out)
}
pub fn put<K: Eq + Hash, V>(map: &mut HashMap<K, V>, key: K, value: V) -> Step<()> {
    if let Some(previous) = map.get_mut(&key) {
        *previous = value;
        return Ok(());
    }
    map.try_reserve(1).map_err(|_| Failure::oom())?;
    map.insert(key, value);
    Ok(())
}
pub fn add<K: Eq + Hash>(set: &mut HashSet<K>, key: K) -> Step<()> {
    set.try_reserve(1).map_err(|_| Failure::oom())?;
    set.insert(key);
    Ok(())
}
pub fn try_join(path: &[u16], child: &[u16]) -> Step<Text> {
    let mut out = Vec::new();
    out.try_reserve_exact(
        path.len()
            .checked_add(child.len())
            .and_then(|v| v.checked_add(1))
            .ok_or_else(Failure::oom)?,
    )
    .map_err(|_| Failure::oom())?;
    out.extend(path);
    if out.last() != Some(&47) {
        out.push(47);
    }
    out.extend(child);
    Ok(out)
}
/// Values are immutable after publication, matching the original cached per-directory maps.
pub trait MapRef: Clone {
    fn values(&self) -> &Dates;
}
impl MapRef for Rc<Dates> {
    fn values(&self) -> &Dates {
        self.as_ref()
    }
}
pub struct State<M: MapRef> {
    pub store: Option<Text>,
    pub last_arrival: i64,
    pub created: Dates,
    pub modified: Dates,
    pub directories: HashMap<Text, M>,
    pub baseline: HashSet<Text>,
    pub new_roots: HashSet<Text>,
}
impl<M: MapRef> Default for State<M> {
    fn default() -> Self {
        Self {
            store: None,
            last_arrival: 0,
            created: HashMap::new(),
            modified: HashMap::new(),
            directories: HashMap::new(),
            baseline: HashSet::new(),
            new_roots: HashSet::new(),
        }
    }
}
/// Closures perform state access only, never Java/IO callbacks. Guards must end on return.
pub trait StateStore {
    type Map: MapRef;
    fn read<T>(&self, f: impl FnOnce(&State<Self::Map>) -> T) -> Step<T>;
    fn write<T>(&self, f: impl FnOnce(&mut State<Self::Map>) -> T) -> Step<T>;
    fn map(&self, values: Dates) -> Step<Self::Map>;
}
#[derive(Default)]
pub struct OwnedStore {
    inner: RefCell<State<Rc<Dates>>>,
}
impl OwnedStore {
    pub fn data(&self) -> Ref<'_, State<Rc<Dates>>> {
        self.inner.borrow()
    }
    pub fn data_mut(&self) -> RefMut<'_, State<Rc<Dates>>> {
        self.inner.borrow_mut()
    }
}
impl StateStore for OwnedStore {
    type Map = Rc<Dates>;
    fn read<T>(&self, f: impl FnOnce(&State<Self::Map>) -> T) -> Step<T> {
        Ok(f(&self.inner.borrow()))
    }
    fn write<T>(&self, f: impl FnOnce(&mut State<Self::Map>) -> T) -> Step<T> {
        Ok(f(&mut self.inner.borrow_mut()))
    }
    // Host-only owner. Production supplies its independently checked fallible immutable owner.
    fn map(&self, values: Dates) -> Step<Self::Map> {
        Ok(Rc::new(values))
    }
}
pub trait Environment {
    type File;
    fn io_flavor(&self) -> IoFlavor {
        IoFlavor::Jdk25
    }
    fn files_dir(&mut self, context: usize) -> Step<Option<Self::File>>;
    fn ensure_directory(&mut self, file: &Self::File) -> Step<bool>;
    fn file_path(&mut self, file: &Self::File) -> Step<Text>;
    fn sdk(&mut self) -> Step<i32>;
    fn now(&mut self) -> Step<i64>;
    fn path(&mut self, file: &Self::File) -> Step<Text>;
    fn name(&mut self, file: &Self::File) -> Step<Text>;
    fn parent(&mut self, file: &Self::File) -> Step<Option<Self::File>>;
    fn child(&mut self, file: &Self::File, name: &Text) -> Step<Self::File>;
    fn duplicate_file(&mut self, file: &Self::File) -> Step<Self::File>;
    fn release_file(&mut self, file: Self::File);
    fn entry(&mut self, index: usize) -> Step<Option<Self::File>>;
    fn mtime(&mut self, file: &Self::File) -> Step<i64>;
    fn birth(&mut self, file: &Self::File) -> Step<i64>;
    fn directory(&mut self, file: &Self::File) -> Step<bool>;
    fn new_digest(&mut self) -> Step<Handle>;
    fn digest(&mut self, handle: Handle, path: &Text) -> Step<Vec<u8>>;
    fn release_digest(&mut self, handle: Handle);
    fn cache_file(&mut self, store: &Text, name: &Text) -> Step<Text>;
    fn lock_load(&mut self) -> Step<Handle> {
        Ok(0)
    }
    fn unlock_load(&mut self, _handle: Handle) -> Step<()> {
        Ok(())
    }
    fn open(&mut self, file: &Text) -> Step<Handle>;
    fn read(&mut self, handle: Handle, bytes: &mut [u8]) -> Step<usize>;
    fn available(&mut self, handle: Handle) -> Step<bool>;
    fn close_read(&mut self, handle: Handle) -> Step<()>;
    fn prepare_write(&mut self, file: &Text) -> Step<Handle>;
    fn start(&mut self, handle: Handle) -> Step<()>;
    fn write(&mut self, handle: Handle, bytes: &[u8]) -> Step<()>;
    fn flush(&mut self, handle: Handle) -> Step<()>;
    fn suppress(&mut self, primary: &mut Failure, secondary: Failure) -> Step<()> {
        primary.suppress(secondary)
    }
    fn discard(&mut self, _failure: Failure) {}
    fn finish(&mut self, handle: Handle) -> Step<()>;
    fn fail(&mut self, handle: Handle) -> Step<()>;
}
pub fn under(path: &[u16], roots: &HashSet<Text>) -> bool {
    let mut value = path;
    loop {
        if roots.contains(value) {
            return true;
        }
        if value == [47] {
            return false;
        }
        let Some(i) = value.iter().rposition(|c| *c == 47) else {
            return false;
        };
        value = if i == 0 { &value[..1] } else { &value[..i] };
    }
}
