use jni::JNIEnv;
use jni::objects::{JClass, JIntArray, JMethodID, JObject};
use jni::signature::{Primitive, ReturnType};
use jni::sys::{JNI_FALSE, jboolean, jint, jlong, jvalue};
#[cfg(feature = "clean-app")]
use crate::eink_math::{Rows, ScaleError, scale};
#[cfg(not(feature = "clean-app"))]
use quickpic_eink::port::{Rows, ScaleError, scale};
use std::cell::RefCell;
use std::panic::{AssertUnwindSafe, catch_unwind};

const ROWS_CLASS: &str = "com/alensw/jni/EinkResample$Rows";

// These compile-time equalities support the isolated, bit-preserving slice views.
const _: [(); std::mem::size_of::<u32>()] = [(); std::mem::size_of::<jint>()];
const _: [(); std::mem::align_of::<u32>()] = [(); std::mem::align_of::<jint>()];

struct Methods<'local> {
    class: JClass<'local>,
    read: JMethodID,
    write: JMethodID,
}

/// No Rust allocation on this error path, including a pending Java OOME.
fn jni_result<T>(
    env: &mut JNIEnv<'_>,
    result: jni::errors::Result<T>,
    message: &'static str,
) -> Result<T, ScaleError> {
    result.map_err(|_| callback_error(env, "RuntimeException", message))
}

fn callback_error(env: &mut JNIEnv<'_>, kind: &str, message: &str) -> ScaleError {
    raise_if_clear(env, kind, message);
    ScaleError::Callback
}

impl<'local> Methods<'local> {
    fn resolve(env: &mut JNIEnv<'local>) -> Result<Self, ScaleError> {
        let result = env.find_class(ROWS_CLASS);
        let class = jni_result(env, result, "Rows interface lookup failed")?;
        let read = Self::method(env, &class, "read", "(I[I)V")?;
        let write = Self::method(env, &class, "write", "(I[I)V")?;
        Ok(Self { class, read, write })
    }

    fn method(
        env: &mut JNIEnv<'local>,
        class: &JClass<'local>,
        name: &str,
        signature: &str,
    ) -> Result<JMethodID, ScaleError> {
        let result = env.get_method_id(class, name, signature);
        jni_result(env, result, "Rows method lookup failed")
    }

    fn receiver(
        &self,
        env: &mut JNIEnv<'local>,
        object: &JObject<'local>,
    ) -> Result<(), ScaleError> {
        if object.is_null() {
            return Err(callback_error(
                env,
                "NullPointerException",
                "null EinkResample.Rows",
            ));
        }
        let result = env.is_instance_of(object, &self.class);
        if !jni_result(env, result, "Rows receiver type check failed")? {
            return Err(callback_error(
                env,
                "IllegalArgumentException",
                "Object does not implement EinkResample.Rows",
            ));
        }
        Ok(())
    }
}

struct JavaRows<'env, 'local> {
    // One native invocation/thread, shared by reference; no Rc heap allocation.
    env: &'env RefCell<JNIEnv<'local>>,
    object: JObject<'local>,
    buffer: JIntArray<'local>,
    width: i32,
    height: i32,
    read: JMethodID,
    write: JMethodID,
}

fn signed_pixels_mut(pixels: &mut [u32]) -> &mut [jint] {
    // SAFETY: u32/jint have equal size/alignment (asserted above), and every
    // 32-bit pattern is valid for both integer types. This exclusive view spans
    // the same initialized allocation/lifetime, without retaining another view
    // or aliasing the distinct Java row array used by GetIntArrayRegion.
    unsafe { std::slice::from_raw_parts_mut(pixels.as_mut_ptr().cast::<jint>(), pixels.len()) }
}

fn signed_pixels(pixels: &[u32]) -> &[jint] {
    // SAFETY: same size/alignment and valid-bit guarantees as above. The shared
    // view is read-only for its source lifetime; SetIntArrayRegion copies into
    // a distinct Java int array, so source/destination cannot overlap.
    unsafe { std::slice::from_raw_parts(pixels.as_ptr().cast::<jint>(), pixels.len()) }
}

