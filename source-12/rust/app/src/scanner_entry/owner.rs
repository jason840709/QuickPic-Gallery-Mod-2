use super::jni_support::{Failure, Global, PendingGlobal, Result, Scope};
use jni::JNIEnv;
use jni::objects::{JClass, JMethodID, JObject, JStaticMethodID, JValue};
use std::alloc::{Layout, alloc, dealloc};
use std::collections::HashMap;
use std::ptr::NonNull;
use std::sync::atomic::{AtomicBool, AtomicIsize, AtomicUsize, Ordering, fence};
use std::sync::{Mutex, OnceLock};

pub(crate) type Extensions = HashMap<Vec<u16>, u16>;
struct Immutable {
    refs: AtomicUsize,
    values: Extensions,
}
pub(crate) struct ExtensionRef(NonNull<Immutable>);
// SAFETY: the private payload never mutates after publication; each owning ref
// keeps it allocated, and only the atomic count is modified across threads.
unsafe impl Send for ExtensionRef {}
// SAFETY: shared access exposes only immutable UTF16 data, with a live owner.
unsafe impl Sync for ExtensionRef {}
pub(crate) static EXT_LIVE: AtomicIsize = AtomicIsize::new(0);
pub(crate) static ENTRY_LIVE: AtomicIsize = AtomicIsize::new(0);
#[cfg(test)]
static FAIL_ALLOCATION: AtomicBool = AtomicBool::new(false);
fn allocate(layout: Layout) -> *mut u8 {
    #[cfg(test)]
    if FAIL_ALLOCATION.swap(false, Ordering::SeqCst) {
        return std::ptr::null_mut();
    }
    // SAFETY: the caller uses this exact nonzero Layout for initialization/free.
    unsafe { alloc(layout) }
}
fn increment(count: &AtomicUsize) -> Result<()> {
    let mut current = count.load(Ordering::Relaxed);
    loop {
        let next = current.checked_add(1).ok_or(Failure::Allocation)?;
        if current == 0 {
            return Err(Failure::Internal);
        }
        match count.compare_exchange_weak(current, next, Ordering::Relaxed, Ordering::Relaxed) {
            Ok(_) => return Ok(()),
            Err(value) => current = value,
        }
    }
}
impl ExtensionRef {
    pub(crate) fn new(values: Extensions) -> Result<Self> {
        let pointer = NonNull::new(allocate(Layout::new::<Immutable>()).cast::<Immutable>())
            .ok_or(Failure::Allocation)?;
        // SAFETY: freshly allocated aligned storage is initialized exactly once.
        unsafe {
            pointer.as_ptr().write(Immutable {
                refs: AtomicUsize::new(1),
                values,
            });
        }
        EXT_LIVE.fetch_add(1, Ordering::Relaxed);
        Ok(Self(pointer))
    }
    pub(crate) fn try_clone(&self) -> Result<Self> {
        // SAFETY: self owns a live reference throughout the count increment.
        increment(unsafe { &self.0.as_ref().refs })?;
        Ok(Self(self.0))
    }
    pub(crate) fn values(&self) -> &Extensions {
        // SAFETY: this owning reference protects the immutable payload.
        unsafe { &self.0.as_ref().values }
    }
}
impl Drop for ExtensionRef {
    fn drop(&mut self) {
        // SAFETY: self owns a live count. A zero result makes this the unique
        // last owner; no view can survive without its own counted reference.
        if unsafe { self.0.as_ref().refs.fetch_sub(1, Ordering::Release) } != 1 {
            return;
        }
        fence(Ordering::Acquire);
        // SAFETY: unique last owner drops and frees using the identical Layout.
        unsafe {
            std::ptr::drop_in_place(self.0.as_ptr());
            dealloc(self.0.as_ptr().cast(), Layout::new::<Immutable>());
        }
        EXT_LIVE.fetch_sub(1, Ordering::Relaxed);
    }
}
pub(crate) struct Binding {
    pub(crate) method: Global,
    pub(crate) class: Global,
    pub(crate) id: JMethodID,
    pub(crate) reflection: Option<(Global, JStaticMethodID)>,
    pub(crate) folder_batch: Option<JStaticMethodID>,
}
impl Binding {
    pub(crate) fn new(
        env: &mut JNIEnv<'_>,
        scope: &Scope,
        helper: &JClass<'_>,
        owner: &JClass<'_>,
        method: &JObject<'_>,
    ) -> Result<Self> {
        let class = env
            .call_method(method, "getDeclaringClass", "()Ljava/lang/Class;", &[])?
            .l()?;
        let raw = env.get_native_interface();
        // SAFETY: original Java validation proved nonstatic void(char,int,long,String);
        // method is a live reflected Method and its class is rooted during binding.
        let id = unsafe {
            ((**raw).FromReflectedMethod.ok_or(Failure::Internal)?)(raw, method.as_raw())
        };
        if id.is_null() {
            return Err(Failure::Java);
        }
        let direct = env
            .call_static_method(
                helper,
                "direct",
                "(Ljava/lang/reflect/Method;)Z",
                &[JValue::Object(method)],
            )?
            .z()?;
        let folder_batch = if direct
            && env
                .call_static_method(
                    helper,
                    "batchCallback",
                    "(Ljava/lang/reflect/Method;)Z",
                    &[JValue::Object(method)],
                )?
                .z()?
        {
            Some(env.get_static_method_id(helper, "applyFolderBatch", "(Lcom/alensw/a/e;[C[J)Z")?)
        } else {
            None
        };
        let reflected = if direct {
            None
        } else {
            let id = env.get_static_method_id(
                owner,
                "entryInvoke",
                "(Ljava/lang/reflect/Method;Ljava/lang/Object;CIJLjava/lang/String;)Z",
            )?;
            Some((PendingGlobal::new(scope, owner.as_ref())?, id))
        };
        let owned_method = PendingGlobal::new(scope, method)?;
        let owned_class = PendingGlobal::new(scope, &class)?;
        // All fallible work precedes publication, so every failure above rolls
        // back PendingGlobal owners without touching any existing registry row.
        Ok(Self {
            method: owned_method.publish(),
            class: owned_class.publish(),
            // SAFETY: FromReflectedMethod returned a nonnull verified ID; the
            // global Method/Class now keep its declaring class alive.
            id: unsafe { JMethodID::from_raw(id) },
            reflection: reflected.map(|(class, id)| (class.publish(), id)),
            folder_batch,
        })
    }
    fn delete(self, scope: &Scope) {
        self.method.delete(scope);
        self.class.delete(scope);
        if let Some((class, _)) = self.reflection {
            class.delete(scope);
        }
    }
}
pub(crate) struct Entry {
    refs: AtomicUsize,
    pub(crate) canceled: AtomicBool,
    pub(crate) config: Mutex<ExtensionRef>,
    pub(crate) binding: Binding,
}
struct Slot(NonNull<Entry>);
// SAFETY: map ownership is mutex-protected. Captured leases increment the
// count before releasing that lock; shared mutation is AtomicBool/Mutex only.
// JNI globals can be borrowed by any attached call and are freed by its Scope.
unsafe impl Send for Slot {}

