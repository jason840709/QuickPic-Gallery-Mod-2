//! Cold-path product rules for settings and export geometry.

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn defaults_and_legacy_migration_only_fill_absent_preferences() {
        let all_missing = preference_updates(3, 720, 29, true, 0b01000);
        assert_eq!(all_missing, 0b1111);
        assert_eq!(preference_updates(3, 720, 29, true, 0b11111), 0);
        assert_eq!(preference_updates(3, 719, 18, true, 0), 0b1000);
        assert_eq!(preference_updates(0, 1080, 34, false, 0), 0b1000);
        assert_eq!(theme_migration(true, 4), 1 | (1_i64 << 32));
        assert_eq!(theme_migration(false, 4), 4);
        assert_eq!(theme_migration(false, i32::MIN), i64::from(i32::MIN as u32));
    }

    #[test]
    fn intervals_keep_legacy_integer_semantics_and_exact_menu_order() {
        assert_eq!(interval_choices(), [3, 5, 10, 30, 60]);
        assert_eq!(interval_value(0), 0);
        assert_eq!(interval_value(-2), -2);
        assert_eq!(interval_value(i64::from(i32::MAX) + 1), 3);
        assert_eq!(interval_value(i64::from(i32::MIN) - 1), 3);
    }

    #[test]
    fn crop_presets_keep_ratio_order_and_filter_sizes_by_area() {
        assert_eq!(
            &crop_presets(800, 600, 480_000)[..18],
            &[1, 1, 3, 2, 2, 3, 4, 3, 3, 4, 5, 3, 3, 5, 16, 9, 9, 16]
        );
        let portrait = crop_presets(600, 800, 480_000);
        assert_eq!(
            &portrait[..18],
            &[1, 1, 2, 3, 3, 2, 3, 4, 4, 3, 3, 5, 5, 3, 9, 16, 16, 9]
        );
        assert_eq!(&portrait[18..], &[600, 800, 480, 640, 240, 320]);
        assert_eq!(crop_presets(10, 10, 0).len(), 18);
    }

    #[test]
    fn wallpaper_defaults_follow_existing_portrait_and_square_rules() {
        assert_eq!(
            wallpaper_dimensions(true, 1920, 1080, 0, 100),
            [1080, 1920, 1920, 1920]
        );
        assert_eq!(
            wallpaper_dimensions(false, 1920, 1080, 2480, 1860),
            [1920, 1080, 2480, 1860]
        );
        assert_eq!(
            wallpaper_dimensions(true, 1080, 1920, 10, 20),
            [1080, 1920, 10, 20]
        );
    }

    #[test]
    fn clamp_matches_rectf_intersection_including_disjoint_and_nan() {
        assert_eq!(
            intersect([0., 1., 8., 9.], [2., 0., 7., 8.]),
            [2., 1., 7., 8.]
        );
        assert_eq!(
            intersect([0., 0., 2., 2.], [2., 0., 8., 8.]),
            [0., 0., 2., 2.]
        );
        let rect = intersect([f32::NAN, 0., 2., 2.], [0., 0., 10., 10.]);
        assert!(rect[0].is_nan());
    }
}

// Input bits describe persisted presence, not the corresponding values.
fn preference_updates(device: i32, screen: i32, api: i32, can_auto_hide: bool, state: i32) -> i32 {
    let absent = |bit| state & (1 << bit) == 0;
    i32::from(device == 3 && screen >= 720 && absent(0))
        | (i32::from(api >= 19 && can_auto_hide && absent(1)) << 1)
        | (i32::from(absent(2) && !absent(3)) << 2)
        | (i32::from(absent(4)) << 3)
}

fn theme_migration(legacy_black: bool, value: i32) -> i64 {
    if legacy_black {
        1 | (1_i64 << 32)
    } else {
        i64::from(value as u32)
    }
}

const INTERVAL_DEFAULT: i32 = 3;
fn interval_choices() -> [i32; 5] {
    [INTERVAL_DEFAULT, 5, 10, 30, 60]
}

fn interval_value(parsed: i64) -> i32 {
    i32::try_from(parsed).unwrap_or(INTERVAL_DEFAULT)
}

