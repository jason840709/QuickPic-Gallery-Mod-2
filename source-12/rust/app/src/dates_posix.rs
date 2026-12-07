//! POSIX MediaDates environment. Its operation bodies cannot access a JVM.

use crate::dates::{self, Store};
use crate::directory::{self, Metadata, Names, PathBuffer};
use crate::scanner_entry::jni_support as js;
use jni::JNIEnv;
use jni::objects::{JClass, JObjectArray, JString};
use jni::sys::{jint, jlong};
use quickpic_dates::port::{
    Environment, Failure, Handle, MediaDates, Step, Text, copy_text, try_join,
};
use sha2::{Digest, Sha256};
use std::fs::{self, File, OpenOptions};
use std::io::{Read, Write};
use std::os::unix::ffi::OsStringExt;
use std::os::unix::fs::{DirBuilderExt, OpenOptionsExt};
use std::panic::{AssertUnwindSafe, catch_unwind};
use std::path::PathBuf;
use std::sync::Mutex;
use std::sync::atomic::{AtomicI32, Ordering};
use std::time::{SystemTime, UNIX_EPOCH};

static SDK: AtomicI32 = AtomicI32::new(0);
// Original observers and journal loads serialize. Never hold across a JNI call.
static TRANSACTION: Mutex<()> = Mutex::new(());
const MAX_ENTRIES: usize = 1_000_000;

fn project(sdk: i32, sec: i64, ns: i64) -> (i64, i64) {
    let precise = crate::dates_scan_time::modified_millis(sec, ns);
    let file = if sdk >= 34 {
        precise
    } else {
        crate::dates_scan_time::modified_millis(sec, 0)
    };
    // AOSP UnixNativeDispatcher does not enable SUPPORTS_BIRTHTIME on Bionic.
    // Its NIO fallback is lastModifiedTime, with the nanosecond fields when available.
    (file, precise)
}

fn fs_error(_: std::io::Error) -> Failure {
    Failure::io("date index I/O")
}
fn bad_path(_: directory::Error) -> Failure {
    Failure::io("invalid date path")
}
fn path(units: &[u16]) -> Step<PathBuf> {
    let mut bytes = Vec::new();
    directory::encode_path(units, &mut bytes).map_err(bad_path)?;
    Ok(PathBuf::from(std::ffi::OsString::from_vec(bytes)))
}
fn absolute(units: &[u16]) -> Step<Text> {
    if units.first() == Some(&47) {
        return copy_text(units);
    }
    use std::os::unix::ffi::OsStrExt;
    let cwd = std::env::current_dir().map_err(fs_error)?;
    let mut key = Vec::new();
    directory::utf16(cwd.as_os_str().as_bytes(), &mut key).map_err(bad_path)?;
    if units.is_empty() {
        return Ok(key);
    }
    try_join(&key, units)
}
fn sibling(path: &std::path::Path, extension: &str) -> PathBuf {
    let mut name = path.as_os_str().to_os_string();
    name.push(extension);
    name.into()
}

enum NamesInput<'a> {
    Empty,
    Raw(&'a Names),
    Owned(Vec<Text>),
}
struct Journal {
    target: PathBuf,
    temporary: PathBuf,
    writer: Option<File>,
    created_temporary: bool,
}
impl Drop for Journal {
    fn drop(&mut self) {
        self.writer.take();
        if self.created_temporary {
            let _ = fs::remove_file(&self.temporary);
        }
    }
}

