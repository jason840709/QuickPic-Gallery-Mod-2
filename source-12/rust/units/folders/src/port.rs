//! Controlled ASCII port of original x86 fsScanFolders, not an App filesystem adapter.
#![forbid(unsafe_code)]
use serde::{Deserialize, Serialize};
use serde_json::{Value, json};

pub type ScanResult<T> = Result<T, ScanError>;
#[derive(Debug, PartialEq, Eq)]
pub enum ScanError {
    Allocation,
    Unsupported,
    Overflow,
}
#[derive(Debug, PartialEq, Eq)]
pub enum ScanStatus {
    Complete(i32),
    BadHandle,
    BadPath,
    OpenFailed,
    CallbackFailed,
}
impl ScanStatus {
    pub fn raw(&self) -> i32 {
        match self {
            Self::Complete(n) => *n,
            Self::BadHandle => -1,
            Self::BadPath => -2,
            Self::OpenFailed => -3,
            Self::CallbackFailed => -4,
        }
    }
}
#[derive(Default)]
pub struct ScannerState {
    pub cancelled: bool,
}
impl ScannerState {
    /// Original fsCancelScan sets one byte; fsScanFolders never polls that byte.
    pub fn cancel(&mut self, value: bool) {
        self.cancelled = value;
    }
}
#[derive(Clone, Copy, Default)]
pub struct Metadata {
    pub mode: u32,
    pub time: i32,
    pub size: i64,
    pub nsec: u32,
}
pub struct DirEntry {
    name: [u8; 256],
    len: usize,
    pub dtype: u8,
}
impl DirEntry {
    pub fn ascii(name: &[u8], dtype: u8) -> ScanResult<Self> {
        if name.is_empty()
            || name.len() > 255
            || !name.is_ascii()
            || name.contains(&0)
            || name.contains(&b'/')
        {
            return Err(ScanError::Unsupported);
        }
        let mut entry = Self {
            name: [0; 256],
            len: name.len(),
            dtype,
        };
        entry.name[..name.len()].copy_from_slice(name);
        Ok(entry)
    }
    pub fn name(&self) -> &[u8] {
        &self.name[..self.len]
    }
}
/// One open directory and reusable dirent storage. No listFiles or per-entry Java metadata calls.
pub trait FolderIo {
    fn prepare_path(&mut self) -> ScanResult<Option<Vec<u8>>>;
    fn open(&mut self, path: &[u8]) -> ScanResult<bool>;
    fn next(&mut self) -> ScanResult<Option<DirEntry>>;
    fn stat(&mut self, path: &[u8]) -> ScanResult<Option<Metadata>>;
    fn new_name(&mut self, name: &[u8]) -> ScanResult<bool>;
    fn callback(&mut self, name: &[u8], data: Metadata, state: &mut ScannerState)
    -> ScanResult<()>;
    fn pending(&mut self) -> ScanResult<bool>;
    fn clear(&mut self) -> ScanResult<()>;
    fn delete_name(&mut self, name: Option<&[u8]>) -> ScanResult<()>;
    fn close(&mut self) -> ScanResult<()>;
}
fn reserve<T>(v: &mut Vec<T>, n: usize) -> ScanResult<()> {
    v.try_reserve(n).map_err(|_| ScanError::Allocation)
}
fn metadata(
    io: &mut impl FolderIo,
    path: &mut Vec<u8>,
    root: usize,
    name: &[u8],
) -> ScanResult<Option<Metadata>> {
    path.truncate(root);
    reserve(path, name.len())?;
    path.extend_from_slice(name);
    io.stat(path)
}
/// Historical return/status and callback order only; modern cancellation/date extensions are unbound.
impl ScannerState {
    pub fn scan_folders(
        state: Option<&mut ScannerState>,
        flags: i32,
        io: &mut impl FolderIo,
    ) -> ScanResult<ScanStatus> {
        let Some(state) = state else {
            return Ok(ScanStatus::BadHandle);
        };
        let Some(mut path) = io.prepare_path()? else {
            return Ok(ScanStatus::BadPath);
        };
        if path.last() != Some(&b'/') {
            return Err(ScanError::Unsupported);
        }
        if !io.open(&path)? {
            return Ok(ScanStatus::OpenFailed);
        }
        let result = scan_open(state, flags, io, &mut path);
        let cleanup = io.close();
        let status = result?;
        cleanup?;
        Ok(status)
    }
}

