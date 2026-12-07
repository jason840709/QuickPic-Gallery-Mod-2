//! Batch display date ordering. Android resolves storage/provider metadata and
//! handles filename collation inside the tie groups returned by Rust.
use super::jni_support::{Failure, Result, reserve};
use super::kernel::boundary;
use super::name_order::{Rank, rank_digits};
use jni::JNIEnv;
use jni::objects::{JCharArray, JClass, JIntArray, JLongArray};
use jni::sys::{jboolean, jint, jintArray};
use quickpic_date_sort::port::date_order;
use std::cmp::Ordering;
use std::ptr;

fn permutation(keys: &[i64], descending: bool) -> Result<Vec<jint>> {
    let compare = |left: jint, right: jint| {
        let left = left as usize * 2;
        let right = right as usize * 2;
        keys[left].cmp(&keys[right]).then_with(|| {
            let value = date_order(keys[left + 1], keys[right + 1]);
            (if descending { -value } else { value }).cmp(&0)
        })
    };
    permutation_by(keys.len() / 2, compare)
}

fn ordered_indices(size: usize, compare: &impl Fn(jint, jint) -> Ordering) -> Result<Vec<jint>> {
    let mut order = Vec::new();
    reserve(&mut order, size)?;
    order.extend(0..size as jint);
    order.sort_unstable_by(|a, b| compare(*a, *b).then_with(|| a.cmp(b)));
    Ok(order)
}

