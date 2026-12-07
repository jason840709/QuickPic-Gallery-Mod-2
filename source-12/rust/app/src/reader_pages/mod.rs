//! Staged, real JNI whole-body writer adapter. Java ArrayList, Iterator, virtual
//! lookup/copy, File and child constructors remain real Java effects. Neither the
//! controlled host fixture nor its Android29 iterator is linked into this lib.
//! Page storage is still Java-authoritative. No snapshot/Vec/strong model globals.
#[path = "callbacks.rs"]
mod callbacks;
#[path = "record_control.rs"]
mod record_control;
#[path = "port.rs"]
mod writers;
use jni::{
    JNIEnv,
    objects::{
        GlobalRef, JClass, JFieldID, JMethodID, JObject, JStaticMethodID, JValue, JValueOwned,
    },
    signature::{Primitive, ReturnType, TypeSignature},
    sys::{jboolean, jchar, jint, jlong, jobject, jvalue},
};
use std::{
    panic::{AssertUnwindSafe, catch_unwind},
    sync::OnceLock,
};
type Result<T> = jni::errors::Result<T>;
type O = usize;
const OBJ: ReturnType = ReturnType::Object;
const INT: ReturnType = ReturnType::Primitive(Primitive::Int);
const BOOL: ReturnType = ReturnType::Primitive(Primitive::Boolean);
const VOID: ReturnType = ReturnType::Primitive(Primitive::Void);
#[derive(Clone, Copy)]
#[repr(usize)]
enum C {
    Folder,
    Record,
    List,
    File,
    Collection,
    Iterator,
    Text,
    Platform,
}
const CLASSES: [&str; 8] = [
    "com/alensw/a/e",
    "com/alensw/a/d",
    "java/util/ArrayList",
    "java/io/File",
    "java/util/Collection",
    "java/util/Iterator",
    "java/lang/String",
    "com/alensw/jni/PagesPlatform",
];
#[derive(Clone, Copy)]
#[repr(usize)]
enum Field {
    C,
    D,
    E,
    FolderF,
    G,
    Pages,
    Children,
    A,
    B,
    Kind,
    RowD,
    RowE,
    RowF,
}
const FIELDS: [(C, &str, &str, ReturnType); 13] = [
    (C::Folder, "c", "I", INT),
    (C::Folder, "d", "I", INT),
    (C::Folder, "e", "I", INT),
    (C::Folder, "f", "I", INT),
    (C::Folder, "g", "I", INT),
    (C::Folder, "i", "Ljava/util/ArrayList;", OBJ),
    (C::Folder, "h", "Ljava/util/ArrayList;", OBJ),
    (C::Record, "a", "Ljava/lang/String;", OBJ),
    (C::Record, "b", "Ljava/lang/String;", OBJ),
    (C::Record, "c", "C", ReturnType::Primitive(Primitive::Char)),
    (C::Record, "d", "I", INT),
    (C::Record, "e", "I", INT),
    (C::Record, "f", "J", ReturnType::Primitive(Primitive::Long)),
];
#[derive(Clone, Copy)]
#[repr(usize)]
enum M {
    Size,
    Get,
    Clear,
    Remove,
    Add,
    AddAll,
    ListInit,
    Copy,
    RecordInit,
    Selected,
    Lookup,
    RemoveRecord,
    Path,
    ChildInit,
    Iterator,
    HasNext,
    Next,
    TextEquals,
    TextHash,
    RecordType,
    FolderType,
    NullEffect,
    CastRecord,
    Append,
}
const METHODS: [(C, &str, &str, bool, ReturnType); 24] = [
    (C::List, "size", "()I", false, INT),
    (C::List, "get", "(I)Ljava/lang/Object;", false, OBJ),
    (C::List, "clear", "()V", false, VOID),
    (C::List, "remove", "(I)Ljava/lang/Object;", false, OBJ),
    (C::List, "add", "(ILjava/lang/Object;)V", false, VOID),
    (C::List, "addAll", "(Ljava/util/Collection;)Z", false, BOOL),
    (C::List, "<init>", "(Ljava/util/Collection;)V", false, VOID),
    (C::Record, "a", "(Lcom/alensw/a/d;)V", false, VOID),
    (
        C::Record,
        "<init>",
        "(Ljava/lang/String;Ljava/lang/String;CIIJ)V",
        false,
        VOID,
    ),
    (C::Folder, "e", "(I)Lcom/alensw/a/d;", false, OBJ),
    (C::Folder, "a", "(Lcom/alensw/a/d;)I", false, INT),
    (C::Folder, "d", "(Lcom/alensw/a/d;)Z", false, BOOL),
    (C::File, "getPath", "()Ljava/lang/String;", false, OBJ),
    (
        C::Folder,
        "<init>",
        "(Ljava/io/File;Ljava/lang/String;I)V",
        false,
        VOID,
    ),
    (
        C::Collection,
        "iterator",
        "()Ljava/util/Iterator;",
        false,
        OBJ,
    ),
    (C::Iterator, "hasNext", "()Z", false, BOOL),
    (C::Iterator, "next", "()Ljava/lang/Object;", false, OBJ),
    (C::Text, "equals", "(Ljava/lang/Object;)Z", false, BOOL),
    (C::Text, "hashCode", "()I", false, INT),
    (C::Platform, "recordType", "()Ljava/lang/Class;", true, OBJ),
    (C::Platform, "folderType", "()Ljava/lang/Class;", true, OBJ),
    (
        C::Platform,
        "nullEffect",
        "(I)Ljava/lang/Object;",
        true,
        OBJ,
    ),
    (
        C::Platform,
        "castRecord",
        "(Ljava/lang/Object;)Ljava/lang/Object;",
        true,
        OBJ,
    ),
    (C::List, "add", "(Ljava/lang/Object;)Z", false, BOOL),
];
#[derive(Clone, Copy)]
enum Method {
    Instance(JMethodID),
    Static(JStaticMethodID),
}
struct Meta {
    classes: [OnceLock<GlobalRef>; 8],
    fields: [OnceLock<JFieldID>; 13],
    methods: [OnceLock<Method>; 24],
}
static META: OnceLock<Meta> = OnceLock::new();
impl Meta {
    fn get() -> &'static Self {
        META.get_or_init(|| Self {
            classes: std::array::from_fn(|_| OnceLock::new()),
            fields: std::array::from_fn(|_| OnceLock::new()),
            methods: std::array::from_fn(|_| OnceLock::new()),
        })
    }
    fn class(&self, env: &mut JNIEnv<'_>, c: C) -> Result<&GlobalRef> {
        let cell = &self.classes[c as usize];
        if cell.get().is_none() {
            let local = if matches!(c, C::Record | C::Folder) {
                let method = if matches!(c, C::Record) {
                    M::RecordType
                } else {
                    M::FolderType
                };
                let Method::Static(id) = self.method(env, method)? else {
                    return Err(jni::errors::Error::NullPtr("class literal method"));
                };
                let platform = self.class(env, C::Platform)?;
                // SAFETY: fixed ()Class static method on cached PagesPlatform. Java class
                // literals resolve a type for instanceof/cast without premature <clinit>.
                unsafe { env.call_static_method_unchecked(platform, id, OBJ, &[])? }.l()?
            } else {
                env.find_class(CLASSES[c as usize])?.into()
            };
            let global = env.new_global_ref(&local)?;
            env.delete_local_ref(local)?;
            let _ = cell.set(global);
        }
        cell.get()
            .ok_or(jni::errors::Error::NullPtr("class publication"))
    }
    fn field(&self, env: &mut JNIEnv<'_>, f: Field) -> Result<JFieldID> {
        let cell = &self.fields[f as usize];
        if cell.get().is_none() {
            let (c, n, s, _) = &FIELDS[f as usize];
            let class = self.class(env, *c)?;
            let id = env.get_field_id(class, *n, *s)?;
            let _ = cell.set(id);
        }
        cell.get()
            .copied()
            .ok_or(jni::errors::Error::NullPtr("field publication"))
    }
    fn method(&self, env: &mut JNIEnv<'_>, m: M) -> Result<Method> {
        let cell = &self.methods[m as usize];
        if cell.get().is_none() {
            let (c, n, s, st, ret) = &METHODS[m as usize];
            if TypeSignature::from_str(s)?.ret != *ret {
                return Err(jni::errors::Error::NullPtr("method return descriptor"));
            }
            let class = self.class(env, *c)?;
            let id = if *st {
                Method::Static(env.get_static_method_id(class, *n, *s)?)
            } else {
                Method::Instance(env.get_method_id(class, *n, *s)?)
            };
            let _ = cell.set(id);
        }
        cell.get()
            .copied()
            .ok_or(jni::errors::Error::NullPtr("method publication"))
    }
}
struct Adapter<'a> {
    env: JNIEnv<'a>,
    refs: Vec<Option<JObject<'a>>>,
    borrowed: usize,
}
impl<'a> Adapter<'a> {
    fn new(env: JNIEnv<'a>, args: Vec<JObject<'a>>) -> Self {
        let mut refs = vec![Some(JObject::null())];
        refs.extend(args.into_iter().map(Some));
        let borrowed = refs.len();
        Self {
            env,
            refs,
            borrowed,
        }
    }
    fn keep(&mut self, o: JObject<'a>) -> O {
        if o.is_null() {
            return 0;
        }
        self.refs.push(Some(o));
        self.refs.len() - 1
    }
    fn raw(&self, h: O) -> Result<jobject> {
        self.refs
            .get(h)
            .and_then(Option::as_ref)
            .map(JObject::as_raw)
            .ok_or(jni::errors::Error::NullPtr("reference handle"))
    }
    fn object(&self, h: O) -> Result<&JObject<'a>> {
        self.refs
            .get(h)
            .and_then(Option::as_ref)
            .ok_or(jni::errors::Error::NullPtr("reference handle"))
    }
    fn release(&mut self, h: O) -> Result<()> {
        // JNI argument references are borrowed from the VM frame. Never delete
        // them manually, including duplicate arguments; only keep() owns refs.
        if h < self.borrowed {
            return Ok(());
        }
        if let Some(o) = self.refs.get_mut(h).and_then(Option::take) {
            self.env.delete_local_ref(o)?;
        }
        Ok(())
    }
    fn end(&mut self, mark: usize) -> Result<()> {
        for h in mark..self.refs.len() {
            self.release(h)?;
        }
        self.refs.truncate(mark);
        Ok(())
    }
    fn null_effect(&mut self, code: i32) -> Result<()> {
        self.call(None, M::NullEffect, &[jvalue { i: code }])?;
        Err(jni::errors::Error::NullPtr(
            "null Java effect unexpectedly returned",
        ))
    }
    fn field(&mut self, o: O, f: Field) -> Result<JValueOwned<'a>> {
        if self.object(o)?.is_null() {
            self.null_effect(0)?;
        }
        let id = Meta::get().field(&mut self.env, f)?;
        let java = self.refs[o]
            .as_ref()
            .ok_or(jni::errors::Error::NullPtr("field owner"))?;
        self.env
            .get_field_unchecked(java, id, FIELDS[f as usize].3.clone())
    }
    fn get_object(&mut self, o: O, f: Field) -> Result<O> {
        let java = self.field(o, f)?.l()?;
        Ok(self.keep(java))
    }
    fn put(&mut self, o: O, f: Field, v: JValue<'_, '_>) -> Result<()> {
        if self.object(o)?.is_null() {
            self.null_effect(0)?;
        }
        let id = Meta::get().field(&mut self.env, f)?;
        let java = self.refs[o]
            .as_ref()
            .ok_or(jni::errors::Error::NullPtr("field owner"))?;
        self.env.set_field_unchecked(java, id, v)
    }
    fn put_object(&mut self, o: O, f: Field, value: O) -> Result<()> {
        if self.object(o)?.is_null() {
            self.null_effect(0)?;
        }
        let id = Meta::get().field(&mut self.env, f)?;
        let owner = self.refs[o]
            .as_ref()
            .ok_or(jni::errors::Error::NullPtr("field owner"))?;
        let value = self.refs[value]
            .as_ref()
            .ok_or(jni::errors::Error::NullPtr("field value"))?;
        self.env
            .set_field_unchecked(owner, id, JValue::Object(value))
    }
    fn call(&mut self, o: Option<O>, m: M, args: &[jvalue]) -> Result<JValueOwned<'a>> {
        if let Some(h) = o
            && self.object(h)?.is_null()
        {
            let code = match m {
                M::TextEquals => 2,
                M::TextHash => 3,
                M::Iterator => 4,
                M::HasNext => 5,
                M::Next => 6,
                _ => 1,
            };
            self.null_effect(code)?;
        }
        let id = Meta::get().method(&mut self.env, m)?;
        let (c, _, _, _, ret) = &METHODS[m as usize];
        match (id, o) {
            (Method::Instance(id), Some(o)) => {
                let java = self.refs[o]
                    .as_ref()
                    .ok_or(jni::errors::Error::NullPtr("method owner"))?;
                // SAFETY: fixed typed descriptor table, correct object hierarchy established
                // by the patched method signatures; JVM virtual dispatch stays intact.
                unsafe { self.env.call_method_unchecked(java, id, ret.clone(), args) }
            }
            (Method::Static(id), None) => {
                let class = Meta::get().class(&mut self.env, *c)?;
                // SAFETY: fixed static class/ID and typed jvalue arguments.
                unsafe {
                    self.env
                        .call_static_method_unchecked(class, id, ret.clone(), args)
                }
            }
            _ => Err(jni::errors::Error::NullPtr("method kind mismatch")),
        }
    }
    fn object_call(&mut self, o: Option<O>, m: M, args: &[jvalue]) -> Result<O> {
        let java = self.call(o, m, args)?.l()?;
        Ok(self.keep(java))
    }
    fn alloc(&mut self, c: C, ctor: M) -> Result<O> {
        Meta::get().method(&mut self.env, ctor)?;
        let class = Meta::get().class(&mut self.env, c)?;
        let o = self.env.alloc_object(class)?;
        Ok(self.keep(o))
    }
    fn init(&mut self, o: O, c: C, m: M, args: &[jvalue]) -> Result<()> {
        let Method::Instance(id) = Meta::get().method(&mut self.env, m)? else {
            return Err(jni::errors::Error::NullPtr("constructor ID"));
        };
        let class = <&JClass>::from(Meta::get().class(&mut self.env, c)?.as_obj());
        let object = self.raw(o)?;
        let raw = self.env.get_native_interface();
        // SAFETY: earlier AllocObject of this exact class; pinned <init> signature,
        // arguments in source order; no escape before initialization. Nonvirtual
        // constructor call is checked immediately for the original Java Throwable.
        unsafe {
            let call = (**raw)
                .CallNonvirtualVoidMethodA
                .ok_or(jni::errors::Error::NullPtr("JNI nonvirtual constructor"))?;
            call(raw, object, class.as_raw(), id.into_raw(), args.as_ptr());
        }
        if self.env.exception_check()? {
            Err(jni::errors::Error::JavaException)
        } else {
            Ok(())
        }
    }
    fn is_record(&mut self, o: O) -> Result<bool> {
        if self.object(o)?.is_null() {
            return Ok(false);
        }
        let class = Meta::get().class(&mut self.env, C::Record)?;
        let java = self.refs[o]
            .as_ref()
            .ok_or(jni::errors::Error::NullPtr("instance owner"))?;
        self.env.is_instance_of(java, class)
    }
    fn checked_record(&mut self, o: O) -> Result<O> {
        if o == 0 || self.is_record(o)? {
            return Ok(o);
        }
        self.object_call(None, M::CastRecord, &[jvalue { l: self.raw(o)? }])
    }
    fn folder_field(n: writers::FolderNumber) -> Field {
        match n {
            writers::FolderNumber::C => Field::C,
            writers::FolderNumber::D => Field::D,
            writers::FolderNumber::E => Field::E,
            writers::FolderNumber::F => Field::FolderF,
            writers::FolderNumber::G => Field::G,
        }
    }
    fn text_field(n: writers::RecordText) -> Field {
        match n {
            writers::RecordText::Parent => Field::A,
            writers::RecordText::Name => Field::B,
        }
    }
    fn number_field(n: writers::RecordNumber) -> Field {
        match n {
            writers::RecordNumber::D => Field::RowD,
            writers::RecordNumber::E => Field::RowE,
        }
    }
}
impl writers::Environment for Adapter<'_> {
    type O = O;
    type Error = jni::errors::Error;
    fn mark(&self) -> usize {
        self.refs.len()
    }
    fn end(&mut self, m: usize) -> Result<()> {
        self.end(m)
    }
    fn release(&mut self, o: O) -> Result<()> {
        self.release(o)
    }
    fn null(&self) -> O {
        0
    }
    fn is_null(&self, o: O) -> bool {
        o == 0 || self.refs[o].as_ref().is_some_and(|object| object.is_null())
    }
    fn folder_number(&mut self, o: O, n: writers::FolderNumber) -> Result<i32> {
        self.field(o, Self::folder_field(n))?.i()
    }
    fn put_folder_number(&mut self, o: O, n: writers::FolderNumber, v: i32) -> Result<()> {
        self.put(o, Self::folder_field(n), JValue::Int(v))
    }
    fn pages(&mut self, o: O) -> Result<O> {
        self.get_object(o, Field::Pages)
    }
    fn children(&mut self, o: O) -> Result<O> {
        self.get_object(o, Field::Children)
    }
    fn put_children(&mut self, o: O, h: O) -> Result<()> {
        self.put_object(o, Field::Children, h)
    }
    fn size(&mut self, l: O) -> Result<i32> {
        self.call(Some(l), M::Size, &[])?.i()
    }
    fn clear(&mut self, l: O) -> Result<()> {
        self.call(Some(l), M::Clear, &[])?;
        Ok(())
    }
    fn remove(&mut self, l: O, i: i32) -> Result<()> {
        let row = self.object_call(Some(l), M::Remove, &[jvalue { i }])?;
        self.release(row)
    }
    fn add(&mut self, l: O, i: i32, r: O) -> Result<()> {
        self.call(Some(l), M::Add, &[jvalue { i }, jvalue { l: self.raw(r)? }])?;
        Ok(())
    }
    fn add_all(&mut self, l: O, s: O) -> Result<()> {
        self.call(Some(l), M::AddAll, &[jvalue { l: self.raw(s)? }])?;
        Ok(())
    }
    fn alloc_children(&mut self) -> Result<O> {
        self.alloc(C::List, M::ListInit)
    }
    fn init_children(&mut self, d: O, s: O) -> Result<()> {
        self.init(d, C::List, M::ListInit, &[jvalue { l: self.raw(s)? }])
    }
    fn selected_record(&mut self, f: O, i: i32) -> Result<O> {
        self.object_call(Some(f), M::Selected, &[jvalue { i }])
    }
    fn record_at_checked(&mut self, l: O, i: i32) -> Result<O> {
        let o = self.object_call(Some(l), M::Get, &[jvalue { i }])?;
        self.checked_record(o)
    }
    fn lookup(&mut self, f: O, r: O) -> Result<i32> {
        self.call(Some(f), M::Lookup, &[jvalue { l: self.raw(r)? }])?
            .i()
    }
    fn copy_record_virtual(&mut self, d: O, s: O) -> Result<()> {
        self.call(Some(d), M::Copy, &[jvalue { l: self.raw(s)? }])?;
        Ok(())
    }
    fn record_text(&mut self, o: O, n: writers::RecordText) -> Result<O> {
        self.get_object(o, Self::text_field(n))
    }
    fn put_record_text(&mut self, o: O, n: writers::RecordText, v: O) -> Result<()> {
        self.put_object(o, Self::text_field(n), v)
    }
    fn record_kind(&mut self, o: O) -> Result<u16> {
        self.field(o, Field::Kind)?.c()
    }
    fn put_record_kind(&mut self, o: O, v: u16) -> Result<()> {
        self.put(o, Field::Kind, JValue::Char(v))
    }
    fn record_number(&mut self, o: O, n: writers::RecordNumber) -> Result<i32> {
        self.field(o, Self::number_field(n))?.i()
    }
    fn put_record_number(&mut self, o: O, n: writers::RecordNumber, v: i32) -> Result<()> {
        self.put(o, Self::number_field(n), JValue::Int(v))
    }
    fn put_record_f(&mut self, o: O, v: i64) -> Result<()> {
        self.put(o, Field::RowF, JValue::Long(v))
    }
}
impl callbacks::Environment for Adapter<'_> {
    type O = O;
    type Error = jni::errors::Error;
    fn mark(&self) -> usize {
        self.refs.len()
    }
    fn end(&mut self, m: usize) -> Result<()> {
        self.end(m)
    }
    fn release(&mut self, o: O) -> Result<()> {
        self.release(o)
    }
    fn is_null(&self, o: O) -> bool {
        o == 0 || self.refs[o].as_ref().is_some_and(|object| object.is_null())
    }
    fn pages(&mut self, o: O) -> Result<O> {
        self.get_object(o, Field::Pages)
    }
    fn children(&mut self, o: O) -> Result<O> {
        self.get_object(o, Field::Children)
    }
    fn file_path(&mut self, o: O) -> Result<O> {
        self.object_call(Some(o), M::Path, &[])
    }
    fn alloc_record(&mut self) -> Result<O> {
        self.alloc(C::Record, M::RecordInit)
    }
    fn init_record(&mut self, o: O, a: callbacks::RecordArgs<O>) -> Result<()> {
        self.init(
            o,
            C::Record,
            M::RecordInit,
            &[
                jvalue {
                    l: self.raw(a.parent)?,
                },
                jvalue {
                    l: self.raw(a.name)?,
                },
                jvalue { c: a.kind },
                jvalue { i: a.value_d },
                jvalue { i: a.value_e },
                jvalue { j: a.value_f },
            ],
        )
    }
    fn alloc_child(&mut self) -> Result<O> {
        self.alloc(C::Folder, M::ChildInit)
    }
    fn init_child(&mut self, o: O, p: O, n: O, t: i32) -> Result<()> {
        self.init(
            o,
            C::Folder,
            M::ChildInit,
            &[
                jvalue { l: self.raw(p)? },
                jvalue { l: self.raw(n)? },
                jvalue { i: t },
            ],
        )
    }
    fn append(&mut self, l: O, o: O) -> Result<()> {
        self.call(Some(l), M::Append, &[jvalue { l: self.raw(o)? }])?;
        Ok(())
    }
    fn iterator(&mut self, c: O) -> Result<O> {
        self.object_call(Some(c), M::Iterator, &[])
    }
    fn has_next(&mut self, i: O) -> Result<bool> {
        self.call(Some(i), M::HasNext, &[])?.z()
    }
    fn next(&mut self, i: O) -> Result<O> {
        self.object_call(Some(i), M::Next, &[])
    }
    fn is_record(&mut self, o: O) -> Result<bool> {
        self.is_record(o)
    }
    fn remove_record_virtual(&mut self, f: O, r: O) -> Result<()> {
        self.call(Some(f), M::RemoveRecord, &[jvalue { l: self.raw(r)? }])?;
        Ok(())
    }
}
impl record_control::Environment for Adapter<'_> {
    type O = O;
    type Error = jni::errors::Error;
    fn mark(&self) -> usize {
        self.refs.len()
    }
    fn end(&mut self, m: usize) -> Result<()> {
        self.end(m)
    }
    fn release(&mut self, o: O) -> Result<()> {
        self.release(o)
    }
    fn same_object(&mut self, a: O, b: O) -> Result<bool> {
        let a = self.refs[a]
            .as_ref()
            .ok_or(jni::errors::Error::NullPtr("same left"))?;
        let b = self.refs[b]
            .as_ref()
            .ok_or(jni::errors::Error::NullPtr("same right"))?;
        self.env.is_same_object(a, b)
    }
    fn is_record(&mut self, o: O) -> Result<bool> {
        self.is_record(o)
    }
    fn number(&mut self, o: O, n: writers::RecordNumber) -> Result<i32> {
        self.field(o, Self::number_field(n))?.i()
    }
    fn text(&mut self, o: O, n: writers::RecordText) -> Result<O> {
        self.get_object(o, Self::text_field(n))
    }
    fn text_equals(&mut self, a: O, b: O) -> Result<bool> {
        self.call(Some(a), M::TextEquals, &[jvalue { l: self.raw(b)? }])?
            .z()
    }
    fn text_hash(&mut self, o: O) -> Result<i32> {
        self.call(Some(o), M::TextHash, &[])?.i()
    }
}
fn entry<'a, T: Default>(
    env: JNIEnv<'a>,
    args: Vec<JObject<'a>>,
    f: impl FnOnce(&mut Adapter<'a>) -> Result<T>,
) -> T {
    let mut b = Adapter::new(env, args);
    let result = catch_unwind(AssertUnwindSafe(|| f(&mut b)));
    let cleanup = b.end(b.borrowed);
    match result {
        Ok(Ok(value)) if cleanup.is_ok() => value,
        other => {
            if !b.env.exception_check().unwrap_or(true) {
                let message = match other {
                    Ok(Err(error)) => error.to_string(),
                    Ok(Ok(_)) => "Native pages reference cleanup failed".into(),
                    Err(_) => "Native pages internal panic".into(),
                };
                let _ = b.env.throw_new("java/lang/IllegalStateException", message);
            }
            T::default()
        }
    }
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPages_recordInit<'a>(
    env: JNIEnv<'a>,
    _: JClass<'a>,
    row: JObject<'a>,
    parent: JObject<'a>,
    name: JObject<'a>,
    kind: jchar,
    d: jint,
    e: jint,
    f: jlong,
) {
    entry(env, vec![row, parent, name], |b| {
        writers::init_record(
            b,
            1,
            writers::RecordInit {
                parent: 2,
                name: 3,
                kind,
                value_d: d,
                value_e: e,
                value_f: f,
            },
        )
    });
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPages_recordCopy<'a>(
    env: JNIEnv<'a>,
    _: JClass<'a>,
    row: JObject<'a>,
    source: JObject<'a>,
) {
    entry(env, vec![row, source], |b| writers::copy_record(b, 1, 2));
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPages_recordEquals<'a>(
    env: JNIEnv<'a>,
    _: JClass<'a>,
    row: JObject<'a>,
    other: JObject<'a>,
) -> jboolean {
    entry(env, vec![row, other], |b| {
        record_control::equals(b, 1, 2).map(u8::from)
    })
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPages_recordHash<'a>(
    env: JNIEnv<'a>,
    _: JClass<'a>,
    row: JObject<'a>,
) -> jint {
    entry(env, vec![row], |b| record_control::hash_code(b, 1))
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPages_removeIndex<'a>(
    env: JNIEnv<'a>,
    _: JClass<'a>,
    folder: JObject<'a>,
    index: jint,
) -> jboolean {
    entry(env, vec![folder], |b| {
        writers::remove_index(b, 1, index).map(u8::from)
    })
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPages_removeRecord<'a>(
    env: JNIEnv<'a>,
    _: JClass<'a>,
    folder: JObject<'a>,
    row: JObject<'a>,
) -> jboolean {
    entry(env, vec![folder, row], |b| {
        writers::remove_record(b, 1, 2).map(u8::from)
    })
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPages_insert<'a>(
    env: JNIEnv<'a>,
    _: JClass<'a>,
    folder: JObject<'a>,
    row: JObject<'a>,
) -> jint {
    entry(env, vec![folder, row], |b| {
        writers::insert_or_update(b, 1, 2)
    })
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPages_clear<'a>(
    env: JNIEnv<'a>,
    _: JClass<'a>,
    folder: JObject<'a>,
) {
    entry(env, vec![folder], |b| writers::clear_folder(b, 1));
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPages_merge<'a>(
    env: JNIEnv<'a>,
    _: JClass<'a>,
    folder: JObject<'a>,
    source: JObject<'a>,
    replace: jboolean,
) {
    entry(env, vec![folder, source], |b| {
        writers::merge_folder(b, 1, 2, replace != 0)
    });
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPages_callback<'a>(
    env: JNIEnv<'a>,
    _: JClass<'a>,
    folder: JObject<'a>,
    kind: jchar,
    d: jint,
    f: jlong,
    name: JObject<'a>,
) {
    entry(env, vec![folder, name], |b| {
        callbacks::add_entry(b, 1, kind, d, f, 2)
    });
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPages_removeCollection<'a>(
    env: JNIEnv<'a>,
    _: JClass<'a>,
    folder: JObject<'a>,
    collection: JObject<'a>,
) {
    entry(env, vec![folder, collection], |b| {
        callbacks::remove_collection(b, 1, 2)
    });
}

/// Pure ABI handshake: no JNI call, class lookup, metadata lock, field or model.
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustPages_protocol(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
) -> jint {
    0x50574731
}
