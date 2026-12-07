//! Geometry from the Android screensaver exporter. The platform still decodes
//! pixels, uses the resulting matrix, and writes the PNG.
use jni::JNIEnv;
use jni::objects::{JClass, JDoubleArray};
use jni::sys::{jdouble, jdoubleArray, jfloatArray, jint};
use std::ptr;

#[derive(Clone, Copy, Debug, PartialEq)]
struct Crop {
    left: f64,
    top: f64,
    width: f64,
    height: f64,
}

impl Crop {
    fn values(self) -> [f64; 4] {
        [self.left, self.top, self.width, self.height]
    }
}

fn centered(source: [i32; 2], output: [i32; 2]) -> Option<Crop> {
    let [sw, sh] = source;
    let [width, height] = output;
    if sw <= 0 || sh <= 0 || width <= 0 || height <= 0 {
        return None;
    }
    let (mut cw, mut ch) = (f64::from(sw), f64::from(sh));
    if i64::from(sw) * i64::from(height) > i64::from(sh) * i64::from(width) {
        cw = f64::from(sh) * f64::from(width) / f64::from(height);
    } else {
        ch = f64::from(sw) * f64::from(height) / f64::from(width);
    }
    Some(Crop {
        left: (f64::from(sw) - cw) / 2.0,
        top: (f64::from(sh) - ch) / 2.0,
        width: cw,
        height: ch,
    })
}

fn checked(crop: Crop, source: [i32; 2], output: [i32; 2]) -> bool {
    crop.values().into_iter().all(f64::is_finite)
        && crop.left >= 0.0
        && crop.top >= 0.0
        && crop.width > 0.0
        && crop.height > 0.0
        && crop.left + crop.width <= f64::from(source[0]) + 0.001
        && crop.top + crop.height <= f64::from(source[1]) + 0.001
        && (crop.width / crop.height - f64::from(output[0]) / f64::from(output[1])).abs() <= 0.0001
}

fn in_encoded_image(crop: Crop, raw: [i32; 2], orientation: i32) -> Crop {
    let [left, top, width, height] = crop.values();
    let [rw, rh] = raw.map(f64::from);
    let (x, y, w, h) = match orientation {
        2 => (rw - left - width, top, width, height),
        3 => (rw - left - width, rh - top - height, width, height),
        4 => (left, rh - top - height, width, height),
        5 => (top, left, height, width),
        6 => (top, rh - left - width, height, width),
        7 => (rw - top - height, rh - left - width, height, width),
        8 => (rw - top - height, left, height, width),
        _ => return crop,
    };
    Crop {
        left: x,
        top: y,
        width: w,
        height: h,
    }
}

fn plan(
    raw: [i32; 2],
    orientation: i32,
    output: [i32; 2],
    selection: Option<Crop>,
) -> Option<[f64; 9]> {
    let [rw, rh] = raw;
    let [w, h] = output;
    if rw <= 0 || rh <= 0 || w <= 0 || h <= 0 {
        return None;
    }
    let swapped = (5..=8).contains(&orientation);
    let source = if swapped { [rh, rw] } else { raw };
    let crop = match selection {
        Some(crop) if checked(crop, source, output) => crop,
        Some(_) => return None,
        None => centered(source, output)?,
    };
    let encoded = in_encoded_image(crop, raw, orientation);
    let [width, height] = if swapped { [h, w] } else { output };
    let (width, height) = (f64::from(width), f64::from(height));
    let mut sample = 1_i32;
    while let Some(next) = sample.checked_mul(2_i32) {
        if encoded.width / f64::from(next) < width || encoded.height / f64::from(next) < height {
            break;
        }
        sample = next;
    }
    let [left, top, cw, ch] = crop.values();
    Some([
        left,
        top,
        cw,
        ch,
        f64::from((encoded.left.floor() as i32).max(0)),
        f64::from((encoded.top.floor() as i32).max(0)),
        f64::from(((encoded.left + encoded.width).ceil() as i32).min(rw)),
        f64::from(((encoded.top + encoded.height).ceil() as i32).min(rh)),
        f64::from(sample),
    ])
}

fn matrix(
    region: [i32; 4],
    decoded: [i32; 2],
    raw: [i32; 2],
    orientation: i32,
    crop: Crop,
    output: [i32; 2],
) -> [f32; 9] {
    let [rw, rh] = raw.map(f64::from);
    let (a, b, c, d, e, f) = match orientation {
        2 => (-1.0, 0.0, rw, 0.0, 1.0, 0.0),
        3 => (-1.0, 0.0, rw, 0.0, -1.0, rh),
        4 => (1.0, 0.0, 0.0, 0.0, -1.0, rh),
        5 => (0.0, 1.0, 0.0, 1.0, 0.0, 0.0),
        6 => (0.0, -1.0, rh, 1.0, 0.0, 0.0),
        7 => (0.0, -1.0, rh, -1.0, 0.0, rw),
        8 => (0.0, 1.0, 0.0, -1.0, 0.0, rw),
        _ => (1.0, 0.0, 0.0, 0.0, 1.0, 0.0),
    };
    let [left, top, width, height] = region.map(f64::from);
    let sx = width / f64::from(decoded[0]);
    let sy = height / f64::from(decoded[1]);
    let ox = f64::from(output[0]) / crop.width;
    let oy = f64::from(output[1]) / crop.height;
    [
        (ox * a * sx) as f32,
        (ox * b * sy) as f32,
        (ox * (a * left + b * top + c - crop.left)) as f32,
        (oy * d * sx) as f32,
        (oy * e * sy) as f32,
        (oy * (d * left + e * top + f - crop.top)) as f32,
        0.0,
        0.0,
        1.0,
    ]
}

