//! Original QuickPic FileTypeMap, checked against original x86 instructions.
//! Only ASCII regular-entry fixtures and flags 0/2 are characterized here.
#![forbid(unsafe_code)]

use serde::{Deserialize, Serialize};

const EMPTY: u32 = u32::MAX;
const INVALID_PACKET: &str = "IllegalArgumentException: Invalid oracle packet";

#[derive(Debug, PartialEq, Eq)]
pub enum FileTypeError {
    UnsupportedInput,
    OutOfMemory,
    InvalidState,
}

impl FileTypeError {
    fn wire(self) -> String {
        match self {
            Self::UnsupportedInput => INVALID_PACKET.to_owned(),
            Self::OutOfMemory => "OutOfMemoryError: File type table allocation failed".to_owned(),
            Self::InvalidState => "IllegalStateException: Invalid file type table".to_owned(),
        }
    }
}

struct Entry {
    kind: u8,
    key: u32,
    next: u32,
}

/// The original 256 buckets and append-linked chains, represented by safe indices.
/// No filesystem access, Java callback, new sorting or Unicode policy is supplied.
pub struct FileTypeMap {
    buckets: [u32; 256],
    entries: Vec<Entry>,
}

impl Default for FileTypeMap {
    fn default() -> Self {
        Self::new()
    }
}

impl FileTypeMap {
    pub fn new() -> Self {
        Self {
            buckets: [EMPTY; 256],
            entries: Vec::new(),
        }
    }

    pub fn clear(&mut self) {
        self.buckets.fill(EMPTY);
        self.entries = Vec::new();
    }

    /// Same slash grammar and four-byte OR0x20 packing as native fsInitExtensions.
    /// ASCII/non-NUL and the oracle's input bound are explicit preconditions.
    pub fn init_ascii(&mut self, text: &[u8]) -> Result<(), FileTypeError> {
        if text.len() > 2048 || !text.is_ascii() || text.contains(&0) {
            return Err(FileTypeError::UnsupportedInput);
        }
        self.clear();
        let Some(mut marker) = text.iter().position(|&byte| byte == b'/') else {
            return Ok(());
        };
        while marker < text.len().saturating_sub(2) {
            let next = text[marker + 1..]
                .iter()
                .position(|&byte| byte == b'/')
                .map_or(text.len(), |offset| marker + 1 + offset);
            let kind = text[marker + 1];
            if matches!(kind, b'I' | b'V') && next > marker + 2 {
                self.append(kind, packed_key(&text[marker + 2..next]))?;
            }
            marker = next;
        }
        Ok(())
    }

    fn append(&mut self, kind: u8, key: u32) -> Result<(), FileTypeError> {
        let index = u32::try_from(self.entries.len()).map_err(|_| FileTypeError::InvalidState)?;
        if index == EMPTY {
            return Err(FileTypeError::InvalidState);
        }
        self.entries
            .try_reserve(1)
            .map_err(|_| FileTypeError::OutOfMemory)?;
        self.entries.push(Entry {
            kind,
            key,
            next: EMPTY,
        });
        let bucket = &mut self.buckets[(key >> 24) as usize];
        if *bucket == EMPTY {
            *bucket = index;
            return Ok(());
        }
        let mut cursor = *bucket;
        loop {
            let entry = self
                .entries
                .get_mut(cursor as usize)
                .ok_or(FileTypeError::InvalidState)?;
            if entry.next == EMPTY {
                entry.next = index;
                return Ok(());
            }
            cursor = entry.next;
        }
    }

    /// Native filename/hidden filtering for an already-known DT_REG entry.
    /// stat, symlinks, DT_UNKNOWN, cancellation and other flags remain outside this API.
    pub fn lookup_regular_ascii(
        &self,
        name: &[u8],
        include_hidden: bool,
    ) -> Result<Option<u8>, FileTypeError> {
        if name.is_empty()
            || name.len() > 255
            || !name.is_ascii()
            || name.contains(&0)
            || name.contains(&b'/')
        {
            return Err(FileTypeError::UnsupportedInput);
        }
        if (name[0] == b'.' && !include_hidden) || name == b"." || name == b".." {
            return Ok(None);
        }
        let Some(dot) = name.iter().rposition(|&byte| byte == b'.') else {
            return Ok(None);
        };
        let extension = &name[dot + 1..];
        if extension.is_empty() || extension.len() > 4 {
            return Ok(None);
        }
        let key = packed_key(extension);
        let mut cursor = self.buckets[(key >> 24) as usize];
        while cursor != EMPTY {
            let entry = self
                .entries
                .get(cursor as usize)
                .ok_or(FileTypeError::InvalidState)?;
            if entry.key == key {
                return Ok(Some(entry.kind));
            }
            cursor = entry.next;
        }
        Ok(None)
    }
}