struct Posix<'a> {
    sdk: i32,
    root: Option<Text>,
    dir: Option<&'a [u16]>,
    names: NamesInput<'a>,
    readers: Vec<Option<File>>,
    journal: Option<Journal>,
    // Reuse only within one date transaction. No sample crosses into scanner phase B.
    sampled: Option<(Text, Option<Metadata>)>,
    raw: Vec<u8>,
}
impl<'a> Posix<'a> {
    fn new(sdk: i32, root: Option<Text>, dir: Option<&'a [u16]>, names: NamesInput<'a>) -> Self {
        Self {
            sdk,
            root,
            dir,
            names,
            readers: Vec::new(),
            journal: None,
            sampled: None,
            raw: Vec::new(),
        }
    }
    fn stat(&mut self, file: &Text) -> Step<Option<Metadata>> {
        if let Some((sampled, value)) = &self.sampled {
            if sampled == file {
                return Ok(*value);
            }
        }
        directory::encode_path(file, &mut self.raw).map_err(bad_path)?;
        let meta = PathBuffer::new(&self.raw)
            .and_then(|mut p| p.root())
            .map_err(bad_path)?;
        self.sampled = Some((copy_text(file)?, meta));
        Ok(meta)
    }
    fn stamps(&mut self, file: &Text) -> Step<(i64, i64)> {
        Ok(self
            .stat(file)?
            .map_or((0, 0), |m| project(self.sdk, m.sec, m.nsec)))
    }
    fn journal(&mut self) -> Step<&mut Journal> {
        self.journal
            .as_mut()
            .ok_or_else(|| Failure::io("missing date journal"))
    }
}
impl Environment for Posix<'_> {
    type File = Text;
    fn files_dir(&mut self, _: usize) -> Step<Option<Text>> {
        Ok(self.root.take())
    }
    fn ensure_directory(&mut self, file: &Text) -> Step<bool> {
        let dir = path(file)?;
        if dir.is_dir() {
            return Ok(true);
        }
        Ok(fs::DirBuilder::new().mode(0o700).create(dir).is_ok())
    }
    fn file_path(&mut self, file: &Text) -> Step<Text> {
        copy_text(file)
    }
    fn sdk(&mut self) -> Step<i32> {
        Ok(self.sdk)
    }
    fn now(&mut self) -> Step<i64> {
        Ok(SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .ok()
            .and_then(|time| i64::try_from(time.as_millis()).ok())
            .unwrap_or(0))
    }
    fn path(&mut self, file: &Text) -> Step<Text> {
        copy_text(file)
    }
    fn name(&mut self, file: &Text) -> Step<Text> {
        copy_text(file.rsplit(|&unit| unit == 47).next().unwrap_or_default())
    }
    fn parent(&mut self, file: &Text) -> Step<Option<Text>> {
        if file.as_slice() == [47] {
            return Ok(None);
        }
        file.iter()
            .rposition(|&unit| unit == 47)
            .map(|end| copy_text(&file[..end.max(1)]))
            .transpose()
    }
    fn child(&mut self, file: &Text, name: &Text) -> Step<Text> {
        try_join(file, name)
    }
    fn duplicate_file(&mut self, file: &Text) -> Step<Text> {
        copy_text(file)
    }
    fn release_file(&mut self, _: Text) {}
    fn entry(&mut self, index: usize) -> Step<Option<Text>> {
        let dir = self
            .dir
            .ok_or_else(|| Failure::io("missing scanner directory"))?;
        let child = match &self.names {
            NamesInput::Empty => return Ok(None),
            NamesInput::Owned(names) => {
                return names.get(index).map(|name| try_join(dir, name)).transpose();
            }
            NamesInput::Raw(names) if index < names.len() => names.get(index),
            NamesInput::Raw(_) => return Ok(None),
        };
        let mut name = Vec::new();
        directory::utf16(child, &mut name).map_err(bad_path)?;
        try_join(dir, &name).map(Some)
    }
    fn mtime(&mut self, file: &Text) -> Step<i64> {
        self.stamps(file).map(|(t, _)| t)
    }
    fn birth(&mut self, file: &Text) -> Step<i64> {
        self.stamps(file).map(|(_, t)| t)
    }
    fn directory(&mut self, file: &Text) -> Step<bool> {
        Ok(self.stat(file)?.is_some_and(|m| m.is_directory()))
    }
    fn new_digest(&mut self) -> Step<Handle> {
        Ok(0)
    }
    fn digest(&mut self, _: Handle, value: &Text) -> Step<Vec<u8>> {
        // Match String.getBytes("UTF-8"): an unpaired surrogate becomes `?`.
        let mut hash = Sha256::new();
        for scalar in char::decode_utf16(value.iter().copied()) {
            let mut buffer = [0; 4];
            hash.update(scalar.unwrap_or('?').encode_utf8(&mut buffer).as_bytes());
        }
        Ok(hash.finalize().to_vec())
    }
    fn release_digest(&mut self, _: Handle) {}
    fn cache_file(&mut self, store: &Text, name: &Text) -> Step<Text> {
        try_join(store, name)
    }
    fn open(&mut self, file: &Text) -> Step<Handle> {
        let path = path(file)?;
        let backup = sibling(&path, ".bak");
        if backup.is_file() {
            let _ = fs::rename(backup, &path);
        }
        let file = File::open(path).map_err(fs_error)?;
        if let Some(slot) = self.readers.iter().position(Option::is_none) {
            self.readers[slot] = Some(file);
            return Ok(slot);
        }
        self.readers.try_reserve(1).map_err(|_| Failure::oom())?;
        self.readers.push(Some(file));
        Ok(self.readers.len() - 1)
    }
    fn read(&mut self, id: Handle, bytes: &mut [u8]) -> Step<usize> {
        let source = self
            .readers
            .get_mut(id)
            .and_then(Option::as_mut)
            .ok_or_else(|| Failure::io("invalid reader"))?;
        loop {
            match source.read(bytes) {
                Err(e) if e.kind() == std::io::ErrorKind::Interrupted => continue,
                result => return result.map_err(fs_error),
            }
        }
    }
    fn available(&mut self, _: Handle) -> Step<bool> {
        Ok(true)
    }
    fn close_read(&mut self, id: Handle) -> Step<()> {
        self.readers[id].take();
        Ok(())
    }
    fn prepare_write(&mut self, file: &Text) -> Step<Handle> {
        let target = path(file)?;
        let temporary = sibling(&target, ".new");
        self.journal = Some(Journal {
            target,
            temporary,
            writer: None,
            created_temporary: false,
        });
        Ok(0)
    }
    fn start(&mut self, _: Handle) -> Step<()> {
        let journal = self.journal()?;
        let writer = OpenOptions::new()
            .mode(0o600)
            .custom_flags(libc::O_NOFOLLOW)
            .write(true)
            .create(true)
            .truncate(true)
            .open(&journal.temporary)
            .map_err(fs_error)?;
        journal.writer = Some(writer);
        journal.created_temporary = true;
        Ok(())
    }
    fn write(&mut self, _: Handle, bytes: &[u8]) -> Step<()> {
        self.journal()?
            .writer
            .as_mut()
            .ok_or_else(|| Failure::io("invalid writer"))?
            .write_all(bytes)
            .map_err(fs_error)
    }
    fn flush(&mut self, _: Handle) -> Step<()> {
        Ok(())
    }
    fn finish(&mut self, _: Handle) -> Step<()> {
        let journal = self.journal()?;
        journal
            .writer
            .take()
            .ok_or_else(|| Failure::io("invalid writer"))?
            .sync_all()
            .map_err(fs_error)?;
        fs::rename(&journal.temporary, &journal.target).map_err(fs_error)?;
        journal.created_temporary = false;
        Ok(())
    }
    fn fail(&mut self, _: Handle) -> Step<()> {
        self.journal.take();
        Ok(())
    }
}

