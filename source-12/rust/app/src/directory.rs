//! Production libc substrate derived from the independently checked directory reader.
//! JNI lives in scanner.rs; d_type is retained, while modern Java classification still stats.
use std::{ffi::CStr, marker::PhantomData, mem::MaybeUninit, ptr::NonNull, rc::Rc};

#[cfg(target_os = "android")]
const NAME_CAP: usize = 256;
#[cfg(target_os = "macos")]
const NAME_CAP: usize = 1024;
#[cfg(not(any(target_os = "android", target_os = "macos")))]
compile_error!("Scanner libc bindings are checked only for Android and macOS");

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub(crate) enum Error {
    Allocation,
    Unsupported,
    Io,
}
pub(crate) type Result<T> = std::result::Result<T, Error>;
fn reserve<T>(value: &mut Vec<T>, extra: usize) -> Result<()> {
    value.try_reserve(extra).map_err(|_| Error::Allocation)
}
fn errno_pointer() -> *mut libc::c_int {
    #[cfg(target_os = "android")]
    // SAFETY: Bionic returns this thread's live errno storage.
    unsafe {
        libc::__errno()
    }
    #[cfg(target_os = "macos")]
    // SAFETY: Darwin returns this thread's live errno storage.
    unsafe {
        libc::__error()
    }
}
fn wide_i64<T: Into<i64>>(value: T) -> i64 {
    value.into()
}
fn wide_u32<T: Into<u32>>(value: T) -> u32 {
    value.into()
}

#[derive(Clone, Copy)]
pub(crate) struct Metadata {
    pub(crate) sec: i64,
    pub(crate) nsec: i64,
    pub(crate) size: i64,
    mode: u32,
}
impl Metadata {
    pub(crate) fn is_directory(self) -> bool {
        self.mode & wide_u32(libc::S_IFMT) == wide_u32(libc::S_IFDIR)
    }
    pub(crate) fn is_file(self) -> bool {
        self.mode & wide_u32(libc::S_IFMT) == wide_u32(libc::S_IFREG)
    }
    pub(crate) fn modified_millis(self) -> i64 {
        crate::dates_scan_time::modified_millis(self.sec,self.nsec)
    }
}

/// A reusable lexical path. Every metadata call is a separate following stat.
pub(crate) struct PathBuffer {
    bytes: Vec<u8>,
    root_len: usize,
}
impl PathBuffer {
    pub(crate) fn new(root: &[u8]) -> Result<Self> {
        if root.is_empty() || root.contains(&0) {
            return Err(Error::Unsupported);
        }
        let mut bytes = Vec::new();
        reserve(
            &mut bytes,
            root.len().checked_add(2).ok_or(Error::Allocation)?,
        )?;
        bytes.extend_from_slice(root);
        bytes.push(0);
        Ok(Self {
            bytes,
            root_len: root.len(),
        })
    }
    fn prepare(&mut self, child: Option<&[u8]>) -> Result<*const libc::c_char> {
        self.bytes.truncate(self.root_len);
        if let Some(child) = child {
            if child.is_empty()
                || child.contains(&0)
                || child.contains(&b'/')
                || child == b"."
                || child == b".."
            {
                return Err(Error::Unsupported);
            }
            reserve(
                &mut self.bytes,
                child.len().checked_add(2).ok_or(Error::Allocation)?,
            )?;
            if self.bytes.last() != Some(&b'/') {
                self.bytes.push(b'/');
            }
            self.bytes.extend_from_slice(child);
        }
        reserve(&mut self.bytes, 1)?;
        self.bytes.push(0);
        Ok(self.bytes.as_ptr().cast())
    }
    fn stat(&mut self, child: Option<&[u8]>) -> Result<Option<Metadata>> {
        let path = self.prepare(child)?;
        let mut value = MaybeUninit::<libc::stat>::uninit();
        // SAFETY: prepare owns a live NUL-terminated path; value is aligned/writable for this ABI.
        if unsafe { libc::stat(path, value.as_mut_ptr()) } != 0 {
            return Ok(None);
        }
        // SAFETY: successful stat initializes its documented fields. No padding is observed.
        let value = unsafe { value.assume_init() };
        Ok(Some(Metadata {
            sec: wide_i64(value.st_mtime),
            nsec: wide_i64(value.st_mtime_nsec),
            size: wide_i64(value.st_size),
            mode: wide_u32(value.st_mode),
        }))
    }
    pub(crate) fn root(&mut self) -> Result<Option<Metadata>> {
        self.stat(None)
    }
    pub(crate) fn child(&mut self, name: &[u8]) -> Result<Option<Metadata>> {
        self.stat(Some(name))
    }
    pub(crate) fn exists(&mut self, name: &[u8]) -> Result<bool> {
        let path = self.prepare(Some(name))?;
        // SAFETY: prepare returns a live NUL-terminated child path. Android File.exists
        // uses access(F_OK), including its SELinux stat-denial workaround.
        Ok(unsafe { libc::access(path, libc::F_OK) } == 0)
    }
    pub(crate) fn list(&mut self) -> Result<Names> {
        let path = self.prepare(None)?;
        // SAFETY: path is the live, terminated root buffer. No mutation occurs during opendir.
        let pointer = unsafe { libc::opendir(path) };
        let pointer = NonNull::new(pointer).ok_or(Error::Io)?;
        let mut reader = Reader {
            pointer: Some(pointer),
            affinity: PhantomData,
        };
        let mut names = Names::default();
        while let Some(entry) = reader.next()? {
            let name = &entry.bytes[..entry.len];
            if name == b"." || name == b".." {
                continue;
            }
            names.push(name, entry.dtype)?;
        }
        reader.close()?;
        Ok(names)
    }
}