fn packed_key(bytes: &[u8]) -> u32 {
    let mut key = 0;
    for (index, byte) in bytes.iter().take(4).enumerate() {
        key |= u32::from(*byte | 0x20) << (index * 8);
    }
    key
}

#[derive(Deserialize)]
#[serde(untagged)]
enum Extensions {
    One(String),
    Many(Vec<String>),
}

#[derive(Deserialize)]
#[serde(deny_unknown_fields)]
struct Scenario {
    id: String,
    extensions: Extensions,
    names: Vec<String>,
    #[serde(default)]
    flags: u32,
}

impl Scenario {
    fn validate(&self) -> Result<(), FileTypeError> {
        if self.id.is_empty()
            || self.id.len() > 80
            || !self.id.is_ascii()
            || self.names.len() > 128
            || !matches!(self.flags, 0 | 2)
        {
            return Err(FileTypeError::UnsupportedInput);
        }
        let phases = match &self.extensions {
            Extensions::One(text) => std::slice::from_ref(text),
            Extensions::Many(texts) => texts.as_slice(),
        };
        if phases.is_empty()
            || phases.len() > 3
            || phases
                .iter()
                .any(|text| text.len() > 2048 || !text.is_ascii() || text.as_bytes().contains(&0))
            || self.names.iter().any(|name| {
                name.is_empty()
                    || name.len() > 255
                    || !name.is_ascii()
                    || name.as_bytes().contains(&0)
                    || name.contains('/')
            })
        {
            return Err(FileTypeError::UnsupportedInput);
        }
        Ok(())
    }
}

#[derive(Serialize)]
struct Callback {
    kind: char,
    time: i32,
    size: i64,
    name: String,
}

#[derive(Serialize)]
struct Output {
    native_return: i32,
    callbacks: Vec<Callback>,
}

/// Host characterization transport; these names/results are not a production scanner.
pub fn filetype_case(packet: String) -> Result<String, String> {
    if packet.len() > 65536 {
        return Err(INVALID_PACKET.to_owned());
    }
    // Value preserves Python JSON's last duplicate field, before strict shape decoding.
    let value: serde_json::Value =
        serde_json::from_str(&packet).map_err(|_| INVALID_PACKET.to_owned())?;
    let case: Scenario = serde_json::from_value(value).map_err(|_| INVALID_PACKET.to_owned())?;
    case.validate().map_err(FileTypeError::wire)?;
    let phases = match &case.extensions {
        Extensions::One(text) => std::slice::from_ref(text),
        Extensions::Many(texts) => texts.as_slice(),
    };
    let mut table = FileTypeMap::new();
    for phase in phases {
        table
            .init_ascii(phase.as_bytes())
            .map_err(FileTypeError::wire)?;
    }
    let mut callbacks = Vec::new();
    callbacks
        .try_reserve(case.names.len())
        .map_err(|_| FileTypeError::OutOfMemory.wire())?;
    for name in case.names {
        if let Some(kind) = table
            .lookup_regular_ascii(name.as_bytes(), case.flags & 2 != 0)
            .map_err(FileTypeError::wire)?
        {
            callbacks.push(Callback {
                kind: char::from(kind),
                time: 0,
                size: 0,
                name,
            });
        }
    }
    let native_return = if callbacks.is_empty() {
        -6
    } else {
        i32::try_from(callbacks.len()).map_err(|_| FileTypeError::InvalidState.wire())?
    };
    let output = serde_json::to_string(&Output {
        native_return,
        callbacks,
    })
    .map_err(|_| FileTypeError::InvalidState.wire())?;
    // Python ensure_ascii also escapes DEL, while serde_json otherwise retains it.
    Ok(if output.contains('\x7f') {
        output.replace('\x7f', "\\u007f")
    } else {
        output
    })
}

