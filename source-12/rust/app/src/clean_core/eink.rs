use super::wire::*;
use crate::eink_math::{Rows, ScaleError, scale};
use std::{
    cell::RefCell,
    collections::VecDeque,
    sync::mpsc::{Receiver, SyncSender, sync_channel},
};

pub const WHOLE: i32 = 0;
pub const BEGIN: i32 = 1;
pub const BAND: i32 = 2;
pub const END: i32 = 3;
pub const ABORT: i32 = 4;
const MAX_PIXELS: usize = 24 * 1024 * 1024;
const MAX_BYTES: usize = MAX_PIXELS * 4;
#[derive(Copy, Clone, Debug, PartialEq, Eq)]
pub struct Plan {
    pub sw: usize,
    pub sh: usize,
    pub dw: usize,
    pub dh: usize,
    ss: usize,
    ds: usize,
    mode: u64,
    heap: u64,
    pub band: usize,
}
impl Plan {
    pub fn parse(p: Packet<'_>) -> Result<Self> {
        let w = p.words(50, 10)?;
        let [sw, sh, dw, dh, ss, ds, mode, heap, format, band]: [u64; 10] =
            w.try_into().map_err(|_| BAD_PACKET)?;
        if [sw, sh, dw, dh].iter().any(|&n| n == 0 || n > 40000)
            || dw > sw
            || dh > sh
            || mode > 2
            || format != 1
            || band == 0
            || band > 128
            || ss < sw * 4
            || ds < dw * 4
            || ss % 4 != 0
            || ds % 4 != 0
            || ss > 256000
            || ds > 256000
            || ds * dh > MAX_BYTES as u64
            || (mode == 0 && (sw != dw || sh != dh))
        {
            return Err(BAD_PACKET);
        }
        Ok(Self {
            sw: sw as usize,
            sh: sh as usize,
            dw: dw as usize,
            dh: dh as usize,
            ss: ss as usize,
            ds: ds as usize,
            mode,
            heap,
            band: band as usize,
        })
    }
    pub fn src_size(&self, n: usize) -> usize {
        self.ss.saturating_mul(n)
    }
    pub fn dst_size(&self) -> usize {
        self.ds * self.dh
    }
}
fn read_pixels(dest: &mut [u32], b: &[u8]) {
    for (d, s) in dest.iter_mut().zip(b.chunks_exact(4)) {
        *d = u32::from_le_bytes(s.try_into().unwrap());
    }
}
fn write_pixels(dest: &mut [u8], row: &[u32]) {
    for (d, s) in dest.chunks_exact_mut(4).zip(row) {
        d.copy_from_slice(&s.to_le_bytes());
    }
}
struct DirectIn<'a>(Plan, &'a [u8]);
impl Rows for DirectIn<'_> {
    fn width(&self) -> i32 {
        self.0.sw as i32
    }
    fn height(&self) -> i32 {
        self.0.sh as i32
    }
    fn read(&self, y: usize, pixels: &mut [u32]) -> std::result::Result<(), ScaleError> {
        read_pixels(
            pixels,
            &self.1[y * self.0.ss..y * self.0.ss + self.0.sw * 4],
        );
        Ok(())
    }
    fn write(&mut self, _: usize, _: &[u32]) -> std::result::Result<(), ScaleError> {
        Err(ScaleError::Callback)
    }
}
struct DirectOut<'a>(Plan, &'a mut [u8]);
impl Rows for DirectOut<'_> {
    fn width(&self) -> i32 {
        self.0.dw as i32
    }
    fn height(&self) -> i32 {
        self.0.dh as i32
    }
    fn read(&self, _: usize, _: &mut [u32]) -> std::result::Result<(), ScaleError> {
        Err(ScaleError::Callback)
    }
    fn write(&mut self, y: usize, pixels: &[u32]) -> std::result::Result<(), ScaleError> {
        write_pixels(
            &mut self.1[y * self.0.ds..y * self.0.ds + self.0.dw * 4],
            pixels,
        );
        Ok(())
    }
}
fn compute(src: &impl Rows, dst: &mut impl Rows, p: Plan) -> std::result::Result<(), ScaleError> {
    if p.mode == 0 {
        let mut row = vec![0; p.sw];
        for y in 0..p.sh {
            src.read(y, &mut row)?;
            dst.write(y, &row)?;
        }
        Ok(())
    } else {
        scale(src, dst, p.mode == 2, p.heap)
    }
}
pub fn whole(p: Plan, src: &[u8], dst: &mut [u8]) -> Result<()> {
    if p.src_size(p.sh) > MAX_BYTES {
        return Err(UNSUPPORTED);
    }
    if src.len() < p.src_size(p.sh) || dst.len() < p.dst_size() {
        return Err(BAD_PACKET);
    }
    compute(&DirectIn(p, src), &mut DirectOut(p, dst), p).map_err(|_| UNSUPPORTED)
}

