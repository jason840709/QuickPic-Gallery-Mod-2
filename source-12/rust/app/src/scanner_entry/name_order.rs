//! Sort legacy filename keys in one native transaction. Android supplies
//! locale keys. Numeric mode accepts lists with identical non-digit parts.
use super::jni_support::{Failure, Result, reserve};
use super::kernel::boundary;
use jni::JNIEnv;
use jni::objects::{JByteArray, JClass, JIntArray};
use jni::sys::{jboolean, jint, jintArray};
use std::cmp::{Ordering, Reverse};
use std::ptr;

#[derive(Clone, Copy)]
struct Key<'a> {
    locale: &'a [u8],
    utf16: &'a [u8],
}

impl Key<'_> {
    fn compare(&self, other: &Self) -> Ordering {
        self.locale
            .cmp(other.locale)
            .then_with(|| self.utf16.cmp(other.utf16))
    }
}

struct Row<'a> {
    pin: jint,
    name: Key<'a>,
    path: Key<'a>,
}

fn take_key<'a>(remaining: &mut &'a [u8], start: &mut usize, ends: &[jint]) -> Result<Key<'a>> {
    let middle = usize::try_from(ends[0]).map_err(|_| Failure::Internal)?;
    let end = usize::try_from(ends[1]).map_err(|_| Failure::Internal)?;
    let locale = remaining
        .split_at_checked(middle.checked_sub(*start).ok_or(Failure::Internal)?)
        .ok_or(Failure::Internal)?;
    let text_len = end.checked_sub(middle).ok_or(Failure::Internal)?;
    let utf16 = locale
        .1
        .split_at_checked(text_len)
        .ok_or(Failure::Internal)?;
    if !text_len.is_multiple_of(2) {
        return Err(Failure::Internal);
    }
    *remaining = utf16.1;
    *start = end;
    Ok(Key {
        locale: locale.0,
        utf16: utf16.0,
    })
}

fn rows<'a>(mut bytes: &'a [u8], ends: &[jint]) -> Result<Vec<Row<'a>>> {
    if !ends.len().is_multiple_of(5) {
        return Err(Failure::Internal);
    }
    let mut rows = Vec::new();
    reserve(&mut rows, ends.len() / 5)?;
    let mut start = 0;
    for row in ends.chunks_exact(5) {
        rows.push(Row {
            pin: row[0],
            name: take_key(&mut bytes, &mut start, &row[1..3])?,
            path: take_key(&mut bytes, &mut start, &row[3..5])?,
        });
    }
    if !bytes.is_empty() {
        return Err(Failure::Internal);
    }
    Ok(rows)
}

pub(super) type Rank = (i64, Reverse<usize>);

pub(super) fn rank_digits(digits: impl ExactSizeIterator<Item = u16>) -> Option<Rank> {
    let width = digits.len();
    if width == 0 {
        return None;
    }
    let value = digits.into_iter().try_fold(0_i64, |value, unit| {
        if (48..=57).contains(&unit) {
            Some(value.wrapping_mul(10).wrapping_add(i64::from(unit - 48)))
        } else {
            None
        }
    })?;
    // Match Java's signed wrapping arithmetic and longer-run-first rule.
    Some((value, Reverse(width)))
}

fn leading_parts(text: &[u8]) -> (&[u8], &[u8], &[u8]) {
    let is_digit = |unit: &[u8]| unit[0] == 0 && unit[1].is_ascii_digit();
    let start = text
        .chunks_exact(2)
        .position(is_digit)
        .map_or(text.len(), |i| 2 * i);
    let end = start
        + 2 * text[start..]
            .chunks_exact(2)
            .take_while(|unit| is_digit(unit))
            .count();
    (&text[..start], &text[start..end], &text[end..])
}

struct Numbers {
    width: usize,
    ranks: Vec<Rank>,
}

impl Numbers {
    fn from_names<'a>(mut names: impl Iterator<Item = &'a [u8]>) -> Result<Option<Self>> {
        let Some(first) = names.next() else {
            return Ok(None);
        };
        let mut template = Vec::new();
        let mut rest = first;
        let tail = loop {
            let (literal, digits, following) = leading_parts(rest);
            if digits.is_empty() {
                break literal;
            }
            reserve(&mut template, 1)?;
            template.push(literal);
            rest = following;
        };
        let width = template.len();
        let mut ranks = Vec::new();
        for mut name in std::iter::once(first).chain(names) {
            reserve(&mut ranks, width)?;
            for expected in &template {
                let (literal, digits, rest) = leading_parts(name);
                if literal != *expected || digits.is_empty() {
                    return Ok(None);
                }
                let rank = rank_digits(digits.chunks_exact(2).map(|unit| u16::from(unit[1])))
                    .ok_or(Failure::Internal)?;
                ranks.push(rank);
                name = rest;
            }
            if name != tail {
                return Ok(None);
            }
        }
        Ok(Some(Self { width, ranks }))
    }

    fn compare(&self, left: usize, right: usize) -> Ordering {
        let (a, b) = (left * self.width, right * self.width);
        self.ranks[a..a + self.width].cmp(&self.ranks[b..b + self.width])
    }
}

