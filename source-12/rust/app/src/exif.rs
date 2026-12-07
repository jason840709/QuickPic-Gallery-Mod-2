//! JPEG/EXIF metadata on borrowed descriptors. TIFF blobs are not reserialized.
use crate::png_verify::duplicate;
use jni::{
    JNIEnv,
    objects::{JClass, JObject, JString, JValue},
    sys::{jboolean, jbyteArray, jdoubleArray, jint, jobject},
};
use std::{
    collections::{BTreeMap, HashMap},
    fs::{self, File, OpenOptions},
    io::{self, Write},
    os::{
        fd::AsRawFd,
        unix::fs::{FileExt, MetadataExt, OpenOptionsExt},
    },
    path::{Path, PathBuf},
    sync::{
        LazyLock, Mutex,
        atomic::{AtomicU32, Ordering},
    },
};

const EXIF: &[u8] = b"Exif\0\0";
const LIMIT: usize = 4 * 1024 * 1024;
const TYPE: [usize; 13] = [0, 1, 1, 2, 4, 8, 1, 1, 2, 4, 8, 4, 8];
type Result<T> = io::Result<T>;
fn bad() -> io::Error {
    io::Error::new(io::ErrorKind::InvalidData, "invalid JPEG or EXIF")
}

#[derive(Clone, Copy)]
struct Entry {
    kind: usize,
    count: usize,
    at: usize,
}
struct Tiff {
    raw: Vec<u8>,
    little: bool,
    root: usize,
    end: usize,
    main: BTreeMap<u16, Entry>,
    gps: BTreeMap<u16, Entry>,
    thumb: BTreeMap<u16, Entry>,
}
enum Value<'a> {
    Integer(i32),
    Real(f64),
    Text(&'a [u8]),
}

