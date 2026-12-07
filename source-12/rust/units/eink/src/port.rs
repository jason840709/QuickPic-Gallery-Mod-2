//! Direct port of EinkResample; packet/ArrayRows are host test transport only.
//! Production Rows must preserve bounded row access, not copy a whole image.

#![forbid(unsafe_code)]

use std::fmt::Write;

const INPUT_ERROR: &str = "IllegalArgumentException: Invalid case input";
const DIMENSION_ERROR: &str = "IllegalArgumentException: Invalid downsample dimensions";
const HOST_MAX_HEAP: u64 = 4 * 1024 * 1024 * 64;

/// Port of `resample_case` (`com/alensw/jni/ResampleCase.java:6`).
pub fn resample_case(packet: String) -> Result<String, String> {
    let sections: Vec<_> = packet.split(';').collect();
    let [dimensions, values] = sections.as_slice() else {
        return Err(INPUT_ERROR.into());
    };
    let dimensions: Vec<_> = dimensions.split(',').collect();
    let [sw, sh, dw, dh, mode] = dimensions.as_slice() else {
        return Err(INPUT_ERROR.into());
    };
    let [sw, sh, dw, dh] = [
        dimension(sw)?,
        dimension(sh)?,
        dimension(dw)?,
        dimension(dh)?,
    ];
    let lanczos = match *mode {
        "0" => false,
        "1" => true,
        _ => return Err(INPUT_ERROR.into()),
    };
    if !valid_dimensions(sw, sh, dw, dh) {
        return Err(DIMENSION_ERROR.into());
    }
    let count = i64::from(sw) * i64::from(sh);
    if count > 1_048_576 {
        return Err(INPUT_ERROR.into());
    }
    let pixels = values
        .split(',')
        .map(|value| {
            if value.len() != 8 || !value.bytes().all(|byte| byte.is_ascii_hexdigit()) {
                return Err(INPUT_ERROR.to_owned());
            }
            u32::from_str_radix(value, 16).map_err(|_| INPUT_ERROR.to_owned())
        })
        .collect::<Result<Vec<_>, _>>()?;
    if pixels.len() != count as usize {
        return Err(INPUT_ERROR.into());
    }
    let source = ArrayRows::new(sw, sh, pixels);
    let mut target = ArrayRows::new(dw, dh, vec![0; dw as usize * dh as usize]);
    scale(&source, &mut target, lanczos, HOST_MAX_HEAP)
        .map_err(|error| format!("{}: {}", error.kind(), error.message()))?;
    let mut output = String::with_capacity(target.pixels.len() * 9);
    for (index, pixel) in target.pixels.iter().enumerate() {
        if index > 0 {
            output.push(',');
        }
        write!(&mut output, "{pixel:08x}").map_err(|error| error.to_string())?;
    }
    Ok(output)
}

fn dimension(text: &str) -> Result<i32, String> {
    if !text
        .bytes()
        .all(|byte| byte.is_ascii_digit() || byte == b'+' || byte == b'-')
    {
        return Err(INPUT_ERROR.into());
    }
    text.parse().map_err(|_| INPUT_ERROR.into())
}

fn valid_dimensions(sw: i32, sh: i32, dw: i32, dh: i32) -> bool {
    (1..=65536).contains(&sw)
        && (1..=65536).contains(&sh)
        && (1..=16384).contains(&dw)
        && (1..=16384).contains(&dh)
        && dw <= sw
        && dh <= sh
}

/// No allocation is needed to propagate a native allocation or Java callback failure.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum ScaleError {
    InvalidDimensions,
    OutOfMemory,
    Callback,
}
impl ScaleError {
    pub fn kind(self) -> &'static str {
        match self {
            Self::InvalidDimensions => "IllegalArgumentException",
            Self::OutOfMemory => "OutOfMemoryError",
            Self::Callback => "RuntimeException",
        }
    }
    pub fn message(self) -> &'static str {
        match self {
            Self::InvalidDimensions => "Invalid downsample dimensions",
            Self::OutOfMemory => "Unable to allocate resampling buffers",
            Self::Callback => "Rows callback failed",
        }
    }
}
fn reserved<T>(length: usize) -> Result<Vec<T>, ScaleError> {
    let mut items = Vec::new();
    items
        .try_reserve_exact(length)
        .map_err(|_| ScaleError::OutOfMemory)?;
    Ok(items)
}
fn filled<T: Clone>(length: usize, value: T) -> Result<Vec<T>, ScaleError> {
    let mut items = reserved(length)?;
    items.resize(length, value);
    Ok(items)
}

