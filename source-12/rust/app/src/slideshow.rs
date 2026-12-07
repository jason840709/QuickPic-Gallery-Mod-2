//! Page-cycle order and the time remaining after a decoded slideshow frame.
use jni::JNIEnv;
use jni::objects::JClass;
use jni::sys::{jboolean, jint, jlong};
use std::collections::HashMap;
use std::sync::{Mutex, MutexGuard, OnceLock};

const FALLBACK: jint = jint::MIN;

pub(crate) fn sequential(count: i32, current: i32, previous: i32, advance: bool) -> i32 {
    if count <= 0 {
        return FALLBACK;
    }
    if advance {
        let next = previous.wrapping_add(1);
        if next >= count { 0 } else { next }
    } else if (0..count).contains(&current) {
        current
    } else {
        0
    }
}

fn remaining(interval: i64, elapsed: i64) -> i64 {
    interval.wrapping_sub(elapsed).max(50)
}

#[derive(Clone)]
pub(crate) struct Cycle {
    count: i32,
    pages: std::sync::Arc<[i32]>,
    left: usize,
    seed: u64,
}

impl Cycle {
    pub(crate) fn new(seed: u64) -> Self {
        Self {
            count: 0,
            pages: Default::default(),
            left: 0,
            seed: (seed ^ 0x5deece66d) & ((1_u64<<48)-1),
        }
    }

    fn bits(&mut self)->u64 {
        self.seed=self.seed.wrapping_mul(0x5deece66d).wrapping_add(11)&((1_u64<<48)-1);
        self.seed>>17
    }
    fn random_below(&mut self,bound:u64)->usize {
        if bound.is_power_of_two(){return ((bound*self.bits())>>31) as usize}
        loop {let bits=self.bits();let value=bits%bound;
            if bits-value+(bound-1)<=i32::MAX as u64{return value as usize}
        }
    }

    pub(crate) fn next(&mut self, count: i32, current: i32, previous: i32) -> Option<i32> {
        if count <= 0 {
            return None;
        }
        if count != self.count {
            self.left = 0;
            self.count = count;
        }
        if self.left == 0 {
            let mut pages = Vec::new();
            pages.try_reserve_exact(count as usize).ok()?;
            pages.extend((0..count).filter(|&index| index != current));
            for i in (1..pages.len()).rev() {
                let j = self.random_below((i + 1) as u64);
                pages.swap(i, j);
            }
            self.left = pages.len();
            self.pages = pages.into();
        }
        // A one-image album has no other page to put in a cycle.
        if self.left == 0 {
            return Some(previous);
        }
        let index=self.pages.len()-self.left;
        self.left -= 1;
        Some(self.pages[index])
    }
}

#[derive(Default)]
struct Slideshows {
    handle: i64,
    cycles: HashMap<i64, Cycle>,
}

fn slideshows() -> Option<MutexGuard<'static, Slideshows>> {
    static STATE: OnceLock<Mutex<Slideshows>> = OnceLock::new();
    STATE.get_or_init(Mutex::default).lock().ok()
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustSlideshow_open(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    seed: jlong,
) -> jlong {
    let Some(mut state) = slideshows() else {
        return 0;
    };
    let Some(handle) = state.handle.checked_add(1) else {
        return 0;
    };
    if state.cycles.try_reserve(1).is_err() {
        return 0;
    }
    state.cycles.insert(handle, Cycle::new(seed as u64));
    state.handle = handle;
    handle
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustSlideshow_ordered(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    count: jint,
    current: jint,
    previous: jint,
    advance: jboolean,
) -> jint {
    sequential(count, current, previous, advance != 0)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustSlideshow_take(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
    count: jint,
    current: jint,
    previous: jint,
) -> jint {
    slideshows()
        .and_then(|mut state| {
            state
                .cycles
                .get_mut(&handle)?
                .next(count, current, previous)
        })
        .unwrap_or(FALLBACK)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustSlideshow_remaining(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    interval: jlong,
    elapsed: jlong,
) -> jlong {
    remaining(interval, elapsed)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustSlideshow_close(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) {
    if let Some(mut state) = slideshows() {
        state.cycles.remove(&handle);
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn sequential_wraps_and_start_uses_selected_page() {
        assert_eq!(sequential(5, 2, 4, false), 2);
        assert_eq!(sequential(5, -1, 0, false), 0);
        assert_eq!(sequential(5, 2, 4, true), 0);
        assert_eq!(sequential(5, 2, -1, true), 0);
        assert_eq!(sequential(0, 0, 0, false), FALLBACK);
    }

    #[test]
    fn shuffle_excludes_current_and_visits_remaining_pages_once() {
        let mut cycle = Cycle::new(21496);
        let mut selected = (0..4)
            .map(|_| cycle.next(5, 2, 2).unwrap())
            .collect::<Vec<_>>();
        selected.sort_unstable();
        assert_eq!(selected, [0, 1, 3, 4]);
        assert_ne!(cycle.next(5, 4, 4), Some(4));
        assert_eq!(cycle.next(1, 0, -1), Some(-1));
        assert_eq!(cycle.next(1, 0, 0), Some(0));
    }

    #[test]
    fn accounts_for_decode_time_and_original_minimum() {
        assert_eq!(remaining(3000, 250), 2750);
        assert_eq!(remaining(3000, 4000), 50);
        assert_eq!(remaining(3000, -120), 3120);
    }
}
