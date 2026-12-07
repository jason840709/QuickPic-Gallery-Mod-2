//! SVG command decoding for the legacy Android Picture renderer.
//! Geometry is resolved here and Canvas-specific opcodes are replayed in Java.
use jni::{
    JNIEnv,
    objects::{JClass, JString},
    sys::jfloatArray,
};
use std::ptr::null_mut;

#[derive(Clone, Copy, Default, PartialEq)]
struct Point(f32, f32);
impl Point {
    fn add(self, other: Self) -> Self { Self(self.0 + other.0, self.1 + other.1) }
    fn reflected(self, control: Self) -> Self { Self(2.0 * self.0 - control.0, 2.0 * self.1 - control.1) }
}

struct Tokens<'a> { text: &'a str, index: usize }
impl Tokens<'_> {
    fn next(&self) -> Option<u8> { self.text.as_bytes().get(self.index).copied() }
    fn separators(&mut self) {
        while matches!(self.next(), Some(b' ' | b'\r' | b'\n' | b'\t' | b',')) { self.index += 1; }
    }
    fn digits(&mut self) -> usize {
        let start = self.index;
        while matches!(self.next(), Some(b'0'..=b'9')) { self.index += 1; }
        self.index - start
    }
    fn number(&mut self) -> Option<f32> {
        self.separators();
        let start = self.index;
        if matches!(self.next(), Some(b'+' | b'-')) { self.index += 1; }
        let mut digits = self.digits();
        if self.next() == Some(b'.') {
            self.index += 1;
            digits += self.digits();
        }
        if digits == 0 { return None; }
        if matches!(self.next(), Some(b'e' | b'E')) {
            self.index += 1;
            if matches!(self.next(), Some(b'+' | b'-')) { self.index += 1; }
            if self.digits() == 0 { return None; }
        }
        let value: f32 = self.text[start..self.index].parse().ok()?;
        value.is_finite().then_some(value)
    }
    fn point(&mut self) -> Option<Point> { Some(Point(self.number()?, self.number()?)) }
}

fn relative(value: Point, at: Point, relat: bool) -> Point {
    if relat { at.add(value) } else { value }
}
fn cubic(out: &mut Vec<f32>, first: Point, second: Point, to: Point) {
    out.extend([4.0, first.0, first.1, second.0, second.1, to.0, to.1]);
}

fn arc(out: &mut Vec<f32>, from: Point, to: Point, radii: Point, degrees: f32, large: bool, sweep: bool) {
    if from == to { return; }
    let (mut rx, mut ry) = (f64::from(radii.0).abs(), f64::from(radii.1).abs());
    if rx == 0.0 || ry == 0.0 {
        out.extend([1.0, to.0, to.1]);
        return;
    }
    let (x0, y0, x1, y1) = (f64::from(from.0), f64::from(from.1), f64::from(to.0), f64::from(to.1));
    let (sin, cos) = (f64::from(degrees) % 360.0).to_radians().sin_cos();
    let (mid_x, mid_y) = ((x0 - x1) / 2.0, (y0 - y1) / 2.0);
    let (x, y) = (cos * mid_x + sin * mid_y, -sin * mid_x + cos * mid_y);
    let ellipse = x * x / (rx * rx) + y * y / (ry * ry);
    if ellipse > 1.0 {
        let correction = ellipse.sqrt();
        rx *= correction; ry *= correction;
    }
    let (rx2, ry2, x2, y2) = (rx * rx, ry * ry, x * x, y * y);
    let sign = if large == sweep { -1.0 } else { 1.0 };
    let factor = sign * (((rx2 * ry2 - rx2 * y2 - ry2 * x2) / (ry2 * x2 + rx2 * y2)).max(0.0)).sqrt();
    let (center_x, center_y) = (factor * rx * y / ry, factor * -ry * x / rx);
    let (cx, cy) = ((x0 + x1) / 2.0 + cos * center_x - sin * center_y,
                    (y0 + y1) / 2.0 + cos * center_y + sin * center_x);
    let (ux, uy, vx, vy) = ((x - center_x) / rx, (y - center_y) / ry,
                            (-x - center_x) / rx, (-y - center_y) / ry);
    let start = uy.atan2(ux).to_degrees() % 360.0;
    let mut sweep_angle = (ux * vy - uy * vx).atan2(ux * vx + uy * vy).to_degrees();
    if sweep && sweep_angle < 0.0 { sweep_angle += 360.0; }
    if !sweep && sweep_angle > 0.0 { sweep_angle -= 360.0; }
    // The historical painter used addArc on the axis-aligned bounds, even
    // when computing the center using a rotated SVG elliptical arc.
    out.extend([6.0, (cx-rx) as f32, (cy-ry) as f32, (cx+rx) as f32,
                (cy+ry) as f32, start as f32, (sweep_angle % 360.0) as f32]);
}

