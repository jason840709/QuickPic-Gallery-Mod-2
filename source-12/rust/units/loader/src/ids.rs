//! Lazy class/member IDs. Only class globals persist; no image, Host or task is retained.
use super::{Arg, Error, Result};
use jni::{
    JNIEnv,
    objects::{GlobalRef, JClass, JFieldID, JMethodID, JStaticMethodID},
    signature::{JavaType, Primitive, ReturnType, TypeSignature},
};
use std::sync::OnceLock;
#[derive(Clone, Copy, Eq, Hash, PartialEq)]
#[repr(usize)]
pub(super) enum Kind {
    Object,
    Task,
    Loader,
    Options,
    Source,
    Frame,
    Dimensions,
    Queue,
    AtomicInt,
    AtomicRef,
    Handler,
    Message,
    File,
    Bitmap,
    Tiles,
    Animation,
    App,
    EinkRender,
    EinkDecode,
    Formats,
    Uri,
    String,
    Decode,
    Decoder,
    Header,
    Cache,
    CacheNode,
}
const NAMES: [&str; 27] = [
    "java/lang/Object",
    "com/alensw/a/PictureDecodeTask",
    "com/alensw/a/PictureLoader",
    "com/alensw/b/h/a",
    "com/alensw/b/c/f",
    "com/alensw/b/h/j",
    "com/alensw/b/h/i",
    "java/util/concurrent/ConcurrentLinkedQueue",
    "java/util/concurrent/atomic/AtomicInteger",
    "java/util/concurrent/atomic/AtomicReference",
    "android/os/Handler",
    "android/os/Message",
    "com/alensw/bean/CommonFile",
    "android/graphics/Bitmap",
    "com/alensw/b/h/n",
    "com/alensw/b/h/d",
    "io/github/jason840709/quickpic/QuickApp",
    "com/alensw/jni/EinkRender",
    "com/alensw/jni/EinkDecode",
    "com/alensw/jni/AnimationFormats",
    "android/net/Uri",
    "java/lang/String",
    "com/alensw/b/h/b",
    "com/alensw/b/h/c",
    "com/alensw/b/h/k",
    "com/alensw/b/a/a",
    "com/alensw/b/a/c",
];
const KINDS: [Kind; 27] = [
    Kind::Object,
    Kind::Task,
    Kind::Loader,
    Kind::Options,
    Kind::Source,
    Kind::Frame,
    Kind::Dimensions,
    Kind::Queue,
    Kind::AtomicInt,
    Kind::AtomicRef,
    Kind::Handler,
    Kind::Message,
    Kind::File,
    Kind::Bitmap,
    Kind::Tiles,
    Kind::Animation,
    Kind::App,
    Kind::EinkRender,
    Kind::EinkDecode,
    Kind::Formats,
    Kind::Uri,
    Kind::String,
    Kind::Decode,
    Kind::Decoder,
    Kind::Header,
    Kind::Cache,
    Kind::CacheNode,
];
static CLASSES: [OnceLock<GlobalRef>; 27] = [const { OnceLock::new() }; 27];
static OWNER: OnceLock<GlobalRef> = OnceLock::new();
pub(super) fn claim(env: &mut JNIEnv<'_>, owner: &JClass<'_>) -> Result<()> {
    if OWNER.get().is_none() {
        let candidate = env.new_global_ref(owner)?;
        let _ = OWNER.set(candidate);
    }
    if !env.is_same_object(OWNER.get().ok_or(Error::Internal)?.as_obj(), owner)? {
        return Err(Error::Internal);
    }
    Ok(())
}
pub(super) fn named(name: &str) -> Result<Kind> {
    NAMES
        .iter()
        .position(|v| *v == name)
        .map(|i| KINDS[i])
        .ok_or(Error::Internal)
}
pub(super) fn result(sig: &str) -> Result<Kind> {
    let ty = sig.rsplit_once(')').map_or(sig, |(_, ty)| ty);
    if ty == "Ljava/lang/Object;" {
        return Ok(Kind::Frame);
    }
    let name = ty
        .strip_prefix('L')
        .and_then(|v| v.strip_suffix(';'))
        .ok_or(Error::Internal)?;
    named(name)
}
pub(super) fn class(env: &mut JNIEnv<'_>, kind: Kind) -> Result<&'static GlobalRef> {
    let slot = &CLASSES[kind as usize];
    if slot.get().is_none() {
        let local = env.find_class(NAMES[kind as usize])?;
        let global = env.new_global_ref(&local)?;
        env.delete_local_ref(local)?;
        let _ = slot.set(global);
    }
    slot.get().ok_or(Error::Internal)
}
#[derive(Clone, Copy)]
enum Argument {
    Object,
    Int,
    Long,
    Bool,
}
#[derive(Clone)]
pub(super) struct Method {
    pub instance: Option<JMethodID>,
    pub static_id: Option<JStaticMethodID>,
    pub returns: ReturnType,
    args: [Argument; 6],
    count: usize,
}
impl Method {
    pub fn check(&self, args: &[Arg]) -> Result<()> {
        if self.count != args.len() {
            return Err(Error::Internal);
        }
        for (expected, actual) in self.args.iter().zip(args) {
            if !matches!(
                (expected, actual),
                (Argument::Object, Arg::Object(_))
                    | (Argument::Int, Arg::Int(_))
                    | (Argument::Long, Arg::Long(_))
                    | (Argument::Bool, Arg::Bool(_))
            ) {
                return Err(Error::Internal);
            }
        }
        Ok(())
    }
}
// This closed descriptor cohort is resolved lazily at its original use point.
// A slot publishes only a complete ID after Java lookup returns; no Rust lock spans Java.
static METHODS: [OnceLock<Method>; 52] = [const { OnceLock::new() }; 52];
#[inline]
fn method_slot(kind: Kind, name: &str, sig: &str, static_id: bool) -> Result<usize> {
    match (kind, name, sig, static_id) {
        (Kind::Queue, "contains", "(Ljava/lang/Object;)Z", false) => Ok(0),
        (Kind::Queue, "add", "(Ljava/lang/Object;)Z", false) => Ok(1),
        (Kind::Queue, "remove", "(Ljava/lang/Object;)Z", false) => Ok(2),
        (Kind::AtomicInt, "incrementAndGet", "()I", false) => Ok(3),
        (Kind::AtomicInt, "decrementAndGet", "()I", false) => Ok(4),
        (Kind::Options, "e", "()Lcom/alensw/b/h/a;", true) => Ok(5),
        (Kind::Options, "a", "(Lcom/alensw/b/h/a;)V", true) => Ok(6),
        (Kind::Task, "prepareSourceMetadata", "()Lcom/alensw/b/c/f;", false) => Ok(7),
        (Kind::Task, "decodePreview", "(Lcom/alensw/b/c/f;Landroid/net/Uri;)Lcom/alensw/b/h/j;", false) => Ok(8),
        (Kind::Frame, "c", "()Lcom/alensw/b/h/j;", false) => Ok(9),
        (Kind::Frame, "m", "()I", false) => Ok(10),
        (Kind::Animation, "c", "()Lcom/alensw/b/h/j;", false) => Ok(11),
        (Kind::Animation, "m", "()I", false) => Ok(12),
        (Kind::Tiles, "c", "()Lcom/alensw/b/h/j;", false) => Ok(13),
        (Kind::Tiles, "m", "()I", false) => Ok(14),
        (Kind::Handler, "obtainMessage", "(IIILjava/lang/Object;)Landroid/os/Message;", false) => Ok(15),
        (Kind::Message, "sendToTarget", "()V", false) => Ok(16),
        (Kind::File, "h", "()C", false) => Ok(17),
        (Kind::Decoder, "a", "()V", false) => Ok(18),
        (Kind::Source, "h", "()V", false) => Ok(19),
        (Kind::AtomicRef, "get", "()Ljava/lang/Object;", false) => Ok(20),
        (Kind::AtomicRef, "getAndSet", "(Ljava/lang/Object;)Ljava/lang/Object;", false) => Ok(21),
        (Kind::Tiles, "a", "(Lcom/alensw/b/c/f;Landroid/net/Uri;Ljava/lang/String;Landroid/os/Handler;)Lcom/alensw/b/h/n;", true) => Ok(22),
        (Kind::Formats, "isCandidate", "(Ljava/lang/String;)Z", true) => Ok(23),
        (Kind::Animation, "a", "(Lcom/alensw/b/c/f;Landroid/net/Uri;Landroid/os/Handler;)Lcom/alensw/b/h/d;", true) => Ok(24),
        (Kind::Animation, "readerPrime", "()Z", false) => Ok(25),
        (Kind::Loader, "releaseReserveBitmap", "()V", false) => Ok(26),
        (Kind::Loader, "allocateReserveBitmap", "()V", false) => Ok(27),
        (Kind::Decode, "a", "(Lcom/alensw/b/c/f;ZILcom/alensw/b/h/a;)Landroid/graphics/Bitmap;", true) => Ok(28),
        (Kind::Loader, "resizeToAreaLimit", "(Landroid/graphics/Bitmap;II)Landroid/graphics/Bitmap;", false) => Ok(29),
        (Kind::Frame, "<init>", "(Landroid/graphics/Bitmap;ILandroid/net/Uri;Lcom/alensw/b/h/a;)V", false) => Ok(30),
        (Kind::App, "a", "()Lio/github/jason840709/quickpic/QuickApp;", true) => Ok(31),
        (Kind::EinkRender, "init", "(Landroid/content/Context;)V", true) => Ok(32),
        (Kind::EinkRender, "decodeLimit", "()I", true) => Ok(33),
        (Kind::Options, "a", "(Z)V", false) => Ok(34),
        (Kind::EinkDecode, "decode", "(Landroid/net/Uri;Landroid/graphics/BitmapFactory$Options;)Landroid/graphics/Bitmap;", true) => Ok(35),
        (Kind::Decode, "a", "(Lcom/alensw/b/c/f;ILcom/alensw/b/h/a;)Landroid/graphics/Bitmap;", true) => Ok(36),
        (Kind::Options, "d", "()Z", false) => Ok(37),
        (Kind::Bitmap, "recycle", "()V", false) => Ok(38),
        (Kind::Cache, "b", "(Ljava/lang/Object;)Lcom/alensw/b/a/c;", false) => Ok(39),
        (Kind::Cache, "a", "(Ljava/lang/Object;Lcom/alensw/b/a/c;)Lcom/alensw/b/a/c;", false) => Ok(40),
        (Kind::Header, "<init>", "()V", false) => Ok(41),
        (Kind::Task, "openSource", "()Lcom/alensw/b/c/f;", false) => Ok(42),
        (Kind::Decoder, "<init>", "()V", false) => Ok(43),
        (Kind::File, "e", "()J", false) => Ok(44),
        (Kind::File, "i", "()Landroid/net/Uri;", false) => Ok(45),
        (Kind::Source, "f", "()J", false) => Ok(46),
        (Kind::Decoder, "b", "(Lcom/alensw/b/c/f;Z)Z", false) => Ok(47),
        (Kind::Decoder, "a", "(Lcom/alensw/b/h/k;J)V", false) => Ok(48),
        (Kind::Decode, "b", "(Lcom/alensw/b/c/f;Lcom/alensw/b/h/a;)Z", true) => Ok(49),
        (Kind::Frame, "<init>", "(Landroid/net/Uri;Lcom/alensw/b/h/a;)V", false) => Ok(50),
        (Kind::EinkRender, "useTiles", "(Z)Z", true) => Ok(51),
        _ => Err(Error::Internal),
    }
}
pub(super) fn method(
    env: &mut JNIEnv<'_>,
    kind: Kind,
    name: &'static str,
    sig: &'static str,
    static_id: bool,
) -> Result<&'static Method> {
    let slot = &METHODS[method_slot(kind, name, sig, static_id)?];
    if let Some(value) = slot.get() {
        return Ok(value);
    }
    // Resolve outside every Rust lock: class initialization may reenter native code.
    let class = class(env, kind)?;
    let signature = TypeSignature::from_str(sig)?;
    if signature.args.len() > 6 {
        return Err(Error::Internal);
    }
    let mut args = [Argument::Object; 6];
    for (output, value) in args.iter_mut().zip(&signature.args) {
        *output = match value {
            JavaType::Object(_) | JavaType::Array(_) => Argument::Object,
            JavaType::Primitive(Primitive::Int) => Argument::Int,
            JavaType::Primitive(Primitive::Long) => Argument::Long,
            JavaType::Primitive(Primitive::Boolean) => Argument::Bool,
            _ => return Err(Error::Internal),
        };
    }
    let (instance, static_method) = if static_id {
        (None, Some(env.get_static_method_id(class, name, sig)?))
    } else {
        (Some(env.get_method_id(class, name, sig)?), None)
    };
    let member = Method {
        instance,
        static_id: static_method,
        returns: signature.ret,
        args,
        count: signature.args.len(),
    };
    let _ = slot.set(member);
    slot.get().ok_or(Error::Internal)
}
#[derive(Clone)]
pub(super) struct Field {
    pub id: JFieldID,
    pub ty: ReturnType,
}
impl Field {
    pub fn check(&self, value: Arg) -> Result<()> {
        if matches!(
            (&self.ty, value),
            (ReturnType::Primitive(Primitive::Boolean), Arg::Bool(_))
                | (ReturnType::Primitive(Primitive::Int), Arg::Int(_))
                | (ReturnType::Primitive(Primitive::Long), Arg::Long(_))
                | (ReturnType::Object, Arg::Object(_))
        ) {
            Ok(())
        } else {
            Err(Error::Internal)
        }
    }
}

