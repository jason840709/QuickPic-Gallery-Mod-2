//! Rust owns admission, pending order and worker reservations for the image
//! loader. Android threads execute the existing Runnable and FutureTask bodies.
use jni::JNIEnv;
use jni::objects::{GlobalRef, JClass, JIntArray, JObject, JObjectArray};
use jni::sys::{jboolean, jint, jlong, jobject, jobjectArray};
use std::collections::{HashMap, VecDeque};
use std::sync::{Arc, Condvar, Mutex, MutexGuard, OnceLock};
use std::time::{Duration, Instant};

#[derive(Clone, Copy)]
struct Limits {
    core: usize,
    max: usize,
    pending: usize,
}

#[derive(Debug, PartialEq, Eq)]
enum Admission {
    Start,
    Queue,
    DiscardOldest,
}

#[derive(Clone, Copy)]
struct Placement { owner: i64, position: i32 }

#[derive(Clone, Copy)]
struct GridView { owner: i64, first: i32, end: i32, reverse: bool }

impl GridView {
    fn new(owner: i64, first: i32, end: i32, direction: i32) -> Self {
        Self { owner, first, end, reverse: direction < 0 }
    }

    fn rank(self, job: Placement) -> Option<(u8,i64)> {
        if job.owner != self.owner { return None; }
        let (pos, lo, hi) = (i64::from(job.position), i64::from(self.first), i64::from(self.end));
        // ImageGridView has already expanded this range for prefetch.
        (lo..hi).contains(&pos)
            .then_some((0, if self.reverse { hi-1-pos } else { pos-lo }))
    }
}

struct Job<T> { work: T, placement: Option<Placement> }

impl<T> Job<T> {
    fn unplaced(work: T) -> Self { Self { work, placement: None } }
}

struct Pending<T> {
    jobs: VecDeque<Job<T>>,
    grid: Option<GridView>,
    workers: usize,
}

impl<T> Default for Pending<T> {
    fn default() -> Self {
        Self {
            jobs: VecDeque::new(),
            grid: None,
            workers: 0,
        }
    }
}

impl Limits {
    fn admission(self, workers: usize, queued: usize) -> Admission {
        if workers < self.core {
            Admission::Start
        } else if queued < self.pending {
            Admission::Queue
        } else if workers < self.max {
            Admission::Start
        } else {
            Admission::DiscardOldest
        }
    }
}

impl<T> Pending<T> {
    fn prioritize(&mut self) { /* Original FIFO order is preserved. */ }

    fn admission(&self, limits: Limits) -> Admission {
        limits.admission(self.workers, self.jobs.len())
    }
}

struct Pool {
    limits: Limits,
    pending: Mutex<Pending<GlobalRef>>,
    changed: Condvar,
}

fn lock<T>(mutex: &Mutex<T>) -> MutexGuard<'_, T> {
    mutex
        .lock()
        .unwrap_or_else(|poisoned| poisoned.into_inner())
}

#[derive(Default)]
struct Registry {
    next: i64,
    pools: HashMap<i64, Arc<Pool>>,
}

fn registry() -> MutexGuard<'static, Registry> {
    static REGISTRY: OnceLock<Mutex<Registry>> = OnceLock::new();
    lock(REGISTRY.get_or_init(Mutex::default))
}

fn pool(env: &mut JNIEnv<'_>, handle: jlong) -> Option<Arc<Pool>> {
    let result = registry().pools.get(&handle).cloned();
    if result.is_none() {
        super::raise_if_clear(env, "IllegalStateException", "Image scheduler is closed");
    }
    result
}

