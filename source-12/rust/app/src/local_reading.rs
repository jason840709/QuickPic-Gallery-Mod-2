//! Local-folder reading session. Platform callbacks own the decoder's frame
//! references; the ordered names, selected page and request generations live here.
use jni::JNIEnv;
use jni::objects::{GlobalRef, JCharArray, JClass, JMethodID, JObject, JValue};
use jni::sys::{jboolean, jint, jlong, jobject, jsize};
use std::collections::HashMap;
use std::ops::Range;
use std::sync::{Arc, Mutex, MutexGuard, OnceLock};

/// Combine turns against the most recent desired page without touching the visible one.
pub(crate) fn turn_index(visible: usize, desired: Option<usize>, count: usize, forward: bool, wrap: bool) -> Option<usize> {
    crate::ordinary_reader::adjacent(desired.unwrap_or(visible), count, forward, wrap)
}

#[derive(Clone, Copy)]
struct Pending {
    index: usize,
    generation: i64,
}

struct PageNames {
    names: Vec<u16>,
    pages: Vec<Range<usize>>,
}

impl PageNames {
    // Two UTF-16 units encode the length of each name. Keep the original UTF-16
    // so that supplementary characters and Java's exact spelling cross losslessly.
    fn from_wire(names: Vec<u16>, count: usize) -> Option<Self> {
        let mut pages = Vec::new();
        pages.try_reserve_exact(count).ok()?;
        let mut offset = 0usize;
        for _ in 0..count {
            let lo = usize::from(*names.get(offset)?);
            let hi = usize::from(*names.get(offset + 1)?);
            let length = lo | (hi << 16);
            let start = offset + 2;
            offset = start.checked_add(length)?;
            if length == 0 || offset > names.len() {
                return None;
            }
            pages.push(start..offset);
        }
        (offset == names.len()).then_some(Self { names, pages })
    }
}

struct Folder {
    names: Arc<PageNames>,
    visible: usize,
    generation: i64,
    pending: Option<Pending>,
    live: Option<(i64, i64, usize)>,
}

impl Folder {
    fn new(names: Arc<PageNames>, visible: usize) -> Option<Self> {
        (visible < names.pages.len()).then_some(Self {
            names,
            visible,
            generation: 0,
            pending: None,
            live: None,
        })
    }

    #[cfg(not(feature = "clean-app"))]
    fn live(handle: i64, generation: i64, count: usize, visible: usize) -> Option<Self> {
        if visible >= count || !crate::page_list::matches(handle, generation, count) { return None; }
        static NO_NAMES: OnceLock<Arc<PageNames>> = OnceLock::new();
        let names = NO_NAMES.get_or_init(|| Arc::new(PageNames { names: Vec::new(), pages: Vec::new() }));
        Some(Self { names: Arc::clone(names), visible, generation: 0, pending: None,
                    live: Some((handle, generation, count)) })
    }

    fn count(&self) -> Option<usize> {
        #[cfg(not(feature = "clean-app"))]
        if let Some((handle, generation, count)) = self.live {
            return crate::page_list::matches(handle, generation, count).then_some(count);
        }
        Some(self.names.pages.len())
    }

    fn turn(&mut self, direction: i32, visible: usize) -> Option<Option<Pending>> {
        if direction == 0 || visible != self.visible {
            return None;
        }
        let count = self.count()?;
        let index = turn_index(self.visible, self.pending.as_ref().map(|p|p.index), count, direction > 0, true)?;
        if index == self.visible {
            self.pending = None;
            return Some(None);
        }
        self.generation = self.generation.checked_add(1)?;
        let generation = self.generation;
        self.pending = Some(Pending { index, generation });
        Some(Some(Pending { index, generation }))
    }

    fn finish(&mut self, generation: i64, ready: bool) -> bool {
        let Some(request) = self.pending.as_ref() else {
            return false;
        };
        if request.generation != generation || self.count().is_none() {
            return false;
        }
        if ready {
            self.visible = request.index;
        }
        self.pending = None;
        true
    }
}

#[derive(Default)]
struct Sessions {
    next: i64,
    folders: HashMap<i64, Folder>,
    local_names: Option<(i64, Arc<PageNames>)>,
    provider_names: Option<(i64, Arc<PageNames>)>,
}

impl Sessions {
    fn store(&mut self, folder: Folder, retain: jint) -> Option<i64> {
        let handle = self.next.checked_add(1)?;
        self.folders.try_reserve(1).ok()?;
        match retain {
            0 => {}
            1 => self.local_names = Some((handle, Arc::clone(&folder.names))),
            2 => self.provider_names = Some((handle, Arc::clone(&folder.names))),
            3 => {
                self.local_names = Some((handle, Arc::clone(&folder.names)));
                self.provider_names = None;
            }
            _ => return None,
        }
        self.folders.insert(handle, folder);
        self.next = handle;
        Some(handle)
    }

