//! Clean production boundary. No Java callbacks or retained JNI pointers.
mod eink;
mod library;
mod local_source;
#[cfg(test)]
mod tests;
mod thumbs;
mod viewer;
mod wire;

use jni::{
    JNIEnv,
    objects::{JByteBuffer, JClass},
};
use std::{
    collections::HashMap,
    panic::{AssertUnwindSafe, catch_unwind},
    path::PathBuf,
    sync::{
        Arc, Condvar, Mutex, OnceLock,
        atomic::{AtomicBool, AtomicU64, Ordering},
    },
    time::{Duration, Instant},
};
use wire::*;

#[unsafe(no_mangle)]
pub extern "system" fn Java_io_quickpic_eink_core_NativeCore_tapZone(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    layout: i32,
    reversed: jni::sys::jboolean,
    x: i32,
    y: i32,
) -> i32 {
    if !(0..=10_000).contains(&x) || !(0..=10_000).contains(&y) {
        return 0;
    }
    viewer::tap(layout as u64, reversed != 0, x as u64, y as u64)
}

const LIB: i32 = 1;
const THUMBS: i32 = 2;
const VIEWER: i32 = 3;
const MAX_DIRECT: usize = 96 * 1024 * 1024;

struct Life {
    alive: AtomicBool,
    epoch: AtomicU64,
}
struct Entry {
    parent: i64,
    flag: AtomicBool,
    life: Arc<Life>,
    state: State,
    wake: Condvar,
    bands: Mutex<HashMap<i64, eink::BandJob>>,
}
enum State {
    Library(Mutex<library::LibrarySession>),
    Thumbs(Mutex<thumbs::ThumbnailController>),
    Viewer(Mutex<viewer::ViewerSession>),
}
impl Entry {
    fn new(parent: i64, life: Arc<Life>, state: State) -> Self {
        Self {
            parent,
            life,
            state,
            flag: AtomicBool::new(true),
            wake: Condvar::new(),
            bands: Mutex::default(),
        }
    }
    fn live(&self) -> bool {
        self.flag.load(Ordering::Acquire) && self.life.alive.load(Ordering::Acquire)
    }
    fn epoch(&self) -> u64 {
        self.life.epoch.load(Ordering::Acquire)
    }
}
#[derive(Default)]
struct Registry {
    next: i64,
    entries: HashMap<i64, Arc<Entry>>,
}
fn registry() -> &'static Mutex<Registry> {
    static REG: OnceLock<Mutex<Registry>> = OnceLock::new();
    REG.get_or_init(Mutex::default)
}
fn get(id: i64) -> Result<Arc<Entry>> {
    let e = registry()
        .lock()
        .map_err(|_| IO_ERROR)?
        .entries
        .get(&id)
        .cloned()
        .ok_or(CLOSED)?;
    if !e.live() {
        return Err(CLOSED);
    }
    Ok(e)
}
fn close(id: i64) -> Result<i32> {
    let mut r = registry().lock().map_err(|_| IO_ERROR)?;
    if let Some(e) = r.entries.remove(&id) {
        e.flag.store(false, Ordering::Release);
        if e.parent == 0 {
            e.life.alive.store(false, Ordering::Release);
            r.entries.retain(|_, c| c.parent != id);
        }
        e.wake.notify_all();
    }
    Ok(OK)
}
fn open(kind: i32, parent: i64, p: Packet<'_>, out: &mut [u8]) -> Result<i64> {
    let entry = match kind {
        LIB if parent == 0 => {
            if p.kind != 10 || p.count != 0 || !(8..=4096).contains(&p.body.len()) {
                return Err(BAD_PACKET);
            }
            let scope = u64_at(p.body, 0)?;
            if scope == 0 {
                return Err(BAD_PACKET);
            }
            let name = std::str::from_utf8(&p.body[8..]).map_err(|_| BAD_PACKET)?;
            let path = PathBuf::from(name);
            if !name.is_empty()
                && (!path.is_absolute()
                    || name.contains('\0')
                    || name.split('/').any(|s| s == ".." || s == ".")
                    || !name.ends_with("/qpc-library-v1.bin"))
            {
                return Err(BAD_PACKET);
            }
            let code = commands(out, 1, &[]);
            if code != OK {
                return Err(code);
            }
            Entry::new(
                parent,
                Arc::new(Life {
                    alive: AtomicBool::new(true),
                    epoch: AtomicU64::new(1),
                }),
                State::Library(Mutex::new(library::LibrarySession::new(path, scope))),
            )
        }
        THUMBS | VIEWER if parent > 0 => {
            let lib = get(parent)?;
            let State::Library(l) = &lib.state else {
                return Err(BAD_PACKET);
            };
            let state = if kind == THUMBS {
                let w = p.words(11, 1)?;
                if !(64 * 1024..=48 * 1024 * 1024).contains(&w[0]) {
                    return Err(BAD_PACKET);
                }
                let code = commands(out, 0, &[]);
                if code != OK {
                    return Err(code);
                }
                State::Thumbs(Mutex::new(thumbs::ThumbnailController::new(
                    lib.epoch(),
                    w[0],
                )))
            } else {
                if p.kind != 12 || p.count > 4 || p.body.len() != 72 + p.count * 32 {
                    return Err(BAD_PACKET);
                }
                let w: Vec<_> = p.body[..72]
                    .chunks_exact(8)
                    .map(|b| u64::from_le_bytes(b.try_into().unwrap()))
                    .collect();
                let lib_state = l.lock().map_err(|_| IO_ERROR)?;
                let mut v = viewer::ViewerSession::new(
                    lib_state.epoch,
                    p.rev,
                    lib_state.pages(w[0], p.rev)?,
                    w[1],
                    &w[3..],
                )?;
                drop(lib_state);
                let mut hints = Vec::new();
                for i in 0..p.count {
                    let off = 72 + i * 32;
                    let f = u64_at(p.body, off + 24)?;
                    if f == 0 {
                        return Err(BAD_PACKET);
                    }
                    hints.push((Item::read(p.body, off)?, f));
                }
                let ops = v.initial(w[2], &hints);
                let code = commands(out, p.rev, &ops);
                if code != OK {
                    return Err(code);
                }
                State::Viewer(Mutex::new(v))
            };
            Entry::new(parent, Arc::clone(&lib.life), state)
        }
        _ => return Err(BAD_PACKET),
    };
    let mut r = registry().lock().map_err(|_| IO_ERROR)?;
    if parent != 0 && !r.entries.contains_key(&parent) {
        return Err(CLOSED);
    }
    r.next = r.next.checked_add(1).ok_or(UNSUPPORTED)?;
    let result = r.next;
    r.entries.insert(result, Arc::new(entry));
    Ok(result)
}
fn library_submit(h: i64, p: Packet<'_>) -> Result<i32> {
    let e = get(h)?;
    let State::Library(l) = &e.state else {
        return Err(BAD_PACKET);
    };
    let mut l = l.lock().map_err(|_| IO_ERROR)?;
    let result = l.submit(p);
    e.life.epoch.store(l.epoch, Ordering::Release);
    e.wake.notify_all();
    result.map(|()| OK)
}
fn library_poll(h: i64, after: u64, wait: i32, out: &mut [u8]) -> Result<i32> {
    if out.len() < HEADER || !(0..=1000).contains(&wait) {
        return Err(BAD_PACKET);
    }
    let e = get(h)?;
    let State::Library(l) = &e.state else {
        return Err(BAD_PACKET);
    };
    let mut l = l.lock().map_err(|_| IO_ERROR)?;
    let deadline = Instant::now() + Duration::from_millis(wait as u64);
    loop {
        if !e.live() {
            return Err(CLOSED);
        }
        let code = l.poll(after, out);
        if code != EMPTY || Instant::now() >= deadline {
            return Ok(code);
        }
        let duration = deadline
            .saturating_duration_since(Instant::now())
            .min(Duration::from_millis(16));
        l = e.wake.wait_timeout(l, duration).map_err(|_| IO_ERROR)?.0;
    }
}
fn thumb_step(h: i64, p: Packet<'_>, out: &mut [u8], done: bool) -> Result<i32> {
    let e = get(h)?;
    let State::Thumbs(t) = &e.state else {
        return Err(BAD_PACKET);
    };
    let mut t = t.lock().map_err(|_| IO_ERROR)?;
    if e.epoch() != t.epoch {
        return Err(STALE);
    }
    let rev = p.rev;
    let mut next = t.clone();
    let ops = if done {
        next.done(Completion::batch(&p)?)
    } else {
        next.window(p)?
    };
    let code = commands(out, rev, &ops);
    if code == OK {
        *t = next;
    }
    Ok(code)
}
fn viewer_step(h: i64, event: i32, p: Packet<'_>, out: &mut [u8]) -> Result<i32> {
    let e = get(h)?;
    let State::Viewer(v) = &e.state else {
        return Err(BAD_PACKET);
    };
    let mut v = v.lock().map_err(|_| IO_ERROR)?;
    if e.epoch() != v.epoch || v.revision != p.rev {
        return Err(STALE);
    }
    let mut next = v.clone();
    let ops = next.step(event, p)?;
    let code = commands(out, v.revision, &ops);
    if code == OK {
        *v = next;
    }
    Ok(code)
}
fn resample(
    h: i64,
    job: i64,
    op: i32,
    p: Packet<'_>,
    src: &[u8],
    dst: &mut [u8],
    out: &mut [u8],
) -> Result<i32> {
    if job <= 0 || out.len() < HEADER {
        return Err(BAD_PACKET);
    }
    let e = get(h)?;
    let State::Viewer(v) = &e.state else {
        return Err(BAD_PACKET);
    };
    let is_current = || -> Result<bool> {
        let v = v.lock().map_err(|_| IO_ERROR)?;
        Ok(e.epoch() == v.epoch && v.owns_job(job as u64))
    };
    if op != eink::ABORT && !is_current()? {
        e.bands.lock().map_err(|_| IO_ERROR)?.remove(&job);
        return Err(STALE);
    }
    let required = commands_eink(out, 0, 0, 0);
    if required != OK {
        return Ok(required);
    }
    if op == eink::WHOLE {
        let plan = eink::Plan::parse(p)?;
        eink::whole(plan, src, dst)?;
        if !e.live() {
            return Err(CLOSED);
        }
        if !is_current()? {
            return Err(STALE);
        }
        return Ok(commands_eink(out, plan.sh, 0, plan.dh));
    }
    let mut bands = e.bands.lock().map_err(|_| IO_ERROR)?;
    match op {
        eink::BEGIN => {
            let p = eink::Plan::parse(p)?;
            if bands.contains_key(&job) {
                return Err(STALE);
            }
            if bands.len() >= 2 {
                return Err(UNSUPPORTED);
            }
            bands.insert(job, eink::BandJob::begin(p)?);
            Ok(commands_eink(out, 0, p.band.min(p.sh), 0))
        }
        eink::BAND => {
            let w = p.words(51, 2)?;
            let b = bands.get_mut(&job).ok_or(STALE)?;
            let result = b.append(
                usize::try_from(w[0]).map_err(|_| BAD_PACKET)?,
                usize::try_from(w[1]).map_err(|_| BAD_PACKET)?,
                src,
            );
            if let Err(c) = result {
                if c != BAD_PACKET {
                    bands.remove(&job);
                }
                return Err(c);
            }
            if !e.live() {
                bands.remove(&job);
                return Err(CLOSED);
            }
            Ok(commands_eink(
                out,
                b.next,
                b.p.band.min(b.p.sh - b.next),
                if b.ready() { b.p.dh } else { 0 },
            ))
        }
        eink::END => {
            p.words(51, 0)?;
            let b = bands.get(&job).ok_or(STALE)?;
            b.finish(dst)?;
            let (sh, dh) = (b.p.sh, b.p.dh);
            bands.remove(&job);
            if !e.live() {
                return Err(CLOSED);
            }
            Ok(commands_eink(out, sh, 0, dh))
        }
        eink::ABORT => {
            p.words(51, 0)?;
            bands.remove(&job);
            Ok(OK)
        }
        _ => Err(BAD_PACKET),
    }
}
fn commands_eink(out: &mut [u8], next: usize, count: usize, done: usize) -> i32 {
    output(
        out,
        52,
        3,
        0,
        0,
        &words(&[next as u64, count as u64, done as u64]),
    )
}