impl Tiff {
    fn parse(raw: &[u8]) -> Option<Self> {
        if !raw.starts_with(EXIF) {
            return None;
        }
        let little = match raw.get(6..8)? {
            b"II" => true,
            b"MM" => false,
            _ => return None,
        };
        let mut t = Self {
            raw: raw.to_vec(),
            little,
            root: 0,
            end: 0,
            main: BTreeMap::new(),
            gps: BTreeMap::new(),
            thumb: BTreeMap::new(),
        };
        if t.u16(8)? != 42 {
            return None;
        }
        let root = Self::offset(t.u32(10)?)?;
        let (mut main, end) = t.ifd(root)?;
        let mut visited = vec![root];
        let mut optional = |offset: Option<i64>| {
            let at = Self::offset(u32::try_from(offset?).ok()?)?;
            if visited.contains(&at) {
                return None;
            }
            visited.push(at);
            t.ifd(at).map(|(entries, _)| entries)
        };
        let child = [34665, 34853].map(|tag| main.get(&tag).and_then(|e| t.integer(*e)));
        if let Some(ext) = optional(child[0]) {
            for (tag, e) in ext {
                main.entry(tag).or_insert(e);
            }
        }
        let gps = optional(child[1]).unwrap_or_default();
        let thumb = optional(t.u32(end).map(i64::from)).unwrap_or_default();
        t.root = root;
        t.end = end;
        t.main = main;
        t.gps = gps;
        t.thumb = thumb;
        Some(t)
    }
    fn offset(n: u32) -> Option<usize> {
        (n >= 8).then_some(())?;
        (n as usize).checked_add(6)
    }
    fn u16(&self, p: usize) -> Option<u16> {
        let b = self.raw.get(p..p.checked_add(2)?)?.try_into().ok()?;
        Some(if self.little {
            u16::from_le_bytes(b)
        } else {
            u16::from_be_bytes(b)
        })
    }
    fn u32(&self, p: usize) -> Option<u32> {
        let b = self.raw.get(p..p.checked_add(4)?)?.try_into().ok()?;
        Some(if self.little {
            u32::from_le_bytes(b)
        } else {
            u32::from_be_bytes(b)
        })
    }
    fn ifd(&self, start: usize) -> Option<(BTreeMap<u16, Entry>, usize)> {
        let count = self.u16(start)? as usize;
        let end = start.checked_add(2 + count * 12)?;
        self.u32(end)?;
        let mut tags = BTreeMap::new();
        for at in (start + 2..end).step_by(12) {
            let tag = self.u16(at)?;
            let kind = self.u16(at + 2)? as usize;
            let count = self.u32(at + 4)? as usize;
            let Some(size) = TYPE
                .get(kind)
                .and_then(|v| v.checked_mul(count))
                .filter(|&s| s != 0)
            else {
                continue;
            };
            let value = if size <= 4 {
                Some(at + 8)
            } else {
                (self.u32(at + 8)? as usize).checked_add(6)
            };
            if let Some(at) =
                value.filter(|&p| p.checked_add(size).is_some_and(|end| end <= self.raw.len()))
            {
                tags.entry(tag).or_insert(Entry { kind, count, at });
            }
        }
        Some((tags, end))
    }
    fn integer(&self, e: Entry) -> Option<i64> {
        Some(match e.kind {
            1 => i64::from(self.raw[e.at]),
            6 => i64::from(self.raw[e.at] as i8),
            3 => i64::from(self.u16(e.at)?),
            8 => i64::from(self.u16(e.at)? as i16),
            4 => i64::from(self.u32(e.at)?),
            9 => i64::from(self.u32(e.at)? as i32),
            _ => return None,
        })
    }
    fn real(&self, e: Entry, index: usize) -> Option<f64> {
        if index >= e.count {
            return None;
        }
        let p = e.at + TYPE[e.kind] * index;
        Some(match e.kind {
            5 | 10 => {
                let convert = |x: u32| {
                    if e.kind == 5 {
                        f64::from(x)
                    } else {
                        f64::from(x as i32)
                    }
                };
                let den = convert(self.u32(p + 4)?);
                if den == 0.0 {
                    0.0
                } else {
                    convert(self.u32(p)?) / den
                }
            }
            11 => f64::from(f32::from_bits(self.u32(p)?)),
            12 => {
                let b = self.raw.get(p..p + 8)?.try_into().ok()?;
                if self.little {
                    f64::from_le_bytes(b)
                } else {
                    f64::from_be_bytes(b)
                }
            }
            _ => return None,
        })
    }
    fn entry(&self, tag: u16, gps: bool) -> Option<Entry> {
        (if gps { &self.gps } else { &self.main })
            .get(&tag)
            .copied()
    }
    fn value(&self, tag: u16, gps: bool) -> Option<Value<'_>> {
        let e = self.entry(tag, gps)?;
        if e.kind == 2 {
            let s = &self.raw[e.at..e.at + e.count];
            return Some(Value::Text(s.split(|&x| x == 0).next()?));
        }
        self.integer(e)
            .map(|v| Value::Integer(v as i32))
            .or_else(|| self.real(e, 0).map(Value::Real))
    }
    fn triple(&self, tag: u16, gps: bool) -> Option<[f64; 3]> {
        let e = self.entry(tag, gps)?;
        if !matches!(e.kind, 5 | 10 | 12) {
            return None;
        }
        Some([self.real(e, 0)?, self.real(e, 1)?, self.real(e, 2)?])
    }
    fn thumbnail(&self) -> Option<&[u8]> {
        let p = usize::try_from(self.integer(*self.thumb.get(&513)?)?)
            .ok()?
            .checked_add(6)?;
        let n = usize::try_from(self.integer(*self.thumb.get(&514)?)?).ok()?;
        if p < 14 || n == 0 {
            return None;
        }
        self.raw.get(p..p.checked_add(n)?)
    }
    fn encode16(&self, n: u16) -> [u8; 2] {
        if self.little {
            n.to_le_bytes()
        } else {
            n.to_be_bytes()
        }
    }
    fn encode32(&self, n: u32) -> [u8; 4] {
        if self.little {
            n.to_le_bytes()
        } else {
            n.to_be_bytes()
        }
    }
    fn oriented(&self, orientation: u16, strip_thumbnail: bool) -> Result<Vec<u8>> {
        let mut out = self.raw.clone();
        let mut entry = [0; 12];
        entry[..2].copy_from_slice(&self.encode16(274));
        entry[2..4].copy_from_slice(&self.encode16(3));
        entry[4..8].copy_from_slice(&self.encode32(1));
        entry[8..10].copy_from_slice(&self.encode16(orientation));
        if let Some(p) = (self.root + 2..self.end)
            .step_by(12)
            .find(|&p| self.u16(p) == Some(274))
        {
            out[p..p + 12].copy_from_slice(&entry);
            if strip_thumbnail {
                out[self.end..self.end + 4].fill(0);
            }
        } else {
            // Add IFD0 at the end; no existing entry or opaque offset is relocated.
            let root = (out.len() + 1) & !1;
            let n = self
                .u16(self.root)
                .ok_or_else(bad)?
                .checked_add(1)
                .ok_or_else(bad)?;
            if root + 6 + usize::from(n) * 12 > 65533 {
                return Err(bad());
            }
            out.resize(root, 0);
            out.extend(self.encode16(n));
            let pos = (self.root + 2..self.end)
                .step_by(12)
                .find(|&p| self.u16(p).is_some_and(|v| v > 274))
                .unwrap_or(self.end);
            out.extend(&self.raw[self.root + 2..pos]);
            out.extend(entry);
            out.extend(&self.raw[pos..self.end]);
            if strip_thumbnail {
                out.extend([0; 4]);
            } else {
                out.extend(&self.raw[self.end..self.end + 4]);
            }
            out[10..14].copy_from_slice(&self.encode32((root - 6) as u32));
        }
        Ok(out)
    }
    fn patch_dimensions(&mut self, width: u16, height: u16) {
        for (tag, n) in [(256, width), (257, height), (40962, width), (40963, height)] {
            if let Some(e) = self.entry(tag, false).filter(|e| e.count == 1) {
                match e.kind {
                    3 => {
                        let b = self.encode16(n);
                        self.raw[e.at..e.at + 2].copy_from_slice(&b);
                    }
                    4 => {
                        let b = self.encode32(n.into());
                        self.raw[e.at..e.at + 4].copy_from_slice(&b);
                    }
                    _ => {}
                }
            }
        }
    }
}