#[derive(Clone, Copy)]
struct Span {
    start: usize,
    len: usize,
    #[allow(
        dead_code,
        reason = "Retain raw d_type for the FS contract; current Java semantics require fresh stat instead of trusting it"
    )]
    dtype: u8,
}
#[derive(Default)]
pub(crate) struct Names {
    bytes: Vec<u8>,
    spans: Vec<Span>,
}
impl Names {
    fn push(&mut self, name: &[u8], dtype: u8) -> Result<()> {
        if name.is_empty() || name.contains(&0) || name.contains(&b'/') {
            return Err(Error::Unsupported);
        }
        reserve(&mut self.bytes, name.len())?;
        reserve(&mut self.spans, 1)?;
        if self.spans.len() >= i32::MAX as usize {
            return Err(Error::Allocation);
        }
        self.spans.push(Span {
            start: self.bytes.len(),
            len: name.len(),
            dtype,
        });
        self.bytes.extend_from_slice(name);
        Ok(())
    }
    pub(crate) fn len(&self) -> usize {
        self.spans.len()
    }
    pub(crate) fn get(&self, index: usize) -> &[u8] {
        let span = self.spans[index];
        &self.bytes[span.start..span.start + span.len]
    }
    /// Unsupported is decided before any date transaction or callback can occur.
    pub(crate) fn supported(&self) -> bool {
        self.spans.iter().all(|span| {
            let name = &self.bytes[span.start..span.start + span.len];
            if std::str::from_utf8(name).is_err() {
                return false;
            }
            // Darwin's JNU filename normalization is not the Android UTF8 contract.
            // Preserve those host names through the original Java whole-scan fallback.
            !(cfg!(target_os = "macos") && !name.is_ascii())
        })
    }
}
struct RawEntry {
    bytes: [u8; NAME_CAP],
    len: usize,
    dtype: u8,
}
struct Reader {
    pointer: Option<NonNull<libc::DIR>>,
    affinity: PhantomData<Rc<()>>,
}
impl Reader {
    fn open_no_follow(parent: libc::c_int, name: &CStr) -> Result<Self> {
        // SAFETY: name is a live NUL-terminated path. The returned fd is owned here.
        let fd = unsafe {
            libc::openat(
                parent,
                name.as_ptr(),
                libc::O_RDONLY | libc::O_DIRECTORY | libc::O_NOFOLLOW | libc::O_CLOEXEC,
            )
        };
        if fd < 0 {
            return Err(Error::Io);
        }
        // SAFETY: fd is an open directory. fdopendir takes ownership only on success.
        let pointer = unsafe { libc::fdopendir(fd) };
        let Some(pointer) = NonNull::new(pointer) else {
            // SAFETY: fdopendir failed, so this function still owns the fd.
            unsafe { libc::close(fd) };
            return Err(Error::Io);
        };
        Ok(Self {
            pointer: Some(pointer),
            affinity: PhantomData,
        })
    }

    fn fd(&self) -> Result<libc::c_int> {
        let pointer = self.pointer.ok_or(Error::Io)?;
        // SAFETY: pointer is this reader's owned live directory stream.
        let fd = unsafe { libc::dirfd(pointer.as_ptr()) };
        if fd < 0 { Err(Error::Io) } else { Ok(fd) }
    }

