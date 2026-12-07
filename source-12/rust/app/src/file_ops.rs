//! Local file operations use descriptor-relative traversal, not a canonicalize/delete race.
use jni::{
    JNIEnv,
    objects::{JClass, JString},
    sys::{jboolean, jint, jlong, jstring},
};
use std::{
    ffi::{CStr, CString, OsStr},
    fs::File,
    io::{self, Result},
    os::{
        fd::{AsRawFd, FromRawFd, OwnedFd, RawFd},
        unix::{ffi::OsStrExt, fs::MetadataExt},
    },
    path::Path,
};

pub fn clean(value: &str) -> Option<String> {
    let mut path = String::new();
    for part in value.split('/').filter(|s| !s.is_empty()) {
        if matches!(part, "." | "..") || part.contains('\0') {
            return None;
        }
        if !path.is_empty() {
            path.push('/');
        }
        path.push_str(part);
    }
    Some(path)
}
pub fn within(path: &str, parent: &str) -> bool {
    parent.is_empty()
        || path == parent
        || path
            .strip_prefix(parent)
            .is_some_and(|suffix| suffix.starts_with('/'))
}
fn volume_ok(volume: &str) -> bool {
    !volume.is_empty()
        && volume.as_bytes()[0].is_ascii_alphanumeric()
        && volume
            .bytes()
            .all(|c| c.is_ascii_alphanumeric() || matches!(c, b'_' | b'-'))
        && !matches!(
            volume,
            "emulated"
                | "self"
                | "media_rw"
                | "runtime"
                | "user"
                | "expand"
                | "appfuse"
                | "pass_through"
        )
}
fn locate(path: &str, primary: &str) -> Option<(String, String)> {
    if !path.starts_with('/') || !primary.starts_with('/') {
        return None;
    }
    let path = clean(path)?;
    let primary = clean(primary)?;
    if !primary.is_empty() && within(&path, &primary) {
        return Some((
            "primary".into(),
            path[primary.len()..].trim_start_matches('/').into(),
        ));
    }
    for prefix in ["storage/", "mnt/media_rw/", "mnt/"] {
        if let Some(tail) = path.strip_prefix(prefix) {
            let (vol, relative) = tail.split_once('/').unwrap_or((tail, ""));
            return volume_ok(vol).then(|| (vol.into(), relative.into()));
        }
    }
    None
}
pub fn document_id(
    path: &str,
    primary: &str,
    trees: &[&str],
    allow_tree_itself: bool,
) -> Option<(usize, String)> {
    let (volume, relative) = locate(path, primary)?;
    if relative.is_empty() && !allow_tree_itself {
        return None;
    }
    let mut best = None;
    for (i, tree) in trees.iter().enumerate() {
        let Some((v, parent)) = tree.split_once(':') else {
            continue;
        };
        let Some(parent) = clean(parent) else {
            continue;
        };
        if !v.eq_ignore_ascii_case(&volume)
            || !within(&relative, &parent)
            || (!allow_tree_itself && relative == parent)
            || best
                .as_ref()
                .is_some_and(|(len, _, _)| *len >= parent.len())
        {
            continue;
        }
        best = Some((parent.len(), i, format!("{v}:{relative}")));
    }
    best.map(|(_, i, id)| (i, id))
}

