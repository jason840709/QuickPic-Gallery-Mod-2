//! Single ordered list and cursor authority. JVM objects live in an unordered slot heap.

use jni::JNIEnv;
use jni::objects::{JClass, JIntArray, JLongArray};
use jni::sys::{jboolean, jint, jintArray, jlong};
use std::collections::{HashMap, HashSet};
use std::sync::{Mutex, OnceLock};

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
enum Error {
    Bounds,
    Stale,
    Permutation,
    Memory,
}
type Result<T> = std::result::Result<T, Error>;
#[derive(Default)]
struct AlbumState {
    mode: i32,
    hidden: bool,
    options: i32,
    paths: HashSet<i32>,
}

#[derive(Clone, Copy)]
struct AlbumKey { group: i64, primary: i64, path: i64 }

struct Pages {
    slots: Vec<i32>,
    free: Vec<i32>,
    high: i32,
    generation: i64,
    cursor: i32,
    albums: AlbumState,
}
impl Default for Pages {
    fn default() -> Self {
        Self {
            slots: Vec::new(),
            free: Vec::new(),
            high: 0,
            generation: 0,
            cursor: -1,
            albums: AlbumState::default(),
        }
    }
}
impl Pages {
    fn next_generation(&self) -> Result<i64> {
        self.generation.checked_add(1).ok_or(Error::Stale)
    }
    fn slot(&self, index: usize) -> Result<i32> {
        self.slots.get(index).copied().ok_or(Error::Bounds)
    }
    fn insert(&mut self, at: usize) -> Result<i32> {
        if at > self.slots.len() {
            return Err(Error::Bounds);
        }
        let generation = self.next_generation()?;
        self.slots.try_reserve(1).map_err(|_| Error::Memory)?;
        let slot = if let Some(slot) = self.free.pop() {
            slot
        } else {
            let slot = self.high;
            self.high = self.high.checked_add(1).ok_or(Error::Memory)?;
            slot
        };
        self.slots.insert(at, slot);
        self.generation = generation;
        Ok(slot)
    }
    fn remove(&mut self, at: usize) -> Result<i32> {
        let slot = self.slot(at)?;
        let generation = self.next_generation()?;
        self.free.try_reserve(1).map_err(|_| Error::Memory)?;
        self.slots.remove(at);
        self.free.push(slot);
        self.generation = generation;
        Ok(slot)
    }
    fn change(&mut self, at: usize) -> Result<i32> {
        let slot = self.slot(at)?;
        self.generation = self.next_generation()?;
        Ok(slot)
    }
    fn set_cursor(&mut self, index: i32) {
        self.cursor = index;
    }
    fn replace(&mut self, length: i32) -> Result<()> {
        let len = usize::try_from(length).map_err(|_| Error::Bounds)?;
        let generation = self.next_generation()?;
        let mut slots = Vec::new();
        slots.try_reserve_exact(len).map_err(|_| Error::Memory)?;
        slots.extend(0..length);
        self.slots = slots;
        self.free = Vec::new();
        self.high = length;
        self.generation = generation;
        Ok(())
    }
    fn reorder(&mut self, expected: i64, order: &[i32]) -> Result<()> {
        if self.generation != expected {
            return Err(Error::Stale);
        }
        if order.len() != self.slots.len() {
            return Err(Error::Permutation);
        }
        let generation = self.next_generation()?;
        let mut slots = Vec::new();
        let mut visited = Vec::new();
        slots
            .try_reserve_exact(order.len())
            .map_err(|_| Error::Memory)?;
        visited
            .try_reserve_exact(order.len())
            .map_err(|_| Error::Memory)?;
        visited.resize(order.len(), false);
        for &index in order {
            let index = usize::try_from(index).map_err(|_| Error::Permutation)?;
            let old_slot = self.slot(index).map_err(|_| Error::Permutation)?;
            if std::mem::replace(&mut visited[index], true) {
                return Err(Error::Permutation);
            }
            slots.push(old_slot);
        }
        self.slots = slots;
        self.generation = generation;
        Ok(())
    }
    fn set_album_mode(&mut self, mode: i32) -> Result<()> {
        if self.albums.mode != mode {
            self.generation = self.next_generation()?;
            self.albums.mode = mode;
        }
        Ok(())
    }

