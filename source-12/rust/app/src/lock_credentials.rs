//! Versioned credentials for the existing pattern and PIN settings.
use jni::{
    JNIEnv,
    objects::{JByteArray, JClass, JString},
    sys::{jboolean, jstring},
};
use sha2::{Digest, Sha256};
use std::ptr::null_mut;

const ROUNDS: usize = 120_000;
const SALT_BYTES: usize = 16;

fn derive(input: &[u8], salt: &[u8; SALT_BYTES]) -> [u8; 32] {
    // One block of PBKDF2-HMAC-SHA256. Keep the initialized HMAC states
    // outside the loop. SHA-256 digests fit within its 64-byte block.
    let hashed_key: [u8; 32];
    let key = if input.len() > 64 {
        hashed_key = Sha256::digest(input).into();
        &hashed_key[..]
    } else {
        input
    };
    let mut ipad = [0x36; 64];
    let mut opad = [0x5c; 64];
    for (i, byte) in key.iter().enumerate() {
        ipad[i] ^= byte;
        opad[i] ^= byte;
    }
    let inner = Sha256::new_with_prefix(ipad);
    let outer = Sha256::new_with_prefix(opad);
    let hmac = |data: &[u8]| -> [u8; 32] {
        let mut i = inner.clone();
        i.update(data);
        let mut o = outer.clone();
        o.update(i.finalize());
        o.finalize().into()
    };
    let mut salt_block = [0; SALT_BYTES + 4];
    salt_block[..SALT_BYTES].copy_from_slice(salt);
    salt_block[SALT_BYTES + 3] = 1;
    let mut u = hmac(&salt_block);
    let mut result = u;
    for _ in 1..ROUNDS {
        u = hmac(&u);
        for (out, byte) in result.iter_mut().zip(u) {
            *out ^= byte;
        }
    }
    result
}

fn equal(left: &[u8], right: &[u8]) -> bool {
    left.len() == right.len()
        && left.iter().zip(right).fold(0, |diff, (a, b)| diff | (a ^ b)) == 0
}

fn mode(input: &str) -> Option<char> {
    if input.is_empty() {
        None
    } else if input.bytes().all(|b| b.is_ascii_digit()) {
        Some('0')
    } else if input.len() >= 2 && input.len() <= 9 && input.bytes().all(|b| matches!(b, b'a'..=b'i')) {
        Some('a')
    } else {
        None
    }
}

fn hex(bytes: &[u8]) -> String {
    const HEX: &[u8] = b"0123456789abcdef";
    let mut text = String::with_capacity(bytes.len() * 2);
    for b in bytes {
        text.push(HEX[usize::from(b >> 4)] as char);
        text.push(HEX[usize::from(b & 15)] as char);
    }
    text
}

fn parse_hex<const N: usize>(value: &str) -> Option<[u8; N]> {
    if value.len() != N * 2 { return None; }
    let mut result = [0; N];
    for (out, digits) in result.iter_mut().zip(value.as_bytes().chunks_exact(2)) {
        *out = ((char::from(digits[0]).to_digit(16)? as u8) << 4)
            | (char::from(digits[1]).to_digit(16)? as u8);
    }
    Some(result)
}

pub(crate) fn stored(input: &str, salt: &[u8; SALT_BYTES]) -> Option<String> {
    // The first character retains the original Android preference mode test.
    let mode = mode(input)?;
    let hash = derive(input.as_bytes(), salt);
    Some(format!("{mode}$1${}${}", hex(salt), hex(&hash)))
}

pub(crate) fn matches(expected: &str, input: &str) -> bool {
    if !expected.contains('$') {
        // Coexist with installed pre-12.1.4 preferences. Never treat a
        // corrupted versioned hash as an unversioned credential.
        return !expected.is_empty() && equal(expected.as_bytes(), input.as_bytes());
    }
    let mut fields = expected.split('$');
    let Some(mode) = mode(input) else { return false; };
    let (Some(expected_mode), Some("1"), Some(salt), Some(hash), None) =
        (fields.next(), fields.next(), fields.next(), fields.next(), fields.next())
    else { return false; };
    if expected_mode.len() != 1 || !expected_mode.starts_with(mode) { return false; }
    let (Some(salt), Some(hash)) = (parse_hex::<SALT_BYTES>(salt), parse_hex::<32>(hash))
    else { return false; };
    equal(&hash, &derive(input.as_bytes(), &salt))
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_LockCredentials_nativeStore(
    mut env: JNIEnv<'_>, _: JClass<'_>, input: JString<'_>, salt: JByteArray<'_>,
) -> jstring {
    let result = (|| {
        let input: String = env.get_string(&input).ok()?.into();
        let salt: [u8; SALT_BYTES] = env.convert_byte_array(salt).ok()?.try_into().ok()?;
        env.new_string(stored(&input, &salt)?).ok()
    })();
    result.map_or(null_mut(), JString::into_raw)
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_LockCredentials_nativeMatches(
    mut env: JNIEnv<'_>, _: JClass<'_>, expected: JString<'_>, input: JString<'_>,
) -> jboolean {
    (|| {
        let expected: String = env.get_string(&expected).ok()?.into();
        let input: String = env.get_string(&input).ok()?.into();
        Some(matches(&expected, &input))
    })().unwrap_or(false).into()
}
