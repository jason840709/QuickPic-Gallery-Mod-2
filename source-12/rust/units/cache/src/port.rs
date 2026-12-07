//! Faithful cache/map/ring transaction order from original com.alensw.b.a.a/c/d.
//! The monitor is supplied by the platform; the state mutex is never held over it
//! or over a callback. This kernel is not wired into the Android App yet.
use std::collections::HashMap;
use std::hash::Hash;
use std::sync::Mutex;

#[derive(Clone, Copy, Debug, Eq, Hash, PartialEq)]
pub struct NodeId(usize);
impl NodeId {
    pub fn index(self) -> usize {
        self.0
    }
}
#[derive(Clone, Copy, Debug, Eq, PartialEq)]
pub enum Error {
    NullPointer,
    Allocation,
    CorruptState,
    Monitor,
    Callback(u32),
}
pub type Result<T> = std::result::Result<T, Error>;
#[derive(Clone, Copy, Debug, Eq, PartialEq)]
pub enum Log {
    UnlinkedEntry,
    MissingEldest,
    NullEntry,
}
#[derive(Clone, Debug)]
pub struct Node<K> {
    pub key: Option<K>,
    pub previous: Option<NodeId>,
    pub next: Option<NodeId>,
}
struct State<K> {
    limit: i32,
    map: HashMap<K, NodeId>,
    nodes: Vec<Node<K>>,
}
impl<K> State<K> {
    fn node(&self, id: NodeId) -> Result<&Node<K>> {
        self.nodes.get(id.0).ok_or(Error::CorruptState)
    }
    fn node_mut(&mut self, id: NodeId) -> Result<&mut Node<K>> {
        self.nodes.get_mut(id.0).ok_or(Error::CorruptState)
    }
    fn insert(&mut self, id: NodeId) -> Result<()> {
        let head = NodeId(0);
        let tail = self.node(head)?.previous.ok_or(Error::CorruptState)?;
        self.node_mut(id)?.next = Some(head);
        self.node_mut(id)?.previous = Some(tail);
        self.node_mut(head)?.previous = Some(id);
        self.node_mut(tail)?.next = Some(id);
        Ok(())
    }
    fn unlink(&mut self, id: NodeId) -> Result<bool> {
        let linked = self.node(id)?.previous.is_some() && self.node(id)?.next.is_some();
        if linked {
            // Read each field at its original instruction point; aliases may mutate it.
            let previous = self.node(id)?.previous.ok_or(Error::CorruptState)?;
            let next = self.node(id)?.next;
            self.node_mut(previous)?.next = next;
            let next = self.node(id)?.next.ok_or(Error::CorruptState)?;
            let previous = self.node(id)?.previous;
            self.node_mut(next)?.previous = previous;
        }
        self.node_mut(id)?.previous = None;
        self.node_mut(id)?.next = None;
        Ok(linked)
    }
    fn eldest(&self) -> Result<Option<NodeId>> {
        let id = self.node(NodeId(0))?.next;
        Ok(if id == Some(NodeId(0)) { None } else { id })
    }
}
#[cfg(feature = "verification")]
pub struct Diagnostic<K> {
    pub capacity: i32,
    pub map: HashMap<K, NodeId>,
    pub nodes: Vec<Node<K>>,
}
/// K is an already-existing immutable key handle. Production keys must provide
/// allocation-free handle cloning and the original key equality/hash semantics.
pub struct Cache<K> {
    state: Mutex<State<K>>,
}
pub trait Effects<K: Clone + Eq + Hash> {
    fn enter_ring(&mut self) -> Result<()>;
    fn exit_ring(&mut self) -> Result<()>;
    fn evicted(&mut self, cache: &Cache<K>, node: NodeId) -> Result<()>;
    fn log(&mut self, kind: Log) -> Result<()>;
}
impl<K: Clone + Eq + Hash> Cache<K> {
    pub fn new(limit: i32) -> Result<Self> {
        let mut nodes = Vec::new();
        nodes.try_reserve(1).map_err(|_| Error::Allocation)?;
        nodes.push(Node {
            key: None,
            previous: Some(NodeId(0)),
            next: Some(NodeId(0)),
        });
        Ok(Self {
            state: Mutex::new(State {
                limit,
                map: HashMap::new(),
                nodes,
            }),
        })
    }
    fn with<T>(&self, f: impl FnOnce(&mut State<K>) -> Result<T>) -> Result<T> {
        let mut state = self.state.lock().map_err(|_| Error::CorruptState)?;
        f(&mut state)
    }
    fn ring<T, E: Effects<K>>(
        &self,
        effects: &mut E,
        f: impl FnOnce(&Self, &mut E) -> Result<T>,
    ) -> Result<T> {
        effects.enter_ring()?;
        let result = f(self, effects);
        let exit = effects.exit_ring();
        match result {
            Err(e) => Err(e),
            Ok(value) => {
                exit?;
                Ok(value)
            }
        }
    }
    pub fn create_node(&self) -> Result<NodeId> {
        self.with(|state| {
            state.nodes.try_reserve(1).map_err(|_| Error::Allocation)?;
            let id = NodeId(state.nodes.len());
            state.nodes.push(Node {
                key: None,
                previous: Some(id),
                next: Some(id),
            });
            Ok(id)
        })
    }
    pub fn size(&self) -> Result<i32> {
        self.with(|state| Ok(state.map.len().min(i32::MAX as usize) as i32))
    }
    pub fn capacity(&self, limit: i32) -> Result<()> {
        self.with(|state| {
            state.limit = limit;
            Ok(())
        })
    }
    pub fn put<E: Effects<K>>(
        &self,
        key: Option<K>,
        node: Option<NodeId>,
        effects: &mut E,
    ) -> Result<Option<NodeId>> {
        let node = node.ok_or(Error::NullPointer)?;
        self.with(|state| {
            state.node_mut(node)?.key = key.clone();
            Ok(())
        })?;
        self.ring(effects, |cache, _| cache.with(|state| state.insert(node)))?;
        let key = key.ok_or(Error::NullPointer)?;
        let old = self.with(|state| {
            if !state.map.contains_key(&key) {
                state.map.try_reserve(1).map_err(|_| Error::Allocation)?;
            }
            Ok(state.map.insert(key, node))
        })?;
        if let Some(old) = old {
            self.ring(effects, |cache, _| cache.with(|state| state.unlink(old)))?;
            self.with(|state| {
                state.node_mut(old)?.key = None;
                Ok(())
            })?;
            effects.evicted(self, old)?;
            return Ok(Some(old));
        }
        let oldest = self.ring(effects, |cache, _| {
            cache.with(|state| {
                let candidate = state.eldest()?;
                let remove = candidate.is_some() && state.map.len() as i64 > i64::from(state.limit);
                if remove && let Some(id) = candidate {
                    state.unlink(id)?;
                }
                Ok(if remove { candidate } else { None })
            })
        })?;
        if let Some(oldest) = oldest {
            self.remove_map_for_node(oldest)?;
            self.with(|state| {
                state.node_mut(oldest)?.key = None;
                Ok(())
            })?;
            effects.evicted(self, oldest)?;
        }
        Ok(None)
    }
    fn remove_map_for_node(&self, node: NodeId) -> Result<()> {
        self.with(|state| {
            let key = state.node(node)?.key.clone().ok_or(Error::NullPointer)?;
            state.map.remove(&key);
            Ok(())
        })
    }
    pub fn contains(&self, key: Option<&K>) -> Result<bool> {
        let key = key.ok_or(Error::NullPointer)?;
        self.with(|state| Ok(state.map.contains_key(key)))
    }
    pub fn get<E: Effects<K>>(&self, key: Option<&K>, effects: &mut E) -> Result<Option<NodeId>> {
        let key = key.ok_or(Error::NullPointer)?;
        let node = self.with(|state| Ok(state.map.get(key).copied()))?;
        if let Some(node) = node {
            self.ring(effects, |cache, effects| {
                if cache.with(|state| state.unlink(node))? {
                    cache.with(|state| state.insert(node))?;
                } else {
                    effects.log(Log::UnlinkedEntry)?;
                }
                Ok(())
            })?;
        }
        Ok(node)
    }
    pub fn poll<E: Effects<K>>(&self, effects: &mut E) -> Result<Option<NodeId>> {
        let node = self.ring(effects, |cache, _| {
            cache.with(|state| {
                let node = state.eldest()?;
                if let Some(node) = node {
                    state.unlink(node)?;
                }
                Ok(node)
            })
        })?;
        if let Some(node) = node {
            self.remove_map_for_node(node)?;
            self.with(|state| {
                state.node_mut(node)?.key = None;
                Ok(())
            })?;
            effects.evicted(self, node)?;
        }
        Ok(node)
    }
    pub fn trim<E: Effects<K>>(&self, target: i32, effects: &mut E) -> Result<()> {
        let mut remaining = self.size()?.wrapping_sub(target);
        loop {
            let next = remaining.wrapping_sub(1);
            if remaining <= 0 {
                return Ok(());
            }
            if self.poll(effects)?.is_none() {
                effects.log(Log::MissingEldest)?;
                return Ok(());
            }
            remaining = next;
        }
    }
    pub fn remove<E: Effects<K>>(
        &self,
        key: Option<&K>,
        effects: &mut E,
    ) -> Result<Option<NodeId>> {
        let key = key.ok_or(Error::NullPointer)?;
        let node = self.with(|state| Ok(state.map.remove(key)))?;
        if let Some(node) = node {
            self.ring(effects, |cache, _| cache.with(|state| state.unlink(node)))?;
            self.with(|state| {
                state.node_mut(node)?.key = None;
                Ok(())
            })?;
            effects.evicted(self, node)?;
        }
        Ok(node)
    }
    pub fn clear<E: Effects<K>>(&self, effects: &mut E) -> Result<()> {
        self.with(|state| {
            state.map.clear();
            Ok(())
        })?;
        self.ring(effects, |cache, effects| {
            let head = NodeId(0);
            let mut node = cache.with(|state| Ok(state.node(head)?.next))?;
            while node != Some(head) {
                let Some(current) = node else {
                    effects.log(Log::NullEntry)?;
                    break;
                };
                let next = cache.with(|state| Ok(state.node(current)?.next))?;
                cache.with(|state| {
                    let node = state.node_mut(current)?;
                    node.previous = None;
                    node.next = None;
                    node.key = None;
                    Ok(())
                })?;
                effects.evicted(cache, current)?;
                node = next;
            }
            cache.with(|state| {
                state.node_mut(head)?.previous = Some(head);
                state.node_mut(head)?.next = Some(head);
                Ok(())
            })
        })
    }
    #[cfg(feature = "verification")]
    pub fn diagnostic(&self) -> Result<Diagnostic<K>> {
        self.with(|state| {
            Ok(Diagnostic {
                capacity: state.limit,
                map: state.map.clone(),
                nodes: state.nodes.clone(),
            })
        })
    }
}
