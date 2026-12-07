use super::jni_support::{self as js, Failure, Monitor, Result, Scope, lower, reserve};
use super::owner::{self, Binding, ExtensionRef, Extensions, Lease};
use crate::directory::{self, Names, PathBuffer};
use jni::JNIEnv;
use jni::objects::{
    JClass, JLongArray, JMethodID, JObject, JObjectArray, JStaticMethodID, JString, JValue,
};
use jni::signature::{Primitive, ReturnType};
use jni::sys::{jboolean, jint, jobject, jvalue};
use std::panic::{AssertUnwindSafe, catch_unwind};
use std::sync::OnceLock;
use std::sync::atomic::Ordering;

pub(super) fn boundary<T>(
    env: &mut JNIEnv<'_>,
    fallback: T,
    operation: impl FnOnce(&mut JNIEnv<'_>, &Scope) -> Result<T>,
) -> T {
    let scope = Scope::new(env);
    match catch_unwind(AssertUnwindSafe(|| operation(env, &scope))) {
        Ok(Ok(value)) => value,
        Ok(Err(error)) => {
            js::raise(env, error);
            fallback
        }
        Err(_) => {
            js::raise(env, Failure::Internal);
            fallback
        }
    }
}
#[derive(Clone, Copy)]
struct FileMethods {
    path: JMethodID,
    name: JMethodID,
    directory: JMethodID,
    file: JMethodID,
    exists: JMethodID,
    modified: JMethodID,
    length: JMethodID,
    list: JMethodID,
}
fn files(env: &mut JNIEnv<'_>) -> Result<FileMethods> {
    static IDS: OnceLock<FileMethods> = OnceLock::new();
    if let Some(ids) = IDS.get() {
        return Ok(*ids);
    }
    let class = env.find_class("java/io/File")?;
    let mut method =
        |name, signature| -> Result<JMethodID> { Ok(env.get_method_id(&class, name, signature)?) };
    let ids = FileMethods {
        path: method("getPath", "()Ljava/lang/String;")?,
        name: method("getName", "()Ljava/lang/String;")?,
        directory: method("isDirectory", "()Z")?,
        file: method("isFile", "()Z")?,
        exists: method("exists", "()Z")?,
        modified: method("lastModified", "()J")?,
        length: method("length", "()J")?,
        list: method("listFiles", "()[Ljava/io/File;")?,
    };
    // java.io.File belongs to the bootstrap loader and lives for this VM.
    let _ = IDS.set(ids);
    Ok(ids)
}
fn bool_method(env: &mut JNIEnv<'_>, object: &JObject<'_>, method: JMethodID) -> Result<bool> {
    // SAFETY: FileMethods resolves this exact ()Z method on bootstrap File;
    // every caller object was validated/constructed as File and is locally rooted.
    Ok(unsafe {
        env.call_method_unchecked(
            object,
            method,
            ReturnType::Primitive(Primitive::Boolean),
            &[],
        )
    }?
    .z()?)
}
fn long_method(env: &mut JNIEnv<'_>, object: &JObject<'_>, method: JMethodID) -> Result<i64> {
    // SAFETY: FileMethods resolves ()J on File; every caller is a live File.
    Ok(unsafe {
        env.call_method_unchecked(object, method, ReturnType::Primitive(Primitive::Long), &[])
    }?
    .j()?)
}
fn object_method<'l>(
    env: &mut JNIEnv<'l>,
    object: &JObject<'_>,
    method: JMethodID,
) -> Result<JObject<'l>> {
    // SAFETY: only cached File getPath/getName/listFiles IDs reach here, each
    // no-argument reference-returning method, on a live File receiver.
    Ok(unsafe { env.call_method_unchecked(object, method, ReturnType::Object, &[]) }?.l()?)
}
fn capture<'s>(scope: &'s Scope, lock: &JObject<'_>, id: jint) -> Result<Option<Lease<'s>>> {
    let _monitor = Monitor::enter(scope, lock)?;
    owner::lookup(scope, id)
}
fn parse(env: &mut JNIEnv<'_>, helper: &JClass<'_>, text: &JString<'_>) -> Result<ExtensionRef> {
    let mut input = Vec::new();
    if !text.is_null() {
        js::units(env, text, &mut input)?;
    }
    let mut values = Extensions::new();
    let mut output = Vec::new();
    let mut cached = None;
    for part in input.split(|unit| *unit == 47) {
        if part.len() < 2 || (part[0] != 73 && part[0] != 86) {
            continue;
        }
        lower(env, helper, &mut cached, &part[1..], &mut output)?;
        if output.contains(&46) || output.contains(&92) {
            continue;
        }
        if !values.contains_key(output.as_slice()) {
            values.try_reserve(1).map_err(|_| Failure::Allocation)?;
        }
        let mut key = Vec::new();
        reserve(&mut key, output.len())?;
        key.extend_from_slice(&output);
        values.insert(key, part[0]);
    }
    ExtensionRef::new(values)
}
fn header_directory<'l>(
    env: &mut JNIEnv<'l>,
    file: &JObject<'_>,
    ids: FileMethods,
) -> Result<Option<JObject<'l>>> {
    let value = object_method(env, file, ids.path)?;
    if value.is_null() {
        return Ok(None);
    }
    let path = JString::from(value);
    let mut units = Vec::new();
    js::units(env, &path, &mut units)?;
    if units.is_empty() || units.contains(&0) {
        return Ok(None);
    }
    Ok(Some(env.new_object(
        "java/io/File",
        "(Ljava/lang/String;)V",
        &[JValue::Object(&path)],
    )?))
}
enum Listing<'l> {
    Raw(Names),
    Java(JObjectArray<'l>),
}
impl Listing<'_> {
    fn len(&self, env: &JNIEnv<'_>) -> Result<usize> {
        match self {
            Self::Raw(names) => Ok(names.len()),
            Self::Java(files) => Ok(env.get_array_length(files)? as usize),
        }
    }
}
fn java_list<'l>(
    env: &mut JNIEnv<'l>,
    directory: &JObject<'_>,
    ids: FileMethods,
) -> Result<Option<Listing<'l>>> {
    let array = object_method(env, directory, ids.list)?;
    Ok(if array.is_null() {
        None
    } else {
        Some(Listing::Java(JObjectArray::from(array)))
    })
}
fn observe(
    env: &mut JNIEnv<'_>,
    helper: &JClass<'_>,
    directory: &JObject<'_>,
    listing: &Listing<'_>,
    lexical: &[u16],
) -> Result<()> {
    match listing {
        Listing::Java(array) => {
            env.call_static_method(
                helper,
                "observeListed",
                "(Ljava/io/File;[Ljava/io/File;)V",
                &[JValue::Object(directory), JValue::Object(array)],
            )?;
        }
        Listing::Raw(names) => {
            if let Err(error) = crate::dates_posix::observe_scan(lexical, names) {
                if !error.optional_io() {
                    crate::dates::raise_error(env, error);
                    return Err(Failure::Java);
                }
            }
        }
    }
    Ok(())
}
fn callback(
    env: &mut JNIEnv<'_>,
    lease: &Lease<'_>,
    folder: &JObject<'_>,
    kind: u16,
    time: jint,
    size: i64,
    name: &JString<'_>,
) -> Result<bool> {
    let binding = &lease.entry().binding;
    if let Some((class, method)) = &binding.reflection {
        let class: &JClass<'_> = class.object().into();
        let args = [
            jvalue {
                l: binding.method.object().as_raw(),
            },
            jvalue { l: folder.as_raw() },
            jvalue { c: kind },
            jvalue { i: time },
            jvalue { j: size },
            jvalue { l: name.as_raw() },
        ];
        // SAFETY: binding resolved the exact typed captured-invoke helper on
        // this global class. It runs the original reflection catch(Exception),
        // preserving dynamic private Method access and argument-allocation Errors.
        return Ok(unsafe {
            env.call_static_method_unchecked(
                class,
                *method,
                ReturnType::Primitive(Primitive::Boolean),
                &args,
            )
        }?
        .z()?);
    }
    let args = [
        jvalue { c: kind },
        jvalue { i: time },
        jvalue { j: size },
        jvalue { l: name.as_raw() },
    ];
    // SAFETY: original create validated exact (char,int,long,String)->void;
    // receiver class was checked, global binding and local name stay alive.
    match unsafe {
        env.call_method_unchecked(
            folder,
            binding.id,
            ReturnType::Primitive(Primitive::Void),
            &args,
        )
    } {
        Ok(_) => Ok(true),
        Err(jni::errors::Error::JavaException) => {
            env.exception_clear()?;
            Ok(false)
        }
        Err(_) => Err(Failure::Java),
    }
}
fn seconds(millis: i64) -> jint {
    (millis / 1000).clamp(0, i32::MAX as i64) as jint
}
fn security_result(env: &mut JNIEnv<'_>, class: &JClass<'_>, result: Result<jint>) -> Result<jint> {
    match result {
        Err(Failure::Java) if env.exception_check()? => {
            let throwable = env.exception_occurred()?;
            env.exception_clear()?;
            if env.is_instance_of(&throwable, class)? {
                Ok(-3)
            } else {
                env.throw(throwable)?;
                Err(Failure::Java)
            }
        }
        other => other,
    }
}
const BATCH_ROWS: usize = 128;