pub trait Rows {
    fn width(&self) -> i32;
    fn height(&self) -> i32;
    fn read(&self, y: usize, pixels: &mut [u32]) -> Result<(), ScaleError>;
    fn write(&mut self, y: usize, pixels: &[u32]) -> Result<(), ScaleError>;
}

/// Test fixture storage, equivalent to Java ArrayRows, not a production adapter.
struct ArrayRows {
    width: i32,
    height: i32,
    pixels: Vec<u32>,
}

impl ArrayRows {
    fn new(width: i32, height: i32, pixels: Vec<u32>) -> Self {
        Self {
            width,
            height,
            pixels,
        }
    }
}

impl Rows for ArrayRows {
    fn width(&self) -> i32 {
        self.width
    }
    fn height(&self) -> i32 {
        self.height
    }
    fn read(&self, y: usize, pixels: &mut [u32]) -> Result<(), ScaleError> {
        let width = usize::try_from(self.width).map_err(|_| ScaleError::Callback)?;
        let start = y.checked_mul(width).ok_or(ScaleError::Callback)?;
        let end = start.checked_add(width).ok_or(ScaleError::Callback)?;
        let row = self.pixels.get(start..end).ok_or(ScaleError::Callback)?;
        pixels
            .get_mut(..width)
            .ok_or(ScaleError::Callback)?
            .copy_from_slice(row);
        Ok(())
    }
    fn write(&mut self, y: usize, pixels: &[u32]) -> Result<(), ScaleError> {
        let width = usize::try_from(self.width).map_err(|_| ScaleError::Callback)?;
        let start = y.checked_mul(width).ok_or(ScaleError::Callback)?;
        let end = start.checked_add(width).ok_or(ScaleError::Callback)?;
        let row = self
            .pixels
            .get_mut(start..end)
            .ok_or(ScaleError::Callback)?;
        row.copy_from_slice(pixels.get(..width).ok_or(ScaleError::Callback)?);
        Ok(())
    }
}

struct Axis {
    starts: Vec<usize>,
    weights: Vec<Vec<f32>>,
    largest: usize,
}

impl Axis {
    fn new(source: usize, target: usize, lanczos: bool) -> Result<Self, ScaleError> {
        let mut axis = Self {
            starts: reserved(target)?,
            weights: reserved(target)?,
            largest: 0,
        };
        let ratio = source as f64 / target as f64;
        let scale = 1.0 / ratio;
        for i in 0..target {
            let center = (i as f64 + 0.5) * ratio - 0.5;
            let (first, last) = if lanczos {
                (
                    (center - 3.0 * ratio).ceil().max(0.0) as usize,
                    (center + 3.0 * ratio).floor().min((source - 1) as f64) as usize,
                )
            } else {
                (
                    (i as f64 * ratio).floor().max(0.0) as usize,
                    (((i + 1) as f64 * ratio).ceil() - 1.0).min((source - 1) as f64) as usize,
                )
            };
            let mut weights = reserved(last - first + 1)?;
            let mut total = 0.0;
            for sample in first..=last {
                let value = if lanczos {
                    let distance = (sample as f64 - center) * scale;
                    sinc(distance) * sinc(distance / 3.0)
                } else {
                    (((i + 1) as f64 * ratio).min((sample + 1) as f64)
                        - (i as f64 * ratio).max(sample as f64))
                    .max(0.0)
                        / ratio
                };
                weights.push(value as f32);
                total += value;
            }
            for weight in &mut weights {
                *weight /= total as f32;
            }
            axis.largest = axis.largest.max(weights.len());
            axis.starts.push(first);
            axis.weights.push(weights);
        }
        Ok(axis)
    }
}

