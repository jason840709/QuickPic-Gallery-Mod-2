//! Production MediaDates JNI. One complete public transaction per call.
//! State borrows end before every Java operation; the original MediaDates Class monitor
//! still serializes observe/isNew/load, including synchronous same-thread reentrancy.
use jni::JNIEnv;
use jni::objects::{
    JClass, JMethodID, JObject, JObjectArray, JStaticMethodID, JThrowable, JValueOwned,
};
use jni::signature::{Primitive, ReturnType};
use jni::sys::{JNI_OK, jboolean, jint, jlong, jmethodID, jobject, jvalue};
use quickpic_dates::port::{
    Dates, Environment, Failure, Handle, IoFlavor, Kind, MapRef, MediaDates, State, StateStore,
    Step, Text,
};
use std::alloc::{Layout, alloc, dealloc};
use std::collections::HashSet;
use std::ffi::CStr;
use std::panic::{AssertUnwindSafe, catch_unwind};
use std::ptr::NonNull;
use std::sync::atomic::{AtomicUsize, Ordering, fence};
use std::sync::{Mutex, OnceLock};
#[path = "dates_scan.rs"]
pub(crate) mod scan;

struct Immutable {
    count: AtomicUsize,
    values: Dates,
}
pub(crate) struct SharedMap(NonNull<Immutable>);
// SAFETY: published Dates are never mutated; the atomic strong count owns their allocation.
unsafe impl Send for SharedMap {}
// SAFETY: only shared immutable Dates access is exposed; clone/drop use the atomic count.
unsafe impl Sync for SharedMap {}
#[cfg(test)]
static OWNER_FAIL_NEXT: std::sync::atomic::AtomicBool = std::sync::atomic::AtomicBool::new(false);
#[cfg(test)]
static OWNER_LIVE: std::sync::atomic::AtomicIsize = std::sync::atomic::AtomicIsize::new(0);
fn owner_allocation() -> *mut u8 {
    #[cfg(test)]
    if OWNER_FAIL_NEXT.swap(false, Ordering::SeqCst) {
        return std::ptr::null_mut();
    }
    // SAFETY: caller checks null and initializes/frees using this identical Immutable Layout.
    unsafe { alloc(Layout::new::<Immutable>()) }
}
impl SharedMap {
    fn new(values: Dates) -> Step<Self> {
        // SAFETY: this exact non-zero Layout is used again on last drop. A null pointer is
        // checked before initialization; no allocation-error handler or infallible Arc is used.
        let raw = owner_allocation().cast::<Immutable>();
        let Some(ptr) = NonNull::new(raw) else {
            return Err(Failure::oom());
        };
        // SAFETY: ptr owns fresh properly aligned storage for one Immutable; it is written once.
        unsafe {
            ptr.as_ptr().write(Immutable {
                count: AtomicUsize::new(1),
                values,
            });
        }
        #[cfg(test)]
        OWNER_LIVE.fetch_add(1, Ordering::SeqCst);
        Ok(Self(ptr))
    }
}
impl Clone for SharedMap {
    fn clone(&self) -> Self {
        // SAFETY: self owns a live reference; the pointee cannot be released during this call.
        let count = unsafe { &self.0.as_ref().count };
        // All references arise from bounded call stacks/cache entries, not exposed raw counts.
        let mut previous = count.load(Ordering::Relaxed);
        loop {
            let next = previous
                .checked_add(1)
                .expect("date immutable reference count overflow");
            match count.compare_exchange_weak(previous, next, Ordering::Relaxed, Ordering::Relaxed)
            {
                Ok(_) => break,
                Err(now) => previous = now,
            }
        }
        Self(self.0)
    }
}
impl MapRef for SharedMap {
    fn values(&self) -> &Dates {
        // SAFETY: this owning reference keeps the allocation live, and values are immutable.
        unsafe { &self.0.as_ref().values }
    }
}
impl Drop for SharedMap {
    fn drop(&mut self) {
        // SAFETY: an owning reference guarantees a live count until this decrement.
        if unsafe { self.0.as_ref().count.fetch_sub(1, Ordering::Release) } != 1 {
            return;
        }
        fence(Ordering::Acquire);
        // SAFETY: this is the unique last owner. Drop the Dates exactly once, then free with
        // the identical Layout used at allocation. Dates contain no Java handles/callbacks.
        unsafe {
            std::ptr::drop_in_place(self.0.as_ptr());
            dealloc(self.0.as_ptr().cast(), Layout::new::<Immutable>());
        }
        #[cfg(test)]
        OWNER_LIVE.fetch_sub(1, Ordering::SeqCst);
    }
}
static STATE: OnceLock<Mutex<State<SharedMap>>> = OnceLock::new();
#[derive(Clone, Copy)]
pub(crate) struct Store;
fn native_error(message: &str) -> Failure {
    let mut e = Failure::io(message);
    if e.kind != Kind::OutOfMemory {
        e.kind = Kind::Runtime;
        e.class = "java.lang.IllegalStateException";
    }
    e
}
impl StateStore for Store {
    type Map = SharedMap;
    fn read<T>(&self, f: impl FnOnce(&State<SharedMap>) -> T) -> Step<T> {
        let state = STATE
            .get_or_init(|| Mutex::new(State::default()))
            .lock()
            .map_err(|_| native_error("Rust date state poisoned"))?;
        Ok(f(&state))
    }
    fn write<T>(&self, f: impl FnOnce(&mut State<SharedMap>) -> T) -> Step<T> {
        let mut state = STATE
            .get_or_init(|| Mutex::new(State::default()))
            .lock()
            .map_err(|_| native_error("Rust date state poisoned"))?;
        Ok(f(&mut state))
    }
    fn map(&self, values: Dates) -> Step<SharedMap> {
        SharedMap::new(values)
    }
}
#[repr(usize)]
#[derive(Clone, Copy)]
enum Id {
    Path,
    Absolute,
    Name,
    Parent,
    Mtime,
    Directory,
    Child,
    FilesDir,
    Ensure,
    Sdk,
    Now,
    NewDigest,
    Digest,
    CacheFile,
    Birth,
    Open,
    Prepare,
    Start,
    Read,
    Available,
    CloseRead,
    Write,
    Flush,
    Finish,
    Fail,
    Abandon,
    Suppressed,
}
const METHODS: [(&CStr, &CStr, bool); 27] = [
    (c"getPath", c"()Ljava/lang/String;", false),
    (c"getAbsolutePath", c"()Ljava/lang/String;", false),
    (c"getName", c"()Ljava/lang/String;", false),
    (c"getParentFile", c"()Ljava/io/File;", false),
    (c"lastModified", c"()J", false),
    (c"isDirectory", c"()Z", false),
    (
        c"child",
        c"(Ljava/io/File;Ljava/lang/String;)Ljava/io/File;",
        true,
    ),
    (
        c"filesDir",
        c"(Landroid/content/Context;)Ljava/io/File;",
        true,
    ),
    (c"ensureDirectory", c"(Ljava/io/File;)Z", true),
    (c"sdk", c"()I", true),
    (c"now", c"()J", true),
    (c"newDigest", c"()Ljava/security/MessageDigest;", true),
    (
        c"digest",
        c"(Ljava/security/MessageDigest;Ljava/lang/String;)[B",
        true,
    ),
    (
        c"cacheFile",
        c"(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;",
        true,
    ),
    (c"birth", c"(Ljava/io/File;)J", true),
    (
        c"open",
        c"(Ljava/lang/String;)Ljava/io/FileInputStream;",
        true,
    ),
    (
        c"prepare",
        c"(Ljava/lang/String;)Lcom/alensw/jni/RustDates$Write;",
        true,
    ),
    (c"start", c"(Lcom/alensw/jni/RustDates$Write;)V", true),
    (c"read", c"(Ljava/io/FileInputStream;[BI)I", true),
    (c"available", c"(Ljava/io/FileInputStream;)I", true),
    (c"closeRead", c"(Ljava/io/FileInputStream;)V", true),
    (c"write", c"(Lcom/alensw/jni/RustDates$Write;[BI)V", true),
    (c"flush", c"(Lcom/alensw/jni/RustDates$Write;)V", true),
    (c"finish", c"(Lcom/alensw/jni/RustDates$Write;)V", true),
    (c"fail", c"(Lcom/alensw/jni/RustDates$Write;)V", true),
    (c"abandon", c"(Lcom/alensw/jni/RustDates$Write;)V", true),
    (c"addSuppressed", c"(Ljava/lang/Throwable;)V", false),
];
struct Methods<'local> {
    platform: JClass<'local>,
    media: JClass<'local>,
    _file: JClass<'local>,
    _throwable: JClass<'local>,
    exceptions: [JClass<'local>; 6],
    ids: [jmethodID; 27],
}
// Exactly ten application/bootstrap Class globals, one bounded process-lifetime cache.
// No File, Context, array, stream, frame or Throwable is retained globally.
static METHODS_CACHE: OnceLock<Methods<'static>> = OnceLock::new();
// SAFETY: only promoted JNI global Class references are installed in this cache; method IDs
// remain valid while those globals live, and JNI global references are thread-independent.
unsafe impl Send for Methods<'static> {}
// SAFETY: cache contents are immutable IDs/global Class references after publication.
unsafe impl Sync for Methods<'static> {}
fn capture(env: &mut JNIEnv<'_>, classes: Option<&[JClass<'_>; 6]>) -> Failure {
    if !matches!(env.exception_check(), Ok(true)) {
        return native_error("RustDates JNI operation failed");
    }
    let Ok(thrown) = env.exception_occurred() else {
        return native_error("Cannot retain Java throwable");
    };
    if thrown.is_null() {
        return native_error("Cannot retain Java throwable");
    }
    if env.exception_clear().is_err() {
        return native_error("Cannot clear retained Java throwable");
    }
    let mut kind = Kind::Error;
    if let Some(classes) = classes {
        for (class, candidate) in classes.iter().zip([
            Kind::Security,
            Kind::Io,
            Kind::Runtime,
            Kind::Linkage,
            Kind::Exception,
            Kind::OutOfMemory,
        ]) {
            if matches!(env.is_instance_of(&thrown, class), Ok(true)) {
                kind = candidate;
                break;
            }
        }
    }
    Failure::java(kind, thrown.as_raw() as usize)
}
fn find<'local>(env: &mut JNIEnv<'local>, name: &CStr) -> Step<JClass<'local>> {
    let raw = env.get_raw();
    // SAFETY: a live current-thread JNI table and a static NUL-terminated modified-UTF8 name.
    let cls = unsafe {
        ((**raw)
            .FindClass
            .ok_or_else(|| native_error("Missing FindClass"))?)(raw, name.as_ptr())
    };
    if cls.is_null() {
        return Err(capture(env, None));
    }
    // SAFETY: FindClass returned a live local jclass for this native frame.
    Ok(unsafe { JClass::from_raw(cls) })
}
impl<'local> Methods<'local> {
    fn cached(env: &mut JNIEnv<'local>) -> Step<&'static Methods<'static>> {
        if let Some(methods) = METHODS_CACHE.get() {
            return Ok(methods);
        }
        let local = Self::new(env)?;
        let refs = [
            local.platform.as_raw(),
            local.media.as_raw(),
            local._file.as_raw(),
            local._throwable.as_raw(),
            local.exceptions[0].as_raw(),
            local.exceptions[1].as_raw(),
            local.exceptions[2].as_raw(),
            local.exceptions[3].as_raw(),
            local.exceptions[4].as_raw(),
            local.exceptions[5].as_raw(),
        ];
        let mut globals = [std::ptr::null_mut(); 10];
        let raw = env.get_raw();
        for i in 0..refs.len() {
            // SAFETY: refs are live local Classes. Each successful global is owned by this
            // candidate until installed; a failed/racing candidate explicitly releases all.
            globals[i] = unsafe {
                ((**raw)
                    .NewGlobalRef
                    .ok_or_else(|| native_error("Missing NewGlobalRef"))?)(
                    raw, refs[i]
                )
            };
            if globals[i].is_null() {
                let error = capture(env, Some(&local.exceptions));
                // SAFETY: globals[..i] are this candidate's live globals and refs are live locals.
                unsafe {
                    for global in &globals[..i] {
                        if let Some(delete) = (**raw).DeleteGlobalRef {
                            delete(raw, *global);
                        }
                    }
                    for local in refs {
                        if let Some(delete) = (**raw).DeleteLocalRef {
                            delete(raw, local);
                        }
                    }
                }
                return Err(error);
            }
        }
        // SAFETY: all ten are checked non-null owned global Classes and have process lifetime.
        let candidate = unsafe {
            Methods {
                platform: JClass::from_raw(globals[0]),
                media: JClass::from_raw(globals[1]),
                _file: JClass::from_raw(globals[2]),
                _throwable: JClass::from_raw(globals[3]),
                exceptions: [
                    JClass::from_raw(globals[4]),
                    JClass::from_raw(globals[5]),
                    JClass::from_raw(globals[6]),
                    JClass::from_raw(globals[7]),
                    JClass::from_raw(globals[8]),
                    JClass::from_raw(globals[9]),
                ],
                ids: local.ids,
            }
        };
        // SAFETY: promotion completed; these original locals are no longer used.
        unsafe {
            for local in refs {
                if let Some(delete) = (**raw).DeleteLocalRef {
                    delete(raw, local);
                }
            }
        }
        if METHODS_CACHE.set(candidate).is_err() {
            // SAFETY: another thread/reentrant initialization installed its own candidate. Only
            // this losing candidate's globals are released; the installed cache is untouched.
            unsafe {
                for global in globals {
                    if let Some(delete) = (**raw).DeleteGlobalRef {
                        delete(raw, global);
                    }
                }
            }
        }
        METHODS_CACHE
            .get()
            .ok_or_else(|| native_error("Date method cache publication failed"))
    }
    fn new(env: &mut JNIEnv<'local>) -> Step<Self> {
        env.ensure_local_capacity(32)
            .map_err(|_| capture(env, None))?;
        let platform = find(env, c"com/alensw/jni/RustDates$Platform")?;
        let media = find(env, c"com/alensw/jni/MediaDates")?;
        let file = find(env, c"java/io/File")?;
        let throwable = find(env, c"java/lang/Throwable")?;
        let exceptions = [
            find(env, c"java/lang/SecurityException")?,
            find(env, c"java/io/IOException")?,
            find(env, c"java/lang/RuntimeException")?,
            find(env, c"java/lang/LinkageError")?,
            find(env, c"java/lang/Exception")?,
            find(env, c"java/lang/OutOfMemoryError")?,
        ];
        let mut ids = [std::ptr::null_mut(); 27];
        let raw = env.get_raw();
        for (i, (name, signature, static_method)) in METHODS.iter().enumerate() {
            let cls = if *static_method {
                platform.as_raw()
            } else if i == Id::Suppressed as usize {
                throwable.as_raw()
            } else {
                file.as_raw()
            };
            // SAFETY: each descriptor above is static ASCII; cls is the live matching File,
            // Platform or Throwable class, and cached IDs never outlive these local classes.
            ids[i] = unsafe {
                if *static_method {
                    ((**raw)
                        .GetStaticMethodID
                        .ok_or_else(|| native_error("Missing GetStaticMethodID"))?)(
                        raw,
                        cls,
                        name.as_ptr(),
                        signature.as_ptr(),
                    )
                } else {
                    ((**raw)
                        .GetMethodID
                        .ok_or_else(|| native_error("Missing GetMethodID"))?)(
                        raw,
                        cls,
                        name.as_ptr(),
                        signature.as_ptr(),
                    )
                }
            };
            if ids[i].is_null() {
                return Err(capture(env, Some(&exceptions)));
            }
        }
        Ok(Self {
            platform,
            media,
            _file: file,
            _throwable: throwable,
            exceptions,
            ids,
        })
    }
}
enum Resource<'local> {
    Crypto(JObject<'local>),
    Read(JObject<'local>),
    Write(JObject<'local>),
}
impl Resource<'_> {
    fn raw(&self) -> jobject {
        match self {
            Self::Crypto(v) | Self::Read(v) | Self::Write(v) => v.as_raw(),
        }
    }
}
struct Adapter<'env, 'local> {
    env: &'env mut JNIEnv<'local>,
    methods: &'static Methods<'static>,
    context: JObject<'local>,
    entries: JObjectArray<'local>,
    files: Vec<Option<JObject<'local>>>,
    resources: Vec<Option<Resource<'local>>>,
    buffer: Option<jni::objects::JByteArray<'local>>,
    sdk: Option<i32>,
    monitor_depth: usize,
    local_budget: usize,
}
impl<'env, 'local> Adapter<'env, 'local> {
    fn new(
        env: &'env mut JNIEnv<'local>,
        context: JObject<'local>,
        entries: JObjectArray<'local>,
    ) -> Step<Self> {
        env.ensure_local_capacity(32)
            .map_err(|_| capture(env, None))?;
        let methods = Methods::cached(env)?;
        Ok(Self {
            env,
            methods,
            context,
            entries,
            files: Vec::new(),
            resources: Vec::new(),
            buffer: None,
            sdk: None,
            monitor_depth: 0,
            local_budget: 32,
        })
    }
    fn capacity(&mut self) -> Step<()> {
        let needed = self
            .files
            .len()
            .checked_add(self.resources.len())
            .and_then(|n| n.checked_add(16))
            .ok_or_else(Failure::oom)?;
        if needed > self.local_budget {
            let n = jint::try_from(needed).map_err(|_| Failure::oom())?;
            let result = self.env.ensure_local_capacity(n);
            self.checked(result)?;
            self.local_budget = needed;
        }
        Ok(())
    }
    fn checked<T>(&mut self, result: jni::errors::Result<T>) -> Step<T> {
        result.map_err(|_| capture(self.env, Some(&self.methods.exceptions)))
    }
    fn static_call(
        &mut self,
        id: Id,
        ret: ReturnType,
        args: &[jvalue],
    ) -> Step<JValueOwned<'local>> {
        self.capacity()?;
        // SAFETY: METHODS is resolved against this live Platform class; every call site below
        // supplies exactly that descriptor's arguments and return type, in this native frame.
        let result = unsafe {
            self.env.call_static_method_unchecked(
                &self.methods.platform,
                JStaticMethodID::from_raw(self.methods.ids[id as usize]),
                ret,
                args,
            )
        };
        self.checked(result)
    }
    fn virtual_call(
        &mut self,
        object: jobject,
        id: Id,
        ret: ReturnType,
        args: &[jvalue],
    ) -> Step<JValueOwned<'local>> {
        self.capacity()?;
        // SAFETY: callers retain the live File/Throwable local in files or Failure, or borrow
        // a caller-rooted ordinary directory for this complete in-frame transaction.
        let object = unsafe { JObject::from_raw(object) };
        // SAFETY: id was resolved against File or Throwable; callers use the matching receiver,
        // exact fixed descriptor, and retain all reference arguments through this call.
        let result = unsafe {
            self.env.call_method_unchecked(
                &object,
                JMethodID::from_raw(self.methods.ids[id as usize]),
                ret,
                args,
            )
        };
        self.checked(result)
    }
    fn delete(&mut self, object: JObject<'local>) {
        let _ = self.env.delete_local_ref(object);
    }
    fn string(&mut self, value: &[u16]) -> Step<JObject<'local>> {
        self.capacity()?;
        let len = jint::try_from(value.len()).map_err(|_| Failure::oom())?;
        let raw = self.env.get_raw();
        // SAFETY: value is a live UTF16 slice of exactly len units. JNI NewString preserves
        // embedded NUL and unpaired surrogates; there is no UTF8/lossy path conversion.
        let object = unsafe {
            ((**raw)
                .NewString
                .ok_or_else(|| native_error("Missing NewString"))?)(
                raw, value.as_ptr(), len
            )
        };
        if object.is_null() {
            return Err(capture(self.env, Some(&self.methods.exceptions)));
        }
        // SAFETY: NewString returned a live local object for this frame.
        Ok(unsafe { JObject::from_raw(object) })
    }
    fn text(&mut self, object: JObject<'local>) -> Step<Text> {
        if object.is_null() {
            return Err(native_error("Null File string"));
        }
        let raw = self.env.get_raw();
        // SAFETY: callers only pass a String returned by a checked String descriptor.
        let len = unsafe {
            ((**raw)
                .GetStringLength
                .ok_or_else(|| native_error("Missing GetStringLength"))?)(
                raw, object.as_raw()
            )
        };
        let result = (|| {
            let n = usize::try_from(len).map_err(|_| native_error("Negative String length"))?;
            let mut value = Vec::new();
            value.try_reserve_exact(n).map_err(|_| Failure::oom())?;
            value.resize(n, 0);
            // SAFETY: object is the live String; value holds len writable u16 units, offset0.
            unsafe {
                ((**raw)
                    .GetStringRegion
                    .ok_or_else(|| native_error("Missing GetStringRegion"))?)(
                    raw,
                    object.as_raw(),
                    0,
                    len,
                    value.as_mut_ptr(),
                );
            }
            if matches!(self.env.exception_check(), Ok(true)) {
                return Err(capture(self.env, Some(&self.methods.exceptions)));
            }
            Ok(value)
        })();
        self.delete(object);
        result
    }
    fn slot<T>(slots: &mut Vec<Option<T>>) -> Step<usize> {
        if let Some(i) = slots.iter().position(Option::is_none) {
            return Ok(i);
        }
        slots.try_reserve(1).map_err(|_| Failure::oom())?;
        slots.push(None);
        Ok(slots.len() - 1)
    }
    fn file(&self, index: usize) -> Step<jobject> {
        self.files
            .get(index)
            .and_then(Option::as_ref)
            .map(JObject::as_raw)
            .ok_or_else(|| native_error("Invalid date File handle"))
    }
    fn add_file(&mut self, object: JObject<'local>) -> Step<usize> {
        let i = Self::slot(&mut self.files)?;
        self.files[i] = Some(object);
        Ok(i)
    }
    fn resource(&self, index: usize) -> Step<jobject> {
        self.resources
            .get(index)
            .and_then(Option::as_ref)
            .map(Resource::raw)
            .ok_or_else(|| native_error("Invalid date IO handle"))
    }
    fn text_call(&mut self, file: usize, id: Id) -> Step<Text> {
        let raw = self.file(file)?;
        let result = self.virtual_call(raw, id, ReturnType::Object, &[])?.l();
        let object = self.checked(result)?;
        self.text(object)
    }
    fn unary_void(&mut self, id: Id, handle: usize) -> Step<()> {
        let raw = self.resource(handle)?;
        self.static_call(
            id,
            ReturnType::Primitive(Primitive::Void),
            &[jvalue { l: raw }],
        )?;
        Ok(())
    }
    fn close_resource(&mut self, index: usize, id: Id, remove_on_error: bool) -> Step<()> {
        let result = self.unary_void(id, index);
        if (result.is_ok() || remove_on_error)
            && let Some(r) = self.resources.get_mut(index).and_then(Option::take)
        {
            match r {
                Resource::Crypto(v) | Resource::Read(v) | Resource::Write(v) => self.delete(v),
            }
        }
        result
    }
    fn io_buffer(&mut self, size: usize) -> Step<jobject> {
        let size = jint::try_from(size).map_err(|_| Failure::oom())?;
        let current = if let Some(buffer) = &self.buffer {
            let result = self.env.get_array_length(buffer);
            self.checked(result)?
        } else {
            0
        };
        if current < size {
            let result = self.env.new_byte_array(size);
            let next = self.checked(result)?;
            if let Some(old) = self.buffer.replace(next) {
                self.delete(old.into());
            }
        }
        self.buffer
            .as_ref()
            .map(|v| v.as_raw())
            .ok_or_else(|| native_error("Missing date IO buffer"))
    }
    fn enter(&mut self) -> Step<()> {
        let raw = self.env.get_raw();
        // SAFETY: media is the original live MediaDates Class, not RustDates.class. JNI's
        // monitor is reentrant and identical to the original public synchronized methods.
        let status = unsafe {
            ((**raw)
                .MonitorEnter
                .ok_or_else(|| native_error("Missing MonitorEnter"))?)(
                raw,
                self.methods.media.as_raw(),
            )
        };
        if status != JNI_OK || matches!(self.env.exception_check(), Ok(true)) {
            return Err(capture(self.env, Some(&self.methods.exceptions)));
        }
        self.monitor_depth += 1;
        Ok(())
    }
    fn exit(&mut self) -> Step<()> {
        if self.monitor_depth == 0 {
            return Err(native_error("Unbalanced date monitor"));
        }
        let raw = self.env.get_raw();
        // SAFETY: this thread owns exactly monitor_depth entries and releases one matching
        // entry. MonitorExit is permitted during exception cleanup and never changes owner.
        let status = unsafe {
            ((**raw)
                .MonitorExit
                .ok_or_else(|| native_error("Missing MonitorExit"))?)(
                raw,
                self.methods.media.as_raw(),
            )
        };
        self.monitor_depth -= 1;
        if status != JNI_OK {
            return Err(capture(self.env, Some(&self.methods.exceptions)));
        }
        Ok(())
    }
    fn cleanup(&mut self) {
        if matches!(self.env.exception_check(), Ok(true)) {
            while self.monitor_depth > 0 {
                let _ = self.exit();
            }
            return;
        }
        for i in 0..self.resources.len() {
            let id = match self.resources[i] {
                Some(Resource::Read(_)) => Some(Id::CloseRead),
                Some(Resource::Write(_)) => Some(Id::Abandon),
                _ => None,
            };
            if let Some(id) = id
                && let Err(error) = self.unary_void(id, i)
            {
                self.discard(error);
            }
            if let Some(r) = self.resources[i].take() {
                match r {
                    Resource::Crypto(v) | Resource::Read(v) | Resource::Write(v) => self.delete(v),
                }
            }
        }
        for i in 0..self.files.len() {
            if let Some(file) = self.files[i].take() {
                self.delete(file);
            }
        }
        if let Some(buffer) = self.buffer.take() {
            self.delete(buffer.into());
        }
        while self.monitor_depth > 0 {
            if let Err(error) = self.exit() {
                self.discard(error);
            }
        }
    }
}
impl Environment for Adapter<'_, '_> {
    type File = usize;
    fn io_flavor(&self) -> IoFlavor {
        IoFlavor::Android
    }
    fn files_dir(&mut self, _context: usize) -> Step<Option<usize>> {
        let object = self
            .static_call(
                Id::FilesDir,
                ReturnType::Object,
                &[jvalue {
                    l: self.context.as_raw(),
                }],
            )?
            .l();
        let object = self.checked(object)?;
        if object.is_null() {
            Ok(None)
        } else {
            self.add_file(object).map(Some)
        }
    }
    fn ensure_directory(&mut self, file: &usize) -> Step<bool> {
        let raw = self.file(*file)?;
        let result = self
            .static_call(
                Id::Ensure,
                ReturnType::Primitive(Primitive::Boolean),
                &[jvalue { l: raw }],
            )?
            .z();
        self.checked(result)
    }
    fn file_path(&mut self, file: &usize) -> Step<Text> {
        self.text_call(*file, Id::Path)
    }
    fn sdk(&mut self) -> Step<i32> {
        if let Some(sdk) = self.sdk {
            return Ok(sdk);
        }
        let result = self
            .static_call(Id::Sdk, ReturnType::Primitive(Primitive::Int), &[])?
            .i();
        let sdk = self.checked(result)?;
        self.sdk = Some(sdk);
        Ok(sdk)
    }
    fn now(&mut self) -> Step<i64> {
        let result = self
            .static_call(Id::Now, ReturnType::Primitive(Primitive::Long), &[])?
            .j();
        self.checked(result)
    }
    fn path(&mut self, file: &usize) -> Step<Text> {
        self.text_call(*file, Id::Absolute)
    }
    fn name(&mut self, file: &usize) -> Step<Text> {
        self.text_call(*file, Id::Name)
    }
    fn parent(&mut self, file: &usize) -> Step<Option<usize>> {
        let raw = self.file(*file)?;
        let result = self
            .virtual_call(raw, Id::Parent, ReturnType::Object, &[])?
            .l();
        let object = self.checked(result)?;
        if object.is_null() {
            Ok(None)
        } else {
            self.add_file(object).map(Some)
        }
    }
    fn child(&mut self, file: &usize, name: &Text) -> Step<usize> {
        let raw = self.file(*file)?;
        let name = self.string(name)?;
        let result = self.static_call(
            Id::Child,
            ReturnType::Object,
            &[jvalue { l: raw }, jvalue { l: name.as_raw() }],
        );
        self.delete(name);
        let object = result?.l();
        let object = self.checked(object)?;
        self.add_file(object)
    }
    fn duplicate_file(&mut self, file: &usize) -> Step<usize> {
        self.capacity()?;
        let raw = self.file(*file)?;
        // SAFETY: raw remains live in files while NewLocalRef duplicates its reference.
        let object = unsafe { JObject::from_raw(raw) };
        let result = self.env.new_local_ref(&object);
        let object = self.checked(result)?;
        self.add_file(object)
    }
    fn release_file(&mut self, file: usize) {
        if let Some(object) = self.files.get_mut(file).and_then(Option::take) {
            self.delete(object);
        }
    }
    fn entry(&mut self, index: usize) -> Step<Option<usize>> {
        self.capacity()?;
        let index = jint::try_from(index).map_err(|_| native_error("Date entry index overflow"))?;
        let result = self.env.get_object_array_element(&self.entries, index);
        let object = self.checked(result)?;
        if object.is_null() {
            Ok(None)
        } else {
            self.add_file(object).map(Some)
        }
    }
    fn mtime(&mut self, file: &usize) -> Step<i64> {
        let raw = self.file(*file)?;
        let result = self
            .virtual_call(raw, Id::Mtime, ReturnType::Primitive(Primitive::Long), &[])?
            .j();
        self.checked(result)
    }
    fn birth(&mut self, file: &usize) -> Step<i64> {
        let raw = self.file(*file)?;
        let result = self
            .static_call(
                Id::Birth,
                ReturnType::Primitive(Primitive::Long),
                &[jvalue { l: raw }],
            )?
            .j();
        self.checked(result)
    }
    fn directory(&mut self, file: &usize) -> Step<bool> {
        let raw = self.file(*file)?;
        let result = self
            .virtual_call(
                raw,
                Id::Directory,
                ReturnType::Primitive(Primitive::Boolean),
                &[],
            )?
            .z();
        self.checked(result)
    }
    fn new_digest(&mut self) -> Step<Handle> {
        let slot = Self::slot(&mut self.resources)?;
        let result = self
            .static_call(Id::NewDigest, ReturnType::Object, &[])?
            .l();
        let object = self.checked(result)?;
        self.resources[slot] = Some(Resource::Crypto(object));
        Ok(slot)
    }
    fn digest(&mut self, handle: Handle, path: &Text) -> Step<Vec<u8>> {
        let raw = self.resource(handle)?;
        let path = self.string(path)?;
        let result = self.static_call(
            Id::Digest,
            ReturnType::Object,
            &[jvalue { l: raw }, jvalue { l: path.as_raw() }],
        );
        self.delete(path);
        let result = result?.l();
        let object = self.checked(result)?;
        let bytes = jni::objects::JByteArray::from(object);
        let result = (|| {
            let length = self.env.get_array_length(&bytes);
            let length = usize::try_from(self.checked(length)?).map_err(|_| Failure::oom())?;
            let mut out = Vec::new();
            out.try_reserve_exact(length).map_err(|_| Failure::oom())?;
            out.resize(length, 0u8);
            // SAFETY: u8 and jbyte/i8 have identical size/alignment; this exclusive view preserves every bit.
            let signed =
                unsafe { std::slice::from_raw_parts_mut(out.as_mut_ptr().cast::<i8>(), out.len()) };
            let result = self.env.get_byte_array_region(&bytes, 0, signed);
            self.checked(result)?;
            Ok(out)
        })();
        self.delete(bytes.into());
        result
    }
    fn release_digest(&mut self, handle: Handle) {
        if let Some(r) = self.resources.get_mut(handle).and_then(Option::take) {
            match r {
                Resource::Crypto(v) | Resource::Read(v) | Resource::Write(v) => self.delete(v),
            }
        }
    }
    fn cache_file(&mut self, store: &Text, name: &Text) -> Step<Text> {
        let store = self.string(store)?;
        let name_result = self.string(name);
        let name = match name_result {
            Ok(v) => v,
            Err(e) => {
                self.delete(store);
                return Err(e);
            }
        };
        let result = self.static_call(
            Id::CacheFile,
            ReturnType::Object,
            &[jvalue { l: store.as_raw() }, jvalue { l: name.as_raw() }],
        );
        self.delete(store);
        self.delete(name);
        let result = result?.l();
        let object = self.checked(result)?;
        self.text(object)
    }
    fn lock_load(&mut self) -> Step<Handle> {
        self.enter()?;
        Ok(self.monitor_depth)
    }
    fn unlock_load(&mut self, _handle: Handle) -> Step<()> {
        self.exit()
    }
    fn open(&mut self, path: &Text) -> Step<Handle> {
        let slot = Self::slot(&mut self.resources)?;
        let path = self.string(path)?;
        let result = self.static_call(Id::Open, ReturnType::Object, &[jvalue { l: path.as_raw() }]);
        self.delete(path);
        let result = result?.l();
        let object = self.checked(result)?;
        self.resources[slot] = Some(Resource::Read(object));
        Ok(slot)
    }
    fn read(&mut self, handle: Handle, bytes: &mut [u8]) -> Step<usize> {
        let raw = self.resource(handle)?;
        let buffer = self.io_buffer(bytes.len())?;
        let length = jint::try_from(bytes.len()).map_err(|_| Failure::oom())?;
        let result = self
            .static_call(
                Id::Read,
                ReturnType::Primitive(Primitive::Int),
                &[
                    jvalue { l: raw },
                    jvalue { l: buffer },
                    jvalue { i: length },
                ],
            )?
            .i();
        let count = self.checked(result)?;
        if count < -1 || count > length {
            return Err(native_error("Invalid date read count"));
        }
        if count <= 0 {
            return Ok(0);
        }
        let count = count as usize;
        // SAFETY: JNI jbyte is signed8; the exact same exclusive u8 storage is writable as i8.
        let signed =
            unsafe { std::slice::from_raw_parts_mut(bytes.as_mut_ptr().cast::<i8>(), count) };
        let result = self.env.get_byte_array_region(
            self.buffer
                .as_ref()
                .ok_or_else(|| native_error("Missing date buffer"))?,
            0,
            signed,
        );
        self.checked(result)?;
        Ok(count)
    }
    fn available(&mut self, handle: Handle) -> Step<bool> {
        let raw = self.resource(handle)?;
        let result = self
            .static_call(
                Id::Available,
                ReturnType::Primitive(Primitive::Int),
                &[jvalue { l: raw }],
            )?
            .i();
        Ok(self.checked(result)? > 0)
    }
    fn close_read(&mut self, handle: Handle) -> Step<()> {
        self.close_resource(handle, Id::CloseRead, true)
    }
    fn prepare_write(&mut self, path: &Text) -> Step<Handle> {
        let slot = Self::slot(&mut self.resources)?;
        let path = self.string(path)?;
        let result = self.static_call(
            Id::Prepare,
            ReturnType::Object,
            &[jvalue { l: path.as_raw() }],
        );
        self.delete(path);
        let result = result?.l();
        let object = self.checked(result)?;
        self.resources[slot] = Some(Resource::Write(object));
        Ok(slot)
    }
    fn start(&mut self, handle: Handle) -> Step<()> {
        self.unary_void(Id::Start, handle)
    }
    fn write(&mut self, handle: Handle, bytes: &[u8]) -> Step<()> {
        let raw = self.resource(handle)?;
        let buffer = self.io_buffer(bytes.len())?;
        // SAFETY: u8 and JNI jbyte are bit-equivalent8-bit values; the shared view is read-only.
        let signed =
            unsafe { std::slice::from_raw_parts(bytes.as_ptr().cast::<i8>(), bytes.len()) };
        let result = self.env.set_byte_array_region(
            self.buffer
                .as_ref()
                .ok_or_else(|| native_error("Missing date buffer"))?,
            0,
            signed,
        );
        self.checked(result)?;
        self.static_call(
            Id::Write,
            ReturnType::Primitive(Primitive::Void),
            &[
                jvalue { l: raw },
                jvalue { l: buffer },
                jvalue {
                    i: jint::try_from(bytes.len()).map_err(|_| Failure::oom())?,
                },
            ],
        )?;
        Ok(())
    }
    fn flush(&mut self, handle: Handle) -> Step<()> {
        self.unary_void(Id::Flush, handle)
    }
    fn finish(&mut self, handle: Handle) -> Step<()> {
        self.close_resource(handle, Id::Finish, false)
    }
    fn fail(&mut self, handle: Handle) -> Step<()> {
        self.close_resource(handle, Id::Fail, false)
    }
    fn suppress(&mut self, primary: &mut Failure, secondary: Failure) -> Step<()> {
        if let (Some(p), Some(s)) = (primary.throwable, secondary.throwable) {
            let result = self.virtual_call(
                p as jobject,
                Id::Suppressed,
                ReturnType::Primitive(Primitive::Void),
                &[jvalue { l: s as jobject }],
            );
            self.discard(secondary);
            result.map(|_| ())
        } else {
            primary.suppress(secondary)
        }
    }
    fn discard(&mut self, error: Failure) {
        if let Some(raw) = error.throwable {
            // SAFETY: this is a still-live local created by ExceptionOccurred, and this discard
            // consumes the Failure; no native code will dereference that local again.
            self.delete(unsafe { JObject::from_raw(raw as jobject) });
        }
        for suppressed in error.suppressed {
            self.discard(suppressed);
        }
    }
}
impl Drop for Adapter<'_, '_> {
    fn drop(&mut self) {
        self.cleanup();
    }
}
fn raise_native(env: &mut JNIEnv<'_>, class: &CStr, message: &CStr) {
    if !matches!(env.exception_check(), Ok(false)) {
        return;
    }
    let raw = env.get_raw();
    // SAFETY: current-thread JNI table, static ASCII C strings and a live bootstrap class.
    unsafe {
        if let (Some(find), Some(throw)) = ((**raw).FindClass, (**raw).ThrowNew) {
            let cls = find(raw, class.as_ptr());
            if !cls.is_null() {
                let _ = throw(raw, cls, message.as_ptr());
            }
        }
    }
}
pub(crate) fn raise_error(env: &mut JNIEnv<'_>, error: Failure) {
    if matches!(env.exception_check(), Ok(true)) {
        return;
    }
    if let Some(raw) = error.throwable {
        // SAFETY: capture retained this exact Throwable local and did not delete it before raise.
        let thrown = unsafe { JThrowable::from_raw(raw as jobject) };
        let _ = env.throw(thrown);
        return;
    }
    let kind = if error.kind == Kind::OutOfMemory {
        c"java/lang/OutOfMemoryError"
    } else if error.class == "java.lang.NullPointerException" {
        c"java/lang/NullPointerException"
    } else {
        c"java/lang/RuntimeException"
    };
    raise_native(env, kind, c"RustDates native operation failed");
}
// Shared by the original JNI entrypoints and the same-DLL scanner transaction.
// Failure retains its original Throwable local with no VM exception pending during cleanup.
fn in_frame<'local, T>(
    env: &mut JNIEnv<'local>,
    context: JObject<'local>,
    entries: JObjectArray<'local>,
    op: impl FnOnce(&MediaDates<Store>, &mut Adapter<'_, 'local>) -> Step<T>,
) -> Step<T> {
    let mut adapter = Adapter::new(env, context, entries)?;
    let result = op(&MediaDates::new(Store), &mut adapter);
    adapter.cleanup();
    result
}
fn monitored<E: Environment, T>(env: &mut E, run: impl FnOnce(&mut E) -> Step<T>) -> Step<T> {
    let token = env.lock_load()?;
    let result = run(env);
    let exit = env.unlock_load(token);
    match result {
        Err(primary) => {
            if let Err(secondary) = exit {
                env.discard(secondary);
            }
            Err(primary)
        }
        Ok(value) => {
            exit?;
            Ok(value)
        }
    }
}
/// Same unique process Store; callers never hold a Rust state guard across platform work.
pub(crate) fn created_in<E: Environment>(env: &mut E, file: Option<&E::File>) -> Step<i64> {
    MediaDates::new(Store).created(env, file)
}
pub(crate) fn modified_in<E: Environment>(env: &mut E, file: Option<&E::File>) -> Step<i64> {
    MediaDates::new(Store).modified(env, file)
}
/// Matches the original synchronized public isNew, including same-thread reentrancy.
pub(crate) fn is_new_in<E: Environment>(env: &mut E, file: Option<&E::File>) -> Step<bool> {
    monitored(env, |env| MediaDates::new(Store).is_new(env, file))
}
/// Entire observe transaction owns MediaDates.class; metadata remains branch-lazy.
pub(crate) fn observe_in<E: Environment>(
    env: &mut E,
    directory: Option<&E::File>,
    count: Option<usize>,
) -> Step<()> {
    monitored(env, |env| {
        MediaDates::new(Store).observe(env, directory, count)
    })
}
pub(crate) fn cached_album_dates(left: &[u16], right: &[u16], created: bool) -> Step<Option<(i64, i64)>> {
    Store.read(|state| {
        let dates = if created { &state.created } else { &state.modified };
        dates.get(left).copied().zip(dates.get(right).copied())
    })
}

