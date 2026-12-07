//! One compiled literal per search. Unsupported characters return to Android.
use jni::JNIEnv;
use jni::objects::{JByteArray, JCharArray, JClass, JIntArray};
use jni::sys::{jboolean, jint, jlong};
use std::collections::HashMap;
use std::sync::{Arc, Mutex, MutexGuard, OnceLock};

// The accepted East Asian blocks have no case mapping. They also contain
// no above accents that can change ASCII I under contextual lowercasing.
fn simple_fold(value: char) -> Option<char> {
    match value {
        '\0'..='\u{7f}' => Some(value.to_ascii_lowercase()),
        '\u{3000}'..='\u{30ff}'
        | '\u{3400}'..='\u{4dbf}'
        | '\u{4e00}'..='\u{9fff}'
        | '\u{ac00}'..='\u{d7a3}'
        | '\u{20000}'..='\u{2a6df}'
        | '\u{2a700}'..='\u{2ebef}'
        | '\u{2ebf0}'..='\u{2ee5f}'
        | '\u{30000}'..='\u{323af}' => Some(value),
        _ => None,
    }
}

struct Literal {
    lower: Vec<char>,
    failure: Vec<usize>,
}

impl Literal {
    fn new(query: &[u16], android_lower: &[u16]) -> Option<Self> {
        let mut lower = Vec::new();
        lower.try_reserve_exact(query.len()).ok()?;
        for value in char::decode_utf16(query.iter().copied()) {
            lower.push(simple_fold(value.ok()?)?);
        }
        if lower.is_empty()
            || !lower
                .iter()
                .copied()
                .flat_map(|value| {
                    let mut units = [0; 2];
                    let length = value.encode_utf16(&mut units).len();
                    units.into_iter().take(length)
                })
                .eq(android_lower.iter().copied())
        {
            return None;
        }
        let mut failure = Vec::new();
        failure.try_reserve_exact(lower.len()).ok()?;
        let mut length = 0;
        failure.push(0);
        for &unit in &lower[1..] {
            while length != 0 && lower[length] != unit {
                length = failure[length - 1];
            }
            if lower[length] == unit {
                length += 1;
            }
            failure.push(length);
        }
        Some(Self { lower, failure })
    }

    // 0: miss, 1: literal match, 2: ask Android to apply its locale and Pattern.
    fn classify(&self, name: &[u16]) -> i8 {
        let mut length = 0;
        let mut found = false;
        for value in char::decode_utf16(name.iter().copied()) {
            let Some(unit) = value.ok().and_then(simple_fold) else {
                return 2;
            };
            if !found {
                while length != 0 && self.lower[length] != unit {
                    length = self.failure[length - 1];
                }
                if self.lower[length] == unit {
                    length += 1;
                    found = length == self.lower.len();
                }
            }
        }
        i8::from(found)
    }
}

#[derive(Default)]
struct SearchSessions {
    next: i64,
    literals: HashMap<i64, Arc<Literal>>,
}

fn sessions() -> Option<MutexGuard<'static, SearchSessions>> {
    static SESSIONS: OnceLock<Mutex<SearchSessions>> = OnceLock::new();
    SESSIONS.get_or_init(Mutex::default).lock().ok()
}

