//! Storage for the image loader's two URI-keyed caches. Android owns bitmap
//! objects and the original retain/release calls. Neither cache uses Java nodes
//! to store key order when its Rust instance is active.
use jni::JNIEnv;
use jni::objects::{JLongArray, GlobalRef, JClass, JObject, JString, JThrowable, JValue};
use jni::strings::JavaStr;
use jni::sys::{JNI_FALSE, jboolean, jint, jlong, jlongArray, jobject};
use std::collections::{HashMap, VecDeque};
use std::sync::{Mutex, MutexGuard, OnceLock};

// The JVM retains Android objects by opaque ID. This is the only owner of
// recency, weight, and eviction policy. No JNI callback runs under its lock.
struct ThumbnailBudget {
    limit:usize, byte_limit:u64, bytes:u64,
    ids:HashMap<i64,(Option<i64>,Option<i64>,u64)>, first:Option<i64>,last:Option<i64>,
}
impl ThumbnailBudget {
    fn new(limit:usize,byte_limit:u64)->Self {Self{limit,byte_limit,bytes:0,ids:HashMap::new(),first:None,last:None}}
    fn remove(&mut self,id:i64)->Option<u64> {
        let (before,after,weight)=self.ids.remove(&id)?;
        if let Some(v)=before {self.ids.get_mut(&v).unwrap().1=after;} else {self.first=after;}
        if let Some(v)=after {self.ids.get_mut(&v).unwrap().0=before;} else {self.last=before;}
        self.bytes-=weight;Some(weight)
    }
    fn add(&mut self,id:i64,weight:u64) {
        if let Some(v)=self.last {self.ids.get_mut(&v).unwrap().1=Some(id);} else {self.first=Some(id);}
        self.ids.insert(id,(self.last,None,weight));self.last=Some(id);self.bytes+=weight;
    }
    fn touch(&mut self,id:i64){if let Some(weight)=self.remove(id){self.add(id,weight)}}
    fn pop(&mut self)->Option<i64>{let id=self.first?;self.remove(id);Some(id)}
    fn trim(&mut self,limit:usize)->Vec<i64>{let mut removed=Vec::new();while self.ids.len()>limit||self.bytes>self.byte_limit {if let Some(id)=self.pop(){removed.push(id)}else{break}}removed}
    fn put(&mut self,id:i64,weight:u64)->Vec<i64>{
        let replaced=self.remove(id).is_some();self.add(id,weight);
        if self.byte_limit==i64::MAX as u64 {
            // Original put evicts one eldest only for a new key. Lowering the
            // count does not retroactively trim or evict on replacement.
            if !replaced && self.ids.len()>self.limit {self.pop().into_iter().collect()}else{Vec::new()}
        } else {self.trim(self.limit)}
    }
}