struct Segment {
    start: usize,
    end: usize,
    payload: usize,
    code: u8,
}
pub struct Jpeg {
    header: Vec<u8>,
    segments: Vec<Segment>,
    tiff: Option<Tiff>,
    width: u16,
    height: u16,
    components: u8,
    panorama: bool,
    lossless: bool,
    invalid_exif: bool,
}
impl Jpeg {
    fn read(mut at: impl FnMut(usize, &mut [u8]) -> Result<()>) -> Result<Self> {
        let mut header = vec![0; 2];
        at(0, &mut header)?;
        if header != [0xff, 0xd8] {
            return Err(bad());
        }
        let mut j = Self {
            header,
            segments: vec![],
            tiff: None,
            width: 0,
            height: 0,
            components: 0,
            panorama: false,
            lossless: false,
            invalid_exif: false,
        };
        let mut seen = false;
        for _ in 0..4096 {
            let start = j.header.len();
            let mut next = || -> Result<u8> {
                let p = j.header.len();
                if p >= LIMIT {
                    return Err(bad());
                }
                let mut b = [0];
                at(p, &mut b)?;
                j.header.push(b[0]);
                Ok(b[0])
            };
            if next()? != 0xff {
                return Err(bad());
            }
            let mut code = next()?;
            while code == 0xff {
                code = next()?;
            }
            if matches!(code, 0 | 0xd8) {
                return Err(bad());
            }
            let mut payload = j.header.len();
            if !(matches!(code, 1 | 0xd0..=0xd7 | 0xd9)) {
                let mut length = [0; 2];
                at(payload, &mut length)?;
                let len = u16::from_be_bytes(length) as usize;
                if len < 2 || payload + len > LIMIT {
                    return Err(bad());
                }
                j.header.resize(payload + len, 0);
                j.header[payload..payload + 2].copy_from_slice(&length);
                payload += 2;
                at(payload, &mut j.header[payload..])?;
            }
            let end = j.header.len();
            let data = &j.header[payload..end];
            if code == 0xe1 {
                if data.starts_with(EXIF) {
                    if seen {
                        j.invalid_exif = true;
                    } else {
                        seen = true;
                        j.tiff = Tiff::parse(data);
                        j.invalid_exif = j.tiff.is_none();
                    }
                }
                const PAT: &[u8] = b"http://ns.google.com/photos/1.0/panorama/";
                j.panorama |= data.windows(PAT.len()).any(|w| w == PAT);
            }
            if (0xc0..=0xcf).contains(&code) && !matches!(code, 0xc4 | 0xc8 | 0xcc) {
                if data.len() < 9 {
                    return Err(bad());
                }
                j.height = u16::from_be_bytes([data[1], data[2]]);
                j.width = u16::from_be_bytes([data[3], data[4]]);
                j.components = data[5];
                if j.components == 0 || data.len() < 6 + 3 * usize::from(j.components) {
                    return Err(bad());
                }
                j.lossless = j.components > 1 || data[7] == 17;
            }
            j.segments.push(Segment {
                start,
                end,
                payload,
                code,
            });
            if matches!(code, 0xda | 0xd9) {
                if j.width == 0 || j.height == 0 {
                    return Err(bad());
                }
                return Ok(j);
            }
        }
        Err(bad())
    }
    #[cfg(test)]
    pub fn from_bytes(bytes: &[u8]) -> Result<Self> {
        Self::read(|at, target| {
            target.copy_from_slice(bytes.get(at..at + target.len()).ok_or_else(bad)?);
            Ok(())
        })
    }
    fn from_fd(fd: &File) -> Result<Self> {
        let mut j = Self::read(|at, b| fd.read_exact_at(b, at as u64))?;
        if matches!(j.tiff.as_ref().and_then(|t|t.value(272,false)),Some(Value::Text(s)) if s.starts_with(b"GT-I8190"))
        {
            let len = fd.metadata()?.len();
            let mut valid = false;
            for r in (3354..3364).step_by(2) {
                let Some(at) = len.checked_sub(r).filter(|&p| p > 0) else {
                    break;
                };
                let mut b = [0; 3];
                fd.read_exact_at(&mut b, at - 1)?;
                if b[1..] == [0xff, 0xd9] {
                    valid = b[0] != 0xff;
                    break;
                }
                if b[1..] != [0, 0] {
                    break;
                }
            }
            j.lossless &= valid;
        }
        Ok(j)
    }
    pub fn info(&self, key: i32) -> i32 {
        match key {
            1 => self.width.into(),
            2 => self.height.into(),
            3 => self.components.into(),
            4 => match self.tiff.as_ref().and_then(|t| t.value(274, false)) {
                Some(Value::Integer(6)) => 90,
                Some(Value::Integer(3)) => 180,
                Some(Value::Integer(8)) => 270,
                _ => 0,
            },
            10 => self.panorama.into(),
            11 => self.lossless.into(),
            _ => 0,
        }
    }
    fn payload(&self, n: u16, strip: bool) -> Result<Vec<u8>> {
        if self.invalid_exif {
            return Err(bad());
        }
        match &self.tiff {
            Some(t) => t.oriented(n, strip),
            None => {
                let mut bytes =
                    b"Exif\0\0II*\0\x08\0\0\0\x01\0\x12\x01\x03\0\x01\0\0\0\0\0\0\0\0\0\0\0"
                        .to_vec();
                bytes[24..26].copy_from_slice(&n.to_le_bytes());
                Ok(bytes)
            }
        }
    }
    fn replace_exif(&self, payload: &[u8]) -> Result<Vec<u8>> {
        if self.invalid_exif || payload.len() > 65533 {
            return Err(bad());
        }
        let mut out = vec![0xff, 0xd8];
        let mut inserted = false;
        let has_exif = self.tiff.is_some();
        for s in &self.segments {
            let exif = s.code == 0xe1 && self.header[s.payload..s.end].starts_with(EXIF);
            if !inserted && (exif || (!has_exif && s.code != 0xe0)) {
                out.extend([0xff, 0xe1]);
                out.extend(((payload.len() + 2) as u16).to_be_bytes());
                out.extend(payload);
                inserted = true;
            }
            if !exif {
                out.extend(&self.header[s.start..s.end]);
            }
        }
        if !inserted || out.len() > LIMIT {
            return Err(bad());
        }
        Ok(out)
    }
    #[cfg(test)]
    pub fn edited_for_test(&self, n: u16) -> Result<Vec<u8>> {
        self.replace_exif(&self.payload(n, false)?)
    }
}