fn permutation_by(size: usize, compare: impl Fn(jint, jint) -> Ordering) -> Result<Vec<jint>> {
    let mut order = ordered_indices(size, &compare)?;
    // Each trailing pair identifies a tie range for the original Android comparator.
    let mut start = 0;
    while start < size {
        let mut end = start + 1;
        while end < size && compare(order[start], order[end]) == Ordering::Equal {
            end += 1;
        }
        if end - start > 1 {
            reserve(&mut order, 2)?;
            order.extend([start as jint, end as jint]);
        }
        start = end;
    }
    Ok(order)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustDateSort_order(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    keys: JLongArray<'_>,
    descending: jboolean,
) -> jintArray {
    boundary(&mut env, ptr::null_mut(), |env, _| {
        let snapshot = read_keys(env, &keys)?;
        write_order(env, &snapshot, descending != 0)
    })
}

fn read_keys(env: &JNIEnv<'_>, keys: &JLongArray<'_>) -> Result<Vec<i64>> {
    let len = env.get_array_length(keys)? as usize;
    if !len.is_multiple_of(2) {
        return Err(Failure::Internal);
    }
    read_values(env, keys, len)
}

fn read_values(env: &JNIEnv<'_>, values: &JLongArray<'_>, len: usize) -> Result<Vec<i64>> {
    let mut snapshot = Vec::new();
    reserve(&mut snapshot, len)?;
    snapshot.resize(len, 0);
    env.get_long_array_region(values, 0, &mut snapshot)?;
    Ok(snapshot)
}

fn metric_span_safe(values: &[i64], narrow: bool) -> bool {
    let Some((&first, rest)) = values.split_first() else {
        return false;
    };
    let (min, max) = rest.iter().fold((first, first), |(min, max), &value| {
        (min.min(value), max.max(value))
    });
    // The original comparators subtract the operands. Local rows also narrow
    // sizes to int. In an unsafe span their results need not form a total order.
    let limit = if narrow { i32::MAX as i64 } else { i64::MAX };
    max.checked_sub(min).is_some_and(|span| span <= limit)
}

fn metric_order(values: &[i64], descending: bool, narrow: bool) -> Result<Option<Vec<jint>>> {
    if !metric_span_safe(values, narrow) {
        return Ok(None);
    }
    permutation_by(values.len(), |left, right| {
        let result = values[left as usize].cmp(&values[right as usize]);
        if descending { result.reverse() } else { result }
    })
    .map(Some)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustDateSort_orderMetric(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    values: JLongArray<'_>,
    descending: jboolean,
    narrow: jboolean,
) -> jintArray {
    boundary(&mut env, ptr::null_mut(), |env, _| {
        let values = read_values(env, &values, env.get_array_length(&values)? as usize)?;
        let Some(order) = metric_order(&values, descending != 0, narrow != 0)? else {
            return Ok(ptr::null_mut());
        };
        write_permutation(env, &order)
    })
}

fn numbered_metric_order(
    values: &[i64],
    packed: &[u16],
    ends: &[jint],
    descending: bool,
) -> Result<Option<Vec<jint>>> {
    if ends.len() != values.len() || !metric_span_safe(values, true) {
        return Ok(None);
    }
    let mut ranks: Vec<Rank> = Vec::new();
    reserve(&mut ranks, ends.len())?;
    let mut start = 0;
    for stop in ends.iter().copied() {
        let stop = usize::try_from(stop).map_err(|_| Failure::Internal)?;
        let Some(digits) = packed.get(start..stop) else {
            return Ok(None);
        };
        let Some(rank) = rank_digits(digits.iter().copied()) else {
            return Ok(None);
        };
        ranks.push(rank);
        start = stop;
    }
    if start != packed.len() {
        return Ok(None);
    }
    ordered_indices(values.len(), &|left: jint, right: jint| {
        let (a, b) = (left as usize, right as usize);
        let order = values[a]
            .cmp(&values[b])
            .then_with(|| ranks[a].cmp(&ranks[b]));
        if descending { order.reverse() } else { order }
    })
    .map(Some)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustDateSort_orderNumberedMetric(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    values: JLongArray<'_>,
    digits: JCharArray<'_>,
    ends: JIntArray<'_>,
    descending: jboolean,
) -> jintArray {
    boundary(&mut env, ptr::null_mut(), |env, _| {
        let count = env.get_array_length(&values)? as usize;
        if count != env.get_array_length(&ends)? as usize {
            return Ok(ptr::null_mut());
        }
        let values = read_values(env, &values, count)?;
        let mut offsets = Vec::new();
        reserve(&mut offsets, count)?;
        offsets.resize(count, 0);
        env.get_int_array_region(&ends, 0, &mut offsets)?;
        let length = env.get_array_length(&digits)? as usize;
        let mut text = Vec::new();
        reserve(&mut text, length)?;
        text.resize(length, 0);
        env.get_char_array_region(&digits, 0, &mut text)?;
        let Some(order) = numbered_metric_order(&values, &text, &offsets, descending != 0)? else {
            return Ok(ptr::null_mut());
        };
        write_permutation(env, &order)
    })
}

fn write_order(env: &JNIEnv<'_>, keys: &[i64], descending: bool) -> Result<jintArray> {
    write_permutation(env, &permutation(keys, descending)?)
}

fn write_permutation(env: &JNIEnv<'_>, order: &[jint]) -> Result<jintArray> {
    let len = jint::try_from(order.len()).map_err(|_| Failure::Allocation)?;
    let array = env.new_int_array(len)?;
    env.set_int_array_region(&array, 0, order)?;
    Ok(array.into_raw())
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustDateSort_orderCached(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    groups: JLongArray<'_>,
    paths: JCharArray<'_>,
    ends: JIntArray<'_>,
    created: jboolean,
    descending: jboolean,
) -> jintArray {
    boundary(&mut env, ptr::null_mut(), |env, _| {
        let mut keys = read_keys(env, &groups)?;
        let count = env.get_array_length(&ends)? as usize;
        if count != keys.len() / 2 {
            return Err(Failure::Internal);
        }
        let mut offsets = Vec::new();
        reserve(&mut offsets, count)?;
        offsets.resize(count, 0);
        env.get_int_array_region(&ends, 0, &mut offsets)?;
        let length = env.get_array_length(&paths)? as usize;
        let mut packed = Vec::new();
        reserve(&mut packed, length)?;
        packed.resize(length, 0);
        env.get_char_array_region(&paths, 0, &mut packed)?;
        if offsets.last().copied().unwrap_or(0) as usize != packed.len() {
            return Err(Failure::Internal);
        }
        let slices = offsets.into_iter().scan(0, |start, end| {
            let stop = end as usize;
            let path = packed.get(*start..stop);
            *start = stop;
            Some(path)
        });
        if !crate::dates::fill_cached_sort_dates(created != 0, &mut keys, slices)
            .map_err(|_| Failure::Internal)?
        {
            return Ok(ptr::null_mut());
        }
        write_order(env, &keys, descending != 0)
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn numbered_metrics_keep_date_priority_number_width_and_stability() {
        let digits: Vec<_> = "1002222".encode_utf16().collect();
        let ends = [2, 4, 5, 6, 7]; // 10, 02, 2, 2, 2
        let values = [4, 4, 4, 4, 3];
        assert_eq!(
            numbered_metric_order(&values, &digits, &ends, false).unwrap(),
            Some(vec![4, 1, 2, 3, 0])
        );
        assert_eq!(
            numbered_metric_order(&values, &digits, &ends, true).unwrap(),
            Some(vec![0, 2, 3, 1, 4])
        );
        let mut non_ascii = digits.clone();
        non_ascii[4] = '２' as u16;
        assert!(
            numbered_metric_order(&values, &non_ascii, &ends, false)
                .unwrap()
                .is_none()
        );
        assert!(
            numbered_metric_order(&[i32::MIN as i64, 0], &digits[..2], &[1, 2], false)
                .unwrap()
                .is_none()
        );
    }

    #[test]
    fn legacy_media_metrics_keep_ties_and_reject_wrapping_differences() {
        assert_eq!(
            metric_order(&[3, 1, 3, 2], true, true).unwrap(),
            Some(vec![0, 2, 3, 1, 0, 2])
        );
        assert_eq!(
            metric_order(&[0, i32::MAX as i64], false, true).unwrap(),
            Some(vec![0, 1])
        );
        assert!(metric_order(&[0, 1 << 32], false, true).unwrap().is_none());
        assert_eq!(
            metric_order(&[1 << 33, 0, 1 << 32], false, false).unwrap(),
            Some(vec![1, 2, 0])
        );
        assert!(
            metric_order(&[i64::MIN, i64::MAX], true, false)
                .unwrap()
                .is_none()
        );
    }

    #[test]
    fn pins_signed_dates_and_tie_ranges() {
        let keys = [1, 2, 0, i64::MIN, 1, 2, 0, i64::MAX, 0, i64::MAX, 1, 0];
        assert_eq!(
            permutation(&keys, false).unwrap(),
            [1, 3, 4, 5, 0, 2, 1, 3, 4, 6]
        );
        assert_eq!(
            permutation(&keys, true).unwrap(),
            [3, 4, 1, 0, 2, 5, 0, 2, 3, 5]
        );
    }
}