fn observe(dir: &[u16], names: NamesInput<'_>, length: usize) -> Step<()> {
    if length > MAX_ENTRIES {
        return Ok(());
    }
    let _serial = TRANSACTION
        .lock()
        .map_err(|_| Failure::io("date transaction lock"))?;
    let dir = absolute(dir)?;
    let mut context = Posix::new(SDK.load(Ordering::Relaxed), None, Some(&dir), names);
    MediaDates::new(Store).observe(&mut context, Some(&dir), Some(length))
}
pub(crate) fn observe_scan(dir: &[u16], entries: &Names) -> Step<()> {
    observe(dir, NamesInput::Raw(entries), entries.len())
}
fn units(env: &mut JNIEnv<'_>, input: &JString<'_>) -> Step<Text> {
    let mut out = Vec::new();
    js::units(env, input, &mut out).map_err(|e| match e {
        js::Failure::Allocation => Failure::oom(),
        _ => Failure::io("date JNI string"),
    })?;
    Ok(out)
}
fn boundary<T: Default>(env: &mut JNIEnv<'_>, run: impl FnOnce(&mut JNIEnv<'_>) -> Step<T>) -> T {
    match catch_unwind(AssertUnwindSafe(|| run(env))) {
        Ok(Ok(value)) => value,
        Ok(Err(error)) => {
            if !error.optional_io() && !env.exception_check().unwrap_or(true) {
                dates::raise_error(env, error);
            }
            T::default()
        }
        Err(_) => {
            if !env.exception_check().unwrap_or(true) {
                let _ = env.throw_new(
                    "java/lang/IllegalStateException",
                    "POSIX date transaction failed",
                );
            }
            T::default()
        }
    }
}

// SAFETY: JNI declarations in production MediaDates.java use these exact descriptors.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_MediaDates_configurePosix(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    files: JString<'_>,
    sdk: jint,
) {
    boundary(&mut env, |env| {
        let root = absolute(&units(env, &files)?)?;
        let _serial = TRANSACTION
            .lock()
            .map_err(|_| Failure::io("date transaction lock"))?;
        SDK.store(sdk, Ordering::Relaxed);
        let mut context = Posix::new(sdk, Some(root), None, NamesInput::Empty);
        MediaDates::new(Store).configure(&mut context, Some(0))
    });
}

// SAFETY: JNI descriptor is (Ljava/lang/String;I)J.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_MediaDates_readPosix(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    file: JString<'_>,
    kind: jint,
) -> jlong {
    boundary(&mut env, |env| {
        let file = units(env, &file)?;
        // Original modified() is an independent cached lookup/stat. Only
        // journal loading and new-root transactions use its class monitor.
        let _serial=if kind==0 {None} else {Some(TRANSACTION.lock().map_err(|_|Failure::io("date transaction lock"))?)};
        let mut context = Posix::new(SDK.load(Ordering::Relaxed), None, None, NamesInput::Empty);
        let engine = MediaDates::new(Store);
        match kind {
            0 => engine.modified(&mut context, Some(&file)),
            1 => engine.created(&mut context, Some(&file)),
            2 => engine.is_new(&mut context, Some(&file)).map(i64::from),
            _ => Ok(0),
        }
    })
}