fn sinc(x: f64) -> f64 {
    if x.abs() < 1e-9 {
        return 1.0;
    }
    let p = std::f64::consts::PI * x;
    p.sin() / p
}

fn horizontal(source: &[u32], output: &mut [f32], axis: &Axis) {
    for ((x, weights), out) in axis
        .weights
        .iter()
        .enumerate()
        .zip(output.as_chunks_mut::<4>().0.iter_mut())
    {
        let (mut a, mut r, mut g, mut b) = (0.0, 0.0, 0.0, 0.0);
        let start = axis.starts[x];
        for (color, weight) in source[start..start + weights.len()]
            .iter()
            .copied()
            .zip(weights.iter().copied())
        {
            let alpha = (color >> 24) as f32;
            let premul = alpha / 255.0;
            a += alpha * weight;
            r += ((color >> 16) & 255) as f32 * premul * weight;
            g += ((color >> 8) & 255) as f32 * premul * weight;
            b += (color & 255) as f32 * premul * weight;
        }
        out[0] = a;
        out[1] = r;
        out[2] = g;
        out[3] = b;
    }
}

fn java_round(value: f32) -> i32 {
    // f64 addition avoids the f32 0.5-addition rounding bug. Casts also match
    // Java's NaN -> 0 and infinity/out-of-range -> signed integer saturation.
    (f64::from(value) + 0.5).floor() as i32
}

fn clamp(value: f32, maximum: i32) -> i32 {
    java_round(value).min(maximum).max(0)
}