fn thumbnail_budgets() -> &'static Mutex<Vec<ThumbnailBudget>> {
    // The two process-wide thumbnail caches are allocated exactly once.
    static BUDGETS: OnceLock<Mutex<Vec<ThumbnailBudget>>> = OnceLock::new();
    BUDGETS.get_or_init(Mutex::default)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustThumbnailCache_openBudget(
    _: JNIEnv<'_>, _: JClass<'_>, max_entries: jint, max_bytes: jlong,
) -> jlong {
    let Ok(mut state) = thumbnail_budgets().lock() else { return 0 };
    state.push(ThumbnailBudget::new(max_entries.max(0) as usize, max_bytes.max(0) as u64));
    state.len() as jlong
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustThumbnailCache_applyBudget(
    mut env: JNIEnv<'_>, _: JClass<'_>, handle: jlong, touches: JLongArray<'_>, count: jint,
    effect: jint, id: jlong, value: jlong,
) -> jlongArray {
    let capacity = env.get_array_length(&touches).unwrap_or(0);
    if !(0..=capacity).contains(&count) { return std::ptr::null_mut(); }
    let mut ids = vec![0_i64; count as usize];
    if count != 0 && env.get_long_array_region(&touches, 0, &mut ids[..count as usize]).is_err() {
        return std::ptr::null_mut();
    }
    let out = {
        let Ok(mut state) = thumbnail_budgets().lock() else { return std::ptr::null_mut() };
        let Some(budget) = state.get_mut(handle.wrapping_sub(1) as usize) else { return std::ptr::null_mut() };
        for &id in &ids[..count as usize] { budget.touch(id); }
        match effect {
            0 => Vec::new(),
            1 => budget.put(id, value.max(0) as u64),
            2 => budget.remove(id).map(|_| vec![id]).unwrap_or_default(),
            3 => budget.pop().into_iter().collect(),
            4 => budget.trim(0),
            5 => { budget.limit = value.max(0) as usize; Vec::new() },
            6 => budget.trim(value.max(0) as usize),
            _ => { super::raise_if_clear(&mut env, "IllegalArgumentException", "Thumbnail operation"); return std::ptr::null_mut() },
        }
    };
    if out.is_empty() { return std::ptr::null_mut(); }
    let Ok(array) = env.new_long_array(out.len() as jint) else { return std::ptr::null_mut(); };
    if env.set_long_array_region(&array, 0, &out).is_err() { return std::ptr::null_mut(); }
    array.into_raw()
}

struct Entry<K, V> { key: K, value: V }
struct Slot<K,V> { entry: Entry<K,V>, previous: Option<usize>, next: Option<usize> }
struct Cache<K,V> {
    limit: i32, frames: bool,
    entries: Vec<Option<Slot<K,V>>>, free: Vec<usize>,
    keyed: HashMap<Vec<u8>,usize>, first: Option<usize>, last: Option<usize>,
    counts: [i64;4],
}
impl<K: AsRef<[u8]>, V> Cache<K,V> {
    fn new(limit:i32, frames:bool)->Self {
        Self {limit,frames,entries:Vec::new(),free:Vec::new(),keyed:HashMap::new(),first:None,last:None,counts:[0;4]}
    }
    fn len(&self)->usize {self.keyed.len()}
    fn find(&self,key:&[u8])->Option<usize> {self.keyed.get(key).copied()}
    fn entry(&self,index:usize)->Option<&Entry<K,V>> {self.entries.get(index)?.as_ref().map(|s| &s.entry)}
    fn unlink(&mut self,index:usize) {
        let slot=self.entries[index].as_ref().unwrap();let (before,after)=(slot.previous,slot.next);
        if let Some(i)=before {self.entries[i].as_mut().unwrap().next=after;} else {self.first=after;}
        if let Some(i)=after {self.entries[i].as_mut().unwrap().previous=before;} else {self.last=before;}
    }
    fn append(&mut self,index:usize) {
        let previous=self.last;
        if let Some(i)=previous {self.entries[i].as_mut().unwrap().next=Some(index);} else {self.first=Some(index);}
        let slot=self.entries[index].as_mut().unwrap();slot.previous=previous;slot.next=None;self.last=Some(index);
    }
    fn get(&mut self,key:&[u8])->Option<&V> {
        let Some(index)=self.find(key) else {self.counts[1]=self.counts[1].saturating_add(1);return None;};
        self.counts[0]=self.counts[0].saturating_add(1);self.unlink(index);self.append(index);
        self.entry(index).map(|e| &e.value)
    }
    fn take(&mut self,index:usize)->Entry<K,V> {
        self.unlink(index);let slot=self.entries[index].take().unwrap();
        self.keyed.remove(slot.entry.key.as_ref());self.free.push(index);slot.entry
    }
    fn put(&mut self,key:K,value:V)->Result<(bool,Option<V>),()> {
        let previous=self.find(key.as_ref());
        if previous.is_none() {self.entries.try_reserve(1).map_err(|_|())?;self.keyed.try_reserve(1).map_err(|_|())?;}
        let old=previous.map(|i|self.take(i));let replaced=old.is_some();
        let index=self.free.pop().unwrap_or_else(|| {self.entries.push(None);self.entries.len()-1});
        self.keyed.insert(key.as_ref().to_vec(),index);
        self.entries[index]=Some(Slot {entry:Entry {key,value},previous:None,next:None});self.append(index);
        let retired=if replaced {old} else if self.len() as i64>i64::from(self.limit) {self.first.map(|i|self.take(i))} else {None};
        self.counts[2]=self.counts[2].saturating_add(1);if retired.is_some(){self.counts[3]=self.counts[3].saturating_add(1);}
        Ok((replaced,retired.map(|e|e.value)))
    }
    fn remove(&mut self,key:Option<&[u8]>)->Option<V> {
        let index=match key {Some(k)=>self.find(k),None=>self.first}?;
        let entry=self.take(index);self.counts[3]=self.counts[3].saturating_add(1);Some(entry.value)
    }
    fn clear(&mut self)->VecDeque<Entry<K,V>> {
        let mut out=VecDeque::with_capacity(self.len());while let Some(i)=self.first {out.push_back(self.take(i));}
        self.counts[3]=self.counts[3].saturating_add(out.len() as i64);out
    }
}

type ImageCache = Cache<Vec<u8>, GlobalRef>;

#[derive(Default)]
struct Registry {
    next: i64,
    caches: HashMap<i64, ImageCache>,
}

fn registry() -> MutexGuard<'static, Registry> {
    static REGISTRY: OnceLock<Mutex<Registry>> = OnceLock::new();
    // No Android code runs while holding this lock.
    REGISTRY.get_or_init(Mutex::default).lock().unwrap_or_else(|e| e.into_inner())
}

