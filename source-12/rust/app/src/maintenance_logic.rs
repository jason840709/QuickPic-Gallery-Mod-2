//! Maintenance-layer pure logic with the Android UI and platform shell outside Rust.

use jni::JNIEnv;
use jni::objects::JClass;
use jni::sys::{jfloat, jint, jstring};

fn tap(mode: i32, x: f32, y: f32, width: i32, height: i32) -> i32 {
    if !(1..=7).contains(&mode)
        || width < 3
        || height < 2
        || !x.is_finite()
        || !y.is_finite()
        || x < 0.0
        || y < 0.0
        || x >= width as f32
        || y >= height as f32
    {
        return 0;
    }
    if mode == 1 {
        if y < (height / 2) as f32 {
            return 0;
        }
        if x < (width / 3) as f32 {
            return -1;
        }
        return i32::from(x > ((i64::from(width) * 2) / 3) as f32);
    }
    let h = f64::from(x) / f64::from(width);
    let v = f64::from(y) / f64::from(height);
    let sides = |position| {
        if position < 0.30 {
            -1
        } else if position > 0.70 {
            1
        } else {
            0
        }
    };
    match mode {
        2 => sides(h),
        3 => sides(v),
        4 if h < 0.30 => {
            if v < 0.50 {
                -1
            } else {
                1
            }
        }
        5 if h > 0.70 => {
            if v < 0.50 {
                -1
            } else {
                1
            }
        }
        6 if (0.35..=0.65).contains(&v) => sides(h),
        7 => match (((h * 3.0) as i32).min(2), ((v * 3.0) as i32).min(2)) {
            (0, _) | (1, 0) => -1,
            (2, _) | (1, 2) => 1,
            _ => 0,
        },
        _ => 0,
    }
}
fn indicator(index: i32, count: i32) -> String {
    if count < 1 || !(0..count).contains(&index) {
        return String::new();
    }
    let digits = usize::try_from(count.ilog10() + 1).unwrap_or(10).max(2);
    format!("{:0digits$}/{count:0digits$}", index + 1)
}

// SAFETY: private static TapPageLayout.actionNative(IFFII)I.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_TapPageLayout_actionNative(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    mode: jint,
    x: jfloat,
    y: jfloat,
    w: jint,
    h: jint,
) -> jint {
    tap(mode, x, y, w, h)
}
// SAFETY: private static PageIndicator.formatNative(II)Ljava/lang/String;.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_PageIndicator_formatNative(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    index: jint,
    count: jint,
) -> jstring {
    env.new_string(indicator(index, count))
        .map_or(std::ptr::null_mut(), |s| s.into_raw())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn tap_boundaries_preserve_named_zones_and_java_rounding() {
        assert_eq!(tap(1, 100.0, 49.9, 300, 100), 0);
        assert_eq!(tap(1, 99.9, 50.0, 300, 100), -1);
        assert_eq!(tap(1, 100.0, 50.0, 300, 100), 0);
        assert_eq!(tap(1, 200.0, 50.0, 300, 100), 0);
        assert_eq!(tap(1, 201.0, 50.0, 300, 100), 1);
        assert_eq!(tap(2, 70.0, 0.0, 100, 100), 0);
        assert_eq!(tap(3, 0.0, 71.0, 100, 100), 1);
        assert_eq!(tap(4, 29.0, 50.0, 100, 100), 1);
        assert_eq!(tap(5, 71.0, 49.0, 100, 100), -1);
        assert_eq!(tap(6, 0.0, 35.0, 100, 100), -1);
        assert_eq!(tap(6, 71.0, 66.0, 100, 100), 0);
        assert_eq!(tap(7, 50.0, 20.0, 100, 100), -1);
        assert_eq!(tap(7, 50.0, 50.0, 100, 100), 0);
        assert_eq!(tap(7, 50.0, 80.0, 100, 100), 1);
    }

    #[test]
    fn tap_rejects_bad_geometry_without_overflow() {
        for mode in -3..=10 {
            assert_eq!(tap(mode, f32::INFINITY, 3.0, 100, 100), 0);
            assert_eq!(tap(mode, 0.0, f32::NAN, 100, 100), 0);
            assert_eq!(tap(mode, 100.0, 0.0, 100, 100), 0);
            assert_eq!(tap(mode, 0.0, 0.0, i32::MIN, 100), 0);
        }
        assert_eq!(tap(1, 2_000_000_000.0, 75.0, i32::MAX, 100), 1);
        assert_eq!(tap(1, i32::MAX as f32, 75.0, i32::MAX, 100), 0);
    }

    #[test]
    fn indicator_matches_zero_padding_and_max_int() {
        for (index, count, label) in [
            (-1, 2, ""),
            (0, 0, ""),
            (1, 1, ""),
            (0, 1, "01/01"),
            (9, 99, "10/99"),
            (9, 100, "010/100"),
            (99, 100, "100/100"),
            (i32::MAX - 1, i32::MAX, "2147483647/2147483647"),
        ] {
            assert_eq!(indicator(index, count), label);
        }
    }
}