    fn set_album_option(&mut self, which: i32, value: i32) -> Result<()> {
        let changes = match which {
            0 => self.albums.hidden != (value != 0),
            1 => self.albums.options != value,
            _ => return Err(Error::Bounds),
        };
        if changes {
            self.generation = self.next_generation()?;
            if which == 0 { self.albums.hidden = value != 0; }
            else { self.albums.options = value; }
        }
        Ok(())
    }

    fn sort_albums(&mut self, generation: i64, keys: &[AlbumKey]) -> Result<()> {
        if self.generation != generation { return Err(Error::Stale); }
        if keys.len() != self.slots.len() { return Err(Error::Permutation); }
        let mode = (self.albums.mode >> 8) & 255;
        let names = matches!(mode, 1 | 2);
        let separate_empty = names && (self.albums.mode >> 16) & 255 != 0;
        // For names, the high mode byte chooses the comparator variant
        // (with/without the empty-album group), not its direction.
        let descending = matches!(mode, 2 | 4 | 6 | 9);
        let next = self.next_generation()?;
        let mut records = Vec::new();
        records.try_reserve_exact(keys.len()).map_err(|_| Error::Memory)?;
        records.extend(self.slots.iter().copied().zip(keys.iter().copied()).enumerate());
        let primary = |key: AlbumKey| {
            if names && !separate_empty { key.primary & 0xffff_ffff } else { key.primary }
        };
        records.sort_unstable_by(|a,b| {
            let (x,y) = (a.1.1,b.1.1);
            x.group.cmp(&y.group).then_with(|| {
                let ord = (primary(x), x.path).cmp(&(primary(y), y.path));
                if descending { ord.reverse() } else { ord }
            }).then_with(|| a.0.cmp(&b.0))
        });
        for (slot, (_, (ordered, _))) in self.slots.iter_mut().zip(records) {
            *slot = ordered;
        }
        self.generation = next;
        Ok(())
    }

    fn snapshot(&self) -> Result<Vec<i32>> {
        let mut slots = Vec::new();
        slots
            .try_reserve_exact(self.slots.len())
            .map_err(|_| Error::Memory)?;
        slots.extend_from_slice(&self.slots);
        Ok(slots)
    }
}
#[derive(Default)]
struct Registry {
    next: i64,
    entries: HashMap<i64, Pages>,
}
impl Registry {
    fn open(&mut self) -> Result<i64> {
        let handle = self.next.checked_add(1).ok_or(Error::Memory)?;
        self.entries.try_reserve(1).map_err(|_| Error::Memory)?;
        self.entries.insert(handle, Pages::default());
        self.next = handle;
        Ok(handle)
    }
    fn get_mut(&mut self, handle: i64) -> Result<&mut Pages> {
        self.entries.get_mut(&handle).ok_or(Error::Stale)
    }
}
fn with_registry<T>(op: impl FnOnce(&mut Registry) -> Result<T>) -> Result<T> {
    static REGISTRY: OnceLock<Mutex<Registry>> = OnceLock::new();
    let mut guard = REGISTRY
        .get_or_init(Mutex::default)
        .lock()
        .map_err(|_| Error::Stale)?;
    op(&mut guard)
}
fn page<T>(handle: i64, op: impl FnOnce(&mut Pages) -> Result<T>) -> Result<T> {
    with_registry(|table| op(table.get_mut(handle)?))
}
pub(crate) fn matches(handle: i64, generation: i64, count: usize) -> bool {
    page(handle, |pages| {
        Ok(pages.generation == generation && pages.slots.len() == count)
    })
    .unwrap_or(false)
}
fn checked<T>(env: &mut JNIEnv<'_>, result: Result<T>, default: T) -> T {
    match result {
        Ok(value) => value,
        Err(error) => {
            let class = match error {
                Error::Bounds => "java/lang/IndexOutOfBoundsException",
                Error::Stale => "java/util/ConcurrentModificationException",
                Error::Permutation => "java/lang/IllegalArgumentException",
                Error::Memory => "java/lang/OutOfMemoryError",
            };
            let _ = env.throw_new(class, "Rust page-list operation");
            default
        }
    }
}