fn local_front<'local>(
    env: &JNIEnv<'local>,
    state: &mut Pending<GlobalRef>,
) -> jni::errors::Result<Option<JObject<'local>>> {
    let Some(front) = state.jobs.front() else {
        return Ok(None);
    };
    let local = env.new_local_ref(front.work.as_obj())?;
    state.jobs.pop_front();
    Ok(Some(local))
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustImageScheduler_open(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    core: jint,
    max: jint,
    pending: jint,
) -> jlong {
    if core <= 0 || max < core || pending <= 0 {
        return 0;
    }
    let limits = Limits {
        core: core as usize,
        max: max as usize,
        pending: pending as usize,
    };
    let mut pending = Pending::default();
    if pending.jobs.try_reserve(limits.pending).is_err() {
        return 0;
    }
    let mut state = registry();
    let Some(id) = state.next.checked_add(1) else {
        return 0;
    };
    if state.pools.try_reserve(1).is_err() {
        return 0;
    }
    state.next = id;
    state.pools.insert(
        id,
        Arc::new(Pool {
            limits,
            pending: Mutex::new(pending),
            changed: Condvar::new(),
        }),
    );
    id
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustImageScheduler_offer(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
    work: JObject<'_>,
    discarded: JObjectArray<'_>,
) -> jint {
    let Some(pool) = pool(&mut env, handle) else {
        return -1;
    };
    let mut state = lock(&pool.pending);
    match state.admission(pool.limits) {
        Admission::Start => {
            state.workers += 1;
            1
        }
        Admission::Queue => {
            let Ok(reference) = env.new_global_ref(&work) else {
                return -1;
            };
            state.jobs.push_back(Job::unplaced(reference));
            pool.changed.notify_one();
            0
        }
        Admission::DiscardOldest => {
            let Some(front) = state.jobs.front() else {
                return -1;
            };
            if env
                .set_object_array_element(&discarded, 0, front.work.as_obj())
                .is_err()
            {
                return -1;
            }
            state.jobs.pop_front();
            // Android cancels the displaced Future outside this lock. It
            // offers the new task again afterwards, as the old executor did.
            2
        }
    }
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustImageScheduler_reserveIdle(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) -> jboolean {
    let Some(pool) = pool(&mut env, handle) else {
        return 0;
    };
    let mut state = lock(&pool.pending);
    if state.workers >= pool.limits.core {
        return 0;
    }
    state.workers += 1;
    1
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustImageScheduler_offerBatch(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
    jobs: JObjectArray<'_>,
    count: jint,
    starts: JObjectArray<'_>,
    discarded: JObjectArray<'_>,
) -> jint {
    offer_batch(env, handle, jobs, count, starts, discarded, None)
}

const MAX_BATCH: usize = 128;

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustImageScheduler_offerViewportBatch(
    env: JNIEnv<'_>, _: JClass<'_>, handle: jlong, jobs: JObjectArray<'_>,
    count: jint, starts: JObjectArray<'_>, discarded: JObjectArray<'_>,
    owner: jlong, positions: JIntArray<'_>,
) -> jint {
    if !(0..=MAX_BATCH as jint).contains(&count) || env.get_array_length(&positions).unwrap_or(-1) < count {
        return -1;
    }
    let mut pos = [0; MAX_BATCH];
    if env.get_int_array_region(&positions, 0, &mut pos[..count as usize]).is_err() { return -1; }
    offer_batch(env, handle, jobs, count, starts, discarded, Some((owner, &pos)))
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustImageScheduler_enterViewport(
    mut env: JNIEnv<'_>, _: JClass<'_>, handle: jlong, owner: jlong,
    first: jint, end: jint, direction: jint,
) -> jobjectArray {
    let Some(pool) = pool(&mut env, handle) else { return std::ptr::null_mut(); };
    if first < 0 || end <= first { return std::ptr::null_mut(); }
    let mut state = lock(&pool.pending);
    state.grid = Some(GridView::new(owner, first, end, direction));
    // Range changes only describe prefetch. Original cancellation is explicit drain().
    std::ptr::null_mut()
}

fn offer_batch(
    mut env: JNIEnv<'_>, handle: jlong, jobs: JObjectArray<'_>, count: jint,
    starts: JObjectArray<'_>, discarded: JObjectArray<'_>, viewport: Option<(i64, &[i32])>,
) -> jint {
    let Some(pool) = pool(&mut env, handle) else {
        return -1;
    };
    if !(0..=MAX_BATCH as jint).contains(&count)
        || [&jobs, &starts, &discarded]
            .iter()
            .any(|array| env.get_array_length(*array).unwrap_or(-1) < count)
    {
        return -1;
    }
    // Attach every input before taking the queue lock. Java's reference
    // table can block independently of this pool, including at GC safepoints.
    let mut prepared = Vec::new();
    if prepared.try_reserve_exact(count as usize).is_err() {
        return -1;
    }
    for index in 0..count {
        let Ok(local) = env.get_object_array_element(&jobs, index) else {
            return -1;
        };
        let local = env.auto_local(local);
        if local.is_null() {
            return -1;
        }
        let Ok(reference) = env.new_global_ref(&local) else {
            return -1;
        };
        prepared.push(reference);
    }

    let mut incoming = [0; MAX_BATCH];
    let (mut head, mut tail) = (0, 0);
    let mut state = lock(&pool.pending);
    let mut workers = state.workers;
    let mut remove_old = 0;
    let (mut to_start, mut removed) = (0, 0);
    for (index, job) in prepared.iter().enumerate() {
        let queued = state.jobs.len() - remove_old + (tail - head);
        match pool.limits.admission(workers, queued) {
            Admission::Start => {
                if env
                    .set_object_array_element(&starts, to_start, job.as_obj())
                    .is_err()
                {
                    return -1;
                }
                workers += 1;
                to_start += 1;
                continue;
            }
            Admission::Queue => {}
            Admission::DiscardOldest => {
                let oldest = if let Some(oldest) = state.jobs.get(remove_old) {
                    remove_old += 1;
                    &oldest.work
                } else {
                    if head == tail {
                        return -1;
                    }
                    let retired = &prepared[incoming[head]];
                    head += 1;
                    retired
                };
                if env
                    .set_object_array_element(&discarded, removed, oldest.as_obj())
                    .is_err()
                {
                    return -1;
                }
                removed += 1;
            }
        }
        incoming[tail] = index;
        tail += 1;
    }
    let mut retired = Vec::new();
    if retired.try_reserve_exact(remove_old).is_err() {
        return -1;
    }
    // Output arrays must be ready before mutating the original queue. Move
    // only the surviving pending jobs, then release references off-lock.
    retired.extend(state.jobs.drain(..remove_old));
    let wake_workers = head != tail;
    for &index in &incoming[head..tail] {
        let placement = viewport.and_then(|(owner, positions)| {
            let position = positions[index];
            (position >= 0).then_some(Placement { owner, position })
        });
        state.jobs.push_back(Job { work: prepared[index].clone(), placement });
    }
    state.workers = workers;
    if viewport.is_some() { state.prioritize(); }
    if wake_workers {
        pool.changed.notify_all();
    }
    drop(state);
    drop(retired);
    drop(prepared);
    to_start
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustImageScheduler_drain(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) -> jobjectArray {
    let Some(pool) = pool(&mut env, handle) else {
        return std::ptr::null_mut();
    };
    let mut state = lock(&pool.pending);
    let Ok(result) = env.new_object_array(
        state.jobs.len() as jint,
        "java/lang/Runnable",
        JObject::null(),
    ) else {
        return std::ptr::null_mut();
    };
    for (index, job) in state.jobs.iter().enumerate() {
        if env
            .set_object_array_element(&result, index as jint, job.work.as_obj())
            .is_err()
        {
            return std::ptr::null_mut();
        }
    }
    state.jobs.clear();
    result.into_raw()
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustImageScheduler_take(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) -> jobject {
    let Some(pool) = pool(&mut env, handle) else {
        return JObject::null().into_raw();
    };
    let mut state = lock(&pool.pending);
    let mut idle_deadline = None;
    loop {
        match local_front(&env, &mut state) {
            Ok(Some(job)) => return job.into_raw(),
            Err(_) => return JObject::null().into_raw(), // Java's worker failure path surrenders its slot.
            Ok(None) => {}
        }
        if state.workers > pool.limits.core {
            let deadline =
                *idle_deadline.get_or_insert_with(|| Instant::now() + Duration::from_secs(10));
            let remaining = deadline.saturating_duration_since(Instant::now());
            if remaining.is_zero() {
                state.workers -= 1;
                return JObject::null().into_raw();
            }
            let (next, _) = pool
                .changed
                .wait_timeout(state, remaining)
                .unwrap_or_else(|poisoned| poisoned.into_inner());
            state = next;
        } else {
            idle_deadline = None;
            state = pool
                .changed
                .wait(state)
                .unwrap_or_else(|poisoned| poisoned.into_inner());
        }
    }
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustImageScheduler_abandon(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) {
    if let Some(pool) = pool(&mut env, handle) {
        let mut state = lock(&pool.pending);
        state.workers = state.workers.saturating_sub(1);
        pool.changed.notify_all();
    }
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustImageScheduler_replacement(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) -> jobject {
    let Some(pool) = pool(&mut env, handle) else {
        return JObject::null().into_raw();
    };
    let mut state = lock(&pool.pending);
    state.workers = state.workers.saturating_sub(1);
    if state.workers >= pool.limits.core {
        return JObject::null().into_raw();
    }
    match local_front(&env, &mut state) {
        Ok(Some(job)) => {
            state.workers += 1;
            job.into_raw()
        }
        _ => JObject::null().into_raw(),
    }
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustImageScheduler_close(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) {
    let removed = registry().pools.remove(&handle);
    drop(removed);
}

#[cfg(test)]
mod tests {
    use super::{Admission, Job, Limits, Pending};

    #[test]
    fn grid_viewport_prioritizes_expanded_window_and_cancels_all_other_jobs() {
        use super::{GridView, Placement};
        let view = GridView::new(2, 30, 40, -1);
        let placements = [(2, 30), (2, 39), (2, 42), (2, 22), (2, 60), (1, 35)];
        let mut surviving: Vec<_> = placements.into_iter()
            .filter_map(|(owner, position)| view.rank(Placement { owner, position }).map(|rank| (rank, position)))
            .collect();
        surviving.sort();
        assert_eq!(surviving.into_iter().map(|(_, p)| p).collect::<Vec<_>>(), [39, 30]);
    }

    #[test]
    fn admits_core_then_queue_then_overflow_and_rejects_oldest_at_capacity() {
        let limits = Limits {
            core: 3,
            max: 4,
            pending: 8,
        };
        let mut queue = Pending::default();
        for _ in 0..3 {
            assert_eq!(queue.admission(limits), Admission::Start);
            queue.workers += 1;
        }
        for item in 0..8 {
            assert_eq!(queue.admission(limits), Admission::Queue);
            queue.jobs.push_back(Job::unplaced(item));
        }
        assert_eq!(queue.admission(limits), Admission::Start);
        queue.workers += 1;
        assert_eq!(queue.admission(limits), Admission::DiscardOldest);
        assert_eq!(queue.jobs.pop_front().map(|x| x.work), Some(0));
        assert_eq!(queue.admission(limits), Admission::Queue);
        queue.jobs.push_back(Job::unplaced(8));
        assert_eq!(
            queue.jobs.into_iter().map(|job| job.work).collect::<Vec<_>>(),
            (1..=8).collect::<Vec<_>>()
        );
    }
}