fn rust_cache<T>(env: &mut JNIEnv<'_>, id: jlong, op: impl FnOnce(&mut ImageCache) -> T) -> Option<T> {
    let result = registry().caches.get_mut(&id).map(op);
    if result.is_none() {
        super::raise_if_clear(env, "IllegalStateException", "Image cache is closed");
    }
    result
}

fn retire(env: &mut JNIEnv<'_>, owner: &JObject<'_>, value: &GlobalRef) -> jni::errors::Result<()> {
    // Invoke the original virtual eviction hook. The frame subclass calls m()
    // and the metadata cache has an empty hook.
    env.call_method(owner, "a", "(Lcom/alensw/b/a/c;)V", &[JValue::Object(value.as_obj())])?;
    Ok(())
}

fn key_chars<'local, 'other: 'key, 'key>(
    env: &JNIEnv<'local>,
    key: &'key JString<'other>,
) -> jni::errors::Result<JavaStr<'local, 'other, 'key>> {
    // SAFETY: all three private Java native declarations require String. The
    // JNI helper still checks for null. These methods never accept Object keys.
    unsafe { env.get_string_unchecked(key) }
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPictureCache_open(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    limit: jint,
    frames: jboolean,
) -> jlong {
    let mut state = registry();
    let Some(id) = state.next.checked_add(1) else {
        return 0;
    };
    if state.caches.try_reserve(1).is_err() {
        return 0;
    }
    state.next = id;
    state.caches.insert(id, Cache::new(limit, frames != JNI_FALSE));
    id
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPictureCache_lookup(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jlong,
    key: JString<'_>,
    touch: jboolean,
) -> jobject {
    let Ok(key) = key_chars(&env, &key) else {
        return JObject::null().into_raw();
    };
    // Compare the JNI modified-UTF-8 representation itself. Converting to a
    // Unicode text type here could merge distinct malformed UTF-16 keys.
    let bytes = key.to_bytes();
    let Some(value) = rust_cache(&mut env, id, |cache| {
        if touch == JNI_FALSE {
            cache.find(bytes).and_then(|i| cache.entry(i)).map(|e| e.value.clone())
        } else {
            cache.get(bytes).cloned()
        }
    }).flatten() else {
        return JObject::null().into_raw();
    };
    env.new_local_ref(value.as_obj()).map_or_else(|_| JObject::null().into_raw(), JObject::into_raw)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPictureCache_insert(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jlong,
    owner: JObject<'_>,
    key: JString<'_>,
    value: JObject<'_>,
) -> jobject {
    let Ok(key) = key_chars(&env, &key) else {
        return JObject::null().into_raw();
    };
    let mut bytes = Vec::new();
    if bytes.try_reserve_exact(key.to_bytes().len()).is_err() {
        super::raise_if_clear(&mut env, "OutOfMemoryError", "Image cache key allocation failed");
        return JObject::null().into_raw();
    }
    bytes.extend_from_slice(key.to_bytes());
    drop(key);
    let Ok(value) = env.new_global_ref(&value) else {
        return JObject::null().into_raw();
    };
    let Some((outcome, frames)) = rust_cache(&mut env, id, |cache| {
        (cache.put(bytes, value), cache.frames)
    }) else {
        return JObject::null().into_raw();
    };
    let Ok((replaced, old)) = outcome else {
        super::raise_if_clear(&mut env, "OutOfMemoryError", "Image cache allocation failed");
        return JObject::null().into_raw();
    };
    let Some(old) = old else {
        return JObject::null().into_raw();
    };
    if (frames && retire(&mut env, &owner, &old).is_err()) || !replaced {
        return JObject::null().into_raw();
    }
    env.new_local_ref(old.as_obj()).map_or_else(|_| JObject::null().into_raw(), JObject::into_raw)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPictureCache_removeEntry(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jlong,
    owner: JObject<'_>,
    key: JString<'_>,
) -> jobject {
    let key = if key.is_null() {
        None
    } else {
        match key_chars(&env, &key) {
            Ok(key) => Some(key),
            Err(_) => return JObject::null().into_raw(),
        }
    };
    let Some((Some(old), frames)) = rust_cache(&mut env, id, |cache| {
        (cache.remove(key.as_ref().map(|key| key.to_bytes())), cache.frames)
    }) else {
        return JObject::null().into_raw();
    };
    if frames && retire(&mut env, &owner, &old).is_err() {
        return JObject::null().into_raw();
    }
    env.new_local_ref(old.as_obj()).map_or_else(|_| JObject::null().into_raw(), JObject::into_raw)
}

fn drain(
    env: &mut JNIEnv<'_>,
    owner: Option<&JObject<'_>>,
    entries: VecDeque<Entry<Vec<u8>, GlobalRef>>,
) {
    let mut failure: Option<JThrowable<'_>> = None;
    for entry in entries {
        let result = match owner {
            Some(host) => retire(env, host, &entry.value),
            None => env.call_method(entry.value.as_obj(), "readerRelease", "()V", &[]).map(|_| ()),
        };
        if result.is_err()
            && env.exception_check().unwrap_or(false)
            && let Ok(exception) = env.exception_occurred()
        {
            let _ = env.exception_clear();
            if failure.is_none() {
                failure = Some(exception);
            } else {
                let _ = env.delete_local_ref(exception);
            }
        }
    }
    if let Some(exception) = failure {
        let _ = env.throw(exception);
    }
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPictureCache_clear(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jlong,
    owner: JObject<'_>,
) {
    // AO.n is exactly the base cache type, whose eviction method is empty.
    // Only AO.o owns frame retains and needs the Android release callback.
    if let Some((entries, true)) = rust_cache(&mut env, id, |cache| (cache.clear(), cache.frames)) {
        drain(&mut env, Some(&owner), entries);
    }
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPictureCache_size(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jlong,
) -> jint {
    rust_cache(&mut env, id, |cache| cache.len() as i32).unwrap_or(0)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPictureCache_limit(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jlong,
    limit: jint,
) {
    rust_cache(&mut env, id, |cache| cache.limit = limit);
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPictureCache_dispose(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jlong,
) {
    let removed = registry().caches.remove(&id);
    if let Some(mut cache) = removed && cache.frames {
        let entries = cache.clear();
        drain(&mut env, None, entries);
    }
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPictureCache_counts(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    id: jlong,
) -> jlongArray {
    let Some(counts) = rust_cache(&mut env, id, |cache| cache.counts) else {
        return std::ptr::null_mut();
    };
    let Ok(array) = env.new_long_array(counts.len() as i32) else {
        return std::ptr::null_mut();
    };
    if env.set_long_array_region(&array, 0, &counts).is_err() {
        return std::ptr::null_mut();
    }
    array.into_raw()
}

#[cfg(test)]
mod tests {
    use super::Cache;

    #[test]
    fn thumbnail_budget_evicts_oldest_on_bytes_before_the_item_limit() {
        let mut budget = super::ThumbnailBudget::new(5, 100);
        assert!(budget.put(1, 31).is_empty());
        assert!(budget.put(2, 40).is_empty());
        budget.touch(1);
        assert_eq!(budget.put(3, 65), [2]);
        assert_eq!(budget.bytes, 96);
        assert_eq!(budget.put(4, 101), [1,3,4]);
        assert_eq!(budget.bytes, 0);
    }

    #[test]
    fn hit_and_replacement_move_to_tail_and_clear_retires_in_order() {
        let mut cache = Cache::new(3, false);
        for (key, value) in [(b"a", 1), (b"b", 2), (b"c", 3)] {
            assert_eq!(cache.put(key, value), Ok((false, None)));
        }
        assert_eq!(cache.get(b"a"), Some(&1));
        assert_eq!(cache.put(b"d", 4), Ok((false, Some(2))));
        assert_eq!(cache.put(b"c", 5), Ok((true, Some(3))));
        assert_eq!(cache.remove(Some(b"x")), None);
        assert_eq!(cache.clear().into_iter().map(|e| e.value).collect::<Vec<_>>(), [1, 4, 5]);
        assert_eq!(cache.counts, [1, 0, 5, 5]);
    }

    #[test]
    fn changing_capacity_does_not_evict_until_a_new_put() {
        let mut cache = Cache::new(3, false);
        cache.put(b"a", 1).unwrap();
        cache.put(b"b", 2).unwrap();
        cache.limit = 0;
        assert_eq!(cache.put(b"b", 3), Ok((true, Some(2))));
        assert_eq!(cache.put(b"c", 4), Ok((false, Some(1))));
        assert_eq!(cache.remove(None), Some(3));
        assert_eq!(cache.remove(None), Some(4));
    }
}