fn err(code: i32) -> io::Error {
    io::Error::from_raw_os_error(code)
}
fn guard_path(path: &OsStr) -> Result<Vec<CString>> {
    let bytes = path.as_bytes();
    if !bytes.starts_with(b"/") {
        return Err(err(libc::EINVAL));
    }
    let parts: Vec<CString> = bytes
        .split(|&c| c == b'/')
        .filter(|s| !s.is_empty())
        .map(|s| {
            if matches!(s, b"." | b"..") {
                return Err(err(libc::EINVAL));
            }
            CString::new(s).map_err(|_| err(libc::EINVAL))
        })
        .collect::<Result<_>>()?;
    if parts.is_empty() || parts.len() > 128 {
        return Err(err(libc::EINVAL));
    }
    Ok(parts)
}
fn open(parent: RawFd, name: &CStr, flags: i32, mode: libc::mode_t) -> Result<OwnedFd> {
    // SAFETY: the name is NUL terminated. The returned fd is exclusively owned.
    let raw = unsafe {
        libc::openat(
            parent,
            name.as_ptr(),
            flags | libc::O_CLOEXEC | libc::O_NOFOLLOW,
            mode as libc::c_uint,
        )
    };
    if raw < 0 {
        return Err(io::Error::last_os_error());
    }
    // SAFETY: successful openat creates a new descriptor, consumed only here.
    Ok(unsafe { OwnedFd::from_raw_fd(raw) })
}
fn parent(path: &Path) -> Result<(OwnedFd, CString)> {
    let mut parts = guard_path(path.as_os_str())?;
    let leaf = parts.pop().ok_or_else(|| err(libc::EINVAL))?;
    // Search-only handles avoid requiring directory listing permission on
    // every Android ancestor. On API 29 the app may traverse "/" but SELinux
    // denies opening it O_RDONLY. O_DIRECTORY|O_NOFOLLOW still rejects links.
    #[cfg(any(target_os = "android", target_os = "linux"))]
    const WALK: i32 = libc::O_PATH | libc::O_DIRECTORY;
    #[cfg(target_os = "macos")]
    const WALK: i32 = libc::O_RDONLY | libc::O_DIRECTORY;
    let mut dir = open(libc::AT_FDCWD, c"/", WALK, 0)?;
    for p in parts {
        dir = open(dir.as_raw_fd(), &p, WALK, 0)?;
    }
    Ok((dir, leaf))
}
fn unlink(fd: RawFd, name: &CStr, dir: bool) -> Result<()> {
    // SAFETY: name is valid and fd was supplied by a live owner. unlinkat does not follow leaf links.
    if unsafe { libc::unlinkat(fd, name.as_ptr(), if dir { libc::AT_REMOVEDIR } else { 0 }) } == 0 {
        Ok(())
    } else {
        Err(io::Error::last_os_error())
    }
}
fn stat(fd: RawFd, name: &CStr) -> Result<libc::stat> {
    let mut out = std::mem::MaybeUninit::uninit();
    // SAFETY: name is NUL terminated and out points to writable stat storage.
    if unsafe {
        libc::fstatat(
            fd,
            name.as_ptr(),
            out.as_mut_ptr(),
            libc::AT_SYMLINK_NOFOLLOW,
        )
    } != 0
    {
        return Err(io::Error::last_os_error());
    }
    // SAFETY: fstatat initialized out on success.
    Ok(unsafe { out.assume_init() })
}
type Dev = u64;
pub struct Deleted {
    pub entries: u32,
    pub directory: bool,
}
struct Dir(*mut libc::DIR);
impl Dir {
    fn new(fd: &OwnedFd) -> Result<Self> {
        // SAFETY: fd is open and fcntl makes a distinct close-on-exec descriptor.
        let raw = unsafe { libc::fcntl(fd.as_raw_fd(), libc::F_DUPFD_CLOEXEC, 0) };
        if raw < 0 {
            return Err(io::Error::last_os_error());
        }
        // SAFETY: ownership of the new descriptor transfers on success.
        let dir = unsafe { libc::fdopendir(raw) };
        if dir.is_null() {
            let e = io::Error::last_os_error();
            // SAFETY: failed fdopendir did not take ownership.
            unsafe { libc::close(raw) };
            Err(e)
        } else {
            Ok(Self(dir))
        }
    }
    fn next(&mut self) -> Result<Option<&CStr>> {
        #[cfg(any(target_os = "android", target_os = "linux"))]
        fn errno() -> *mut libc::c_int {
            #[cfg(target_os = "android")]
            // SAFETY: Bionic returns this thread's errno storage.
            unsafe {
                libc::__errno()
            }
            #[cfg(target_os = "linux")]
            // SAFETY: libc returns this thread's errno storage.
            unsafe {
                libc::__errno_location()
            }
        }
        #[cfg(target_os = "macos")]
        fn errno() -> *mut libc::c_int {
            // SAFETY: Darwin returns this thread's errno storage.
            unsafe { libc::__error() }
        }
        // SAFETY: DIR is live exclusively, errno belongs to this thread.
        unsafe {
            *errno() = 0;
        }
        // SAFETY: DIR was created by fdopendir and is exclusively accessed here.
        let entry = unsafe { libc::readdir(self.0) };
        if entry.is_null() {
            // SAFETY: errno is this thread's live storage.
            let n = unsafe { *errno() };
            return if n == 0 { Ok(None) } else { Err(err(n)) };
        }
        // SAFETY: POSIX d_name is NUL terminated and borrowed until next readdir.
        Ok(Some(unsafe { CStr::from_ptr((*entry).d_name.as_ptr()) }))
    }
}
impl Drop for Dir {
    fn drop(&mut self) {
        // SAFETY: this Dir owns the stream and closes it once.
        unsafe {
            libc::closedir(self.0);
        }
    }
}
fn remove_child(
    fd: RawFd,
    name: &CStr,
    recursive: bool,
    device: Option<Dev>,
    depth: usize,
) -> Result<Deleted> {
    let mut n = 1u32;
    // Most entries are files. Avoid a stat for those, including leaf symlinks.
    match unlink(fd, name, false) {
        Ok(()) => {
            return Ok(Deleted {
                entries: n,
                directory: false,
            });
        }
        Err(e) if recursive && matches!(e.raw_os_error(), Some(libc::EISDIR | libc::EPERM)) => (),
        Err(e) => return Err(e),
    }
    if depth >= 128 {
        return Err(err(libc::ELOOP));
    }
    let directory = open(fd, name, libc::O_RDONLY | libc::O_DIRECTORY, 0)?;
    let initial = stat(fd, name)?;
    let reopened = File::from(directory.try_clone()?).metadata()?;
    if (initial.st_mode as u32 & libc::S_IFMT as u32) != libc::S_IFDIR as u32
        || initial.st_ino as u64 != reopened.ino()
        || initial.st_dev as u64 != reopened.dev()
        || device.is_some_and(|d| d != initial.st_dev as u64)
    {
        return Err(err(libc::EXDEV));
    }
    let mut stream = Dir::new(&directory)?;
    while let Some(entry) = stream.next()? {
        if matches!(entry.to_bytes(), b"." | b"..") {
            continue;
        }
        match remove_child(
            directory.as_raw_fd(),
            entry,
            true,
            Some(initial.st_dev as u64),
            depth + 1,
        ) {
            Ok(deleted) => n = n.saturating_add(deleted.entries),
            Err(e) if e.raw_os_error() == Some(libc::ENOENT) => (),
            Err(e) => return Err(e),
        }
    }
    let now = stat(fd, name)?;
    if (initial.st_dev, initial.st_ino) != (now.st_dev, now.st_ino) {
        return Err(err(libc::EAGAIN));
    }
    unlink(fd, name, true)?;
    Ok(Deleted {
        entries: n,
        directory: true,
    })
}
pub fn remove(path: &Path, recursive: bool) -> Result<Deleted> {
    if !recursive {
        // File.delete() is libc remove(): unlink a file/link or remove an empty directory.
        // It does not reopen every ancestor from the filesystem root.
        let name=CString::new(path.as_os_str().as_bytes()).map_err(|_|err(libc::EINVAL))?;
        // SAFETY: name is NUL terminated and lives through remove().
        if unsafe {libc::remove(name.as_ptr())} == 0 {return Ok(Deleted {entries:1,directory:false})}
        return Err(io::Error::last_os_error());
    }
    let (dir, name) = parent(path)?;
    remove_child(dir.as_raw_fd(), &name, recursive, None, 0)
}
fn rename_noreplace(src: RawFd, s: &CStr, dst: RawFd, t: &CStr) -> Result<()> {
    #[cfg(any(target_os = "linux", target_os = "android"))]
    // SAFETY: arguments are live directory descriptors and NUL-terminated file names.
    let result =
        unsafe { libc::syscall(libc::SYS_renameat2, src, s.as_ptr(), dst, t.as_ptr(), 1u32) }
            as i32;
    #[cfg(target_os = "macos")]
    // SAFETY: arguments are live directory descriptors and NUL-terminated file names.
    let result = unsafe { libc::renameatx_np(src, s.as_ptr(), dst, t.as_ptr(), libc::RENAME_EXCL) };
    if result == 0 {
        Ok(())
    } else {
        Err(io::Error::last_os_error())
    }
}
pub fn transfer(from: &Path, to: &Path, moving: bool) -> Result<()> {
    if moving {
        let source=CString::new(from.as_os_str().as_bytes()).map_err(|_|err(libc::EINVAL))?;
        let target=CString::new(to.as_os_str().as_bytes()).map_err(|_|err(libc::EINVAL))?;
        // SAFETY: both C paths are NUL terminated and live through rename().
        return if unsafe {libc::rename(source.as_ptr(),target.as_ptr())}==0 {Ok(())} else {Err(io::Error::last_os_error())};
    }
    let (src, s) = parent(from)?;
    let (dst, t) = parent(to)?;
    let a = src.as_raw_fd();
    let b = dst.as_raw_fd();
    let original = stat(a, &s)?;
    const REGULAR: u32 = libc::S_IFREG as u32;
    const DIRECTORY: u32 = libc::S_IFDIR as u32;
    let kind = original.st_mode as u32 & libc::S_IFMT as u32;
    if !matches!(kind, REGULAR | DIRECTORY) {
        return Err(err(libc::EINVAL));
    }
    if moving {
        match rename_noreplace(a, &s, b, &t) {
            Ok(()) => return Ok(()),
            Err(e)
                if matches!(
                    e.raw_os_error(),
                    Some(libc::EXDEV | libc::ENOSYS | libc::EINVAL | libc::EOPNOTSUPP)
                ) =>
            {
                ()
            }
            Err(e) => return Err(e),
        }
    }
    if kind != REGULAR {
        return Err(err(libc::EISDIR));
    }
    let mut input = File::from(open(a, &s, libc::O_RDONLY | libc::O_NONBLOCK, 0)?);
    let check = input.metadata()?;
    if !check.is_file()
        || check.ino() != original.st_ino as u64
        || check.dev() != original.st_dev as u64
    {
        return Err(err(libc::EAGAIN));
    }
    let mut output = File::from(open(
        b,
        &t,
        libc::O_WRONLY | libc::O_CREAT | libc::O_EXCL,
        0o666,
    )?);
    let created = output.metadata()?;
    let result = (|| {
        io::copy(&mut input, &mut output)?;
        output.sync_all()?;
        if moving {
            let now = stat(a, &s)?;
            if (now.st_dev, now.st_ino) != (original.st_dev, original.st_ino) {
                return Err(err(libc::EAGAIN));
            }
            // An O_PATH descriptor can do name lookups but not fsync. Reopen
            // the anchored destination directory, with no pathname rewalk.
            let sync_dir = open(b, c".", libc::O_RDONLY | libc::O_DIRECTORY, 0)?;
            if let Err(e) = File::from(sync_dir).sync_all() {
                if !matches!(e.raw_os_error(), Some(libc::EINVAL | libc::EOPNOTSUPP)) {
                    return Err(e);
                }
            }
            unlink(a, &s, false)?;
        }
        Ok(())
    })();
    if result.is_err()
        && stat(b, &t)
            .is_ok_and(|x| x.st_ino as u64 == created.ino() && x.st_dev as u64 == created.dev())
    {
        let _ = unlink(b, &t, false);
    }
    result
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustFileOps_nativeDelete(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    path: JString<'_>,
    tree: jboolean,
) -> jlong {
    let Ok(path) = env.get_string(&path) else {
        return -(libc::EINVAL as i64);
    };
    let path: String = path.into();
    let result = remove(Path::new(&path), tree != 0);
    match result {
        Ok(d) => i64::from(d.entries) * 2 + i64::from(d.directory),
        Err(e) => -i64::from(e.raw_os_error().unwrap_or(libc::EIO)),
    }
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustFileOps_nativeTransfer(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    from: JString<'_>,
    to: JString<'_>,
    move_file: jboolean,
) -> jint {
    let from: String = match env.get_string(&from) {
        Ok(v) => v.into(),
        Err(_) => return libc::EINVAL,
    };
    let to: String = match env.get_string(&to) {
        Ok(v) => v.into(),
        Err(_) => return libc::EINVAL,
    };
    transfer(Path::new(&from), Path::new(&to), move_file != 0)
        .err()
        .map_or(0, |e| e.raw_os_error().unwrap_or(libc::EIO))
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustFileOps_nativeDocument(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    path: JString<'_>,
    primary: JString<'_>,
    id: JString<'_>,
    allow: jboolean,
) -> jstring {
    (|| {
        let path: String = env.get_string(&path).ok()?.into();
        let primary: String = env.get_string(&primary).ok()?.into();
        let id: String = env.get_string(&id).ok()?.into();
        let (_, result) = document_id(&path, &primary, &[&id], allow != 0)?;
        env.new_string(result).ok().map(|x| x.into_raw())
    })()
    .unwrap_or(std::ptr::null_mut())
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_GrantFileProvider_nativeOpenRead(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    path: JString<'_>,
) -> jint {
    use std::os::fd::IntoRawFd;
    let result = (|| -> Result<File> {
        let path: String = env.get_string(&path).map_err(|_| err(libc::EINVAL))?.into();
        let (dir, name) = parent(Path::new(&path))?;
        let file = File::from(open(
            dir.as_raw_fd(),
            &name,
            libc::O_RDONLY | libc::O_NONBLOCK,
            0,
        )?);
        if !file.metadata()?.is_file() {
            return Err(err(libc::EINVAL));
        }
        Ok(file)
    })();
    result.map_or(-1, File::into_raw_fd)
}
