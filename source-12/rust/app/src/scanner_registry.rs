//! Next ownership scope: one JNI global Scanner DTO per native-backed handle.
//! Table ownership is separate from the existing per-directory scan transaction.
//! Java Scanner fields remain authoritative; no cancel/map state is duplicated.
use jni::JNIEnv;
use jni::objects::{JClass, JObject};
use jni::sys::{jint, jobject};
use std::collections::HashMap;
use std::panic::{AssertUnwindSafe, catch_unwind};
use std::ptr;
use std::sync::{Mutex, OnceLock};

#[derive(Clone, Copy, Debug)]
enum Failure {
    Allocation,
    Invalid,
    State,
}
type Result<T> = std::result::Result<T, Failure>;

/// Unique owned JNI global reference. No JNIEnv or local reference is stored.
/// The static table owns it until remove explicitly deletes it on the caller.
struct Global {
    raw: jobject,
}
// SAFETY: JNI global references are VM-wide strong handles, usable on any
// attached caller thread. The table mutex protects ownership; no raw object is
// dereferenced in Rust, no JNIEnv crosses threads, and remove deletes only after
// acquiring a local strong reference while holding that same mutex.
unsafe impl Send for Global {}

type Table = HashMap<jint, Global>;
fn table() -> &'static Mutex<Table> {
    static VALUE: OnceLock<Mutex<Table>> = OnceLock::new();
    VALUE.get_or_init(|| Mutex::new(HashMap::new()))
}
fn new_global(env: &JNIEnv<'_>, object: &JObject<'_>) -> Result<Global> {
    let raw = env.get_native_interface();
    // SAFETY: object is a live nonnull local argument on this attached thread.
    // NewGlobalRef creates an independently owned strong VM reference.
    let reference = unsafe {
        let create = (**raw).NewGlobalRef.ok_or(Failure::State)?;
        create(raw, object.as_raw())
    };
    if reference.is_null() {
        Err(Failure::Allocation)
    } else {
        Ok(Global { raw: reference })
    }
}
fn new_local(env: &JNIEnv<'_>, global: &Global) -> Result<jobject> {
    let raw = env.get_native_interface();
    // SAFETY: the caller holds the table lock, so this live global cannot be
    // removed/deleted before NewLocalRef acquires the new strong local handle.
    let reference = unsafe {
        let create = (**raw).NewLocalRef.ok_or(Failure::State)?;
        create(raw, global.raw)
    };
    if reference.is_null() {
        Err(Failure::Allocation)
    } else {
        Ok(reference)
    }
}
fn delete(env: &JNIEnv<'_>, global: Global) -> Result<()> {
    let raw = env.get_native_interface();
    // SAFETY: remove transfers this sole global owner here, on an attached
    // caller thread, and has already made the replacement local strong handle.
    // DeleteGlobalRef is permitted even while a Java exception is pending.
    unsafe {
        let remove = (**raw).DeleteGlobalRef.ok_or(Failure::State)?;
        remove(raw, global.raw);
    }
    Ok(())
}
fn put(env: &JNIEnv<'_>, id: jint, object: &JObject<'_>) -> Result<()> {
    if id <= 0 || object.is_null() {
        return Err(Failure::Invalid);
    }
    let mut values = table().lock().map_err(|_| Failure::State)?;
    if values.contains_key(&id) {
        return Err(Failure::State);
    }
    values.try_reserve(1).map_err(|_| Failure::Allocation)?;
    // No allocation or user hash/equality callback occurs after this reference:
    // reservation is complete and this table uses primitive integer keys.
    let reference = new_global(env, object)?;
    values.insert(id, reference);
    Ok(())
}
fn get(env: &JNIEnv<'_>, id: jint) -> Result<jobject> {
    let values = table().lock().map_err(|_| Failure::State)?;
    match values.get(&id) {
        Some(reference) => new_local(env, reference),
        None => Ok(ptr::null_mut()),
    }
}
fn remove(env: &JNIEnv<'_>, id: jint) -> Result<jobject> {
    let mut values = table().lock().map_err(|_| Failure::State)?;
    let Some(reference) = values.get(&id) else {
        return Ok(ptr::null_mut());
    };
    // Allocate before mutation. A failed NewLocalRef leaves the sole global
    // owner in the table and preserves any pending VM OOME.
    let local = new_local(env, reference)?;
    let reference = values.remove(&id).ok_or(Failure::State)?;
    drop(values);
    delete(env, reference)?;
    Ok(local)
}
fn raise_if_clear(env: &mut JNIEnv<'_>, error: Failure) {
    if !matches!(env.exception_check(), Ok(false)) {
        return;
    }
    let (kind, message) = match error {
        Failure::Allocation => (
            "java/lang/OutOfMemoryError",
            "Rust scanner registry allocation failed",
        ),
        Failure::Invalid => (
            "java/lang/IllegalArgumentException",
            "Invalid native scanner registration",
        ),
        Failure::State => (
            "java/lang/IllegalStateException",
            "Rust scanner registry ownership failure",
        ),
    };
    let _ = env.throw_new(kind, message);
}
fn boundary<T>(
    env: &mut JNIEnv<'_>,
    fallback: T,
    operation: impl FnOnce(&JNIEnv<'_>) -> Result<T>,
) -> T {
    match catch_unwind(AssertUnwindSafe(|| operation(env))) {
        Ok(Ok(value)) => value,
        Ok(Err(error)) => {
            raise_if_clear(env, error);
            fallback
        }
        Err(_) => {
            raise_if_clear(env, Failure::State);
            fallback
        }
    }
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScannerRegistry_put0(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jint,
    object: JObject<'_>,
) {
    boundary(&mut env, (), |env| put(env, id, &object));
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScannerRegistry_get0(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jint,
) -> jobject {
    boundary(&mut env, ptr::null_mut(), |env| get(env, id))
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScannerRegistry_remove0(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jint,
) -> jobject {
    boundary(&mut env, ptr::null_mut(), |env| remove(env, id))
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScannerRegistry_live0(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
) -> jint {
    boundary(&mut env, -1, |_| {
        jint::try_from(table().lock().map_err(|_| Failure::State)?.len())
            .map_err(|_| Failure::State)
    })
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn capacity_failure_is_explicit_before_reference_creation() {
        let mut values: Table = HashMap::new();
        assert!(values.try_reserve(usize::MAX).is_err());
        assert!(values.is_empty());
    }
}
