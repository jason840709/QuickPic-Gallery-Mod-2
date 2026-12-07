pub const OK: i32 = 0;
pub const EMPTY: i32 = 1;
pub const MORE: i32 = 2;
pub const STALE: i32 = -4;
pub const CLOSED: i32 = -5;
pub const BAD_PACKET: i32 = -6;
pub const NO_SPACE: i32 = -7;
pub const DENIED: i32 = -8;
pub const IO_ERROR: i32 = -9;
pub const UNSUPPORTED: i32 = -10;
pub const CANCELED: i32 = -11;
pub const HEADER: usize = 32;
pub const MAX_WIRE: usize = 4 * 1024 * 1024;
pub const MAGIC: &[u8; 4] = b"QPC1";
pub type Result<T> = std::result::Result<T, i32>;

pub struct Packet<'a> {
    pub kind: u16,
    pub count: usize,
    pub seq: u64,
    pub rev: u64,
    pub body: &'a [u8],
}
impl<'a> Packet<'a> {
    pub fn read(buf: &'a [u8]) -> Result<Self> {
        if buf.len() < HEADER || &buf[..4] != MAGIC || u16_at(buf, 4)? != 1 {
            return Err(BAD_PACKET);
        }
        let n = u32_at(buf, 8)? as usize;
        if !(HEADER..=MAX_WIRE).contains(&n) {
            return Err(BAD_PACKET);
        }
        Ok(Self {
            kind: u16_at(buf, 6)?,
            count: u32_at(buf, 12)? as usize,
            seq: u64_at(buf, 16)?,
            rev: u64_at(buf, 24)?,
            body: buf.get(HEADER..n).ok_or(BAD_PACKET)?,
        })
    }
    pub fn words(&self, kind: u16, n: usize) -> Result<Vec<u64>> {
        if self.kind != kind || self.count != n || self.body.len() != n * 8 {
            return Err(BAD_PACKET);
        }
        Ok(self
            .body
            .chunks_exact(8)
            .map(|b| u64::from_le_bytes(b.try_into().unwrap()))
            .collect())
    }
}
pub fn u16_at(b: &[u8], i: usize) -> Result<u16> {
    Ok(u16::from_le_bytes(
        b.get(i..i + 2).ok_or(BAD_PACKET)?.try_into().unwrap(),
    ))
}
pub fn u32_at(b: &[u8], i: usize) -> Result<u32> {
    Ok(u32::from_le_bytes(
        b.get(i..i + 4).ok_or(BAD_PACKET)?.try_into().unwrap(),
    ))
}
pub fn u64_at(b: &[u8], i: usize) -> Result<u64> {
    Ok(u64::from_le_bytes(
        b.get(i..i + 8).ok_or(BAD_PACKET)?.try_into().unwrap(),
    ))
}
pub fn push(buf: &mut Vec<u8>, v: u64) {
    buf.extend(v.to_le_bytes());
}
pub fn push32(buf: &mut Vec<u8>, v: u32) {
    buf.extend(v.to_le_bytes());
}
pub fn words(values: &[u64]) -> Vec<u8> {
    values.iter().flat_map(|v| v.to_le_bytes()).collect()
}
pub fn output(out: &mut [u8], kind: u16, count: usize, seq: u64, rev: u64, body: &[u8]) -> i32 {
    let n = HEADER + body.len();
    if out.len() < HEADER || n > MAX_WIRE {
        return BAD_PACKET;
    }
    out[..4].copy_from_slice(MAGIC);
    out[4..6].copy_from_slice(&1_u16.to_le_bytes());
    out[6..8].copy_from_slice(&kind.to_le_bytes());
    out[8..12].copy_from_slice(&(n as u32).to_le_bytes());
    out[12..16].copy_from_slice(&(count as u32).to_le_bytes());
    out[16..24].copy_from_slice(&seq.to_le_bytes());
    out[24..32].copy_from_slice(&rev.to_le_bytes());
    if out.len() < n {
        return NO_SPACE;
    }
    out[32..n].copy_from_slice(body);
    OK
}
pub fn hash(b: &[u8]) -> u64 {
    b.iter().fold(0xcbf29ce484222325, |h, b| {
        (h ^ u64::from(*b)).wrapping_mul(0x100000001b3)
    })
}

#[derive(Copy, Clone, Debug, Default, PartialEq, Eq, Hash)]
pub struct Item {
    pub image: u64,
    pub version: u64,
    pub locator: u64,
}
impl Item {
    pub fn read(buf: &[u8], i: usize) -> Result<Self> {
        let v = Self {
            image: u64_at(buf, i)?,
            version: u64_at(buf, i + 8)?,
            locator: u64_at(buf, i + 16)?,
        };
        if v.image == 0 || v.version == 0 || v.locator == 0 {
            return Err(BAD_PACKET);
        }
        Ok(v)
    }
}
#[derive(Copy, Clone, Debug, Default)]
pub struct Cmd(pub [u64; 8]);
pub const DECODE: u64 = 1;
pub const CANCEL: u64 = 2;
pub const PRESENT: u64 = 3;
pub const DROP: u64 = 4;
pub const WAKE: u64 = 5;
pub const HIT: u64 = 6;
pub const TARGET: u64 = 7;
pub const SLIDE_WAKE: u64 = 8;
pub fn command(op: u64, job: u64, item: Item, frame: u64, generation: u64, arg: u64) -> Cmd {
    Cmd([
        op,
        job,
        item.image,
        item.version,
        item.locator,
        frame,
        generation,
        arg,
    ])
}
pub fn commands(out: &mut [u8], rev: u64, ops: &[Cmd]) -> i32 {
    let body: Vec<_> = ops
        .iter()
        .flat_map(|c| c.0.iter().flat_map(|v| v.to_le_bytes()))
        .collect();
    output(out, 40, ops.len(), 0, rev, &body)
}

#[derive(Copy, Clone, Debug)]
pub struct Completion {
    pub job: u64,
    pub item: Item,
    pub frame: u64,
    pub generation: u64,
    pub bytes: u64,
    pub status: u64,
}
impl Completion {
    pub fn batch(p: &Packet<'_>) -> Result<Vec<Self>> {
        if p.kind != 21 || p.count > 128 || p.body.len() != p.count * 64 {
            return Err(BAD_PACKET);
        }
        p.body
            .chunks_exact(64)
            .map(|b| {
                let r = Self {
                    job: u64_at(b, 0)?,
                    item: Item::read(b, 8)?,
                    frame: u64_at(b, 32)?,
                    generation: u64_at(b, 40)?,
                    bytes: u64_at(b, 48)?,
                    status: u64_at(b, 56)?,
                };
                if r.job == 0 || r.status > 5 || ((1..=4).contains(&r.status) && r.frame == 0) {
                    return Err(BAD_PACKET);
                }
                Ok(r)
            })
            .collect()
    }
}
