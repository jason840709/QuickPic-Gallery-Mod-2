//! Original at task state/effects adapter. This is an integration candidate, not default enabled.
use jni::sys::jboolean;
use jni::{
    JNIEnv,
    objects::{JClass, JObject, JValue, JValueOwned},
};
use quickpic_loader::port::{self, Platform};
use std::panic::{AssertUnwindSafe, catch_unwind};
#[path = "ids.rs"]
mod ids;
use ids::Kind;
#[path = "header.rs"]
mod header;

#[derive(Debug)]
enum Error {
    Java,
    Allocation,
    Internal,
}
impl From<jni::errors::Error> for Error {
    fn from(_: jni::errors::Error) -> Self {
        Self::Java
    }
}
type Result<T> = std::result::Result<T, Error>;
#[derive(Clone, Copy)]
enum Arg {
    Object(usize),
    Int(i32),
    Long(i64),
    Bool(bool),
}
struct Android<'e, 'l> {
    env: &'e mut JNIEnv<'l>,
    objects: Vec<(JObject<'l>, Kind)>,
    task: usize,
    loader: usize,
}
impl<'e, 'l> Android<'e, 'l> {
    fn new(env: &'e mut JNIEnv<'l>, task: JObject<'l>) -> Result<Self> {
        let mut objects = Vec::new();
        objects.try_reserve(96).map_err(|_| Error::Allocation)?;
        objects.push((JObject::null(), Kind::Object));
        objects.push((task, Kind::Task));
        let mut p = Self {
            env,
            objects,
            task: 1,
            loader: 0,
        };
        p.loader = p.object_field(1, "loader", "Lcom/alensw/a/PictureLoader;")?;
        Ok(p)
    }
    fn keep(&mut self, value: JObject<'l>, kind: Kind) -> Result<usize> {
        if value.is_null() {
            return Ok(0);
        }
        self.objects.try_reserve(1).map_err(|_| Error::Allocation)?;
        let id = self.objects.len();
        self.objects.push((value, kind));
        Ok(id)
    }
    fn arguments(&self, args: &[Arg]) -> Result<[jni::sys::jvalue; 6]> {
        let mut values = [jni::sys::jvalue { j: 0 }; 6];
        if args.len() > values.len() {
            return Err(Error::Internal);
        }
        for (a, v) in args.iter().zip(values.iter_mut()) {
            *v = match *a {
                Arg::Object(i) => jni::sys::jvalue {
                    l: self.objects.get(i).ok_or(Error::Internal)?.0.as_raw(),
                },
                Arg::Int(i) => jni::sys::jvalue { i },
                Arg::Long(j) => jni::sys::jvalue { j },
                Arg::Bool(b) => jni::sys::jvalue { z: u8::from(b) },
            };
        }
        Ok(values)
    }
    fn invoke(
        &mut self,
        id: usize,
        name: &'static str,
        sig: &'static str,
        args: &[Arg],
    ) -> Result<JValueOwned<'l>> {
        let receiver = self.objects.get(id).ok_or(Error::Internal)?;
        let member = ids::method(self.env, receiver.1, name, sig, false)?;
        member.check(args)?;
        let values = self.arguments(args)?;
        // SAFETY: member resolves this declared receiver class and exact signature;
        // argument tags/count were checked. Opaque objects come only from the original
        // typed fields, returns or constructors and remain live in this local frame.
        Ok(unsafe {
            self.env.call_method_unchecked(
                &receiver.0,
                member.instance.ok_or(Error::Internal)?,
                member.returns.clone(),
                &values[..args.len()],
            )?
        })
    }
    fn static_call(
        &mut self,
        class: &'static str,
        name: &'static str,
        sig: &'static str,
        args: &[Arg],
    ) -> Result<JValueOwned<'l>> {
        let kind = ids::named(class)?;
        let member = ids::method(self.env, kind, name, sig, true)?;
        member.check(args)?;
        let values = self.arguments(args)?;
        let class = ids::class(self.env, kind)?;
        // SAFETY: ID/class and return layout were resolved together from this fixed
        // descriptor. Arguments have checked primitive tags and live typed object refs.
        Ok(unsafe {
            self.env.call_static_method_unchecked(
                class,
                member.static_id.ok_or(Error::Internal)?,
                member.returns.clone(),
                &values[..args.len()],
            )?
        })
    }
    fn object_call(
        &mut self,
        id: usize,
        name: &'static str,
        sig: &'static str,
        args: &[Arg],
    ) -> Result<usize> {
        let v = self.invoke(id, name, sig, args)?.l()?;
        if sig.ends_with("Ljava/lang/Object;") && !v.is_null() {
            let class = ids::class(self.env, Kind::Frame)?;
            if !self.env.is_instance_of(&v, class)? {
                self.env.throw_new(
                    "java/lang/ClassCastException",
                    "loader atomic value is not a Frame",
                )?;
                return Err(Error::Java);
            }
        }
        self.keep(v, ids::result(sig)?)
    }
    fn static_object(
        &mut self,
        class: &'static str,
        name: &'static str,
        sig: &'static str,
        args: &[Arg],
    ) -> Result<usize> {
        let v = self.static_call(class, name, sig, args)?.l()?;
        self.keep(v, ids::result(sig)?)
    }
    fn field_value(
        &mut self,
        id: usize,
        name: &'static str,
        sig: &'static str,
    ) -> Result<JValueOwned<'l>> {
        let receiver = self.objects.get(id).ok_or(Error::Internal)?;
        let f = ids::field(self.env, receiver.1, name, sig)?;
        let v = self.env.get_field_unchecked(&receiver.0, f.id, f.ty.clone())?;
        if self.env.exception_check()? {
            return Err(Error::Java);
        }
        Ok(v)
    }
    fn object_field(&mut self, id: usize, name: &'static str, sig: &'static str) -> Result<usize> {
        let v = self.field_value(id, name, sig)?.l()?;
        self.keep(v, ids::result(sig)?)
    }
    fn int_field(&mut self, id: usize, name: &'static str) -> Result<i32> {
        Ok(self.field_value(id, name, "I")?.i()?)
    }
    fn bool_field(&mut self, id: usize, name: &'static str) -> Result<bool> {
        Ok(self.field_value(id, name, "Z")?.z()?)
    }
    fn write_field(
        &mut self,
        id: usize,
        name: &'static str,
        sig: &'static str,
        value: Arg,
    ) -> Result<()> {
        let receiver = self.objects.get(id).ok_or(Error::Internal)?;
        let f = ids::field(self.env, receiver.1, name, sig)?;
        f.check(value)?;
        let value = match value {
            Arg::Object(i) => JValue::Object(&self.objects[i].0),
            Arg::Bool(b) => JValue::Bool(u8::from(b)),
            Arg::Int(i) => JValue::Int(i),
            Arg::Long(j) => JValue::Long(j),
        };
        self.env.set_field_unchecked(&receiver.0, f.id, value)?;
        if self.env.exception_check()? {
            return Err(Error::Java);
        }
        Ok(())
    }
    fn set_null(&mut self, id: usize, name: &'static str, sig: &'static str) -> Result<()> {
        self.write_field(id, name, sig, Arg::Object(0))
    }
    fn set_bool(&mut self, id: usize, name: &'static str, value: bool) -> Result<()> {
        self.write_field(id, name, "Z", Arg::Bool(value))
    }
    fn queue(&mut self) -> Result<usize> {
        self.object_field(
            self.loader,
            "activePreviewTasks",
            "Ljava/util/concurrent/ConcurrentLinkedQueue;",
        )
    }
    fn handler(&mut self) -> Result<usize> {
        self.object_field(self.task, "resultHandler", "Landroid/os/Handler;")
    }
    fn optional(value: usize) -> Option<usize> {
        if value == 0 { None } else { Some(value) }
    }
}
impl Platform for Android<'_, '_> {
    type Object = usize;
    type Error = Error;
    fn request(&mut self) -> Result<i32> {
        self.int_field(self.task, "requestKind")
    }
    fn queued(&mut self) -> Result<bool> {
        let q = self.queue()?;
        Ok(self
            .invoke(
                q,
                "contains",
                "(Ljava/lang/Object;)Z",
                &[Arg::Object(self.task)],
            )?
            .z()?)
    }
    fn retain_task(&mut self) -> Result<()> {
        let count = self.object_field(
            self.task,
            "referenceCount",
            "Ljava/util/concurrent/atomic/AtomicInteger;",
        )?;
        self.invoke(count, "incrementAndGet", "()I", &[])?;
        Ok(())
    }
    fn enqueue(&mut self) -> Result<()> {
        let q = self.queue()?;
        self.invoke(q, "add", "(Ljava/lang/Object;)Z", &[Arg::Object(self.task)])?;
        Ok(())
    }
    fn install_options(&mut self) -> Result<()> {
        let guard = self.env.lock_obj(&self.objects[self.task].0)?;
        let value = self.static_object("com/alensw/b/h/a", "e", "()Lcom/alensw/b/h/a;", &[]);
        let result = match value {
            Ok(value) => self.write_field(self.task, "decodeOptions", "Lcom/alensw/b/h/a;", Arg::Object(value)),
            Err(e) => Err(e),
        };
        drop(guard);
        result
    }
    fn uri(&mut self) -> Result<usize> {
        self.object_field(self.task, "sourceUri", "Landroid/net/Uri;")
    }
    fn open_header(&mut self) -> Result<Option<usize>> {
        header::open(self)
    }
    fn options(&mut self) -> Result<usize> {
        self.object_field(self.task, "decodeOptions", "Lcom/alensw/b/h/a;")
    }
    fn cancelled(&mut self, options: usize) -> Result<bool> {
        self.bool_field(options, "mCancel")
    }
    fn current_frame(&mut self) -> Result<Option<usize>> {
        let r = self.object_field(
            self.task,
            "previewReference",
            "Ljava/util/concurrent/atomic/AtomicReference;",
        )?;
        let v = self.object_call(r, "get", "()Ljava/lang/Object;", &[])?;
        Ok(Self::optional(v))
    }
    fn send(&mut self, frame: Option<usize>) -> Result<()> {
        let handler = self.handler()?;
        if handler == 0 {
            return Ok(());
        }
        let Some(frame) = frame else { return Ok(()) };
        let clone = self.object_call(frame, "c", "()Lcom/alensw/b/h/j;", &[])?;
        let message = self.object_call(
            handler,
            "obtainMessage",
            "(IIILjava/lang/Object;)Landroid/os/Message;",
            &[Arg::Int(30), Arg::Int(0), Arg::Int(0), Arg::Object(clone)],
        )?;
        self.invoke(message, "sendToTarget", "()V", &[])?;
        Ok(())
    }
    fn video_kind(&mut self) -> Result<bool> {
        let file = self.object_field(self.task, "sourceFile", "Lcom/alensw/bean/CommonFile;")?;
        Ok(self.invoke(file, "h", "()C", &[])?.c()? == u16::from(b'V'))
    }
    fn thumbnail(&mut self, source: usize, uri: usize) -> Result<Option<usize>> {
        let v = self.object_call(
            self.task,
            "decodePreview",
            "(Lcom/alensw/b/c/f;Landroid/net/Uri;)Lcom/alensw/b/h/j;",
            &[Arg::Object(source), Arg::Object(uri)],
        )?;
        Ok(Self::optional(v))
    }
    fn release_frame(&mut self, frame: usize) -> Result<()> {
        self.invoke(frame, "m", "()I", &[])?;
        Ok(())
    }
    fn succeeded(&mut self) -> Result<()> {
        self.set_bool(self.task, "decodedSuccessfully", true)
    }
    fn close_decoder(&mut self) -> Result<()> {
        let decoder = self.object_field(self.task, "exifSession", "Lcom/alensw/b/h/c;")?;
        if decoder != 0 {
            self.invoke(decoder, "a", "()V", &[])?;
        }
        Ok(())
    }
    fn clear_decoder(&mut self) -> Result<()> {
        self.set_null(self.task, "exifSession", "Lcom/alensw/b/h/c;")
    }
    fn close_source(&mut self, source: usize) -> Result<()> {
        self.invoke(source, "h", "()V", &[])?;
        Ok(())
    }
    fn release_options(&mut self) -> Result<()> {
        let guard = self.env.lock_obj(&self.objects[self.task].0)?;
        let result = (|| {
            let options = self.options()?;
            self.static_call(
                "com/alensw/b/h/a",
                "a",
                "(Lcom/alensw/b/h/a;)V",
                &[Arg::Object(options)],
            )?;
            self.set_null(self.task, "decodeOptions", "Lcom/alensw/b/h/a;")
        })();
        drop(guard);
        result
    }
    fn dequeue(&mut self) -> Result<()> {
        let q = self.queue()?;
        self.invoke(
            q,
            "remove",
            "(Ljava/lang/Object;)Z",
            &[Arg::Object(self.task)],
        )?;
        Ok(())
    }
    fn release_task(&mut self) -> Result<()> {
        let count = self.object_field(
            self.task,
            "referenceCount",
            "Ljava/util/concurrent/atomic/AtomicInteger;",
        )?;
        if self.invoke(count, "decrementAndGet", "()I", &[])?.i()? == 0
            && self.bool_field(self.task, "decodedSuccessfully")?
        {
            let current = self.object_field(
                self.task,
                "previewReference",
                "Ljava/util/concurrent/atomic/AtomicReference;",
            )?;
            let old = self.object_call(
                current,
                "getAndSet",
                "(Ljava/lang/Object;)Ljava/lang/Object;",
                &[Arg::Object(0)],
            )?;
            if old != 0 {
                self.release_frame(old)?;
            }
        }
        Ok(())
    }
    fn video_header(&mut self) -> Result<bool> {
        self.bool_field(self.task, "useRegionTiles")
    }
    fn video_frame(&mut self, source: usize, uri: usize, options: usize) -> Result<Option<usize>> {
        let mime = self.object_field(options, "outMimeType", "Ljava/lang/String;")?;
        let handler = self.handler()?;
        let v=self.static_object("com/alensw/b/h/n","a","(Lcom/alensw/b/c/f;Landroid/net/Uri;Ljava/lang/String;Landroid/os/Handler;)Lcom/alensw/b/h/n;",&[Arg::Object(source),Arg::Object(uri),Arg::Object(mime),Arg::Object(handler)])?;
        Ok(Self::optional(v))
    }
    fn animation_candidate(&mut self, options: usize) -> Result<bool> {
        let mime = self.object_field(options, "outMimeType", "Ljava/lang/String;")?;
        Ok(self
            .static_call(
                "com/alensw/jni/AnimationFormats",
                "isCandidate",
                "(Ljava/lang/String;)Z",
                &[Arg::Object(mime)],
            )?
            .z()?)
    }
    fn animation_frame(&mut self, source: usize, uri: usize) -> Result<Option<usize>> {
        let handler = self.handler()?;
        let v = self.static_object(
            "com/alensw/b/h/d",
            "a",
            "(Lcom/alensw/b/c/f;Landroid/net/Uri;Landroid/os/Handler;)Lcom/alensw/b/h/d;",
            &[Arg::Object(source), Arg::Object(uri), Arg::Object(handler)],
        )?;
        Ok(Self::optional(v))
    }
    fn orientation(&mut self, frame: usize, options: usize) -> Result<()> {
        let dims = self.object_field(frame, "b", "Lcom/alensw/b/h/i;")?;
        let angle = self.int_field(options, "c")?;
        self.write_field(dims, "d", "I", Arg::Int(angle))?;
        Ok(())
    }
    fn animation_instance(&mut self, frame: usize) -> Result<bool> {
        Ok(self
            .env
            .is_instance_of(&self.objects[frame].0, "com/alensw/b/h/d")?)
    }
    fn prime_animation(&mut self, frame: usize) -> Result<bool> {
        Ok(self.invoke(frame, "readerPrime", "()Z", &[])?.z()?)
    }
    fn before_decode(&mut self) -> Result<()> {
        self.invoke(self.loader, "releaseReserveBitmap", "()V", &[])?;
        Ok(())
    }
    fn after_decode(&mut self) -> Result<()> {
        self.invoke(self.loader, "allocateReserveBitmap", "()V", &[])?;
        Ok(())
    }
    fn screen_decode(&mut self, source: usize, options: usize) -> Result<Option<usize>> {
        let limit = self.int_field(self.loader, "displayMaximumDimension")?;
        let v = self.static_object(
            "com/alensw/b/h/b",
            "a",
            "(Lcom/alensw/b/c/f;ZILcom/alensw/b/h/a;)Landroid/graphics/Bitmap;",
            &[
                Arg::Object(source),
                Arg::Bool(false),
                Arg::Int(limit),
                Arg::Object(options),
            ],
        )?;
        Ok(Self::optional(v))
    }
    fn screen_scale(&mut self, bitmap: usize) -> Result<usize> {
        let area = self.int_field(self.loader, "displayPixelArea")?;
        let max = self.int_field(self.loader, "displayMaximumArea")?;
        self.object_call(
            self.loader,
            "resizeToAreaLimit",
            "(Landroid/graphics/Bitmap;II)Landroid/graphics/Bitmap;",
            &[Arg::Object(bitmap), Arg::Int(area), Arg::Int(max)],
        )
    }
    fn bitmap_frame(
        &mut self,
        bitmap: usize,
        stage: i32,
        uri: usize,
        options: usize,
    ) -> Result<usize> {
        let args = [
            Arg::Object(bitmap),
            Arg::Int(stage),
            Arg::Object(uri),
            Arg::Object(options),
        ];
        let signature = "(Landroid/graphics/Bitmap;ILandroid/net/Uri;Lcom/alensw/b/h/a;)V";
        let member = ids::method(self.env, Kind::Frame, "<init>", signature, false)?;
        member.check(&args)?;
        let values = self.arguments(&args)?;
        let class = ids::class(self.env, Kind::Frame)?;
        // SAFETY: fixed Frame constructor ID belongs to this live class; four
        // checked args are Bitmap/int/Uri/Options from original typed operations.
        let value = unsafe {
            self.env.new_object_unchecked(
                class,
                member.instance.ok_or(Error::Internal)?,
                &values[..args.len()],
            )?
        };
        self.keep(value, Kind::Frame)
    }
    fn eink_init(&mut self) -> Result<()> {
        let app = self.static_object(
            "io/github/jason840709/quickpic/QuickApp",
            "a",
            "()Lio/github/jason840709/quickpic/QuickApp;",
            &[],
        )?;
        self.static_call(
            "com/alensw/jni/EinkRender",
            "init",
            "(Landroid/content/Context;)V",
            &[Arg::Object(app)],
        )?;
        Ok(())
    }
    fn decode_limit(&mut self) -> Result<i32> {
        Ok(self
            .static_call("com/alensw/jni/EinkRender", "decodeLimit", "()I", &[])?
            .i()?)
    }
    fn reset_decode_options(&mut self, options: usize) -> Result<()> {
        self.invoke(options, "a", "(Z)V", &[Arg::Bool(false)])?;
        Ok(())
    }
    fn eink_decode(&mut self, uri: usize, options: usize) -> Result<Option<usize>> {
        let v = self.static_object(
            "com/alensw/jni/EinkDecode",
            "decode",
            "(Landroid/net/Uri;Landroid/graphics/BitmapFactory$Options;)Landroid/graphics/Bitmap;",
            &[Arg::Object(uri), Arg::Object(options)],
        )?;
        Ok(Self::optional(v))
    }
    fn full_decode(&mut self, source: usize, limit: i32, options: usize) -> Result<Option<usize>> {
        let v = self.static_object(
            "com/alensw/b/h/b",
            "a",
            "(Lcom/alensw/b/c/f;ILcom/alensw/b/h/a;)Landroid/graphics/Bitmap;",
            &[Arg::Object(source), Arg::Int(limit), Arg::Object(options)],
        )?;
        Ok(Self::optional(v))
    }
    fn may_retry(&mut self, options: usize) -> Result<bool> {
        Ok(self.invoke(options, "d", "()Z", &[])?.z()?)
    }
    fn recycle_bitmap(&mut self, bitmap: usize) -> Result<()> {
        self.invoke(bitmap, "recycle", "()V", &[])?;
        Ok(())
    }
}
impl Android<'_, '_> {
    fn allocate(&mut self, kind: Kind, signature: &'static str) -> Result<usize> {
        ids::method(self.env, kind, "<init>", signature, false)?;
        let class = ids::class(self.env, kind)?;
        let value = self.env.alloc_object(class)?;
        self.keep(value, kind)
    }
    fn initialize(&mut self, object: usize, kind: Kind, signature: &'static str, args: &[Arg]) -> Result<()> {
        let member = ids::method(self.env, kind, "<init>", signature, false)?;
        member.check(args)?;
        let values = self.arguments(args)?;
        let class = <&JClass>::from(ids::class(self.env, kind)?.as_obj());
        let raw = self.env.get_native_interface();
        let target = self.objects.get(object).ok_or(Error::Internal)?.0.as_raw();
        let constructor = member.instance.ok_or(Error::Internal)?.into_raw();
        // SAFETY: this exact class was AllocObject'ed locally; no escape before init.
        // The pinned constructor ID/signature and every argument tag/count are checked.
        // Nonvirtual invocation preserves invoke-direct; check its Java Throwable immediately.
        unsafe {
            let call = (**raw).CallNonvirtualVoidMethodA.ok_or(Error::Internal)?;
            call(raw, target, class.as_raw(), constructor, values.as_ptr());
        }
        if self.env.exception_check()? { Err(Error::Java) } else { Ok(()) }
    }
    fn make_empty(&mut self, kind: Kind) -> Result<usize> {
        let value = self.allocate(kind, "()V")?;
        self.initialize(value, kind, "()V", &[])?;
        Ok(value)
    }
    fn long_field(&mut self, id: usize, name: &'static str) -> Result<i64> {
        Ok(self.field_value(id, name, "J")?.j()?)
    }
    fn mime_equals(&mut self, object: usize, name: &'static str, expected: &[u8]) -> Result<bool> {
        let mime = self.object_field(object, name, "Ljava/lang/String;")?;
        if mime == 0 { return Ok(false); }
        // ASCII MIME literals compare identically in modified UTF-8, including invalid
        // surrogate-containing alternatives (which cannot equal these ASCII literals).
        let value = self.env.get_string(<&jni::objects::JString>::from(&self.objects[mime].0))?;
        Ok(value.to_bytes() == expected)
    }
}
impl header::HeaderPlatform for Android<'_, '_> {
    fn cached_header(&mut self) -> Result<Option<usize>> {
        let cache = self.object_field(self.loader, "metadataCache", "Lcom/alensw/b/a/a;")?;
        let uri = self.uri()?;
        let value = self.object_call(cache, "b", "(Ljava/lang/Object;)Lcom/alensw/b/a/c;", &[Arg::Object(uri)])?;
        if value == 0 { return Ok(None); }
        let header_class = ids::class(self.env, Kind::Header)?;
        if !self.env.is_instance_of(&self.objects[value].0, header_class)? {
            self.env.throw_new("java/lang/ClassCastException", "cached header is not metadata")?;
            return Err(Error::Java);
        }
        self.objects[value].1 = Kind::Header;
        Ok(Some(value))
    }
    fn new_header(&mut self) -> Result<usize> { self.make_empty(Kind::Header) }
    fn copy_header_to_options(&mut self, record: usize, options: usize) -> Result<()> {
        for (from, to) in [("a", "outWidth"), ("b", "outHeight"), ("c", "b"), ("d", "c")] {
            let value = self.int_field(record, from)?;
            self.write_field(options, to, "I", Arg::Int(value))?;
        }
        let value = self.bool_field(record, "i")?;
        self.set_bool(options, "d", value)?;
        let mime = self.object_field(record, "o", "Ljava/lang/String;")?;
        self.write_field(options, "outMimeType", "Ljava/lang/String;", Arg::Object(mime))
    }
    fn set_angle(&mut self, options: usize, value: i32) -> Result<()> { self.write_field(options, "c", "I", Arg::Int(value)) }
    fn angle(&mut self, options: usize) -> Result<i32> { self.int_field(options, "c") }
    fn width(&mut self, options: usize) -> Result<i32> { self.int_field(options, "outWidth") }
    fn height(&mut self, options: usize) -> Result<i32> { self.int_field(options, "outHeight") }
    fn set_width(&mut self, options: usize, value: i32) -> Result<()> { self.write_field(options, "outWidth", "I", Arg::Int(value)) }
    fn set_height(&mut self, options: usize, value: i32) -> Result<()> { self.write_field(options, "outHeight", "I", Arg::Int(value)) }
    fn publish_header(&mut self) -> Result<()> {
        let options = self.options()?;
        let frame = if self.int_field(options, "outWidth")? != 0 {
            let options = self.options()?;
            if self.int_field(options, "outHeight")? != 0 {
                let signature = "(Landroid/net/Uri;Lcom/alensw/b/h/a;)V";
                let frame = self.allocate(Kind::Frame, signature)?;
                let file = self.object_field(self.task, "sourceFile", "Lcom/alensw/bean/CommonFile;")?;
                let uri = self.object_call(file, "i", "()Landroid/net/Uri;", &[])?;
                let options = self.options()?;
                self.initialize(frame, Kind::Frame, signature, &[Arg::Object(uri), Arg::Object(options)])?;
                frame
            } else { 0 }
        } else { 0 };
        let reference = self.object_field(self.task, "previewReference", "Ljava/util/concurrent/atomic/AtomicReference;")?;
        let previous = self.object_call(reference, "getAndSet", "(Ljava/lang/Object;)Ljava/lang/Object;", &[Arg::Object(frame)])?;
        if previous != 0 { self.release_frame(previous)?; }
        Ok(())
    }
    fn open_source(&mut self) -> Result<Option<usize>> {
        let source = self.object_call(self.task, "openSource", "()Lcom/alensw/b/c/f;", &[])?;
        Ok(Self::optional(source))
    }
    fn install_decoder(&mut self) -> Result<()> {
        let decoder = self.make_empty(Kind::Decoder)?;
        self.write_field(self.task, "exifSession", "Lcom/alensw/b/h/c;", Arg::Object(decoder))
    }
    fn file_time_seconds(&mut self) -> Result<i64> {
        let file = self.object_field(self.task, "sourceFile", "Lcom/alensw/bean/CommonFile;")?;
        Ok(self.invoke(file, "e", "()J", &[])?.j()?)
    }
    fn set_task_time(&mut self, seconds: i64) -> Result<()> { self.write_field(self.task, "modifiedSeconds", "J", Arg::Long(seconds)) }
    fn task_time(&mut self) -> Result<i64> { self.long_field(self.task, "modifiedSeconds") }
    fn local_path_present(&mut self) -> Result<bool> { Ok(self.object_field(self.task, "sourcePath", "Ljava/lang/String;")? != 0) }
    fn source_time_millis(&mut self, source: usize) -> Result<i64> { Ok(self.invoke(source, "f", "()J", &[])?.j()?) }
    fn image_kind(&mut self) -> Result<bool> {
        let file = self.object_field(self.task, "sourceFile", "Lcom/alensw/bean/CommonFile;")?;
        Ok(self.invoke(file, "h", "()C", &[])?.c()? == u16::from(b'I'))
    }
    fn probe_metadata(&mut self, source: usize) -> Result<bool> {
        let decoder = self.object_field(self.task, "exifSession", "Lcom/alensw/b/h/c;")?;
        Ok(self.invoke(decoder, "b", "(Lcom/alensw/b/c/f;Z)Z", &[Arg::Object(source), Arg::Bool(true)])?.z()?)
    }
    fn decode_metadata(&mut self, record: usize, millis: i64) -> Result<()> {
        let decoder = self.object_field(self.task, "exifSession", "Lcom/alensw/b/h/c;")?;
        self.invoke(decoder, "a", "(Lcom/alensw/b/h/k;J)V", &[Arg::Object(record), Arg::Long(millis)])?;
        Ok(())
    }
    fn probe_bounds(&mut self, source: usize, options: usize) -> Result<bool> {
        Ok(self.static_call("com/alensw/b/h/b", "b", "(Lcom/alensw/b/c/f;Lcom/alensw/b/h/a;)Z", &[Arg::Object(source), Arg::Object(options)])?.z()?)
    }
    fn copy_bounds_to_header(&mut self, record: usize, options: usize) -> Result<()> {
        let width = self.int_field(options, "outWidth")?;
        self.write_field(record, "a", "I", Arg::Int(width))?;
        let height = self.int_field(options, "outHeight")?;
        self.write_field(record, "b", "I", Arg::Int(height))?;
        self.write_field(record, "d", "I", Arg::Int(0))?;
        let native = self.mime_equals(options, "outMimeType", b"image/jpeg")? || self.mime_equals(options, "outMimeType", b"image/png")?;
        self.set_bool(record, "i", native)?;
        let mime = self.object_field(options, "outMimeType", "Ljava/lang/String;")?;
        self.write_field(record, "o", "Ljava/lang/String;", Arg::Object(mime))
    }
    fn store_header(&mut self, header: usize) -> Result<()> {
        let cache = self.object_field(self.loader, "metadataCache", "Lcom/alensw/b/a/a;")?;
        let uri = self.uri()?;
        self.object_call(cache, "a", "(Ljava/lang/Object;Lcom/alensw/b/a/c;)Lcom/alensw/b/a/c;", &[Arg::Object(uri), Arg::Object(header)])?;
        Ok(())
    }
    fn tile_candidate(&mut self, record: usize) -> Result<bool> {
        let class = ids::class(self.env, Kind::Tiles)?;
        if !self.env.get_static_field(class, "a", "Z")?.z()? || record == 0 { return Ok(false); }
        let width = self.int_field(record, "a")?;
        let height = self.int_field(record, "b")?;
        let area = width.wrapping_mul(height);
        if self.mime_equals(record, "o", b"image/jpeg")? {
            return Ok(self.bool_field(record, "i")? && area > 0x12c000);
        }
        Ok(self.mime_equals(record, "o", b"image/png")? && area > 0x3e8000)
    }
    fn use_tiles(&mut self, candidate: bool) -> Result<bool> { Ok(self.static_call("com/alensw/jni/EinkRender", "useTiles", "(Z)Z", &[Arg::Bool(candidate)])?.z()?) }
    fn set_task_tiles(&mut self, value: bool) -> Result<()> { self.set_bool(self.task, "useRegionTiles", value) }
    fn enable_sample_scaling(&mut self, options: usize) -> Result<()> { self.invoke(options, "a", "(Z)V", &[Arg::Bool(true)])?; Ok(()) }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_alensw_jni_RustLoader_nativeRun(
    mut env: JNIEnv<'_>,
    class: JClass<'_>,
    task: JObject<'_>,
) -> jboolean {
    let result = catch_unwind(AssertUnwindSafe(|| {
        env.with_local_frame(256, |env| {
            ids::claim(env, &class)?;
            if task.is_null() {
                env.throw_new("java/lang/NullPointerException", "null loader task")?;
                return Err(Error::Java);
            }
            let task_class = ids::class(env, Kind::Task)?;
            if !env.is_instance_of(&task, task_class)? {
                env.throw_new(
                    "java/lang/IllegalArgumentException",
                    "wrong loader task type",
                )?;
                return Err(Error::Java);
            }
            let task = env.new_local_ref(&task)?;
            let mut p = Android::new(env, task)?;
            port::run(&mut p)
        })
    }));
    match result {
        Ok(Ok(())) => 1,
        other => {
            if matches!(env.exception_check(), Ok(false)) {
                let kind = if matches!(other, Ok(Err(Error::Allocation))) {
                    "java/lang/OutOfMemoryError"
                } else {
                    "java/lang/IllegalStateException"
                };
                let _ = env.throw_new(kind, "Rust loader control failure");
            }
            0
        }
    }
}
