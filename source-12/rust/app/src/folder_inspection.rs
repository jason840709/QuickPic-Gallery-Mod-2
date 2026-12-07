//! Read-only preflight before Android's single directory-provider request.
use crate::directory::{ProviderTree, provider_tree};
use jni::JNIEnv;
use jni::objects::{JByteArray, JClass, JObject};
use jni::sys::jint;
use std::ffi::CString;

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustFolderInspection_scan(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
    path: JByteArray<'_>,
    dialog: JObject<'_>,
) -> jint {
    let Ok(bytes) = env.convert_byte_array(&path) else {
        return 0;
    };
    if !bytes.starts_with(b"/") || bytes == b"/" || dialog.is_null() {
        return 0;
    }
    let Ok(root) = CString::new(bytes) else {
        return 0;
    };
    let showing = || {
        env.call_method(&dialog, "isShowing", "()Z", &[])
            .and_then(|value| value.z())
            .unwrap_or(false)
    };
    match provider_tree(&root, showing) {
        ProviderTree::Confirmed => 1,
        ProviderTree::Uncertain => 2,
        ProviderTree::Canceled => 3,
        ProviderTree::Changed => 4,
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::fs;
    use std::os::unix::{ffi::OsStrExt, fs::symlink};
    use std::sync::atomic::{AtomicUsize, Ordering};

    #[test]
    fn confirms_nested_content_and_file_links_but_rejects_directory_links() {
        static NEXT: AtomicUsize = AtomicUsize::new(0);
        let path = std::env::temp_dir().join(format!(
            "quickpic-preflight-{}-{}",
            std::process::id(),
            NEXT.fetch_add(1, Ordering::Relaxed)
        ));
        fs::create_dir(&path).unwrap();
        let path = path.canonicalize().unwrap();
        let album = path.join("album");
        let peer = path.join("other");
        fs::create_dir_all(album.join("nested")).unwrap();
        fs::create_dir(&peer).unwrap();
        fs::write(album.join(".hidden"), b"hidden").unwrap();
        fs::write(album.join("nested/note.txt"), b"keep").unwrap();
        fs::write(peer.join("sentinel.txt"), b"preserved").unwrap();
        symlink(peer.join("sentinel.txt"), album.join("leaf")).unwrap();
        symlink(peer.join("missing"), album.join("broken")).unwrap();
        let root = CString::new(album.as_os_str().as_bytes()).unwrap();
        assert_eq!(provider_tree(&root, || true), ProviderTree::Confirmed);
        symlink(&peer, album.join("directory_link")).unwrap();
        assert_eq!(provider_tree(&root, || true), ProviderTree::Uncertain);
        assert_eq!(provider_tree(&root, || false), ProviderTree::Canceled);
        assert!(album.is_dir() && album.join("nested/note.txt").is_file());
        assert_eq!(fs::read(peer.join("sentinel.txt")).unwrap(), b"preserved");
        fs::remove_file(album.join("directory_link")).unwrap();
        let displaced = path.join("displaced");
        let mut polls = 0;
        assert_eq!(
            provider_tree(&root, || {
                polls += 1;
                if polls == 2 {
                    fs::rename(&album, &displaced).unwrap();
                    fs::create_dir(&album).unwrap();
                }
                true
            }),
            ProviderTree::Changed
        );
        assert!(displaced.join("nested/note.txt").is_file() && album.is_dir());
        fs::remove_dir_all(path).unwrap();
    }
}

#[cfg(all(test, feature = "clean-app"))]
mod clean_delete_tests {
    use super::*;
    use std::{fs, os::unix::fs::symlink};

    #[test]
    fn deletes_only_the_explicit_item_or_tree_without_following_links() {
        let dir = std::env::temp_dir().join(format!("qpc-delete-{}", std::process::id()));
        fs::create_dir(&dir).unwrap();
        let root = dir.canonicalize().unwrap();
        let selected = root.join("Book");
        let sibling = root.join("BOOK-other");
        fs::create_dir_all(selected.join("nested")).unwrap();
        fs::create_dir(&sibling).unwrap();
        fs::write(selected.join(".hidden"), b"a").unwrap();
        fs::write(selected.join("nested/note.txt"), b"a").unwrap();
        fs::write(sibling.join("preserve.jpg"), b"unchanged").unwrap();
        symlink(&sibling, selected.join("linked")).unwrap();
        assert!(delete_verified(&root, &root, true).is_err());
        assert!(delete_verified(&root, &root.join("book"), true).is_err());
        assert!(selected.is_dir());
        assert!(delete_verified(&root, &selected.join("linked/preserve.jpg"), false).is_err());
        assert!(delete_verified(&root, &selected, false).is_err());
        delete_verified(&root, &selected.join(".hidden"), false).unwrap();
        assert!(selected.join("nested/note.txt").is_file());
        delete_verified(&root, &selected, true).unwrap();
        assert!(!selected.exists());
        assert_eq!(fs::read(sibling.join("preserve.jpg")).unwrap(), b"unchanged");
        fs::remove_dir_all(root).unwrap();
    }
}

/// Used only with Android-authorized roots. Never traverses an intermediate symlink.
#[cfg(feature = "clean-app")]
fn delete_verified(root: &std::path::Path, path: &std::path::Path, tree: bool) -> std::io::Result<()> {
    use std::{fs, io, os::unix::ffi::OsStrExt, path::Component};
    let denied = || io::Error::from(io::ErrorKind::PermissionDenied);
    let relative = path.strip_prefix(root).map_err(|_| denied())?;
    if !root.is_absolute() || fs::canonicalize(root)? != root {
        return Err(denied());
    }
    let root_path = CString::new(root.as_os_str().as_bytes()).map_err(|_| denied())?;
    let mut names = Vec::new();
    for part in relative.components() {
        match part {
            Component::Normal(name) => names.push(CString::new(name.as_bytes()).map_err(|_| denied())?),
            _ => return Err(denied()),
        }
    }
    let parts: Vec<_> = names.iter().map(|s| s.as_c_str()).collect();
    crate::directory::delete_under(&root_path, &parts, tree).map_err(|_| denied())
}

#[cfg(feature = "clean-app")]
#[unsafe(no_mangle)]
extern "system" fn Java_io_quickpic_eink_core_NativeCore_deleteVerified(
    env: JNIEnv<'_>, _: JClass<'_>, root: JByteArray<'_>, path: JByteArray<'_>, tree: jni::sys::jboolean,
) -> jni::sys::jboolean {
    use std::{ffi::OsStr, os::unix::ffi::OsStrExt, path::Path};
    let (Ok(root), Ok(path)) = (env.convert_byte_array(&root), env.convert_byte_array(&path)) else {
        return 0;
    };
    u8::from(delete_verified(Path::new(OsStr::from_bytes(&root)),
        Path::new(OsStr::from_bytes(&path)), tree != 0).is_ok())
}