pub(crate) struct Lease<'s> {
    pointer: NonNull<Entry>,
    scope: &'s Scope,
    active: bool,
}
impl<'s> Lease<'s> {
    pub(crate) fn new(scope: &'s Scope, binding: Binding) -> Result<Self> {
        let config = match ExtensionRef::new(HashMap::new()) {
            Ok(config) => config,
            Err(error) => {
                binding.delete(scope);
                return Err(error);
            }
        };
        let Some(pointer) = NonNull::new(allocate(Layout::new::<Entry>()).cast::<Entry>()) else {
            binding.delete(scope);
            return Err(Failure::Allocation);
        };
        // SAFETY: this exact fresh aligned allocation is initialized once.
        unsafe {
            pointer.as_ptr().write(Entry {
                refs: AtomicUsize::new(1),
                canceled: AtomicBool::new(false),
                config: Mutex::new(config),
                binding,
            });
        }
        ENTRY_LIVE.fetch_add(1, Ordering::Relaxed);
        Ok(Self {
            pointer,
            scope,
            active: true,
        })
    }
    pub(crate) fn entry(&self) -> &Entry {
        // SAFETY: this counted lease keeps the Entry live; shared mutable fields
        // use atomics/mutex, while callback bindings are immutable after creation.
        unsafe { self.pointer.as_ref() }
    }
    fn publish(mut self) -> Slot {
        self.active = false;
        Slot(self.pointer)
    }
    fn take(scope: &'s Scope, slot: Slot) -> Self {
        Self {
            pointer: slot.0,
            scope,
            active: true,
        }
    }
}
impl Drop for Lease<'_> {
    fn drop(&mut self) {
        if !self.active {
            return;
        }
        // SAFETY: this call owns a count; the slot cannot be freed before release.
        if unsafe { self.pointer.as_ref().refs.fetch_sub(1, Ordering::Release) } != 1 {
            return;
        }
        fence(Ordering::Acquire);
        // SAFETY: last owner has exclusive access. Move the initialized Entry
        // out before freeing with the identical Layout. No JNIEnv is stored.
        let entry = unsafe { self.pointer.as_ptr().read() };
        entry.binding.delete(self.scope);
        drop(entry.config);
        // SAFETY: contents have been moved/dropped exactly once; no owner remains.
        unsafe {
            dealloc(self.pointer.as_ptr().cast(), Layout::new::<Entry>());
        }
        ENTRY_LIVE.fetch_sub(1, Ordering::Relaxed);
    }
}
fn registry() -> &'static Mutex<HashMap<i32, Slot>> {
    static VALUE: OnceLock<Mutex<HashMap<i32, Slot>>> = OnceLock::new();
    VALUE.get_or_init(|| Mutex::new(HashMap::new()))
}
pub(crate) fn lookup<'s>(scope: &'s Scope, id: i32) -> Result<Option<Lease<'s>>> {
    let table = registry().lock().map_err(|_| Failure::Internal)?;
    let Some(slot) = table.get(&id) else {
        return Ok(None);
    };
    // SAFETY: map lock protects its live owner until increment completes.
    increment(unsafe { &slot.0.as_ref().refs })?;
    Ok(Some(Lease {
        pointer: slot.0,
        scope,
        active: true,
    }))
}
pub(crate) fn insert<'s>(scope: &'s Scope, id: i32, value: Lease<'s>) -> Result<Option<Lease<'s>>> {
    if id <= 0 {
        return Err(Failure::Internal);
    }
    let mut table = registry().lock().map_err(|_| Failure::Internal)?;
    if !table.contains_key(&id) {
        table.try_reserve(1).map_err(|_| Failure::Allocation)?;
    }
    // Original SCANNERS.put replaces a live ID; never reject or cancel old row.
    Ok(table
        .insert(id, value.publish())
        .map(|slot| Lease::take(scope, slot)))
}
pub(crate) fn remove<'s>(scope: &'s Scope, id: i32) -> Result<Option<Lease<'s>>> {
    Ok(registry()
        .lock()
        .map_err(|_| Failure::Internal)?
        .remove(&id)
        .map(|slot| Lease::take(scope, slot)))
}
pub(crate) fn live() -> Result<usize> {
    Ok(registry().lock().map_err(|_| Failure::Internal)?.len())
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn immutable_snapshot_and_fallible_owner() -> Result<()> {
        let mut map = HashMap::new();
        map.insert(vec![0x5716], 73);
        let first = ExtensionRef::new(map)?;
        let old = first.try_clone()?;
        drop(first);
        assert_eq!(old.values().get(&[0x5716][..]), Some(&73));
        drop(old);
        FAIL_ALLOCATION.store(true, Ordering::SeqCst);
        assert!(matches!(
            ExtensionRef::new(HashMap::new()),
            Err(Failure::Allocation)
        ));
        Ok(())
    }
}