struct FolderBatch {
    apply: JStaticMethodID,
    names: Vec<u16>,
    rows: Vec<i64>,
}

impl FolderBatch {
    fn new(apply: JStaticMethodID) -> Self {
        Self {
            apply,
            names: Vec::new(),
            rows: Vec::new(),
        }
    }

    fn push(&mut self, kind: u16, time: jint, size: i64, name: &[u16]) -> Result<()> {
        reserve(&mut self.names, name.len())?;
        reserve(&mut self.rows, 4)?;
        self.names.extend_from_slice(name);
        self.rows
            .extend([i64::from(kind), i64::from(time), size, name.len() as i64]);
        Ok(())
    }

    fn flush(
        &mut self,
        env: &mut JNIEnv<'_>,
        helper: &JClass<'_>,
        folder: &JObject<'_>,
    ) -> Result<bool> {
        if self.rows.is_empty() {
            return Ok(true);
        }
        let names = env.new_char_array(self.names.len() as jint)?;
        let names = env.auto_local(names);
        env.set_char_array_region(&names, 0, &self.names)?;
        let rows = env.new_long_array(self.rows.len() as jint)?;
        let rows = env.auto_local(rows);
        env.set_long_array_region(&rows, 0, &self.rows)?;
        let args = [
            jvalue { l: folder.as_raw() },
            jvalue { l: names.as_raw() },
            jvalue { l: rows.as_raw() },
        ];
        // SAFETY: Binding resolved the exact batch signature on this helper;
        // scan verifies the exact album receiver class and both arrays are rooted.
        let accepted = unsafe {
            env.call_static_method_unchecked(
                helper,
                self.apply,
                ReturnType::Primitive(Primitive::Boolean),
                &args,
            )
        }?
        .z()?;
        self.names.clear();
        self.rows.clear();
        Ok(accepted)
    }
}