    fn next(&mut self) -> Result<Option<RawEntry>> {
        let pointer = self.pointer.ok_or(Error::Io)?;
        // SAFETY: this invocation owns the live DIR and its thread-local errno. Copy before reuse.
        let raw = unsafe {
            *errno_pointer() = 0;
            libc::readdir(pointer.as_ptr())
        };
        if raw.is_null() {
            // SAFETY: errno_pointer is this calling thread's live storage.
            return if unsafe { *errno_pointer() } == 0 {
                Ok(None)
            } else {
                Err(Error::Io)
            };
        }
        // SAFETY: readdir returned a live aligned header. No next read occurs while borrowed.
        let (length, dtype, name) = unsafe {
            (
                (*raw).d_reclen as usize,
                (*raw).d_type,
                std::ptr::addr_of!((*raw).d_name).cast::<u8>(),
            )
        };
        let room = length
            .checked_sub(std::mem::offset_of!(libc::dirent, d_name))
            .ok_or(Error::Unsupported)?
            .min(NAME_CAP);
        if room == 0 {
            return Err(Error::Unsupported);
        }
        // SAFETY: d_reclen bounds this record and room is capped at d_name's capacity.
        let bytes = unsafe { std::slice::from_raw_parts(name, room) };
        let len = bytes
            .iter()
            .position(|b| *b == 0)
            .ok_or(Error::Unsupported)?;
        if len == 0 || len >= NAME_CAP {
            return Err(Error::Unsupported);
        }
        let mut entry = RawEntry {
            bytes: [0; NAME_CAP],
            len,
            dtype,
        };
        entry.bytes[..len].copy_from_slice(&bytes[..len]);
        Ok(Some(entry))
    }
    fn close(&mut self) -> Result<()> {
        let Some(pointer) = self.pointer.take() else {
            return Ok(());
        };
        // SAFETY: take removes the sole pointer before closing; Drop cannot close it twice.
        if unsafe { libc::closedir(pointer.as_ptr()) } == 0 {
            Ok(())
        } else {
            Err(Error::Io)
        }
    }
}
impl Drop for Reader {
    fn drop(&mut self) {
        let _ = self.close();
    }
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub(crate) enum ProviderTree {
    Confirmed,
    Uncertain,
    Changed,
    Canceled,
}

#[derive(Clone, Copy, PartialEq, Eq)]
struct EntryIdentity {
    device: u64,
    inode: u64,
    kind: u32,
}

impl EntryIdentity {
    fn from_stat(value: libc::stat) -> Self {
        Self {
            device: value.st_dev as u64,
            inode: value.st_ino as u64,
            kind: wide_u32(value.st_mode) & wide_u32(libc::S_IFMT),
        }
    }

    fn directory(self) -> bool {
        self.kind == wide_u32(libc::S_IFDIR)
    }

