//! Original ReaderMode page transactions, exercised as one deterministic host scenario.
//! Transaction decisions use explicit effects; verification/fixture.rs owns all test arenas/queues.
//! This is still a host model; the production StateStore/Throwable boundary is designed separately.
//! No decoder, scanner, image I/O, paging policy or production caller is replaced here.
#![forbid(unsafe_code)]

#[path = "../verification/fixture.rs"]
mod fixture;
use fixture::Reader;
type Uri = Option<String>;
type Step<T> = Result<T, Failure>;
#[derive(Clone, Copy, PartialEq, Eq)]
enum Kind {
    Runtime,
    Checked,
    Error,
}
#[derive(Clone)]
struct Failure {
    class: &'static str,
    message: String,
    kind: Kind,
}
impl Failure {
    fn runtime(class: &'static str, message: impl Into<String>) -> Self {
        Self {
            class,
            message: message.into(),
            kind: Kind::Runtime,
        }
    }
    fn state(message: &str) -> Self {
        Self::runtime("IllegalStateException", message)
    }
    fn error(message: &str) -> Self {
        Self {
            class: "AssertionError",
            message: message.into(),
            kind: Kind::Error,
        }
    }
}
#[derive(Clone)]
enum Picture {
    Frame(usize),
    Null,
    Other,
}
#[derive(Clone)]
enum Callback {
    Pending(usize),
    Watch(usize),
}

// Virtual effects only. A real Android adapter, threading and ownership contract remain unimplemented.
trait Observation {
    fn log(&mut self, line: String);
}
trait Host {
    fn context(&mut self) -> bool;
    fn enabled(&mut self) -> bool;
    fn active(&mut self) -> bool;
    fn index(&mut self) -> i32;
    fn count(&mut self) -> i32;
    fn uri(&mut self, index: i32) -> Uri;
    fn image(&mut self, index: i32) -> bool;
    fn cancel_legacy(&mut self);
    fn load(&mut self, index: i32, handler: usize) -> Step<Option<usize>>;
    // The fixture's Host.readerCommit has a controlled reentrant call before its effect/throw.
    fn commit_begin(&mut self, frame: usize, index: i32) -> bool;
    fn commit_finish(&mut self, frame: usize, index: i32) -> Step<()>;
    fn slideshow(&mut self) -> bool;
    fn slide_ready(&mut self) -> bool;
    fn stop_slideshow(&mut self);
    fn show_failure(&mut self);
}
trait Frame {
    fn frame_ready(&mut self, frame: usize) -> Step<bool>;
    fn frame_uri(&mut self, frame: usize) -> Step<Uri>;
    fn frame_release(&mut self, frame: usize) -> Step<()>;
}
trait Futures {
    fn future_cancel(&mut self, future: usize) -> Step<()>;
    fn future_done(&mut self, future: usize) -> Step<bool>;
    fn future_get(&mut self, future: usize) -> Step<()>;
}
trait WeakHost {
    fn weak_host(&mut self) -> usize;
    fn host_present(&self, token: usize) -> bool;
    fn clear_host(&mut self, token: usize);
}
trait Queue {
    fn handler(&mut self, callback: bool) -> usize;
    fn post(&mut self, handler: usize, callback: Callback, delay: i64);
    fn remove_callbacks(&mut self, handler: usize);
}
trait Environment: Host + Frame + Futures + WeakHost + Queue + Observation {}
impl<T: Host + Frame + Futures + WeakHost + Queue + Observation> Environment for T {}

struct State {
    host: usize,
    visible: Uri,
    pending: Option<usize>,
    committing: bool,
    slide_generation: i64,
}
struct Pending {
    state: usize,
    index: i32,
    base_index: i32,
    target: Uri,
    base_uri: Uri,
    handler: usize,
    future: Option<usize>,
    completion_seen: bool,
}
struct Watch {
    state: usize,
    generation: i64,
    handler: usize,
    future: usize,
    completion_seen: bool,
}

