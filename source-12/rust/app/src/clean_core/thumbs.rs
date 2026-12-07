use super::wire::*;
use std::collections::{HashMap, HashSet, VecDeque};

#[derive(Clone, Copy, Debug, PartialEq, Eq, Hash)]
struct Key(Item, u64, u64);
impl Key {
    fn disk(self) -> u64 {
        hash(&words(&[
            1,
            self.0.image,
            self.0.version,
            self.0.locator,
            self.1,
            self.2,
        ]))
    }
}
#[derive(Clone, Copy)]
struct Job {
    key: Key,
    generation: u64,
}
#[derive(Clone, Copy)]
struct Cached {
    frame: u64,
    bytes: u64,
    touch: u64,
}
#[derive(Clone)]
pub struct ThumbnailController {
    pub epoch: u64,
    revision: u64,
    next: u64,
    clock: u64,
    limit: u64,
    bytes: u64,
    span: Vec<Key>,
    allowance: usize,
    in_flight: HashMap<u64, Job>,
    cache: HashMap<Key, Cached>,
    retired: VecDeque<(u64, u64)>,
    failed: HashSet<Key>,
    view_sig: Option<u64>,
}
impl ThumbnailController {
    pub fn new(epoch: u64, limit: u64) -> Self {
        Self {
            epoch,
            revision: 0,
            next: 0,
            clock: 0,
            limit,
            bytes: 0,
            span: Vec::new(),
            allowance: 2,
            in_flight: HashMap::new(),
            cache: HashMap::new(),
            retired: VecDeque::new(),
            failed: HashSet::new(),
            view_sig: None,
        }
    }
    pub fn window(&mut self, p: Packet<'_>) -> Result<Vec<Cmd>> {
        if p.kind != 20 || p.count > 128 || p.body.len() != 56 + p.count * 24 {
            return Err(BAD_PACKET);
        }
        if p.rev < self.revision {
            return Err(STALE);
        }
        let direction = u64_at(p.body, 0)? as i64;
        let state = u64_at(p.body, 8)?;
        let size = u64_at(p.body, 16)?;
        let variant = u64_at(p.body, 24)?;
        let allowance = u64_at(p.body, 32)? as usize;
        let first = u64_at(p.body, 40)? as usize;
        let end = u64_at(p.body, 48)? as usize;
        if !(-1..=1).contains(&direction)
            || state > 2
            || !(16..=1024).contains(&size)
            || variant > 3
            || allowance > 8
            || first > end
            || end > p.count
        {
            return Err(BAD_PACKET);
        }
        let mut items = Vec::new();
        for i in 0..p.count {
            items.push(Key(Item::read(p.body, 56 + i * 24)?, size, variant));
        }
        let sig = hash(p.body) ^ p.rev;
        if self.view_sig != Some(sig) {
            self.failed.clear();
        }
        self.view_sig = Some(sig);
        self.revision = p.rev;
        self.allowance = allowance;
        self.span.clear();
        if direction < 0 {
            self.span.extend(items[first..end].iter().rev().copied());
        } else {
            self.span.extend_from_slice(&items[first..end]);
        }
        if state == 0 {
            if direction < 0 {
                self.span.extend(items[..first].iter().rev().copied());
            } else {
                self.span.extend_from_slice(&items[end..]);
            }
        }
        let mut used = HashSet::new();
        self.span.retain(|k| used.insert(*k));
        let admitted: HashSet<_> = self
            .span
            .iter()
            .copied()
            .filter(|k| !self.cache.contains_key(k) && !self.failed.contains(k))
            .take(self.allowance)
            .collect();
        let mut out = Vec::new();
        let mut cancel: Vec<_> = self
            .in_flight
            .iter()
            .filter(|(_, j)| !admitted.contains(&j.key))
            .map(|(&id, &j)| (id, j))
            .collect();
        cancel.sort_by_key(|c| c.0);
        for (id, j) in cancel {
            self.in_flight.remove(&id);
            out.push(command(CANCEL, id, j.key.0, 0, j.generation, 0));
        }
        for key in &self.span {
            if let Some(c) = self.cache.get_mut(key) {
                self.clock += 1;
                c.touch = self.clock;
                out.push(command(HIT, 0, key.0, c.frame, self.revision, key.disk()));
            }
        }
        self.schedule(&mut out);
        Ok(out)
    }
    fn schedule(&mut self, out: &mut Vec<Cmd>) {
        for &k in &self.span {
            if self.in_flight.len() >= self.allowance {
                break;
            }
            if self.cache.contains_key(&k)
                || self.failed.contains(&k)
                || self.in_flight.values().any(|j| j.key == k)
            {
                continue;
            }
            self.next += 1;
            self.in_flight.insert(
                self.next,
                Job {
                    key: k,
                    generation: self.revision,
                },
            );
            out.push(command(
                DECODE,
                self.next,
                k.0,
                k.disk(),
                self.revision,
                k.1 | (k.2 << 16),
            ));
        }
    }
    pub fn done(&mut self, batch: Vec<Completion>) -> Vec<Cmd> {
        let mut out = Vec::new();
        for r in batch {
            if self.retired.contains(&(r.job, r.frame)) {
                continue;
            }
            if self.retired.len() >= 256 {
                self.retired.pop_front();
            }
            self.retired.push_back((r.job, r.frame));
            let Some(j) = self
                .in_flight
                .get(&r.job)
                .copied()
                .filter(|j| j.key.0 == r.item && j.generation == r.generation)
            else {
                if r.frame != 0 {
                    out.push(command(DROP, r.job, r.item, r.frame, r.generation, 0));
                }
                continue;
            };
            self.in_flight.remove(&r.job);
            if r.status != 1 || r.bytes == 0 || r.bytes > self.limit {
                self.failed.insert(j.key);
                if r.frame != 0 {
                    out.push(command(DROP, r.job, r.item, r.frame, r.generation, 0));
                }
                continue;
            }
            self.clock += 1;
            self.bytes += r.bytes;
            if let Some(old) = self.cache.insert(
                j.key,
                Cached {
                    frame: r.frame,
                    bytes: r.bytes,
                    touch: self.clock,
                },
            ) {
                self.bytes -= old.bytes;
                out.push(command(DROP, 0, r.item, old.frame, r.generation, 0));
            }
            out.push(command(
                PRESENT,
                r.job,
                r.item,
                r.frame,
                r.generation,
                j.key.disk(),
            ));
            while self.bytes > self.limit {
                let Some((&k, &c)) = self.cache.iter().min_by_key(|(_, c)| c.touch) else {
                    break;
                };
                self.cache.remove(&k);
                self.bytes -= c.bytes;
                if self.span.contains(&k) {
                    self.failed.insert(k);
                }
                out.push(command(DROP, 0, k.0, c.frame, self.revision, 0));
            }
        }
        self.schedule(&mut out);
        out
    }
}
