//! Read the existing Integer folder index. Android opens and owns the descriptor.
use super::jni_support::{Failure, Result, reserve};
use super::kernel::boundary;
use jni::JNIEnv;
use jni::objects::{JCharArray, JClass, JIntArray, JValue};
use jni::sys::{jboolean, jint, jobject};
use quickpic_dates::port::{decode_modified_utf, write_utf};
use std::fs::File;
use std::io::{self, BufReader, Read};
use std::mem::ManuallyDrop;
use std::os::fd::FromRawFd;
use std::ptr;

const VERSION: i32 = 2;
const TYPE: [u16; 7] = [73, 110, 116, 101, 103, 101, 114];

#[derive(Default)]
struct Index {
    names: Vec<u16>,
    records: Vec<jint>,
    complete: bool,
}

fn int(input: &mut impl Read) -> io::Result<i32> {
    let mut bytes = [0; 4];
    input.read_exact(&mut bytes)?;
    Ok(i32::from_be_bytes(bytes))
}

fn text(input: &mut impl Read, encoded: &mut Vec<u8>, units: &mut Vec<u16>) -> Result<bool> {
    let mut length = [0; 2];
    if input.read_exact(&mut length).is_err() {
        return Ok(false);
    }
    let length = u16::from_be_bytes(length) as usize;
    encoded.clear();
    reserve(encoded, length)?;
    encoded.resize(length, 0);
    if input.read_exact(encoded).is_err() {
        return Ok(false);
    }
    // A larger encoded length is a safe bound for decoded code units.
    units.clear();
    reserve(units, length)?;
    Ok(decode_modified_utf(encoded, units).is_ok())
}