fn text(env: &JNIEnv<'_>, array: &JCharArray<'_>) -> Option<Vec<u16>> {
    let length = env.get_array_length(array).ok()? as usize;
    let mut units = Vec::new();
    units.try_reserve_exact(length).ok()?;
    units.resize(length, 0);
    env.get_char_array_region(array, 0, &mut units).ok()?;
    Some(units)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
#[cfg_attr(feature = "clean-app", unsafe(export_name = "Java_io_quickpic_eink_core_NativeCore_searchOpen"))]
pub extern "system" fn Java_com_alensw_jni_RustSearch_open(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    query: JCharArray<'_>,
    lower: JCharArray<'_>,
) -> jlong {
    let (Some(raw), Some(lower)) = (text(&env, &query), text(&env, &lower)) else {
        return 0;
    };
    let Some(literal) = Literal::new(&raw, &lower) else {
        return 0;
    };
    let Some(mut state) = sessions() else {
        return 0;
    };
    let Some(handle) = state.next.checked_add(1) else {
        return 0;
    };
    if state.literals.try_reserve(1).is_err() {
        return 0;
    }
    state.next = handle;
    state.literals.insert(handle, Arc::new(literal));
    handle
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
#[cfg_attr(feature = "clean-app", unsafe(export_name = "Java_io_quickpic_eink_core_NativeCore_searchMatch"))]
pub extern "system" fn Java_com_alensw_jni_RustSearch_matchLiteral(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
    names: JCharArray<'_>,
    ends: JIntArray<'_>,
    count: jint,
    status: JByteArray<'_>,
) -> jboolean {
    const MAX_BATCH: usize = 128;
    if !(1..=MAX_BATCH as jint).contains(&count) {
        return 0;
    }
    let Some(literal) = sessions().and_then(|state| state.literals.get(&handle).cloned()) else {
        return 0;
    };
    let mut offsets = [0; MAX_BATCH];
    let offsets = &mut offsets[..count as usize];
    if env.get_int_array_region(&ends, 0, offsets).is_err() {
        return 0;
    }
    let Some(&last) = offsets.last() else {
        return 0;
    };
    let Ok(length) = usize::try_from(last) else {
        return 0;
    };
    if !matches!(env.get_array_length(&names), Ok(size) if size >= last) {
        return 0;
    }
    let mut text = Vec::new();
    if text.try_reserve_exact(length).is_err() {
        return 0;
    }
    text.resize(length, 0);
    if env.get_char_array_region(&names, 0, &mut text).is_err() {
        return 0;
    }
    let mut results = [0_i8; MAX_BATCH];
    let mut begin = 0;
    for (result, &next) in results.iter_mut().zip(offsets.iter()) {
        let Ok(end) = usize::try_from(next) else {
            return 0;
        };
        let Some(name) = text.get(begin..end) else {
            return 0;
        };
        *result = literal.classify(name);
        begin = end;
    }
    u8::from(
        env.set_byte_array_region(&status, 0, &results[..count as usize])
            .is_ok(),
    )
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
#[cfg_attr(feature = "clean-app", unsafe(export_name = "Java_io_quickpic_eink_core_NativeCore_searchClose"))]
pub extern "system" fn Java_com_alensw_jni_RustSearch_close(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) {
    if let Some(mut state) = sessions() {
        state.literals.remove(&handle);
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn units(value: &str) -> Vec<u16> {
        value.encode_utf16().collect()
    }

    #[test]
    fn matches_ascii_and_east_asian_without_losing_overlap() {
        let query = Literal::new(&units("AaBAB"), &units("aabab")).unwrap();
        for (text, expected) in [
            ("aaaab", 0),
            ("aaaABab.jpg", 1),
            ("", 0),
            ("難AABAB.jpg", 1),
            ("AABAB難", 1),
            ("AABAB🂡", 2),
        ] {
            assert_eq!(query.classify(&units(text)), expected);
        }
        let han = Literal::new(&units("漫畫𠀋A"), &units("漫畫𠀋a")).unwrap();
        assert_eq!(han.classify(&units("【漫畫𠀋a】.jpg")), 1);
        assert_eq!(han.classify(&units("漫画𠀋A.jpg")), 0);
        assert_eq!(han.classify(&units("漫畫𠀋AÉ.jpg")), 2);
        assert_eq!(han.classify(&[0xd840, 0x0041]), 2);
        assert!(Literal::new(&[], &[]).is_none());
        assert!(Literal::new(&units("K"), &units("k")).is_none());
        assert!(Literal::new(&units("I"), &units("ı")).is_none());
    }
}
