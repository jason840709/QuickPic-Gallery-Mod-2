//! Original MediaDates transactions over short state borrows and explicit platform effects.
#![forbid(unsafe_code)]
use std::collections::HashSet;
#[path = "platform.rs"]
mod platform;
pub use platform::*;
#[cfg(feature = "verification")]
#[path = "../verification/fixture.rs"]
mod fixture;
#[cfg(any(feature = "verification", test))]
#[path = "../verification/support.rs"]
mod support;
#[cfg(any(feature = "verification", test))]
use support::{Input, text};
#[cfg(feature = "verification")]
use support::{hex, join, name, parent};
const MAGIC: i32 = 0x51445032;
const MAX_ENTRIES: usize = 1_000_000;
const STREAM_BUFFER: usize = 8192;
// Pure logical-path helpers are used by the controlled fixture only.
pub struct MediaDates<S: StateStore = OwnedStore> {
    pub state: S,
}
impl Default for MediaDates<OwnedStore> {
    fn default() -> Self {
        Self {
            state: OwnedStore::default(),
        }
    }
}
#[cfg(feature = "verification")]
impl MediaDates<OwnedStore> {
    fn data(&self) -> std::cell::Ref<'_, State<std::rc::Rc<Dates>>> {
        self.state.data()
    }
}
impl<S: StateStore> MediaDates<S> {
    pub fn new(state: S) -> Self {
        Self { state }
    }
    pub fn configure<E: Environment>(&self, env: &mut E, context: Option<usize>) -> Step<()> {
        let Some(context) = context else {
            return Ok(());
        };
        let result: Step<()> = (|| {
            if let Some(files) = env.files_dir(context)? {
                let child = env.child(&files, &utf16("quickpic-date-index-v1")?);
                env.release_file(files);
                let child = child?;
                let result = (|| {
                    if env.ensure_directory(&child)? {
                        let path = env.file_path(&child)?;
                        self.state.write(|s| s.store = Some(path))?;
                    }
                    Ok(())
                })();
                env.release_file(child);
                result?;
            }
            Ok(())
        })();
        match result {
            Err(e) if e.runtime() => {
                env.discard(e);
                Ok(())
            }
            other => other,
        }
    }
    fn safe_modified<E: Environment>(env: &mut E, file: &E::File) -> Step<i64> {
        match env.mtime(file) {
            Ok(v) => Ok(v.max(0)),
            Err(e) if e.kind == Kind::Security => {
                env.discard(e);
                Ok(0)
            }
            other => other,
        }
    }
    fn initial<E: Environment>(env: &mut E, file: &E::File) -> Step<i64> {
        let fallback = Self::safe_modified(env, file)?;
        if env.sdk()? >= 26 {
            match env.birth(file) {
                Ok(birth) => {
                    if birth > 0 && birth != fallback && birth <= env.now()?.wrapping_add(60_000) {
                        return Ok(birth);
                    }
                }
                Err(e) if e.optional_io() || e.kind == Kind::Linkage => env.discard(e),
                Err(e) => return Err(e),
            }
        }
        Ok(fallback)
    }
    pub fn modified<E: Environment>(&self, env: &mut E, file: Option<&E::File>) -> Step<i64> {
        let Some(file) = file else {
            return Ok(0);
        };
        let path = env.path(file)?;
        match self.state.read(|s| s.modified.get(&path).copied())? {
            Some(v) => Ok(v),
            None => Self::safe_modified(env, file),
        }
    }
    pub fn created<E: Environment>(&self, env: &mut E, file: Option<&E::File>) -> Step<i64> {
        let Some(file) = file else {
            return Ok(0);
        };
        let path = env.path(file)?;
        if let Some(v) = self.state.read(|s| s.created.get(&path).copied())? {
            return Ok(v);
        }
        if let Some(parent) = env.parent(file)? {
            let result = (|| {
                let lock = env.lock_load()?;
                let result = self.load(env, &parent);
                let unlock = env.unlock_load(lock);
                result?;
                unlock
            })();
            env.release_file(parent);
            result?;
        }
        if let Some(v) = self.state.read(|s| s.created.get(&path).copied())? {
            return Ok(v);
        }
        let value = Self::initial(env, file)?;
        self.state.write(|s| put(&mut s.created, path, value))??;
        Ok(value)
    }
    pub fn is_new<E: Environment>(&self, env: &mut E, file: Option<&E::File>) -> Step<bool> {
        let Some(file) = file else {
            return Ok(false);
        };
        let mut current = Some(env.duplicate_file(file)?);
        while let Some(file) = current.take() {
            let result: Step<(bool, Option<E::File>)> = (|| {
                let path = env.path(&file)?;
                if self.state.read(|s| s.new_roots.contains(&path))? {
                    return Ok((true, None));
                }
                Ok((false, env.parent(&file)?))
            })();
            env.release_file(file);
            let (found, next) = result?;
            if found {
                return Ok(true);
            }
            current = next;
        }
        Ok(false)
    }
    pub fn observe<E: Environment>(
        &self,
        env: &mut E,
        dir: Option<&E::File>,
        count: Option<usize>,
    ) -> Step<()> {
        let (Some(dir), Some(count)) = (dir, count) else {
            return Ok(());
        };
        if count > MAX_ENTRIES {
            return Ok(());
        }
        let path = env.path(dir)?;
        let previous = self.load(env, dir)?;
        let has_baseline = self.state.read(|s| s.baseline.contains(&path))?;
        let inherited_new = self.is_new(env, Some(dir))?;
        let mut now = env.now()?;
        let mut assigned = false;
        let mut next = Dates::new();
        for index in 0..count {
            let Some(entry) = env.entry(index)? else {
                let mut error = Failure::io("null entry");
                if error.kind != Kind::OutOfMemory {
                    error.kind = Kind::Runtime;
                    error.class = "java.lang.NullPointerException";
                }
                return Err(error);
            };
            let result = (|| {
                let entry_name = env.name(&entry)?;
                let entry_path = env.path(&entry)?;
                let stamp = match previous.values().get(&entry_name) {
                    Some(v) => *v,
                    None => {
                        let added = has_baseline || inherited_new;
                        if added && !assigned {
                            now = now.max(self.state.read(|s| s.last_arrival)?.wrapping_add(1));
                            self.state.write(|s| s.last_arrival = now)?;
                            assigned = true;
                        }
                        let value = if added {
                            now
                        } else {
                            Self::initial(env, &entry)?
                        };
                        if added && env.directory(&entry)? {
                            self.state
                                .write(|s| add(&mut s.new_roots, copy_text(&entry_path)?))??;
                        }
                        value
                    }
                };
                put(&mut next, entry_name, stamp)?;
                self.state
                    .write(|s| put(&mut s.created, copy_text(&entry_path)?, stamp))??;
                let modified = Self::safe_modified(env, &entry)?;
                self.state
                    .write(|s| put(&mut s.modified, entry_path, modified))??;
                Ok(())
            })();
            env.release_file(entry);
            result?;
        }
        let mut removed = HashSet::new();
        for name in previous
            .values()
            .keys()
            .filter(|name| !next.contains_key(*name))
        {
            let file = env.child(dir, name)?;
            let result = env.path(&file);
            env.release_file(file);
            add(&mut removed, result?)?;
        }
        if !removed.is_empty() {
            self.invalidate(&removed)?;
        }
        let changed = !has_baseline || next != *previous.values();
        let next = self.state.map(next)?;
        self.state
            .write(|s| put(&mut s.directories, copy_text(&path)?, next.clone()))??;
        self.state.write(|s| add(&mut s.baseline, path))??;
        if changed {
            self.save(env, dir, next.values())?;
        }
        Ok(())
    }
    fn invalidate(&self, removed: &HashSet<Text>) -> Step<()> {
        self.state.write(|s| {
            s.directories.retain(|p, _| {
                if under(p, removed) {
                    s.baseline.remove(p);
                    false
                } else {
                    true
                }
            });
            s.created.retain(|p, _| !under(p, removed));
            s.modified.retain(|p, _| !under(p, removed));
            s.new_roots.retain(|p| !under(p, removed));
        })
    }
    fn target<E: Environment>(&self, env: &mut E, dir: &E::File) -> Step<Option<Text>> {
        let store = self
            .state
            .read(|s| s.store.as_ref().map(|p| copy_text(p)).transpose())??;
        let Some(store) = store else {
            return Ok(None);
        };
        let result = (|| {
            let crypto = env.new_digest()?;
            let bytes = (|| {
                let path = env.path(dir)?;
                env.digest(crypto, &path)
            })();
            env.release_digest(crypto);
            let bytes = bytes?;
            let capacity = bytes
                .len()
                .checked_mul(2)
                .and_then(|n| n.checked_add(4))
                .ok_or_else(Failure::oom)?;
            let mut name = Vec::new();
            name.try_reserve_exact(capacity)
                .map_err(|_| Failure::oom())?;
            for byte in bytes {
                name.push(u16::from(b"0123456789abcdef"[(byte >> 4) as usize]));
                name.push(u16::from(b"0123456789abcdef"[(byte & 15) as usize]));
            }
            name.extend([46, 105, 100, 120]);
            env.cache_file(&store, &name)
        })();
        match result {
            Ok(file) => Ok(Some(file)),
            Err(e) if e.optional_io() || e.kind == Kind::Exception => {
                env.discard(e);
                Ok(None)
            }
            Err(e) => Err(e),
        }
    }
    fn load<E: Environment>(&self, env: &mut E, dir: &E::File) -> Step<S::Map> {
        let path = env.path(dir)?;
        if let Some(cached) = self.state.read(|s| s.directories.get(&path).cloned())? {
            return Ok(cached);
        }
        let mut result = Dates::new();
        if let Some(target) = self.target(env, dir)? {
            let parsed = match env.open(&target) {
                Ok(handle) => (|| {
                    let mut input = BufferedInput::new(env, handle)?;
                    let parsed = self.read_journal(dir, &path, &mut input, &mut result);
                    let closed = input.env.close_read(handle);
                    match (parsed, closed) {
                        (Ok(()), closed) => closed,
                        (Err(mut primary), Err(secondary)) => {
                            match input.env.suppress(&mut primary, secondary) {
                                Ok(()) => Err(primary),
                                Err(replacement) => {
                                    input.env.discard(primary);
                                    Err(replacement)
                                }
                            }
                        }
                        (Err(primary), Ok(())) => Err(primary),
                    }
                })(),
                Err(e) => Err(e),
            };
            match parsed {
                Err(e) if e.optional_io() => {
                    env.discard(e);
                    result.clear()
                }
                Err(e) => return Err(e),
                Ok(()) => (),
            }
        }
        let result = self.state.map(result)?;
        self.state
            .write(|s| put(&mut s.directories, path, result.clone()))??;
        Ok(result)
    }
    fn read_journal<E: Environment>(
        &self,
        dir: &E::File,
        path: &Text,
        input: &mut BufferedInput<'_, E>,
        result: &mut Dates,
    ) -> Step<()> {
        if input.int()? != MAGIC || input.utf()? != *path {
            return Err(Failure::io("Unrecognized date index"));
        }
        let generation = input.long()?;
        if let Some(parent) = input.env.parent(dir)? {
            let checked: Step<Option<i64>> = (|| {
                let parent_map = self.load(input.env, &parent)?;
                let dir_name = input.env.name(dir)?;
                Ok(parent_map.values().get(&dir_name).copied())
            })();
            input.env.release_file(parent);
            if checked?.is_some_and(|stamp| stamp != generation) {
                self.state
                    .write(|s| add(&mut s.new_roots, copy_text(path)?))??;
                return Err(Failure::io("Recreated directory"));
            }
        }
        let count = input.int()?;
        if count < 0 || count as usize > MAX_ENTRIES {
            return Err(Failure::io("Invalid entry count"));
        }
        for _ in 0..count {
            let name = input.utf()?;
            let stamp = input.long()?;
            if name.is_empty() || name.contains(&47) || name == [46, 46] || stamp < 0 {
                return Err(Failure::io("Invalid date entry"));
            }
            put(result, name, stamp)?;
        }
        self.state
            .write(|s| add(&mut s.baseline, copy_text(path)?))??;
        for (name, stamp) in result.iter() {
            let child = input.env.child(dir, name)?;
            let path = input.env.path(&child);
            input.env.release_file(child);
            self.state.write(|s| put(&mut s.created, path?, *stamp))??;
        }
        Ok(())
    }
    fn save<E: Environment>(&self, env: &mut E, dir: &E::File, values: &Dates) -> Step<()> {
        let Some(target) = self.target(env, dir)? else {
            return Ok(());
        };
        let handle = env.prepare_write(&target)?;
        let mut output = None;
        let result = (|| {
            env.start(handle)?;
            output = Some(handle);
            let mut data = BufferedOutput::new(env, handle)?;
            data.int(MAGIC)?;
            let serialized_path = data.env.path(dir)?;
            data.utf(&serialized_path)?;
            let path = data.env.path(dir)?;
            let generation = match self.state.read(|s| s.created.get(&path).copied())? {
                Some(v) => v,
                None => Self::initial(data.env, dir)?,
            };
            data.write(&generation.to_be_bytes())?;
            data.int(values.len() as i32)?;
            let mut names = Vec::new();
            names
                .try_reserve_exact(values.len())
                .map_err(|_| Failure::oom())?;
            names.extend(values.keys());
            names.sort_unstable();
            for name in names {
                data.utf(name)?;
                data.write(&values[name].to_be_bytes())?;
            }
            data.flush()?;
            data.env.finish(handle)
        })();
        match result {
            Err(e) if e.optional_io() => {
                let cleanup = if let Some(handle) = output {
                    env.fail(handle)
                } else {
                    Ok(())
                };
                env.discard(e);
                cleanup
            }
            other => other,
        }
    }
}
/// Write the length and Java modified UTF-8 form of UTF-16 code units.
pub fn write_utf(out: &mut Vec<u8>, value: &[u16]) -> Step<()> {
    let size = value
        .iter()
        .try_fold(0usize, |n, c| {
            n.checked_add(if *c > 0 && *c <= 0x7f {
                1
            } else if *c <= 0x7ff {
                2
            } else {
                3
            })
        })
        .ok_or_else(Failure::oom)?;
    if size > 65535 {
        return Err(Failure::io("encoded string too long"));
    }
    out.try_reserve_exact(size + 2)
        .map_err(|_| Failure::oom())?;
    out.extend((size as u16).to_be_bytes());
    for &c in value {
        if c > 0 && c <= 0x7f {
            out.push(c as u8);
        } else if c <= 0x7ff {
            out.extend([0xc0 | (c >> 6) as u8, 0x80 | (c & 63) as u8]);
        } else {
            out.extend([
                0xe0 | (c >> 12) as u8,
                0x80 | ((c >> 6) & 63) as u8,
                0x80 | (c & 63) as u8,
            ]);
        }
    }
    Ok(())
}
/// Java DataInputStream's modified UTF-8, preserving individual UTF-16 units.
pub fn decode_modified_utf(data: &[u8], out: &mut Text) -> Step<()> {
    out.clear();
    out.try_reserve_exact(data.len())
        .map_err(|_| Failure::oom())?;
    let mut i = 0;
    while i < data.len() {
        let c = data[i];
        i += 1;
        if c < 128 {
            out.push(u16::from(c));
            continue;
        }
        let extra = match c >> 4 {
            12 | 13 => 1,
            14 => 2,
            _ => return Err(Failure::io("malformed modified UTF")),
        };
        let mut value = u16::from(c & if extra == 1 { 31 } else { 15 });
        for _ in 0..extra {
            let b = *data
                .get(i)
                .ok_or_else(|| Failure::io("partial modified UTF"))?;
            i += 1;
            if b & 0xc0 != 0x80 {
                return Err(Failure::io("malformed modified UTF"));
            }
            value = (value << 6) | u16::from(b & 63);
        }
        out.push(value);
    }
    Ok(())
}
/// The default DataInput methods preserve Java's field reads and modified UTF decoder.
trait DataInput {
    fn exact(&mut self, bytes: &mut [u8]) -> Step<()>;
    fn int(&mut self) -> Step<i32> {
        let mut b = [0; 4];
        self.exact(&mut b)?;
        Ok(i32::from_be_bytes(b))
    }
    fn long(&mut self) -> Step<i64> {
        let mut b = [0; 8];
        self.exact(&mut b)?;
        Ok(i64::from_be_bytes(b))
    }
    fn utf(&mut self) -> Step<Text> {
        let mut n = [0; 2];
        self.exact(&mut n)?;
        let size = u16::from_be_bytes(n) as usize;
        let mut data = Vec::new();
        data.try_reserve_exact(size).map_err(|_| Failure::oom())?;
        data.resize(size, 0);
        let mut out = Vec::new();
        out.try_reserve_exact(size).map_err(|_| Failure::oom())?;
        self.exact(&mut data)?;
        decode_modified_utf(&data, &mut out)?;
        Ok(out)
    }
}
/// Unmarked, 8192-byte BufferedInputStream over an independently owned raw handle.
struct BufferedInput<'a, E> {
    env: &'a mut E,
    handle: Handle,
    buffer: Vec<u8>,
    pos: usize,
    count: usize,
}
impl<'a, E: Environment> BufferedInput<'a, E> {
    fn new(env: &'a mut E, handle: Handle) -> Step<Self> {
        let mut buffer = Vec::new();
        buffer
            .try_reserve_exact(STREAM_BUFFER)
            .map_err(|_| Failure::oom())?;
        buffer.resize(STREAM_BUFFER, 0);
        Ok(Self {
            env,
            handle,
            buffer,
            pos: 0,
            count: 0,
        })
    }
    fn read_one(&mut self, bytes: &mut [u8]) -> Step<usize> {
        if self.pos >= self.count {
            if bytes.len() >= STREAM_BUFFER {
                return self.env.read(self.handle, bytes);
            }
            self.count = self.env.read(self.handle, &mut self.buffer)?;
            self.pos = 0;
        }
        let n = bytes.len().min(self.count - self.pos);
        bytes[..n].copy_from_slice(&self.buffer[self.pos..self.pos + n]);
        self.pos += n;
        Ok(n)
    }
    fn read(&mut self, bytes: &mut [u8]) -> Step<usize> {
        let mut n = 0;
        loop {
            let got = self.read_one(&mut bytes[n..])?;
            n += got;
            if got == 0 || n == bytes.len() || !self.env.available(self.handle)? {
                return Ok(n);
            }
        }
    }
}
impl<E: Environment> DataInput for BufferedInput<'_, E> {
    fn exact(&mut self, bytes: &mut [u8]) -> Step<()> {
        let mut n = 0;
        while n < bytes.len() {
            let got = self.read(&mut bytes[n..])?;
            if got == 0 {
                return Err(Failure::io("EOF"));
            }
            n += got;
        }
        Ok(())
    }
}
/// BufferedOutputStream's flush-before-direct-write and flush-before-overflow order.
struct BufferedOutput<'a, E> {
    env: &'a mut E,
    handle: Handle,
    buffer: Vec<u8>,
}
impl<'a, E: Environment> BufferedOutput<'a, E> {
    fn new(env: &'a mut E, handle: Handle) -> Step<Self> {
        let mut buffer = Vec::new();
        buffer
            .try_reserve_exact(STREAM_BUFFER)
            .map_err(|_| Failure::oom())?;
        Ok(Self {
            env,
            handle,
            buffer,
        })
    }
    fn flush_buffer(&mut self) -> Step<()> {
        if !self.buffer.is_empty() {
            self.env.write(self.handle, &self.buffer)?;
            self.buffer.clear();
        }
        Ok(())
    }
    fn write(&mut self, bytes: &[u8]) -> Step<()> {
        if bytes.len() >= STREAM_BUFFER {
            self.flush_buffer()?;
            return self.env.write(self.handle, bytes);
        }
        if bytes.len() > STREAM_BUFFER - self.buffer.len() {
            self.flush_buffer()?;
        }
        self.buffer.extend(bytes);
        Ok(())
    }
    fn int(&mut self, value: i32) -> Step<()> {
        let bytes = value.to_be_bytes();
        if self.env.io_flavor() == IoFlavor::Android {
            for byte in bytes {
                self.write(&[byte])?;
            }
            Ok(())
        } else {
            self.write(&bytes)
        }
    }
    fn utf(&mut self, value: &Text) -> Step<()> {
        let mut bytes = Vec::new();
        write_utf(&mut bytes, value)?;
        self.write(&bytes)
    }
    fn flush(&mut self) -> Step<()> {
        self.flush_buffer()?;
        self.env.flush(self.handle)
    }
}
/// Host-verification observations only; excluded from the default-features=false App.
#[cfg(feature = "verification")]
pub fn verification_snapshot<S: StateStore>(store: &S) -> Step<String> {
    fixture::snapshot(store)
}
#[cfg(feature = "verification")]
pub fn verification_reset<S: StateStore>(store: &S) -> Step<()> {
    store.write(|state| *state = State::default())
}
#[cfg(feature = "verification")]
impl<S: StateStore> MediaDates<S> {
    pub fn verification_target<E: Environment>(
        &self,
        env: &mut E,
        file: &E::File,
    ) -> Step<Option<Text>> {
        self.target(env, file)
    }
}
/// One controlled whole-core scenario; no Android/JNI state or filesystem provider is installed.
#[cfg(feature = "verification")]
pub fn media_dates_case(case_id: String) -> Result<String, String> {
    fixture::run(&case_id)
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn java_modified_utf_preserves_nul_and_surrogate_units() {
        let value = vec![65, 0, 0xd83d, 0xde00, 0xe000, 0xd800];
        let mut bytes = Vec::new();
        assert!(write_utf(&mut bytes, &value).is_ok());
        assert!(bytes.windows(2).any(|b| b == [0xc0, 0x80]));
        assert_eq!(Input::new(&bytes).utf().ok(), Some(value));
    }
    #[test]
    fn modified_utf_rejects_partial_and_preserves_java_permitted_raw_nul() {
        assert!(Input::new(&[0, 1, 0xc0]).utf().is_err());
        assert_eq!(Input::new(&[0, 1, 0]).utf().ok(), Some(vec![0]));
    }
    #[test]
    fn invalidation_uses_ancestors_not_text_prefixes() {
        let roots = HashSet::from([text("/x/album")]);
        assert!(under(&text("/x/album/page"), &roots));
        assert!(!under(&text("/x/album2/page"), &roots));
    }
}
