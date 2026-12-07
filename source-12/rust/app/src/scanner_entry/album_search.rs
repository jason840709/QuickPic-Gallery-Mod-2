//! Search the live Android album list with Rust's existing date cache.
//! A cache miss, unusual path, or custom File subclass leaves the search to Android.
use super::jni_support::{Failure, Result, units};
use super::kernel::boundary;
use crate::dates::{cached_album_dates, ordinary_absolute};
use jni::JNIEnv;
use jni::objects::{GlobalRef, JClass, JFieldID, JMethodID, JObject, JStaticMethodID, JString};
use jni::signature::{Primitive, ReturnType};
use jni::sys::{jint, jlong, jvalue};
use quickpic_date_sort::port::search_indexed_by;
use std::cmp::Ordering;
use std::sync::OnceLock;

const FALLBACK: jlong = jlong::MIN;

struct Methods {
    album: GlobalRef,
    date_sort: GlobalRef,
    flags: JFieldID,
    kind: JFieldID,
    path: JMethodID,
    size: JMethodID,
    item: JMethodID,
    equals_ignore_case: JMethodID,
    compare_names: JStaticMethodID,
}

fn methods(env: &mut JNIEnv<'_>) -> Result<&'static Methods> {
    static CACHE: OnceLock<Methods> = OnceLock::new();
    if let Some(methods) = CACHE.get() {
        return Ok(methods);
    }
    let album = env.find_class("com/alensw/a/e")?;
    let sort = env.find_class("com/alensw/jni/DateSort")?;
    let list = env.find_class("java/util/ArrayList")?;
    let string = env.find_class("java/lang/String")?;
    let candidate = Methods {
        flags: env.get_field_id(&album, "d", "I")?,
        kind: env.get_field_id(&album, "g", "I")?,
        path: env.get_method_id(&album, "getPath", "()Ljava/lang/String;")?,
        size: env.get_method_id(&list, "size", "()I")?,
        item: env.get_method_id(&list, "get", "(I)Ljava/lang/Object;")?,
        equals_ignore_case: env.get_method_id(&string, "equalsIgnoreCase", "(Ljava/lang/String;)Z")?,
        compare_names: env.get_static_method_id(
            &sort, "compareNames", "(Ljava/lang/String;Ljava/lang/String;)I",
        )?,
        album: env.new_global_ref(album)?,
        date_sort: env.new_global_ref(sort)?,
    };
    Ok(CACHE.get_or_init(|| candidate))
}

fn album_key<'local>(
    env: &mut JNIEnv<'local>,
    methods: &Methods,
    item: &JObject<'_>,
) -> Result<Option<(bool, JString<'local>)>> {
    if item.is_null() {
        return Ok(None);
    }
    let class = env.get_object_class(item)?;
    let class = env.auto_local(class);
    if !env.is_same_object(&class, methods.album.as_obj())? {
        return Ok(None);
    }
    let int = ReturnType::Primitive(Primitive::Int);
    let flags = env.get_field_unchecked(item, methods.flags, int.clone())?.i()?;
    let kind = env.get_field_unchecked(item, methods.kind, int)?.i()?;
    let pin = (flags >> 8) & 15;
    // SAFETY: the receiver is exactly the pinned album class. The inherited
    // File getter takes no arguments and returns a String.
    let path = unsafe {
        env.call_method_unchecked(item, methods.path, ReturnType::Object, &[])?
    }.l()?;
    Ok(Some((pin == 1 || (pin == 0 && kind == 2), JString::from(path))))
}