/// Read one consistent time snapshot from the already observed paths.
/// Partial results stay private to the caller and are discarded on a miss.
pub(crate) fn fill_cached_sort_dates<'a>(
    created: bool,
    pairs: &mut [i64],
    paths: impl Iterator<Item = Option<&'a [u16]>>,
) -> Step<bool> {
    Store.read(|state| {
        let dates = if created { &state.created } else { &state.modified };
        for (key, path) in pairs.chunks_exact_mut(2).zip(paths) {
            let Some(time) = path
                .filter(|value| ordinary_absolute(value))
                .and_then(|value| dates.get(value))
            else {
                return false;
            };
            key[1] = *time;
        }
        true
    })
}

pub(crate) fn ordinary_absolute(path: &[u16]) -> bool {
    path.first() == Some(&47)
        && (path.len() == 1 || path.last() != Some(&47))
        && !path.windows(2).any(|pair| pair == [47, 47])
        && !path.contains(&0)
}

#[cfg(test)]
#[test]
fn priority_paths_match_component_ancestors() {
    fn text(path: &str) -> Text {
        path.encode_utf16().collect()
    }
    let roots = HashSet::from([text("/reading/new"), text("/多/書𐀀"), text("/p/..")]);
    assert!(has_new_ancestor(&roots, &text("/reading/new")));
    assert!(has_new_ancestor(&roots, &text("/reading/new/chapter/0001")));
    assert!(has_new_ancestor(&roots, &text("/多/書𐀀/page")));
    assert!(has_new_ancestor(&roots, &text("/p/../child")));
    assert!(!has_new_ancestor(&roots, &text("/reading/newer/chapter")));
    assert!(has_new_ancestor(&HashSet::from([text("/")]), &text("/reading")));
    assert!(ordinary_absolute(&text("/")));
    assert!(!ordinary_absolute(&text("relative")));
    assert!(!ordinary_absolute(&text("/repeated//slash")));
    assert!(!ordinary_absolute(&text("/trailing/")));
    assert!(!ordinary_absolute(&[47, 0]));
}

