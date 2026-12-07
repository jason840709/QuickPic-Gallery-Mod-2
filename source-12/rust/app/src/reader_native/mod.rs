//! Reader transactions with native scalar/identity cells and original Java GC
//! anchors. Owner object globals are weak; cached class globals keep IDs valid.
//! Host/Activity/URI/Frame have no strong native global object references.
mod caller;
pub mod dp;
mod owners;
pub mod pages;
use owners::{Kind, Owner};
use std::sync::Arc;
#[path = "../../../units/reader/src/production.rs"]
mod core;
use core::{Environment, ExceptionKind, Flag, Generation, HostFlag, Number, ObjectField};
use jni::JNIEnv;
use jni::objects::{
    GlobalRef, JClass, JFieldID, JMethodID, JObject, JStaticFieldID, JStaticMethodID, JThrowable,
    JValue, JValueOwned,
};
use jni::signature::{JavaType, Primitive, ReturnType, TypeSignature};
use jni::sys::{JNI_FALSE, JNI_TRUE, jboolean, jint, jvalue};
use std::panic::{AssertUnwindSafe, catch_unwind};
use std::str::FromStr;
use std::sync::OnceLock;

#[derive(Clone, Copy)]
#[repr(usize)]
enum Class {
    Reader,
    State,
    Pending,
    Watch,
    Host,
    Frame,
    Handler,
    Map,
    Weak,
    Rust,
    Runtime,
    Exception,
    Future,
    System,
}
const CLASSES: [&str; 14] = [
    "com/alensw/jni/ReaderMode",
    "com/alensw/jni/ReaderMode$State",
    "com/alensw/jni/ReaderMode$Pending",
    "com/alensw/jni/ReaderMode$1",
    "com/alensw/jni/ReaderMode$Host",
    "com/alensw/jni/ReaderMode$Frame",
    "android/os/Handler",
    "java/util/WeakHashMap",
    "java/lang/ref/WeakReference",
    "com/alensw/jni/RustReader",
    "java/lang/RuntimeException",
    "java/lang/Exception",
    "java/util/concurrent/Future",
    "java/lang/System",
];
#[derive(Clone, Copy)]
#[repr(usize)]
enum Method {
    State,
    Ready,
    Same,
    Failure,
    NewPending,
    NewHandler,
    MapRemove,
    WeakGet,
    Image,
    Slideshow,
    SlideReady,
    Index,
    Count,
    Uri,
    Context,
    FrameReady,
    FrameUri,
    CancelLegacy,
    Load,
    CancelEffects,
    RemoveCallbacks,
    Post,
    PostDelayed,
    PendingDone,
    WatchDone,
    Get,
    Commit,
    NewWatch,
    Stop,
    IdentityHash,
}
const VOID: ReturnType = ReturnType::Primitive(Primitive::Void);
const BOOL: ReturnType = ReturnType::Primitive(Primitive::Boolean);
const INT: ReturnType = ReturnType::Primitive(Primitive::Int);
const LONG: ReturnType = ReturnType::Primitive(Primitive::Long);
const OBJECT: ReturnType = ReturnType::Object;
// Class / name / descriptor / static / return / argument count. Enum order is
// fixed by this typed table; metadata is fully resolved before publication.
const METHODS: [(Class, &str, &str, bool, ReturnType, usize); 30] = [
    (
        Class::Reader,
        "state",
        "(Lcom/alensw/jni/ReaderMode$Host;)Lcom/alensw/jni/ReaderMode$State;",
        true,
        OBJECT,
        1,
    ),
    (
        Class::Reader,
        "ready",
        "(Lcom/alensw/jni/ReaderMode$Host;)Z",
        true,
        BOOL,
        1,
    ),
    (
        Class::Reader,
        "same",
        "(Landroid/net/Uri;Landroid/net/Uri;)Z",
        true,
        BOOL,
        2,
    ),
    (
        Class::Reader,
        "showFailure",
        "(Landroid/content/Context;)V",
        true,
        VOID,
        1,
    ),
    (
        Class::Reader,
        "rustNewPending",
        "(Lcom/alensw/jni/ReaderMode$Host;Lcom/alensw/jni/ReaderMode$State;I)Lcom/alensw/jni/ReaderMode$Pending;",
        true,
        OBJECT,
        3,
    ),
    (
        Class::Rust,
        "newHandler",
        "()Landroid/os/Handler;",
        true,
        OBJECT,
        0,
    ),
    (
        Class::Map,
        "remove",
        "(Ljava/lang/Object;)Ljava/lang/Object;",
        false,
        OBJECT,
        1,
    ),
    (Class::Weak, "get", "()Ljava/lang/Object;", false, OBJECT, 0),
    (Class::Host, "readerImage", "(I)Z", false, BOOL, 1),
    (Class::Host, "readerSlideshow", "()Z", false, BOOL, 0),
    (Class::Host, "readerSlideReady", "()Z", false, BOOL, 0),
    (Class::Host, "readerIndex", "()I", false, INT, 0),
    (Class::Host, "readerCount", "()I", false, INT, 0),
    (
        Class::Host,
        "readerUri",
        "(I)Landroid/net/Uri;",
        false,
        OBJECT,
        1,
    ),
    (
        Class::Host,
        "readerContext",
        "()Landroid/content/Context;",
        false,
        OBJECT,
        0,
    ),
    (Class::Frame, "readerReady", "()Z", false, BOOL, 0),
    (
        Class::Frame,
        "readerUri",
        "()Landroid/net/Uri;",
        false,
        OBJECT,
        0,
    ),
    (Class::Host, "readerCancelLegacy", "()V", false, VOID, 0),
    (
        Class::Host,
        "readerLoad",
        "(ILandroid/os/Handler;)Ljava/util/concurrent/Future;",
        false,
        OBJECT,
        2,
    ),
    (Class::Pending, "rustCancelEffects", "()V", false, VOID, 0),
    (
        Class::Handler,
        "removeCallbacks",
        "(Ljava/lang/Runnable;)V",
        false,
        VOID,
        1,
    ),
    (
        Class::Handler,
        "post",
        "(Ljava/lang/Runnable;)Z",
        false,
        BOOL,
        1,
    ),
    (
        Class::Handler,
        "postDelayed",
        "(Ljava/lang/Runnable;J)Z",
        false,
        BOOL,
        2,
    ),
    (Class::Pending, "rustDone", "()Z", false, BOOL, 0),
    (Class::Watch, "rustDone", "()Z", false, BOOL, 0),
    (
        Class::Pending,
        "rustGet",
        "()Ljava/lang/Object;",
        false,
        OBJECT,
        0,
    ),
    (
        Class::Host,
        "readerCommit",
        "(Ljava/lang/Object;I)V",
        false,
        VOID,
        2,
    ),
    (
        Class::Watch,
        "<init>",
        "(Lcom/alensw/jni/ReaderMode$State;JLjava/util/concurrent/Future;Landroid/os/Handler;)V",
        false,
        VOID,
        4,
    ),
    (Class::Host, "readerStopSlideshow", "()V", false, VOID, 0),
    (
        Class::System,
        "identityHashCode",
        "(Ljava/lang/Object;)I",
        true,
        INT,
        1,
    ),
];
#[derive(Clone, Copy)]
#[repr(usize)]
enum Field {
    Visible,
    Pending,
    PendingState,
    Target,
    BaseUri,
    Future,
    Handler,
    WatchState,
    WatchHandler,
    Committing,
    PendingCompletion,
    WatchCompletion,
    Index,
    BaseIndex,
    Generation,
    WatchGeneration,
    WeakHost,
    StateToken,
    PendingToken,
    WatchToken,
}
const FIELDS: [(Class, &str, &str, ReturnType); 20] = [
    (Class::State, "visible", "Landroid/net/Uri;", OBJECT),
    (
        Class::State,
        "pending",
        "Lcom/alensw/jni/ReaderMode$Pending;",
        OBJECT,
    ),
    (
        Class::Pending,
        "state",
        "Lcom/alensw/jni/ReaderMode$State;",
        OBJECT,
    ),
    (Class::Pending, "target", "Landroid/net/Uri;", OBJECT),
    (Class::Pending, "baseUri", "Landroid/net/Uri;", OBJECT),
    (
        Class::Pending,
        "future",
        "Ljava/util/concurrent/Future;",
        OBJECT,
    ),
    (Class::Pending, "handler", "Landroid/os/Handler;", OBJECT),
    (
        Class::Watch,
        "val$value",
        "Lcom/alensw/jni/ReaderMode$State;",
        OBJECT,
    ),
    (Class::Watch, "val$handler", "Landroid/os/Handler;", OBJECT),
    (Class::State, "committing", "Z", BOOL),
    (Class::Pending, "completionSeen", "Z", BOOL),
    (Class::Watch, "completionSeen", "Z", BOOL),
    (Class::Pending, "index", "I", INT),
    (Class::Pending, "baseIndex", "I", INT),
    (Class::State, "slideGeneration", "J", LONG),
    (Class::Watch, "val$generation", "J", LONG),
    (
        Class::State,
        "host",
        "Ljava/lang/ref/WeakReference;",
        OBJECT,
    ),
    (Class::State, "rustOwnerToken", "J", LONG),
    (Class::Pending, "rustOwnerToken", "J", LONG),
    (Class::Watch, "rustOwnerToken", "J", LONG),
];
enum MethodId {
    Instance(JMethodID),
    Static(JStaticMethodID),
}
#[derive(Clone, Copy)]
enum ArgKind {
    Object,
    Int,
    Long,
}
struct MethodSpec {
    id: MethodId,
    owner: Class,
    returns: ReturnType,
    args: usize,
    kinds: [ArgKind; 4],
}
struct FieldSpec {
    id: JFieldID,
    returns: ReturnType,
}
struct Metadata {
    classes: Vec<GlobalRef>,
    methods: Vec<MethodSpec>,
    fields: Vec<FieldSpec>,
    states: JStaticFieldID,
}
static METADATA: OnceLock<Metadata> = OnceLock::new();
impl Metadata {
    fn resolve(env: &mut JNIEnv<'_>) -> jni::errors::Result<Self> {
        let mut classes = Vec::with_capacity(CLASSES.len());
        for name in CLASSES {
            let class = env.find_class(name)?;
            classes.push(env.new_global_ref(&class)?);
            env.delete_local_ref(class)?;
        }
        let mut methods = Vec::with_capacity(METHODS.len());
        for (owner, name, sig, static_, returns, args) in METHODS {
            let parsed = TypeSignature::from_str(sig)?;
            if parsed.ret != returns || parsed.args.len() != args || args > 4 {
                return Err(jni::errors::Error::WrongJValueType(
                    "Reader method layout",
                    "cached descriptor",
                ));
            }
            let mut kinds = [ArgKind::Object; 4];
            for (index, kind) in parsed.args.iter().enumerate() {
                kinds[index] = match kind {
                    JavaType::Object(_) | JavaType::Array(_) => ArgKind::Object,
                    JavaType::Primitive(Primitive::Int) => ArgKind::Int,
                    JavaType::Primitive(Primitive::Long) => ArgKind::Long,
                    _ => {
                        return Err(jni::errors::Error::WrongJValueType(
                            "Reader argument layout",
                            "cached descriptor",
                        ));
                    }
                };
            }
            let class = &classes[owner as usize];
            let id = if static_ {
                MethodId::Static(env.get_static_method_id(class, name, sig)?)
            } else {
                MethodId::Instance(env.get_method_id(class, name, sig)?)
            };
            methods.push(MethodSpec {
                id,
                owner,
                returns,
                args,
                kinds,
            });
        }
        let mut fields = Vec::with_capacity(FIELDS.len());
        for (owner, name, sig, returns) in FIELDS {
            if ReturnType::from_str(sig)? != returns {
                return Err(jni::errors::Error::WrongJValueType(
                    "Reader field layout",
                    "cached descriptor",
                ));
            }
            fields.push(FieldSpec {
                id: env.get_field_id(&classes[owner as usize], name, sig)?,
                returns,
            });
        }
        let states = env.get_static_field_id(
            &classes[Class::Reader as usize],
            "STATES",
            "Ljava/util/WeakHashMap;",
        )?;
        Ok(Self {
            classes,
            methods,
            fields,
            states,
        })
    }
    fn owner(&self, env: &JNIEnv<'_>, class: &JClass<'_>) -> jni::errors::Result<bool> {
        env.is_same_object(class, self.classes[Class::Rust as usize].as_obj())
    }
}
const LOCAL_SLOTS: usize = 128;
#[derive(Clone, Copy)]
struct Handle(usize);
enum Failure<'local> {
    Java(JThrowable<'local>),
    Bridge(&'static str),
}
#[derive(Clone, Copy)]
enum Arg {
    Object(Handle),
    Int(i32),
    Long(i64),
}
struct Adapter<'local> {
    env: JNIEnv<'local>,
    meta: &'static Metadata,
    refs: [Option<JObject<'local>>; LOCAL_SLOTS],
    used: usize,
    cells: [Option<Arc<Owner>>; LOCAL_SLOTS],
    caller_hosts: [Option<bool>; LOCAL_SLOTS],
}
impl<'local> Adapter<'local> {
    fn new(env: JNIEnv<'local>, meta: &'static Metadata) -> Self {
        let mut refs = std::array::from_fn(|_| None);
        refs[0] = Some(JObject::null());
        Self {
            env,
            meta,
            refs,
            used: 1,
            cells: std::array::from_fn(|_| None),
            caller_hosts: [None; LOCAL_SLOTS],
        }
    }
    fn native_owner(&mut self, object: Handle, kind: Kind) -> Result<Arc<Owner>, Failure<'local>> {
        if let Some(owner) = self.cells.get(object.0).and_then(Option::as_ref) {
            if owner.kind != kind {
                return Err(Failure::Bridge("Native owner kind mismatch"));
            }
            return Ok(owner.clone());
        }
        let token_field = match kind {
            Kind::State => Field::StateToken,
            Kind::Pending => Field::PendingToken,
            Kind::Watch => Field::WatchToken,
        };
        let token = self
            .field(object, token_field)?
            .j()
            .map_err(|_| Failure::Bridge("Owner token descriptor"))? as u64;
        if token != 0 {
            let owner = owners::get(token).ok_or(Failure::Bridge("Expired native owner token"))?;
            if owner.kind != kind {
                return Err(Failure::Bridge("Native owner token kind mismatch"));
            }
            self.cells[object.0] = Some(owner.clone());
            return Ok(owner);
        }
        // Seed only original scalar fields, before canonical publication. State
        // may refer to Pending; Pending/Watch State references stay in Java and
        // are read by the core at their original access points, avoiding a cycle.
        let mut initial = owners::Data::default();
        match kind {
            Kind::State => {
                initial.committing = self
                    .field(object, Field::Committing)?
                    .z()
                    .map_err(|_| Failure::Bridge("Owner committing descriptor"))?;
                initial.generation = self
                    .field(object, Field::Generation)?
                    .j()
                    .map_err(|_| Failure::Bridge("Owner generation descriptor"))?;
                let pending = self
                    .field(object, Field::Pending)?
                    .l()
                    .map_err(|_| Failure::Bridge("Owner pending descriptor"))?;
                if !pending.is_null() {
                    let h = self.keep(pending)?;
                    initial.pending = self.native_owner(h, Kind::Pending)?.id;
                }
            }
            Kind::Pending => {
                initial.index = self
                    .field(object, Field::Index)?
                    .i()
                    .map_err(|_| Failure::Bridge("Owner index descriptor"))?;
                initial.base_index = self
                    .field(object, Field::BaseIndex)?
                    .i()
                    .map_err(|_| Failure::Bridge("Owner base descriptor"))?;
                initial.completion = self
                    .field(object, Field::PendingCompletion)?
                    .z()
                    .map_err(|_| Failure::Bridge("Owner completion descriptor"))?;
            }
            Kind::Watch => {
                initial.captured_generation = self
                    .field(object, Field::WatchGeneration)?
                    .j()
                    .map_err(|_| Failure::Bridge("Owner watch generation"))?;
                initial.completion = self
                    .field(object, Field::WatchCompletion)?
                    .z()
                    .map_err(|_| Failure::Bridge("Owner watch completion"))?;
            }
        }
        let identity = self
            .invoke(None, Method::IdentityHash, &[Arg::Object(object)])?
            .i()
            .map_err(|_| Failure::Bridge("Owner identity hash"))?;
        let java = self
            .refs
            .get(object.0)
            .and_then(Option::as_ref)
            .ok_or(Failure::Bridge("Missing Java owner anchor"))?;
        let result = owners::allocate(&self.env, java, kind, identity, initial);
        let owner = self.result(result)?;
        self.cells[object.0] = Some(owner.clone());
        self.put_field(object, token_field, JValue::Long(owner.id as i64))?;
        Ok(owner)
    }
    fn keep(&mut self, object: JObject<'local>) -> Result<Handle, Failure<'local>> {
        if object.is_null() {
            return Ok(Handle(0));
        }
        let index = self.used;
        let Some(slot) = self.refs.get_mut(index) else {
            return Err(Failure::Bridge("Reader JNI reference bound exceeded"));
        };
        *slot = Some(object);
        self.caller_hosts[index] = None;
        self.used += 1;
        Ok(Handle(index))
    }
    fn result<T>(&mut self, result: jni::errors::Result<T>) -> Result<T, Failure<'local>> {
        match result {
            Ok(value) => Ok(value),
            Err(_) => {
                if let Ok(error) = self.env.exception_occurred()
                    && !error.is_null()
                {
                    self.env
                        .exception_clear()
                        .map_err(|_| Failure::Bridge("Cannot capture Reader Throwable"))?;
                    return Err(Failure::Java(error));
                }
                Err(Failure::Bridge("Reader JNI binding failure"))
            }
        }
    }
    fn invoke(
        &mut self,
        receiver: Option<Handle>,
        method: Method,
        args: &[Arg],
    ) -> Result<JValueOwned<'local>, Failure<'local>> {
        let spec = &self.meta.methods[method as usize];
        if args.len() != spec.args {
            return Err(Failure::Bridge("Reader typed argument count mismatch"));
        }
        let mut values: [jvalue; 4] = std::array::from_fn(|_| jvalue { j: 0 });
        for (i, arg) in args.iter().enumerate() {
            if !matches!(
                (spec.kinds[i], arg),
                (ArgKind::Object, Arg::Object(_))
                    | (ArgKind::Int, Arg::Int(_))
                    | (ArgKind::Long, Arg::Long(_))
            ) {
                return Err(Failure::Bridge("Reader typed argument kind mismatch"));
            }
            values[i] = match *arg {
                Arg::Int(value) => jvalue { i: value },
                Arg::Long(value) => jvalue { j: value },
                Arg::Object(h) => {
                    let object = self
                        .refs
                        .get(h.0)
                        .and_then(Option::as_ref)
                        .ok_or(Failure::Bridge("Invalid Reader argument"))?;
                    jvalue { l: object.as_raw() }
                }
            };
        }
        let result = match (&spec.id, receiver) {
            (MethodId::Instance(id), Some(h)) => {
                let object = self
                    .refs
                    .get(h.0)
                    .and_then(Option::as_ref)
                    .ok_or(Failure::Bridge("Invalid Reader receiver"))?;
                // SAFETY: METHODS resolves this fixed ID/return/argument layout before
                // backend selection. Core wrappers below supply the declared typed owner
                // and primitive/object args only. Global class refs keep all IDs alive.
                unsafe {
                    self.env.call_method_unchecked(
                        object,
                        *id,
                        spec.returns.clone(),
                        &values[..args.len()],
                    )
                }
            }
            (MethodId::Static(id), None) => {
                // SAFETY: same fixed checked descriptor table; this is its declaring class
                // GlobalRef and static method ID, with exactly its args and return kind.
                unsafe {
                    self.env.call_static_method_unchecked(
                        &self.meta.classes[spec.owner as usize],
                        *id,
                        spec.returns.clone(),
                        &values[..args.len()],
                    )
                }
            }
            _ => return Err(Failure::Bridge("Reader typed method kind mismatch")),
        };
        self.result(result)
    }
    fn object_call(
        &mut self,
        owner: Option<Handle>,
        method: Method,
        args: &[Arg],
    ) -> Result<Handle, Failure<'local>> {
        let value = self
            .invoke(owner, method, args)?
            .l()
            .map_err(|_| Failure::Bridge("Reader object return descriptor"))?;
        self.keep(value)
    }
    fn bool_call(
        &mut self,
        owner: Option<Handle>,
        method: Method,
        args: &[Arg],
    ) -> Result<bool, Failure<'local>> {
        self.invoke(owner, method, args)?
            .z()
            .map_err(|_| Failure::Bridge("Reader boolean return descriptor"))
    }
    fn void_call(
        &mut self,
        owner: Option<Handle>,
        method: Method,
        args: &[Arg],
    ) -> Result<(), Failure<'local>> {
        self.invoke(owner, method, args)?
            .v()
            .map_err(|_| Failure::Bridge("Reader void return descriptor"))
    }
    fn field(
        &mut self,
        owner: Handle,
        field: Field,
    ) -> Result<JValueOwned<'local>, Failure<'local>> {
        let object = self
            .refs
            .get(owner.0)
            .and_then(Option::as_ref)
            .ok_or(Failure::Bridge("Invalid Reader field receiver"))?;
        let spec = &self.meta.fields[field as usize];
        // The typed Field enum binds owner/return to one pinned declaration; no
        // callback or metadata lookup occurs between obtaining and using the ID.
        let result = self
            .env
            .get_field_unchecked(object, spec.id, spec.returns.clone());
        self.result(result)
    }
    fn put_field(
        &mut self,
        owner: Handle,
        field: Field,
        value: JValue<'_, '_>,
    ) -> Result<(), Failure<'local>> {
        let object = self
            .refs
            .get(owner.0)
            .and_then(Option::as_ref)
            .ok_or(Failure::Bridge("Invalid Reader field receiver"))?;
        let result =
            self.env
                .set_field_unchecked(object, self.meta.fields[field as usize].id, value);
        self.result(result)
    }
}
fn object_field(field: ObjectField) -> Field {
    match field {
        ObjectField::Visible => Field::Visible,
        ObjectField::Pending => Field::Pending,
        ObjectField::PendingState => Field::PendingState,
        ObjectField::Target => Field::Target,
        ObjectField::BaseUri => Field::BaseUri,
        ObjectField::Future => Field::Future,
        ObjectField::Handler => Field::Handler,
        ObjectField::WatchState => Field::WatchState,
        ObjectField::WatchHandler => Field::WatchHandler,
    }
}
impl<'local> Environment for Adapter<'local> {
    type O = Handle;
    type Error = Failure<'local>;
    fn mark(&self) -> usize {
        self.used
    }
    fn release(&mut self, object: Handle) -> Result<(), Self::Error> {
        if object.0 == 0 {
            return Ok(());
        }
        self.cells[object.0] = None;
        let slot = self
            .refs
            .get_mut(object.0)
            .ok_or(Failure::Bridge("Invalid local release"))?;
        let object = slot
            .take()
            .ok_or(Failure::Bridge("Duplicate local release"))?;
        let result = self.env.delete_local_ref(object);
        self.result(result)
    }
    fn release_since(&mut self, mark: usize) -> Result<(), Self::Error> {
        for index in (mark..self.used).rev() {
            self.cells[index] = None;
            if let Some(object) = self.refs[index].take() {
                let result = self.env.delete_local_ref(object);
                self.result(result)?;
            }
        }
        self.used = mark;
        Ok(())
    }
    fn null(&self) -> Handle {
        Handle(0)
    }
    fn is_null(&self, o: Handle) -> bool {
        o.0 == 0
    }
    fn identical(&mut self, a: Handle, b: Handle) -> Result<bool, Self::Error> {
        if a.0 == 0 || b.0 == 0 {
            return Ok(a.0 == b.0);
        }
        let a = self.native_owner(a, Kind::Pending)?;
        let b = self.native_owner(b, Kind::Pending)?;
        Ok(a.id == b.id)
    }
    fn object(&mut self, o: Handle, f: ObjectField) -> Result<Handle, Self::Error> {
        let pending = if matches!(f, ObjectField::Pending) {
            let owner = self.native_owner(o, Kind::State)?;
            let token = owner
                .data
                .lock()
                .map_err(|_| Failure::Bridge("Owner pending poisoned"))?
                .pending;
            if token == 0 {
                return Ok(Handle(0));
            }
            Some(owners::get(token).ok_or(Failure::Bridge("Missing pending cell"))?)
        } else {
            None
        };
        let value = self
            .field(o, object_field(f))?
            .l()
            .map_err(|_| Failure::Bridge("Owner reference descriptor"))?;
        let h = self.keep(value)?;
        if let Some(p) = pending {
            self.cells[h.0] = Some(p);
        }
        Ok(h)
    }
    fn put_object(&mut self, o: Handle, f: ObjectField, value: Handle) -> Result<(), Self::Error> {
        if matches!(f, ObjectField::Pending) {
            let owner = self.native_owner(o, Kind::State)?;
            let token = if value.0 == 0 {
                0
            } else {
                self.native_owner(value, Kind::Pending)?.id
            };
            owner
                .data
                .lock()
                .map_err(|_| Failure::Bridge("Owner pending poisoned"))?
                .pending = token;
        }
        let receiver = self
            .refs
            .get(o.0)
            .and_then(Option::as_ref)
            .ok_or(Failure::Bridge("Invalid owner reference receiver"))?;
        let value = self
            .refs
            .get(value.0)
            .and_then(Option::as_ref)
            .ok_or(Failure::Bridge("Invalid owner reference value"))?;
        let result = self.env.set_field_unchecked(
            receiver,
            self.meta.fields[object_field(f) as usize].id,
            JValue::Object(value),
        );
        self.result(result)
    }
    fn flag(&mut self, o: Handle, f: Flag) -> Result<bool, Self::Error> {
        let owner = self.native_owner(
            o,
            if matches!(f, Flag::Committing) {
                Kind::State
            } else if matches!(f, Flag::PendingCompletionSeen) {
                Kind::Pending
            } else {
                Kind::Watch
            },
        )?;
        let d = owner
            .data
            .lock()
            .map_err(|_| Failure::Bridge("Owner flag poisoned"))?;
        Ok(if matches!(f, Flag::Committing) {
            d.committing
        } else {
            d.completion
        })
    }
    fn put_flag(&mut self, o: Handle, f: Flag, value: bool) -> Result<(), Self::Error> {
        let owner = self.native_owner(
            o,
            if matches!(f, Flag::Committing) {
                Kind::State
            } else if matches!(f, Flag::PendingCompletionSeen) {
                Kind::Pending
            } else {
                Kind::Watch
            },
        )?;
        let mut d = owner
            .data
            .lock()
            .map_err(|_| Failure::Bridge("Owner flag poisoned"))?;
        if matches!(f, Flag::Committing) {
            d.committing = value;
        } else {
            d.completion = value;
        }
        Ok(())
    }
    fn number(&mut self, o: Handle, f: Number) -> Result<i32, Self::Error> {
        let owner = self.native_owner(o, Kind::Pending)?;
        let d = owner
            .data
            .lock()
            .map_err(|_| Failure::Bridge("Owner index poisoned"))?;
        Ok(match f {
            Number::Index => d.index,
            Number::BaseIndex => d.base_index,
        })
    }
    fn generation(&mut self, o: Handle, f: Generation) -> Result<i64, Self::Error> {
        let owner = self.native_owner(
            o,
            if matches!(f, Generation::State) {
                Kind::State
            } else {
                Kind::Watch
            },
        )?;
        let d = owner
            .data
            .lock()
            .map_err(|_| Failure::Bridge("Owner generation poisoned"))?;
        Ok(if matches!(f, Generation::State) {
            d.generation
        } else {
            d.captured_generation
        })
    }
    fn put_generation(&mut self, o: Handle, value: i64) -> Result<(), Self::Error> {
        let owner = self.native_owner(o, Kind::State)?;
        owner
            .data
            .lock()
            .map_err(|_| Failure::Bridge("Owner generation poisoned"))?
            .generation = value;
        Ok(())
    }
    fn state(&mut self, h: Handle) -> Result<Handle, Self::Error> {
        self.object_call(None, Method::State, &[Arg::Object(h)])
    }
    fn remove_state(&mut self, h: Handle) -> Result<Handle, Self::Error> {
        // Only the object return tag is consumed by JNI here; the empty String has
        // no allocation and this cached field was validated as WeakHashMap at prepare.
        let result = self.env.get_static_field_unchecked(
            &self.meta.classes[Class::Reader as usize],
            self.meta.states,
            JavaType::Object(String::new()),
        );
        let map = self
            .result(result)?
            .l()
            .map_err(|_| Failure::Bridge("Reader map descriptor"))?;
        let map = self.keep(map)?;
        self.object_call(Some(map), Method::MapRemove, &[Arg::Object(h)])
    }
    fn weak_host(&mut self, s: Handle) -> Result<Handle, Self::Error> {
        let weak = self
            .field(s, Field::WeakHost)?
            .l()
            .map_err(|_| Failure::Bridge("Reader weak host descriptor"))?;
        let weak = self.keep(weak)?;
        self.object_call(Some(weak), Method::WeakGet, &[])
    }
    fn ready(&mut self, h: Handle) -> Result<bool, Self::Error> {
        self.bool_call(None, Method::Ready, &[Arg::Object(h)])
    }
    fn same(&mut self, a: Handle, b: Handle) -> Result<bool, Self::Error> {
        self.bool_call(None, Method::Same, &[Arg::Object(a), Arg::Object(b)])
    }
    fn host_flag(&mut self, h: Handle, f: HostFlag) -> Result<bool, Self::Error> {
        match f {
            HostFlag::Image(i) => {
                if self.dp_host(h)? {
                    dp::reader_image(self, h, i)
                } else {
                    self.bool_call(Some(h), Method::Image, &[Arg::Int(i)])
                }
            }
            HostFlag::Slideshow => self.bool_call(Some(h), Method::Slideshow, &[]),
            HostFlag::SlideReady => self.bool_call(Some(h), Method::SlideReady, &[]),
        }
    }
    fn index(&mut self, h: Handle) -> Result<i32, Self::Error> {
        if self.dp_host(h)? {
            return dp::reader_index(self, h);
        }
        self.invoke(Some(h), Method::Index, &[])?
            .i()
            .map_err(|_| Failure::Bridge("Reader index descriptor"))
    }
    fn count(&mut self, h: Handle) -> Result<i32, Self::Error> {
        if self.dp_host(h)? {
            return dp::reader_count(self, h);
        }
        self.invoke(Some(h), Method::Count, &[])?
            .i()
            .map_err(|_| Failure::Bridge("Reader count descriptor"))
    }
    fn uri(&mut self, h: Handle, i: i32) -> Result<Handle, Self::Error> {
        if self.dp_host(h)? {
            return dp::reader_uri(self, h, i);
        }
        self.object_call(Some(h), Method::Uri, &[Arg::Int(i)])
    }
    fn context(&mut self, h: Handle) -> Result<Handle, Self::Error> {
        self.object_call(Some(h), Method::Context, &[])
    }
    fn is_frame(&mut self, f: Handle) -> Result<bool, Self::Error> {
        if f.0 == 0 {
            return Ok(false);
        }
        let object = self
            .refs
            .get(f.0)
            .and_then(Option::as_ref)
            .ok_or(Failure::Bridge("Invalid frame"))?;
        let result = self
            .env
            .is_instance_of(object, &self.meta.classes[Class::Frame as usize]);
        self.result(result)
    }
    fn frame_ready(&mut self, f: Handle) -> Result<bool, Self::Error> {
        self.bool_call(Some(f), Method::FrameReady, &[])
    }
    fn frame_uri(&mut self, f: Handle) -> Result<Handle, Self::Error> {
        self.object_call(Some(f), Method::FrameUri, &[])
    }
    fn cancel_legacy(&mut self, h: Handle) -> Result<(), Self::Error> {
        self.void_call(Some(h), Method::CancelLegacy, &[])
    }
    fn new_pending(&mut self, h: Handle, s: Handle, i: i32) -> Result<Handle, Self::Error> {
        if self.dp_host(h)? {
            return self.dp_new_pending(h, s, i);
        }
        self.object_call(
            None,
            Method::NewPending,
            &[Arg::Object(h), Arg::Object(s), Arg::Int(i)],
        )
    }
    fn load(&mut self, h: Handle, i: i32, q: Handle) -> Result<Handle, Self::Error> {
        if self.dp_host(h)? {
            return dp::reader_load(self, h, i, q);
        }
        self.object_call(Some(h), Method::Load, &[Arg::Int(i), Arg::Object(q)])
    }
    fn cancel_effects(&mut self, p: Handle) -> Result<(), Self::Error> {
        self.void_call(Some(p), Method::CancelEffects, &[])
    }
    fn remove_callbacks(&mut self, h: Handle, r: Handle) -> Result<(), Self::Error> {
        self.void_call(Some(h), Method::RemoveCallbacks, &[Arg::Object(r)])
    }
    fn post(&mut self, h: Handle, r: Handle, delay: Option<i64>) -> Result<(), Self::Error> {
        let _ignored = match delay {
            Some(d) => self.bool_call(
                Some(h),
                Method::PostDelayed,
                &[Arg::Object(r), Arg::Long(d)],
            )?,
            None => self.bool_call(Some(h), Method::Post, &[Arg::Object(r)])?,
        };
        Ok(())
    }
    fn done(&mut self, o: Handle, watch: bool) -> Result<bool, Self::Error> {
        self.bool_call(
            Some(o),
            if watch {
                Method::WatchDone
            } else {
                Method::PendingDone
            },
            &[],
        )
    }
    fn get(&mut self, p: Handle) -> Result<(), Self::Error> {
        let discarded = self
            .invoke(Some(p), Method::Get, &[])?
            .l()
            .map_err(|_| Failure::Bridge("Reader get descriptor"))?;
        let result = self.env.delete_local_ref(discarded);
        self.result(result)
    }
    fn is_exception(&mut self, e: &Self::Error, k: ExceptionKind) -> Result<bool, Self::Error> {
        let Failure::Java(error) = e else {
            return Ok(false);
        };
        let class = match k {
            ExceptionKind::Runtime => Class::Runtime,
            ExceptionKind::Exception => Class::Exception,
        };
        let result = self
            .env
            .is_instance_of(error, &self.meta.classes[class as usize]);
        self.result(result)
    }
    fn commit(&mut self, h: Handle, f: Handle, i: i32) -> Result<(), Self::Error> {
        if self.dp_host(h)? {
            return dp::reader_commit(self, h, f, i);
        }
        self.void_call(Some(h), Method::Commit, &[Arg::Object(f), Arg::Int(i)])
    }
    fn show_failure(&mut self, c: Handle) -> Result<(), Self::Error> {
        self.void_call(None, Method::Failure, &[Arg::Object(c)])
    }
    fn new_handler(&mut self) -> Result<Handle, Self::Error> {
        self.object_call(None, Method::NewHandler, &[])
    }
    fn new_watch(
        &mut self,
        s: Handle,
        g: i64,
        f: Handle,
        h: Handle,
    ) -> Result<Handle, Self::Error> {
        let s = self
            .refs
            .get(s.0)
            .and_then(Option::as_ref)
            .ok_or(Failure::Bridge("Invalid watch state"))?;
        let f = self
            .refs
            .get(f.0)
            .and_then(Option::as_ref)
            .ok_or(Failure::Bridge("Invalid watch future"))?;
        let h = self
            .refs
            .get(h.0)
            .and_then(Option::as_ref)
            .ok_or(Failure::Bridge("Invalid watch handler"))?;
        let MethodId::Instance(id) = self.meta.methods[Method::NewWatch as usize].id else {
            return Err(Failure::Bridge("Invalid watch constructor kind"));
        };
        let args = [
            jvalue { l: s.as_raw() },
            jvalue { j: g },
            jvalue { l: f.as_raw() },
            jvalue { l: h.as_raw() },
        ];
        // SAFETY: NewWatch was resolved as the pinned Watch constructor with these
        // State/long/Future/Handler captures; each reference belongs to this event.
        let result = unsafe {
            self.env
                .new_object_unchecked(&self.meta.classes[Class::Watch as usize], id, &args)
        };
        let watch = self.result(result)?;
        self.keep(watch)
    }
    fn stop_slideshow(&mut self, h: Handle) -> Result<(), Self::Error> {
        self.void_call(Some(h), Method::Stop, &[])
    }
}
fn finish(env: &mut JNIEnv<'_>, error: Failure<'_>) {
    match error {
        Failure::Java(error) => {
            let _ = env.throw(error);
        }
        Failure::Bridge(message) => {
            if matches!(env.exception_check(), Ok(false)) {
                let _ = env.throw_new("java/lang/IllegalStateException", message);
            }
        }
    }
}
fn prepare(env: &mut JNIEnv<'_>, class: &JClass<'_>) -> jni::errors::Result<()> {
    if METADATA.get().is_none() {
        let candidate = Metadata::resolve(env)?;
        let _race = METADATA.set(candidate);
    }
    // Build occurred outside OnceLock publication: no metadata lock spans any
    // class initialization or callback. A different defining loader is rejected.
    if let Some(meta) = METADATA.get()
        && !meta.owner(env, class)?
    {
        env.throw_new(
            "java/lang/UnsatisfiedLinkError",
            "Reader metadata belongs to another classloader",
        )?;
        return Err(jni::errors::Error::JavaException);
    }
    caller::prepare(env)?;
    Ok(())
}
// SAFETY: fixed static ()V JNI descriptor; current-thread env/class only.
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustReader_nativePrepare(
    mut env: JNIEnv<'_>,
    class: JClass<'_>,
) {
    let result = catch_unwind(AssertUnwindSafe(|| prepare(&mut env, &class)));
    match result {
        Ok(Ok(())) => {}
        Ok(Err(_)) => {
            if matches!(env.exception_check(), Ok(false)) {
                let _ = env.throw_new(
                    "java/lang/UnsatisfiedLinkError",
                    "Reader cached metadata unavailable",
                );
            }
        }
        Err(p) => {
            std::mem::forget(p);
            if matches!(env.exception_check(), Ok(false)) {
                let _ = env.throw_new(
                    "java/lang/UnsatisfiedLinkError",
                    "Reader metadata initialization panic",
                );
            }
        }
    }
}
// Reject malformed direct/reflection calls before unchecked IDs can see a wrong
// receiver. Normal hooks are already typed by the pinned original DEX. Private
// State/Pending/Handler/Uri results then come only from audited constructors and
// declared Java fields/methods; no arbitrary native object is cast to those IDs.
fn receiver_types(
    env: &mut JNIEnv<'_>,
    meta: &Metadata,
    event: i32,
    a: &JObject<'_>,
    b: &JObject<'_>,
) -> jni::errors::Result<bool> {
    let (kind, nullable) = match event {
        1..=4 | 6 => (Class::Host, false),
        5 | 7 | 8 => (Class::Host, true),
        9 | 10 => (Class::Pending, false),
        11 => (Class::Watch, false),
        _ => return Ok(false),
    };
    if a.is_null() {
        if !nullable {
            return Ok(false);
        }
    } else if !env.is_instance_of(a, &meta.classes[kind as usize])? {
        return Ok(false);
    }
    if matches!(event, 6 | 9)
        && (b.is_null() || !env.is_instance_of(b, &meta.classes[Class::Frame as usize])?)
    {
        return Ok(false);
    }
    if event == 8
        && !b.is_null()
        && !env.is_instance_of(b, &meta.classes[Class::Future as usize])?
    {
        return Ok(false);
    }
    Ok(true)
}
// SAFETY: exact fixed (ILjava/lang/Object;Ljava/lang/Object;I)Z static JNI ABI.
// No object refs survive this invocation except the prepared class-only refs.
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustReader_dispatch<'local>(
    mut env: JNIEnv<'local>,
    class: JClass<'local>,
    event: jint,
    a: JObject<'local>,
    b: JObject<'local>,
    index: jint,
) -> jboolean {
    let Some(meta) = METADATA.get() else {
        let _ = env.throw_new(
            "java/lang/UnsatisfiedLinkError",
            "Reader metadata was not prepared",
        );
        return JNI_FALSE;
    };
    if !matches!(meta.owner(&env, &class), Ok(true)) {
        if matches!(env.exception_check(), Ok(false)) {
            let _ = env.throw_new(
                "java/lang/UnsatisfiedLinkError",
                "Reader defining class mismatch",
            );
        }
        return JNI_FALSE;
    }
    if !matches!(receiver_types(&mut env, meta, event, &a, &b), Ok(true)) {
        if matches!(env.exception_check(), Ok(false)) {
            let _ = env.throw_new(
                "java/lang/IllegalArgumentException",
                "Invalid Reader native event receiver",
            );
        }
        return JNI_FALSE;
    }
    if let Err(_failure) = owners::incremental(&env) {
        if matches!(env.exception_check(), Ok(false)) {
            let _ = env.throw_new(
                "java/lang/IllegalStateException",
                "Native owner cleanup failed",
            );
        }
        return JNI_FALSE;
    }
    let mut adapter = Adapter::new(env, meta);
    let result = catch_unwind(AssertUnwindSafe(|| {
        let a = adapter.keep(a)?;
        let b = adapter.keep(b)?;
        core::dispatch(&mut adapter, event, a, b, index)
    }));
    match result {
        Ok(Ok(value)) => {
            if value {
                JNI_TRUE
            } else {
                JNI_FALSE
            }
        }
        Ok(Err(error)) => {
            finish(&mut adapter.env, error);
            JNI_FALSE
        }
        Err(p) => {
            std::mem::forget(p);
            if matches!(adapter.env.exception_check(), Ok(false)) {
                let _ = adapter.env.throw_new(
                    "java/lang/IllegalStateException",
                    "Rust panic in Reader bridge",
                );
            }
            JNI_FALSE
        }
    }
}