    fn reuse(&mut self, token: i64, visible: usize) -> Option<i64> {
        let (_, names) = self
            .local_names
            .iter()
            .chain(self.provider_names.iter())
            .find(|(key, _)| *key == token)?;
        let folder = Folder::new(Arc::clone(names), visible)?;
        self.store(folder, 0)
    }
}

fn sessions() -> Option<MutexGuard<'static, Sessions>> {
    static SESSIONS: OnceLock<Mutex<Sessions>> = OnceLock::new();
    SESSIONS.get_or_init(Mutex::default).lock().ok()
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustLocalReader_open(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    input: JCharArray<'_>,
    count: jint,
    visible: jint,
    retain: jint,
) -> jlong {
    let (Ok(count), Ok(visible), Ok(length)) = (
        usize::try_from(count),
        usize::try_from(visible),
        env.get_array_length(&input),
    ) else {
        return 0;
    };
    if visible >= count || count > length as usize / 3 {
        return 0;
    }
    let mut chars = Vec::new();
    if chars.try_reserve_exact(length as usize).is_err() {
        return 0;
    }
    chars.resize(length as usize, 0);
    if env.get_char_array_region(&input, 0, &mut chars).is_err() {
        return 0;
    }
    let Some(folder) =
        PageNames::from_wire(chars, count).and_then(|names| Folder::new(Arc::new(names), visible))
    else {
        return 0;
    };
    sessions()
        .and_then(|mut sessions| sessions.store(folder, retain))
        .unwrap_or(0)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustLocalReader_reuse(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    token: jlong,
    visible: jint,
) -> jlong {
    usize::try_from(visible)
        .ok()
        .and_then(|index| sessions().and_then(|mut state| state.reuse(token, index)))
        .unwrap_or(0)
}

#[cfg(not(feature = "clean-app"))]
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustLocalReader_openLive(
    _: JNIEnv<'_>, _: JClass<'_>, list: jlong, generation: jlong, count: jint, visible: jint,
) -> jlong {
    let (Ok(count), Ok(visible)) = (usize::try_from(count), usize::try_from(visible)) else { return 0; };
    Folder::live(list, generation, count, visible)
        .and_then(|folder| sessions().and_then(|mut state| state.store(folder, 0))).unwrap_or(0)
}

struct RequestClass {
    class: GlobalRef,
    constructor: JMethodID,
}

fn request_class(env: &mut JNIEnv<'_>) -> jni::errors::Result<&'static RequestClass> {
    static REQUEST: OnceLock<RequestClass> = OnceLock::new();
    if let Some(value) = REQUEST.get() {
        return Ok(value);
    }
    let local = env.find_class("com/alensw/jni/RustLocalReader\u{24}Request")?;
    let constructor = env.get_method_id(&local, "<init>", "(IJLjava/lang/String;)V")?;
    let class = env.new_global_ref(&local)?;
    Ok(REQUEST.get_or_init(|| RequestClass { class, constructor }))
}

fn new_utf16<'local>(env: &JNIEnv<'local>, chars: &[u16]) -> jni::errors::Result<JObject<'local>> {
    // SAFETY: this is the JNI environment of the current native call. NewString
    // copies the initialized UTF-16 slice before returning. Length is bounded by
    // the Android char array used to create the immutable snapshot.
    let result = unsafe {
        let raw = env.get_raw();
        let new_string = (**raw)
            .NewString
            .ok_or(jni::errors::Error::JNIEnvMethodNotFound("NewString"))?;
        new_string(raw, chars.as_ptr(), chars.len() as jsize)
    };
    if result.is_null() {
        return Err(jni::errors::Error::NullPtr("reader NewString"));
    }
    // SAFETY: NewString returned a new local reference to a java.lang.String.
    Ok(unsafe { JObject::from_raw(result) })
}