fn equal_paths(
    env: &mut JNIEnv<'_>,
    methods: &Methods,
    left: (&JString<'_>, &[u16]),
    right: (&JString<'_>, &[u16]),
) -> Result<bool> {
    if left.1.len() != right.1.len() {
        return Ok(false);
    }
    if left.1.iter().chain(right.1).all(|unit| *unit < 128) {
        return Ok(left.1.iter().zip(right.1)
            .all(|(&a, &b)| (a as u8).eq_ignore_ascii_case(&(b as u8))));
    }
    // SAFETY: both strings are live in the current frame and this ID matches
    // String.equalsIgnoreCase(String). Android handles all non-ASCII folds.
    Ok(unsafe {
        env.call_method_unchecked(
            left.0, methods.equals_ignore_case, ReturnType::Primitive(Primitive::Boolean),
            &[jvalue { l: right.0.as_raw() }],
        )?
    }.z()?)
}

fn cached_order(left: &[u16], right: &[u16], created: bool) -> Result<Option<Ordering>> {
    cached_album_dates(left, right, created)
        .map(|pair| pair.map(|(a, b)| a.cmp(&b)))
        .map_err(|_| Failure::Internal)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustDateSort_searchFolder(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    list: JObject<'_>,
    wanted: JObject<'_>,
    mode: jint,
) -> jlong {
    boundary(&mut env, FALLBACK, |env, _| {
        if !(0..4).contains(&mode) {
            return Ok(FALLBACK);
        }
        let methods = methods(env)?;
        let Some((wanted_pinned, wanted_name)) = album_key(env, methods, &wanted)? else {
            return Ok(FALLBACK);
        };
        let wanted_name = env.auto_local(wanted_name);
        let mut wanted_path = Vec::new();
        units(env, &wanted_name, &mut wanted_path)?;
        if !ordinary_absolute(&wanted_path) {
            return Ok(FALLBACK);
        }
        // SAFETY: the private Java wrapper accepts only exact ArrayList instances.
        let length = unsafe {
            env.call_method_unchecked(&list, methods.size, ReturnType::Primitive(Primitive::Int), &[])?
        }.i()?;
        let mut path = Vec::new();
        let compare = |index: usize| -> std::result::Result<i32, Option<Failure>> {
            // SAFETY: same checked ArrayList receiver, and the index is within the captured size.
            let item = unsafe {
                env.call_method_unchecked(
                    &list, methods.item, ReturnType::Object, &[jvalue { i: index as jint }],
                ).map_err(|error| Some(error.into()))?
            }.l().map_err(|error| Some(error.into()))?;
            let item = env.auto_local(item);
            if env.is_same_object(&item, &wanted).map_err(|error| Some(error.into()))? {
                return Ok(0);
            }
            let (pinned, name) = album_key(env, methods, &item).map_err(Some)?.ok_or(None)?;
            let name = env.auto_local(name);
            if pinned != wanted_pinned {
                return Ok(if pinned { -1 } else { 1 });
            }
            units(env, &name, &mut path).map_err(Some)?;
            if !ordinary_absolute(&path) {
                return Err(None);
            }
            if equal_paths(env, methods, (&name,&path), (&wanted_name,&wanted_path)).map_err(Some)? {
                return Ok(0);
            }
            let order = cached_order(&path, &wanted_path, (mode & 2) != 0).map_err(Some)?.ok_or(None)?;
            let comparison = match order {
                Ordering::Less => -1,
                Ordering::Greater => 1,
                Ordering::Equal => {
                    let sort: &JClass<'_> = methods.date_sort.as_obj().into();
                    // SAFETY: cached DateSort static comparison uses the original Android
                    // collation. The two name strings are live in this JNI frame.
                    unsafe {
                        env.call_static_method_unchecked(
                            sort, methods.compare_names, ReturnType::Primitive(Primitive::Int),
                            &[jvalue { l: name.as_raw() }, jvalue { l: wanted_name.as_raw() }],
                        ).map_err(|error| Some(error.into()))?
                    }.i().map_err(|error| Some(error.into()))?
                }
            };
            Ok(if mode & 1 != 0 { comparison.wrapping_neg() } else { comparison })
        };
        match search_indexed_by(length, compare) {
            Ok(index) => Ok(jlong::from(index)),
            Err(None) => Ok(FALLBACK),
            Err(Some(error)) => Err(error),
        }
    })
}
