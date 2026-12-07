use super::{gif_structure::normalize, png_verify::verify};
use std::io::Cursor;

fn gif_fixture(gce: Option<u8>) -> Vec<u8> {
    let mut gif = b"GIF87a\x01\0\x01\0\0\0\0".to_vec();
    if let Some(delay) = gce {
        gif.extend([0x21, 0xf9, 4, 0, delay, 0, 0, 0]);
    }
    gif.extend(b",\0\0\0\0\x01\0\x01\0\0\x02\x02D\x01\0;");
    gif
}

#[test]
fn gif_zero_one_and_missing_delays_are_movie_addressable() {
    for delay in [None, Some(0), Some(1), Some(7)] {
        let raw = gif_fixture(delay);
        let movie = normalize(&raw).unwrap();
        let expected = if delay == Some(7) { 70 } else { 100 };
        assert_eq!(
            (movie.width, movie.height, movie.duration),
            (1, 1, expected)
        );
        assert_eq!(movie.delays, vec![expected]);
        assert_eq!(movie.starts, vec![0]);
        assert_eq!(
            &movie.data[13..21],
            &[0x21, 0xf9, 4, 0, (expected / 10) as u8, 0, 0, 0]
        );
        assert_eq!(
            &movie.data[21..],
            &raw[if delay.is_some() { 21 } else { 13 }..]
        );
    }
}

#[test]
fn gif_truncated_sub_block_or_outside_frame_never_produces_movie_data() {
    let mut raw = gif_fixture(None);
    raw.truncate(raw.len() - 3);
    assert!(normalize(&raw).is_none());
    let mut raw = gif_fixture(None);
    raw[18] = 2;
    assert!(normalize(&raw).is_none());
}

#[test]
fn png_crc_dimensions_and_exact_end_are_required() {
    // 1x1 opaque RGB with a single zlib-compressed scanline.
    let png = b"\x89\x50\x4e\x47\x0d\x0a\x1a\x0a\x00\x00\x00\x0d\x49\x48\x44\x52\x00\x00\x00\x01\x00\x00\x00\x01\x08\x02\x00\x00\x00\x90\x77\x53\xde\x00\x00\x00\x0c\x49\x44\x41\x54\x78\x9c\x63\xf8\xcf\xc0\x00\x00\x03\x01\x01\x00\xc9\xfe\x92\xef\x00\x00\x00\x00\x49\x45\x4e\x44\xae\x42\x60\x82";
    assert!(verify(Cursor::new(png), png.len() as u64, 1, 1, 128).is_ok());
    assert!(verify(Cursor::new(png), png.len() as u64, 2, 1, 128).is_err());
    let mut damaged = png.to_vec();
    damaged[44] ^= 1;
    assert!(verify(Cursor::new(&damaged), damaged.len() as u64, 1, 1, 128).is_err());
    damaged[44] ^= 1;
    damaged.push(0);
    assert!(verify(Cursor::new(&damaged), damaged.len() as u64, 1, 1, 128).is_err());
    assert!(verify(Cursor::new(png), png.len() as u64, 1, 1, 57).is_err());
}