fn scan_open(
    state: &mut ScannerState,
    flags: i32,
    io: &mut impl FolderIo,
    path: &mut Vec<u8>,
) -> ScanResult<ScanStatus> {
    let root = path.len();
    let mut count: i32 = 0;
    while let Some(entry) = io.next()? {
        let name = entry.name();
        let mut data = None;
        if entry.dtype == 0 || entry.dtype == 10 {
            data = metadata(io, path, root, name)?;
            if !data.is_some_and(|m| m.mode & 0xf000 == 0x4000) {
                continue;
            }
        } else if entry.dtype != 4 {
            continue;
        }
        if name[0] == b'.' && (flags & 2 == 0 || name == b"." || name == b"..") {
            continue;
        }
        let data = if flags & 0xf0 == 0 {
            Metadata::default()
        } else {
            if data.is_none() {
                data = metadata(io, path, root, name)?;
            }
            data.unwrap_or_default()
        };
        if !io.new_name(name)? {
            io.delete_name(None)?;
            return Ok(ScanStatus::CallbackFailed);
        }
        let delivered = (|| {
            io.callback(name, data, state)?;
            let pending = io.pending()?;
            if pending {
                io.clear()?;
            }
            Ok(pending)
        })();
        let cleanup = io.delete_name(Some(name));
        let pending = delivered?;
        cleanup?;
        if pending {
            return Ok(ScanStatus::CallbackFailed);
        }
        count = count.checked_add(1).ok_or(ScanError::Overflow)?;
    }
    Ok(ScanStatus::Complete(count))
}

