//! Same-frame ordinary-File scanner adapter. Date policy remains the unchanged Date engine.
//! Names are complete and validated before entry; phase-A metadata is never reused by phase B.
#![forbid(unsafe_code)]
use super::*;
use quickpic_dates::port::copy_text;
/// Ordered names from the existing single directory listing; no discovery or metadata request.
pub(crate) trait DateNames {
    fn len(&self) -> usize;
    fn is_empty(&self) -> bool {
        self.len() == 0
    }
    fn name_utf16(&self, index: usize, output: &mut Text) -> Step<()>;
}
pub(crate) struct RawFileView<'a> {
    pub(crate) lexical: &'a [u16],
    pub(crate) entry_index: Option<usize>,
}
/// Exact java.io.File timestamp projection, separate from scanner phase-B metadata.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub(crate) enum MtimeProjection {
    Seconds,
    Millis,
}
fn mtime_projection(sdk: i32) -> Option<MtimeProjection> {
    match sdk {
        // Pinned AOSP 10/11/12/12.1/13 UnixFileSystem_getLastModifiedTime0.
        29..=33 => Some(MtimeProjection::Seconds),
        // Pinned AOSP 14/15/16 add the nanosecond fraction in the Linux branch.
        34..=36 => Some(MtimeProjection::Millis),
        // Unproven platforms use the original ordinary-File Java primitive below.
        _ => None,
    }
}
/// Each request occurs at the original branch/time. No cached stat DTO crosses requests/phases.
pub(crate) trait DateMetadata {
    fn mtime(&mut self, file: RawFileView<'_>, projection: MtimeProjection) -> Step<i64>;
    fn is_directory(&mut self, file: RawFileView<'_>) -> Step<bool>;
}
enum AbsolutePath {
    ResolveWithJava,
    SameAsLexical,
    Separate(Text),
}
struct File {
    lexical: Text,
    absolute: AbsolutePath,
    entry_index: Option<usize>,
    java: Option<jobject>,
}
impl File {
    fn absolute(&self) -> Step<&[u16]> {
        match &self.absolute {
            AbsolutePath::SameAsLexical => Ok(&self.lexical),
            AbsolutePath::Separate(path) => Ok(path),
            AbsolutePath::ResolveWithJava => Err(native_error("Unresolved raw Date path")),
        }
    }

    fn child(&self, name: &[u16], entry_index: Option<usize>) -> Step<Self> {
        let lexical = child_path(&self.lexical, name)?;
        let absolute = if matches!(self.absolute, AbsolutePath::SameAsLexical) {
            AbsolutePath::SameAsLexical
        } else {
            AbsolutePath::Separate(child_path(self.absolute()?, name)?)
        };
        Ok(Self {
            lexical,
            absolute,
            entry_index,
            java: None,
        })
    }
}
struct Raw<'a, 'env, 'local, 'names, N: DateNames, M: DateMetadata> {
    platform: &'a mut Adapter<'env, 'local>,
    names: &'names N,
    metadata: &'a mut M,
    files: Vec<Option<File>>,
    name_buffer: Text,
}
fn parent(path: &[u16]) -> Option<&[u16]> {
    if path == [47] {
        return None;
    }
    let end = path.iter().rposition(|c| *c == 47)?;
    Some(if end == 0 { &path[..1] } else { &path[..end] })
}
fn basename(path: &[u16]) -> &[u16] {
    path.iter()
        .rposition(|c| *c == 47)
        .map_or(path, |i| &path[i + 1..])
}
fn child_path(parent: &[u16], child: &[u16]) -> Step<Text> {
    if child.is_empty() {
        return copy_text(parent);
    }
    if !child.contains(&47) {
        let mut result = Vec::new();
        result
            .try_reserve_exact(
                parent
                    .len()
                    .checked_add(child.len())
                    .and_then(|n| n.checked_add(1))
                    .ok_or_else(Failure::oom)?,
            )
            .map_err(|_| Failure::oom())?;
        result.extend_from_slice(parent);
        if parent.last() != Some(&47) {
            result.push(47);
        }
        result.extend_from_slice(child);
        return Ok(result);
    }
    let mut normalized = Vec::new();
    normalized
        .try_reserve_exact(child.len())
        .map_err(|_| Failure::oom())?;
    for unit in child {
        if *unit != 47 || normalized.last() != Some(&47) {
            normalized.push(*unit);
        }
    }
    if normalized.len() > 1 && normalized.last() == Some(&47) {
        normalized.pop();
    }
    if parent == [47] && normalized.first() == Some(&47) {
        return Ok(normalized);
    }
    let separator = normalized.first() != Some(&47) && parent != [47];
    let mut result = Vec::new();
    result
        .try_reserve_exact(
            parent
                .len()
                .checked_add(normalized.len())
                .and_then(|n| n.checked_add(usize::from(separator)))
                .ok_or_else(Failure::oom)?,
        )
        .map_err(|_| Failure::oom())?;
    result.extend_from_slice(parent);
    if separator {
        result.push(47);
    }
    result.extend(normalized);
    Ok(result)
}

impl<N: DateNames, M: DateMetadata> Raw<'_, '_, '_, '_, N, M> {
    fn file(&self, index: usize) -> Step<&File> {
        self.files
            .get(index)
            .and_then(Option::as_ref)
            .ok_or_else(|| native_error("Invalid raw Date File handle"))
    }
    fn add(&mut self, file: File) -> Step<usize> {
        let index = Adapter::slot(&mut self.files)?;
        self.files[index] = Some(file);
        Ok(index)
    }
    fn resolve_absolute(&mut self, index: usize) -> Step<()> {
        if !matches!(self.file(index)?.absolute, AbsolutePath::ResolveWithJava) {
            return Ok(());
        }
        let raw = self
            .file(index)?
            .java
            .ok_or_else(|| native_error("Missing raw directory absolute path"))?;
        // The caller's ordinary directory File local is borrowed for this complete in-frame call.
        let value = self
            .platform
            .virtual_call(raw, Id::Absolute, ReturnType::Object, &[])?
            .l();
        let value = self.platform.checked(value)?;
        let value = self.platform.text(value)?;
        let file = self
            .files
            .get_mut(index)
            .and_then(Option::as_mut)
            .ok_or_else(|| native_error("Invalid raw Date path slot"))?;
        // Learn the equivalence from this device's actual java.io.File result.
        file.absolute = if file.lexical == value {
            AbsolutePath::SameAsLexical
        } else {
            AbsolutePath::Separate(value)
        };
        Ok(())
    }
    fn java_time_value(&mut self, raw: jobject, birth: bool) -> Step<i64> {
        let value = if birth {
            self.platform.static_call(
                Id::Birth,
                ReturnType::Primitive(Primitive::Long),
                &[jvalue { l: raw }],
            )?
        } else {
            self.platform.virtual_call(
                raw,
                Id::Mtime,
                ReturnType::Primitive(Primitive::Long),
                &[],
            )?
        }
        .j();
        self.platform.checked(value)
    }
    fn java_time(&mut self, index: usize, birth: bool) -> Step<i64> {
        if let Some(raw) = self.file(index)?.java {
            return self.java_time_value(raw, birth);
        }
        let file = self
            .files
            .get(index)
            .and_then(Option::as_ref)
            .ok_or_else(|| native_error("Invalid raw Date File handle"))?;
        let name = self.platform.string(&file.lexical)?;
        // new File((File)null,path) is precisely File(String) for this platform primitive.
        let object = self.platform.static_call(
            Id::Child,
            ReturnType::Object,
            &[
                jvalue {
                    l: std::ptr::null_mut(),
                },
                jvalue { l: name.as_raw() },
            ],
        );
        self.platform.delete(name);
        let object = object?.l();
        let object = self.platform.checked(object)?;
        let result = self.java_time_value(object.as_raw(), birth);
        self.platform.delete(object);
        result
    }
}
impl<N: DateNames, M: DateMetadata> Environment for Raw<'_, '_, '_, '_, N, M> {
    type File = usize;
    fn io_flavor(&self) -> IoFlavor {
        IoFlavor::Android
    }
    fn files_dir(&mut self, _context: usize) -> Step<Option<usize>> {
        Err(native_error("Configure is not a raw scan transaction"))
    }
    fn ensure_directory(&mut self, _file: &usize) -> Step<bool> {
        Err(native_error("Configure is not a raw scan transaction"))
    }
    fn file_path(&mut self, file: &usize) -> Step<Text> {
        copy_text(&self.file(*file)?.lexical)
    }
    fn sdk(&mut self) -> Step<i32> {
        self.platform.sdk()
    }
    fn now(&mut self) -> Step<i64> {
        self.platform.now()
    }
    fn path(&mut self, file: &usize) -> Step<Text> {
        self.resolve_absolute(*file)?;
        copy_text(self.file(*file)?.absolute()?)
    }
    fn name(&mut self, file: &usize) -> Step<Text> {
        copy_text(basename(&self.file(*file)?.lexical))
    }
    fn parent(&mut self, file: &usize) -> Step<Option<usize>> {
        let Some(lexical) = parent(&self.file(*file)?.lexical) else {
            return Ok(None);
        };
        let lexical = copy_text(lexical)?;
        self.resolve_absolute(*file)?;
        let file = self.file(*file)?;
        let absolute = if matches!(file.absolute, AbsolutePath::SameAsLexical) {
            AbsolutePath::SameAsLexical
        } else {
            let path = parent(file.absolute()?)
                .ok_or_else(|| native_error("Invalid absolute raw Date parent"))?;
            AbsolutePath::Separate(copy_text(path)?)
        };
        self.add(File {
            lexical,
            absolute,
            entry_index: None,
            java: None,
        })
        .map(Some)
    }
    fn child(&mut self, file: &usize, name: &Text) -> Step<usize> {
        self.resolve_absolute(*file)?;
        let child = self.file(*file)?.child(name, None)?;
        self.add(child)
    }
    fn duplicate_file(&mut self, file: &usize) -> Step<usize> {
        let f = self.file(*file)?;
        let value = File {
            lexical: copy_text(&f.lexical)?,
            absolute: match &f.absolute {
                AbsolutePath::ResolveWithJava => AbsolutePath::ResolveWithJava,
                AbsolutePath::SameAsLexical => AbsolutePath::SameAsLexical,
                AbsolutePath::Separate(path) => AbsolutePath::Separate(copy_text(path)?),
            },
            entry_index: f.entry_index,
            java: f.java,
        };
        self.add(value)
    }
    fn release_file(&mut self, file: usize) {
        if let Some(value) = self.files.get_mut(file) {
            *value = None;
        }
    }
    fn entry(&mut self, index: usize) -> Step<Option<usize>> {
        if self.names.is_empty() || index >= self.names.len() {
            return Err(native_error("Raw Date name index outside listing"));
        }
        self.name_buffer.clear();
        self.names.name_utf16(index, &mut self.name_buffer)?;
        if self.name_buffer.is_empty()
            || self.name_buffer.contains(&0)
            || self.name_buffer.contains(&47)
            || self.name_buffer == [46]
            || self.name_buffer == [46, 46]
        {
            return Err(native_error("Unvalidated raw Date basename"));
        }
        self.resolve_absolute(0)?;
        let child = self.file(0)?.child(&self.name_buffer, Some(index))?;
        self.add(child).map(Some)
    }
    fn mtime(&mut self, file: &usize) -> Step<i64> {
        // sdk() is a boot-initialized platform constant and already cached by Adapter
        // for this frame. It performs no File IO and does not cache any stat result.
        let Some(projection) = mtime_projection(self.platform.sdk()?) else {
            // No preceding native stat on unknown SDKs: retain File.lastModified.
            return self.java_time(*file, false);
        };
        let f = self
            .files
            .get(*file)
            .and_then(Option::as_ref)
            .ok_or_else(|| native_error("Invalid raw mtime File"))?;
        self.metadata.mtime(
            RawFileView {
                lexical: &f.lexical,
                entry_index: f.entry_index,
            },
            projection,
        )
    }
    fn birth(&mut self, file: &usize) -> Step<i64> {
        self.java_time(*file, true)
    }
    fn directory(&mut self, file: &usize) -> Step<bool> {
        let f = self
            .files
            .get(*file)
            .and_then(Option::as_ref)
            .ok_or_else(|| native_error("Invalid raw directory File"))?;
        self.metadata.is_directory(RawFileView {
            lexical: &f.lexical,
            entry_index: f.entry_index,
        })
    }
    fn new_digest(&mut self) -> Step<Handle> {
        self.platform.new_digest()
    }
    fn digest(&mut self, handle: Handle, path: &Text) -> Step<Vec<u8>> {
        self.platform.digest(handle, path)
    }
    fn release_digest(&mut self, handle: Handle) {
        self.platform.release_digest(handle)
    }
    fn cache_file(&mut self, store: &Text, name: &Text) -> Step<Text> {
        self.platform.cache_file(store, name)
    }
    fn lock_load(&mut self) -> Step<Handle> {
        self.platform.lock_load()
    }
    fn unlock_load(&mut self, token: Handle) -> Step<()> {
        self.platform.unlock_load(token)
    }
    fn open(&mut self, path: &Text) -> Step<Handle> {
        self.platform.open(path)
    }
    fn read(&mut self, handle: Handle, bytes: &mut [u8]) -> Step<usize> {
        self.platform.read(handle, bytes)
    }
    fn available(&mut self, handle: Handle) -> Step<bool> {
        self.platform.available(handle)
    }
    fn close_read(&mut self, handle: Handle) -> Step<()> {
        self.platform.close_read(handle)
    }
    fn prepare_write(&mut self, path: &Text) -> Step<Handle> {
        self.platform.prepare_write(path)
    }
    fn start(&mut self, handle: Handle) -> Step<()> {
        self.platform.start(handle)
    }
    fn write(&mut self, handle: Handle, bytes: &[u8]) -> Step<()> {
        self.platform.write(handle, bytes)
    }
    fn flush(&mut self, handle: Handle) -> Step<()> {
        self.platform.flush(handle)
    }
    fn finish(&mut self, handle: Handle) -> Step<()> {
        self.platform.finish(handle)
    }
    fn fail(&mut self, handle: Handle) -> Step<()> {
        self.platform.fail(handle)
    }
    fn suppress(&mut self, primary: &mut Failure, secondary: Failure) -> Step<()> {
        self.platform.suppress(primary, secondary)
    }
    fn discard(&mut self, error: Failure) {
        self.platform.discard(error)
    }
}
/// Caller must retain the ordinary header File and validated complete ordered name pool.
/// No fallback is permitted after entry; a Failure is restored through raise_error in this frame.
pub(crate) fn observe_raw_in_frame<'local, N: DateNames, M: DateMetadata>(
    env: &mut JNIEnv<'local>,
    directory: &JObject<'_>,
    lexical_dir: &[u16],
    names: &N,
    metadata: &mut M,
) -> Step<()> {
    if directory.is_null() {
        return Err(native_error("Null raw directory File"));
    }
    in_frame(
        env,
        JObject::null(),
        JObjectArray::default(),
        |_engine, platform| {
            let mut files = Vec::new();
            files.try_reserve_exact(1).map_err(|_| Failure::oom())?;
            files.push(Some(File {
                lexical: copy_text(lexical_dir)?,
                absolute: AbsolutePath::ResolveWithJava,
                entry_index: None,
                java: Some(directory.as_raw()),
            }));
            let mut raw = Raw {
                platform,
                names,
                metadata,
                files,
                name_buffer: Vec::new(),
            };
            observe_in(&mut raw, Some(&0), Some(names.len()))
        },
    )
}
#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn raw_children_keep_one_path_only_when_the_parent_paths_match() {
        fn text(value: &str) -> Text {
            value.encode_utf16().collect()
        }