#[cfg(test)]
mod tests {
    use super::{FileTypeError, FileTypeMap, filetype_case};

    #[test]
    fn first_duplicate_and_clear_follow_observed_native() -> Result<(), FileTypeError> {
        let mut table = FileTypeMap::new();
        table.init_ascii(b"/Ijpg/Vjpg")?;
        assert_eq!(table.lookup_regular_ascii(b"a.JPG", false)?, Some(b'I'));
        table.init_ascii(b"/Vjpg/Ijpg")?;
        assert_eq!(table.lookup_regular_ascii(b"a.jpg", false)?, Some(b'V'));
        table.init_ascii(b"")?;
        assert_eq!(table.lookup_regular_ascii(b"a.jpg", false)?, None);
        Ok(())
    }

    #[test]
    fn slash_truncation_and_nonletter_rules_are_native_observations() -> Result<(), FileTypeError> {
        let mut table = FileTypeMap::new();
        table.init_ascii(b"Ijpg/Vmp4")?;
        assert_eq!(table.lookup_regular_ascii(b"a.jpg", false)?, None);
        assert_eq!(table.lookup_regular_ascii(b"a.mp4", false)?, Some(b'V'));
        table.init_ascii(b"/Iabcde/I@")?;
        assert_eq!(table.lookup_regular_ascii(b"a.abcd", false)?, Some(b'I'));
        assert_eq!(table.lookup_regular_ascii(b"a.abcde", false)?, None);
        assert_eq!(table.lookup_regular_ascii(b"a.`", false)?, Some(b'I'));
        Ok(())
    }

    #[test]
    fn hidden_and_dot_entries_follow_observed_native() -> Result<(), FileTypeError> {
        let mut table = FileTypeMap::new();
        table.init_ascii(b"/Ijpg")?;
        assert_eq!(table.lookup_regular_ascii(b".jpg", false)?, None);
        assert_eq!(table.lookup_regular_ascii(b".jpg", true)?, Some(b'I'));
        assert_eq!(table.lookup_regular_ascii(b".", true)?, None);
        assert_eq!(table.lookup_regular_ascii(b"..", true)?, None);
        Ok(())
    }

    #[test]
    fn unsupported_inputs_are_explicit_preconditions() {
        let mut table = FileTypeMap::new();
        assert_eq!(
            table.init_ascii("/I中文".as_bytes()),
            Err(FileTypeError::UnsupportedInput)
        );
        assert_eq!(
            table.lookup_regular_ascii(b"dir/a.jpg", false),
            Err(FileTypeError::UnsupportedInput)
        );
        assert!(filetype_case("not-json".to_owned()).is_err());
    }

    #[test]
    fn all_187_unchanged_original_instruction_records() -> Result<(), String> {
        let mut count = 0;
        for source in [
            include_str!("../../../evidence/native-oracle-v1-results.json"),
            include_str!("../../../evidence/native-oracle-seed-a-results.json"),
            include_str!("../../../evidence/native-oracle-seed-b-results.json"),
        ] {
            let batch: serde_json::Value =
                serde_json::from_str(source).map_err(|e| e.to_string())?;
            let records = batch
                .get("records")
                .and_then(serde_json::Value::as_array)
                .ok_or_else(|| "Missing pinned oracle records".to_owned())?;
            for record in records {
                let packet = serde_json::to_string(&record["input"]).map_err(|e| e.to_string())?;
                let actual = filetype_case(packet)?;
                let actual: serde_json::Value =
                    serde_json::from_str(&actual).map_err(|e| e.to_string())?;
                assert_eq!(
                    actual.get("native_return"),
                    record.get("native_return"),
                    "{}",
                    record["id"]
                );
                assert_eq!(
                    actual.get("callbacks"),
                    record.get("callbacks"),
                    "{}",
                    record["id"]
                );
                count += 1;
            }
        }
        assert_eq!(count, 187);
        Ok(())
    }
}