// Fixture arrays and JSON allocations are transport-only, never a production directory snapshot.
#[derive(Default, Deserialize)]
#[serde(default, deny_unknown_fields)]
struct Case {
    id: String,
    entries: Option<Vec<Fixture>>,
    flags: i32,
    opendir_failure: bool,
    null_handle: bool,
    path_result: PathResult,
    initial_cancel: Option<bool>,
    callback_throw_at: Option<usize>,
    callback_cancel_at: Option<usize>,
    #[serde(default = "yes")]
    callback_cancel_value: bool,
    #[serde(default = "one")]
    repeat: usize,
}
fn yes() -> bool {
    true
}
fn one() -> usize {
    1
}
#[derive(Default, Deserialize, Serialize, PartialEq, Eq)]
#[serde(rename_all = "lowercase")]
enum PathResult {
    #[default]
    Value,
    Null,
    Throw,
}
#[derive(Deserialize)]
#[serde(deny_unknown_fields)]
struct Fixture {
    name: String,
    dtype: u8,
    stat: Stat,
}
#[derive(Deserialize, Serialize)]
#[serde(deny_unknown_fields)]
struct Stat {
    result: StatResult,
    mode: Mode,
    mtime: i32,
    size: i64,
    nsec: u32,
}
#[derive(Deserialize, Serialize, PartialEq, Eq)]
#[serde(rename_all = "lowercase")]
enum StatResult {
    Ok,
    Fail,
}
#[derive(Deserialize, Serialize)]
#[serde(rename_all = "lowercase")]
enum Mode {
    Dir,
    Reg,
    Other,
}
impl Case {
    fn validate(&self) -> ScanResult<&[Fixture]> {
        let entries = self.entries.as_deref().ok_or(ScanError::Unsupported)?;
        if self.id.is_empty()
            || !self.id.is_ascii()
            || self.id.len() > 80
            || entries.len() > 16
            || !(1..=2).contains(&self.repeat)
        {
            return Err(ScanError::Unsupported);
        }
        for index in [self.callback_throw_at, self.callback_cancel_at]
            .into_iter()
            .flatten()
        {
            if !(1..=16).contains(&index) {
                return Err(ScanError::Unsupported);
            }
        }
        for (index, entry) in entries.iter().enumerate() {
            DirEntry::ascii(entry.name.as_bytes(), entry.dtype)?;
            if ![0, 4, 8, 10].contains(&entry.dtype)
                || entry.stat.nsec >= 1_000_000_000
                || entries[..index].iter().any(|old| old.name == entry.name)
            {
                return Err(ScanError::Unsupported);
            }
        }
        Ok(entries)
    }
}
macro_rules! event {
    ($m:expr, $kind:literal $(, $key:literal: $value:expr)* $(,)?) => {
        $m.log(json!({"event":$kind,"scan":$m.scan,$($key:$value),*}))
    };
}
struct Model<'a> {
    case: &'a Case,
    entries: &'a [Fixture],
    events: Vec<Value>,
    callbacks: Vec<Value>,
    scan: usize,
    pos: usize,
    eof: bool,
    pending: Option<&'static str>,
}
impl Model<'_> {
    fn log(&mut self, event: Value) -> ScanResult<()> {
        reserve(&mut self.events, 1)?;
        self.events.push(event);
        Ok(())
    }
    fn text(bytes: &[u8]) -> ScanResult<&str> {
        std::str::from_utf8(bytes).map_err(|_| ScanError::Unsupported)
    }
}
const ROOT: &str = "/__quickpic_oracle__";
impl FolderIo for Model<'_> {
    fn prepare_path(&mut self) -> ScanResult<Option<Vec<u8>>> {
        event!(self, "getPath", "result": self.case.path_result)?;
        if self.case.path_result != PathResult::Value {
            if self.case.path_result == PathResult::Throw {
                self.pending = Some("SyntheticPathThrowable");
            }
            return Ok(None);
        }
        let mut path = Vec::new();
        reserve(&mut path, ROOT.len() + 1)?;
        path.extend_from_slice(ROOT.as_bytes());
        path.push(b'/');
        event!(self, "delete_local", "value": ROOT)?;
        Ok(Some(path))
    }
    fn open(&mut self, path: &[u8]) -> ScanResult<bool> {
        let opened = !self.case.opendir_failure;
        event!(self, "opendir", "path": Self::text(path)?, "result": opened)?;
        if opened {
            self.pos = 0;
            self.eof = false;
        }
        Ok(opened)
    }
    fn next(&mut self) -> ScanResult<Option<DirEntry>> {
        let Some(entry) = self.entries.get(self.pos) else {
            self.eof = true;
            event!(self, "readdir_eof")?;
            return Ok(None);
        };
        self.pos += 1;
        event!(self, "readdir", "name": entry.name, "dtype": entry.dtype)?;
        Ok(Some(DirEntry::ascii(entry.name.as_bytes(), entry.dtype)?))
    }
    fn stat(&mut self, path: &[u8]) -> ScanResult<Option<Metadata>> {
        let name = Self::text(path)?
            .strip_prefix(ROOT)
            .and_then(|p| p.strip_prefix('/'))
            .ok_or(ScanError::Unsupported)?;
        let entry = self
            .entries
            .iter()
            .find(|e| e.name == name)
            .ok_or(ScanError::Unsupported)?;
        let stat = &entry.stat;
        event!(self, "stat", "path": Self::text(path)?, "result": stat.result, "fixture": stat)?;
        Ok((stat.result == StatResult::Ok).then_some(Metadata {
            mode: match stat.mode {
                Mode::Dir => 0x41ed,
                Mode::Reg => 0x81a4,
                Mode::Other => 0x1180,
            },
            time: stat.mtime,
            size: stat.size,
            nsec: stat.nsec,
        }))
    }
    fn new_name(&mut self, name: &[u8]) -> ScanResult<bool> {
        event!(self, "new_string", "name": Self::text(name)?)?;
        Ok(true)
    }
    fn callback(
        &mut self,
        name: &[u8],
        data: Metadata,
        state: &mut ScannerState,
    ) -> ScanResult<()> {
        reserve(&mut self.callbacks, 1)?;
        self.callbacks
            .push(json!({"kind":"D","time":data.time,"size":data.size,"name":Self::text(name)?}));
        let index = self.callbacks.len();
        event!(self, "callback", "name":Self::text(name)?, "time":data.time,"size":data.size,"index":index)?;
        if Some(index) == self.case.callback_throw_at {
            self.pending = Some("SyntheticCallbackThrowable");
            event!(self, "callback_sets_pending")?;
        }
        if Some(index) == self.case.callback_cancel_at {
            let value = self.case.callback_cancel_value;
            event!(self, "callback_requests_original_cancel", "value":value)?;
            state.cancel(value);
            event!(self, "original_cancel_applied", "value":u8::from(state.cancelled))?;
        }
        Ok(())
    }
    fn pending(&mut self) -> ScanResult<bool> {
        event!(self, "exception_check", "pending":self.pending)?;
        Ok(self.pending.is_some())
    }
    fn clear(&mut self) -> ScanResult<()> {
        event!(self, "exception_clear", "pending":self.pending)?;
        self.pending = None;
        Ok(())
    }
    fn delete_name(&mut self, name: Option<&[u8]>) -> ScanResult<()> {
        event!(self, "delete_local", "value":Self::text(name.unwrap_or_default())?)
    }
    fn close(&mut self) -> ScanResult<()> {
        event!(self, "closedir", "consumed":self.pos,"eof":self.eof)
    }
}
fn evaluate(case: &Case) -> ScanResult<Value> {
    let entries = case.validate()?;
    let mut state = ScannerState {
        cancelled: case.initial_cancel.unwrap_or(false),
    };
    let mut model = Model {
        case,
        entries,
        events: Vec::new(),
        callbacks: Vec::new(),
        scan: 0,
        pos: 0,
        eof: false,
        pending: None,
    };
    let mut scans = Vec::new();
    reserve(&mut scans, case.repeat)?;
    for scan in 1..=case.repeat {
        model.scan = scan;
        model.callbacks.clear();
        model.eof = false;
        let before = u8::from(state.cancelled);
        let handle = if case.null_handle {
            None
        } else {
            Some(&mut state)
        };
        let status = ScannerState::scan_folders(handle, case.flags, &mut model)?;
        scans.push(json!({"native_return":status.raw(),"callbacks":model.callbacks,
            "cancel_before":before,"cancel_after":u8::from(state.cancelled),
            "pending_exception":model.pending,"consumed_entries":model.pos,"eof_requested":model.eof}));
    }
    Ok(json!({"scans":scans,"events":model.events}))
}
/// Test transport only. Provider calls in this crate never touch a real filesystem.
pub fn folders_case(packet: String) -> Result<String, String> {
    let invalid = || "IllegalArgumentException: Invalid folder packet".to_string();
    if packet.len() > 65_536 {
        return Err(invalid());
    }
    let case: Case = serde_json::from_str(&packet).map_err(|_| invalid())?;
    let value = evaluate(&case).map_err(|error| match error {
        ScanError::Allocation => "OutOfMemoryError: Folder allocation failed".to_string(),
        _ => invalid(),
    })?;
    let text = serde_json::to_string(&value).map_err(|_| invalid())?;
    Ok(text.replace('\u{7f}', "\\u007f"))
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn original_76_exact_traces() -> Result<(), String> {
        let data: Value =
            serde_json::from_str(include_str!("../../../evidence/folders-projected-76.json"))
                .map_err(|e| e.to_string())?;
        let rows = data["records"].as_array().ok_or("Missing records")?;
        assert_eq!(rows.len(), 76);
        for row in rows {
            let packet = row["packet"].as_str().ok_or("Missing packet")?;
            assert_eq!(
                folders_case(packet.to_string())?,
                row["expected"].as_str().ok_or("Missing result")?,
                "{}",
                row["id"]
            );
        }
        Ok(())
    }
    #[test]
    fn allocation_capacity_error_is_explicit() {
        assert_eq!(
            reserve::<u8>(&mut Vec::new(), usize::MAX),
            Err(ScanError::Allocation)
        );
    }
    #[test]
    fn invalid_ascii_and_schema_are_rejected() {
        assert!(DirEntry::ascii(b"a/b", 4).is_err());
        assert!(DirEntry::ascii(b"\xff", 4).is_err());
        for packet in ["null", "{}", r#"{"id":"x","entries":[],"repeat":0}"#] {
            assert_eq!(
                folders_case(packet.to_string()),
                Err("IllegalArgumentException: Invalid folder packet".to_string())
            );
        }
    }
    #[test]
    fn statuses_preserve_original_codes() {
        assert_eq!(ScanStatus::BadHandle.raw(), -1);
        assert_eq!(ScanStatus::BadPath.raw(), -2);
        assert_eq!(ScanStatus::OpenFailed.raw(), -3);
        assert_eq!(ScanStatus::CallbackFailed.raw(), -4);
    }
}