#[derive(Clone, Copy)]
struct Direct {
    ptr: *mut u8,
    len: usize,
}
impl Direct {
    fn from(env: &JNIEnv<'_>, b: &JByteBuffer<'_>, optional: bool) -> Result<Self> {
        if b.is_null() && optional {
            return Ok(Self {
                ptr: std::ptr::NonNull::<u8>::dangling().as_ptr(),
                len: 0,
            });
        }
        let ptr = env.get_direct_buffer_address(b).map_err(|_| BAD_PACKET)?;
        let len = env.get_direct_buffer_capacity(b).map_err(|_| BAD_PACKET)?;
        if ptr.is_null() || len > MAX_DIRECT || (ptr as usize).checked_add(len).is_none() {
            return Err(BAD_PACKET);
        }
        Ok(Self { ptr, len })
    }
    fn overlaps(self, b: Self) -> bool {
        self.len != 0
            && b.len != 0
            && (self.ptr as usize) < b.ptr as usize + b.len
            && (b.ptr as usize) < self.ptr as usize + self.len
    }
}
fn io(
    env: &JNIEnv<'_>,
    i: &JByteBuffer<'_>,
    o: &JByteBuffer<'_>,
    f: impl FnOnce(Packet<'_>, &mut [u8]) -> Result<i64>,
) -> Result<i64> {
    let i = Direct::from(env, i, false)?;
    let o = Direct::from(env, o, false)?;
    if i.overlaps(o) || o.len < HEADER {
        return Err(BAD_PACKET);
    }
    // SAFETY: JNI validated each direct region; Java serializes access and we reject aliasing.
    unsafe {
        f(
            Packet::read(std::slice::from_raw_parts(i.ptr, i.len))?,
            std::slice::from_raw_parts_mut(o.ptr, o.len),
        )
    }
}
fn boundary(f: impl FnOnce() -> Result<i32>) -> i32 {
    catch_unwind(AssertUnwindSafe(f))
        .unwrap_or(Err(IO_ERROR))
        .unwrap_or_else(|x| x)
}
#[unsafe(no_mangle)]
extern "system" fn Java_io_quickpic_eink_core_NativeCore_open(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    k: i32,
    p: i64,
    i: JByteBuffer<'_>,
    o: JByteBuffer<'_>,
) -> i64 {
    catch_unwind(AssertUnwindSafe(|| {
        io(&env, &i, &o, |i, o| open(k, p, i, o))
    }))
    .unwrap_or(Err(IO_ERROR))
    .unwrap_or_else(i64::from)
}
#[unsafe(no_mangle)]
extern "system" fn Java_io_quickpic_eink_core_NativeCore_close(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    h: i64,
) -> i32 {
    boundary(|| close(h))
}
#[unsafe(no_mangle)]
extern "system" fn Java_io_quickpic_eink_core_NativeCore_librarySubmit(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    h: i64,
    i: JByteBuffer<'_>,
) -> i32 {
    boundary(|| {
        let b = Direct::from(&env, &i, false)?;
        // SAFETY: live direct buffer, caller does not write during this borrowed call.
        library_submit(
            h,
            Packet::read(unsafe { std::slice::from_raw_parts(b.ptr, b.len) })?,
        )
    })
}
#[unsafe(no_mangle)]
extern "system" fn Java_io_quickpic_eink_core_NativeCore_libraryPoll(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    h: i64,
    after: i64,
    wait: i32,
    o: JByteBuffer<'_>,
) -> i32 {
    boundary(|| {
        let b = Direct::from(&env, &o, false)?;
        // SAFETY: live direct buffer, exclusively written in this call.
        library_poll(h, after as u64, wait, unsafe {
            std::slice::from_raw_parts_mut(b.ptr, b.len)
        })
    })
}
#[unsafe(no_mangle)]
extern "system" fn Java_io_quickpic_eink_core_NativeCore_thumbWindow(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    h: i64,
    i: JByteBuffer<'_>,
    o: JByteBuffer<'_>,
) -> i32 {
    boundary(|| {
        io(&env, &i, &o, |i, o| {
            thumb_step(h, i, o, false).map(i64::from)
        })
        .map(|x| x as i32)
    })
}
#[unsafe(no_mangle)]
extern "system" fn Java_io_quickpic_eink_core_NativeCore_thumbDone(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    h: i64,
    i: JByteBuffer<'_>,
    o: JByteBuffer<'_>,
) -> i32 {
    boundary(|| {
        io(&env, &i, &o, |i, o| {
            thumb_step(h, i, o, true).map(i64::from)
        })
        .map(|x| x as i32)
    })
}
#[unsafe(no_mangle)]
extern "system" fn Java_io_quickpic_eink_core_NativeCore_viewerStep(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    h: i64,
    event: i32,
    i: JByteBuffer<'_>,
    o: JByteBuffer<'_>,
) -> i32 {
    boundary(|| {
        io(&env, &i, &o, |i, o| {
            viewer_step(h, event, i, o).map(i64::from)
        })
        .map(|x| x as i32)
    })
}
#[unsafe(no_mangle)]
extern "system" fn Java_io_quickpic_eink_core_NativeCore_resample(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    h: i64,
    job: i64,
    op: i32,
    p: JByteBuffer<'_>,
    src: JByteBuffer<'_>,
    dst: JByteBuffer<'_>,
    out: JByteBuffer<'_>,
) -> i32 {
    boundary(|| {
        let p = Direct::from(&env, &p, false)?;
        let src = Direct::from(&env, &src, true)?;
        let dst = Direct::from(&env, &dst, true)?;
        let out = Direct::from(&env, &out, false)?;
        if dst.overlaps(p)
            || dst.overlaps(src)
            || dst.overlaps(out)
            || out.overlaps(p)
            || out.overlaps(src)
        {
            return Err(BAD_PACKET);
        }
        // SAFETY: JNI regions are call-scoped; writable ranges do not overlap any other used range.
        unsafe {
            resample(
                h,
                job,
                op,
                Packet::read(std::slice::from_raw_parts(p.ptr, p.len))?,
                std::slice::from_raw_parts(src.ptr, src.len),
                std::slice::from_raw_parts_mut(dst.ptr, dst.len),
                std::slice::from_raw_parts_mut(out.ptr, out.len),
            )
        }
    })
}