static BACKUP: AtomicU32 = AtomicU32::new(1);
fn recovery(dir: &Path) -> Result<(PathBuf, File)> {
    loop {
        let index = BACKUP.fetch_add(1, Ordering::Relaxed);
        let path = dir.join(format!(
            "quickpic-exif-recovery-{}-{index}.jpg",
            std::process::id()
        ));
        match OpenOptions::new()
            .read(true)
            .write(true)
            .create_new(true)
            .mode(0o600)
            .open(&path)
        {
            Ok(f) => return Ok((path, f)),
            Err(e) if e.kind() == io::ErrorKind::AlreadyExists => continue,
            Err(e) => return Err(e),
        }
    }
}
fn transaction(fd: &File, dir: &Path, old: &[u8], next: &[u8]) -> Result<()> {
    if old == next {
        return Ok(());
    }
    // SAFETY: fcntl reads flags from a live descriptor and has no pointer argument.
    let flags = unsafe { libc::fcntl(fd.as_raw_fd(), libc::F_GETFL) };
    if flags < 0 || flags & libc::O_ACCMODE != libc::O_RDWR || flags & libc::O_APPEND != 0 {
        return Err(bad());
    }
    let len = fd.metadata()?.len();
    if len < old.len() as u64 {
        return Err(bad());
    }
    let (path, mut backup) = recovery(dir)?;
    let mut retain = false;
    let result = (|| {
        let mut b = [0u8; 65536];
        for at in (0..len).step_by(b.len()) {
            let n = (len - at).min(b.len() as u64) as usize;
            fd.read_exact_at(&mut b[..n], at)?;
            backup.write_all(&b[..n])?;
        }
        backup.sync_all()?;
        let mut observed = vec![0; old.len()];
        fd.read_exact_at(&mut observed, 0)?;
        if fd.metadata()?.len() != len || observed != old {
            return Err(bad());
        }
        let result = (|| {
            let delta = next.len() as i64 - old.len() as i64;
            let final_len = len.checked_add_signed(delta).ok_or_else(bad)?;
            let base = old.len() as u64;
            if delta > 0 {
                fd.set_len(final_len)?;
                let mut end = len;
                while end > base {
                    let n = (end - base).min(b.len() as u64) as usize;
                    end -= n as u64;
                    fd.read_exact_at(&mut b[..n], end)?;
                    fd.write_all_at(&b[..n], end + delta as u64)?;
                }
            } else if delta < 0 {
                for at in (base..len).step_by(b.len()) {
                    let n = (len - at).min(b.len() as u64) as usize;
                    fd.read_exact_at(&mut b[..n], at)?;
                    fd.write_all_at(&b[..n], at - delta.unsigned_abs())?;
                }
            }
            fd.write_all_at(next, 0)?;
            if delta < 0 {
                fd.set_len(final_len)?;
            }
            fd.sync_all()
        })();
        if result.is_err() {
            retain = (|| -> Result<()> {
                for at in (0..len).step_by(b.len()) {
                    let n = (len - at).min(b.len() as u64) as usize;
                    backup.read_exact_at(&mut b[..n], at)?;
                    fd.write_all_at(&b[..n], at)?;
                }
                fd.set_len(len)?;
                fd.sync_all()
            })()
            .is_err();
        }
        result
    })();
    if !retain {
        let _ = fs::remove_file(path);
    }
    result
}
pub fn rotate(fd: &File, degrees: i32, dir: &Path) -> Result<Jpeg> {
    let j = Jpeg::from_fd(fd)?;
    let n = match degrees.rem_euclid(360) {
        90 => 6,
        180 => 3,
        270 => 8,
        _ => 1,
    };
    let next = j.replace_exif(&j.payload(n, false)?)?;
    transaction(fd, dir, &j.header, &next)?;
    Jpeg::from_fd(fd)
}
pub fn save(src: &File, dst: &File, dir: &Path) -> Result<Jpeg> {
    let (s, d) = (src.metadata()?, dst.metadata()?);
    if (s.dev(), s.ino()) == (d.dev(), d.ino()) {
        return rotate(dst, 0, dir);
    }
    let source = Jpeg::from_fd(src)?;
    let target = Jpeg::from_fd(dst)?;
    let mut t = Tiff::parse(&source.payload(1, true)?).ok_or_else(bad)?;
    t.patch_dimensions(target.width, target.height);
    let next = target.replace_exif(&t.raw)?;
    transaction(dst, dir, &target.header, &next)?;
    Jpeg::from_fd(dst)
}

