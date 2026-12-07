use super::wire::*;
use crate::slideshow::{Cycle, sequential};
use std::{
    collections::{HashMap, VecDeque},
    sync::Arc,
};

pub const OPEN_READY: i32 = 1;
pub const SELECT: i32 = 2;
pub const TAP: i32 = 3;
pub const TURN: i32 = 4;
pub const DRAG_COMMIT: i32 = 5;
pub const SET_VIEWPORT: i32 = 6;
pub const SET_MODE: i32 = 7;
pub const TIMER: i32 = 8;
pub const RESULTS: i32 = 9;
pub const PAUSE: i32 = 10;
pub const RESUME: i32 = 11;
pub const TRIM: i32 = 12;
pub const SLIDE_CONFIG: i32 = 13;
pub const SLIDE_TIMER: i32 = 14;
pub const SLIDE_DRAWN: i32 = 15;
pub const DEADLINE: u64 = 20_000_000;
pub const TAP_OFF: u64 = 6;

#[derive(Clone)]
struct Slideshow {
    interval: u64,
    random: bool,
    cycle: Cycle,
    drawn: Option<(usize, u64)>,
    deadline: u64,
}

#[derive(Clone, Copy, Debug)]
struct Job {
    index: usize,
    generation: u64,
    quality: u64,
    prefetch: bool,
}
#[derive(Clone, Copy, Debug)]
struct Frame {
    index: usize,
    id: u64,
    quality: u64,
}
#[derive(Clone)]
pub struct ViewerSession {
    pub epoch: u64,
    pub revision: u64,
    pages: Arc<[Item]>,
    by_id: Arc<HashMap<u64, usize>>,
    desired: usize,
    visible: Option<Frame>,
    generation: u64,
    upgraded_generation: u64,
    next: u64,
    reverse: bool,
    layout: u64,
    reader: bool,
    mode: u64,
    width: u64,
    height: u64,
    direction: i32,
    paused: bool,
    jobs: HashMap<u64, Job>,
    warm: VecDeque<Frame>,
    retired: VecDeque<(u64, u64)>,
    timer: Option<u64>,
    slideshow: Option<Slideshow>,
}
pub fn tap(layout: u64, reverse: bool, x: u64, y: u64) -> i32 {
    let side = i32::from(x > 7000) - i32::from(x < 3000);
    let one_edge = || if y < 5000 { -1 } else { 1 };
    let dir = match layout {
        0 => side,
        1 if y >= 5000 => i32::from(x > 6666) - i32::from(x < 3333),
        2 if side < 0 => one_edge(),
        3 if side > 0 => one_edge(),
        4 if (3500..=6500).contains(&y) => side,
        5 => {
            let (col, row) = (x * 3 / 10_000, y * 3 / 10_000);
            match (col.min(2), row.min(2)) {
                (0, _) | (1, 0) => -1,
                (2, _) | (1, 2) => 1,
                _ => 0,
            }
        }
        _ => 0,
    };
    dir * if reverse { -1 } else { 1 }
}