    fn link(self) -> bool {
        self.kind == wide_u32(libc::S_IFLNK)
    }
}

fn identity(
    fd: libc::c_int,
    name: &CStr,
    flags: libc::c_int,
) -> std::result::Result<EntryIdentity, i32> {
    let mut value = MaybeUninit::<libc::stat>::uninit();
    // SAFETY: fd is a live directory descriptor or AT_FDCWD; name and stat storage are valid.
    let result = unsafe { libc::fstatat(fd, name.as_ptr(), value.as_mut_ptr(), flags) };
    if result != 0 {
        // SAFETY: errno_pointer is the current thread's errno and no other calls intervened.
        return Err(unsafe { *errno_pointer() });
    }
    // SAFETY: successful fstatat filled the documented struct fields.
    Ok(EntryIdentity::from_stat(unsafe { value.assume_init() }))
}

fn open_identity(fd: libc::c_int) -> Result<EntryIdentity> {
    let mut value = MaybeUninit::<libc::stat>::uninit();
    // SAFETY: the caller holds the directory stream and value is writable stat storage.
    if unsafe { libc::fstat(fd, value.as_mut_ptr()) } != 0 {
        return Err(Error::Io);
    }
    // SAFETY: successful fstat filled the documented struct fields.
    Ok(EntryIdentity::from_stat(unsafe { value.assume_init() }))
}

impl RawEntry {
    fn safe_name(&self) -> Result<&CStr> {
        if self.bytes[..self.len].contains(&b'/') {
            return Err(Error::Unsupported);
        }
        CStr::from_bytes_with_nul(&self.bytes[..=self.len]).map_err(|_| Error::Unsupported)
    }
}

struct Inspection {
    reader: Reader,
    identity: EntryIdentity,
    entry: Option<RawEntry>,
}

fn inspect(root: &CStr, mut showing: impl FnMut() -> bool) -> Result<ProviderTree> {
    if !showing() {
        return Ok(ProviderTree::Canceled);
    }
    let identity_at_start = match identity(libc::AT_FDCWD, root, libc::AT_SYMLINK_NOFOLLOW) {
        Ok(value) if value.directory() => value,
        Ok(_) | Err(libc::ENOENT | libc::ENOTDIR) => return Ok(ProviderTree::Changed),
        Err(_) => return Ok(ProviderTree::Uncertain),
    };
    let reader = Reader::open_no_follow(libc::AT_FDCWD, root)?;
    if open_identity(reader.fd()?)? != identity_at_start {
        return Ok(ProviderTree::Changed);
    }
    let mut stack = Vec::new();
    reserve(&mut stack, 1)?;
    stack.push(Inspection {
        reader,
        identity: identity_at_start,
        entry: None,
    });
    let mut entries = 0;
    while let Some(frame) = stack.last_mut() {
        let Some(entry) = frame.reader.next()? else {
            let completed = stack.pop().ok_or(Error::Io)?;
            let (fd, name) = match (stack.last(), completed.entry.as_ref()) {
                (Some(parent), Some(entry)) => (parent.reader.fd()?, entry.safe_name()?),
                (None, None) => (libc::AT_FDCWD, root),
                _ => return Err(Error::Io),
            };
            if !showing() {
                return Ok(ProviderTree::Canceled);
            }
            if identity(fd, name, libc::AT_SYMLINK_NOFOLLOW).ok() != Some(completed.identity) {
                return Ok(ProviderTree::Changed);
            }
            continue;
        };

        let name = entry.safe_name()?;
        if name.to_bytes() == b"." || name.to_bytes() == b".." {
            continue;
        }
        entries = (entries + 1) % 32;
        if entries == 0 && !showing() {
            return Ok(ProviderTree::Canceled);
        }
        let fd = frame.reader.fd()?;
        let before = identity(fd, name, libc::AT_SYMLINK_NOFOLLOW).map_err(|_| Error::Io)?;
        if before.directory() {
            if !showing() {
                return Ok(ProviderTree::Canceled);
            }
            let reader = match Reader::open_no_follow(fd, name) {
                Ok(reader) => reader,
                Err(_) if identity(fd, name, libc::AT_SYMLINK_NOFOLLOW).ok() != Some(before) => {
                    return Ok(ProviderTree::Changed);
                }
                Err(error) => return Err(error),
            };
            if open_identity(reader.fd()?)? != before || before.device != identity_at_start.device {
                return Ok(ProviderTree::Changed);
            }
            reserve(&mut stack, 1)?;
            stack.push(Inspection {
                reader,
                identity: before,
                entry: Some(entry),
            });
        } else if before.link() {
            match identity(fd, name, 0) {
                Ok(target) if !target.directory() => {}
                Err(libc::ENOENT | libc::ENOTDIR) => {} // Broken file link is an unlinkable leaf.
                _ => return Ok(ProviderTree::Uncertain),
            }
        }
    }
    Ok(ProviderTree::Confirmed)
}

/// Read-only check for the platform provider. It does not remove any files.
pub(crate) fn provider_tree(root: &CStr, showing: impl FnMut() -> bool) -> ProviderTree {
    inspect(root, showing).unwrap_or(ProviderTree::Uncertain)
}

/// No-follow directory-fd traversal for the clean app's authorized direct root.
/// Matching the actual readdir bytes matters on emulated shared storage and FAT,
/// which can resolve an incorrect case as an alias even when lstat succeeds.
#[cfg(feature = "clean-app")]
pub(crate) fn delete_under(root: &CStr, parts: &[&CStr], tree: bool) -> Result<()> {
    fn same(fd: libc::c_int, name: &CStr, expected: EntryIdentity) -> Result<()> {
        if identity(fd, name, libc::AT_SYMLINK_NOFOLLOW).ok() != Some(expected) {
            return Err(Error::Io);
        }
        Ok(())
    }
    fn unlink(fd: libc::c_int, name: &CStr, expected: EntryIdentity, directory: bool) -> Result<()> {
        same(fd, name, expected)?;
        let flags = if directory { libc::AT_REMOVEDIR } else { 0 };
        // SAFETY: the live fd anchors the single, validated, NUL-terminated child name.
        if unsafe { libc::unlinkat(fd, name.as_ptr(), flags) } != 0 {
            return Err(Error::Io);
        }
        if !matches!(identity(fd, name, libc::AT_SYMLINK_NOFOLLOW), Err(libc::ENOENT)) {
            return Err(Error::Io);
        }
        Ok(())
    }
    fn named(reader: &mut Reader, wanted: &CStr) -> Result<()> {
        while let Some(raw) = reader.next()? {
            if raw.safe_name()? == wanted {
                return Ok(());
            }
        }
        Err(Error::Io)
    }
    let (leaf, ancestors) = parts.split_last().ok_or(Error::Io)?;
    let mut parent = Reader::open_no_follow(libc::AT_FDCWD, root)?;
    let device = open_identity(parent.fd()?)?.device;
    for &name in ancestors {
        named(&mut parent, name)?;
        let fd = parent.fd()?;
        let next = Reader::open_no_follow(fd, name)?;
        let actual = open_identity(next.fd()?)?;
        same(fd, name, actual)?;
        if actual.device != device {
            return Err(Error::Io);
        }
        parent = next;
    }
    named(&mut parent, leaf)?;
    let fd = parent.fd()?;
    let selected = identity(fd, leaf, libc::AT_SYMLINK_NOFOLLOW).map_err(|_| Error::Io)?;
    if selected.device != device {
        return Err(Error::Io);
    }
    if !tree {
        if selected.kind != wide_u32(libc::S_IFREG) {
            return Err(Error::Io);
        }
        return unlink(fd, leaf, selected, false);
    }
    if !selected.directory() {
        return Err(Error::Io);
    }
    let handle = Reader::open_no_follow(fd, leaf)?;
    if open_identity(handle.fd()?)? != selected {
        return Err(Error::Io);
    }
    let mut stack = vec![Inspection { reader: handle, identity: selected, entry: None }];
    while let Some(frame) = stack.last_mut() {
        let Some(entry) = frame.reader.next()? else {
            let completed = stack.pop().ok_or(Error::Io)?;
            let (parent_fd, name) = match (stack.last(), completed.entry.as_ref()) {
                (Some(p), Some(entry)) => (p.reader.fd()?, entry.safe_name()?),
                (None, None) => (fd, *leaf),
                _ => return Err(Error::Io),
            };
            unlink(parent_fd, name, completed.identity, true)?;
            continue;
        };
        let name = entry.safe_name()?;
        if name == c"." || name == c".." {
            continue;
        }
        let before_fd = frame.reader.fd()?;
        let before = identity(before_fd, name, libc::AT_SYMLINK_NOFOLLOW).map_err(|_| Error::Io)?;
        if before.device != device {
            return Err(Error::Io);
        }
        if before.directory() {
            let reader = Reader::open_no_follow(before_fd, name)?;
            if open_identity(reader.fd()?)? != before {
                return Err(Error::Io);
            }
            reserve(&mut stack, 1)?;
            stack.push(Inspection { reader, identity: before, entry: Some(entry) });
        } else {
            unlink(before_fd, name, before, false)?;
        }
    }
    Ok(())
}

pub(crate) fn encode_path(units: &[u16], output: &mut Vec<u8>) -> Result<()> {
    output.clear();
    reserve(output, units.len().checked_mul(3).ok_or(Error::Allocation)?)?;
    for scalar in char::decode_utf16(units.iter().copied()) {
        let scalar = scalar.map_err(|_| Error::Unsupported)?;
        if scalar == '\0' {
            return Err(Error::Unsupported);
        }
        let mut bytes = [0; 4];
        output.extend_from_slice(scalar.encode_utf8(&mut bytes).as_bytes());
    }
    Ok(())
}
pub(crate) fn utf16(name: &[u8], output: &mut Vec<u16>) -> Result<()> {
    output.clear();
    let value = std::str::from_utf8(name).map_err(|_| Error::Unsupported)?;
    reserve(output, name.len())?;
    output.extend(value.encode_utf16());
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn raw_codec_preserves_non_bmp_and_rejects_unsupported() -> Result<()> {
        let mut text = Vec::new();
        let mut raw = Vec::new();
        utf16("頁📘.JPG".as_bytes(), &mut text)?;
        encode_path(&text, &mut raw)?;
        assert_eq!(raw, "頁📘.JPG".as_bytes());
        assert_eq!(encode_path(&[0xd800], &mut raw), Err(Error::Unsupported));
        assert_eq!(utf16(b"bad\xff", &mut text), Err(Error::Unsupported));
        Ok(())
    }
    #[test]
    fn allocation_failure_is_explicit() {
        assert_eq!(
            reserve::<u8>(&mut Vec::new(), usize::MAX),
            Err(Error::Allocation)
        );
    }
}
