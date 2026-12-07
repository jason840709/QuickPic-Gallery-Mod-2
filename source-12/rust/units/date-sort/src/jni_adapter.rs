//! Verification-only name primitive adapter. No App exports/state or File getters.
#![deny(unsafe_op_in_unsafe_fn)]
use crate::fixture::{self, Fault, FaultKind, Names};
use crate::port::Text;
use jni::{
    JNIEnv,
    objects::{JClass, JMethodID, JObject, JString},
    signature::{Primitive, ReturnType},
    sys::{jboolean, jstring, jvalue},
};
fn internal(message: &str) -> Fault {
    Fault::new(FaultKind::Unsupported, "java.lang.InternalError", message)
}
fn raw_text(env: &mut JNIEnv<'_>, value: &JObject<'_>) -> Result<Text, Fault> {
    if value.is_null() {
        return Err(internal("null String"));
    }
    let raw = env.get_raw();
    // SAFETY: all callers pass checked String results/arguments from exact JNI descriptors.
    let len = unsafe {
        ((**raw)
            .GetStringLength
            .ok_or_else(|| internal("GetStringLength"))?)(raw, value.as_raw())
    };
    let n = usize::try_from(len).map_err(|_| internal("negative String length"))?;
    if n > 524288 {
        return Err(internal("String budget"));
    }
    let mut out = Vec::new();
    out.try_reserve_exact(n)
        .map_err(|_| internal("UTF16 allocation"))?;
    out.resize(n, 0);
    // SAFETY: out has exactly len writable u16 units. No UTF8 conversion occurs.
    unsafe {
        ((**raw)
            .GetStringRegion
            .ok_or_else(|| internal("GetStringRegion"))?)(
            raw,
            value.as_raw(),
            0,
            len,
            out.as_mut_ptr(),
        );
    }
    if env.exception_check().unwrap_or(true) {
        return Err(internal("String read exception"));
    }
    Ok(out)
}
fn new_text<'a>(env: &mut JNIEnv<'a>, value: Option<&[u16]>) -> Result<JObject<'a>, Fault> {
    let Some(value) = value else {
        return Ok(JObject::null());
    };
    let len = i32::try_from(value.len()).map_err(|_| internal("String length"))?;
    let raw = env.get_raw();
    // SAFETY: value is a live UTF16 slice of len units; NewString preserves NUL/surrogates.
    let object = unsafe {
        ((**raw).NewString.ok_or_else(|| internal("NewString"))?)(raw, value.as_ptr(), len)
    };
    if object.is_null() {
        return Err(internal("NewString exception"));
    }
    // SAFETY: NewString returned a live local reference in this attached frame.
    Ok(unsafe { JObject::from_raw(object) })
}
struct Platform<'env, 'local> {
    env: &'env mut JNIEnv<'local>,
    collator: JObject<'local>,
    natural: JObject<'local>,
    compare: JMethodID,
    fatal: bool,
}
impl<'env, 'local> Platform<'env, 'local> {
    fn capture(&mut self) -> Fault {
        let Ok(original) = self.env.exception_occurred() else {
            self.fatal = true;
            return internal("exception capture");
        };
        if original.is_null() {
            return internal("JNI error without throwable");
        }
        if self.env.exception_clear().is_err() {
            self.fatal = true;
            return internal("exception clear");
        }
        let inspected = (|| {
            let kind = if self
                .env
                .is_instance_of(&original, "java/lang/RuntimeException")
                .map_err(|_| ())?
            {
                FaultKind::Runtime
            } else if self
                .env
                .is_instance_of(&original, "java/lang/ReflectiveOperationException")
                .map_err(|_| ())?
            {
                FaultKind::Reflective
            } else {
                FaultKind::Error
            };
            let class = self.env.get_object_class(&original).map_err(|_| ())?;
            let name = self
                .env
                .call_method(&class, "getName", "()Ljava/lang/String;", &[])
                .map_err(|_| ())?
                .l()
                .map_err(|_| ())?;
            let text = raw_text(self.env, &name).map_err(|_| ())?;
            let _ = self.env.delete_local_ref(name);
            let _ = self.env.delete_local_ref(class);
            let name = String::from_utf16(&text).map_err(|_| ())?;
            let message = self
                .env
                .call_method(&original, "getMessage", "()Ljava/lang/String;", &[])
                .map_err(|_| ())?
                .l()
                .map_err(|_| ())?;
            let text = if message.is_null() {
                None
            } else {
                Some(raw_text(self.env, &message).map_err(|_| ())?)
            };
            let _ = self.env.delete_local_ref(message);
            Ok::<_, ()>(Fault {
                kind,
                class: name,
                message: text,
                token: 0,
            })
        })();
        match inspected {
            Ok(error) => {
                let _ = self.env.delete_local_ref(original);
                error
            }
            Err(()) => {
                // Introspection failure cannot replace the original pending throwable.
                let _ = self.env.exception_clear();
                let _ = self.env.throw(&original);
                let _ = self.env.delete_local_ref(original);
                self.fatal = true;
                internal("throwable inspection failed; original restored")
            }
        }
    }
    fn strings(
        &mut self,
        left: Option<&[u16]>,
        right: Option<&[u16]>,
    ) -> Result<(JObject<'local>, JObject<'local>), Fault> {
        if self.fatal {
            return Err(internal("pending fatal Java exception"));
        }
        let left = match new_text(self.env, left) {
            Ok(value) => value,
            Err(_) => return Err(self.capture()),
        };
        let right = match new_text(self.env, right) {
            Ok(value) => value,
            Err(_) => {
                let error = self.capture();
                let _ = self.env.delete_local_ref(left);
                return Err(error);
            }
        };
        Ok((left, right))
    }
    fn string_operation(
        &mut self,
        left: &[u16],
        right: &[u16],
        equality: bool,
    ) -> Result<i32, Fault> {
        let (left, right) = self.strings(Some(left), Some(right))?;
        let result = if equality {
            self.env
                .call_method(
                    &left,
                    "equalsIgnoreCase",
                    "(Ljava/lang/String;)Z",
                    &[(&right).into()],
                )
                .and_then(|v| v.z())
                .map(i32::from)
        } else {
            self.env
                .call_method(
                    &left,
                    "compareToIgnoreCase",
                    "(Ljava/lang/String;)I",
                    &[(&right).into()],
                )
                .and_then(|v| v.i())
        };
        let result = match result {
            Ok(value) => Ok(value),
            Err(_) => Err(self.capture()),
        };
        let _ = self.env.delete_local_ref(left);
        let _ = self.env.delete_local_ref(right);
        result
    }
}
impl Names for Platform<'_, '_> {
    fn compare(
        &mut self,
        natural: bool,
        left: Option<&[u16]>,
        right: Option<&[u16]>,
    ) -> Result<i32, Fault> {
        let (left, right) = self.strings(left, right)?;
        let receiver = if natural {
            &self.natural
        } else {
            &self.collator
        };
        // SAFETY: both receiver types were checked against original c; compare ID and
        // exact (Object,Object)int descriptor were resolved once for this call frame.
        let result = unsafe {
            self.env.call_method_unchecked(
                receiver,
                self.compare,
                ReturnType::Primitive(Primitive::Int),
                &[jvalue { l: left.as_raw() }, jvalue { l: right.as_raw() }],
            )
        }
        .and_then(|value| value.i());
        let result = match result {
            Ok(value) => Ok(value),
            Err(_) => Err(self.capture()),
        };
        let _ = self.env.delete_local_ref(left);
        let _ = self.env.delete_local_ref(right);
        result
    }
    fn equals_ignore_case(&mut self, left: &[u16], right: &[u16]) -> Result<bool, Fault> {
        self.string_operation(left, right, true).map(|v| v != 0)
    }
    fn compare_ignore_case(&mut self, left: &[u16], right: &[u16]) -> Result<i32, Fault> {
        self.string_operation(left, right, false)
    }
    fn source_class(&mut self, natural: bool) -> Result<String, Fault> {
        if self.fatal {
            return Err(internal("pending fatal Java exception"));
        }
        let value = if natural {
            &self.natural
        } else {
            &self.collator
        };
        let class = match self.env.get_object_class(value) {
            Ok(value) => value,
            Err(_) => return Err(self.capture()),
        };
        let result = self
            .env
            .call_method(&class, "getName", "()Ljava/lang/String;", &[])
            .and_then(|v| v.l());
        let _ = self.env.delete_local_ref(class);
        let value = match result {
            Ok(value) => value,
            Err(_) => return Err(self.capture()),
        };
        let result = raw_text(self.env, &value)
            .and_then(|text| String::from_utf16(&text).map_err(|_| internal("class name UTF16")));
        let _ = self.env.delete_local_ref(value);
        result
    }
}
fn execute<'a>(
    env: &mut JNIEnv<'a>,
    collator: JObject<'a>,
    natural: JObject<'a>,
    prefix: JString<'a>,
    backing: jboolean,
) -> Result<String, Fault> {
    for object in [&collator, &natural] {
        if object.is_null()
            || !env
                .is_instance_of(object, "com/alensw/b/b/c")
                .map_err(|_| internal("c binding"))?
        {
            return Err(internal("actual original c/a instances required"));
        }
    }
    let compare = env
        .get_method_id(
            "com/alensw/b/b/c",
            "compare",
            "(Ljava/lang/Object;Ljava/lang/Object;)I",
        )
        .map_err(|_| internal("original comparator descriptor"))?;
    let prefix = raw_text(env, &prefix)?;
    let mut platform = Platform {
        env,
        collator,
        natural,
        compare,
        fatal: false,
    };
    let result = fixture::run(&mut platform, prefix, backing != 0)?;
    serde_json::to_string(&result).map_err(|_| internal("packet serialize"))
}
/// Test-library export only. It is never linked into quickpic_android/App.
#[unsafe(no_mangle)]
pub extern "system" fn Java_org_quickpic_datesortprobe_NativeDateSort_run<'a>(
    mut env: JNIEnv<'a>,
    _class: JClass<'a>,
    collator: JObject<'a>,
    natural: JObject<'a>,
    prefix: JString<'a>,
    backing: jboolean,
) -> jstring {
    let result = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
        execute(&mut env, collator, natural, prefix, backing)
    }));
    match result {
        Ok(Ok(value)) => match env.new_string(value) {
            Ok(value) => value.into_raw(),
            Err(_) => std::ptr::null_mut(),
        },
        other => {
            if !env.exception_check().unwrap_or(true) {
                let message = match other {
                    Ok(Err(error)) => error
                        .message
                        .and_then(|s| String::from_utf16(&s).ok())
                        .unwrap_or_else(|| "DateSort verification failure".into()),
                    _ => "DateSort verification panic".into(),
                };
                let _ = env.throw_new("java/lang/IllegalStateException", message);
            }
            std::ptr::null_mut()
        }
    }
}