impl Rows for JavaRows<'_, '_> {
    fn width(&self) -> i32 {
        self.width
    }
    fn height(&self) -> i32 {
        self.height
    }

    fn read(&self, y: usize, pixels: &mut [u32]) -> Result<(), ScaleError> {
        // run_scale releases its setup borrow before core scale starts. Core
        // read/write calls are sequential; Java cannot access this RefCell.
        let mut env = self.env.borrow_mut();
        let Ok(y) = jint::try_from(y) else {
            return Err(callback_error(
                &mut env,
                "RuntimeException",
                "Row index overflow",
            ));
        };
        let Some(pixels) = pixels.get_mut(..self.width as usize) else {
            return Err(callback_error(
                &mut env,
                "RuntimeException",
                "Short Rust input row",
            ));
        };
        let args = [
            jvalue { i: y },
            jvalue {
                l: self.buffer.as_raw(),
            },
        ];
        // SAFETY: run_scale checked this receiver implements the live Rows
        // interface; read is its cached (I[I)V method. Args are one jint and
        // this invocation's non-null JIntArray, and the return type is Void.
        let result = unsafe {
            env.call_method_unchecked(
                &self.object,
                self.read,
                ReturnType::Primitive(Primitive::Void),
                &args,
            )
        };
        jni_result(&mut env, result, "Rows.read failed")?;
        // A callback exception returned above, so no array JNI call follows it.
        let result = env.get_int_array_region(&self.buffer, 0, signed_pixels_mut(pixels));
        jni_result(&mut env, result, "GetIntArrayRegion failed")
    }

    fn write(&mut self, y: usize, pixels: &[u32]) -> Result<(), ScaleError> {
        let mut env = self.env.borrow_mut();
        let Ok(y) = jint::try_from(y) else {
            return Err(callback_error(
                &mut env,
                "RuntimeException",
                "Row index overflow",
            ));
        };
        let Some(pixels) = pixels.get(..self.width as usize) else {
            return Err(callback_error(
                &mut env,
                "RuntimeException",
                "Short Rust output row",
            ));
        };
        let result = env.set_int_array_region(&self.buffer, 0, signed_pixels(pixels));
        jni_result(&mut env, result, "SetIntArrayRegion failed")?;
        let args = [
            jvalue { i: y },
            jvalue {
                l: self.buffer.as_raw(),
            },
        ];
        // SAFETY: same checked live Rows receiver/class as read; write was
        // resolved as (I[I)V. This buffer is a non-null JIntArray and y a jint;
        // args and Void return exactly match that method's descriptor.
        let result = unsafe {
            env.call_method_unchecked(
                &self.object,
                self.write,
                ReturnType::Primitive(Primitive::Void),
                &args,
            )
        };
        jni_result(&mut env, result, "Rows.write failed")?;
        Ok(())
    }
}

fn run_scale<'local>(
    shared: &RefCell<JNIEnv<'local>>,
    source: JObject<'local>,
    target: JObject<'local>,
    dimensions: [jint; 4],
    lanczos: bool,
    max_heap: jlong,
) -> Result<(), ScaleError> {
    let mut env = shared.borrow_mut();
    // One lookup set per scale, never per row. The class local reference keeps
    // the IDs valid until scale finishes; it is not cached beyond this call.
    let methods = Methods::resolve(&mut env)?;
    methods.receiver(&mut env, &source)?;
    methods.receiver(&mut env, &target)?;
    // Java reads the four dimensions in the original order before this call.
    // The values are frozen for this scale, just like the original Java locals.
    let [sw, sh, dw, dh] = dimensions;
    if sw < 1
        || sh < 1
        || dw < 1
        || dh < 1
        || dw > sw
        || dh > sh
        || sw > 65536
        || sh > 65536
        || dw > 16384
        || dh > 16384
    {
        return Err(ScaleError::InvalidDimensions);
    }
    let Ok(max_heap) = u64::try_from(max_heap) else {
        return Err(callback_error(
            &mut env,
            "IllegalArgumentException",
            "Negative Runtime.maxMemory",
        ));
    };
    let result = env.new_int_array(sw);
    let input = jni_result(&mut env, result, "Source row array allocation failed")?;
    let result = env.new_int_array(dw);
    let output = jni_result(&mut env, result, "Target row array allocation failed")?;
    drop(env);
    let source = JavaRows {
        env: shared,
        object: source,
        buffer: input,
        width: sw,
        height: sh,
        read: methods.read,
        write: methods.write,
    };
    let mut target = JavaRows {
        env: shared,
        object: target,
        buffer: output,
        width: dw,
        height: dh,
        read: methods.read,
        write: methods.write,
    };
    let result = scale(&source, &mut target, lanczos, max_heap);
    // No JNI cleanup/exception clearing is needed: the JVM reclaims this
    // bounded local reference set, including arrays, on native return.
    result
}

