use super::wire::*;
use quickpic_date_sort::port::date_order;
use quickpic_scan_priority::port::{Ranked, sorted};
use std::{
    collections::{BTreeMap, HashMap, HashSet},
    fs,
    io::{Read, Write},
    path::PathBuf,
};

const ROW: usize = 80;
const MAX_ROWS: usize = 100_000;
const MAX_INDEX: u64 = 32 * 1024 * 1024;
const MAX_STRING: usize = 16_384;
const SNAP: &[u8; 8] = b"QPCIDX01";

#[derive(Clone, Debug, PartialEq, Eq)]
pub struct Row {
    pub item: Item,
    pub album: u64,
    pub modified: i64,
    pub created: i64,
    pub title: String,
    pub folder: String,
    pub uri: String,
    pub mime: String,
}
fn strings(b: &[u8], fixed: usize, i: usize) -> Result<String> {
    let start = u32_at(b, i)? as usize;
    let n = u32_at(b, i + 4)? as usize;
    if start < fixed || n > MAX_STRING {
        return Err(BAD_PACKET);
    }
    let s = b
        .get(start..start.checked_add(n).ok_or(BAD_PACKET)?)
        .ok_or(BAD_PACKET)?;
    Ok(std::str::from_utf8(s).map_err(|_| BAD_PACKET)?.into())
}
pub fn read_rows(p: &Packet<'_>) -> Result<Vec<Row>> {
    if p.count > 128 || p.body.len() < p.count * ROW {
        return Err(BAD_PACKET);
    }
    let fixed = p.count * ROW;
    let mut cursor = fixed;
    let mut result = Vec::with_capacity(p.count);
    for i in (0..fixed).step_by(ROW) {
        for j in (i + 48..i + 80).step_by(8) {
            if u32_at(p.body, j)? as usize != cursor {
                return Err(BAD_PACKET);
            }
            cursor = cursor
                .checked_add(u32_at(p.body, j + 4)? as usize)
                .ok_or(BAD_PACKET)?;
        }
        let r = Row {
            item: Item::read(p.body, i)?,
            album: u64_at(p.body, i + 24)?,
            modified: u64_at(p.body, i + 32)? as i64,
            created: u64_at(p.body, i + 40)? as i64,
            title: strings(p.body, fixed, i + 48)?,
            folder: strings(p.body, fixed, i + 56)?,
            uri: strings(p.body, fixed, i + 64)?,
            mime: strings(p.body, fixed, i + 72)?,
        };
        if r.album == 0
            || r.title.is_empty()
            || !(r.uri.starts_with("content://")
                || r.uri.starts_with("file://")
                || super::local_source::is_volume_location(&r.uri))
        {
            return Err(BAD_PACKET);
        }
        result.push(r);
    }
    if cursor != p.body.len() {
        return Err(BAD_PACKET);
    }
    Ok(result)
}
pub fn pack_rows(rows: &[&Row], prefix: &[u8]) -> Vec<u8> {
    let mut out = Vec::new();
    out.extend_from_slice(prefix);
    let mut text = Vec::new();
    let base = rows.len() * ROW;
    for r in rows {
        for v in [
            r.item.image,
            r.item.version,
            r.item.locator,
            r.album,
            r.modified as u64,
            r.created as u64,
        ] {
            push(&mut out, v);
        }
        for s in [&r.title, &r.folder, &r.uri, &r.mime] {
            push32(&mut out, (base + text.len()) as u32);
            push32(&mut out, s.len() as u32);
            text.extend_from_slice(s.as_bytes());
        }
    }
    out.extend(text);
    out
}
fn date(r: &Row) -> i64 {
    r.created.max(r.modified)
}
fn comparer(
    a: &Row,
    b: &Row,
    sort: u64,
    folders: bool,
    dates: Option<(i64, i64)>,
) -> std::cmp::Ordering {
    let order = sort & 7;
    let name = || {
        let (a, b) = if folders {
            (&a.folder, &b.folder)
        } else {
            (&a.title, &b.title)
        };
        a.to_lowercase()
            .cmp(&b.to_lowercase())
            .then_with(|| a.cmp(b))
    };
    (if (1..=2).contains(&order) {
        let n = name();
        if order == 2 { n.reverse() } else { n }
    } else {
        let field = |r: &Row| match order {
            3 | 4 => r.created,
            5 | 6 => r.modified,
            _ => date(r),
        };
        let (a_date, b_date) = dates.unwrap_or_else(|| (field(a), field(b)));
        (a_date <= 0)
            .cmp(&(b_date <= 0))
            .then_with(|| {
                let d = date_order(a_date, b_date).cmp(&0);
                if matches!(order, 4 | 6) {
                    d
                } else {
                    d.reverse()
                }
            })
            .then_with(name)
    })
    .then_with(|| {
        if folders {
            a.album.cmp(&b.album)
        } else {
            a.item.image.cmp(&b.item.image)
        }
    })
}

