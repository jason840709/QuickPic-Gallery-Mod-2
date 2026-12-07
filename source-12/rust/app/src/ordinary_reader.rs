//! Page selection for the ordinary viewer. Android continues presenting its
//! own frames and animating drags. Unlike tap, a drag must not cross a book edge.
use jni::JNIEnv;
use jni::objects::JClass;
use jni::sys::{JNI_FALSE, jboolean, jint, jlong, jlongArray};
use std::collections::HashMap;
use std::sync::atomic::{AtomicI64, Ordering};
use std::sync::{Mutex, MutexGuard, OnceLock};

/// Shared index traversal. A committed drag cannot wrap, an explicit turn can.
pub(crate) fn adjacent(index: usize, count: usize, forward: bool, wrap: bool) -> Option<usize> {
    if index >= count { return None; }
    if forward {
        if index + 1 < count { Some(index + 1) } else { wrap.then_some(0) }
    } else if index > 0 { Some(index - 1) } else { wrap.then_some(count - 1) }
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
enum Event {
    CanDrag,
    Preview,
    Turn,
}

#[derive(Clone, Copy)]
struct Preview {
    forward: bool,
    target: i32,
}

#[derive(Default)]
struct Navigation {
    selected: i32,
    count: i32,
    preview: Option<Preview>,
}

impl Navigation {
    fn step(&mut self, event: Event, current: i32, count: i32, direction: i32) -> Option<i32> {
        if count <= 0 || current < 0 || current >= count {
            self.preview = None;
            return None;
        }
        if self.selected != current || self.count != count {
            // Other app entry points (slideshow, delete, jump) are reflected
            // through the currently selected page supplied by the platform.
            self.selected = current;
            self.count = count;
            self.preview = None;
        }
        let forward = direction > 0;
        if event == Event::CanDrag {
            return Some(i32::from(if forward { self.selected < count - 1 } else { self.selected > 0 }));
        }
        let target = self.preview.filter(|p| p.forward == forward).map_or_else(
            || adjacent(self.selected as usize, count as usize, forward, true).unwrap() as i32,
            |p| p.target,
        );
        if event == Event::Preview {
            self.preview = Some(Preview { forward, target });
        } else {
            self.selected = target;
            self.preview = None;
        }
        Some(target)
    }
}

#[derive(Default)]
struct Sessions {
    next: i64,
    items: HashMap<i64, Navigation>,
}

fn sessions() -> Option<MutexGuard<'static, Sessions>> {
    static SESSIONS: OnceLock<Mutex<Sessions>> = OnceLock::new();
    SESSIONS.get_or_init(Mutex::default).lock().ok()
}

static COUNTS: [AtomicI64; 3] = [const { AtomicI64::new(0) }; 3];

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustOrdinaryReader_open(
    _: JNIEnv<'_>,
    _: JClass<'_>,
) -> jlong {
    let Some(mut sessions) = sessions() else { return 0 };
    let Some(id) = sessions.next.checked_add(1) else { return 0 };
    if sessions.items.try_reserve(1).is_err() {
        return 0;
    }
    sessions.next = id;
    sessions.items.insert(id, Navigation::default());
    id
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustOrdinaryReader_step(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    id: jlong,
    kind: jint,
    current: jint,
    count: jint,
    direction: jint,
    record: jboolean,
) -> jint {
    let event = match kind {
        0 => Event::CanDrag,
        1 => Event::Preview,
        2 => Event::Turn,
        _ => return -1,
    };
    let Some(mut sessions) = sessions() else { return -1 };
    let result = sessions.items.get_mut(&id)
        .and_then(|navigation| navigation.step(event, current, count, direction));
    if result.is_some() && record != JNI_FALSE {
        COUNTS[kind as usize].fetch_add(1, Ordering::Relaxed);
    }
    result.unwrap_or(-1)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustOrdinaryReader_dispose(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    id: jlong,
) {
    if let Some(mut sessions) = sessions() {
        sessions.items.remove(&id);
    }
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustOrdinaryReader_counts(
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
    use super::{Event, Navigation};

    #[test]
    fn edge_drag_stops_but_manual_turn_wraps() {
        let mut nav = Navigation::default();
        assert_eq!(nav.step(Event::CanDrag, 4, 5, 1), Some(0));
        assert_eq!(nav.step(Event::Turn, 4, 5, 1), Some(0));
        assert_eq!(nav.step(Event::CanDrag, 0, 5, -1), Some(0));
        assert_eq!(nav.step(Event::Turn, 0, 5, -1), Some(4));
        assert_eq!(nav.step(Event::CanDrag, 0, 1, 1), Some(0));
    }

    #[test]
    fn preview_survives_commit_but_not_external_move_or_changed_direction() {
        let mut nav = Navigation::default();
        assert_eq!(nav.step(Event::Preview, 1, 5, 1), Some(2));
        assert_eq!(nav.step(Event::Turn, 1, 5, 1), Some(2));
        assert_eq!(nav.step(Event::Preview, 2, 5, 1), Some(3));
        assert_eq!(nav.step(Event::Turn, 4, 5, -1), Some(3));
        assert_eq!(nav.step(Event::Preview, 3, 5, -1), Some(2));
        assert_eq!(nav.step(Event::Turn, 3, 5, 1), Some(4));
        assert_eq!(nav.step(Event::Turn, 4, 4, 1), None);
    }
}
