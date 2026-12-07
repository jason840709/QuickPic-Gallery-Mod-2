use crate::file_ops::{clean, document_id, remove, transfer, within};
use std::{fs, os::unix::fs::symlink, path::Path};

#[test]
fn saf_longest_tree_respects_volume_boundaries_and_rejects_alias_segments() {
    assert_eq!(clean("//DCIM//Test").as_deref(), Some("DCIM/Test"));
    assert!(clean("DCIM/../Pictures").is_none());
    assert!(!within("DCIM/Test2/a.jpg", "DCIM/Test"));
    let ids = [
        "primary:DCIM",
        "1234-abcd:DCIM",
        "1234-ABCD:DCIM/Test",
        "1234-ABCD:DCIM/../Test",
    ];
    assert_eq!(
        document_id(
            "/storage/1234-ABCD/DCIM/Test/a.jpg",
            "/storage/emulated/0",
            &ids,
            false
        ),
        Some((2, "1234-ABCD:DCIM/Test/a.jpg".to_string()))
    );
    assert_eq!(
        document_id(
            "/storage/1234-ABCD/DCIM/Test",
            "/storage/emulated/0",
            &ids,
            false
        ),
        Some((1, "1234-abcd:DCIM/Test".to_string()))
    );
    assert!(document_id("/storage/1234-ABCD", "/storage/emulated/0", &ids, false).is_none());
}

#[test]
fn recursive_unlink_removes_links_but_never_descends_into_them() {
    let parent = std::env::temp_dir().join(format!("qp-fs-delete-{}", std::process::id()));
    fs::create_dir(&parent).unwrap();
    let root = parent.canonicalize().unwrap();
    fs::create_dir_all(root.join("selected/nested")).unwrap();
    fs::create_dir(root.join("keep")).unwrap();
    fs::write(root.join("keep/data"), b"must stay").unwrap();
    fs::write(root.join("selected/nested/data"), b"remove").unwrap();
    symlink(root.join("keep"), root.join("selected/link")).unwrap();
    symlink(root.join("keep"), root.join("alias")).unwrap();
    assert!(remove(&root.join("alias/data"), false).is_err());
    assert!(remove(Path::new("/"), true).is_err());
    let outcome = remove(&root.join("selected"), true).unwrap();
    assert_eq!(outcome.entries, 4);
    assert_eq!(fs::read(root.join("keep/data")).unwrap(), b"must stay");
    assert!(!root.join("selected").exists());
    fs::remove_dir_all(root).unwrap();
}

#[test]
fn copy_and_move_never_overwrite_existing_target() {
    let parent = std::env::temp_dir().join(format!("qp-fs-copy-{}", std::process::id()));
    fs::create_dir(&parent).unwrap();
    let root = parent.canonicalize().unwrap();
    let input = root.join("input");
    let output = root.join("output");
    let moved = root.join("moved");
    fs::write(&input, b"source").unwrap();
    fs::write(&output, b"keep").unwrap();
    assert!(transfer(&input, &output, false).is_err());
    assert!(transfer(&input, &output, true).is_err());
    assert_eq!(fs::read(&output).unwrap(), b"keep");
    fs::remove_file(&output).unwrap();
    transfer(&input, &output, false).unwrap();
    transfer(&input, &moved, true).unwrap();
    assert!(!input.exists());
    assert_eq!(fs::read(&moved).unwrap(), b"source");
    assert_eq!(fs::read(&output).unwrap(), b"source");
    fs::remove_dir_all(root).unwrap();
}