fn has_new_ancestor(roots: &HashSet<Text>, mut path: &[u16]) -> bool {
    loop {
        if roots.contains(path) {
            return true;
        }
        match path.iter().rposition(|unit| *unit == 47) {
            Some(index) if path.len() > 1 => path = &path[..index.max(1)],
            _ => return false,
        }
    }
}

/// Read the same fields in the ranker's original order, retaining one adapter
/// for the whole batch. Match File.lastModified's SecurityException fallback.
#[inline(never)]
pub(crate) fn fill_priority_dates(
    env: &mut JNIEnv<'_>,
    files: &JObjectArray<'_>,
    paths: &[u16],
    metadata: &mut [i64],
) -> Step<()> {
    let entries = env.new_local_ref(files).map_err(|_| capture(env, None))?;
    let entries = env.auto_local(JObjectArray::from(entries));
    let album_class = find(env, c"com/alensw/a/e")?;
    let album_class = env.auto_local(album_class);
    in_frame(env, JObject::null(), JObjectArray::default(), |engine, adapter| {
        let mut rest = paths;
        for (index, rank) in metadata.chunks_exact_mut(4).enumerate() {
            let len = usize::try_from(rank[3])
                .map_err(|_| native_error("Negative priority path length"))?;
            let (path, remaining) = rest.split_at_checked(len)
                .ok_or_else(|| native_error("Truncated priority path"))?;
            rest = remaining;
            adapter.capacity()?;
            let file = adapter.env.get_object_array_element(&entries, index as jint);
            let file = adapter.checked(file)?;
            let ordinary = if ordinary_absolute(path) {
                let class = adapter.env.get_object_class(&file);
                let class = adapter.checked(class)?;
                let class = adapter.env.auto_local(class);
                let plain = adapter.env.is_same_object(&class, &adapter.methods._file);
                adapter.checked(plain)? || {
                    let album = adapter.env.is_same_object(&class, &album_class);
                    adapter.checked(album)?
                }
            } else {
                false
            };
            let file = adapter.add_file(file)?;
            // These two pinned classes inherit File.getPath/getAbsolutePath/getParentFile.
            // For a normalized absolute path, their parent chain is exactly its prefixes.
            let recent = if ordinary {
                monitored(adapter, |_| engine.state.read(|s| has_new_ancestor(&s.new_roots, path)))?
            } else {
                is_new_in(adapter, Some(&file))?
            };
            let modified = match adapter.mtime(&file) {
                Ok(value) => value,
                Err(error) if error.kind == Kind::Security => {
                    adapter.discard(error);
                    0
                }
                Err(error) => return Err(error),
            };
            let created = created_in(adapter, Some(&file))?;
            adapter.release_file(file);
            rank[..3].copy_from_slice(&[i64::from(recent), modified, created]);
        }
        if !rest.is_empty() {
            return Err(native_error("Unexpected trailing priority path"));
        }
        Ok(())
    })
}
fn boundary<'local, T: Default>(
    mut env: JNIEnv<'local>,
    context: JObject<'local>,
    entries: JObjectArray<'local>,
    op: impl FnOnce(&MediaDates<Store>, &mut Adapter<'_, 'local>) -> Step<T>,
) -> T {
    match catch_unwind(AssertUnwindSafe(|| {
        in_frame(&mut env, context, entries, op)
    })) {
        Ok(Ok(value)) => value,
        Ok(Err(error)) => {
            raise_error(&mut env, error);
            T::default()
        }
        Err(payload) => {
            std::mem::forget(payload);
            raise_native(
                &mut env,
                c"java/lang/RuntimeException",
                c"RustDates native panic",
            );
            T::default()
        }
    }
}
// SAFETY: exact private static RustDates.nativeProtocol()I JNI descriptor.
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustDates_nativeProtocol(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
) -> jint {
    1
}
// SAFETY: exact private static nativeConfigure(Context)V JNI descriptor.
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustDates_nativeConfigure<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    context: JObject<'local>,
) {
    if context.is_null() {
        return;
    }
    boundary(env, context, JObjectArray::default(), |engine, adapter| {
        engine.configure(adapter, Some(0))
    });
}
// SAFETY: exact private static nativeModified(File)J JNI descriptor.
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustDates_nativeModified<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    file: JObject<'local>,
) -> jlong {
    if file.is_null() {
        return 0;
    }
    boundary(
        env,
        JObject::null(),
        JObjectArray::default(),
        |_engine, adapter| {
            let file = adapter.add_file(file)?;
            modified_in(adapter, Some(&file))
        },
    )
}
// SAFETY: exact private static nativeCreated(File)J JNI descriptor.
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustDates_nativeCreated<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    file: JObject<'local>,
) -> jlong {
    if file.is_null() {
        return 0;
    }
    boundary(
        env,
        JObject::null(),
        JObjectArray::default(),
        |_engine, adapter| {
            let file = adapter.add_file(file)?;
            created_in(adapter, Some(&file))
        },
    )
}
// SAFETY: exact private static nativeIsNew(File)Z JNI descriptor.
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustDates_nativeIsNew<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    file: JObject<'local>,
) -> jboolean {
    if file.is_null() {
        return 0;
    }
    let value: bool = boundary(
        env,
        JObject::null(),
        JObjectArray::default(),
        |_engine, adapter| {
            let file = adapter.add_file(file)?;
            is_new_in(adapter, Some(&file))
        },
    );
    u8::from(value)
}
// SAFETY: exact private static nativeObserveDirectory(File,File[])V JNI descriptor.
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustDates_nativeObserveDirectory<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    directory: JObject<'local>,
    entries: JObjectArray<'local>,
) {
    if directory.is_null() || entries.is_null() {
        return;
    }
    boundary(env, JObject::null(), entries, |_engine, adapter| {
        let length = adapter.env.get_array_length(&adapter.entries);
        let length = usize::try_from(adapter.checked(length)?)
            .map_err(|_| native_error("Negative entry count"))?;
        if length > 1_000_000 {
            return Ok(());
        }
        let directory = adapter.add_file(directory)?;
        observe_in(adapter, Some(&directory), Some(length))
    });
}

