//! Concrete dp/a.e caller cohort. Only cached Java platform/UI/loader effects
//! cross JNI. The Reader core invokes these Rust bodies in the same event.
use super::*;
use jni::sys::{jchar, jobject};
#[derive(Clone, Copy)]
#[repr(usize)]
enum C {
    Dp,
    Folder,
    Record,
    List,
    File,
    Uri,
    App,
    Loader,
    Frame,
    Platform,
    Pending,
}
const CLASSES: [&str; 11] = [
    "com/alensw/ui/c/PictureViewerController",
    "com/alensw/a/e",
    "com/alensw/a/d",
    "java/util/ArrayList",
    "java/io/File",
    "android/net/Uri",
    "io/github/jason840709/quickpic/QuickApp",
    "com/alensw/a/PictureLoader",
    "com/alensw/b/h/j",
    "com/alensw/jni/CallerPlatform",
    "com/alensw/jni/ReaderMode$Pending",
];
#[derive(Clone, Copy)]
#[repr(usize)]
enum F {
    Folder,
    Uri,
    Kind,
    Old,
    Index,
    Entries,
    Name,
    RecordKind,
}
const FIELDS: [(C, &str, &str, ReturnType); 8] = [
    (C::Dp, "album", "Lcom/alensw/a/e;", OBJECT),
    (C::Dp, "currentUri", "Landroid/net/Uri;", OBJECT),
    (C::Dp, "mediaKind", "C", ReturnType::Primitive(Primitive::Char)),
    (C::Dp, "retainedNeighborPreview", "Lcom/alensw/b/h/j;", OBJECT),
    (C::Folder, "c", "I", INT),
    (C::Folder, "i", "Ljava/util/ArrayList;", OBJECT),
    (C::Record, "b", "Ljava/lang/String;", OBJECT),
    (C::Record, "c", "C", ReturnType::Primitive(Primitive::Char)),
];
#[derive(Clone, Copy)]
#[repr(usize)]
enum M {
    Size,
    Get,
    FileInit,
    FromFile,
    Release,
    Load,
    Display,
    NullSize,
    NullGet,
    Name,
    Kind,
    PendingInit,
    NullLoad,
    RecordType,
}
const METHODS: [(C, &str, &str, bool, ReturnType); 14] = [
    (C::List, "size", "()I", false, INT),
    (C::List, "get", "(I)Ljava/lang/Object;", false, OBJECT),
    (
        C::File,
        "<init>",
        "(Ljava/io/File;Ljava/lang/String;)V",
        false,
        VOID,
    ),
    (
        C::Uri,
        "fromFile",
        "(Ljava/io/File;)Landroid/net/Uri;",
        true,
        OBJECT,
    ),
    (C::Frame, "m", "()I", false, INT),
    (
        C::Loader,
        "requestPicture",
        "(Landroid/net/Uri;CILandroid/os/Handler;)Lcom/alensw/a/PictureRequest;",
        false,
        OBJECT,
    ),
    (
        C::Dp,
        "rustReaderDisplay",
        "(Ljava/lang/Object;)V",
        false,
        VOID,
    ),
    (C::Platform, "size", "(Ljava/util/ArrayList;)I", true, INT),
    (
        C::Platform,
        "get",
        "(Ljava/util/ArrayList;I)Ljava/lang/Object;",
        true,
        OBJECT,
    ),
    (
        C::Platform,
        "name",
        "(Ljava/lang/Object;)Ljava/lang/String;",
        true,
        OBJECT,
    ),
    (
        C::Platform,
        "kind",
        "(Ljava/lang/Object;)C",
        true,
        ReturnType::Primitive(Primitive::Char),
    ),
    (
        C::Pending,
        "<init>",
        "(Lcom/alensw/jni/ReaderMode$State;ILandroid/net/Uri;Landroid/net/Uri;I)V",
        false,
        VOID,
    ),
    (
        C::Platform,
        "load",
        "(Lcom/alensw/a/PictureLoader;Landroid/net/Uri;CILandroid/os/Handler;)Lcom/alensw/a/PictureRequest;",
        true,
        OBJECT,
    ),
    (
        C::Platform,
        "recordType",
        "()Ljava/lang/Class;",
        true,
        OBJECT,
    ),
];
struct Meta {
    classes: [OnceLock<GlobalRef>; 11],
    fields: [OnceLock<JFieldID>; 8],
    methods: [OnceLock<MethodId>; 14],
    empty: OnceLock<JStaticFieldID>,
    loader: OnceLock<JStaticFieldID>,
}
static META: OnceLock<Meta> = OnceLock::new();
impl Meta {
    fn resolve(env: &mut JNIEnv<'_>) -> jni::errors::Result<Self> {
        let m = Self {
            classes: std::array::from_fn(|_| OnceLock::new()),
            fields: std::array::from_fn(|_| OnceLock::new()),
            methods: std::array::from_fn(|_| OnceLock::new()),
            empty: OnceLock::new(),
            loader: OnceLock::new(),
        };
        // The Host already exists at production activation. Do not resolve e,
        // QuickApp, loader, Frame or File before their actual source access.
        m.class(env, C::Dp)?;
        Ok(m)
    }
    fn class(&self, env: &mut JNIEnv<'_>, c: C) -> jni::errors::Result<&GlobalRef> {
        let slot = &self.classes[c as usize];
        if slot.get().is_none() {
            let local = if matches!(c, C::Record) {
                // Java class literal resolves d for check-cast without running
                // its initializer; FindClass/GetFieldID must not run it early.
                let MethodId::Static(id) = self.method(env, M::RecordType)? else {
                    return Err(jni::errors::Error::WrongJValueType(
                        "record class method",
                        "static",
                    ));
                };
                // SAFETY: fixed ()Class declaration, cached Platform class/ID.
                {
                    let class = self.class(env, C::Platform)?;
                    // SAFETY: recordType is the resolved Platform static ()Class method; no arguments.
                    unsafe { env.call_static_method_unchecked(class, *id, OBJECT, &[])? }.l()?
                }
            } else {
                env.find_class(CLASSES[c as usize])?.into()
            };
            let candidate = env.new_global_ref(&local)?;
            env.delete_local_ref(local)?;
            let _race = slot.set(candidate);
        }
        slot.get()
            .ok_or(jni::errors::Error::NullPtr("caller class publication"))
    }
    fn field(&self, env: &mut JNIEnv<'_>, f: F) -> jni::errors::Result<JFieldID> {
        let slot = &self.fields[f as usize];
        if slot.get().is_none() {
            let (c, n, s, _) = &FIELDS[f as usize];
            let class = self.class(env, *c)?;
            let id = env.get_field_id(class, *n, *s)?;
            let _race = slot.set(id);
        }
        slot.get()
            .copied()
            .ok_or(jni::errors::Error::NullPtr("caller field publication"))
    }
    fn method(&self, env: &mut JNIEnv<'_>, method: M) -> jni::errors::Result<&MethodId> {
        let slot = &self.methods[method as usize];
        if slot.get().is_none() {
            let (c, n, s, st, ret) = &METHODS[method as usize];
            if TypeSignature::from_str(s)?.ret != *ret {
                return Err(jni::errors::Error::WrongJValueType(
                    "caller descriptor",
                    "return",
                ));
            }
            let class = self.class(env, *c)?;
            let id = if *st {
                MethodId::Static(env.get_static_method_id(class, *n, *s)?)
            } else {
                MethodId::Instance(env.get_method_id(class, *n, *s)?)
            };
            let _race = slot.set(id);
        }
        slot.get()
            .ok_or(jni::errors::Error::NullPtr("caller method publication"))
    }
    fn empty(&self, env: &mut JNIEnv<'_>) -> jni::errors::Result<JStaticFieldID> {
        if self.empty.get().is_none() {
            let class = self.class(env, C::Uri)?;
            let id = env.get_static_field_id(class, "EMPTY", "Landroid/net/Uri;")?;
            let _race = self.empty.set(id);
        }
        self.empty
            .get()
            .copied()
            .ok_or(jni::errors::Error::NullPtr("empty URI field publication"))
    }
    fn loader(&self, env: &mut JNIEnv<'_>) -> jni::errors::Result<JStaticFieldID> {
        if self.loader.get().is_none() {
            let class = self.class(env, C::App)?;
            let id = env.get_static_field_id(class, "u", "Lcom/alensw/a/PictureLoader;")?;
            let _race = self.loader.set(id);
        }
        self.loader
            .get()
            .copied()
            .ok_or(jni::errors::Error::NullPtr("loader field publication"))
    }
}
impl<'local> Adapter<'local> {
    /// One concrete backend selection per borrowed host. Exact class preserves
    /// subclass overrides through the original interface; no eager getter data.
    pub(super) fn dp_host(&mut self, h: Handle) -> Result<bool, Failure<'local>> {
        let Some(meta) = META.get() else {
            return Ok(false);
        };
        if h.0 == 0 {
            return Ok(false);
        }
        if let Some(kind) = self.caller_hosts[h.0] {
            return Ok(kind);
        }
        let java = self.refs[h.0]
            .as_ref()
            .ok_or(Failure::Bridge("Missing caller host"))?;
        let result = self.env.get_object_class(java);
        let class = self.result(result)?;
        let result = self.env.is_same_object(
            &class,
            meta.classes[C::Dp as usize]
                .get()
                .ok_or(Failure::Bridge("Caller dp class missing"))?
                .as_obj(),
        );
        let same = self.result(result)?;
        let result = self.env.delete_local_ref(class);
        self.result(result)?;
        self.caller_hosts[h.0] = Some(same);
        Ok(same)
    }
    fn caller_meta(&self) -> Result<&'static Meta, Failure<'local>> {
        META.get()
            .ok_or(Failure::Bridge("Caller metadata unprepared"))
    }
    fn caller_raw(&self, h: Handle) -> Result<jobject, Failure<'local>> {
        self.refs
            .get(h.0)
            .and_then(Option::as_ref)
            .map(JObject::as_raw)
            .ok_or(Failure::Bridge("Invalid caller reference"))
    }
    fn caller_field(&mut self, h: Handle, f: F) -> Result<JValueOwned<'local>, Failure<'local>> {
        let m = self.caller_meta()?;
        let resolved = m.field(&mut self.env, f);
        let id = self.result(resolved)?;
        let java = self
            .refs
            .get(h.0)
            .and_then(Option::as_ref)
            .ok_or(Failure::Bridge("Invalid caller field owner"))?;
        let result = self
            .env
            .get_field_unchecked(java, id, FIELDS[f as usize].3.clone());
        self.result(result)
    }
    fn caller_object(&mut self, h: Handle, f: F) -> Result<Handle, Failure<'local>> {
        let o = self
            .caller_field(h, f)?
            .l()
            .map_err(|_| Failure::Bridge("Caller object field"))?;
        self.keep(o)
    }
    fn caller_put(
        &mut self,
        h: Handle,
        f: F,
        value: JValue<'_, '_>,
    ) -> Result<(), Failure<'local>> {
        let m = self.caller_meta()?;
        let resolved = m.field(&mut self.env, f);
        let id = self.result(resolved)?;
        let java = self
            .refs
            .get(h.0)
            .and_then(Option::as_ref)
            .ok_or(Failure::Bridge("Invalid caller field owner"))?;
        let result = self.env.set_field_unchecked(java, id, value);
        self.result(result)
    }
    fn caller_call(
        &mut self,
        h: Option<Handle>,
        method: M,
        args: &[jvalue],
    ) -> Result<JValueOwned<'local>, Failure<'local>> {
        let m = self.caller_meta()?;
        let spec = &METHODS[method as usize];
        let resolved = m.method(&mut self.env, method);
        let id = self.result(resolved)?;
        let result = match (id, h) {
            (MethodId::Instance(id), Some(h)) => {
                let java = self
                    .refs
                    .get(h.0)
                    .and_then(Option::as_ref)
                    .ok_or(Failure::Bridge("Invalid caller method owner"))?;
                // SAFETY: fixed table descriptors/classes resolved before opt-in;
                // these private callers construct exactly the typed jvalue layout.
                unsafe {
                    self.env
                        .call_method_unchecked(java, *id, spec.4.clone(), args)
                }
            }
            (MethodId::Static(id), None) => {
                // SAFETY: fixed static method/class pair and the same typed layout.
                let resolved = m.class(&mut self.env, spec.0);
                let class = self.result(resolved)?;
                // SAFETY: method/class come from this descriptor table; args use the validated layout.
                unsafe {
                    self.env
                        .call_static_method_unchecked(class, *id, spec.4.clone(), args)
                }
            }
            _ => return Err(Failure::Bridge("Caller method kind")),
        };
        self.result(result)
    }
    fn caller_object_call(
        &mut self,
        h: Option<Handle>,
        method: M,
        args: &[jvalue],
    ) -> Result<Handle, Failure<'local>> {
        let o = self
            .caller_call(h, method, args)?
            .l()
            .map_err(|_| Failure::Bridge("Caller object result"))?;
        self.keep(o)
    }
    fn caller_end(
        &mut self,
        mark: usize,
        value: Option<Handle>,
    ) -> Result<Handle, Failure<'local>> {
        // Move the existing invocation-local reference across the Rust scope;
        // no NewLocalRef allocation or new Throwable point is introduced.
        let Some(value) = value else {
            Environment::release_since(self, mark)?;
            return Ok(Handle(0));
        };
        if value.0 < mark {
            Environment::release_since(self, mark)?;
            return Ok(value);
        }
        let java = self
            .refs
            .get_mut(value.0)
            .and_then(Option::take)
            .ok_or(Failure::Bridge("Invalid caller scope result"))?;
        let cell = self.cells[value.0].take();
        let kind = self.caller_hosts[value.0].take();
        Environment::release_since(self, mark)?;
        let h = self.keep(java)?;
        self.cells[h.0] = cell;
        self.caller_hosts[h.0] = kind;
        Ok(h)
    }
    fn caller_alloc(&mut self, c: C) -> Result<Handle, Failure<'local>> {
        let m = self.caller_meta()?;
        let init = if matches!(c, C::File) {
            M::FileInit
        } else {
            M::PendingInit
        };
        let resolved = m.method(&mut self.env, init);
        self.result(resolved)?;
        let resolved = m.class(&mut self.env, c);
        let class = self.result(resolved)?;
        let result = self.env.alloc_object(class);
        let o = self.result(result)?;
        self.keep(o)
    }
    /// JNI AllocObject + constructor preserves new-instance before argument
    /// evaluation, instead of moving an allocation after callback-capable reads.
    fn caller_init(
        &mut self,
        o: Handle,
        c: C,
        method: M,
        args: &[jvalue],
    ) -> Result<(), Failure<'local>> {
        let m = self.caller_meta()?;
        let resolved = m.method(&mut self.env, method);
        let method_id = self.result(resolved)?;
        let MethodId::Instance(id) = method_id else {
            return Err(Failure::Bridge("Caller constructor kind"));
        };
        let raw = self.env.get_native_interface();
        let object = self.caller_raw(o)?;
        let resolved = m.class(&mut self.env, c);
        let global = self.result(resolved)?;
        let class = <&JClass>::from(global.as_obj());
        // SAFETY: AllocObject produced this exact class earlier in the same local
        // scope. ID is its pinned <init>, with typed args, and no object escapes
        // before successful initialization. The raw JNI call is immediately
        // checked for a pending Java Throwable before further managed operations.
        unsafe {
            let call = (**raw)
                .CallNonvirtualVoidMethodA
                .ok_or(Failure::Bridge("JNI constructor unavailable"))?;
            call(raw, object, class.as_raw(), id.into_raw(), args.as_ptr());
        }
        let pending = self.env.exception_check();
        if self.result(pending)? {
            self.result::<()>(Err(jni::errors::Error::JavaException))
        } else {
            Ok(())
        }
    }
    fn record_is_typed(&mut self, o: Handle) -> Result<bool, Failure<'local>> {
        if o.0 == 0 {
            return Ok(false);
        }
        let m = self.caller_meta()?;
        let resolved = m.class(&mut self.env, C::Record);
        let class = self.result(resolved)?;
        let java = self.refs[o.0]
            .as_ref()
            .ok_or(Failure::Bridge("Invalid record"))?;
        let result = self.env.is_instance_of(java, class);
        self.result(result)
    }
    pub(super) fn dp_new_pending(
        &mut self,
        h: Handle,
        s: Handle,
        index: i32,
    ) -> Result<Handle, Failure<'local>> {
        let mark = self.used;
        let result = (|| {
            let pending = self.caller_alloc(C::Pending)?;
            let target = dp::reader_uri(self, h, index)?;
            let base = dp::reader_uri(self, h, -1)?;
            let old = dp::reader_index(self, h)?;
            let args = [
                jvalue {
                    l: self.caller_raw(s)?,
                },
                jvalue { i: index },
                jvalue {
                    l: self.caller_raw(target)?,
                },
                jvalue {
                    l: self.caller_raw(base)?,
                },
                jvalue { i: old },
            ];
            self.caller_init(pending, C::Pending, M::PendingInit, &args)?;
            Ok(pending)
        })();
        match result {
            Ok(p) => self.caller_end(mark, Some(p)),
            Err(e) => {
                self.caller_end(mark, None)?;
                Err(e)
            }
        }
    }
}
impl<'local> pages::Backend for Adapter<'local> {
    type Object = Handle;
    type Error = Failure<'local>;
    fn mark(&self) -> usize {
        self.used
    }
    fn end(&mut self, m: usize, v: Option<Handle>) -> Result<Handle, Self::Error> {
        self.caller_end(m, v)
    }
    fn release_local(&mut self, o: Handle) -> Result<(), Self::Error> {
        Environment::release(self, o)
    }
    fn entries(&mut self, f: Handle) -> Result<Handle, Self::Error> {
        self.caller_object(f, F::Entries)
    }
    fn size(&mut self, l: Handle) -> Result<i32, Self::Error> {
        let value = if l.0 == 0 {
            self.caller_call(
                None,
                M::NullSize,
                &[jvalue {
                    l: self.caller_raw(l)?,
                }],
            )?
        } else {
            self.caller_call(Some(l), M::Size, &[])?
        };
        value.i().map_err(|_| Failure::Bridge("Caller list size"))
    }
    fn get(&mut self, l: Handle, i: i32) -> Result<Handle, Self::Error> {
        if l.0 == 0 {
            self.caller_object_call(
                None,
                M::NullGet,
                &[
                    jvalue {
                        l: self.caller_raw(l)?,
                    },
                    jvalue { i },
                ],
            )
        } else {
            self.caller_object_call(Some(l), M::Get, &[jvalue { i }])
        }
    }
    fn alloc_file(&mut self) -> Result<Handle, Self::Error> {
        self.caller_alloc(C::File)
    }
    fn name_checked(&mut self, r: Handle) -> Result<Handle, Self::Error> {
        if self.record_is_typed(r)? {
            self.caller_object(r, F::Name)
        } else {
            self.caller_object_call(
                None,
                M::Name,
                &[jvalue {
                    l: self.caller_raw(r)?,
                }],
            )
        }
    }
    fn kind_checked(&mut self, r: Handle) -> Result<u16, Self::Error> {
        let value = if self.record_is_typed(r)? {
            self.caller_field(r, F::RecordKind)?
        } else {
            self.caller_call(
                None,
                M::Kind,
                &[jvalue {
                    l: self.caller_raw(r)?,
                }],
            )?
        };
        value.c().map_err(|_| Failure::Bridge("Caller record char"))
    }
    fn init_file(&mut self, file: Handle, parent: Handle, name: Handle) -> Result<(), Self::Error> {
        self.caller_init(
            file,
            C::File,
            M::FileInit,
            &[
                jvalue {
                    l: self.caller_raw(parent)?,
                },
                jvalue {
                    l: self.caller_raw(name)?,
                },
            ],
        )
    }
    fn uri_for_file(&mut self, f: Handle) -> Result<Handle, Self::Error> {
        self.caller_object_call(
            None,
            M::FromFile,
            &[jvalue {
                l: self.caller_raw(f)?,
            }],
        )
    }
    fn empty_uri(&mut self) -> Result<Handle, Self::Error> {
        let m = self.caller_meta()?;
        let resolved = m.empty(&mut self.env);
        let id = self.result(resolved)?;
        let resolved = m.class(&mut self.env, C::Uri);
        let class = self.result(resolved)?;
        let result =
            self.env
                .get_static_field_unchecked(class, id, JavaType::Object(String::new()));
        let o = self
            .result(result)?
            .l()
            .map_err(|_| Failure::Bridge("Uri.EMPTY descriptor"))?;
        self.keep(o)
    }
}
impl<'local> dp::Backend for Adapter<'local> {
    type Object = Handle;
    type Error = Failure<'local>;
    fn mark(&self) -> usize {
        self.used
    }
    fn is_null(&self, o: Handle) -> bool {
        o.0 == 0
    }
    fn end(&mut self, m: usize, v: Option<Handle>) -> Result<Handle, Self::Error> {
        self.caller_end(m, v)
    }
    fn release_local(&mut self, o: Handle) -> Result<(), Self::Error> {
        Environment::release(self, o)
    }
    fn folder(&mut self, h: Handle) -> Result<Handle, Self::Error> {
        self.caller_object(h, F::Folder)
    }
    fn current_uri(&mut self, h: Handle) -> Result<Handle, Self::Error> {
        self.caller_object(h, F::Uri)
    }
    fn current_kind(&mut self, h: Handle) -> Result<u16, Self::Error> {
        self.caller_field(h, F::Kind)?
            .c()
            .map_err(|_| Failure::Bridge("Caller kind char"))
    }
    fn count(&mut self, f: Handle) -> Result<i32, Self::Error> {
        pages::count(self, f)
    }
    fn index(&mut self, f: Handle) -> Result<i32, Self::Error> {
        self.caller_field(f, F::Index)?
            .i()
            .map_err(|_| Failure::Bridge("Caller index"))
    }
    fn uri(&mut self, f: Handle, i: i32) -> Result<Handle, Self::Error> {
        pages::uri(self, f, i)
    }
    fn kind(&mut self, f: Handle, i: i32) -> Result<u16, Self::Error> {
        pages::kind(self, f, i)
    }
    fn put_uri(&mut self, h: Handle, u: Handle) -> Result<(), Self::Error> {
        let m = self.caller_meta()?;
        let resolved = m.field(&mut self.env, F::Uri);
        let id = self.result(resolved)?;
        let host = self.refs[h.0]
            .as_ref()
            .ok_or(Failure::Bridge("Invalid selected host"))?;
        let uri = self.refs[u.0]
            .as_ref()
            .ok_or(Failure::Bridge("Invalid selected URI"))?;
        let result = self.env.set_field_unchecked(host, id, JValue::Object(uri));
        self.result(result)
    }
    fn put_kind(&mut self, h: Handle, k: u16) -> Result<(), Self::Error> {
        self.caller_put(h, F::Kind, JValue::Char(k as jchar))
    }
    fn put_index(&mut self, f: Handle, i: i32) -> Result<(), Self::Error> {
        self.caller_put(f, F::Index, JValue::Int(i))
    }
    fn request(&mut self, u: Handle, k: u16, r: i32, h: Handle) -> Result<Handle, Self::Error> {
        let m = self.caller_meta()?;
        let resolved = m.loader(&mut self.env);
        let id = self.result(resolved)?;
        let resolved = m.class(&mut self.env, C::App);
        let class = self.result(resolved)?;
        let result =
            self.env
                .get_static_field_unchecked(class, id, JavaType::Object(String::new()));
        let loader = self
            .result(result)?
            .l()
            .map_err(|_| Failure::Bridge("Caller loader field"))?;
        let loader = self.keep(loader)?;
        // Loader stays an opaque fallible boundary until its separately ported
        // cohort is available; no cache policy/decoder algorithm is duplicated.
        if loader.0 == 0 {
            self.caller_object_call(
                None,
                M::NullLoad,
                &[
                    jvalue {
                        l: self.caller_raw(loader)?,
                    },
                    jvalue {
                        l: self.caller_raw(u)?,
                    },
                    jvalue { c: k },
                    jvalue { i: r },
                    jvalue {
                        l: self.caller_raw(h)?,
                    },
                ],
            )
        } else {
            self.caller_object_call(
                Some(loader),
                M::Load,
                &[
                    jvalue {
                        l: self.caller_raw(u)?,
                    },
                    jvalue { c: k },
                    jvalue { i: r },
                    jvalue {
                        l: self.caller_raw(h)?,
                    },
                ],
            )
        }
    }
    fn old_frame(&mut self, h: Handle) -> Result<Handle, Self::Error> {
        self.caller_object(h, F::Old)
    }
    fn release_frame(&mut self, f: Handle) -> Result<(), Self::Error> {
        self.caller_call(Some(f), M::Release, &[])?;
        Ok(())
    }
    fn clear_frame(&mut self, h: Handle) -> Result<(), Self::Error> {
        self.caller_put(h, F::Old, JValue::Object(&JObject::null()))
    }
    fn display_checked(&mut self, h: Handle, f: Handle) -> Result<(), Self::Error> {
        self.caller_call(
            Some(h),
            M::Display,
            &[jvalue {
                l: self.caller_raw(f)?,
            }],
        )?;
        Ok(())
    }
}
/// Called by the eventual checked Android continuation after its Host exists.
/// Only dp class identity is prepared; every other class/ID is source-point lazy.
pub(super) fn prepare(env: &mut JNIEnv<'_>) -> jni::errors::Result<()> {
    if META.get().is_none() {
        let candidate = Meta::resolve(env)?;
        let _race = META.set(candidate);
    }
    Ok(())
}
#[cfg(feature = "reader-verification")]
mod verification {
    use super::*;
// Explicit prototype test preparation. ReaderCaller is not an App helper.
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_ReaderCaller_prepareCaller(
    mut env: JNIEnv<'_>,
    _: JClass<'_>,
) {
    let result = catch_unwind(AssertUnwindSafe(|| prepare(&mut env)));
    match result {
        Ok(Ok(())) => {}
        Ok(Err(_)) => {
            if matches!(env.exception_check(), Ok(false)) {
                let _ = env.throw_new(
                    "java/lang/UnsatisfiedLinkError",
                    "Caller metadata unavailable",
                );
            }
        }
        Err(p) => {
            std::mem::forget(p);
            if matches!(env.exception_check(), Ok(false)) {
                let _ = env.throw_new("java/lang/UnsatisfiedLinkError", "Caller metadata panic");
            }
        }
    }
}
// Typed test transports. They are prototype-only; the actual Reader transaction
// uses the same Rust cohort directly, without these Java/native round trips.
fn entry<'local, T: Default>(
    env: JNIEnv<'local>,
    host: JObject<'local>,
    other: JObject<'local>,
    handler: JObject<'local>,
    body: impl FnOnce(&mut Adapter<'local>, Handle, Handle, Handle) -> Result<T, Failure<'local>>,
) -> T {
    let Some(meta) = METADATA.get() else {
        return T::default();
    };
    let mut a = Adapter::new(env, meta);
    let result = catch_unwind(AssertUnwindSafe(|| {
        let h = a.keep(host)?;
        let f = a.keep(other)?;
        let q = a.keep(handler)?;
        if !a.dp_host(h)? {
            return Err(Failure::Bridge(
                "Caller test requires exact pinned dp class",
            ));
        }
        body(&mut a, h, f, q)
    }));
    match result {
        Ok(Ok(v)) => v,
        Ok(Err(e)) => {
            finish(&mut a.env, e);
            T::default()
        }
        Err(p) => {
            std::mem::forget(p);
            finish(&mut a.env, Failure::Bridge("Caller test panic"));
            T::default()
        }
    }
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_ReaderCaller_count<'local>(
    env: JNIEnv<'local>,
    _: JClass<'local>,
    host: JObject<'local>,
) -> jint {
    entry(env, host, JObject::null(), JObject::null(), |a, h, _, _| {
        dp::reader_count(a, h)
    })
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_ReaderCaller_index<'local>(
    env: JNIEnv<'local>,
    _: JClass<'local>,
    host: JObject<'local>,
) -> jint {
    entry(env, host, JObject::null(), JObject::null(), |a, h, _, _| {
        dp::reader_index(a, h)
    })
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_ReaderCaller_image<'local>(
    env: JNIEnv<'local>,
    _: JClass<'local>,
    host: JObject<'local>,
    index: jint,
) -> jboolean {
    entry(env, host, JObject::null(), JObject::null(), |a, h, _, _| {
        Ok(if dp::reader_image(a, h, index)? {
            JNI_TRUE
        } else {
            JNI_FALSE
        })
    })
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_ReaderCaller_uri<'local>(
    env: JNIEnv<'local>,
    _: JClass<'local>,
    host: JObject<'local>,
    index: jint,
) -> jobject {
    entry(env, host, JObject::null(), JObject::null(), |a, h, _, _| {
        let o = dp::reader_uri(a, h, index)?;
        a.caller_raw(o)
    })
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_ReaderCaller_load<'local>(
    env: JNIEnv<'local>,
    _: JClass<'local>,
    host: JObject<'local>,
    index: jint,
    handler: JObject<'local>,
) -> jobject {
    entry(env, host, JObject::null(), handler, |a, h, _, q| {
        let o = dp::reader_load(a, h, index, q)?;
        a.caller_raw(o)
    })
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_ReaderCaller_commit<'local>(
    env: JNIEnv<'local>,
    _: JClass<'local>,
    host: JObject<'local>,
    frame: JObject<'local>,
    index: jint,
) {
    entry(env, host, frame, JObject::null(), |a, h, f, _| {
        dp::reader_commit(a, h, f, index)
    })
}

}
