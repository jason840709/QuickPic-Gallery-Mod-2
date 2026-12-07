//! Whole original ScanPriority transactions. No Java callback occurs under a queue borrow.
#![forbid(unsafe_code)]
use quickpic_dates::port::{Failure, Kind, Step, Text};
use std::cmp::Ordering;
#[cfg(feature = "verification")]
#[path = "../verification/fixture.rs"]
mod fixture;
pub struct Ranked<F> {
    pub file: F,
    pub recent: bool,
    pub time: i64,
    pub path: Text,
}
pub enum Item<F> {
    File(F),
    Other,
}
/// File is an opaque Java reference including null for Pending.push; it owns no implicit policy.
pub trait Environment {
    type File;
    fn is_new(&mut self, file: &Self::File) -> Step<bool>;
    fn raw_modified(&mut self, file: &Self::File) -> Step<i64>;
    fn created(&mut self, file: &Self::File) -> Step<i64>;
    fn path(&mut self, file: &Self::File) -> Step<Text>;
    fn pending_enter(&mut self) -> Step<usize>;
    fn pending_exit(&mut self, token: usize) -> Step<()>;
    fn list_size(&mut self, list: usize) -> Step<i32>;
    fn iterator(&mut self, list: Option<usize>) -> Step<usize>;
    fn next(&mut self, iterator: usize) -> Step<Option<Item<Self::File>>>;
    fn next_file(&mut self, iterator: usize) -> Step<Option<Self::File>>;
    fn release_iterator(&mut self, iterator: usize);
    fn list_set(&mut self, list: usize, index: usize, file: &Self::File) -> Step<()>;
    fn collection_empty(&mut self, list: usize) -> Step<bool>;
    fn discard(&mut self, _failure: Failure) {}
}
/// Callbacks perform only pure heap access. JNI references are leased by the eventual platform adapter.
pub trait QueueStore {
    type File;
    fn read<T>(&self, f: impl FnOnce(&[Ranked<Self::File>]) -> T) -> Step<T>;
    fn write<T>(&self, f: impl FnOnce(&mut Vec<Ranked<Self::File>>) -> Step<T>) -> Step<T>;
}
fn runtime(class: &'static str) -> Failure {
    Failure {
        kind: Kind::Runtime,
        class,
        message: String::new(),
        id: None,
        suppressed: Vec::new(),
        throwable: None,
    }
}
fn compare<F>(a: &Ranked<F>, b: &Ranked<F>) -> Ordering {
    b.recent
        .cmp(&a.recent)
        .then_with(|| b.time.cmp(&a.time))
        .then_with(|| a.path.cmp(&b.path))
}
fn ranked<E: Environment>(env: &mut E, file: E::File) -> Step<Ranked<E::File>> {
    let recent = env.is_new(&file)?;
    let modified = match env.raw_modified(&file) {
        Err(e) if e.kind == Kind::Security => {
            env.discard(e);
            0
        }
        other => other?,
    };
    let time = env.created(&file)?.max(modified);
    let path = env.path(&file)?;
    Ok(Ranked {
        file,
        recent,
        time,
        path,
    })
}
fn locked<E: Environment, T>(env: &mut E, run: impl FnOnce(&mut E) -> Step<T>) -> Step<T> {
    let token = env.pending_enter()?;
    let result = run(env);
    let exit = env.pending_exit(token);
    match result {
        Err(primary) => {
            if let Err(secondary) = exit {
                env.discard(secondary);
            }
            Err(primary)
        }
        Ok(value) => {
            exit?;
            Ok(value)
        }
    }
}
pub fn push_ranked<F>(heap: &mut Vec<Ranked<F>>, value: Ranked<F>) -> Step<()> {
    heap.try_reserve(1).map_err(|_| Failure::oom())?;
    heap.push(value);
    let mut index = heap.len() - 1;
    while index > 0 {
        let parent = (index - 1) / 2;
        if compare(&heap[index], &heap[parent]) != Ordering::Less {
            break;
        }
        heap.swap(index, parent);
        index = parent;
    }
    Ok(())
}

pub fn pop_ranked<F>(heap: &mut Vec<Ranked<F>>) -> Option<F> {
    if heap.is_empty() {
        return None;
    }
    let result = heap.swap_remove(0);
    let mut index = 0;
    while index < heap.len() / 2 {
        let mut child = index * 2 + 1;
        let right = child + 1;
        if right < heap.len() && compare(&heap[child], &heap[right]) == Ordering::Greater {
            child = right;
        }
        if compare(&heap[index], &heap[child]) != Ordering::Greater {
            break;
        }
        heap.swap(index, child);
        index = child;
    }
    Some(result.file)
}