// Prototype-only observations are typed/validated before cached field IDs, and
// contain panics just like the normal bridge. They never authorize a Host call.
fn owner_probe<'local, T: Default>(
    mut env: JNIEnv<'local>,
    class: JClass<'local>,
    object: JObject<'local>,
    expected: Class,
    body: impl FnOnce(&mut Adapter<'local>, Handle) -> Result<T, Failure<'local>>,
) -> T {
    let Some(meta) = METADATA.get() else {
        let _ = env.throw_new(
            "java/lang/IllegalStateException",
            "owner metadata not prepared",
        );
        return T::default();
    };
    let result = meta.owner(&env, &class).and_then(|same| {
        if !same || object.is_null() {
            return Ok(false);
        }
        env.is_instance_of(&object, &meta.classes[expected as usize])
    });
    if !matches!(result, Ok(true)) {
        if matches!(env.exception_check(), Ok(false)) {
            let _ = env.throw_new(
                "java/lang/IllegalArgumentException",
                "Invalid owner observation receiver",
            );
        }
        return T::default();
    }
    let mut a = Adapter::new(env, meta);
    let result = catch_unwind(AssertUnwindSafe(|| {
        let h = a.keep(object)?;
        body(&mut a, h)
    }));
    match result {
        Ok(Ok(v)) => v,
        Ok(Err(e)) => {
            finish(&mut a.env, e);
            T::default()
        }
        Err(p) => {
            std::mem::forget(p);
            finish(&mut a.env, Failure::Bridge("Owner observation panic"));
            T::default()
        }
    }
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustReader_ownerRead<'local>(
    mut env: JNIEnv<'local>,
    class: JClass<'local>,
    object: JObject<'local>,
    tag: jint,
) -> jni::sys::jlong {
    let (kind, expected) = match tag {
        0 | 1 | 7 => (Kind::State, Class::State),
        2..=4 | 8 => (Kind::Pending, Class::Pending),
        5 | 6 | 9 => (Kind::Watch, Class::Watch),
        _ => {
            let _ = env.throw_new(
                "java/lang/IllegalArgumentException",
                "Unknown owner observation",
            );
            return 0;
        }
    };
    owner_probe(env, class, object, expected, |a, h| {
        let o = a.native_owner(h, kind)?;
        if matches!(tag, 7..=9) {
            return Ok(o.id as i64);
        }
        let d = o
            .data
            .lock()
            .map_err(|_| Failure::Bridge("Owner observation poisoned"))?;
        Ok(match tag {
            0 => i64::from(d.committing),
            1 => d.generation,
            2 => i64::from(d.index),
            3 => i64::from(d.base_index),
            4 | 5 => i64::from(d.completion),
            6 => d.captured_generation,
            _ => 0,
        })
    })
}
#[cfg(feature = "reader-verification")]
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustReader_ownerGeneration<'local>(
    env: JNIEnv<'local>,
    class: JClass<'local>,
    object: JObject<'local>,
    value: jni::sys::jlong,
) {
    owner_probe(env, class, object, Class::State, |a, h| {
        Environment::put_generation(a, h, value)
    })
}
#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustReader_ownerSweep(
    mut env: JNIEnv<'_>,
    class: JClass<'_>,
) -> jint {
    if !matches!(
        METADATA.get().map(|m| m.owner(&env, &class)),
        Some(Ok(true))
    ) {
        let _ = env.throw_new(
            "java/lang/IllegalArgumentException",
            "Invalid owner sweep class",
        );
        return -1;
    }
    let result = catch_unwind(AssertUnwindSafe(|| owners::sweep(&env, usize::MAX)));
    match result {
        Ok(Ok(n)) => i32::try_from(n).unwrap_or(i32::MAX),
        Ok(Err(_)) => {
            if matches!(env.exception_check(), Ok(false)) {
                let _ = env.throw_new("java/lang/IllegalStateException", "owner sweep failed");
            }
            -1
        }
        Err(p) => {
            std::mem::forget(p);
            if matches!(env.exception_check(), Ok(false)) {
                let _ = env.throw_new("java/lang/IllegalStateException", "owner sweep panic");
            }
            -1
        }
    }
}

#[cfg_attr(not(feature = "clean-app"), unsafe(no_mangle))]
pub extern "system" fn Java_com_alensw_jni_RustReader_ownerCount(
    mut env: JNIEnv<'_>,
    class: JClass<'_>,
) -> jint {
    if !matches!(
        METADATA.get().map(|m| m.owner(&env, &class)),
        Some(Ok(true))
    ) {
        let _ = env.throw_new(
            "java/lang/IllegalArgumentException",
            "Invalid owner count class",
        );
        return -1;
    }
    let result = catch_unwind(AssertUnwindSafe(owners::count));
    match result {
        Ok(Ok(n)) => i32::try_from(n).unwrap_or(i32::MAX),
        Ok(Err(_)) => {
            let _ = env.throw_new("java/lang/IllegalStateException", "owner count failed");
            -1
        }
        Err(p) => {
            std::mem::forget(p);
            let _ = env.throw_new("java/lang/IllegalStateException", "owner count panic");
            -1
        }
    }
}