// SAFETY: JNI descriptor is (Ljava/lang/String;[Ljava/lang/String;)V.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_MediaDates_observePosix(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    directory: JString<'_>,
    supplied: JObjectArray<'_>,
) {
    boundary(&mut env, |env| {
        let directory = units(env, &directory)?;
        let from_jni = |_| Failure::io("invalid date listing");
        let len = env.get_array_length(&supplied).map_err(from_jni)? as usize;
        if len > MAX_ENTRIES {
            return Ok(());
        }
        let mut names = Vec::new();
        names.try_reserve_exact(len).map_err(|_| Failure::oom())?;
        for i in 0..len {
            let item = env
                .get_object_array_element(&supplied, i as jint)
                .map_err(from_jni)?;
            let name = env.auto_local(JString::from(item));
            names.push(units(env, &name)?);
        }
        observe(&directory, NamesInput::Owned(names), len)
    });
}

#[cfg(test)]
mod tests {
    use super::*;
    fn checked<T>(result: Step<T>) -> T {
        result.unwrap_or_else(|e| panic!("{}: {}", e.class, e.message))
    }
    use quickpic_dates::port::{MediaDates, OwnedStore};
    use std::fs;
    use std::time::{SystemTime, UNIX_EPOCH};

    #[test]
    fn timestamp_projection_keeps_android_file_and_nio_distinct() {
        assert_eq!(project(29, 20, 713_000_000), (20_000, 20_713));
        assert_eq!(project(34, 20, 713_000_000), (20_713, 20_713));
        assert_eq!(project(29, -2, 4_000_000), (-2_000, -1_996));
    }

    #[test]
    fn compatible_sha_and_journal_survive_reopen_and_removal() {
        let nonce = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .unwrap()
            .as_nanos();
        let scratch =
            std::env::temp_dir().join(format!("task403-dates-{}-{nonce}", std::process::id()));
        fs::create_dir(&scratch).unwrap();
        struct Cleanup(std::path::PathBuf);
        impl Drop for Cleanup {
            fn drop(&mut self) {
                fs::remove_dir_all(&self.0).unwrap();
            }
        }
        let _cleanup = Cleanup(scratch.clone());
        let folder = scratch.join("photos");
        fs::create_dir(&folder).unwrap();
        let first = folder.join("第一張 🐈.png");
        fs::write(&first, [42]).unwrap();
        let file: Text = first.to_str().unwrap().encode_utf16().collect();
        let root: Text = scratch.to_str().unwrap().encode_utf16().collect();
        let album: Text = folder.to_str().unwrap().encode_utf16().collect();
        let scratch_journal = scratch.join("quickpic-date-index-v1");
        let first_store = MediaDates::new(OwnedStore::default());
        let names = NamesInput::Owned(vec!["第一張 🐈.png".encode_utf16().collect()]);
        let mut adapter = Posix::new(34, Some(root.clone()), Some(&album), names);
        assert_eq!(
            checked(adapter.digest(0, &"abc".encode_utf16().collect())),
            [
                0xba, 0x78, 0x16, 0xbf, 0x8f, 0x01, 0xcf, 0xea, 0x41, 0x41, 0x40, 0xde, 0x5d, 0xae,
                0x22, 0x23, 0xb0, 0x03, 0x61, 0xa3, 0x96, 0x17, 0x7a, 0x9c, 0xb4, 0x10, 0xff, 0x61,
                0xf2, 0x00, 0x15, 0xad
            ]
        );
        checked(first_store.configure(&mut adapter, Some(0)));
        checked(first_store.observe(&mut adapter, Some(&album), Some(1)));
        let stamp = checked(first_store.created(&mut adapter, Some(&file)));
        assert!(stamp > 0);
        let journal = fs::read_dir(&scratch_journal)
            .unwrap()
            .next()
            .unwrap()
            .unwrap()
            .path();
        assert_eq!(journal.extension().unwrap(), "idx");
        assert_eq!(&fs::read(&journal).unwrap()[..4], b"QDP2");

        let restarted = MediaDates::new(OwnedStore::default());
        let mut adapter = Posix::new(34, Some(root), None, NamesInput::Empty);
        checked(restarted.configure(&mut adapter, Some(0)));
        assert_eq!(checked(restarted.created(&mut adapter, Some(&file))), stamp);
        assert_eq!(checked(restarted.created(&mut adapter, None)), 0);
        fs::remove_file(&first).unwrap();
        checked(restarted.observe(&mut adapter, Some(&album), Some(0)));
        assert_ne!(checked(restarted.created(&mut adapter, Some(&file))), stamp);
    }
}