static FIELDS: [OnceLock<Field>; 35] = [const { OnceLock::new() }; 35];
#[inline]
fn field_slot(kind: Kind, name: &str, sig: &str) -> Result<usize> {
    match (kind, name, sig) {
        (Kind::Task, "loader", "Lcom/alensw/a/PictureLoader;") => Ok(0),
        (Kind::Task, "requestKind", "I") => Ok(1),
        (Kind::Task, "decodeOptions", "Lcom/alensw/b/h/a;") => Ok(2),
        (Kind::Task, "sourceUri", "Landroid/net/Uri;") => Ok(3),
        (Kind::Task, "previewReference", "Ljava/util/concurrent/atomic/AtomicReference;") => Ok(4),
        (Kind::Task, "referenceCount", "Ljava/util/concurrent/atomic/AtomicInteger;") => Ok(5),
        (Kind::Task, "resultHandler", "Landroid/os/Handler;") => Ok(6),
        (Kind::Task, "decodedSuccessfully", "Z") => Ok(7),
        (Kind::Task, "exifSession", "Lcom/alensw/b/h/c;") => Ok(8),
        (Kind::Task, "useRegionTiles", "Z") => Ok(9),
        (Kind::Task, "sourceFile", "Lcom/alensw/bean/CommonFile;") => Ok(10),
        (Kind::Loader, "activePreviewTasks", "Ljava/util/concurrent/ConcurrentLinkedQueue;") => Ok(11),
        (Kind::Loader, "displayMaximumDimension", "I") => Ok(12),
        (Kind::Loader, "displayPixelArea", "I") => Ok(13),
        (Kind::Loader, "displayMaximumArea", "I") => Ok(14),
        (Kind::Options, "mCancel", "Z") => Ok(15),
        (Kind::Options, "outMimeType", "Ljava/lang/String;") => Ok(16),
        (Kind::Options, "c", "I") => Ok(17),
        (Kind::Frame, "b", "Lcom/alensw/b/h/i;") => Ok(18),
        (Kind::Animation, "b", "Lcom/alensw/b/h/i;") => Ok(19),
        (Kind::Tiles, "b", "Lcom/alensw/b/h/i;") => Ok(20),
        (Kind::Dimensions, "d", "I") => Ok(21),
        (Kind::Task, "sourcePath", "Ljava/lang/String;") => Ok(22),
        (Kind::Task, "modifiedSeconds", "J") => Ok(23),
        (Kind::Options, "outWidth", "I") => Ok(24),
        (Kind::Options, "outHeight", "I") => Ok(25),
        (Kind::Options, "b", "I") => Ok(26),
        (Kind::Options, "d", "Z") => Ok(27),
        (Kind::Header, "a", "I") => Ok(28),
        (Kind::Header, "b", "I") => Ok(29),
        (Kind::Header, "c", "I") => Ok(30),
        (Kind::Header, "d", "I") => Ok(31),
        (Kind::Header, "i", "Z") => Ok(32),
        (Kind::Header, "o", "Ljava/lang/String;") => Ok(33),
        (Kind::Loader, "metadataCache", "Lcom/alensw/b/a/a;") => Ok(34),
        _ => Err(Error::Internal),
    }
}
pub(super) fn field(
    env: &mut JNIEnv<'_>,
    kind: Kind,
    name: &'static str,
    sig: &'static str,
) -> Result<&'static Field> {
    let slot = &FIELDS[field_slot(kind, name, sig)?];
    if let Some(value) = slot.get() {
        return Ok(value);
    }
    let class = class(env, kind)?;
    let ty = match sig {
        "Z" => ReturnType::Primitive(Primitive::Boolean),
        "I" => ReturnType::Primitive(Primitive::Int),
        "J" => ReturnType::Primitive(Primitive::Long),
        v if v.starts_with('L') => ReturnType::Object,
        _ => return Err(Error::Internal),
    };
    let member = Field {
        id: env.get_field_id(class, name, sig)?,
        ty,
    };
    let _ = slot.set(member);
    slot.get().ok_or(Error::Internal)
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn unchecked_call_rejects_wrong_primitive_and_argument_count() {
        let method = Method {
            instance: None,
            static_id: None,
            returns: ReturnType::Primitive(Primitive::Void),
            args: [Argument::Bool; 6],
            count: 1,
        };
        assert!(method.check(&[Arg::Bool(true)]).is_ok());
        assert!(method.check(&[Arg::Int(1)]).is_err());
        assert!(method.check(&[Arg::Object(0)]).is_err());
        assert!(method.check(&[]).is_err());
        assert!(method.check(&[Arg::Bool(true), Arg::Bool(false)]).is_err());
    }
    #[test]
    fn unchecked_object_argument_accepts_null_handle_but_not_number() {
        let method = Method {
            instance: None,
            static_id: None,
            returns: ReturnType::Object,
            args: [Argument::Object; 6],
            count: 1,
        };
        assert!(method.check(&[Arg::Object(0)]).is_ok());
        assert!(method.check(&[Arg::Object(17)]).is_ok());
        assert!(method.check(&[Arg::Int(17)]).is_err());
    }
}