        let absolute = File {
            lexical: text("/pictures/漫畫"),
            absolute: AbsolutePath::SameAsLexical,
            entry_index: None,
            java: None,
        };
        let name = text("page🎴.JPEG");
        let child = absolute
            .child(&name, Some(7))
            .map_err(|failure| failure.class)
            .unwrap();
        assert!(matches!(child.absolute, AbsolutePath::SameAsLexical));
        assert_eq!(
            child
                .absolute()
                .map_err(|failure| failure.class)
                .unwrap()
                .as_ptr(),
            child.lexical.as_ptr()
        );
        assert_eq!(
            child.absolute().map_err(|failure| failure.class).unwrap(),
            text("/pictures/漫畫/page🎴.JPEG")
        );
        assert_eq!(child.entry_index, Some(7));

        let relative = File {
            lexical: text("pictures/漫畫"),
            absolute: AbsolutePath::Separate(text("/base/pictures/漫畫")),
            entry_index: None,
            java: None,
        };
        let child = relative
            .child(&name, None)
            .map_err(|failure| failure.class)
            .unwrap();
        assert_eq!(child.lexical, text("pictures/漫畫/page🎴.JPEG"));
        assert_eq!(
            child.absolute().map_err(|failure| failure.class).unwrap(),
            text("/base/pictures/漫畫/page🎴.JPEG")
        );
        assert!(child.entry_index.is_none());
    }

    #[test]
    fn pinned_aosp_file_mtime_protocol_and_unknown_delegation() {
        for sdk in [29, 30, 31, 32, 33] {
            assert_eq!(mtime_projection(sdk), Some(MtimeProjection::Seconds));
        }
        for sdk in [34, 35, 36] {
            assert_eq!(mtime_projection(sdk), Some(MtimeProjection::Millis));
        }
        for sdk in [i32::MIN, 0, 21, 25, 26, 28, 37, i32::MAX] {
            assert_eq!(mtime_projection(sdk), None);
        }
    }
    fn units(value: &str) -> Text {
        assert!(value.len().is_multiple_of(4));
        (0..value.len())
            .step_by(4)
            .map(|i| u16::from_str_radix(&value[i..i + 4], 16).expect("captured UTF16"))
            .collect()
    }
    fn optional(value: &str) -> Option<Text> {
        if value == "-" {
            None
        } else {
            Some(units(value))
        }
    }
    #[test]
    fn actual_jdk_file65_parent_name_child_paths() {
        let mut count = 0;
        for row in include_str!("../../verification/dates-path-oracle/captured.txt").lines() {
            let fields: Vec<_> = row.split('|').collect();
            assert_eq!(fields.len(), 10);
            let lexical = units(fields[2]);
            let absolute = units(fields[3]);
            let name = units(fields[7]);
            assert_eq!(basename(&lexical), units(fields[4]));
            assert_eq!(parent(&lexical).map(ToOwned::to_owned), optional(fields[5]));
            if parent(&lexical).is_some() {
                assert_eq!(
                    parent(&absolute).map(ToOwned::to_owned),
                    optional(fields[6])
                );
            }
            assert_eq!(
                child_path(&lexical, &name).unwrap_or_default(),
                units(fields[8])
            );
            assert_eq!(
                child_path(&absolute, &name).unwrap_or_default(),
                units(fields[9])
            );
            count += 1;
        }
        assert_eq!(count, 65);
    }
}