fn write_doubles(env: &JNIEnv<'_>, values: &[f64]) -> jni::errors::Result<jdoubleArray> {
    let out = env.new_double_array(values.len() as jint)?;
    env.set_double_array_region(&out, 0, values)?;
    Ok(out.into_raw())
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
#[cfg_attr(feature = "clean-app", unsafe(export_name = "Java_io_quickpic_eink_core_NativeCore_cropCenter"))]
pub extern "system" fn Java_com_alensw_jni_RustScreensaverGeometry_center(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    sw: jint,
    sh: jint,
    w: jint,
    h: jint,
) -> jdoubleArray {
    centered([sw, sh], [w, h])
        .and_then(|crop| write_doubles(&env, &crop.values()).ok())
        .unwrap_or(ptr::null_mut())
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
#[cfg_attr(feature = "clean-app", unsafe(export_name = "Java_io_quickpic_eink_core_NativeCore_cropPlan"))]
pub extern "system" fn Java_com_alensw_jni_RustScreensaverGeometry_computePlan(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    selection: JDoubleArray<'_>,
    rw: jint,
    rh: jint,
    orientation: jint,
    w: jint,
    h: jint,
) -> jdoubleArray {
    let selected = if selection.is_null() {
        None
    } else {
        let mut values = [0.0; 4];
        if env.get_array_length(&selection).ok() != Some(4)
            || env
                .get_double_array_region(&selection, 0, &mut values)
                .is_err()
        {
            return ptr::null_mut();
        }
        let [left, top, width, height] = values;
        Some(Crop {
            left,
            top,
            width,
            height,
        })
    };
    plan([rw, rh], orientation, [w, h], selected)
        .and_then(|data| write_doubles(&env, &data).ok())
        .unwrap_or(ptr::null_mut())
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
#[cfg_attr(feature = "clean-app", unsafe(export_name = "Java_io_quickpic_eink_core_NativeCore_cropAffine"))]
pub extern "system" fn Java_com_alensw_jni_RustScreensaverGeometry_affine(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    left: jint,
    top: jint,
    region_width: jint,
    region_height: jint,
    decoded_width: jint,
    decoded_height: jint,
    rw: jint,
    rh: jint,
    orientation: jint,
    crop_left: jdouble,
    crop_top: jdouble,
    crop_width: jdouble,
    crop_height: jdouble,
    w: jint,
    h: jint,
) -> jfloatArray {
    let Ok(out) = env.new_float_array(9) else {
        return ptr::null_mut();
    };
    let data = matrix(
        [left, top, region_width, region_height],
        [decoded_width, decoded_height],
        [rw, rh],
        orientation,
        Crop {
            left: crop_left,
            top: crop_top,
            width: crop_width,
            height: crop_height,
        },
        [w, h],
    );
    if env.set_float_array_region(&out, 0, &data).is_err() {
        return ptr::null_mut();
    }
    out.into_raw()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn fractional_center_and_rotation_keep_original_dimensions() {
        assert_eq!(
            centered([10_000, 10_000], [1860, 2480]).unwrap().values(),
            [1250.0, 0.0, 7500.0, 10000.0]
        );
        assert_eq!(
            plan([400, 200], 6, [100, 100], None).unwrap(),
            [0.0, 100.0, 200.0, 200.0, 100.0, 0.0, 300.0, 200.0, 2.0]
        );
        let fractional = centered([400, 199], [3, 2]).unwrap();
        assert_eq!(fractional.values(), [50.75, 0.0, 298.5, 199.0]);
        assert!(centered([0, 1], [1, 1]).is_none());
    }

    #[test]
    fn manual_edges_and_nan_are_checked_before_planning() {
        let mut crop = Crop {
            left: 20.5,
            top: 0.0,
            width: 160.0,
            height: 200.0,
        };
        let data = plan([400, 200], 1, [80, 100], Some(crop)).unwrap();
        assert_eq!(
            data,
            [20.5, 0.0, 160.0, 200.0, 20.0, 0.0, 181.0, 200.0, 2.0]
        );
        crop.width = f64::NAN;
        assert!(plan([400, 200], 1, [80, 100], Some(crop)).is_none());
        crop.width = 160.0;
        crop.top = 0.002;
        assert!(plan([400, 200], 1, [80, 100], Some(crop)).is_none());
    }

    #[test]
    fn orientation_uses_the_decoded_region_and_retains_negative_scale() {
        let crop = centered([200, 400], [100, 100]).unwrap();
        let result = matrix(
            [100, 0, 200, 200],
            [100, 100],
            [400, 200],
            6,
            crop,
            [100, 100],
        );
        assert_eq!(result, [0.0, -1.0, 100.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0]);
    }
}
