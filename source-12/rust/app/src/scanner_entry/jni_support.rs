use jni::JNIEnv;
use jni::objects::{JClass, JObject, JStaticMethodID, JString};
use jni::signature::ReturnType;
use jni::sys::{jint, jobject, jvalue};
use std::marker::PhantomData;
use std::rc::Rc;
use std::sync::atomic::{AtomicUsize, Ordering};

#[derive(Clone, Copy, Debug)]
pub(crate) enum Failure {
    Allocation,
    Java,
    Internal,
    Codec,
}
pub(crate) type Result<T> = std::result::Result<T, Failure>;
impl From<jni::errors::Error> for Failure {
    fn from(_: jni::errors::Error) -> Self {
        Self::Java
    }
}
impl From<crate::directory::Error> for Failure {
    fn from(error: crate::directory::Error) -> Self {
        match error {
            crate::directory::Error::Allocation => Self::Allocation,
            _ => Self::Codec,
        }
    }
}
pub(crate) fn reserve<T>(value: &mut Vec<T>, extra: usize) -> Result<()> {
    value.try_reserve(extra).map_err(|_| Failure::Allocation)
}
pub(crate) static GLOBAL_NEW: AtomicUsize = AtomicUsize::new(0);
pub(crate) static GLOBAL_DELETE: AtomicUsize = AtomicUsize::new(0);
/// Private lifetime token for exactly one attached native invocation.
pub(crate) struct Scope {
    pub(crate) raw: *mut jni::sys::JNIEnv,
    _thread: PhantomData<Rc<()>>,
}
impl Scope {
    pub(crate) fn new(env: &JNIEnv<'_>) -> Self {
        Self {
            raw: env.get_native_interface(),
            _thread: PhantomData,
        }
    }
    pub(crate) fn delete_global(&self, raw: jobject) {
        // SAFETY: caller transfers one valid owned global; Scope is private,
        // non-Send, and cannot outlive this attached native invocation.
        unsafe {
            if let Some(delete) = (**self.raw).DeleteGlobalRef {
                delete(self.raw, raw);
                GLOBAL_DELETE.fetch_add(1, Ordering::Relaxed);
            }
        }
    }
}
/// One JNI global owner, never wrapped in AutoLocal or converted by value.
pub(crate) struct Global {
    object: JObject<'static>,
}
// SAFETY: a strong JNI global can be borrowed on any attached thread. Its
// surrounding Entry lease protects deletion; no JNIEnv/local is stored here.
unsafe impl Send for Global {}
// SAFETY: all exposed object references are shared JNI globals; Rust never
// dereferences the VM object. Last-owner deletion is separately synchronized.
unsafe impl Sync for Global {}
impl Global {
    pub(crate) fn object(&self) -> &JObject<'static> {
        &self.object
    }
    pub(crate) fn delete(self, scope: &Scope) {
        scope.delete_global(self.object.as_raw());
    }
}
pub(crate) struct PendingGlobal<'s> {
    raw: jobject,
    scope: &'s Scope,
    active: bool,
}
impl<'s> PendingGlobal<'s> {
    pub(crate) fn new(scope: &'s Scope, object: &JObject<'_>) -> Result<Self> {
        if object.is_null() {
            return Err(Failure::Internal);
        }
        // SAFETY: object is a live JNI argument/local/global on the current attached thread.
        let raw = unsafe {
            let create = (**scope.raw).NewGlobalRef.ok_or(Failure::Internal)?;
            create(scope.raw, object.as_raw())
        };
        if raw.is_null() {
            return Err(Failure::Allocation);
        }
        GLOBAL_NEW.fetch_add(1, Ordering::Relaxed);
        Ok(Self {
            raw,
            scope,
            active: true,
        })
    }
    pub(crate) fn publish(mut self) -> Global {
        self.active = false;
        // SAFETY: this is the sole wrapper for the valid NewGlobalRef handle.
        // As in jni's GlobalRefGuard, only a borrow is exposed, not Into<JObject>.
        Global {
            // SAFETY: sole wrapper for the NewGlobalRef handle; only borrowed
            // access is exposed and its Entry owner controls explicit deletion.
            object: unsafe { JObject::from_raw(self.raw) },
        }
    }
}
impl Drop for PendingGlobal<'_> {
    fn drop(&mut self) {
        if self.active {
            self.scope.delete_global(self.raw);
        }
    }
}
pub(crate) struct Monitor<'s> {
    scope: &'s Scope,
    object: jobject,
}
impl<'s> Monitor<'s> {
    pub(crate) fn enter(scope: &'s Scope, object: &JObject<'_>) -> Result<Self> {
        if object.is_null() {
            return Err(Failure::Internal);
        }
        // SAFETY: this live lock is rooted by the native argument. Only a
        // successful MonitorEnter produces a guard, including reentrant entry.
        let code = unsafe {
            let enter = (**scope.raw).MonitorEnter.ok_or(Failure::Internal)?;
            enter(scope.raw, object.as_raw())
        };
        if code != 0 {
            return Err(Failure::Java);
        }
        Ok(Self {
            scope,
            object: object.as_raw(),
        })
    }
}
impl Drop for Monitor<'_> {
    fn drop(&mut self) {
        // SAFETY: successful entry is balanced exactly once on the same
        // attached thread. MonitorExit is allowed with a pending Throwable.
        unsafe {
            if let Some(exit) = (**self.scope.raw).MonitorExit {
                exit(self.scope.raw, self.object);
            }
        }
    }
}
pub(crate) fn units(
    env: &mut JNIEnv<'_>,
    string: &JString<'_>,
    output: &mut Vec<u16>,
) -> Result<()> {
    if string.is_null() {
        return Err(Failure::Internal);
    }
    let raw = env.get_native_interface();
    // SAFETY: string is live and GetStringLength is a required JNI table entry.
    let count =
        unsafe { ((**raw).GetStringLength.ok_or(Failure::Internal)?)(raw, string.as_raw()) };
    let count = usize::try_from(count).map_err(|_| Failure::Internal)?;
    output.clear();
    reserve(output, count)?;
    output.resize(count, 0);
    // SAFETY: exactly count initialized writable jchar values are available.
    unsafe {
        ((**raw).GetStringRegion.ok_or(Failure::Internal)?)(
            raw,
            string.as_raw(),
            0,
            count as jint,
            output.as_mut_ptr(),
        );
    }
    if env.exception_check()? {
        return Err(Failure::Java);
    }
    Ok(())
}
pub(crate) fn string<'l>(env: &mut JNIEnv<'l>, units: &[u16]) -> Result<JString<'l>> {
    let count = jint::try_from(units.len()).map_err(|_| Failure::Allocation)?;
    let raw = env.get_native_interface();
    // SAFETY: count readable jchar values are copied synchronously to a new local String.
    let value =
        unsafe { ((**raw).NewString.ok_or(Failure::Internal)?)(raw, units.as_ptr(), count) };
    if value.is_null() {
        return Err(Failure::Allocation);
    }
    // SAFETY: this is the sole wrapper for the newly returned local reference.
    Ok(unsafe { JString::from_raw(value) })
}
pub(crate) fn lower(
    env: &mut JNIEnv<'_>,
    helper: &JClass<'_>,
    cached: &mut Option<JStaticMethodID>,
    input: &[u16],
    output: &mut Vec<u16>,
) -> Result<()> {
    output.clear();
    if input.iter().all(|unit| *unit < 128) {
        reserve(output, input.len())?;
        output.extend(input.iter().map(|unit| {
            if (65..=90).contains(unit) {
                unit + 32
            } else {
                *unit
            }
        }));
        return Ok(());
    }
    let method = match *cached {
        Some(method) => method,
        None => {
            let method = env.get_static_method_id(
                helper,
                "lower",
                "(Ljava/lang/String;)Ljava/lang/String;",
            )?;
            *cached = Some(method);
            method
        }
    };
    env.with_local_frame(2, |env| -> Result<()> {
        let source = string(env, input)?;
        // SAFETY: method is verified String->String on this live static helper
        // class; source is a live String and the return is copied before frame pop.
        let normalized = unsafe {
            env.call_static_method_unchecked(
                helper,
                method,
                ReturnType::Object,
                &[jvalue { l: source.as_raw() }],
            )
        }?
        .l()?;
        units(env, &JString::from(normalized), output)
    })
}
pub(crate) fn raise(env: &mut JNIEnv<'_>, error: Failure) {
    if !matches!(env.exception_check(), Ok(false)) {
        return;
    }
    let (kind, message) = match error {
        Failure::Allocation => (
            c"java/lang/OutOfMemoryError",
            c"Native Entry allocation failed",
        ),
        _ => (
            c"java/lang/IllegalStateException",
            c"Native Entry bridge failure",
        ),
    };
    let raw = env.get_native_interface();
    // SAFETY: current-thread JNI table and static ASCII C strings. Avoid
    // CString/format allocation in the native allocation-failure path. A failed
    // FindClass already leaves its original VM exception pending.
    unsafe {
        if let (Some(find), Some(throw)) = ((**raw).FindClass, (**raw).ThrowNew) {
            let class = find(raw, kind.as_ptr());
            if !class.is_null() {
                let _ = throw(raw, class, message.as_ptr());
            }
        }
    }
}