pub(crate) fn commands(source: &str) -> Option<Vec<f32>> {
    let mut tokens = Tokens { text: source, index: 0 };
    let mut out = Vec::new();
    let (mut at, mut origin, mut last_control) = (Point::default(), Point::default(), Point::default());
    let mut command = 0;
    loop {
        tokens.separators();
        let Some(next) = tokens.next() else { return Some(out); };
        if next.is_ascii_alphabetic() {
            command = next;
            tokens.index += 1;
        }
        let relat = command.is_ascii_lowercase();
        let old = at;
        let mut control = None;
        match command.to_ascii_uppercase() {
            b'M' => {
                let p = tokens.point()?;
                at = relative(p, old, relat);
                origin = at;
                out.extend([if relat { 3.0 } else { 0.0 }, p.0, p.1]);
                command = if relat { b'l' } else { b'L' };
            }
            b'L' => {
                let p = tokens.point()?;
                at = relative(p, old, relat);
                out.extend([if relat { 2.0 } else { 1.0 }, p.0, p.1]);
            }
            b'H' | b'V' => {
                let value = tokens.number()?;
                let horizontal = command.eq_ignore_ascii_case(&b'H');
                let p = if horizontal {
                    Point(value, if relat { 0.0 } else { old.1 })
                } else {
                    Point(if relat { 0.0 } else { old.0 }, value)
                };
                at = relative(p, old, relat);
                out.extend([if relat { 2.0 } else { 1.0 }, p.0, p.1]);
            }
            b'C' | b'S' | b'Q' | b'T' => {
                let (c1, c2) = match command.to_ascii_uppercase() {
                    b'C' => (relative(tokens.point()?, old, relat), relative(tokens.point()?, old, relat)),
                    b'S' => (old.reflected(last_control), relative(tokens.point()?, old, relat)),
                    b'Q' => (old, relative(tokens.point()?, old, relat)),
                    _ => (old, old.reflected(last_control)),
                };
                at = relative(tokens.point()?, old, relat);
                cubic(&mut out, c1, c2, at);
                control = Some(c2);
            }
            b'A' => {
                let r = tokens.point()?;
                let degrees = tokens.number()?;
                let large = tokens.number()? as i32 == 1;
                let sweep = tokens.number()? as i32 == 1;
                at = relative(tokens.point()?, old, relat);
                arc(&mut out, old, at, r, degrees, large, sweep);
            }
            b'Z' => {
                out.push(5.0);
                at = origin;
                command = 0;
            }
            _ => return None,
        }
        last_control = control.unwrap_or(at);
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_SvgPath_nativeCommands(
    mut env: JNIEnv<'_>, _: JClass<'_>, source: JString<'_>,
) -> jfloatArray {
    (|| {
        let source: String = env.get_string(&source).ok()?.into();
        let commands = commands(&source)?;
        let result = env.new_float_array(i32::try_from(commands.len()).ok()?).ok()?;
        env.set_float_array_region(&result, 0, &commands).ok()?;
        Some(result.into_raw())
    })().unwrap_or(null_mut())
}