/// Preserve an existing Java throwable, and avoid allocating a Rust JNIString
/// while reporting a failed native allocation. All current messages are ASCII.
fn raise_if_clear(env: &mut JNIEnv<'_>, kind: &str, message: &str) {
    if !matches!(env.exception_check(), Ok(false)) {
        return;
    }
    let class = match kind {
        "IllegalArgumentException" => c"java/lang/IllegalArgumentException",
        "NullPointerException" => c"java/lang/NullPointerException",
        "OutOfMemoryError" => c"java/lang/OutOfMemoryError",
        _ => c"java/lang/RuntimeException",
    };
    let bytes = message.as_bytes();
    let bytes = if bytes.len() < 256 && bytes.is_ascii() && !bytes.contains(&0) {
        bytes
    } else {
        b"JNI Rows bridge failure"
    };
    let mut encoded = [0_u8; 256];
    encoded[..bytes.len()].copy_from_slice(bytes);
    let raw = env.get_raw();
    // SAFETY: raw is the live current thread's JNIEnv; a conforming JVM fills
    // these function-table entries. Class is a static NUL-terminated ASCII name.
    let (Some(find_class), Some(throw_new)) = (unsafe { ((**raw).FindClass, (**raw).ThrowNew) })
    else {
        return;
    };
    // SAFETY: class.as_ptr() names one of four bootstrap Throwable subclasses
    // with static, valid modified UTF-8/ASCII storage throughout this call.
    let class = unsafe { find_class(raw, class.as_ptr()) };
    if class.is_null() || !matches!(env.exception_check(), Ok(false)) {
        return;
    }
    // SAFETY: class is a live Throwable subclass local reference returned above;
    // encoded contains checked ASCII plus a terminating NUL, lives through the
    // call, and does not alias JVM storage. No exception is pending here.
    let _ = unsafe { throw_new(raw, class, encoded.as_ptr().cast()) };
}

/// RustEink.nativeScale(Rows, Rows, boolean, long), synchronous on its caller.
// SAFETY: unique JNI symbol for the private non-overloaded static Java method;
// JNIEnv/class/Rows objects/four jints/jboolean/jlong and void return match its descriptor.
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustEink_nativeScale<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    source: JObject<'local>,
    target: JObject<'local>,
    sw: jint,
    sh: jint,
    dw: jint,
    dh: jint,
    lanczos: jboolean,
    max_heap: jlong,
) {
    let shared = RefCell::new(env);
    let result = catch_unwind(AssertUnwindSafe(|| {
        run_scale(
            &shared,
            source,
            target,
            [sw, sh, dw, dh],
            lanczos != JNI_FALSE,
            max_heap,
        )
    }));
    // All per-row RefMut guards have been dropped, including during unwind.
    let mut env = shared.into_inner();
    match result {
        Ok(Ok(())) => {}
        Ok(Err(error)) => raise_if_clear(&mut env, error.kind(), error.message()),
        Err(payload) => {
            // A panic payload can have a panicking destructor. Leaking this
            // exceptional payload prevents a second unwind across the JNI ABI.
            std::mem::forget(payload);
            raise_if_clear(
                &mut env,
                "RuntimeException",
                "Rust panic in Eink Rows bridge",
            );
        }
    }
}