fn same(left: &Uri, right: &Uri) -> bool {
    left.is_some() && left == right
}
impl<E: Environment> Reader<E> {
    fn ready(&mut self) -> bool {
        self.env.active() && self.env.context() && self.env.enabled()
    }
    // ReaderMode.java:66-85, including the pending-before-current-image ordering.
    fn before_display(&mut self, picture: Picture) -> Step<bool> {
        if !self.ready() {
            self.cancel()?;
            return Ok(false);
        }
        let state = self.state();
        if self.states[state].committing {
            return Ok(false);
        }
        if self.states[state].pending.is_some() {
            return Ok(true);
        }
        if !self.env.image(-1) {
            self.cancel()?;
            return Ok(false);
        }
        let current = self.env.uri(-1);
        if same(&self.states[state].visible, &current) {
            return Ok(true);
        }
        if let Picture::Frame(frame) = picture
            && self.env.frame_ready(frame)?
            && same(&self.env.frame_uri(frame)?, &current)
        {
            self.states[state].visible = current;
            return Ok(false);
        }
        let index = self.env.index();
        self.start(state, index)?;
        Ok(true)
    }
    fn turn(&mut self, direction: i32) -> Step<bool> {
        if !self.ready() {
            return Ok(false);
        }
        let count = self.env.count();
        if count < 1 || direction == 0 {
            return Ok(false);
        }
        let state = self.state();
        let base = if let Some(p) = self.states[state].pending {
            self.pending[p].index
        } else {
            self.env.index()
        };
        if base < 0 || base >= count {
            return Ok(false);
        }
        let target = base.wrapping_add(if direction > 0 { 1 } else { count - 1 }) % count;
        if !self.env.image(target) {
            self.cancel()?;
            return Ok(false);
        }
        if target == self.env.index() && same(&self.states[state].visible, &self.env.uri(-1)) {
            self.cancel_pending(state)?;
            return Ok(true);
        }
        self.start(state, target)?;
        Ok(true)
    }
    fn resume(&mut self) -> Step<()> {
        if !self.ready() {
            self.cancel()?;
            return Ok(());
        }
        if self.env.slideshow() || !self.env.image(-1) {
            return Ok(());
        }
        let state = self.state();
        if self.states[state].pending.is_none()
            && !same(&self.states[state].visible, &self.env.uri(-1))
        {
            let index = self.env.index();
            self.start(state, index)?;
        }
        Ok(())
    }
    fn reload_target(&mut self, index: i32) -> Step<()> {
        if !self.ready() || !self.env.image(index) {
            self.cancel()?;
            return Ok(());
        }
        let state = self.state();
        self.start(state, index)
    }
    fn start(&mut self, state: usize, index: i32) -> Step<()> {
        self.cancel_pending(state)?;
        self.env.cancel_legacy();
        let target = self.env.uri(index);
        let base_uri = self.env.uri(-1);
        let base_index = self.env.index();
        let handler = self.env.handler(true);
        let id = self.pending.len();
        self.pending.push(Pending {
            state,
            index,
            base_index,
            target,
            base_uri,
            handler,
            future: None,
            completion_seen: false,
        });
        self.states[state].pending = Some(id);
        let result: Step<()> = (|| {
            self.pending[id].future = self.env.load(index, handler)?;
            if self.pending[id].future.is_none() {
                self.fail(id)?;
                return Ok(());
            }
            self.env.post(handler, Callback::Pending(id), 40);
            Ok(())
        })();
        match result {
            Err(error) if error.kind == Kind::Runtime => self.fail(id),
            other => other,
        }
    }
    fn cancel_pending(&mut self, state: usize) -> Step<()> {
        let pending = self.states[state].pending.take();
        if let Some(id) = pending {
            if let Some(future) = self.pending[id].future {
                self.env.future_cancel(future)?;
            }
            self.env.remove_callbacks(self.pending[id].handler);
            // Retained message30 is deliberately left queued for its finally release.
        }
        Ok(())
    }
    fn cancel(&mut self) -> Step<()> {
        if let Some(state) = self.current.take() {
            self.cancel_pending(state)?;
            self.states[state].slide_generation =
                self.states[state].slide_generation.wrapping_add(1);
        }
        Ok(())
    }
    fn live(&mut self, id: usize) -> bool {
        let p = &self.pending[id];
        let state = p.state;
        let index = p.index;
        let base_index = p.base_index;
        let base_uri = p.base_uri.clone();
        let target = p.target.clone();
        self.states[state].pending == Some(id)
            && self.env.host_present(self.states[state].host)
            && self.ready()
            && !self.env.slideshow()
            && self.env.index() == base_index
            && same(&self.env.uri(-1), &base_uri)
            && same(&self.env.uri(index), &target)
    }
    fn commit(&mut self, frame: usize, index: i32) -> Step<()> {
        if self.env.commit_begin(frame, index) {
            let result = self.before_display(Picture::Frame(frame))?;
            self.env.log(format!("reentry {}", u8::from(result)));
        }
        self.env.commit_finish(frame, index)
    }
    fn message(&mut self, id: usize, what: i32, picture: Picture) -> Step<()> {
        if what != 30 {
            return Ok(());
        }
        let Picture::Frame(frame) = picture else {
            return Ok(());
        };
        let result = (|| {
            if !self.live(id) {
                return Ok(());
            }
            let target = self.pending[id].target.clone();
            if !self.env.frame_ready(frame)? || !same(&self.env.frame_uri(frame)?, &target) {
                self.fail(id)?;
                return Ok(());
            }
            let state = self.pending[id].state;
            self.states[state].pending = None;
            self.env.remove_callbacks(self.pending[id].handler);
            self.states[state].committing = true;
            let committed = self.commit(frame, self.pending[id].index);
            if committed.is_ok() {
                self.states[state].visible = target;
            }
            self.states[state].committing = false;
            committed
        })();
        // Java finally: a release exception overrides a body exception.
        self.env.frame_release(frame)?;
        result
    }
    fn run_pending(&mut self, id: usize) -> Step<()> {
        if !self.live(id) {
            let state = self.pending[id].state;
            if self.states[state].pending == Some(id) {
                self.cancel_pending(state)?;
            }
            return Ok(());
        }
        let Some(future) = self.pending[id].future else {
            return Err(Failure::state("missing live future"));
        };
        let handler = self.pending[id].handler;
        if !self.env.future_done(future)? {
            self.env.post(handler, Callback::Pending(id), 40);
            return Ok(());
        }
        if !self.pending[id].completion_seen {
            self.pending[id].completion_seen = true;
            self.env.post(handler, Callback::Pending(id), 0);
            return Ok(());
        }
        if let Err(error) = self.env.future_get(future) {
            if error.kind != Kind::Error {
                return self.fail(id);
            }
            return Err(error);
        }
        self.fail(id)
    }
    fn fail(&mut self, id: usize) -> Step<()> {
        let notify = self.live(id);
        let state = self.pending[id].state;
        if self.states[state].pending == Some(id) {
            self.cancel_pending(state)?;
        }
        if notify {
            self.env.context();
            self.env.show_failure();
        }
        Ok(())
    }
    fn commit_slide(&mut self, picture: Picture, index: i32) -> Step<()> {
        let Picture::Frame(frame) = picture else {
            return Ok(());
        };
        if !self.ready()
            || !self.env.slideshow()
            || !self.env.frame_ready(frame)?
            || !same(&self.env.frame_uri(frame)?, &self.env.uri(index))
        {
            return Ok(());
        }
        let state = self.state();
        self.cancel_pending(state)?;
        self.states[state].committing = true;
        let result = (|| {
            self.commit(frame, index)?;
            self.states[state].visible = self.env.frame_uri(frame)?;
            Ok(())
        })();
        self.states[state].committing = false;
        result
    }
    fn slide_received(&mut self) {
        let state = self.state();
        self.states[state].slide_generation = self.states[state].slide_generation.wrapping_add(1);
    }
    fn watch_slide(&mut self, future: usize) -> Step<()> {
        let state = self.state();
        self.cancel_pending(state)?;
        self.states[state].slide_generation = self.states[state].slide_generation.wrapping_add(1);
        let generation = self.states[state].slide_generation;
        let handler = self.env.handler(false);
        let id = self.watches.len();
        self.watches.push(Watch {
            state,
            generation,
            handler,
            future,
            completion_seen: false,
        });
        self.env.post(handler, Callback::Watch(id), 40);
        Ok(())
    }
    fn run_watch(&mut self, id: usize) -> Step<()> {
        let w = &self.watches[id];
        let state = w.state;
        let generation = w.generation;
        let handler = w.handler;
        let future = w.future;
        if !self.env.host_present(self.states[state].host)
            || generation != self.states[state].slide_generation
            || !self.ready()
            || !self.env.slideshow()
        {
            return Ok(());
        }
        if !self.env.future_done(future)? {
            self.env.post(handler, Callback::Watch(id), 40);
            return Ok(());
        }
        if !self.watches[id].completion_seen {
            self.watches[id].completion_seen = true;
            self.env.post(handler, Callback::Watch(id), 0);
            return Ok(());
        }
        if self.env.slide_ready() {
            return Ok(());
        }
        self.env.stop_slideshow();
        self.env.context();
        self.env.show_failure();
        Ok(())
    }
}

/// One whole scenario, through the separately compiled virtual test environment.
pub fn reader_case(packet: String) -> Result<String, String> {
    fixture::reader_case(packet)
}
