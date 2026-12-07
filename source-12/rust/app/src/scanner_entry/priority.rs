//! Own the traversal queue and stable ranking for original Android File handles.
use super::jni_support::{Failure, Result, reserve};
use super::kernel::boundary;
use jni::JNIEnv;
use jni::objects::{GlobalRef, JCharArray, JClass, JLongArray, JObjectArray};
use jni::sys::{jboolean, jint, jintArray, jlong, jobject};
use quickpic_scan_priority::port::{Ranked, pop_ranked, push_ranked, sorted};
use std::collections::HashMap;
use std::ptr;
use std::sync::{Mutex, MutexGuard, OnceLock};

#[derive(Default)]
struct Traversals {
    next: jlong,
    queues: HashMap<jlong, Vec<Ranked<GlobalRef>>>,
}

fn traversals() -> Result<MutexGuard<'static, Traversals>> {
    static STATE: OnceLock<Mutex<Traversals>> = OnceLock::new();
    STATE
        .get_or_init(Mutex::default)
        .lock()
        .map_err(|_| Failure::Internal)
}

fn keys(
    env: &mut JNIEnv<'_>,
    files: &JObjectArray<'_>,
    metadata: &JLongArray<'_>,
    paths: &JCharArray<'_>,
    native_dates: bool,
) -> Result<Vec<Ranked<usize>>> {
    let len = env.get_array_length(metadata)? as usize;
    let count = env.get_array_length(files)? as usize;
    if !len.is_multiple_of(4) || len / 4 != count {
        return Err(Failure::Internal);
    }
    let mut source = Vec::new();
    reserve(&mut source, len)?;
    source.resize(len, 0);
    env.get_long_array_region(metadata, 0, &mut source)?;
    let path_len = env.get_array_length(paths)? as usize;
    let mut packed = Vec::new();
    reserve(&mut packed, path_len)?;
    packed.resize(path_len, 0);
    env.get_char_array_region(paths, 0, &mut packed)?;

    if native_dates {
        crate::dates::fill_priority_dates(env, files, &packed, &mut source).map_err(|error| {
            crate::dates::raise_error(env, error);
            Failure::Java
        })?;
    }
    let mut result = Vec::new();
    reserve(&mut result, count)?;
    let mut offset = 0usize;
    for (index, key) in source.chunks_exact(4).enumerate() {
        let length = usize::try_from(key[3]).map_err(|_| Failure::Internal)?;
        let end = offset.checked_add(length).ok_or(Failure::Internal)?;
        let units = packed.get(offset..end).ok_or(Failure::Internal)?;
        // Keep UTF-16 ordering, including unpaired surrogates and supplementary characters.
        let mut path = Vec::new();
        reserve(&mut path, length)?;
        path.extend_from_slice(units);
        result.push(Ranked {
            file: index,
            recent: key[0] != 0,
            time: key[1].max(key[2]),
            path,
        });
        offset = end;
    }
    if offset != packed.len() {
        return Err(Failure::Internal);
    }
    Ok(result)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScanPriority_open(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
) -> jlong {
    boundary(&mut env, 0, |_, _| {
        let mut state = traversals()?;
        let handle = state.next.checked_add(1).ok_or(Failure::Internal)?;
        state
            .queues
            .try_reserve(1)
            .map_err(|_| Failure::Allocation)?;
        state.queues.insert(handle, Vec::new());
        state.next = handle;
        Ok(handle)
    })
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScanPriority_add(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
    files: JObjectArray<'_>,
    metadata: JLongArray<'_>,
    paths: JCharArray<'_>,
    native_dates: jboolean,
) -> jint {
    boundary(&mut env, 0, |env, _| {
        let keys = keys(env, &files, &metadata, &paths, native_dates != 0)?;
        let mut items = Vec::new();
        reserve(&mut items, keys.len())?;
        for key in keys {
            let file = env.get_object_array_element(&files, key.file as jint)?;
            let file = env.auto_local(file);
            items.push(Ranked {
                file: env.new_global_ref(&file)?,
                recent: key.recent,
                time: key.time,
                path: key.path,
            });
        }
        let mut state = traversals()?;
        let heap = state.queues.get_mut(&handle).ok_or(Failure::Internal)?;
        let count = heap
            .len()
            .checked_add(items.len())
            .ok_or(Failure::Allocation)?;
        let count = jint::try_from(count).map_err(|_| Failure::Allocation)?;
        // Reserve before mutation; the heap does no JNI work and cannot grow inside push.
        reserve(heap, items.len())?;
        for item in items {
            push_ranked(heap, item).map_err(|_| Failure::Allocation)?;
        }
        Ok(count)
    })
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScanPriority_take(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) -> jobject {
    boundary(&mut env, ptr::null_mut(), |env, _| {
        let file = {
            let state = traversals()?;
            let heap = state.queues.get(&handle).ok_or(Failure::Internal)?;
            heap.first().map(|rank| rank.file.clone())
        };
        let Some(file) = file else {
            return Ok(ptr::null_mut());
        };
        let local = env.new_local_ref(file.as_obj())?;
        // The Java adapter serializes all operations on this handle. If the
        // VM cannot allocate the local reference above, the heap is unchanged.
        let removed = {
            let mut state = traversals()?;
            let heap = state.queues.get_mut(&handle).ok_or(Failure::Internal)?;
            pop_ranked(heap).ok_or(Failure::Internal)?
        };
        drop(removed);
        Ok(local.into_raw())
    })
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScanPriority_close(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    handle: jlong,
) {
    boundary(&mut env, (), |_, _| {
        let removed = traversals()?.queues.remove(&handle);
        // Global Java references are released on the attached thread, outside the lock.
        drop(removed);
        Ok(())
    });
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustScanPriority_permutation(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    files: JObjectArray<'_>,
    metadata: JLongArray<'_>,
    paths: JCharArray<'_>,
    native_dates: jboolean,
) -> jintArray {
    boundary(&mut env, ptr::null_mut(), |env, _| {
        let keys = keys(env, &files, &metadata, &paths, native_dates != 0)?;
        let indices = sorted(&keys).map_err(|_| Failure::Allocation)?;
        let mut values = Vec::new();
        reserve(&mut values, indices.len())?;
        values.extend(indices.into_iter().map(|index| index as jint));
        let array = env.new_int_array(values.len() as jint)?;
        env.set_int_array_region(&array, 0, &values)?;
        Ok(array.into_raw())
    })
}
