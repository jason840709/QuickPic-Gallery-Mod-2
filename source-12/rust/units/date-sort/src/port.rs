//! Original DateSort modified-date comparator/control; standalone, NOT_INTEGRATED.
//! Created/provider policy and TimSort >=32 are explicit unsupported scopes.
#![forbid(unsafe_code)]
pub type Text = Vec<u16>;
pub enum Value {
    Missing,
    Number(i64),
    Text(Text),
    Uri {
        scheme: Option<Text>,
        path: Option<Text>,
    },
}
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Kind {
    Original(u64),
    Folder { descending: bool },
    Local { descending: bool },
    Common { descending: bool },
}
pub trait ErrorClass {
    fn ignored_reflection(&self) -> bool;
    fn is_unsupported(&self) -> bool;
}
/// Getter/Date/platform boundaries. Production can borrow the unique Date Store;
/// the verification implementation is an explicitly virtual, call-scope fixture.
pub trait Environment {
    type Item: Copy + Eq;
    type Error: ErrorClass;
    fn same_object(&self, a: Self::Item, b: Self::Item) -> bool {
        a == b
    }
    fn is_file(&self, item: Self::Item) -> bool;
    fn field(&mut self, item: Self::Item, name: &str) -> Result<Value, Self::Error>;
    fn call(&mut self, item: Self::Item, name: &str) -> Result<Value, Self::Error>;
    fn new_file(&mut self, parent: Option<Text>, name: Text) -> Result<Self::Item, Self::Error>;
    fn path(&mut self, file: Self::Item) -> Result<Text, Self::Error>;
    fn modified(&mut self, file: Self::Item) -> Result<i64, Self::Error>;
    fn equals_ignore_case(&mut self, left: &[u16], right: &[u16]) -> Result<bool, Self::Error>;
    fn name_compare(&mut self, left: &[u16], right: &[u16]) -> Result<i32, Self::Error>;
    fn compare_ignore_case(&mut self, left: &[u16], right: &[u16]) -> Result<i32, Self::Error>;
    fn original_compare(
        &mut self,
        token: u64,
        a: Self::Item,
        b: Self::Item,
    ) -> Result<i32, Self::Error>;
    fn discard(&mut self, error: Self::Error);
    fn unsupported(&mut self, scope: &'static str) -> Self::Error;
    // Short list operations: no mutable list borrow survives a getter/callback.
    fn len(&self) -> usize;
    fn is_empty(&self) -> bool {
        self.len() == 0
    }
    fn item(&mut self, index: usize) -> Result<Self::Item, Self::Error>;
    fn set_item(&mut self, index: usize, item: Self::Item) -> Result<(), Self::Error>;
    fn backing_array_available(&self) -> bool;
    /// Records compare boundaries in verification; production just calls compare().
    fn compared(&mut self, kind: Kind, a: Self::Item, b: Self::Item) -> Result<i32, Self::Error>;
}
fn ignored<E: Environment>(env: &mut E, value: Result<Value, E::Error>) -> Result<Value, E::Error> {
    match value {
        Err(error) if error.ignored_reflection() => {
            env.discard(error);
            Ok(Value::Missing)
        }
        other => other,
    }
}
fn field<E: Environment>(env: &mut E, item: E::Item, name: &str) -> Result<Value, E::Error> {
    let value = env.field(item, name);
    ignored(env, value)
}
fn call<E: Environment>(env: &mut E, item: E::Item, name: &str) -> Result<Value, E::Error> {
    let value = env.call(item, name);
    ignored(env, value)
}
fn string(value: Value) -> Option<Text> {
    if let Value::Text(value) = value {
        Some(value)
    } else {
        None
    }
}
fn number(value: Value) -> i64 {
    if let Value::Number(value) = value {
        value
    } else {
        0
    }
}
fn local_file<E: Environment>(env: &mut E, item: E::Item) -> Result<Option<E::Item>, E::Error> {
    let parent = string(field(env, item, "a")?);
    let name = string(field(env, item, "b")?);
    match (parent, name) {
        (Some(parent), Some(name)) => env.new_file(Some(parent), name).map(Some),
        _ => Ok(None),
    }
}
fn common_file<E: Environment>(env: &mut E, item: E::Item) -> Result<Option<E::Item>, E::Error> {
    if let Some(path) = string(call(env, item, "j")?)
        && path.first() == Some(&47)
    {
        return env.new_file(None, path).map(Some);
    }
    if let Value::Uri {
        scheme: Some(scheme),
        path: Some(path),
    } = call(env, item, "i")?
        && scheme == [102, 105, 108, 101]
    {
        return env.new_file(None, path).map(Some);
    }
    Ok(None)
}
fn seconds(value: i64) -> i64 {
    value.max(0).wrapping_mul(1000)
}
fn local_date<E: Environment>(
    env: &mut E,
    item: E::Item,
    file: Option<E::Item>,
) -> Result<i64, E::Error> {
    match file {
        Some(file) => env.modified(file),
        None => Ok(seconds(number(field(env, item, "d")?))),
    }
}
fn common_date<E: Environment>(env: &mut E, item: E::Item) -> Result<i64, E::Error> {
    match common_file(env, item)? {
        Some(file) => env.modified(file),
        None => Ok(seconds(number(call(env, item, "e")?))),
    }
}
fn pin<E: Environment>(env: &mut E, item: E::Item) -> Result<i32, E::Error> {
    let packed = number(field(env, item, "d")?) as i32;
    let pin = (packed >> 8) & 15;
    let kind = number(field(env, item, "g")?) as i32;
    Ok(if pin == 1 || pin == 0 && kind == 2 {
        0
    } else {
        1
    })
}
pub fn date_order(left: i64, right: i64) -> i32 {
    if left < right {
        -1
    } else if left > right {
        1
    } else {
        0
    }
}
fn names<E: Environment>(
    env: &mut E,
    left: Option<Text>,
    right: Option<Text>,
) -> Result<i32, E::Error> {
    let left = left.unwrap_or_default();
    let right = right.unwrap_or_default();
    match env.name_compare(&left, &right) {
        Err(error) if error.ignored_reflection() => {
            env.discard(error);
            env.compare_ignore_case(&left, &right)
        }
        other => other,
    }
}
/// Returns the original comparator identity for non-date modes; date variants are
/// value identities corresponding to the original static singleton instances.
pub fn comparator<E: Environment>(
    env: &mut E,
    family: Kind,
    mode: i32,
    original: u64,
) -> Result<Kind, E::Error> {
    if mode == 9 || mode == 10 {
        return Err(env.unsupported("created/provider DateSort not yet characterized"));
    }
    let kind = match family {
        Kind::Folder { .. } if mode == 3 || mode == 4 => Kind::Folder {
            descending: mode == 4,
        },
        Kind::Local { .. } if mode == 1 || mode == 3 => Kind::Local {
            descending: mode == 1,
        },
        Kind::Common { .. } if mode == 1 || mode == 3 => Kind::Common {
            descending: mode == 1,
        },
        _ => return Ok(Kind::Original(original)),
    };
    // This model's list is ArrayList and has a fixed structure throughout warm-up.
    // Structural mutation/fail-fast iteration needs its own original oracle gate.
    for i in 0..env.len() {
        let item = env.item(i)?;
        let file = match kind {
            Kind::Folder { .. } => {
                if env.is_file(item) {
                    Some(item)
                } else {
                    None
                }
            }
            Kind::Local { .. } => local_file(env, item)?,
            Kind::Common { .. } => common_file(env, item)?,
            Kind::Original(_) => None,
        };
        if let Some(file) = file {
            env.modified(file)?;
        }
    }
    Ok(kind)
}
pub fn compare<E: Environment>(
    env: &mut E,
    kind: Kind,
    left: E::Item,
    right: E::Item,
) -> Result<i32, E::Error> {
    if let Kind::Original(token) = kind {
        return env.original_compare(token, left, right);
    }
    if env.same_object(left, right) {
        return Ok(0);
    }
    let (order, descending) = match kind {
        Kind::Folder { descending } => {
            let group = pin(env, left)? - pin(env, right)?;
            if group != 0 {
                return Ok(group);
            }
            if !env.is_file(left) || !env.is_file(right) {
                return Ok(0);
            }
            let a = env.path(left)?;
            let b = env.path(right)?;
            if env.equals_ignore_case(&a, &b)? {
                return Ok(0);
            }
            let a = env.modified(left)?;
            let b = env.modified(right)?;
            let mut order = date_order(a, b);
            if order == 0 {
                let a = env.path(left)?;
                let b = env.path(right)?;
                order = names(env, Some(a), Some(b))?;
            }
            (order, descending)
        }
        Kind::Local { descending } => {
            let a = local_file(env, left)?;
            let b = local_file(env, right)?;
            let a = local_date(env, left, a)?;
            let b = local_date(env, right, b)?;
            let mut order = date_order(a, b);
            if order == 0 {
                let a = string(field(env, left, "b")?);
                let b = string(field(env, right, "b")?);
                order = names(env, a, b)?;
            }
            (order, descending)
        }
        Kind::Common { descending } => {
            let a = common_date(env, left)?;
            let b = common_date(env, right)?;
            let mut order = date_order(a, b);
            if order == 0 {
                let a = string(call(env, left, "a")?);
                let b = string(call(env, right, "a")?);
                order = names(env, a, b)?;
            }
            (order, descending)
        }
        Kind::Original(_) => unreachable!(),
    };
    Ok(if descending {
        order.wrapping_neg()
    } else {
        order
    })
}
// AOSP TimSort.sort's <MIN_MERGE branch, countRunAndMakeAscending, binarySort.
// Every comparison is in source order; a failure retains completed mutations.
fn tiny_sort<E: Environment>(env: &mut E, kind: Kind) -> Result<(), E::Error> {
    let n = env.len();
    if n < 2 {
        return Ok(());
    }
    let first = env.item(1)?;
    let second = env.item(0)?;
    let descending = env.compared(kind, first, second)? < 0;
    let mut run = 2;
    while run < n {
        let a = env.item(run)?;
        let b = env.item(run - 1)?;
        let order = env.compared(kind, a, b)?;
        if if descending { order >= 0 } else { order < 0 } {
            break;
        }
        run += 1;
    }
    if descending {
        let mut lo = 0;
        let mut hi = run - 1;
        while lo < hi {
            let a = env.item(lo)?;
            let b = env.item(hi)?;
            env.set_item(lo, b)?;
            env.set_item(hi, a)?;
            lo += 1;
            hi -= 1;
        }
    }
    for start in run..n {
        let pivot = env.item(start)?;
        let mut left = 0;
        let mut right = start;
        while left < right {
            let mid = (left + right) / 2;
            let value = env.item(mid)?;
            if env.compared(kind, pivot, value)? < 0 {
                right = mid;
            } else {
                left = mid + 1;
            }
        }
        for index in (left..start).rev() {
            let value = env.item(index)?;
            env.set_item(index + 1, value)?;
        }
        env.set_item(left, pivot)?;
    }
    Ok(())
}
pub fn sort<E: Environment>(env: &mut E, kind: Kind) -> Result<bool, E::Error> {
    if env.len() >= 32 {
        return Err(env.unsupported("TimSort >=MIN_MERGE not yet characterized"));
    }
    if env.backing_array_available() {
        match tiny_sort(env, kind) {
            Ok(()) => return Ok(true),
            Err(error) if error.is_unsupported() => return Err(error),
            Err(error) => env.discard(error),
        }
    }
    match tiny_sort(env, kind) {
        Ok(()) => Ok(true),
        Err(error) if error.is_unsupported() => Err(error),
        Err(error) => {
            env.discard(error);
            Ok(false)
        }
    }
}
/// Java indexed binary search, including its choice of midpoint for equal keys.
pub fn search_indexed_by<E>(
    size: i32,
    mut compare: impl FnMut(usize) -> Result<i32, E>,
) -> Result<i32, E> {
    let mut low = 0;
    let mut high = size;
    while low < high {
        let mid = low + (high - low - 1) / 2;
        match compare(mid as usize)? {
            order if order < 0 => low = mid + 1,
            order if order > 0 => high = mid,
            _ => return Ok(mid),
        }
    }
    Ok(-low - 1)
}
fn indexed_search<E: Environment>(env: &mut E, kind: Kind, key: E::Item) -> Result<i32, E::Error> {
    search_indexed_by(env.len() as i32, |index| {
        let value = env.item(index)?;
        env.compared(kind, value, key)
    })
}
pub fn binary_search<E: Environment>(
    env: &mut E,
    kind: Kind,
    key: E::Item,
) -> Result<i32, E::Error> {
    if env.len() > i32::MAX as usize {
        return Err(env.unsupported("Java List index limit"));
    }
    if env.backing_array_available() {
        match indexed_search(env, kind, key) {
            Ok(index) => return Ok(index),
            Err(error) if error.is_unsupported() => return Err(error),
            Err(error) => env.discard(error),
        }
    }
    indexed_search(env, kind, key)
}