impl ViewerSession {
    pub fn new(
        epoch: u64,
        revision: u64,
        pages: Vec<Item>,
        start: u64,
        settings: &[u64],
    ) -> Result<Self> {
        let by_id: HashMap<_, _> = pages
            .iter()
            .enumerate()
            .map(|(i, p)| (p.image, i))
            .collect();
        let desired = *by_id.get(&start).ok_or(STALE)?;
        let mut s = Self {
            epoch,
            revision,
            pages: pages.into(),
            by_id: Arc::new(by_id),
            desired,
            visible: None,
            generation: 0,
            upgraded_generation: 0,
            next: 0,
            reverse: false,
            layout: 0,
            reader: false,
            mode: 0,
            width: 0,
            height: 0,
            direction: 1,
            paused: false,
            jobs: HashMap::new(),
            warm: VecDeque::new(),
            retired: VecDeque::new(),
            timer: None,
            slideshow: None,
        };
        s.set_settings(settings)?;
        Ok(s)
    }
    fn set_settings(&mut self, w: &[u64]) -> Result<()> {
        if w.len() != 6
            || w[0] > 1
            || w[1] > 2
            || w[2] > TAP_OFF
            || w[3] > 1
            || !(1..=8192).contains(&w[4])
            || !(1..=8192).contains(&w[5])
        {
            return Err(BAD_PACKET);
        }
        self.reader = w[0] != 0;
        self.mode = w[1];
        self.layout = w[2];
        self.reverse = w[3] != 0;
        self.width = w[4];
        self.height = w[5];
        Ok(())
    }
    pub fn owns_job(&self, job: u64) -> bool {
        !self.paused
            && self
                .jobs
                .get(&job)
                .is_some_and(|j| j.generation == self.generation && matches!(j.quality, 2..=4))
    }
    fn item(&self, index: usize) -> Item {
        self.pages[index]
    }
    fn quality(&self) -> u64 {
        2 + self.mode
    }
    fn rank(q: u64) -> u64 {
        if q == 1 { 1 } else { 2 }
    }
    fn present(&mut self, f: Frame, out: &mut Vec<Cmd>) {
        if Self::rank(f.quality) > 1 {
            self.upgraded_generation = self.generation;
        }
        if let Some(old) = self.visible.replace(f)
            && old.id != f.id
            && !self.warm.iter().any(|z| z.id == old.id)
        {
            out.push(command(
                DROP,
                0,
                self.item(old.index),
                old.id,
                self.generation,
                0,
            ));
        }
        out.push(command(
            PRESENT,
            0,
            self.item(f.index),
            f.id,
            self.generation,
            (f.index as u64) << 8 | f.quality,
        ));
    }
    fn store(&mut self, f: Frame, out: &mut Vec<Cmd>) {
        if self.warm.iter().any(|v| v.id == f.id) {
            return;
        }
        self.warm.push_back(f);
        while self.warm.len() > 4 {
            let old = self.warm.pop_front().unwrap();
            if self.visible.is_none_or(|v| v.id != old.id) {
                out.push(command(
                    DROP,
                    0,
                    self.item(old.index),
                    old.id,
                    self.generation,
                    0,
                ));
            }
        }
    }
    fn cancel_all(&mut self, out: &mut Vec<Cmd>, keep: Option<usize>) {
        let mut jobs: Vec<_> = self.jobs.iter().map(|(&id, &j)| (id, j)).collect();
        jobs.sort_by_key(|x| x.0);
        for (id, j) in jobs {
            if keep == Some(j.index) && j.prefetch {
                continue;
            }
            self.jobs.remove(&id);
            out.push(command(CANCEL, id, self.item(j.index), 0, j.generation, 0));
        }
        self.timer = None;
    }
    fn send(&mut self, i: usize, quality: u64, prefetch: bool, out: &mut Vec<Cmd>) {
        if self
            .jobs
            .values()
            .any(|j| j.index == i && j.quality == quality)
        {
            return;
        }
        self.next += 1;
        self.jobs.insert(
            self.next,
            Job {
                index: i,
                quality,
                generation: self.generation,
                prefetch,
            },
        );
        out.push(command(
            DECODE,
            self.next,
            self.item(i),
            0,
            self.generation,
            quality | (u64::from(prefetch) << 8) | (self.width << 16) | (self.height << 32),
        ));
    }
    fn choose(&mut self, target: usize, now: u64, force: bool, out: &mut Vec<Cmd>) {
        if self.paused {
            return;
        }
        if !force && self.desired == target {
            return;
        }
        self.desired = target;
        self.generation += 1;
        if self.slideshow.is_some() {
            // A new target gets its interval after the full frame is actually drawn.
            // The later watchdog prevents an unreadable file from stalling the cycle.
            self.slide_wake(now.saturating_add(30_000_000_000), out);
        }
        self.cancel_all(
            out,
            if self.reader || force {
                None
            } else {
                Some(target)
            },
        );
        out.push(command(
            TARGET,
            0,
            self.item(target),
            0,
            self.generation,
            target as u64,
        ));
        if !force && self.visible.is_some_and(|f| f.index == target) {
            if !self.reader && self.visible.is_some_and(|f| f.quality == 1) {
                self.wake(now, out);
            }
            return;
        }
        if self.reader {
            self.send(target, self.quality(), false, out);
        } else {
            if !force
                && let Some(f) = self
                    .warm
                    .iter()
                    .rev()
                    .copied()
                    .filter(|f| f.index == target)
                    .max_by_key(|f| Self::rank(f.quality))
            {
                self.present(f, out);
            }
            if !self.visible.is_some_and(|v| v.index == target) {
                self.send(target, 1, false, out);
            }
            self.wake(now, out);
        }
    }
    fn wake(&mut self, now: u64, out: &mut Vec<Cmd>) {
        let time = now.saturating_add(DEADLINE);
        self.timer = Some(time);
        out.push(command(
            WAKE,
            0,
            self.item(self.desired),
            0,
            self.generation,
            time,
        ));
    }
    pub fn initial(&mut self, now: u64, hints: &[(Item, u64)]) -> Vec<Cmd> {
        let mut out = Vec::new();
        for &(item, id) in hints {
            if let Some(&index) = self.by_id.get(&item.image)
                && self.item(index) == item
            {
                self.store(
                    Frame {
                        index,
                        id,
                        quality: 1,
                    },
                    &mut out,
                );
            }
        }
        self.choose(self.desired, now, true, &mut out);
        // Initial open can present a known grid/preview frame in this same event.
        if !self.reader
            && let Some(f) = self
                .warm
                .iter()
                .rev()
                .copied()
                .find(|f| f.index == self.desired)
        {
            if let Some((&id, &j)) = self
                .jobs
                .iter()
                .find(|(_, j)| j.index == self.desired && j.quality == 1)
            {
                self.jobs.remove(&id);
                out.retain(|c| c.0[0] != DECODE || c.0[1] != id);
                let _ = j;
            }
            self.present(f, &mut out);
        }
        out
    }
    fn turn(&mut self, dir: i32, wrap: bool, now: u64, out: &mut Vec<Cmd>) {
        if dir == 0 {
            return;
        }
        self.direction = dir;
        let Some(i) =
            crate::local_reading::turn_index(self.desired, None, self.pages.len(), dir > 0, wrap)
        else {
            return;
        };
        self.choose(i, now, false, out);
    }

