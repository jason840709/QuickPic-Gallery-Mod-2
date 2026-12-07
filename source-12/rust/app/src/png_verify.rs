//! Bounded streaming PNG framing and CRC validation for screensaver output.
use jni::{
    JNIEnv,
    objects::JClass,
    sys::{jboolean, jint, jlong},
};
use std::fs::File;
use std::io::{self, Read};
use std::os::fd::{BorrowedFd, RawFd};

const fn table() -> [u32; 256] {
    let mut t = [0; 256];
    let mut i = 0;
    while i < t.len() {
        let mut value = i as u32;
        let mut bit = 0;
        while bit < 8 {
            value = (value >> 1) ^ (if value & 1 != 0 { 0xedb88320 } else { 0 });
            bit += 1;
        }
        t[i] = value;
        i += 1;
    }
    t
}
const CRC: [u32; 256] = table();
fn crc(mut c: u32, bytes: &[u8]) -> u32 {
    for &b in bytes {
        c = CRC[((c ^ u32::from(b)) & 255) as usize] ^ (c >> 8);
    }
    c
}

fn invalid() -> io::Error {
    io::Error::new(io::ErrorKind::InvalidData, "invalid screensaver PNG")
}

pub fn verify(
    mut reader: impl Read,
    total: u64,
    width: u32,
    height: u32,
    max: u64,
) -> io::Result<()> {
    if !(57..=max).contains(&total) || width == 0 || height == 0 {
        return Err(invalid());
    }
    let mut prefix = [0; 8];
    reader.read_exact(&mut prefix)?;
    if &prefix != b"\x89PNG\r\n\x1a\n" {
        return Err(invalid());
    }
    let mut remaining = total - 8;
    let (mut first, mut seen_data, mut data_ended) = (true, false, false);
    let mut buf = [0u8; 16384];
    while remaining >= 12 {
        reader.read_exact(&mut prefix)?;
        let len = u32::from_be_bytes(prefix[..4].try_into().unwrap()) as u64;
        let kind = &prefix[4..];
        if len > remaining - 12
            || len > 0x7fff_ffff
            || !kind.iter().all(u8::is_ascii_alphabetic)
            || kind[2].is_ascii_lowercase()
            || (first && (kind != b"IHDR" || len != 13))
            || (!first && kind == b"IHDR")
        {
            return Err(invalid());
        }
        let mut checksum = crc(!0, kind);
        if kind == b"IDAT" {
            if data_ended || len == 0 {
                return Err(invalid());
            }
            seen_data = true;
        } else if seen_data {
            data_ended = true;
        }
        let mut left = len;
        while left > 0 {
            let n = left.min(buf.len() as u64) as usize;
            reader.read_exact(&mut buf[..n])?;
            checksum = crc(checksum, &buf[..n]);
            if first
                && (buf[..4] != width.to_be_bytes()
                    || buf[4..8] != height.to_be_bytes()
                    || buf[8..13] != [8, 2, 0, 0, 0])
            {
                return Err(invalid());
            }
            left -= n as u64;
        }
        let mut stored = [0; 4];
        reader.read_exact(&mut stored)?;
        if !checksum != u32::from_be_bytes(stored) {
            return Err(invalid());
        }
        remaining -= len + 12;
        if kind == b"IEND" {
            if len != 0 || !seen_data || remaining != 0 || reader.read(&mut buf[..1])? != 0 {
                return Err(invalid());
            }
            return Ok(());
        }
        if kind[0].is_ascii_uppercase() && !matches!(kind, b"IHDR" | b"IDAT" | b"PLTE") {
            return Err(invalid());
        }
        first = false;
    }
    Err(invalid())
}

/// Called only while the JVM owns and keeps open its ParcelFileDescriptor.
pub(crate) fn duplicate(fd: RawFd) -> io::Result<File> {
    if fd < 0 {
        return Err(io::Error::from_raw_os_error(libc::EBADF));
    }
    // SAFETY: JNI call contract keeps the nonnegative descriptor alive through cloning.
    let fd = unsafe { BorrowedFd::borrow_raw(fd) }.try_clone_to_owned()?;
    Ok(File::from(fd))
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_ScreensaverPng_nativeVerify(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    fd: jint,
    width: jint,
    height: jint,
    max: jlong,
) -> jboolean {
    if width <= 0 || height <= 0 || max < 0 {
        return 0;
    }
    let result = (|| {
        let file = duplicate(fd)?;
        let meta = file.metadata()?;
        if !meta.is_file() {
            return Err(invalid());
        }
        verify(file, meta.len(), width as u32, height as u32, max as u64)
    })();
    result.is_ok().into()
}
