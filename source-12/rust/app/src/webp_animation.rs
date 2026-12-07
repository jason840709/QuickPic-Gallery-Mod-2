//! Bounds-checked RIFF metadata parser. Android retains the compressed bytes and composites bitmaps.

use jni::JNIEnv;
use jni::objects::{JByteArray, JClass, ReleaseMode};
use jni::sys::jintArray;

const MAX_BYTES: usize = 64 * 1024 * 1024;
const MAX_PIXELS: i64 = 16 * 1024 * 1024;
const MAX_FRAMES: usize = 10_000;
const HEADER_WORDS: usize = 6;
const FRAME_WORDS: usize = 9;
type Result<T> = std::result::Result<T, &'static str>;
struct Chunk<'a> {
    tag: &'a [u8],
    payload: &'a [u8],
    next: usize,
}
fn le(bytes: &[u8]) -> u32 {
    bytes
        .iter()
        .rev()
        .fold(0, |value, &byte| value * 256 + u32::from(byte))
}
fn chunk(data: &[u8], pos: usize) -> Result<Chunk<'_>> {
    let header = data.get(pos..pos + 8).ok_or("truncated chunk header")?;
    let size = le(&header[4..8]) as usize;
    let start = pos + 8;
    let end = start
        .checked_add(size)
        .ok_or("truncated chunk payload or padding")?;
    let next = end
        .checked_add(size & 1)
        .filter(|&v| v <= data.len())
        .ok_or("truncated chunk payload or padding")?;
    if size & 1 != 0 && data[end] != 0 {
        return Err("nonzero RIFF padding");
    }
    Ok(Chunk {
        tag: &header[..4],
        payload: &data[start..end],
        next,
    })
}
fn parse_frame(data: &[u8], offset: usize, w: i32, h: i32) -> Result<[i32; FRAME_WORDS]> {
    if data.len() < 24 {
        return Err("invalid ANMF");
    }
    let x = le(&data[0..3]) as i32 * 2;
    let y = le(&data[3..6]) as i32 * 2;
    let fw = le(&data[6..9]) as i32 + 1;
    let fh = le(&data[9..12]) as i32 + 1;
    if x + fw > w || y + fh > h {
        return Err("frame outside canvas");
    }
    let delay = le(&data[12..15]) as i32;
    let (mut bitstream, mut alpha_chunk, mut alpha) = (false, false, false);
    let mut cursor = 16;
    while cursor < data.len() {
        let node = chunk(data, cursor)?;
        let p = node.payload;
        match node.tag {
            b"ALPH" => {
                if alpha_chunk || bitstream || p.is_empty() {
                    return Err("invalid ALPH");
                }
                alpha_chunk = true;
                alpha = true;
            }
            b"VP8 " => {
                if bitstream
                    || p.len() < 10
                    || p[0] & 1 != 0
                    || p[3..6] != [0x9d, 1, 0x2a]
                    || (le(&p[6..8]) & 0x3fff) as i32 != fw
                    || (le(&p[8..10]) & 0x3fff) as i32 != fh
                {
                    return Err("invalid VP8 dimensions");
                }
                bitstream = true;
            }
            b"VP8L" => {
                if bitstream || alpha_chunk || p.len() < 5 || p[0] != 0x2f {
                    return Err("invalid VP8L");
                }
                let bits = le(&p[1..5]);
                if bits >> 29 != 0
                    || (bits & 0x3fff) as i32 + 1 != fw
                    || ((bits >> 14) & 0x3fff) as i32 + 1 != fh
                {
                    return Err("invalid VP8L dimensions");
                }
                bitstream = true;
                alpha = bits & 0x10000000 != 0;
            }
            b"VP8X" | b"ANIM" | b"ANMF" => return Err("nested animation chunk"),
            _ => (),
        }
        cursor = node.next;
    }
    if !bitstream {
        return Err("frame without bitstream");
    }
    Ok([
        x,
        y,
        fw,
        fh,
        if delay <= 10 { 100 } else { delay },
        i32::from(data[15]),
        (offset + 16) as i32,
        (data.len() - 16) as i32,
        i32::from(alpha_chunk) | (i32::from(alpha) << 1),
    ])
}
fn parse(data: &[u8]) -> Result<Vec<i32>> {
    if !(30..=MAX_BYTES).contains(&data.len()) || &data[..4] != b"RIFF" || &data[8..12] != b"WEBP" {
        return Err("not a supported animation container");
    }
    if u64::from(le(&data[4..8])) + 8 != data.len() as u64 {
        return Err("RIFF length mismatch");
    }
    let mut words = vec![0; HEADER_WORDS];
    let (mut vp8x, mut animation, mut profile_flag, mut profile) = (false, false, false, false);
    let mut duration = 0i32;
    let mut pos = 12;
    while pos < data.len() {
        let node = chunk(data, pos)?;
        let p = node.payload;
        match node.tag {
            b"VP8X" => {
                if vp8x || pos != 12 || p.len() != 10 {
                    return Err("invalid VP8X");
                }
                if p[0] & 2 == 0 {
                    return Err("not animated");
                }
                vp8x = true;
                profile_flag = p[0] & 32 != 0;
                words[0] = le(&p[4..7]) as i32 + 1;
                words[1] = le(&p[7..10]) as i32 + 1;
                if i64::from(words[0]) * i64::from(words[1]) > MAX_PIXELS {
                    return Err("canvas too large");
                }
            }
            b"ICCP" => {
                if !vp8x || animation || profile || p.is_empty() {
                    return Err("invalid ICC profile position");
                }
                profile = true;
                words[4] = pos as i32;
                words[5] = (node.next - pos) as i32;
            }
            b"ANIM" => {
                if !vp8x || animation || p.len() != 6 {
                    return Err("invalid ANIM");
                }
                animation = true;
                words[2] = le(&p[..4]) as i32;
                words[3] = le(&p[4..6]) as i32;
            }
            b"ANMF" => {
                if !animation || (words.len() - HEADER_WORDS) / FRAME_WORDS >= MAX_FRAMES {
                    return Err("invalid ANMF");
                }
                let frame = parse_frame(p, pos + 8, words[0], words[1])?;
                duration = duration.checked_add(frame[4]).ok_or("duration overflow")?;
                words
                    .try_reserve(FRAME_WORDS)
                    .map_err(|_| "metadata allocation")?;
                words.extend_from_slice(&frame);
            }
            b"VP8 " | b"VP8L" | b"ALPH" => return Err("unexpected top-level image chunk"),
            _ => (),
        }
        pos = node.next;
    }
    if !vp8x || !animation || words.len() == HEADER_WORDS || profile != profile_flag {
        return Err("missing animation headers");
    }
    Ok(words)
}

