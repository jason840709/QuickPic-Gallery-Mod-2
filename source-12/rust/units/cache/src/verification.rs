//! Fixture protocol only; expected results are never read by this module.
use crate::port::{Cache, Diagnostic, Effects, Error, Log, NodeId};
use serde_json::{Value, json};
use std::collections::{BTreeMap, HashMap};
use std::sync::Arc;
type Key = Arc<Vec<u16>>;
#[derive(Default)]
struct Context {
    keys: HashMap<String, Key>,
    labels: HashMap<NodeId, i32>,
    ids: BTreeMap<i32, NodeId>,
    actions: HashMap<i32, Value>,
    callbacks: Vec<Value>,
    logs: Vec<Log>,
    depth: u32,
}
fn encode(key: &str) -> Key {
    Arc::new(key.encode_utf16().collect())
}
fn decode(key: &Key) -> std::result::Result<String, Error> {
    String::from_utf16(key).map_err(|_| Error::CorruptState)
}
impl Context {
    fn key(&mut self, key: &str) -> Key {
        self.keys
            .entry(key.into())
            .or_insert_with(|| encode(key))
            .clone()
    }
    fn node(&mut self, cache: &Cache<Key>, label: i32) -> crate::port::Result<NodeId> {
        if let Some(id) = self.ids.get(&label) {
            return Ok(*id);
        }
        let id = cache.create_node()?;
        self.ids.insert(label, id);
        self.labels.insert(id, label);
        Ok(id)
    }
    fn label(&self, node: NodeId) -> crate::port::Result<i32> {
        if node.index() == 0 {
            return Ok(0);
        }
        self.labels.get(&node).copied().ok_or(Error::CorruptState)
    }
    fn reference(&self, node: Option<NodeId>) -> crate::port::Result<Value> {
        match node {
            None => Ok(Value::Null),
            Some(id) => Ok(json!(self.label(id)?)),
        }
    }
    fn snapshot(&self, cache: &Cache<Key>) -> crate::port::Result<Value> {
        let Diagnostic {
            capacity: limit,
            map,
            nodes,
        } = cache.diagnostic()?;
        let mut entries: Vec<_> = map.iter().collect();
        entries.sort_by(|(a, _), (b, _)| a.as_ref().cmp(b.as_ref()));
        let mut map_json = Vec::new();
        for (key, id) in entries {
            map_json.push(json!([decode(key)?, self.label(*id)?]));
        }
        let mut node_json = Vec::new();
        for (label, id) in &self.ids {
            let n = nodes.get(id.index()).ok_or(Error::CorruptState)?;
            node_json.push(json!({"id":label,"key":n.key.as_ref().map(decode).transpose()?,"prev":self.reference(n.previous)?,"next":self.reference(n.next)?}));
        }
        let head = nodes.first().ok_or(Error::CorruptState)?;
        Ok(
            json!({"capacity":limit,"size":cache.size()?,"map":map_json,"head_next":self.reference(head.next)?,"head_prev":self.reference(head.previous)?,"nodes":node_json}),
        )
    }
}
impl Effects<Key> for Context {
    fn enter_ring(&mut self) -> crate::port::Result<()> {
        self.depth = self.depth.checked_add(1).ok_or(Error::Monitor)?;
        Ok(())
    }
    fn exit_ring(&mut self) -> crate::port::Result<()> {
        self.depth = self.depth.checked_sub(1).ok_or(Error::Monitor)?;
        Ok(())
    }
    fn log(&mut self, kind: Log) -> crate::port::Result<()> {
        self.logs.push(kind);
        Ok(())
    }
    fn evicted(&mut self, cache: &Cache<Key>, node: NodeId) -> crate::port::Result<()> {
        let label = self.label(node)?;
        let Diagnostic { nodes, .. } = cache.diagnostic()?;
        let key = nodes
            .get(node.index())
            .ok_or(Error::CorruptState)?
            .key
            .as_ref()
            .map(decode)
            .transpose()?;
        self.callbacks.push(json!({"node":label,"key":key,"map_size":cache.size()?,"ring_monitor_held":self.depth>0}));
        if let Some(action) = self.actions.remove(&label) {
            match action.get("op").and_then(Value::as_str) {
                Some("throw") => return Err(Error::Callback(1)),
                Some("put") => {
                    let key = self.key(
                        action
                            .get("key")
                            .and_then(Value::as_str)
                            .ok_or(Error::CorruptState)?,
                    );
                    let label = action
                        .get("node")
                        .and_then(Value::as_i64)
                        .ok_or(Error::CorruptState)? as i32;
                    let id = self.node(cache, label)?;
                    cache.put(Some(key), Some(id), self)?;
                }
                Some("clear") => cache.clear(self)?,
                Some("get") => {
                    let key = self.key(
                        action
                            .get("key")
                            .and_then(Value::as_str)
                            .ok_or(Error::CorruptState)?,
                    );
                    cache.get(Some(&key), self)?;
                }
                _ => return Err(Error::CorruptState),
            }
        }
        Ok(())
    }
}
fn number(op: &Value, key: &str) -> std::result::Result<i32, String> {
    let n = op
        .get(key)
        .and_then(Value::as_i64)
        .ok_or_else(|| format!("missing input {key}"))?;
    i32::try_from(n).map_err(|_| format!("input {key} outside Java int"))
}
fn core_error(e: Error) -> String {
    format!("cache fixture invariant failed: {e:?}")
}
pub fn trace(input: &Value) -> std::result::Result<Value, String> {
    let capacity = number(input, "capacity")?;
    let cache = Cache::<Key>::new(capacity).map_err(core_error)?;
    let mut context = Context::default();
    let mut results = Vec::new();
    let operations = input
        .get("ops")
        .and_then(Value::as_array)
        .ok_or("missing ops")?;
    for (index, op) in operations.iter().enumerate() {
        let name = op.get("op").and_then(Value::as_str).ok_or("missing op")?;
        let key = op
            .get("key")
            .and_then(Value::as_str)
            .map(|s| context.key(s));
        let before = context.callbacks.len();
        let outcome: crate::port::Result<Value> = match name {
            "put" => {
                let label = op.get("node").and_then(Value::as_i64).unwrap_or(0);
                let node = if label == 0 {
                    None
                } else {
                    Some(
                        context
                            .node(
                                &cache,
                                i32::try_from(label).map_err(|_| "node outside Java int")?,
                            )
                            .map_err(core_error)?,
                    )
                };
                cache
                    .put(key, node, &mut context)
                    .and_then(|node| context.reference(node))
            }
            "get" => cache
                .get(key.as_ref(), &mut context)
                .and_then(|node| context.reference(node)),
            "remove" => cache
                .remove(key.as_ref(), &mut context)
                .and_then(|node| context.reference(node)),
            "poll" => cache
                .poll(&mut context)
                .and_then(|node| context.reference(node)),
            "contains" => cache.contains(key.as_ref()).map(Value::Bool),
            "capacity" => cache.capacity(number(op, "number")?).map(|()| Value::Null),
            "trim" => cache
                .trim(number(op, "number")?, &mut context)
                .map(|()| Value::Null),
            "clear" => cache.clear(&mut context).map(|()| Value::Null),
            "on_evict" => {
                context.actions.insert(
                    number(op, "node")?,
                    op.get("action").ok_or("missing callback action")?.clone(),
                );
                Ok(Value::Null)
            }
            _ => return Err(format!("unsupported fixture operation {name}")),
        };
        let mut row = json!({"index":index});
        match outcome {
            Ok(value) => {
                row["returned"] = value;
                row["error"] = Value::Null;
            }
            Err(Error::NullPointer) => {
                row["error"] = json!("java.lang.NullPointerException");
                row["marker_identity"] = Value::Bool(false);
            }
            Err(Error::Callback(1)) => {
                row["error"] = json!("org.quickpic.cacheprobe.CacheSuite$EvictionFault");
                row["marker_identity"] = Value::Bool(true);
            }
            Err(error) => return Err(core_error(error)),
        }
        row["callbacks"] = json!(context.callbacks[before..]);
        row["state"] = context.snapshot(&cache).map_err(core_error)?;
        results.push(row);
        if context.depth != 0 {
            return Err("ring monitor depth leaked".into());
        }
    }
    Ok(json!({"input":input,"results":results}))
}

#[cfg(test)]
mod tests {
    #[test]
    fn all_actual_original_art_programs_match() -> Result<(), Box<dyn std::error::Error>> {
        let original = include_str!("../verification/original-art-api29/captured-cases.jsonl");
        let mut count = 0;
        for line in original.lines() {
            let expected: serde_json::Value = serde_json::from_str(line)?;
            let actual = super::trace(&expected["input"])?;
            assert_eq!(
                actual, expected,
                "actual original ART program {}",
                expected["input"]["id"]
            );
            count += 1;
        }
        assert_eq!(count, 12);
        Ok(())
    }
}