pub struct LibrarySession {
    pub epoch: u64,
    pub revision: u64,
    pub seq: u64,
    pub closed: bool,
    scope: u64,
    rows: HashMap<u64, Row>,
    groups: HashMap<u64, HashSet<u64>>,
    old_at_start: HashSet<u64>,
    scan: Option<u64>,
    file: PathBuf,
    album: u64,
    sort: u64,
    cursor: usize,
    projection: Option<Vec<u64>>,
    pending: bool,
    baseline: bool,
    discovery_clock: u64,
    arrivals: HashMap<u64, u64>,
}
impl LibrarySession {
    pub fn new(path: PathBuf, scope: u64) -> Self {
        Self {
            scope,
            file: path,
            epoch: 1,
            revision: 1,
            seq: 0,
            closed: false,
            pending: true,
            rows: HashMap::new(),
            groups: HashMap::new(),
            old_at_start: HashSet::new(),
            scan: None,
            album: 0,
            sort: 0,
            cursor: 0,
            projection: None,
            baseline: false,
            discovery_clock: 0,
            arrivals: HashMap::new(),
        }
    }
    fn dirty(&mut self) {
        self.revision += 1;
        self.cursor = 0;
        self.projection = None;
        self.pending = true;
    }
    fn remove(&mut self, id: u64) {
        if let Some(r) = self.rows.remove(&id) {
            if let Some(g) = self.groups.get_mut(&r.album) {
                g.remove(&id);
                if g.is_empty() {
                    self.groups.remove(&r.album);
                }
            }
        }
    }
    fn insert(&mut self, r: Row) {
        if self
            .rows
            .get(&r.item.image)
            .is_some_and(|old| old.album != r.album)
        {
            self.remove(r.item.image);
        }
        self.groups.entry(r.album).or_default().insert(r.item.image);
        self.rows.insert(r.item.image, r);
    }
    fn project(&self, album: u64) -> Vec<u64> {
        let mut dates = HashMap::new();
        let mut ids: Vec<u64> = if album == 0 {
            self.groups
                .iter()
                .filter_map(|(&id, g)| {
                    let mut cover = None;
                    let mut newest = 0;
                    for &i in g {
                        let row = &self.rows[&i];
                        newest = newest.max(match self.sort & 7 {
                            3 | 4 => row.created,
                            5 | 6 => row.modified,
                            _ => date(row),
                        });
                        if cover
                            .is_none_or(|k| comparer(row, &self.rows[&k], 0, false, None).is_lt())
                        {
                            cover = Some(i);
                        }
                    }
                    dates.insert(id, newest);
                    cover
                })
                .collect()
        } else {
            self.groups
                .get(&album)
                .into_iter()
                .flatten()
                .copied()
                .collect()
        };
        ids.sort_unstable_by(|a, b| {
            let (a, b) = (&self.rows[a], &self.rows[b]);
            let priority = if album == 0 && self.sort & 8 != 0 {
                self.arrivals
                    .get(&b.album)
                    .copied()
                    .unwrap_or(0)
                    .cmp(&self.arrivals.get(&a.album).copied().unwrap_or(0))
            } else {
                std::cmp::Ordering::Equal
            };
            priority.then_with(|| {
                comparer(
                    a,
                    b,
                    self.sort,
                    album == 0,
                    (album == 0).then(|| (dates[&a.album], dates[&b.album])),
                )
            })
        });
        ids
    }
    pub fn pages(&self, album: u64, rev: u64) -> Result<Vec<Item>> {
        if self.revision != rev || album == 0 {
            return Err(STALE);
        }
        Ok(self
            .project(album)
            .into_iter()
            .filter(|i| self.rows[i].mime.starts_with("image/"))
            .map(|i| self.rows[&i].item)
            .collect())
    }
    pub fn submit(&mut self, p: Packet<'_>) -> Result<()> {
        if self.closed {
            return Err(CLOSED);
        }
        match p.kind {
            1 | 2 => {
                let w = p.words(p.kind, 2)?;
                if w[0] == 0 || w[1] > 1 || p.seq == 0 || self.scan.is_some_and(|old| p.seq <= old)
                {
                    return Err(BAD_PACKET);
                }
                if w[0] != self.scope || p.kind == 2 {
                    self.rows.clear();
                    self.groups.clear();
                    self.arrivals.clear();
                    self.baseline = false;
                    self.discovery_clock = 0;
                    self.scope = w[0];
                    self.epoch += 1;
                }
                if self.rows.is_empty()
                    && w[1] == 1
                    && let Ok((rows, arrivals, clock)) = self.restore()
                {
                    for r in rows {
                        self.insert(r);
                    }
                    self.arrivals = arrivals;
                    self.baseline = true;
                    self.discovery_clock = clock;
                }
                if self.baseline {
                    self.discovery_clock = self.discovery_clock.saturating_add(1);
                }
                self.old_at_start = self.rows.keys().copied().collect();
                self.scan = Some(p.seq);
                self.dirty();
            }
            3 | 7 => {
                if self.scan != Some(p.seq) {
                    return Err(STALE);
                }
                let mut rows = read_rows(&p)?;
                for row in &mut rows {
                    super::local_source::normalize(row, &self.file)?;
                }
                let mut fresh = HashSet::new();
                for r in &rows {
                    if !fresh.insert(r.item.image)
                        || self
                            .rows
                            .get(&r.item.image)
                            .is_some_and(|old| old.uri != r.uri)
                    {
                        return Err(BAD_PACKET);
                    }
                }
                let added = fresh.iter().filter(|i| !self.rows.contains_key(i)).count();
                if self.rows.len() + added > MAX_ROWS {
                    return Err(UNSUPPORTED);
                }
                // Scan priority orders the bounded incoming folder work, independently of the display sort.
                let ranked: Vec<_> = rows
                    .iter()
                    .enumerate()
                    .map(|(i, r)| {
                        Ok(Ranked {
                            file: i,
                            recent: !self.groups.contains_key(&r.album),
                            time: date(r),
                            path: quickpic_dates::port::utf16(&r.folder).map_err(|_| IO_ERROR)?,
                        })
                    })
                    .collect::<Result<_>>()?;
                let ordering = sorted(&ranked).map_err(|_| IO_ERROR)?;
                let mut rows: Vec<_> = rows.into_iter().map(Some).collect();
                let mut changed = false;
                for i in ordering {
                    let r = rows[i].take().expect("priority permutation");
                    self.old_at_start.remove(&r.item.image);
                    if self.rows.get(&r.item.image) != Some(&r) {
                        if self.baseline && !self.groups.contains_key(&r.album) {
                            self.arrivals.insert(r.album, self.discovery_clock);
                        }
                        self.insert(r);
                        changed = true;
                    }
                }
                if changed {
                    self.dirty();
                }
            }
            4 | 6 => {
                p.words(p.kind, 0)?;
                if self.scan != Some(p.seq) {
                    return Err(STALE);
                }
                self.scan = None;
                if p.kind == 4 {
                    let gone = std::mem::take(&mut self.old_at_start);
                    if !gone.is_empty() {
                        for id in gone {
                            self.remove(id);
                        }
                        self.dirty();
                    }
                    self.baseline = true;
                    self.arrivals
                        .retain(|album, _| self.groups.contains_key(album));
                    self.persist()?;
                } else {
                    self.old_at_start.clear();
                }
            }
            5 => {
                let w = p.words(5, 2)?;
                if w[1] > 14 || w[1] == 7 {
                    return Err(BAD_PACKET);
                }
                self.album = w[0];
                self.sort = w[1];
                self.dirty();
            }
            9 => {
                if p.count != 0 || p.body.len() < 20 || p.body.len() > MAX_STRING * 2 + 20 {
                    return Err(BAD_PACKET);
                }
                let album = u64_at(p.body, 0)?;
                let image = u64_at(p.body, 8)?;
                let len = u32_at(p.body, 16)? as usize;
                let end = 20_usize.checked_add(len).ok_or(BAD_PACKET)?;
                let exact = std::str::from_utf8(p.body.get(20..end).ok_or(BAD_PACKET)?)
                    .map_err(|_| BAD_PACKET)?;
                let prefix = std::str::from_utf8(&p.body[end..]).map_err(|_| BAD_PACKET)?;
                if exact.is_empty()
                    || (!prefix.is_empty() && !(prefix.ends_with('/') || prefix.ends_with("%2F")))
                {
                    return Err(BAD_PACKET);
                }
                let mut gone = HashSet::new();
                if self.rows.get(&image).is_some_and(|row| row.uri == exact) {
                    gone.insert(image);
                }
                if let Some(group) = self.groups.get(&album) {
                    gone.extend(group);
                }
                if !prefix.is_empty() {
                    gone.extend(self.rows.iter().filter_map(|(id, row)| {
                        row.uri.starts_with(prefix).then_some(*id)
                    }));
                }
                if !gone.is_empty() {
                    for id in gone {
                        self.old_at_start.remove(&id);
                        self.remove(id);
                    }
                    self.arrivals.retain(|id, _| self.groups.contains_key(id));
                    self.dirty();
                }
            }
            14 => {
                p.words(14, 0)?;
                if self.baseline && !self.file.as_os_str().is_empty() {
                    self.persist()?;
                }
            }
            _ => return Err(BAD_PACKET),
        }
        Ok(())
    }
    pub fn poll(&mut self, after: u64, out: &mut [u8]) -> i32 {
        if self.closed {
            return CLOSED;
        }
        if after != self.seq {
            return STALE;
        }
        if !self.pending {
            return EMPTY;
        }
        if self.projection.is_none() {
            self.projection = Some(self.project(self.album));
        }
        let ids = self.projection.as_ref().unwrap();
        let mut rows = Vec::new();
        let mut n = HEADER + 24;
        for id in ids.iter().skip(self.cursor).take(128) {
            let r = &self.rows[id];
            let size = ROW + r.title.len() + r.folder.len() + r.uri.len() + r.mime.len();
            if !rows.is_empty() && n + size > 65536 {
                break;
            }
            n += size;
            rows.push(r);
        }
        let next = self.cursor + rows.len();
        let body = pack_rows(
            &rows,
            &words(&[ids.len() as u64, self.cursor as u64, next as u64]),
        );
        let code = output(
            out,
            if self.album == 0 { 30 } else { 31 },
            rows.len(),
            self.seq + 1,
            self.revision,
            &body,
        );
        if code != OK {
            return code;
        }
        self.seq += 1;
        self.cursor = next;
        self.pending = next < ids.len();
        if self.pending { MORE } else { OK }
    }
    fn restore(&self) -> Result<(Vec<Row>, HashMap<u64, u64>, u64)> {
        let f = fs::File::open(&self.file).map_err(|_| IO_ERROR)?;
        let mut b = Vec::new();
        f.take(MAX_INDEX + 1)
            .read_to_end(&mut b)
            .map_err(|_| IO_ERROR)?;
        if !(32..=MAX_INDEX as usize).contains(&b.len())
            || &b[..8] != SNAP
            || u64_at(&b, 8)? != self.scope
            || u64_at(&b, 16)? != b.len() as u64
            || u64_at(&b, 24)? != hash(&b[32..])
        {
            return Err(BAD_PACKET);
        }
        let mut out = Vec::new();
        let mut ids = HashSet::new();
        let mut arrivals = HashMap::new();
        let mut clock = 0;
        let mut i = 32;
        while i < b.len() {
            let len = u32_at(&b, i + 8)? as usize;
            let end = i.checked_add(len).ok_or(BAD_PACKET)?;
            let p = Packet::read(b.get(i..end).ok_or(BAD_PACKET)?)?;
            if p.kind == 8 {
                if p.count > 128 || p.body.len() != p.count * 16 {
                    return Err(BAD_PACKET);
                }
                clock = clock.max(p.seq);
                for pair in p.body.chunks_exact(16) {
                    let (group, generation) = (u64_at(pair, 0)?, u64_at(pair, 8)?);
                    if generation == 0
                        || generation > clock
                        || arrivals.insert(group, generation).is_some()
                        || arrivals.len() > MAX_ROWS
                    {
                        return Err(BAD_PACKET);
                    }
                }
                i = end;
                continue;
            }
            if p.kind != 3 || p.count == 0 {
                return Err(BAD_PACKET);
            }
            for r in read_rows(&p)? {
                if !ids.insert(r.item.image) || out.len() == MAX_ROWS {
                    return Err(BAD_PACKET);
                }
                out.push(r);
            }
            i = end;
        }
        Ok((out, arrivals, clock))
    }
    fn persist(&self) -> Result<()> {
        if self.file.as_os_str().is_empty() {
            return Ok(());
        }
        let rows: BTreeMap<_, _> = self.rows.iter().collect();
        let mut data = vec![0; 32];
        let all: Vec<_> = rows.into_values().collect();
        for batch in all.chunks(64) {
            let body = pack_rows(batch, &[]);
            let start = data.len();
            let end = start + HEADER + body.len();
            if end > MAX_INDEX as usize {
                return Err(UNSUPPORTED);
            }
            data.resize(end, 0);
            if output(&mut data[start..], 3, batch.len(), 0, 0, &body) != OK {
                return Err(IO_ERROR);
            }
        }
        let arrivals: BTreeMap<_, _> = self.arrivals.iter().collect();
        let mut arrivals: Vec<_> = arrivals.into_iter().collect();
        if arrivals.is_empty() && self.discovery_clock > 0 {
            let start = data.len();
            data.resize(start + HEADER, 0);
            if output(&mut data[start..], 8, 0, self.discovery_clock, 0, &[]) != OK {
                return Err(IO_ERROR);
            }
        }
        for batch in arrivals.chunks_mut(128) {
            let mut body = Vec::with_capacity(batch.len() * 16);
            for (&group, &generation) in batch.iter().copied() {
                push(&mut body, group);
                push(&mut body, generation);
            }
            let start = data.len();
            if start + HEADER + body.len() > MAX_INDEX as usize {
                return Err(UNSUPPORTED);
            }
            data.resize(start + HEADER + body.len(), 0);
            if output(
                &mut data[start..],
                8,
                batch.len(),
                self.discovery_clock,
                0,
                &body,
            ) != OK
            {
                return Err(IO_ERROR);
            }
        }
        let n = data.len() as u64;
        let checksum = hash(&data[32..]);
        data[..8].copy_from_slice(SNAP);
        data[8..16].copy_from_slice(&self.scope.to_le_bytes());
        data[16..24].copy_from_slice(&n.to_le_bytes());
        data[24..32].copy_from_slice(&checksum.to_le_bytes());
        let stage = self.file.with_extension("stage");
        let mut f = fs::File::create(&stage).map_err(|_| IO_ERROR)?;
        f.write_all(&data)
            .and_then(|_| f.sync_all())
            .map_err(|_| IO_ERROR)?;
        fs::rename(stage, &self.file).map_err(|_| IO_ERROR)
    }
}
