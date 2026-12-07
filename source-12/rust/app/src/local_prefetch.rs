//! Look-ahead policy for ordinary local and provider viewers. Android supplies its URI, existing
//! future and cache operations. Reader mode keeps its separate no-prefetch rule.
use jni::JNIEnv;
use jni::errors::Result as JniResult;
use jni::objects::{GlobalRef, JClass, JMethodID, JObject, JValue};
use jni::signature::{Primitive, ReturnType};
use jni::sys::{JNI_FALSE, JNI_TRUE, jboolean, jint, jlongArray};
use std::sync::OnceLock;
use std::sync::atomic::{AtomicI64, Ordering};

#[derive(Clone, Copy)]
enum Slot {
    Empty,
    Same,
    Different,
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
enum Outcome {
    Reused,
    Cached,
    Submitted,
}

trait Platform {
    type Error;
    fn slot(&mut self) -> Result<Slot, Self::Error>;
    fn cancel(&mut self) -> Result<(), Self::Error>;
    fn cached(&mut self) -> Result<bool, Self::Error>;
    fn submit(&mut self) -> Result<(), Self::Error>;
}

fn choose(current: i32, count: i32, forward: bool) -> Option<i32> {
    if count <= 0 || current < 0 || current >= count {
        return None;
    }
    Some(if forward {
        if current == count - 1 { 0 } else { current + 1 }
    } else if current == 0 {
        count - 1
    } else {
        current - 1
    })
}

fn dispatch<P: Platform>(platform: &mut P) -> Result<Outcome, P::Error> {
    match platform.slot()? {
        Slot::Same => return Ok(Outcome::Reused),
        Slot::Different => platform.cancel()?,
        Slot::Empty => {}
    }
    if platform.cached()? {
        return Ok(Outcome::Cached);
    }
    platform.submit()?;
    Ok(Outcome::Submitted)
}

const HOST: &str = "com/alensw/jni/RustLocalReader$PrefetchHost";
const VOID: ReturnType = ReturnType::Primitive(Primitive::Void);
const BOOL: ReturnType = ReturnType::Primitive(Primitive::Boolean);
const INT: ReturnType = ReturnType::Primitive(Primitive::Int);

struct Methods {
    _platform_class: GlobalRef,
    item: JMethodID,
    uri: JMethodID,
    slot: JMethodID,
    cancel: JMethodID,
    cached: JMethodID,
    submit: JMethodID,
}

impl Methods {
    fn new(env: &mut JNIEnv<'_>) -> JniResult<Self> {
        let platform = env.find_class(HOST)?;
        let item = env.get_method_id(&platform, "prefetchItem", "(I)Ljava/lang/Object;")?;
        let uri = env.get_method_id(&platform, "prefetchUri", "(Ljava/lang/Object;)Landroid/net/Uri;")?;
        let slot = env.get_method_id(&platform, "localPrefetchSlot", "(Landroid/net/Uri;)I")?;
        let cancel = env.get_method_id(&platform, "cancelLocalPrefetch", "()V")?;
        let cached = env.get_method_id(&platform, "localPrefetchCached", "(Landroid/net/Uri;)Z")?;
        let submit = env.get_method_id(&platform, "submitPrefetchItem", "(Ljava/lang/Object;I)V")?;
        Ok(Self {
            _platform_class: env.new_global_ref(&platform)?,
            item,
            uri,
            slot,
            cancel,
            cached,
            submit,
        })
    }
}

fn methods(env: &mut JNIEnv<'_>) -> JniResult<&'static Methods> {
    static METHODS: OnceLock<Methods> = OnceLock::new();
    if let Some(known) = METHODS.get() {
        return Ok(known);
    }
    Ok(METHODS.get_or_init({
        let methods = Methods::new(env)?;
        move || methods
    }))
}

struct Android<'env, 'local> {
    env: &'env mut JNIEnv<'local>,
    host: JObject<'local>,
    item: JObject<'local>,
    target: JObject<'local>,
    index: i32,
    methods: &'static Methods,
    canceled: bool,
}

impl Platform for Android<'_, '_> {
    type Error = jni::errors::Error;

    fn slot(&mut self) -> JniResult<Slot> {
        // SAFETY: host is a PrefetchHost from the private typed JNI entry.
        // IDs are resolved with their exact descriptors and kept alive.
        let status = unsafe {
            self.env.call_method_unchecked(
                &self.host, self.methods.slot, INT, &[JValue::Object(&self.target).as_jni()],
            )?
        }.i()?;
        Ok(match status {
            0 => Slot::Empty,
            1 => Slot::Same,
            _ => Slot::Different,
        })
    }

    fn cancel(&mut self) -> JniResult<()> {
        // SAFETY: the PrefetchHost interface declares this exact no-argument void method.
        unsafe { self.env.call_method_unchecked(&self.host, self.methods.cancel, VOID, &[])? };
        self.canceled = true;
        Ok(())
    }

    fn cached(&mut self) -> JniResult<bool> {
        // SAFETY: target was returned by prefetchUri, whose return type is Uri.
        unsafe {
            self.env.call_method_unchecked(
                &self.host, self.methods.cached, BOOL, &[JValue::Object(&self.target).as_jni()],
            )?
        }.z()
    }

    fn submit(&mut self) -> JniResult<()> {
        // SAFETY: the method takes the same source object and the album index.
        unsafe {
            self.env.call_method_unchecked(
                &self.host,
                self.methods.submit,
                VOID,
                &[JValue::Object(&self.item).as_jni(), JValue::Int(self.index).as_jni()],
            )?
        };
        Ok(())
    }
}

static COUNTS: [AtomicI64; 4] = [const { AtomicI64::new(0) }; 4];

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustLocalReader_runPrefetch<'local>(
    mut env: JNIEnv<'local>,
    _: JClass<'local>,
    host: JObject<'local>,
    current: jint,
    count: jint,
    forward: jboolean,
    record: jboolean,
) -> jboolean {
    let Some(index) = choose(current, count, forward != JNI_FALSE) else {
        return JNI_FALSE;
    };
    if index == current {
        return JNI_TRUE;
    }
    let Ok(methods) = methods(&mut env) else {
        return JNI_FALSE;
    };
    // SAFETY: the private JNI declaration requires PrefetchHost. The
    // method IDs were resolved against that interface with exact descriptors.
    let Ok(item) = (unsafe {
        env.call_method_unchecked(
            &host, methods.item, ReturnType::Object, &[JValue::Int(index).as_jni()],
        )
    }).and_then(|value| value.l()) else {
        return JNI_FALSE;
    };
    if item.is_null() {
        return JNI_FALSE;
    }
    // SAFETY: PrefetchHost.prefetchUri takes the same Object just returned.
    let Ok(target) = (unsafe {
        env.call_method_unchecked(
            &host, methods.uri, ReturnType::Object, &[JValue::Object(&item).as_jni()],
        )
    }).and_then(|value| value.l()) else {
        return JNI_FALSE;
    };
    if target.is_null() {
        return JNI_FALSE;
    }
    let mut platform = Android { env: &mut env, host, item, target, index, methods, canceled: false };
    let result = dispatch(&mut platform);
    if record != JNI_FALSE && let Ok(outcome) = result {
        if platform.canceled {
            COUNTS[3].fetch_add(1, Ordering::Relaxed);
        }
        let index = match outcome {
            Outcome::Reused => 0,
            Outcome::Cached => 1,
            Outcome::Submitted => 2,
        };
        COUNTS[index].fetch_add(1, Ordering::Relaxed);
    }
    // Once effects were attempted do not run the original decision a second
    // time. The VM propagates any error thrown by the platform methods.
    JNI_TRUE
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustLocalReader_prefetchCounts(
    env: JNIEnv<'_>,
    _: JClass<'_>,
) -> jlongArray {
    let values = COUNTS.each_ref().map(|counter| counter.load(Ordering::Relaxed));
    let Ok(array) = env.new_long_array(values.len() as i32) else {
        return std::ptr::null_mut();
    };
    if env.set_long_array_region(&array, 0, &values).is_err() {
        return std::ptr::null_mut();
    }
    array.into_raw()
}

#[cfg(test)]
mod tests {
    use super::*;

    struct Probe {
        slot: Slot,
        cached: bool,
        calls: Vec<&'static str>,
    }

    impl Platform for Probe {
        type Error = ();
        fn slot(&mut self) -> Result<Slot, ()> { self.calls.push("slot"); Ok(self.slot) }
        fn cancel(&mut self) -> Result<(), ()> { self.calls.push("cancel"); Ok(()) }
        fn cached(&mut self) -> Result<bool, ()> { self.calls.push("cache"); Ok(self.cached) }
        fn submit(&mut self) -> Result<(), ()> { self.calls.push("submit"); Ok(()) }
    }

    #[test]
    fn adjacent_page_wraps_in_either_direction_and_one_page_is_noop() {
        assert_eq!(choose(3, 4, true), Some(0));
        assert_eq!(choose(0, 4, false), Some(3));
        assert_eq!(choose(0, 1, true), Some(0));
        assert_eq!(choose(-1, 4, true), None);
    }

    #[test]
    fn keeps_matching_job_and_cancels_stale_job_before_checking_cache() {
        let mut probe = Probe { slot: Slot::Same, cached: false, calls: vec![] };
        assert_eq!(dispatch(&mut probe), Ok(Outcome::Reused));
        assert_eq!(probe.calls, ["slot"]);
        probe.slot = Slot::Different;
        probe.calls.clear();
        assert_eq!(dispatch(&mut probe), Ok(Outcome::Submitted));
        assert_eq!(probe.calls, ["slot", "cancel", "cache", "submit"]);
        probe.slot = Slot::Empty;
        probe.cached = true;
        probe.calls.clear();
        assert_eq!(dispatch(&mut probe), Ok(Outcome::Cached));
        assert_eq!(probe.calls, ["slot", "cache"]);
    }
}