    fn slide_wake(&mut self, deadline: u64, out: &mut Vec<Cmd>) {
        let item = self.item(self.desired);
        if let Some(s) = &mut self.slideshow {
            s.deadline = deadline;
            out.push(command(SLIDE_WAKE, 0, item, 0, self.generation, deadline));
        }
    }

    fn slide_config(
        &mut self,
        now: u64,
        seconds: u64,
        random: u64,
        out: &mut Vec<Cmd>,
    ) -> Result<()> {
        if seconds > 86_400 || random > 1 {
            return Err(BAD_PACKET);
        }
        if seconds == 0 {
            self.slide_wake(0, out);
            self.slideshow = None;
        } else {
            let interval = seconds * 1_000_000_000;
            let s = self.slideshow.get_or_insert_with(|| Slideshow {
                interval,
                random: random != 0,
                cycle: Cycle::new(now ^ self.pages.len() as u64),
                drawn: None,
                deadline: 0,
            });
            if s.random != (random != 0) {
                s.cycle = Cycle::new(now);
            }
            s.random = random != 0;
            s.interval = interval;
            if !self.paused && self.pages.len() > 1 {
                self.slide_wake(now.saturating_add(interval), out);
            }
        }
        Ok(())
    }
    pub fn step(&mut self, event: i32, p: Packet<'_>) -> Result<Vec<Cmd>> {
        let mut out = Vec::new();
        if event == RESULTS {
            for r in Completion::batch(&p)? {
                self.complete(r, &mut out);
            }
            return Ok(out);
        }
        let n = match event {
            OPEN_READY | RESUME => 1,
            SELECT | TURN | DRAG_COMMIT | TIMER | SLIDE_TIMER => 2,
            TAP | SET_VIEWPORT | SLIDE_CONFIG | SLIDE_DRAWN => 3,
            SET_MODE => 7,
            PAUSE | TRIM => 0,
            _ => return Err(BAD_PACKET),
        };
        let w = p.words(22, n)?;
        let now = w.first().copied().unwrap_or(0);
        match event {
            OPEN_READY | RESUME => {
                self.paused = false;
                self.choose(self.desired, now, true, &mut out);
            }
            SELECT => {
                let i = *self.by_id.get(&w[1]).ok_or(STALE)?;
                self.choose(i, now, false, &mut out);
            }
            TAP => {
                if w[1] > 10_000 || w[2] > 10_000 {
                    return Err(BAD_PACKET);
                }
                self.turn(
                    tap(self.layout, self.reverse, w[1], w[2]),
                    true,
                    now,
                    &mut out,
                );
            }
            TURN | DRAG_COMMIT => {
                if w[1] != 1 && w[1] != u64::MAX {
                    return Err(BAD_PACKET);
                }
                self.turn(w[1] as i32, event == TURN, now, &mut out);
            }
            SET_VIEWPORT | SET_MODE => {
                let (w, changed) = if event == SET_MODE {
                    (
                        &w[1..],
                        self.reader != (w[1] != 0)
                            || self.mode != w[2]
                            || self.width != w[5]
                            || self.height != w[6],
                    )
                } else {
                    (
                        &[
                            self.reader as u64,
                            self.mode,
                            self.layout,
                            self.reverse as u64,
                            w[1],
                            w[2],
                        ][..],
                        self.width != w[1] || self.height != w[2],
                    )
                };
                self.set_settings(w)?;
                if changed {
                    self.trim(&mut out);
                    self.choose(self.desired, now, true, &mut out);
                }
            }
            TIMER => {
                if self.paused || self.generation != w[1] {
                    return Err(STALE);
                }
                if self.timer.is_some_and(|at| now >= at) {
                    self.timer = None;
                    if self.upgraded_generation != self.generation {
                        self.send(self.desired, self.quality(), false, &mut out);
                    }
                    if self.pages.len() > 1 {
                        let i = crate::ordinary_reader::adjacent(
                            self.desired,
                            self.pages.len(),
                            self.direction > 0,
                            true,
                        )
                        .unwrap();
                        if !self.warm.iter().any(|v| v.index == i) {
                            self.send(i, 1, true, &mut out);
                        }
                    }
                }
            }
            PAUSE => {
                self.paused = true;
                self.slide_wake(0, &mut out);
                self.cancel_all(&mut out, None);
            }
            TRIM => self.trim(&mut out),
            SLIDE_CONFIG => self.slide_config(now, w[1], w[2], &mut out)?,
            SLIDE_TIMER => {
                let current = self.desired as i32;
                let count = self.pages.len() as i32;
                if let Some(s) = &mut self.slideshow
                    && !self.paused
                    && s.deadline != 0
                    && s.deadline == w[1]
                    && now >= w[1]
                {
                    let target = if s.random {
                        // A manual turn may have visited the next queued random page.
                        let n = s.cycle.next(count, current, current).unwrap_or(current);
                        if n == current {
                            s.cycle.next(count, current, current).unwrap_or(current)
                        } else {
                            n
                        }
                    } else {
                        sequential(count, current, current, true)
                    };
                    if target != current && target >= 0 {
                        self.choose(target as usize, now, false, &mut out);
                    }
                }
            }
            SLIDE_DRAWN => {
                if let Some(s) = &mut self.slideshow
                    && !self.paused
                    && self.pages.len() > 1
                    && w[1] == self.desired as u64
                    && w[2] == self.generation
                    && s.drawn != Some((self.desired, self.generation))
                {
                    s.drawn = Some((self.desired, self.generation));
                    let next = now.saturating_add(s.interval);
                    self.slide_wake(next, &mut out);
                }
            }
            _ => unreachable!(),
        }
        Ok(out)
    }
    fn trim(&mut self, out: &mut Vec<Cmd>) {
        while let Some(f) = self.warm.pop_front() {
            if self.visible.is_none_or(|v| v.id != f.id) {
                out.push(command(
                    DROP,
                    0,
                    self.item(f.index),
                    f.id,
                    self.generation,
                    0,
                ));
            }
        }
    }
    fn complete(&mut self, r: Completion, out: &mut Vec<Cmd>) {
        if self.retired.contains(&(r.job, r.frame)) {
            return;
        }
        if self.retired.len() >= 256 {
            self.retired.pop_front();
        }
        self.retired.push_back((r.job, r.frame));
        let Some(j) = self
            .jobs
            .get(&r.job)
            .copied()
            .filter(|j| j.generation == r.generation && self.item(j.index) == r.item)
        else {
            if r.frame != 0 {
                out.push(command(DROP, r.job, r.item, r.frame, r.generation, 0));
            }
            return;
        };
        self.jobs.remove(&r.job);
        let quality = match (r.status, j.quality) {
            (1, 1) => 1,
            (1, 2..=4) => 2,
            (2, 3 | 4) => j.quality,
            (3, 3 | 4) if !self.reader => 5,
            (4, 2..=4) => 6,
            _ => 0,
        };
        if quality == 0 || self.paused || (!j.prefetch && j.generation != self.generation) {
            if r.frame != 0 {
                out.push(command(DROP, r.job, r.item, r.frame, r.generation, 0));
            }
            return;
        }
        let f = Frame {
            index: j.index,
            id: r.frame,
            quality,
        };
        // Prefetch only caches pixels, never starts an animation or mutates the visible identity.
        if f.quality == 1 {
            self.store(f, out);
        }
        if j.index == self.desired
            && (!self.reader || quality != 1)
            && !self
                .visible
                .is_some_and(|v| v.index == j.index && quality == 1 && Self::rank(v.quality) > 1)
        {
            self.present(f, out);
        }
    }
}