fn order(
    rows: &[Row<'_>],
    folder: bool,
    descending: bool,
    natural: bool,
) -> Result<Option<Vec<jint>>> {
    let numbers = if natural {
        let Some(names) = Numbers::from_names(rows.iter().map(|row| row.name.utf16))? else {
            return Ok(None);
        };
        let paths = if folder {
            let Some(paths) = Numbers::from_names(rows.iter().map(|row| row.path.utf16))? else {
                return Ok(None);
            };
            Some(paths)
        } else {
            None
        };
        Some((names, paths))
    } else {
        None
    };
    let mut order = Vec::new();
    reserve(&mut order, rows.len())?;
    order.extend(0..rows.len() as jint);
    order.sort_unstable_by(|&left, &right| {
        let (a, b) = (left as usize, right as usize);
        let (one, two) = (&rows[a], &rows[b]);
        one.pin
            .cmp(&two.pin)
            .then_with(|| {
                let result = if let Some((names, paths)) = &numbers {
                    let by_name = names.compare(a, b);
                    if let Some(paths) = paths {
                        // Album path equality comes before the basename. Numeric
                        // overflow can make two differently written paths equal.
                        let by_path = paths.compare(a, b);
                        if by_path == Ordering::Equal {
                            by_path
                        } else {
                            by_name.then(by_path)
                        }
                    } else {
                        by_name
                    }
                } else {
                    one.name
                        .compare(&two.name)
                        .then_with(|| one.path.compare(&two.path))
                };
                if descending { result.reverse() } else { result }
            })
            .then_with(|| left.cmp(&right))
    });
    Ok(Some(order))
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustNameSort_order(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    bytes: JByteArray<'_>,
    ranges: JIntArray<'_>,
    folder: jboolean,
    descending: jboolean,
    natural: jboolean,
) -> jintArray {
    boundary(&mut env, ptr::null_mut(), |env, _| {
        let length = env.get_array_length(&ranges)? as usize;
        let mut ends = Vec::new();
        reserve(&mut ends, length)?;
        ends.resize(length, 0);
        env.get_int_array_region(&ranges, 0, &mut ends)?;
        // The final declared offset is the used length of Java's packed buffer.
        let used =
            usize::try_from(ends.last().copied().unwrap_or(0)).map_err(|_| Failure::Internal)?;
        if used > env.get_array_length(&bytes)? as usize {
            return Err(Failure::Internal);
        }
        let mut packed = Vec::new();
        reserve(&mut packed, used)?;
        packed.resize(used, 0_i8);
        env.get_byte_array_region(&bytes, 0, &mut packed)?;
        // SAFETY: JNI returns signed bytes. Both byte types have identical
        // alignment and accept every bit pattern. The view borrows packed.
        let unsigned =
            unsafe { std::slice::from_raw_parts(packed.as_ptr().cast::<u8>(), packed.len()) };
        let rows = rows(unsigned, &ends)?;
        let Some(order) = order(&rows, folder != 0, descending != 0, natural != 0)? else {
            return Ok(ptr::null_mut());
        };
        let array = env.new_int_array(order.len() as jint)?;
        env.set_int_array_region(&array, 0, &order)?;
        Ok(array.into_raw())
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    fn utf16(value: &str) -> Vec<u8> {
        value.encode_utf16().flat_map(u16::to_be_bytes).collect()
    }

    #[test]
    fn numeric_ranks_match_signed_overflow_and_width() {
        let names = [
            "書2圖9",
            "書02圖9",
            "書10圖3",
            "書18446744073709551618圖9",
            "書9223372036854775808圖0",
        ]
        .map(utf16);
        let keys = Numbers::from_names(names.iter().map(Vec::as_slice))
            .unwrap()
            .unwrap();
        assert_eq!(keys.compare(0, 1), Ordering::Greater);
        assert_eq!(keys.compare(1, 2), Ordering::Less);
        assert_eq!(keys.compare(3, 1), Ordering::Less);
        assert_eq!(keys.compare(4, 3), Ordering::Less);
    }

    #[test]
    fn numeric_variation_requiring_android_collation_falls_back() {
        for names in [["頁2a", "頁3b"], ["頁2", "頁"], ["頁2", "頁２"]] {
            let rows = names.map(utf16);
            assert!(
                Numbers::from_names(rows.iter().map(Vec::as_slice))
                    .unwrap()
                    .is_none()
            );
        }
    }
}