struct Session {
    fd: File,
    read_only: bool,
    jpeg: Jpeg,
}
static SESSIONS: LazyLock<Mutex<HashMap<i32, Session>>> =
    LazyLock::new(|| Mutex::new(HashMap::new()));
static NEXT: AtomicU32 = AtomicU32::new(1);
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_QuickPicExif_exifOpenFD(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    fd: jint,
    read_only: jboolean,
) -> jint {
    (|| {
        let fd = duplicate(fd).ok()?;
        let jpeg = Jpeg::from_fd(&fd).ok()?;
        let id = NEXT
            .try_update(Ordering::Relaxed, Ordering::Relaxed, |n| {
                (n <= i32::MAX as u32).then(|| n + 1)
            })
            .ok()? as i32;
        SESSIONS.lock().ok()?.insert(
            id,
            Session {
                fd,
                read_only: read_only != 0,
                jpeg,
            },
        );
        Some(id)
    })()
    .unwrap_or(0)
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_QuickPicExif_exifClose(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    id: jint,
) {
    if let Ok(mut registry) = SESSIONS.lock() {
        registry.remove(&id);
    }
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_QuickPicExif_exifGetInfo(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    id: jint,
    key: jint,
) -> jint {
    SESSIONS
        .lock()
        .ok()
        .and_then(|s| s.get(&id).map(|s| s.jpeg.info(key)))
        .unwrap_or(0)
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_QuickPicExif_exifGetValue(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jint,
    tag: jint,
    gps: jboolean,
) -> jobject {
    (|| {
        let sessions = SESSIONS.lock().ok()?;
        let session=sessions.get(&id)?;
        if tag == -1 && gps == 0 {
            let values:Vec<i32>=(0..12).map(|key|session.jpeg.info(key)).collect();
            let array=env.new_int_array(12).ok()?;
            env.set_int_array_region(&array,0,&values).ok()?;
            return Some(array.into_raw());
        }
        let t = session.jpeg.tiff.as_ref()?;
        match t.value(u16::try_from(tag).ok()?, gps != 0)? {
            Value::Integer(n) => env
                .new_object("java/lang/Integer", "(I)V", &[JValue::Int(n)])
                .ok()
                .map(JObject::into_raw),
            Value::Real(n) => env
                .new_object("java/lang/Double", "(D)V", &[JValue::Double(n)])
                .ok()
                .map(JObject::into_raw),
            Value::Text(s) => env.byte_array_from_slice(s).ok().map(|a| a.into_raw()),
        }
    })()
    .unwrap_or(std::ptr::null_mut())
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_QuickPicExif_exifGet3RealValue(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jint,
    tag: jint,
    gps: jboolean,
) -> jdoubleArray {
    (|| {
        let list = SESSIONS
            .lock()
            .ok()?
            .get(&id)?
            .jpeg
            .tiff
            .as_ref()?
            .triple(u16::try_from(tag).ok()?, gps != 0)?;
        let a = env.new_double_array(3).ok()?;
        env.set_double_array_region(&a, 0, &list).ok()?;
        Some(a.into_raw())
    })()
    .unwrap_or(std::ptr::null_mut())
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_QuickPicExif_exifGetThumbnail(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jint,
) -> jbyteArray {
    (|| {
        let sessions = SESSIONS.lock().ok()?;
        let thumb = sessions.get(&id)?.jpeg.tiff.as_ref()?.thumbnail()?;
        env.byte_array_from_slice(thumb).ok().map(|a| a.into_raw())
    })()
    .unwrap_or(std::ptr::null_mut())
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_QuickPicExif_nativeEdit(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jint,
    source: jint,
    degrees: jint,
    cache: JString<'_>,
) -> jboolean {
    (|| {
        let dir: String = env.get_string(&cache).ok()?.into();
        let dir = Path::new(&dir);
        let mut sessions = SESSIONS.lock().ok()?;
        let dst = sessions.get(&id).filter(|s| !s.read_only)?;
        let result = if source == 0 {
            rotate(&dst.fd, degrees, dir)
        } else {
            save(&sessions.get(&source)?.fd, &dst.fd, dir)
        }
        .ok()?;
        sessions.get_mut(&id)?.jpeg = result;
        Some(())
    })()
    .is_some()
    .into()
}