// Host-only JNI oracle hooks. Android production builds do not enable this feature.
// SAFETY: exact private static DatesVerification.nativeReset()V descriptor.
#[cfg(feature = "dates-verification")]
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_DatesVerification_nativeReset<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
) {
    boundary(
        env,
        JObject::null(),
        JObjectArray::default(),
        |engine, adapter| {
            adapter.enter()?;
            quickpic_dates::port::verification_reset(&engine.state)
        },
    )
}
// SAFETY: exact private static DatesVerification.nativeSnapshot()String descriptor.
#[cfg(feature = "dates-verification")]
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_DatesVerification_nativeSnapshot<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
) -> jni::sys::jstring {
    boundary(
        env,
        JObject::null(),
        JObjectArray::default(),
        |engine, adapter| {
            adapter.enter()?;
            let snapshot = quickpic_dates::port::verification_snapshot(&engine.state)?;
            let text = quickpic_dates::port::utf16(&snapshot)?;
            Ok(adapter.string(&text)?.into_raw())
        },
    )
}
// SAFETY: exact private static DatesVerification.nativeTarget(File)String descriptor.
#[cfg(feature = "dates-verification")]
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_DatesVerification_nativeTarget<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    file: JObject<'local>,
) -> jni::sys::jstring {
    if file.is_null() {
        return std::ptr::null_mut();
    }
    boundary(
        env,
        JObject::null(),
        JObjectArray::default(),
        |engine, adapter| {
            adapter.enter()?;
            let file = adapter.add_file(file)?;
            if let Some(path) = engine.verification_target(adapter, &file)? {
                Ok(adapter.string(&path)?.into_raw())
            } else {
                Ok(std::ptr::null_mut())
            }
        },
    )
}