// SAFETY: WebPAnimation.parseNative([B)[I; Java transfers immutable input for the parse duration.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_WebPAnimation_parseNative(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    input: JByteArray<'_>,
) -> jintArray {
    use std::panic::{AssertUnwindSafe, catch_unwind};
    let result = catch_unwind(AssertUnwindSafe(|| -> Result<Vec<i32>> {
        let len = env
            .get_array_length(&input)
            .map_err(|_| "not a supported animation container")? as usize;
        if !(30..=MAX_BYTES).contains(&len) {
            return Err("not a supported animation container");
        }
        // SAFETY: the VM guarantees these bytes for the guard lifetime. Neither side mutates them.
        let guard = unsafe { env.get_array_elements_critical(&input, ReleaseMode::NoCopyBack) }
            .map_err(|_| "cannot read input")?;
        // SAFETY: i8 and u8 have identical layout and all bit patterns are valid. No mutable borrow.
        let data = unsafe { std::slice::from_raw_parts(guard.as_ptr().cast::<u8>(), len) };
        parse(data)
    }));
    match result {
        Ok(Ok(words)) => {
            let array = env.new_int_array(words.len() as i32).and_then(|a| {
                env.set_int_array_region(&a, 0, &words)?;
                Ok(a)
            });
            array.map_or(std::ptr::null_mut(), |a| a.into_raw())
        }
        failure => {
            if !env.exception_check().unwrap_or(true) {
                let reason = failure
                    .ok()
                    .and_then(|e| e.err())
                    .unwrap_or("parser failed");
                let _ = env.throw_new("java/io/IOException", format!("WebP {reason}"));
            }
            std::ptr::null_mut()
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn chunk(tag: [u8; 4], payload: &[u8]) -> Vec<u8> {
        let mut data = tag.to_vec();
        data.extend_from_slice(&(payload.len() as u32).to_le_bytes());
        data.extend_from_slice(payload);
        if payload.len() % 2 != 0 {
            data.push(0);
        }
        data
    }
    fn fixture() -> Vec<u8> {
        let mut input = b"RIFF\0\0\0\0WEBP".to_vec();
        input.extend(chunk(*b"VP8X", &[2, 0, 0, 0, 3, 0, 0, 3, 0, 0]));
        input.extend(chunk(*b"ANIM", &[0xdd, 0xcc, 0xbb, 0xaa, 3, 0]));
        let mut frame = vec![1, 0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 10, 0, 0, 3];
        frame.extend(chunk(*b"VP8L", &[0x2f, 1, 0x40, 0, 0x10]));
        input.extend(chunk(*b"ANMF", &frame));
        let size = (input.len() - 8) as u32;
        input[4..8].copy_from_slice(&size.to_le_bytes());
        input
    }
    #[test]
    fn matches_java_frame_fields_and_delay_policy() {
        let data = fixture();
        let packed = parse(&data).unwrap();
        assert_eq!(&packed[..6], &[4, 4, 0xaabb_ccddu32 as i32, 3, 0, 0]);
        assert_eq!(&packed[6..], &[2, 2, 2, 2, 100, 3, 68, 14, 2]);
    }
    #[test]
    fn rejects_bad_length_padding_canvas_and_rectangle() {
        let input = fixture();
        for n in 0..input.len() {
            assert!(parse(&input[..n]).is_err());
        }
        let mut data = input.clone();
        data[24..30].fill(0xff);
        assert_eq!(parse(&data), Err("canvas too large"));
        let mut data = input.clone();
        data[52] = 2;
        assert_eq!(parse(&data), Err("frame outside canvas"));
        let mut data = input.clone();
        *data.last_mut().unwrap() = 1;
        assert_eq!(parse(&data), Err("nonzero RIFF padding"));
        let mut data = input;
        data[16..20].fill(0xff);
        assert_eq!(parse(&data), Err("truncated chunk payload or padding"));
    }
}
