use crate::{lock_credentials as lock, svg_path as svg};

#[test]
fn setup_keeps_pin_and_pattern_modes_and_accepts_only_the_same_input() {
    let salt = *b"fixed-test-salt!";
    let pin = lock::stored("0315", &salt).unwrap();
    let pattern = lock::stored("aei", &salt).unwrap();
    assert!(pin.starts_with("0$1$"));
    assert!(pin.ends_with("7eab88759eea5aefd981c8e59dfcfcd5bf25a2c45b8778527ac3f61543a9dc0d"));
    assert!(pattern.starts_with("a$1$"));
    assert_ne!(pin, lock::stored("0315", &[0; 16]).unwrap());
    assert!(lock::matches(&pin, "0315"));
    assert!(!lock::matches(&pin, "315"));
    assert!(lock::matches(&pattern, "aei"));
    assert!(!lock::matches(&pattern, "iea"));
    assert!(lock::stored("", &salt).is_none());
    assert!(lock::stored("a1", &salt).is_none());
    assert!(!lock::matches("0$1$broken", "0$1$broken"));
}

#[test]
fn old_installs_accept_their_preexisting_pin_and_pattern() {
    assert!(lock::matches("0315", "0315"));
    assert!(lock::matches("aeh", "aeh"));
    assert!(!lock::matches("aeh", "aei"));
    assert!(!lock::matches("0315", ""));
}

#[test]
fn path_compact_numbers_and_implicit_lines() {
    assert_eq!(
        svg::commands("M1e1,12-3.5.25h5v-3z").unwrap(),
        [0., 10., 12., 1., -3.5, 0.25, 2., 5., 0., 2., 0., -3., 5.]
    );
    assert!(svg::commands("M10").is_none());
    assert!(svg::commands("M1e999 1").is_none());
}

#[test]
fn path_cubic_reflection_and_original_quadratic_rendering() {
    assert_eq!(
        svg::commands("M1 2 C3 4 5 6 7 8 s1 3 2 2 Q11 12 13 14 T15 16").unwrap(),
        [0.,1.,2., 4.,3.,4.,5.,6.,7.,8., 4.,9.,10.,8.,11.,9.,10.,
         4.,9.,10.,11.,12.,13.,14., 4.,13.,14.,15.,16.,15.,16.]
    );
}

#[test]
fn arc_preserves_the_legacy_canvas_oval_and_angular_direction() {
    let data = svg::commands("M10 5A5 5 0 0 1 5 10").unwrap();
    assert_eq!(&data[..4], &[0.,10.,5.,6.]);
    for (actual, want) in data[4..].iter().zip([0.,0.,10.,10.,0.,90.]) {
        assert!((actual-want).abs() < 0.001, "{actual} != {want}");
    }
}

#[test]
fn all_bundled_svg_paths_are_decodable() {
    use std::{fs, path::Path};
    let dir = Path::new(env!("CARGO_MANIFEST_DIR"))
        .join("../reference/apk-decoded/res/raw");
    let mut files = 0;
    let mut paths = 0;
    for asset in fs::read_dir(dir).unwrap() {
        let asset = asset.unwrap().path();
        if asset.extension().and_then(|s| s.to_str()) != Some("svg") { continue; }
        files += 1;
        let text = fs::read_to_string(&asset).unwrap();
        // Only read the raw path attribute and avoid interpreting XML
        // in the fixture-side oracle.
        for path in text.split("<path").skip(1) {
            let tag_end = path.find('>').unwrap_or(path.len());
            let attr = &path[..tag_end];
            for (marker, delimiter) in [("d=\"", '"'), ("d='", '\'')] {
                let Some((start, _)) = attr.match_indices(marker)
                    .find(|(i, _)| *i > 0 && attr.as_bytes()[i-1].is_ascii_whitespace())
                else { continue; };
                let tail = &attr[start+marker.len()..];
                let data = tail.split(delimiter).next().unwrap();
                assert!(svg::commands(data).is_some(), "{}: {data}", asset.display());
                paths += 1;
                break;
            }
        }
    }
    assert!(files >= 50 && paths >= 80, "{files} SVG files, {paths} paths");
}
