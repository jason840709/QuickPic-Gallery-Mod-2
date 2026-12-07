use super::exif::{Jpeg, rotate, save};
use std::fs::{self, OpenOptions};
use std::io::{Read, Seek, SeekFrom, Write};

fn bytes(little: bool, orientation: bool) -> Vec<u8> {
    let p16 = |n: u16| {
        if little {
            n.to_le_bytes()
        } else {
            n.to_be_bytes()
        }
    };
    let p32 = |n: u32| {
        if little {
            n.to_le_bytes()
        } else {
            n.to_be_bytes()
        }
    };
    let mut tiff = b"Exif\0\0".to_vec();
    tiff.extend(if little { b"II" } else { b"MM" });
    tiff.extend(p16(42));
    tiff.extend(p32(8));
    tiff.extend(p16(if orientation { 2 } else { 1 }));
    if orientation {
        tiff.extend(p16(274));
        tiff.extend(p16(3));
        tiff.extend(p32(1));
        tiff.extend(p16(1));
        tiff.extend([0, 0]);
    }
    tiff.extend(p16(37500));
    tiff.extend(p16(7));
    tiff.extend(p32(9));
    tiff.extend(p32(60));
    tiff.extend([0; 4]);
    tiff.resize(66, 0);
    tiff.extend(b"MakerNote");
    let mut jpeg = b"\xff\xd8\xff\xe1".to_vec();
    jpeg.extend(((tiff.len() + 2) as u16).to_be_bytes());
    jpeg.extend(tiff);
    jpeg.extend(
        b"\xff\xc0\0\x0b\x08\0\x05\0\x07\x01\x01\x11\0\xff\xda\0\x02\x12\x33\xff\0\x56\xff\xd9",
    );
    jpeg
}

#[test]
fn orientations_preserve_opaque_offsets_and_seek_position_both_endian_orders() {
    for little in [false, true] {
        for orientation in [false, true] {
            let dir = std::env::temp_dir().join(format!(
                "qp-exif-{}-{little}-{orientation}",
                std::process::id()
            ));
            fs::create_dir(&dir).unwrap();
            let path = dir.join("frame.jpg");
            let original = bytes(little, orientation);
            let mut fd = OpenOptions::new()
                .read(true)
                .write(true)
                .create_new(true)
                .open(&path)
                .unwrap();
            fd.write_all(&original).unwrap();
            fd.seek(SeekFrom::Start(3)).unwrap();
            for degrees in [90, 180, 270] {
                let result = rotate(&fd, degrees, &dir).unwrap();
                assert_eq!(result.info(4), degrees);
                assert_eq!((result.info(1), result.info(2)), (7, 5));
                let after = fs::read(&path).unwrap();
                assert_eq!(&after[72..81], b"MakerNote");
                assert_eq!(&after[after.len() - 7..], &original[original.len() - 7..]);
                assert_eq!(fd.stream_position().unwrap(), 3);
            }
            let mut byte = [0];
            fd.read_exact(&mut byte).unwrap();
            assert!(fs::read_dir(&dir).unwrap().count() == 1);
            fs::remove_dir_all(dir).unwrap();
        }
    }
}

#[test]
fn bogus_tiff_offset_and_duplicate_app1_cannot_be_rewritten() {
    let mut malformed = bytes(true, true);
    malformed[16..20].copy_from_slice(&u32::MAX.to_le_bytes());
    let jpeg = Jpeg::from_bytes(&malformed).unwrap();
    assert!(jpeg.edited_for_test(6).is_err());
    let mut duplicate = bytes(true, true);
    let segment = duplicate[2..81].to_vec();
    duplicate.splice(2..2, segment);
    assert!(
        Jpeg::from_bytes(&duplicate)
            .unwrap()
            .edited_for_test(6)
            .is_err()
    );
    assert!(Jpeg::from_bytes(&malformed[..12]).is_err());
}

#[test]
fn metadata_save_retains_source_and_destination_pixels() {
    let dir = std::env::temp_dir().join(format!("qp-exif-save-{}", std::process::id()));
    fs::create_dir(&dir).unwrap();
    let src = dir.join("src.jpg");
    let dst = dir.join("dst.jpg");
    let input = bytes(true, false);
    let mut target = bytes(false, true);
    let n = target.len();
    target[n - 5] = 0xab;
    fs::write(&src, &input).unwrap();
    fs::write(&dst, &target).unwrap();
    let source = fs::File::open(&src).unwrap();
    let dest = OpenOptions::new()
        .read(true)
        .write(true)
        .open(&dst)
        .unwrap();
    let result = save(&source, &dest, &dir).unwrap();
    assert_eq!(result.info(4), 0);
    let after = fs::read(&dst).unwrap();
    assert_eq!(&after[72..81], b"MakerNote");
    assert_eq!(&after[after.len() - 7..], &target[n - 7..]);
    assert_eq!(fs::read(&src).unwrap(), input);
    fs::remove_dir_all(dir).unwrap();
}