struct Scan<'a, 'l> {
    helper: JClass<'l>,
    folder: JObject<'l>,
    flags: jint,
    folders: bool,
    lease: &'a Lease<'a>,
}
fn scan(env: &mut JNIEnv<'_>, request: Scan<'_, '_>) -> Result<jint> {
    let entry = request.lease.entry();
    if entry.canceled.load(Ordering::SeqCst) {
        return Ok(-4);
    }
    let class: &JClass<'_> = entry.binding.class.object().into();
    if request.folder.is_null()
        || !env.is_instance_of(&request.folder, "java/io/File")?
        || !env.is_instance_of(&request.folder, class)?
    {
        return Ok(-2);
    }
    let ids = files(env)?;
    // These path getter/constructor operations are outside original Security catch.
    let Some(directory) = header_directory(env, &request.folder, ids)? else {
        return Ok(-2);
    };
    let security = env.find_class("java/lang/SecurityException")?;
    let result = (|| -> Result<jint> {
        let value = object_method(env, &directory, ids.path)?;
        let normalized = JString::from(value);
        let mut units = Vec::new();
        js::units(env, &normalized, &mut units)?;
        let mut raw = Vec::new();
        let mut path = match directory::encode_path(&units, &mut raw) {
            Ok(()) => Some(PathBuffer::new(&raw)?),
            Err(directory::Error::Allocation) => return Err(Failure::Allocation),
            Err(_) => None,
        };
        if let Some(path) = path.as_mut() {
            if !path.root()?.is_some_and(|meta| meta.is_directory()) {
                return Ok(-3);
            }
            if !request.folders && request.flags & 8 != 0 && path.exists(b".nomedia")? {
                return Ok(-3);
            }
        } else {
            if !bool_method(env, &directory, ids.directory)? {
                return Ok(-3);
            }
            if !request.folders && request.flags & 8 != 0 {
                let marker = env.new_string(".nomedia")?;
                let marker = env.new_object(
                    "java/io/File",
                    "(Ljava/io/File;Ljava/lang/String;)V",
                    &[JValue::Object(&directory), JValue::Object(&marker)],
                )?;
                if bool_method(env, &marker, ids.exists)? {
                    return Ok(-3);
                }
            }
        }
        let listing = if let Some(path) = path.as_mut() {
            match path.list() {
                Ok(names) if names.supported() => Listing::Raw(names),
                Err(directory::Error::Allocation) => return Err(Failure::Allocation),
                _ => match java_list(env, &directory, ids)? {
                    Some(list) => list,
                    None => return Ok(-3),
                },
            }
        } else {
            match java_list(env, &directory, ids)? {
                Some(list) => list,
                None => return Ok(-3),
            }
        };
        #[cfg(feature = "scan-phase-trace")]
        env.call_static_method("com/alensw/jni/ScanPhaseTrace", "listed", "()V", &[])?;
        observe(
            env,
            &request.helper,
            &directory,
            &listing,
            &units,
        )?;
        #[cfg(feature = "scan-phase-trace")]
        env.call_static_method("com/alensw/jni/ScanPhaseTrace", "dated", "()V", &[])?;
        // All listing/date work completes before reading the immutable config.
        // No cancel poll occurs during either phase.
        let result = (|| -> Result<jint> {
            let extensions = entry
                .config
                .lock()
                .map_err(|_| Failure::Internal)?
                .try_clone()?;
            let length = listing.len(env)?;
            let mut batch = None;
            if matches!(listing, Listing::Raw(_)) {
                if let Some(apply) = entry.binding.folder_batch {
                    // Subclasses can override the callback, so only an exact e
                    // receiver may defer writes until a chunk is ready.
                    let receiver = env.get_object_class(&request.folder)?;
                    let receiver = env.auto_local(receiver);
                    if env.is_same_object(&receiver, class)? {
                        batch = Some(FolderBatch::new(apply));
                    }
                }
            }
            let mut count = 0;
            let mut cancelled = false;
            let mut name_units = Vec::new();
            let mut suffix = Vec::new();
            let mut lower_id = None;
            for index in 0..length {
                if entry.canceled.load(Ordering::SeqCst) {
                    cancelled = true;
                    break;
                }
                let java_file = match &listing {
                    Listing::Raw(_) => None,
                    Listing::Java(array) => {
                        let file = env.get_object_array_element(array, index as jint)?;
                        Some(env.auto_local(file))
                    }
                };
                let java_name = if let Some(file) = &java_file {
                    let name = JString::from(object_method(env, file.as_ref(), ids.name)?);
                    js::units(env, &name, &mut name_units)?;
                    Some(env.auto_local(name))
                } else {
                    if let Listing::Raw(names) = &listing {
                        directory::utf16(names.get(index), &mut name_units)?;
                    }
                    None
                };
                if name_units.first() == Some(&46) && request.flags & 2 == 0 {
                    continue;
                }
                let raw_name = match &listing {
                    Listing::Raw(names) => Some(names.get(index)),
                    Listing::Java(_) => None,
                };
                let mut stat_raw = || -> Result<Option<directory::Metadata>> {
                    Ok(path
                        .as_mut()
                        .ok_or(Failure::Internal)?
                        .child(raw_name.ok_or(Failure::Internal)?)?)
                };
                // The album consumes a batch of coherent rows. Keep one stat
                // result per raw entry only on that path; custom callbacks keep
                // their original checks and Date still observes independently.
                let mut raw_snapshot = None;
                let is_directory = if let Some(file) = &java_file {
                    bool_method(env, file.as_ref(), ids.directory)?
                } else {
                    let metadata = stat_raw()?;
                    if batch.is_some() {
                        raw_snapshot = Some(metadata);
                    }
                    metadata.is_some_and(|meta| meta.is_directory())
                };
                let mut raw_metadata = || match raw_snapshot {
                    Some(metadata) => Ok(metadata),
                    None => stat_raw(),
                };
                let kind = if is_directory {
                    if !request.folders && request.flags & 1 == 0 {
                        continue;
                    }
                    68
                } else {
                    if request.folders {
                        continue;
                    }
                    let is_file = if let Some(file) = &java_file {
                        bool_method(env, file.as_ref(), ids.file)?
                    } else {
                        raw_metadata()?.is_some_and(|meta| meta.is_file())
                    };
                    if !is_file {
                        continue;
                    }
                    let Some(dot) = name_units.iter().rposition(|unit| *unit == 46) else {
                        continue;
                    };
                    if dot + 1 == name_units.len() {
                        continue;
                    }
                    lower(
                        env,
                        &request.helper,
                        &mut lower_id,
                        &name_units[dot + 1..],
                        &mut suffix,
                    )?;
                    let Some(kind) = extensions.values().get(suffix.as_slice()) else {
                        continue;
                    };
                    *kind
                };
                let stat = request.flags & 0xf0 != 0;
                let time = if !stat {
                    0
                } else if let Some(file) = &java_file {
                    seconds(long_method(env, file.as_ref(), ids.modified)?)
                } else {
                    seconds(raw_metadata()?.map_or(0, |meta| meta.modified_millis()))
                };
                let size = if !stat {
                    0
                } else if let Some(file) = &java_file {
                    long_method(env, file.as_ref(), ids.length)?
                } else {
                    raw_metadata()?.map_or(0, |meta| meta.size)
                };
                let accepted = if let Some(batch) = &mut batch {
                    batch.push(kind, time, size, &name_units)?;
                    batch.rows.len() < 4 * BATCH_ROWS
                        || batch.flush(env, &request.helper, &request.folder)?
                } else if let Some(name) = &java_name {
                    callback(env, request.lease, &request.folder, kind, time, size, name)?
                } else {
                    let name = js::string(env, &name_units)?;
                    let name = env.auto_local(name);
                    callback(env, request.lease, &request.folder, kind, time, size, &name)?
                };
                if !accepted {
                    return Ok(-4);
                }
                count += 1;
            }
            if let Some(batch) = &mut batch {
                if !batch.flush(env, &request.helper, &request.folder)? {
                    return Ok(-4);
                }
            }
            Ok(if cancelled || entry.canceled.load(Ordering::SeqCst) {
                -4
            } else {
                count
            })
        })();
        // A provider invariant after date may fail, but cannot replay any loop.
        result.map_err(|error| match error {
            Failure::Codec => Failure::Internal,
            other => other,
        })
    })();
    security_result(env, &security, result)
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScannerEntry_register0(
    mut env: JNIEnv<'_>,
    helper: JClass<'_>,
    lock: JObject<'_>,
    owner_class: JClass<'_>,
    id: jint,
    method: JObject<'_>,
) {
    boundary(&mut env, (), |env, scope| {
        let binding = Binding::new(env, scope, &helper, &owner_class, &method)?;
        let value = Lease::new(scope, binding)?;
        let _monitor = Monitor::enter(scope, &lock)?;
        let replaced = owner::insert(scope, id, value)?;
        drop(_monitor);
        drop(replaced);
        Ok(())
    });
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScannerEntry_initialize0(
    mut env: JNIEnv<'_>,
    helper: JClass<'_>,
    lock: JObject<'_>,
    id: jint,
    text: JString<'_>,
) {
    boundary(&mut env, (), |env, scope| {
        let Some(lease) = capture(scope, &lock, id)? else {
            return Ok(());
        };
        #[cfg(feature = "entry-test-hooks")]
        env.call_static_method("com/alensw/jni/EntryHooks", "afterInitCapture", "()V", &[])?;
        let next = parse(env, &helper, &text)?;
        let old = std::mem::replace(
            &mut *lease.entry().config.lock().map_err(|_| Failure::Internal)?,
            next,
        );
        drop(old);
        Ok(())
    });
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScannerEntry_cancel0(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    lock: JObject<'_>,
    id: jint,
    canceled: jboolean,
) {
    boundary(&mut env, (), |env, scope| {
        let Some(lease) = capture(scope, &lock, id)? else {
            return Ok(());
        };
        #[cfg(feature = "entry-test-hooks")]
        env.call_static_method(
            "com/alensw/jni/EntryHooks",
            "afterCancelCapture",
            "()V",
            &[],
        )?;
        #[cfg(not(feature = "entry-test-hooks"))]
        let _ = env;
        lease
            .entry()
            .canceled
            .store(canceled != 0, Ordering::SeqCst);
        Ok(())
    });
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScannerEntry_destroy0(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    lock: JObject<'_>,
    id: jint,
) {
    boundary(&mut env, (), |_, scope| {
        let monitor = Monitor::enter(scope, &lock)?;
        let removed = owner::remove(scope, id)?;
        drop(monitor);
        if let Some(lease) = removed {
            lease.entry().canceled.store(true, Ordering::SeqCst);
        }
        Ok(())
    });
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScannerEntry_scan0(
    mut env: JNIEnv<'_>,
    helper: JClass<'_>,
    lock: JObject<'_>,
    id: jint,
    folder: JObject<'_>,
    flags: jint,
    folders: jboolean,
) -> jint {
    boundary(&mut env, -1, |env, scope| {
        let Some(lease) = capture(scope, &lock, id)? else {
            return Ok(-1);
        };
        scan(
            env,
            Scan {
                helper,
                folder,
                flags,
                folders: folders != 0,
                lease: &lease,
            },
        )
    })
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScannerEntry_stats0(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
) -> jobject {
    boundary(&mut env, std::ptr::null_mut(), |env, _| {
        let values = [
            owner::live()? as i64,
            owner::ENTRY_LIVE.load(Ordering::Relaxed) as i64,
            owner::EXT_LIVE.load(Ordering::Relaxed) as i64,
            js::GLOBAL_NEW.load(Ordering::Relaxed) as i64,
            js::GLOBAL_DELETE.load(Ordering::Relaxed) as i64,
            super::dates::RAW_ATTEMPTS.load(Ordering::Relaxed) as i64,
            super::dates::RAW_COMPLETED.load(Ordering::Relaxed) as i64,
        ];
        let array: JLongArray<'_> = env.new_long_array(values.len() as jint)?;
        env.set_long_array_region(&array, 0, &values)?;
        Ok(array.into_raw())
    })
}

#[cfg(feature = "entry-test-hooks")]
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_EntryHooks_config0(
    mut env: JNIEnv<'_>,
    helper: JClass<'_>,
    lock: JObject<'_>,
    id: jint,
) -> jobject {
    boundary(&mut env, std::ptr::null_mut(), |env, scope| {
        let Some(lease) = capture(scope, &lock, id)? else {
            return Ok(std::ptr::null_mut());
        };
        let config = lease
            .entry()
            .config
            .lock()
            .map_err(|_| Failure::Internal)?
            .try_clone()?;
        let length = jint::try_from(config.values().len()).map_err(|_| Failure::Allocation)?;
        let keys = env.new_object_array(length, "java/lang/String", JObject::null())?;
        let kinds = env.new_char_array(length)?;
        let mut values = Vec::new();
        reserve(&mut values, length as usize)?;
        for (index, (key, kind)) in config.values().iter().enumerate() {
            env.with_local_frame(2, |env| -> Result<()> {
                let key = js::string(env, key)?;
                env.set_object_array_element(&keys, index as jint, &key)?;
                Ok(())
            })?;
            values.push(*kind);
        }
        env.set_char_array_region(&kinds, 0, &values)?;
        Ok(env
            .call_static_method(
                helper,
                "debugConfig",
                "([Ljava/lang/String;[C)Ljava/lang/String;",
                &[JValue::Object(&keys), JValue::Object(&kinds)],
            )?
            .l()?
            .into_raw())
    })
}
