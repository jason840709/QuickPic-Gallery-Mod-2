//! Same-DLL Date phase A. No stat result is retained for scanner phase B.
use super::jni_support::{Failure, Result};
use crate::dates::scan::{DateMetadata, DateNames, MtimeProjection, RawFileView};
use crate::directory::{self, Metadata, Names, PathBuffer};
use jni::JNIEnv;
use jni::objects::JObject;
use quickpic_dates::port::{Failure as DateFailure, Kind, Step};
use std::sync::atomic::{AtomicUsize, Ordering};

pub(crate) static RAW_ATTEMPTS: AtomicUsize = AtomicUsize::new(0);
pub(crate) static RAW_COMPLETED: AtomicUsize = AtomicUsize::new(0);
fn error(value: directory::Error) -> DateFailure {
    match value {
        directory::Error::Allocation => DateFailure::oom(),
        _ => DateFailure {
            kind: Kind::Error,
            class: "java.lang.InternalError",
            message: String::new(),
            id: None,
            suppressed: Vec::new(),
            throwable: None,
        },
    }
}
struct Ordered<'a>(&'a Names);
impl DateNames for Ordered<'_> {
    fn len(&self) -> usize {
        self.0.len()
    }
    fn name_utf16(&self, index: usize, output: &mut Vec<u16>) -> Step<()> {
        if index >= self.0.len() {
            return Err(error(directory::Error::Unsupported));
        }
        directory::utf16(self.0.get(index), output).map_err(error)
    }
}
struct Fresh<'a> {
    directory: &'a [u16],
    names: &'a Names,
    current: &'a mut PathBuffer,
    encoded: Vec<u8>,
    other_key: Vec<u16>,
    other: Option<PathBuffer>,
}
impl Fresh<'_> {
    fn stat(&mut self, file: RawFileView<'_>) -> Step<Option<Metadata>> {
        if let Some(index) = file.entry_index {
            if index >= self.names.len() {
                return Err(error(directory::Error::Unsupported));
            }
            return self.current.child(self.names.get(index)).map_err(error);
        }
        if file.lexical == self.directory {
            return self.current.root().map_err(error);
        }
        if self.other.is_none() || self.other_key != file.lexical {
            directory::encode_path(file.lexical, &mut self.encoded).map_err(error)?;
            let next = PathBuffer::new(&self.encoded).map_err(error)?;
            self.other_key.clear();
            self.other_key
                .try_reserve(file.lexical.len())
                .map_err(|_| DateFailure::oom())?;
            self.other_key.extend_from_slice(file.lexical);
            self.other = Some(next);
        }
        match self.other.as_mut() {
            Some(path) => path.root().map_err(error),
            None => Err(error(directory::Error::Unsupported)),
        }
    }
}
impl DateMetadata for Fresh<'_> {
    fn mtime(&mut self, file: RawFileView<'_>, projection: MtimeProjection) -> Step<i64> {
        Ok(self.stat(file)?.map_or(0, |value| match projection {
            MtimeProjection::Seconds => crate::dates_scan_time::modified_millis(value.sec,0),
            MtimeProjection::Millis => value.modified_millis(),
        }))
    }
    fn is_directory(&mut self, file: RawFileView<'_>) -> Step<bool> {
        Ok(self.stat(file)?.is_some_and(|value| value.is_directory()))
    }
}
/// True means the one complete raw Date transaction ran in the shared Store.
/// False leaves the original Java observe call untouched. No post-effect fallback.
pub(crate) fn observe(
    env: &mut JNIEnv<'_>,
    directory: &JObject<'_>,
    lexical: &[u16],
    names: &Names,
    path: &mut PathBuffer,
) -> Result<bool> {
    let enabled = env
        .call_static_method("com/alensw/jni/RustDates", "ready", "()Z", &[])?
        .z()?;
    if !enabled {
        return Ok(false);
    }
    let mut metadata = Fresh {
        directory: lexical,
        names,
        current: path,
        encoded: Vec::new(),
        other_key: Vec::new(),
        other: None,
    };
    RAW_ATTEMPTS.fetch_add(1, Ordering::Relaxed);
    match crate::dates::scan::observe_raw_in_frame(
        env,
        directory,
        lexical,
        &Ordered(names),
        &mut metadata,
    ) {
        Ok(()) => {
            RAW_COMPLETED.fetch_add(1, Ordering::Relaxed);
            Ok(true)
        }
        Err(value) => {
            crate::dates::raise_error(env, value);
            Err(Failure::Java)
        }
    }
}