pub fn scale(
    source: &impl Rows,
    target: &mut impl Rows,
    lanczos: bool,
    max_heap: u64,
) -> Result<(), ScaleError> {
    let (sw, sh, dw, dh) = (
        source.width(),
        source.height(),
        target.width(),
        target.height(),
    );
    if !valid_dimensions(sw, sh, dw, dh) {
        return Err(ScaleError::InvalidDimensions);
    }
    // The preceding Java-equivalent checks bound these positive conversions.
    let (sw, sh, dw, dh) = (sw as usize, sh as usize, dw as usize, dh as usize);
    let xs = Axis::new(sw, dw, lanczos)?;
    let ys = Axis::new(sh, dh, lanczos)?;
    // Future JNI supplies Runtime.maxMemory(), not native free-memory estimates.
    let row_budget = (max_heap / 64).clamp(262144, 4 * 1024 * 1024);
    let memory_slots = (row_budget / (dw as u64 * 4 * 4)).max(1) as usize;
    let slots = memory_slots.min(64).min(ys.largest).max(1);
    let mut row_ids = filled(slots, -1_i32)?;
    let mut cache: Vec<Option<Vec<f32>>> = filled(slots, None)?;
    let mut input = filled(sw, 0)?;
    let mut output = filled(dw, 0)?;
    let mut sum = filled(dw * 4, 0.0)?;
    for (y, weights) in ys.weights.iter().enumerate() {
        sum.fill(0.0);
        for (k, weight) in weights.iter().copied().enumerate() {
            let sy = ys.starts[y] + k;
            let slot = sy % slots;
            if cache[slot].is_none() {
                cache[slot] = Some(filled(dw * 4, 0.0)?);
            }
            let row = cache[slot].as_mut().ok_or(ScaleError::Callback)?;
            if row_ids[slot] != sy as i32 {
                source.read(sy, &mut input)?;
                horizontal(&input, row, &xs);
                row_ids[slot] = sy as i32;
            }
            for (total, sample) in sum.iter_mut().zip(row.iter()) {
                *total += *sample * weight;
            }
        }
        for (pixel, values) in output.iter_mut().zip(sum.as_chunks::<4>().0.iter()) {
            let a = clamp(values[0], 255);
            if a == 0 {
                *pixel = 0;
                continue;
            }
            let r = clamp(values[1] * 255.0 / a as f32, 255);
            let g = clamp(values[2] * 255.0 / a as f32, 255);
            let b = clamp(values[3] * 255.0 / a as f32, 255);
            *pixel = ((a as u32) << 24) | ((r as u32) << 16) | ((g as u32) << 8) | b as u32;
        }
        target.write(y, &output)?;
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::cell::Cell;

    fn case(packet: &str, pixels: &str) {
        assert_eq!(resample_case(packet.into()), Ok(pixels.into()));
    }

    #[test]
    fn failed_native_reservation_can_reach_the_existing_java_oom_fallback() {
        assert_eq!(filled::<u64>(usize::MAX, 0), Err(ScaleError::OutOfMemory));
        assert_eq!(ScaleError::OutOfMemory.kind(), "OutOfMemoryError");
    }

    #[test]
    fn area_average_and_premultiplied_alpha() {
        case("2,1,1,1,0;ffff0000,ff0000ff", "ff800080");
        case("2,1,1,1,0;80ff0000,000000ff", "40ff0000");
        for mode in [0, 1] {
            case(&format!("1,1,1,1,{mode};80abcdef"), "80abcdef");
            case(&format!("1,1,1,1,{mode};00abcdef"), "00000000");
        }
    }

    #[test]
    fn java_rounding_and_clamping() {
        for (value, expected) in [
            (0.5, 1),
            (-0.5, 0),
            (-1.5, -1),
            (f32::from_bits(0x3eff_ffff), 0),
            (f32::from_bits(0xbf00_0001), -1),
            (f32::NAN, 0),
            (f32::INFINITY, i32::MAX),
            (f32::NEG_INFINITY, i32::MIN),
        ] {
            assert_eq!(java_round(value), expected);
        }
        assert_eq!(clamp(f32::NAN, 255), 0);
        assert_eq!(clamp(f32::INFINITY, 255), 255);
        assert_eq!(clamp(f32::NEG_INFINITY, 255), 0);
    }

    #[test]
    fn dimensions_take_precedence_only_after_packet_parsing() {
        for (packet, error) in [
            ("0,1,1,1,0;garbage", DIMENSION_ERROR),
            ("65537,1,1,1,0;", DIMENSION_ERROR),
            ("1,1,2,1,0;", DIMENSION_ERROR),
            ("-1,1,1,1,0;", DIMENSION_ERROR),
            ("0,1,1,1,2;", INPUT_ERROR),
            ("0,x,1,1,0;", INPUT_ERROR),
            ("65536,17,1,1,0;", INPUT_ERROR),
            ("1,1,1,1,0;+0000001", INPUT_ERROR),
            ("1,1,1,1,0;ff000000,", INPUT_ERROR),
            ("１,1,1,1,0;ff000000", INPUT_ERROR),
            ("1,1,1,1,0;ff000000;", INPUT_ERROR),
        ] {
            assert_eq!(resample_case(packet.into()), Err(error.into()));
        }
    }

    struct CountedRows {
        rows: ArrayRows,
        reads: Cell<usize>,
    }
    impl Rows for CountedRows {
        fn width(&self) -> i32 {
            self.rows.width()
        }
        fn height(&self) -> i32 {
            self.rows.height()
        }
        fn read(&self, y: usize, pixels: &mut [u32]) -> Result<(), ScaleError> {
            self.reads.set(self.reads.get() + 1);
            self.rows.read(y, pixels)
        }
        fn write(&mut self, y: usize, pixels: &[u32]) -> Result<(), ScaleError> {
            self.rows.write(y, pixels)
        }
    }

    #[test]
    fn lower_heap_budget_evicts_rows_without_changing_pixels() -> Result<(), ScaleError> {
        let width = 16384;
        let source = CountedRows {
            rows: ArrayRows::new(width, 4, vec![0xff00_0000; width as usize * 4]),
            reads: Cell::new(0),
        };
        let mut small = ArrayRows::new(width, 2, vec![0; width as usize * 2]);
        let mut large = ArrayRows::new(width, 2, vec![0; width as usize * 2]);
        scale(&source, &mut small, true, 0)?;
        assert_eq!(source.reads.get(), 8);
        source.reads.set(0);
        scale(&source, &mut large, true, HOST_MAX_HEAP)?;
        assert_eq!(source.reads.get(), 4);
        assert_eq!(small.pixels, large.pixels);
        assert!(small.pixels.iter().all(|pixel| *pixel == 0xff00_0000));
        Ok(())
    }
}
