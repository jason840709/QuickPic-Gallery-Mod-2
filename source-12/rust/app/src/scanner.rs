//! Current Java scanner control flow, with one native transaction per directory.
//! Date phase A remains the original MediaDates.observeDirectory; callback phase B
//! deliberately performs fresh, separately ordered metadata reads.
use crate::directory::{self, Names, PathBuffer};
use jni::JNIEnv;
use jni::objects::{
    JCharArray, JClass, JFieldID, JMethodID, JObject, JObjectArray, JStaticMethodID, JString,
    JValue,
};
use jni::signature::{Primitive, ReturnType};
use jni::sys::{jboolean, jint, jvalue};
use std::collections::HashMap;
use std::panic::{AssertUnwindSafe, catch_unwind};

const UNSUPPORTED: jint = jint::MIN;
const HELPER: &str = "com/alensw/jni/RustScanner";
type Extensions = HashMap<Vec<u16>, u16>;
type Result<T> = std::result::Result<T, Failure>;
#[derive(Clone, Copy, Debug)]
enum Failure {
    Allocation,
    Unsupported,
    Java,
    Internal,
}
impl From<jni::errors::Error> for Failure {
    fn from(_: jni::errors::Error) -> Self {
        Self::Java
    }
}
impl From<directory::Error> for Failure {
    fn from(value: directory::Error) -> Self {
        match value {
            directory::Error::Allocation => Self::Allocation,
            directory::Error::Unsupported | directory::Error::Io => Self::Unsupported,
        }
    }
}
fn reserve<T>(value: &mut Vec<T>, extra: usize) -> Result<()> {
    value.try_reserve(extra).map_err(|_| Failure::Allocation)
}
fn raise_if_clear(env: &mut JNIEnv<'_>, kind: &str, message: &str) {
    if matches!(env.exception_check(), Ok(false)) {
        let _ = env.throw_new(kind, message);
    }
}
fn boundary<T>(
    env: &mut JNIEnv<'_>,
    fallback: T,
    operation: impl FnOnce(&mut JNIEnv<'_>) -> Result<T>,
) -> T {
    match catch_unwind(AssertUnwindSafe(|| operation(env))) {
        Ok(Ok(value)) => value,
        Ok(Err(Failure::Unsupported)) => fallback,
        Ok(Err(Failure::Allocation)) => {
            raise_if_clear(
                env,
                "java/lang/OutOfMemoryError",
                "Rust scanner allocation failed",
            );
            fallback
        }
        Ok(Err(Failure::Java | Failure::Internal)) | Err(_) => {
            raise_if_clear(
                env,
                "java/lang/IllegalStateException",
                "Rust scanner JNI or state failure",
            );
            fallback
        }
    }
}
/// Read exact UTF16, not JNI's modified UTF8 conversion.
fn string_units(env: &mut JNIEnv<'_>, string: &JString<'_>, output: &mut Vec<u16>) -> Result<()> {
    if string.is_null() {
        return Err(Failure::Internal);
    }
    let raw = env.get_native_interface();
    // SAFETY: JNIEnv and string are live on this native thread. Both functions are
    // required JNI table entries; the region length is queried from this string.
    let count = unsafe {
        let length = (**raw).GetStringLength.ok_or(Failure::Internal)?;
        length(raw, string.as_raw())
    };
    let count = usize::try_from(count).map_err(|_| Failure::Internal)?;
    output.clear();
    reserve(output, count)?;
    output.resize(count, 0);
    // SAFETY: output has count initialized writable u16 elements, matching jchar.
    unsafe {
        let region = (**raw).GetStringRegion.ok_or(Failure::Internal)?;
        region(raw, string.as_raw(), 0, count as jint, output.as_mut_ptr());
    }
    if env.exception_check()? {
        return Err(Failure::Java);
    }
    Ok(())
}
fn java_string<'local>(env: &mut JNIEnv<'local>, units: &[u16]) -> Result<JString<'local>> {
    let count = jint::try_from(units.len()).map_err(|_| Failure::Allocation)?;
    let raw = env.get_native_interface();
    // SAFETY: NewString consumes exactly count readable jchar values synchronously.
    // The result is a new local reference owned by the current frame.
    let value = unsafe {
        let new_string = (**raw).NewString.ok_or(Failure::Internal)?;
        new_string(raw, units.as_ptr(), count)
    };
    if value.is_null() {
        return Err(Failure::Java);
    }
    // SAFETY: nonnull NewString result is a java.lang.String local reference.
    Ok(unsafe { JString::from_raw(value) })
}
fn extensions(env: &mut JNIEnv<'_>, map: &JObject<'_>) -> Result<Extensions> {
    let snapshot = env
        .call_static_method(
            HELPER,
            "snapshot",
            "(Ljava/util/Map;)Lcom/alensw/jni/RustScanner$Snapshot;",
            &[JValue::Object(map)],
        )?
        .l()?;
    let names = JObjectArray::from(
        env.get_field(&snapshot, "names", "[Ljava/lang/String;")?
            .l()?,
    );
    let kinds = JCharArray::from(env.get_field(&snapshot, "kinds", "[C")?.l()?);
    let length = env.get_array_length(&names)?;
    if env.get_array_length(&kinds)? != length {
        return Err(Failure::Internal);
    }
    let mut tags = Vec::new();
    reserve(&mut tags, length as usize)?;
    tags.resize(length as usize, 0);
    env.get_char_array_region(&kinds, 0, &mut tags)?;
    let mut extensions = HashMap::new();
    extensions
        .try_reserve(length as usize)
        .map_err(|_| Failure::Allocation)?;
    let mut units = Vec::new();
    for index in 0..length {
        env.with_local_frame(2, |env| -> Result<()> {
            let string = JString::from(env.get_object_array_element(&names, index)?);
            string_units(env, &string, &mut units)?;
            // Java String keys compare exact UTF16 units, including any
            // unmatched surrogate in configuration. Do not discard Unicode keys.
            let mut key = Vec::new();
            reserve(&mut key, units.len())?;
            key.extend_from_slice(&units);
            extensions.insert(key, tags[index as usize]);
            Ok(())
        })?;
    }
    Ok(extensions)
}
struct Fields {
    canceled: JFieldID,
    extensions: JFieldID,
}
impl Fields {
    fn resolve(env: &mut JNIEnv<'_>, captured: &JObject<'_>) -> Result<Self> {
        let class = env.get_object_class(captured)?;
        Ok(Self {
            canceled: env.get_field_id(&class, "canceled", "Z")?,
            extensions: env.get_field_id(&class, "extensions", "Ljava/util/Map;")?,
        })
    }
    fn canceled(&self, env: &mut JNIEnv<'_>, captured: &JObject<'_>) -> Result<bool> {
        // FieldID was resolved as Z on this exact Scanner's class. Its strong
        // invocation-local reference keeps the class/field alive. JNI reads the
        // authoritative volatile field; there is no second cancel state.
        Ok(env
            .get_field_unchecked(
                captured,
                self.canceled,
                ReturnType::Primitive(Primitive::Boolean),
            )?
            .z()?)
    }
}
fn reflected_method(env: &mut JNIEnv<'_>, method: &JObject<'_>) -> Result<JMethodID> {
    if method.is_null() {
        return Err(Failure::Internal);
    }
    let raw = env.get_native_interface();
    // SAFETY: the private Java scan0 is called only after validCallback verified
    // a nonstatic void(char,int,long,String) Method whose class accepts folder.
    // This Method local reference remains live until scan0 returns; it keeps its
    // declaring class, and therefore this jmethodID, alive even after destroy.
    let value = unsafe {
        let from = (**raw).FromReflectedMethod.ok_or(Failure::Internal)?;
        from(raw, method.as_raw())
    };
    if value.is_null() {
        return Err(Failure::Java);
    }
    // SAFETY: FromReflectedMethod returned the nonnull method ID just validated.
    Ok(unsafe { JMethodID::from_raw(value) })
}
fn observe(
    env: &mut JNIEnv<'_>,
    directory: &JObject<'_>,
    names: &Names,
    units: &mut Vec<u16>,
) -> Result<()> {
    let array = env.new_object_array(names.len() as jint, "java/lang/String", JObject::null())?;
    for index in 0..names.len() {
        directory::utf16(names.get(index), units)?;
        env.with_local_frame(2, |env| -> Result<()> {
            let string = java_string(env, units)?;
            env.set_object_array_element(&array, index as jint, &string)?;
            Ok(())
        })?;
    }
    // The sole all-entry date transaction completes before snapshot or polling.
    // It includes hidden, nonimage, and .nomedia entries in original list order.
    env.call_static_method(
        HELPER,
        "observe",
        "(Ljava/io/File;[Ljava/lang/String;)V",
        &[JValue::Object(directory), JValue::Object(&array)],
    )?;
    Ok(())
}
fn callback(
    env: &mut JNIEnv<'_>,
    folder: &JObject<'_>,
    method: JMethodID,
    kind: u16,
    time: jint,
    size: i64,
    name: &[u16],
) -> Result<bool> {
    env.with_local_frame(2, |env| -> Result<bool> {
        let string = java_string(env, name)?;
        let args = [
            jvalue { c: kind },
            jvalue { i: time },
            jvalue { j: size },
            jvalue { l: string.as_raw() },
        ];
        // SAFETY: reflected_method and Java validCallback prove the receiver,
        // exact four primitive/reference argument types and void return. The
        // strong Method local remains live, and string belongs to this frame.
        let result = unsafe {
            env.call_method_unchecked(
                folder,
                method,
                ReturnType::Primitive(Primitive::Void),
                &args,
            )
        };
        if env.exception_check()? {
            // Reflection originally wraps any callback Throwable (including
            // Error/OOME) in InvocationTargetException; scan catches Exception.
            env.exception_clear()?;
            return Ok(false);
        }
        result?;
        Ok(true)
    })
}
/// ASCII is exact in Locale.ROOT. Delegate only a non-ASCII eligible suffix
/// to that same platform primitive, never the directory scan or metadata loop.
fn lower_suffix(
    env: &mut JNIEnv<'_>,
    helper: &JClass<'_>,
    cached: &mut Option<JStaticMethodID>,
    bytes: &[u8],
    units: &mut Vec<u16>,
) -> Result<()> {
    units.clear();
    if bytes.is_ascii() {
        reserve(units, bytes.len())?;
        units.extend(
            bytes
                .iter()
                .map(|value| u16::from(value.to_ascii_lowercase())),
        );
        return Ok(());
    }
    directory::utf16(bytes, units)?;
    let method = if let Some(method) = *cached {
        method
    } else {
        let method =
            env.get_static_method_id(helper, "lower", "(Ljava/lang/String;)Ljava/lang/String;")?;
        *cached = Some(method);
        method
    };
    env.with_local_frame(2, |env| -> Result<()> {
        let suffix = java_string(env, units)?;
        // SAFETY: get_static_method_id proved String->String on the exact
        // RustScanner class supplied by this static native invocation. That
        // local class reference keeps the ID valid. suffix is a live String,
        // and the primitive performs only the original Locale.ROOT lowercase.
        let value = unsafe {
            env.call_static_method_unchecked(
                helper,
                method,
                ReturnType::Object,
                &[jvalue { l: suffix.as_raw() }],
            )
        }?
        .l()?;
        string_units(env, &JString::from(value), units)
    })
}
fn seconds(millis: i64) -> jint {
    (millis / 1000).clamp(0, i32::MAX as i64) as jint
}
struct Scan<'local> {
    helper: JClass<'local>,
    folder: JObject<'local>,
    directory: JObject<'local>,
    path: JString<'local>,
    method: JObject<'local>,
    flags: jint,
    folders: bool,
    captured: JObject<'local>,
}
fn scan(env: &mut JNIEnv<'_>, request: Scan<'_>) -> Result<jint> {
    let mut units = Vec::new();
    string_units(env, &request.path, &mut units)?;
    let mut raw = Vec::new();
    directory::encode_path(&units, &mut raw)?;
    let mut path = PathBuffer::new(&raw)?;
    if !path.root()?.is_some_and(|value| value.is_directory()) {
        return Ok(-3);
    }
    if !request.folders && request.flags & 8 != 0 && path.exists(b".nomedia")? {
        return Ok(-3);
    }
    let names = path.list()?;
    if !names.supported() {
        return Err(Failure::Unsupported);
    }
    let method = reflected_method(env, &request.method)?;
    let fields = Fields::resolve(env, &request.captured)?;
    observe(env, &request.directory, &names, &mut units)?;
    // Every Unsupported decision must precede all date/callback effects.
    // Internal post-date invariant failures must never replay the Java scan.
    let outcome = (|| -> Result<jint> {
        // Read the original volatile map once, at the original post-date point.
        // A concurrent init may finish before/after this read, but cannot mutate
        // the immutable captured map or replace this scan's snapshot mid-callback.
        let map = env
            .get_field_unchecked(&request.captured, fields.extensions, ReturnType::Object)?
            .l()?;
        let extensions = if request.folders {
            Extensions::new()
        } else {
            extensions(env, &map)?
        };
        let mut suffix = Vec::new();
        let mut lower_method = None;
        let mut count = 0;
        for index in 0..names.len() {
            if fields.canceled(env, &request.captured)? {
                return Ok(-4);
            }
            let name = names.get(index);
            if name.first() == Some(&b'.') && request.flags & 2 == 0 {
                continue;
            }
            let kind = if path.child(name)?.is_some_and(|value| value.is_directory()) {
                if !request.folders && request.flags & 1 == 0 {
                    continue;
                }
                u16::from(b'D')
            } else {
                if request.folders || !path.child(name)?.is_some_and(|value| value.is_file()) {
                    continue;
                }
                let Some(dot) = name.iter().rposition(|value| *value == b'.') else {
                    continue;
                };
                if dot == name.len() - 1 {
                    continue;
                }
                lower_suffix(
                    env,
                    &request.helper,
                    &mut lower_method,
                    &name[dot + 1..],
                    &mut suffix,
                )?;
                let Some(value) = extensions.get(suffix.as_slice()) else {
                    continue;
                };
                *value
            };
            let stat = request.flags & 0xf0 != 0;
            let time = if stat {
                seconds(path.child(name)?.map_or(0, |value| value.modified_millis()))
            } else {
                0
            };
            let size = if stat {
                path.child(name)?.map_or(0, |value| value.size)
            } else {
                0
            };
            directory::utf16(name, &mut units)?;
            if !callback(env, &request.folder, method, kind, time, size, &units)? {
                return Ok(-4);
            }
            count += 1;
        }
        Ok(if fields.canceled(env, &request.captured)? {
            -4
        } else {
            count
        })
    })();
    outcome.map_err(|failure| match failure {
        Failure::Unsupported => Failure::Internal,
        other => other,
    })
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScanner_scan0(
    mut env: JNIEnv<'_>,
    helper: JClass<'_>,
    folder: JObject<'_>,
    directory: JObject<'_>,
    path: JString<'_>,
    flags: jint,
    folders: jboolean,
    captured: JObject<'_>,
    method: JObject<'_>,
) -> jint {
    boundary(&mut env, UNSUPPORTED, |env| {
        scan(
            env,
            Scan {
                helper,
                folder,
                directory,
                path,
                method,
                flags,
                folders: folders != 0,
                captured,
            },
        )
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn timestamp_clamping_matches_java_division() {
        assert_eq!(seconds(-1999), 0);
        assert_eq!(seconds(1999), 1);
        assert_eq!(seconds(i64::MAX), i32::MAX);
    }
    #[test]
    fn allocation_failure_is_explicit() {
        assert!(matches!(
            reserve::<u8>(&mut Vec::new(), usize::MAX),
            Err(Failure::Allocation)
        ));
    }
}
