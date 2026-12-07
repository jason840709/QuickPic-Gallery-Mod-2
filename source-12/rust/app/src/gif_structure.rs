//! Structural GIF normalization only. Android Movie owns pixel decoding.
use jni::{
    JNIEnv,
    objects::{JByteArray, JClass, JObject, JValue},
    sys::jobject,
};

const LIMIT: usize = 64 * 1024 * 1024;

pub struct Movie {
    pub width: i32,
    pub height: i32,
    pub duration: i32,
    pub delays: Vec<i32>,
    pub starts: Vec<i32>,
    pub data: Vec<u8>,
}

struct Cursor<'a> {
    data: &'a [u8],
    pos: usize,
}
impl<'a> Cursor<'a> {
    fn take(&mut self, n: usize) -> Option<&'a [u8]> {
        let end = self.pos.checked_add(n)?;
        let bytes = self.data.get(self.pos..end)?;
        self.pos = end;
        Some(bytes)
    }
    fn byte(&mut self) -> Option<u8> {
        Some(self.take(1)?[0])
    }
    fn word(&mut self) -> Option<i32> {
        Some(u16::from_le_bytes(self.take(2)?.try_into().ok()?).into())
    }
    fn table(&mut self, packed: u8) -> Option<()> {
        if packed & 128 != 0 {
            self.take(3 << ((packed & 7) + 1))?;
        }
        Some(())
    }
    fn blocks(&mut self) -> Option<()> {
        loop {
            let size = self.byte()? as usize;
            if size == 0 {
                return Some(());
            }
            self.take(size)?;
        }
    }
}

pub fn normalize(data: &[u8]) -> Option<Movie> {
    if data.len() > LIMIT {
        return None;
    }
    let mut c = Cursor { data, pos: 0 };
    if !matches!(c.take(6)?, b"GIF87a" | b"GIF89a") {
        return None;
    }
    let (width, height) = (c.word()?, c.word()?);
    if width == 0 || height == 0 || i64::from(width) * i64::from(height) > 16 * 1024 * 1024 {
        return None;
    }
    let packed = c.byte()?;
    c.take(2)?;
    c.table(packed)?;
    let mut patches = Vec::new();
    let mut delays = Vec::new();
    let mut starts = Vec::new();
    let mut duration = 0i32;
    let mut pending = None;
    let mut inserted = 0;
    loop {
        match c.byte()? {
            0x3b => break,
            0x21 => match c.byte()? {
                0xf9 => {
                    if c.byte()? != 4 {
                        return None;
                    }
                    c.byte()?;
                    let at = c.pos;
                    let delay = c.word()?;
                    c.byte()?;
                    if c.byte()? != 0 {
                        return None;
                    }
                    pending = Some((at, if delay <= 1 { 10 } else { delay }));
                }
                label => {
                    c.blocks()?;
                    if label == 1 {
                        pending = None;
                    }
                }
            },
            0x2c => {
                let (at, delay, insert) = match pending.take() {
                    Some((at, delay)) => (at, delay, false),
                    None => {
                        inserted += 8;
                        (c.pos - 1, 10, true)
                    }
                };
                let (left, top, w, h) = (c.word()?, c.word()?, c.word()?, c.word()?);
                if w == 0 || h == 0 || left + w > width || top + h > height {
                    return None;
                }
                let packed = c.byte()?;
                c.table(packed)?;
                if !(2..=8).contains(&c.byte()?) {
                    return None;
                }
                c.blocks()?;
                if delays.len() == 10_000 {
                    return None;
                }
                patches.push((at, delay as u16, insert));
                starts.push(duration);
                delays.push(delay * 10);
                duration = duration.checked_add(delay * 10)?;
            }
            _ => return None,
        }
    }
    if delays.is_empty() || data.len() + inserted > LIMIT {
        return None;
    }
    let mut normalized = Vec::with_capacity(data.len() + inserted);
    let mut pos = 0;
    for (at, delay, insert) in patches {
        normalized.extend_from_slice(data.get(pos..at)?);
        let [lo, hi] = delay.to_le_bytes();
        if insert {
            normalized.extend([0x21, 0xf9, 4, 0, lo, hi, 0, 0]);
            pos = at;
        } else {
            normalized.extend([lo, hi]);
            pos = at + 2;
        }
    }
    normalized.extend_from_slice(data.get(pos..)?);
    Some(Movie {
        width,
        height,
        duration,
        delays,
        starts,
        data: normalized,
    })
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_JniUtils_nativeNormalizeGif(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    bytes: JByteArray<'_>,
) -> jobject {
    (|| {
        if env.get_array_length(&bytes).ok()? as usize > LIMIT {
            return None;
        }
        let length=env.get_array_length(&bytes).ok()? as usize;
        if length==0{return None}
        let movie={
            // SAFETY: normalization reads only this immutable input, invokes no
            // JNI callbacks, and the guard is released before Java allocation.
            let input=unsafe {env.get_array_elements_critical(&bytes,jni::objects::ReleaseMode::NoCopyBack)}.ok()?;
            // SAFETY: input is live, nonempty byte storage; i8/u8 have identical layout.
            let data=unsafe {std::slice::from_raw_parts(input.as_ptr().cast::<u8>(),length)};
            normalize(data)?
        };
        let delays = env.new_int_array(movie.delays.len() as i32).ok()?;
        env.set_int_array_region(&delays, 0, &movie.delays).ok()?;
        let starts = env.new_int_array(movie.starts.len() as i32).ok()?;
        env.set_int_array_region(&starts, 0, &movie.starts).ok()?;
        let data = env.byte_array_from_slice(&movie.data).ok()?;
        env.new_object(
            "com/alensw/jni/JniUtils$GifMetadata",
            "(III[I[I[B)V",
            &[
                JValue::Int(movie.width),
                JValue::Int(movie.height),
                JValue::Int(movie.duration),
                JValue::Object(JObject::from(delays).as_ref()),
                JValue::Object(JObject::from(starts).as_ref()),
                JValue::Object(JObject::from(data).as_ref()),
            ],
        )
        .ok()
        .map(JObject::into_raw)
    })()
    .unwrap_or(std::ptr::null_mut())
}
