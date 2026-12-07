//! Native scalar/identity owners. No strong Java object/URI/Host reference.
//! Java's existing object graph controls cell lifetime; these weak globals are
//! used only for native resource collection, never the Host liveness decision.
use jni::JNIEnv;
use jni::objects::{JObject, WeakRef};
use std::collections::{HashMap, VecDeque};
use std::sync::atomic::{AtomicU64, Ordering};
use std::sync::{Arc, Mutex, OnceLock};

#[derive(Clone, Copy, PartialEq, Eq)]
pub enum Kind {
    State,
    Pending,
    Watch,
}
#[derive(Default)]
pub struct Data {
    pub pending: u64,
    pub committing: bool,
    pub generation: i64,
    pub index: i32,
    pub base_index: i32,
    pub completion: bool,
    pub captured_generation: i64,
}
pub struct Owner {
    pub id: u64,
    pub kind: Kind,
    weak: WeakRef,
    identity: i32,
    pub data: Mutex<Data>,
}
#[derive(Default)]
struct Registry {
    cells: HashMap<u64, Arc<Owner>>,
    sweep: VecDeque<u64>,
    identities: HashMap<i32, Vec<u64>>,
}
static REGISTRY: OnceLock<Mutex<Registry>> = OnceLock::new();
static NEXT: AtomicU64 = AtomicU64::new(1);
static EVENTS: AtomicU64 = AtomicU64::new(0);
static ALLOCATIONS: AtomicU64 = AtomicU64::new(0);
fn registry() -> &'static Mutex<Registry> {
    REGISTRY.get_or_init(|| Mutex::new(Registry::default()))
}

pub fn get(id: u64) -> Option<Arc<Owner>> {
    registry().lock().ok()?.cells.get(&id).cloned()
}
/// Canonical publication also covers two native entries that both read the
/// initially-zero Java token. Scalar initialization occurs before publication;
/// Pending/Watch retain their original Java State link, so no seeding cycle.
pub fn allocate(
    env: &JNIEnv<'_>,
    object: &JObject<'_>,
    kind: Kind,
    identity: i32,
    initial: Data,
) -> jni::errors::Result<Arc<Owner>> {
    // Reclamation also follows allocation, so repeated short-lived Hosts
    // (State + Pending per event) cannot outgrow a one-cell/event sweep rate.
    if ALLOCATIONS
        .fetch_add(1, Ordering::Relaxed)
        .is_multiple_of(8)
    {
        sweep(env, 16)?;
    }
    let weak = env
        .new_weak_ref(object)?
        .ok_or(jni::errors::Error::NullPtr("native owner weak reference"))?;
    let id = NEXT
        .try_update(Ordering::Relaxed, Ordering::Relaxed, |n| n.checked_add(1))
        .map_err(|_| jni::errors::Error::NullPtr("native owner token exhausted"))?;
    let candidate = Arc::new(Owner {
        id,
        kind,
        weak,
        identity,
        data: Mutex::new(initial),
    });
    loop {
        let (ids, owners) = {
            let r = registry()
                .lock()
                .map_err(|_| jni::errors::Error::NullPtr("native owner registry poisoned"))?;
            let ids = r.identities.get(&identity).cloned().unwrap_or_default();
            let owners = ids
                .iter()
                .filter_map(|id| r.cells.get(id).cloned())
                .collect::<Vec<_>>();
            (ids, owners)
        };
        // Pure VM identity checks outside every registry/data lock. A hash
        // collision never merges different Java objects or equals() keys.
        let mut found = None;
        for owner in owners {
            if owner.weak.is_same_object(env, object)? {
                if owner.kind != kind {
                    return Err(jni::errors::Error::NullPtr("native owner kind mismatch"));
                }
                found = Some(owner);
                break;
            }
        }
        let mut r = registry()
            .lock()
            .map_err(|_| jni::errors::Error::NullPtr("native owner registry poisoned"))?;
        if r.identities
            .get(&identity)
            .map(Vec::as_slice)
            .unwrap_or(&[])
            != ids.as_slice()
        {
            continue;
        }
        if let Some(owner) = found {
            return Ok(owner);
        }
        r.cells.insert(id, candidate.clone());
        r.identities.entry(identity).or_default().push(id);
        r.sweep.push_back(id);
        return Ok(candidate);
    }
}
pub fn sweep(env: &JNIEnv<'_>, budget: usize) -> jni::errors::Result<usize> {
    let available = registry()
        .lock()
        .map_err(|_| jni::errors::Error::NullPtr("owner sweep poisoned"))?
        .sweep
        .len();
    for _ in 0..budget.min(available) {
        let next = {
            let mut r = registry()
                .lock()
                .map_err(|_| jni::errors::Error::NullPtr("owner sweep poisoned"))?;
            r.sweep
                .pop_front()
                .and_then(|id| r.cells.get(&id).cloned().map(|owner| (id, owner)))
        };
        let Some((id, owner)) = next else {
            continue;
        };
        // No registry/data lock spans even this pure VM weak check. It does not
        // promote the owner to a strong local reference or execute Java callbacks.
        let dead = owner.weak.is_garbage_collected(env)?;
        let mut r = registry()
            .lock()
            .map_err(|_| jni::errors::Error::NullPtr("owner sweep poisoned"))?;
        if dead {
            r.cells.remove(&id);
            if let Some(ids) = r.identities.get_mut(&owner.identity) {
                ids.retain(|candidate| *candidate != id);
                if ids.is_empty() {
                    r.identities.remove(&owner.identity);
                }
            }
        } else if r.cells.contains_key(&id) {
            r.sweep.push_back(id);
        }
    }
    Ok(registry()
        .lock()
        .map_err(|_| jni::errors::Error::NullPtr("owner count poisoned"))?
        .cells
        .len())
}
pub fn incremental(env: &JNIEnv<'_>) -> jni::errors::Result<()> {
    if EVENTS.fetch_add(1, Ordering::Relaxed).is_multiple_of(16) {
        let _remaining = sweep(env, 16)?;
    }
    Ok(())
}

pub fn count() -> jni::errors::Result<usize> {
    Ok(registry()
        .lock()
        .map_err(|_| jni::errors::Error::NullPtr("owner count poisoned"))?
        .cells
        .len())
}