fn read_index(input: &mut impl Read) -> Result<Index> {
    let mut result = Index::default();
    let Ok(version) = int(input) else {
        return Ok(result);
    };
    let mut encoded = Vec::new();
    let mut units = Vec::new();
    if !text(input, &mut encoded, &mut units)? {
        return Ok(result);
    }
    // The original always reads the type tag, even for an unknown version.
    if version != VERSION || units != TYPE {
        result.complete = true;
        return Ok(result);
    }
    let Ok(count) = int(input) else {
        return Ok(result);
    };
    for _ in 0..count {
        if !text(input, &mut encoded, &mut units)? {
            return Ok(result);
        }
        let Ok(value) = int(input) else {
            return Ok(result);
        };
        if units.is_empty() {
            continue;
        }
        reserve(&mut result.names, units.len())?;
        reserve(&mut result.records, 2)?;
        result.names.extend_from_slice(&units);
        result.records.extend([units.len() as jint, value]);
    }
    result.complete = true;
    Ok(result)
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustFolderCache_read(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    fd: jint,
) -> jobject {
    boundary(&mut env, ptr::null_mut(), |env, _| {
        if fd < 0 {
            return Err(Failure::Internal);
        }
        // SAFETY: the driving Java ParcelFileDescriptor is open through this
        // synchronous call. ManuallyDrop prevents this view from closing it.
        let file = ManuallyDrop::new(unsafe { File::from_raw_fd(fd) });
        let decoded = read_index(&mut BufReader::new(&*file))?;
        let names_len = jint::try_from(decoded.names.len()).map_err(|_| Failure::Allocation)?;
        let records_len = jint::try_from(decoded.records.len()).map_err(|_| Failure::Allocation)?;
        let names = env.new_char_array(names_len)?;
        env.set_char_array_region(&names, 0, &decoded.names)?;
        let values = env.new_int_array(records_len)?;
        env.set_int_array_region(&values, 0, &decoded.records)?;
        let result = env.new_object(
            "com/alensw/jni/RustFolderCache$Index",
            "([C[IZ)V",
            &[
                JValue::Object(&names),
                JValue::Object(&values),
                JValue::Bool(decoded.complete as u8),
            ],
        )?;
        Ok(result.into_raw())
    })
}

fn write_all(fd: jint, mut bytes: &[u8]) -> bool {
    while !bytes.is_empty() {
        // SAFETY: the caller keeps the Java descriptor and this buffer alive.
        let written = unsafe { libc::write(fd, bytes.as_ptr().cast(), bytes.len()) };
        if written > 0 {
            bytes = &bytes[written as usize..];
        } else if written == 0 || io::Error::last_os_error().kind() != io::ErrorKind::Interrupted {
            return false;
        }
    }
    true
}

fn header(count: jint) -> [u8; 17] {
    let mut bytes = *b"\0\0\0\x02\0\x07Integer\0\0\0\0";
    bytes[13..].copy_from_slice(&count.to_be_bytes());
    bytes
}

fn write_records(fd: jint, names: &[u16], records: &[jint]) -> Result<bool> {
    if !records.len().is_multiple_of(2) {
        return Err(Failure::Internal);
    }
    let mut bytes = Vec::new();
    let mut offset = 0usize;
    for record in records.chunks_exact(2) {
        let length = usize::try_from(record[0]).map_err(|_| Failure::Internal)?;
        let end = offset.checked_add(length).ok_or(Failure::Internal)?;
        let key = names.get(offset..end).ok_or(Failure::Internal)?;
        if write_utf(&mut bytes, key).is_err() {
            // The original stream keeps the header and all earlier records.
            let _ = write_all(fd, &bytes);
            return Ok(false);
        }
        reserve(&mut bytes, 4)?;
        bytes.extend(record[1].to_be_bytes());
        offset = end;
    }
    if offset != names.len() {
        return Err(Failure::Internal);
    }
    Ok(write_all(fd, &bytes))
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustFolderCache_writeHeader(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    fd: jint,
    count: jint,
) -> jboolean {
    u8::from(fd >= 0 && count > 0 && write_all(fd, &header(count)))
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustFolderCache_writeRecords(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    fd: jint,
    names: JCharArray<'_>,
    records: JIntArray<'_>,
) -> jboolean {
    boundary(&mut env, 0, |env, _| {
        if fd < 0 {
            return Err(Failure::Internal);
        }
        let name_len = env.get_array_length(&names)? as usize;
        let record_len = env.get_array_length(&records)? as usize;
        let mut packed = Vec::new();
        reserve(&mut packed, name_len)?;
        packed.resize(name_len, 0);
        env.get_char_array_region(&names, 0, &mut packed)?;
        let mut values = Vec::new();
        reserve(&mut values, record_len)?;
        values.resize(record_len, 0);
        env.get_int_array_region(&records, 0, &mut values)?;
        Ok(u8::from(write_records(fd, &packed, &values)?))
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    fn integer_index(count: i32) -> Vec<u8> {
        let mut bytes = VERSION.to_be_bytes().to_vec();
        bytes.extend(b"\0\x07Integer");
        bytes.extend(count.to_be_bytes());
        bytes
    }

    #[test]
    fn preserves_utf16_signed_values_duplicates_and_ignores_tail() {
        let mut bytes = integer_index(3);
        let key = [0x00, 0x06, 0xed, 0xa0, 0x80, 0xc0, 0x80, b'x'];
        bytes.extend(key);
        bytes.extend(i32::MIN.to_be_bytes());
        bytes.extend([0, 0]);
        bytes.extend(100_i32.to_be_bytes());
        bytes.extend(key);
        bytes.extend((-1_i32).to_be_bytes());
        let expected = bytes.len();
        bytes.extend(b"trailing");
        let mut cursor = io::Cursor::new(bytes);
        let result = read_index(&mut cursor).unwrap();
        assert!(result.complete);
        assert_eq!(result.names, [0xd800, 0, 120, 0xd800, 0, 120]);
        assert_eq!(result.records, [3, i32::MIN, 3, -1]);
        assert_eq!(cursor.position(), expected as u64);
    }

    #[test]
    fn truncated_value_keeps_only_complete_prefix() {
        let mut bytes = integer_index(i32::MAX);
        bytes.extend(b"\0\x01a");
        bytes.extend(47_i32.to_be_bytes());
        bytes.extend(b"\0\x01b\0\0");
        let result = read_index(&mut bytes.as_slice()).unwrap();
        assert!(!result.complete);
        assert_eq!(result.names, [97]);
        assert_eq!(result.records, [1, 47]);
    }

    #[test]
    fn negative_count_and_wrong_version_remain_empty() {
        let mut bytes = integer_index(-1);
        let result = read_index(&mut bytes.as_slice()).unwrap();
        assert!(result.complete && result.records.is_empty());
        bytes[3] = 3;
        bytes.truncate(13);
        let result = read_index(&mut bytes.as_slice()).unwrap();
        assert!(result.complete && result.records.is_empty());
        bytes.truncate(12);
        let result = read_index(&mut bytes.as_slice()).unwrap();
        assert!(!result.complete);
    }
}