enum Signal {
    Need,
    Finish(Vec<u8>),
    Failed,
}
struct Rolling {
    bands: VecDeque<(usize, usize, Vec<u8>)>,
    next: usize,
    input: Receiver<(usize, Vec<u8>)>,
    signal: SyncSender<Signal>,
}
struct Stream {
    p: Plan,
    rolling: RefCell<Rolling>,
    retain: usize,
}
impl Rows for Stream {
    fn width(&self) -> i32 {
        self.p.sw as i32
    }
    fn height(&self) -> i32 {
        self.p.sh as i32
    }
    fn read(&self, y: usize, pixels: &mut [u32]) -> std::result::Result<(), ScaleError> {
        let mut state = self.rolling.borrow_mut();
        while y >= state.next {
            state
                .signal
                .send(Signal::Need)
                .map_err(|_| ScaleError::Callback)?;
            let (n, raw) = state.input.recv().map_err(|_| ScaleError::Callback)?;
            let first = state.next;
            state.next += n;
            state.bands.push_back((first, n, raw));
            let keep = state.next.saturating_sub(self.retain);
            while state.bands.front().is_some_and(|(a, n, _)| a + n <= keep) {
                state.bands.pop_front();
            }
        }
        let (first, _, data) = state
            .bands
            .iter()
            .find(|(a, n, _)| (*a..*a + *n).contains(&y))
            .ok_or(ScaleError::Callback)?;
        let offset = (y - first) * self.p.ss;
        read_pixels(pixels, &data[offset..offset + self.p.sw * 4]);
        Ok(())
    }
    fn write(&mut self, _: usize, _: &[u32]) -> std::result::Result<(), ScaleError> {
        Err(ScaleError::Callback)
    }
}
pub struct BandJob {
    pub p: Plan,
    pub next: usize,
    input: SyncSender<(usize, Vec<u8>)>,
    signal: Receiver<Signal>,
    done: Option<Vec<u8>>,
}
impl BandJob {
    pub fn begin(p: Plan) -> Result<Self> {
        let support = if p.mode == 2 {
            6 * p.sh.div_ceil(p.dh) + 3
        } else {
            p.sh.div_ceil(p.dh) + 3
        };
        let retain = support + p.band;
        if retain.saturating_add(p.band).saturating_mul(p.ss)
            > (p.heap / 8).clamp(2 * 1024 * 1024, 24 * 1024 * 1024) as usize
            || p.dst_size() > 32 * 1024 * 1024
        {
            return Err(UNSUPPORTED);
        }
        let (input, rx) = sync_channel(0);
        let (tx, signal) = sync_channel(0);
        std::thread::Builder::new()
            .name("qpc-band".into())
            .spawn(move || {
                let stream = Stream {
                    p,
                    retain,
                    rolling: RefCell::new(Rolling {
                        bands: VecDeque::new(),
                        next: 0,
                        input: rx,
                        signal: tx.clone(),
                    }),
                };
                let mut dst = vec![0; p.dst_size()];
                let result = compute(&stream, &mut DirectOut(p, &mut dst), p);
                let _ = tx.send(if result.is_ok() {
                    Signal::Finish(dst)
                } else {
                    Signal::Failed
                });
            })
            .map_err(|_| IO_ERROR)?;
        if !matches!(signal.recv(), Ok(Signal::Need)) {
            return Err(UNSUPPORTED);
        }
        Ok(Self {
            p,
            next: 0,
            input,
            signal,
            done: None,
        })
    }
    pub fn append(&mut self, start: usize, n: usize, src: &[u8]) -> Result<()> {
        if start != self.next
            || n == 0
            || n != self.p.band.min(self.p.sh - self.next)
            || src.len() < self.p.src_size(n)
            || self.done.is_some()
        {
            return Err(BAD_PACKET);
        }
        self.input
            .send((n, src[..self.p.src_size(n)].to_vec()))
            .map_err(|_| CANCELED)?;
        self.next += n;
        match self.signal.recv() {
            Ok(Signal::Need) if self.next < self.p.sh => Ok(()),
            Ok(Signal::Finish(data)) if self.next == self.p.sh => {
                self.done = Some(data);
                Ok(())
            }
            _ => Err(UNSUPPORTED),
        }
    }
    pub fn finish(&self, dst: &mut [u8]) -> Result<()> {
        let d = self.done.as_ref().ok_or(STALE)?;
        if dst.len() < d.len() {
            return Err(BAD_PACKET);
        }
        dst[..d.len()].copy_from_slice(d);
        Ok(())
    }
    pub fn ready(&self) -> bool {
        self.done.is_some()
    }
}
