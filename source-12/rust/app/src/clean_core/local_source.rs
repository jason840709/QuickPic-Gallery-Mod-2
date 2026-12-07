//! App-owned files and opaque references to Java-authorized shared volumes.
use super::{library::Row, wire::*};
use std::{fs, path::Path};

fn decode_path(raw: &str) -> Result<String> {
    let raw = raw.as_bytes();
    let mut path = Vec::with_capacity(raw.len());
    let mut n = 0;
    while n < raw.len() {
        if raw[n] == b'%' {
            let pair = raw.get(n + 1..n + 3).ok_or(BAD_PACKET)?;
            let byte = std::str::from_utf8(pair).map_err(|_| BAD_PACKET)?;
            path.push(u8::from_str_radix(byte, 16).map_err(|_| BAD_PACKET)?);
            n += 3;
        } else {
            path.push(raw[n]);
            n += 1;
        }
    }
    if path.first() != Some(&b'/') || path.contains(&0) {
        return Err(BAD_PACKET);
    }
    String::from_utf8(path).map_err(|_| BAD_PACKET)
}
pub fn is_volume_location(uri: &str) -> bool {
    let Some((volume, tail)) = uri
        .strip_prefix("qpc-volume://")
        .and_then(|s| s.split_once('/'))
    else {
        return false;
    };
    if volume.is_empty()
        || !volume
            .bytes()
            .all(|b| b.is_ascii_lowercase() || b.is_ascii_digit() || b == b'-' || b == b'_')
        || tail.contains(['?', '#'])
    {
        return false;
    }
    let Ok(path) = decode_path(&format!("/{tail}")) else {
        return false;
    };
    let mut parts = path[1..].split('/');
    let protected = parts
        .next()
        .is_some_and(|p| p.eq_ignore_ascii_case("Android"))
        && parts
            .next()
            .is_some_and(|p| p.eq_ignore_ascii_case("data") || p.eq_ignore_ascii_case("obb"));
    !protected && path[1..].split('/').all(|p| !matches!(p, "" | "." | ".."))
}
pub fn normalize(row: &mut Row, index: &Path) -> Result<()> {
    let Some(raw) = row.uri.strip_prefix("file://") else {
        return Ok(());
    };
    let path = decode_path(raw)?;
    let allowed =
        fs::canonicalize(index.parent().ok_or(DENIED)?.join("qpc-local")).map_err(|_| DENIED)?;
    let canonical = fs::canonicalize(path).map_err(|_| IO_ERROR)?;
    if !canonical.starts_with(allowed) {
        return Err(DENIED);
    }
    let mut native = crate::directory::PathBuffer::new(canonical.as_os_str().as_encoded_bytes())
        .map_err(|_| IO_ERROR)?;
    let m = native
        .root()
        .map_err(|_| IO_ERROR)?
        .filter(|m| m.is_file())
        .ok_or(DENIED)?;
    row.modified = m.modified_millis();
    row.item.version = hash(&words(&[row.modified as u64, m.size as u64])).max(1);
    Ok(())
}