#[cfg(test)]
mod owner_tests {
    use super::*;
    static SERIAL: Mutex<()> = Mutex::new(());
    fn values() -> Dates {
        Dates::from([(vec![47, 112], 7)])
    }
    #[test]
    fn null_allocation_is_error_without_publishing_owner() {
        let _serial = SERIAL.lock().unwrap();
        assert_eq!(OWNER_LIVE.load(Ordering::SeqCst), 0);
        OWNER_FAIL_NEXT.store(true, Ordering::SeqCst);
        let error = SharedMap::new(values())
            .err()
            .expect("injected null must fail");
        assert!(error.kind == Kind::OutOfMemory);
        assert_eq!(OWNER_LIVE.load(Ordering::SeqCst), 0);
    }
    #[test]
    fn invalidated_cache_releases_only_after_last_local_owner() {
        let _serial = SERIAL.lock().unwrap();
        let original = SharedMap::new(values()).ok().expect("small owner");
        let local = original.clone();
        let mut cache = std::collections::HashMap::from([(vec![47], original)]);
        drop(cache.remove(&vec![47]));
        assert_eq!(OWNER_LIVE.load(Ordering::SeqCst), 1);
        assert_eq!(local.values().get(&[47, 112][..]), Some(&7));
        drop(local);
        assert_eq!(OWNER_LIVE.load(Ordering::SeqCst), 0);
    }
    #[test]
    fn concurrent_clone_drop_has_one_bounded_live_allocation() {
        let _serial = SERIAL.lock().unwrap();
        let original = SharedMap::new(values()).ok().expect("small owner");
        let mut threads = Vec::new();
        for _ in 0..4 {
            let owner = original.clone();
            threads.push(std::thread::spawn(move || {
                for _ in 0..1000 {
                    let copy = owner.clone();
                    assert_eq!(copy.values().get(&[47, 112][..]), Some(&7));
                }
            }));
        }
        for thread in threads {
            thread.join().expect("owner thread");
        }
        // SAFETY: original remains the live sole owner after all workers joined.
        let count = unsafe { original.0.as_ref().count.load(Ordering::Acquire) };
        assert_eq!(count, 1);
        assert_eq!(OWNER_LIVE.load(Ordering::SeqCst), 1);
        drop(original);
        assert_eq!(OWNER_LIVE.load(Ordering::SeqCst), 0);
    }
}