fn make_request<'local>(
    env: &mut JNIEnv<'local>,
    request: Option<Pending>,
    names: &[u16],
    range: Option<Range<usize>>,
) -> jni::errors::Result<JObject<'local>> {
    let request_class = request_class(env)?;
    let (index, generation, name) = match request {
        Some(request) => (
            request.index as i32,
            request.generation,
            if let Some(range) = range { new_utf16(env, &names[range])? } else { JObject::null() },
        ),
        None => (-1, 0, JObject::null()),
    };
    let class: &JClass<'_> = request_class.class.as_obj().into();
    // SAFETY: class is retained by the global reference, the constructor was
    // resolved from exactly it, and these values match (int, long, String).
    unsafe {
        env.new_object_unchecked(
            class,
            request_class.constructor,
            &[
                JValue::Int(index).as_jni(),
                JValue::Long(generation).as_jni(),
                JValue::Object(&name).as_jni(),
            ],
        )
    }
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustLocalReader_next(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
    direction: jint,
    visible: jint,
) -> jobject {
    let Some(mut state) = sessions() else {
        return JObject::null().into_raw();
    };
    let Some(folder) = state.folders.get_mut(&handle) else {
        return JObject::null().into_raw();
    };
    let previous = folder.pending;
    let Some(request) = usize::try_from(visible)
        .ok()
        .and_then(|visible| folder.turn(direction, visible))
    else {
        return JObject::null().into_raw();
    };
    let generation = folder.generation;
    let range = request.and_then(|pending| folder.names.pages.get(pending.index).cloned());
    let names = Arc::clone(&folder.names);
    drop(state);

    match make_request(&mut env, request, &names.names, range) {
        Ok(value) => value.into_raw(),
        Err(_) => {
            // The Java caller has not yet canceled its previous Handler.
            // Let that request finish if allocating its replacement failed.
            if let Some(mut state) = sessions()
                && let Some(folder) = state.folders.get_mut(&handle)
                && folder.generation == generation
                && folder.visible as i32 == visible
                && folder.pending.map(|pending| pending.generation)
                    == request.map(|pending| pending.generation)
            {
                folder.pending = previous;
            }
            JObject::null().into_raw()
        }
    }
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustLocalReader_finish(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
    generation: jlong,
    ready: jboolean,
) -> jboolean {
    sessions().is_some_and(|mut state| {
        state
            .folders
            .get_mut(&handle)
            .is_some_and(|f| f.finish(generation, ready != 0))
    }) as jboolean
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustLocalReader_dispose(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) {
    if let Some(mut sessions) = sessions() {
        sessions.folders.remove(&handle);
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn rapid_turns_wrap_from_requested_page_and_drop_late_frames() {
        let data = vec![1, 0, 65, 1, 0, 66, 2, 0, 0xd83d, 0xdc31];
        let mut book = Folder::new(Arc::new(PageNames::from_wire(data, 3).unwrap()), 2).unwrap();
        let a = book.turn(1, 2).unwrap().unwrap();
        let b = book.turn(1, 2).unwrap().unwrap();
        assert_eq!((a.index, b.index, book.visible), (0, 1, 2));
        assert!(!book.finish(a.generation, true));
        assert!(book.finish(b.generation, true));
        assert_eq!(book.visible, 1);
        let c = book.turn(1, 1).unwrap().unwrap();
        assert!(book.turn(-1, 1).unwrap().is_none());
        assert!(!book.finish(c.generation, true));
        assert_eq!(book.visible, 1);
        assert_eq!(
            &book.names.names[book.names.pages[2].clone()],
            &[0xd83d, 0xdc31]
        );
    }

    #[test]
    fn retaining_a_new_local_list_can_release_provider_cache_without_closing_its_viewer() {
        let data = vec![1, 0, 65, 1, 0, 66];
        let names = Arc::new(PageNames::from_wire(data, 2).unwrap());
        let mut state = Sessions::default();
        let local = state
            .store(Folder::new(names.clone(), 0).unwrap(), 1)
            .unwrap();
        let provider = state
            .store(Folder::new(names.clone(), 1).unwrap(), 2)
            .unwrap();
        assert!(state.reuse(local, 1).is_some());
        assert!(state.reuse(provider, 0).is_some());
        let newer = state.store(Folder::new(names, 0).unwrap(), 3).unwrap();
        assert!(state.reuse(local, 0).is_none());
        assert!(state.reuse(provider, 1).is_none());
        assert!(state.reuse(newer, 0).is_some());
        assert_eq!(
            state
                .folders
                .get_mut(&provider)
                .unwrap()
                .turn(1, 1)
                .unwrap()
                .unwrap()
                .index,
            0
        );
    }

    #[test]
    fn reuse_shares_names_but_never_the_cursor_or_pending_request() {
        let pages = Arc::new(PageNames::from_wire(vec![1, 0, 65, 1, 0, 66], 2).unwrap());
        let mut state = Sessions::default();
        let first = state
            .store(Folder::new(Arc::clone(&pages), 0).unwrap(), 1)
            .unwrap();
        let pending = state
            .folders
            .get_mut(&first)
            .unwrap()
            .turn(1, 0)
            .unwrap()
            .unwrap();
        let second = state.reuse(first, 1).unwrap();
        assert!(Arc::ptr_eq(&state.folders[&second].names, &pages));
        assert!(
            !state
                .folders
                .get_mut(&second)
                .unwrap()
                .finish(pending.generation, true)
        );
        assert_eq!(state.folders[&first].visible, 0);
        state.folders.remove(&first);
        assert!(state.reuse(first, 0).is_some());
        assert!(state.reuse(first, 2).is_none());
        state.store(Folder::new(pages, 0).unwrap(), 1).unwrap();
        assert!(state.reuse(first, 0).is_none());
    }

    #[test]
    fn rejects_incomplete_or_count_mismatched_input() {
        assert!(PageNames::from_wire(vec![2, 0, 65], 1).is_none());
        assert!(PageNames::from_wire(vec![1, 0, 65, 66], 1).is_none());
        assert!(
            Folder::new(
                Arc::new(PageNames::from_wire(vec![1, 0, 65], 1).unwrap()),
                1
            )
            .is_none()
        );
    }
}