fn crop_presets(width: i32, height: i32, area: i64) -> Vec<i32> {
    const RATIOS: [[i32; 2]; 5] = [[1, 1], [2, 3], [3, 4], [3, 5], [9, 16]];
    const SIZES: [[i32; 2]; 7] = [
        [2560, 1600],
        [1920, 1200],
        [1280, 800],
        [1024, 768],
        [800, 600],
        [640, 480],
        [320, 240],
    ];
    let landscape = width >= height;
    let mut values = Vec::with_capacity(32);
    for [x, y] in RATIOS {
        values.extend(if landscape { [y, x] } else { [x, y] });
        if x != y {
            values.extend(if landscape { [x, y] } else { [y, x] });
        }
    }
    for [x, y] in SIZES {
        if i64::from(x) * i64::from(y) <= area {
            values.extend(if landscape { [x, y] } else { [y, x] });
        }
    }
    values
}

fn wallpaper_dimensions(portrait: bool, mut w: i32, mut h: i32, dw: i32, dh: i32) -> [i32; 4] {
    if portrait && w > h {
        std::mem::swap(&mut w, &mut h);
    }
    if dw <= 0 || dh <= 0 {
        let edge = w.max(h);
        [w, h, edge, edge]
    } else {
        [w, h, dw, dh]
    }
}

fn intersect(selection: [f32; 4], bounds: [f32; 4]) -> [f32; 4] {
    let [l, t, r, b] = selection;
    let [bl, bt, br, bb] = bounds;
    // Match RectF.intersect, which leaves the rectangle unchanged for no overlap.
    if l < br && bl < r && t < bb && bt < b {
        [l.max(bl), t.max(bt), r.min(br), b.min(bb)]
    } else {
        selection
    }
}

use jni::JNIEnv;
use jni::objects::JClass;
use jni::sys::{jboolean, jfloat, jfloatArray, jint, jintArray, jlong};

fn ints(env: &JNIEnv<'_>, values: &[i32]) -> jintArray {
    let Ok(out) = env.new_int_array(values.len() as i32) else {
        return std::ptr::null_mut();
    };
    if env.set_int_array_region(&out, 0, values).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustMaintenanceRules_preferencePlan(
    _: JNIEnv<'_>,
    _: JClass<'_>,
    device: jint,
    screen: jint,
    api: jint,
    can_hide: jboolean,
    state: jint,
    theme_kind: jint,
    theme: jint,
) -> jlong {
    let changes = i64::from(preference_updates(
        device,
        screen,
        api,
        can_hide != 0,
        state,
    ));
    if theme_kind == 0 {
        changes
    } else {
        let migrated = theme_migration(theme_kind == 2, theme);
        (migrated as u32 as i64) << 32 | (migrated >> 32 & 1) << 5 | 1 << 4 | changes
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustMaintenanceRules_intervalSettings(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    parsed: jlong,
) -> jintArray {
    let [a, b, c, d, e] = interval_choices();
    ints(&env, &[interval_value(parsed), a, b, c, d, e])
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustMaintenanceRules_cropPresets(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    w: jint,
    h: jint,
    area: jlong,
) -> jintArray {
    ints(&env, &crop_presets(w, h, area))
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustMaintenanceRules_wallpaperDimensions(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    portrait: jboolean,
    w: jint,
    h: jint,
    dw: jint,
    dh: jint,
) -> jintArray {
    ints(&env, &wallpaper_dimensions(portrait != 0, w, h, dw, dh))
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustMaintenanceRules_intersectOnSave(
    env: JNIEnv<'_>,
    _: JClass<'_>,
    l: jfloat,
    t: jfloat,
    r: jfloat,
    b: jfloat,
    bl: jfloat,
    bt: jfloat,
    br: jfloat,
    bb: jfloat,
) -> jfloatArray {
    let result = intersect([l, t, r, b], [bl, bt, br, bb]);
    let Ok(out) = env.new_float_array(4) else {
        return std::ptr::null_mut();
    };
    if env.set_float_array_region(&out, 0, &result).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
}