pub struct Pending<S: QueueStore> {
    pub state: S,
}
impl<S: QueueStore> Pending<S> {
    pub fn push<E: Environment<File = S::File>>(&self, env: &mut E, file: S::File) -> Step<()> {
        locked(env, |env| {
            let value = ranked(env, file)?;
            self.state.write(|heap| push_ranked(heap, value))
        })
    }
    pub fn pop<E: Environment<File = S::File>>(&self, env: &mut E) -> Step<S::File> {
        locked(env, |_env| {
            self.state.write(|heap| {
                pop_ranked(heap).ok_or_else(|| runtime("java.util.NoSuchElementException"))
            })
        })
    }
    pub fn size<E: Environment<File = S::File>>(&self, env: &mut E) -> Step<usize> {
        locked(env, |_env| self.state.read(|heap| heap.len()))
    }
    pub fn is_empty<E: Environment<File = S::File>>(&self, env: &mut E) -> Step<bool> {
        locked(env, |_env| self.state.read(|heap| heap.is_empty()))
    }
    pub fn clear<E: Environment<File = S::File>>(&self, env: &mut E) -> Step<()> {
        locked(env, |_env| {
            let removed = self.state.write(|heap| Ok(std::mem::take(heap)))?;
            drop(removed);
            Ok(())
        })
    }
    pub fn add_all<E: Environment<File = S::File>>(
        &self,
        env: &mut E,
        collection: Option<usize>,
    ) -> Step<bool> {
        locked(env, |env| {
            let iterator = env.iterator(collection)?;
            let result = (|| {
                while let Some(file) = env.next_file(iterator)? {
                    self.push(env, file)?;
                }
                Ok(())
            })();
            env.release_iterator(iterator);
            result?;
            let list = collection.ok_or_else(|| runtime("java.lang.NullPointerException"))?;
            Ok(!env.collection_empty(list)?)
        })
    }
}
/// Java's Ranked comparator is pure; original index breaks every tie to retain stable results.
/// The standard in-place index sort needs no heap scratch buffer.
pub fn sorted<F>(values: &[Ranked<F>]) -> Step<Vec<usize>> {
    let mut indices = Vec::new();
    indices
        .try_reserve_exact(values.len())
        .map_err(|_| Failure::oom())?;
    indices.extend(0..values.len());
    indices.sort_unstable_by(|a, b| compare(&values[*a], &values[*b]).then_with(|| a.cmp(b)));
    Ok(indices)
}
pub fn order<E: Environment>(env: &mut E, list: Option<usize>) -> Step<()> {
    let Some(list) = list else {
        return Ok(());
    };
    if env.list_size(list)? < 2 {
        return Ok(());
    }
    let result = (|| {
        let capacity = env.list_size(list)?;
        if capacity < 0 {
            return Err(runtime("java.lang.IllegalArgumentException"));
        }
        let mut values = Vec::new();
        values
            .try_reserve_exact(capacity as usize)
            .map_err(|_| Failure::oom())?;
        let iterator = env.iterator(Some(list))?;
        let collected = (|| {
            while let Some(item) = env.next(iterator)? {
                let Item::File(file) = item else {
                    return Ok(false);
                };
                let value = ranked(env, file)?;
                values.try_reserve(1).map_err(|_| Failure::oom())?;
                values.push(value);
            }
            Ok(true)
        })();
        env.release_iterator(iterator);
        if !collected? {
            return Ok(());
        }
        for (index, source) in sorted(&values)?.into_iter().enumerate() {
            env.list_set(list, index, &values[source].file)?;
        }
        Ok(())
    })();
    match result {
        Err(e) if e.runtime() => {
            env.discard(e);
            Ok(())
        }
        other => other,
    }
}
/// Controlled fixture transport only; actual production API requires a JNI ownership adapter.
#[cfg(feature = "verification")]
pub fn priority_case(case_id: String) -> Result<String, String> {
    fixture::run(&case_id)
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn stable_utf16_and_signed_keys() {
        let values = vec![
            Ranked {
                file: 0,
                recent: false,
                time: i64::MAX,
                path: vec![0xe000],
            },
            Ranked {
                file: 1,
                recent: false,
                time: i64::MAX,
                path: vec![0xd800, 0xdc00],
            },
            Ranked {
                file: 2,
                recent: false,
                time: i64::MAX,
                path: vec![0xd800, 0xdc00],
            },
        ];
        assert_eq!(sorted(&values).unwrap_or_default(), vec![1, 2, 0]);
    }
    #[test]
    fn recent_precedes_even_max_time() {
        let a = Ranked {
            file: 0,
            recent: true,
            time: 0,
            path: vec![],
        };
        let b = Ranked {
            file: 1,
            recent: false,
            time: i64::MAX,
            path: vec![],
        };
        assert_eq!(compare(&a, &b), Ordering::Less);
    }
}