// SAFETY: exact Java declarations in RustPageList; registry validates all handles and indices.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustPageList_open(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
) -> jlong {
    checked(&mut env, with_registry(Registry::open), 0)
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustPageList_dispose(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) {
    let _ = with_registry(|table| {
        table.entries.remove(&handle);
        Ok(())
    });
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustPageList_entry(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
    at: jint,
    effect: jint,
) -> jint {
    let result = page(handle, |p| {
        let at = usize::try_from(at).map_err(|_| Error::Bounds)?;
        match effect {
            0 => p.slot(at),
            1 => p.insert(at),
            2 => p.remove(at),
            3 => p.change(at),
            _ => Err(Error::Bounds),
        }
    });
    checked(&mut env, result, -1)
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustPageList_generationNative(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) -> jlong {
    checked(&mut env, page(handle, |p| Ok(p.generation)), 0)
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustPageList_replace(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
    count: jint,
) {
    checked(&mut env, page(handle, |p| p.replace(count)), ());
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustPageList_snapshot(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) -> jintArray {
    let Some(values) = checked(&mut env, page(handle, |p| p.snapshot().map(Some)), None) else {
        return std::ptr::null_mut();
    };
    let array = env.new_int_array(values.len() as i32).and_then(|array| {
        env.set_int_array_region(&array, 0, &values)?;
        Ok(array)
    });
    array.map_or(std::ptr::null_mut(), |array| array.into_raw())
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustPageList_reorder(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
    generation: jlong,
    order: JIntArray<'_>,
) -> jboolean {
    let Ok(count) = env.get_array_length(&order) else {
        return 0;
    };
    let len = count as usize;
    let mut indices = Vec::new();
    if indices.try_reserve_exact(len).is_err() {
        return checked(&mut env, Err(Error::Memory), 0);
    }
    indices.resize(len, 0);
    if env.get_int_array_region(&order, 0, &mut indices).is_err() {
        return 0;
    }
    match page(handle, |p| p.reorder(generation, &indices)) {
        Ok(()) => 1,
        Err(Error::Stale) => 0,
        Err(error) => checked(&mut env, Err(error), 0),
    }
}
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustPageList_cursorNative(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
    set: jboolean,
    requested: jint,
) -> jint {
    checked(
        &mut env,
        page(handle, |p| {
            if set != 0 {
                p.set_cursor(requested);
            }
            Ok(p.cursor)
        }),
        -1,
    )
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPageList_albumState(
    mut env: JNIEnv<'_>, _: JClass<'_>, handle: jlong, which: jint, set: jboolean, value: jint,
) -> jint {
    let result = page(handle, |p| {
        if set != 0 {
            if which == 2 { p.set_album_mode(value)?; } else { p.set_album_option(which, value)?; }
        }
        match which {
            0 => Ok(i32::from(p.albums.hidden)),
            1 => Ok(p.albums.options),
            2 => Ok(p.albums.mode),
            _ => Err(Error::Bounds),
        }
    });
    checked(&mut env, result, 0)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPageList_albumHashes(
    mut env: JNIEnv<'_>, _: JClass<'_>, handle: jlong, effect: jint, hash: jint,
) -> jboolean {
    let result = page(handle, |p| {
        Ok(match effect {
            0 => p.albums.paths.contains(&hash),
            1 => { p.albums.paths.try_reserve(1).map_err(|_| Error::Memory)?; p.albums.paths.insert(hash) }
            2 => p.albums.paths.remove(&hash),
            3 => { p.albums.paths.clear(); false }
            _ => return Err(Error::Bounds),
        } as jboolean)
    });
    checked(&mut env, result, 0)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPageList_albumOrder(
    mut env: JNIEnv<'_>, _: JClass<'_>, handle: jlong, generation: jlong, raw: JLongArray<'_>,
) -> jboolean {
    let Ok(len) = env.get_array_length(&raw) else { return 0; };
    if len % 3 != 0 { return 0; }
    let mut input = vec![0; len as usize];
    if env.get_long_array_region(&raw, 0, &mut input).is_err() { return 0; }
    let keys: Vec<_> = input.chunks_exact(3).map(|c| {
        let pin = c[0] & 15;
        let pinned = pin == 1 || (pin == 0 && c[0] & 16 != 0);
        AlbumKey { group: i64::from(!pinned), primary:c[1], path:c[2] }
    }).collect();
    match page(handle, |p| p.sort_albums(generation, &keys)) {
        Ok(()) => 1,
        Err(Error::Stale) => 0,
        Err(e) => checked(&mut env, Err(e), 0),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn album_order_keeps_pin_groups_on_descending_and_refuses_stale_publication() {
        use super::AlbumKey;
        let mut pages = Pages::default();
        pages.replace(4).unwrap();
        pages.set_album_mode(0x10200).unwrap();
        let generation = pages.generation;
        let keys = [
            AlbumKey { group: 1, primary: 9, path: 1 },
            AlbumKey { group: 0, primary: 2, path: 2 },
            AlbumKey { group: 1, primary: 9, path: 3 },
            AlbumKey { group: 0, primary: 5, path: 0 },
        ];
        assert_eq!(pages.sort_albums(generation-1, &keys), Err(Error::Stale));
        pages.sort_albums(generation, &keys).unwrap();
        assert_eq!(pages.slots, [3,1,2,0]);
        assert!(pages.generation > generation);
    }

    #[test]
    fn legacy_name_modes_keep_direction_and_optional_empty_group_separate() {
        let keys = [
            AlbumKey { group: 1, primary: (1_i64 << 32) | 1, path: 1 },
            AlbumKey { group: 1, primary: 2, path: 2 },
            AlbumKey { group: 1, primary: 0, path: 0 },
        ];
        for (mode, wanted) in [
            (0x100, [2, 0, 1]), (0x200, [1, 0, 2]),
            (0x10100, [2, 1, 0]), (0x10200, [0, 1, 2]),
        ] {
            let mut pages = Pages::default();
            pages.replace(3).unwrap();
            pages.set_album_mode(mode).unwrap();
            pages.sort_albums(pages.generation, &keys).unwrap();
            assert_eq!(pages.slots, wanted, "packed mode {mode:x}");
        }
    }

    #[test]
    fn album_view_flags_and_visibility_changes_have_one_native_generation() {
        let mut pages = Pages::default();
        assert!(!pages.albums.hidden);
        pages.set_album_option(0, 1).unwrap();
        let seen = pages.generation;
        pages.set_album_option(0, 1).unwrap();
        assert_eq!(pages.generation, seen);
        pages.set_album_option(1, 12).unwrap();
        assert!(pages.albums.hidden);
        assert_eq!(pages.albums.options, 12);
        assert_eq!(pages.generation, seen + 1);
    }

    #[test]
    fn invalid_indices_and_stale_generation_do_not_modify_order() {
        let mut list = Pages::default();
        assert_eq!(list.insert(1), Err(Error::Bounds));
        let a = list.insert(0).unwrap();
        let b = list.insert(1).unwrap();
        let version = list.generation;
        assert_eq!(list.remove(2), Err(Error::Bounds));
        assert_eq!(list.reorder(version, &[0, 0]), Err(Error::Permutation));
        assert_eq!(list.reorder(version - 1, &[1, 0]), Err(Error::Stale));
        assert_eq!(list.slots, [a, b]);
        assert_eq!(list.generation, version);
        list.reorder(version, &[1, 0]).unwrap();
        assert_eq!(list.slots, [b, a]);
        assert_eq!(list.remove(0).unwrap(), b);
        assert_eq!(list.insert(0).unwrap(), b); // slot reused; generation is not
        assert_ne!(list.generation, version);
    }

    #[test]
    fn large_list_append_reorder_and_replace() {
        let mut list = Pages::default();
        for i in 0..100_000 {
            assert_eq!(list.insert(i).unwrap(), i as i32);
        }
        let reversed: Vec<_> = (0..100_000).rev().collect();
        list.reorder(list.generation, &reversed).unwrap();
        assert_eq!(list.slot(0).unwrap(), 99_999);
        list.set_cursor(40_000);
        list.replace(100_000).unwrap();
        assert_eq!(list.slot(99_999).unwrap(), 99_999);
        assert_eq!(list.cursor, 40_000); // controller retains original selection policy
        assert_eq!(list.free.len(), 0);
    }

    #[test]
    fn concurrent_observers_share_one_list_and_handles_are_not_reused() {
        let registry = std::sync::Mutex::new(Registry::default());
        let handle = registry.lock().unwrap().open().unwrap();
        std::thread::scope(|scope| {
            for _ in 0..4 {
                let registry = &registry;
                scope.spawn(move || {
                    for i in 0..1_000 {
                        let mut locked = registry.lock().unwrap();
                        let page = locked.get_mut(handle).unwrap();
                        let end = page.slots.len();
                        page.insert(end).unwrap();
                        assert!(page.slot(end).is_ok());
                        if i % 2 == 0 {
                            page.remove(end).unwrap();
                        }
                    }
                });
            }
        });
        let mut registry = registry.lock().unwrap();
        assert_eq!(registry.get_mut(handle).unwrap().slots.len(), 2_000);
        assert_eq!(registry.get_mut(handle).unwrap().generation, 6_000);
        registry.entries.remove(&handle);
        assert!(registry.get_mut(handle).is_err());
        assert_ne!(registry.open().unwrap(), handle);
    }
}

// ArrayList.addAll(index, collection): reserve, shift the suffix once, insert
// the input order. One JNI call is the language boundary for the whole change.
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPageList_insertBulk(
    mut env:JNIEnv<'_>,_:JClass<'_>,handle:jlong,index:jint,count:jint,
)->jintArray {
    if index<0 || count<0 {let _=env.throw_new("java/lang/IndexOutOfBoundsException","page insertion");return std::ptr::null_mut()}
    let Ok(array)=env.new_int_array(count) else{return std::ptr::null_mut()};
    let result=page(handle,|pages| {
        let at=index as usize;let amount=count as usize;
        if at>pages.slots.len(){return Err(Error::Bounds)}
        let generation=pages.next_generation()?;
        pages.slots.try_reserve(amount).map_err(|_|Error::Memory)?;
        let mut slots=Vec::new();slots.try_reserve_exact(amount).map_err(|_|Error::Memory)?;
        let reused=amount.min(pages.free.len());
        slots.extend(pages.free.iter().rev().take(reused).copied());
        let new_high=pages.high.checked_add((amount-reused).try_into().map_err(|_|Error::Memory)?).ok_or(Error::Memory)?;
        slots.extend(pages.high..new_high);
        // The preallocated JNI array is filled before committing the mutation.
        env.set_int_array_region(&array,0,&slots).map_err(|_|Error::Memory)?;
        pages.free.truncate(pages.free.len()-reused);pages.high=new_high;
        pages.slots.splice(at..at,slots);pages.generation=generation;Ok(())
    });
    if let Err(error)=result {checked(&mut env,Err(error),());return std::ptr::null_mut()}
    array.into_raw()
}

// Stable comparison order from the original Arrays.sort entry. The Android
// Comparator still supplies locale/natural-name and provider-specific rules.
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPageList_originalOrder(
    mut env:JNIEnv<'_>,_:JClass<'_>,values:jni::objects::JObjectArray<'_>,compare:jni::objects::JObject<'_>,
)->jintArray {
    use jni::{objects::JValue,signature::{ReturnType,Primitive}};
    let Ok(count)=env.get_array_length(&values) else{return std::ptr::null_mut()};
    let natural=compare.is_null();
    let method=if natural {env.get_method_id("java/lang/Comparable","compareTo","(Ljava/lang/Object;)I")}
        else {match env.get_object_class(&compare){Ok(class)=>env.get_method_id(class,"compare","(Ljava/lang/Object;Ljava/lang/Object;)I"),Err(error)=>Err(error)}};
    let Ok(method)=method else{return std::ptr::null_mut()};
    let mut order:Vec<i32>=(0..count).collect();let mut failed=false;
    let sorted=std::panic::catch_unwind(std::panic::AssertUnwindSafe(||order.sort_by(|&a,&b| {
        if failed{return std::cmp::Ordering::Equal}
        let result=(||->jni::errors::Result<i32> {
            let left=env.get_object_array_element(&values,a)?;
            let left=env.auto_local(left);
            let right=env.get_object_array_element(&values,b)?;
            let right=env.auto_local(right);
            let args=[JValue::Object(&left).as_jni(),JValue::Object(&right).as_jni()];
            let target=if natural {&*left} else {&compare};
            let args=if natural {&args[1..]} else {&args[..]};
            // SAFETY: method and descriptors are resolved above on these exact
            // Comparator/Comparable receivers; both argument refs remain live.
            unsafe {env.call_method_unchecked(target,method,ReturnType::Primitive(Primitive::Int),args)}?.i()
        })();
        match result {Ok(value)=>value.cmp(&0),Err(_)=>{failed=true;std::cmp::Ordering::Equal}}
    })));
    if sorted.is_err(){if !env.exception_check().unwrap_or(true){let _=env.throw_new("java/lang/IllegalArgumentException","Comparison method violates its general contract");}return std::ptr::null_mut()}
    if failed{return std::ptr::null_mut()}
    let Ok(array)=env.new_int_array(count) else{return std::ptr::null_mut()};
    if env.set_int_array_region(&array,0,&order).is_err(){return std::ptr::null_mut()}
    array.into_raw()
}
