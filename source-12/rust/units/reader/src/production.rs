//! Production translation of ReaderMode.java (d1d333887a08a05f…).
//! Java owns its original weak map, objects, Handler/Future/Frame and queue.
//! Each operation borrows those live objects; no native arena, mirror or lock.
#![forbid(unsafe_code)]

#[derive(Clone, Copy)]
pub enum ObjectField {
    Visible,
    Pending,
    PendingState,
    Target,
    BaseUri,
    Future,
    Handler,
    WatchState,
    WatchHandler,
}
#[derive(Clone, Copy)]
pub enum Flag {
    Committing,
    PendingCompletionSeen,
    WatchCompletionSeen,
}
#[derive(Clone, Copy)]
pub enum Number {
    Index,
    BaseIndex,
}
#[derive(Clone, Copy)]
pub enum Generation {
    State,
    Watch,
}
#[derive(Clone, Copy)]
pub enum HostFlag {
    Image(i32),
    Slideshow,
    SlideReady,
}
#[derive(Clone, Copy)]
pub enum ExceptionKind {
    Runtime,
    Exception,
}

/// O is an invocation-local opaque Java reference. Identity always goes through
/// the VM. Every foreign call is fallible and may reenter a fresh event.
/// Short field operations never retain a borrow across such a call.
pub trait Environment {
    type O: Copy;
    type Error;
    /// These manage only current JNI-frame locals, not Java state ownership.
    fn mark(&self) -> usize;
    fn release(&mut self, object: Self::O) -> Result<(), Self::Error>;
    fn release_since(&mut self, mark: usize) -> Result<(), Self::Error>;
    fn null(&self) -> Self::O;
    fn is_null(&self, object: Self::O) -> bool;
    fn identical(&mut self, a: Self::O, b: Self::O) -> Result<bool, Self::Error>;
    fn object(&mut self, object: Self::O, field: ObjectField) -> Result<Self::O, Self::Error>;
    fn put_object(
        &mut self,
        object: Self::O,
        field: ObjectField,
        value: Self::O,
    ) -> Result<(), Self::Error>;
    fn flag(&mut self, object: Self::O, field: Flag) -> Result<bool, Self::Error>;
    fn put_flag(&mut self, object: Self::O, field: Flag, value: bool) -> Result<(), Self::Error>;
    fn number(&mut self, object: Self::O, field: Number) -> Result<i32, Self::Error>;
    fn generation(&mut self, object: Self::O, field: Generation) -> Result<i64, Self::Error>;
    fn put_generation(&mut self, state: Self::O, value: i64) -> Result<(), Self::Error>;
    fn state(&mut self, host: Self::O) -> Result<Self::O, Self::Error>;
    fn remove_state(&mut self, host: Self::O) -> Result<Self::O, Self::Error>;
    fn weak_host(&mut self, state: Self::O) -> Result<Self::O, Self::Error>;
    fn ready(&mut self, host: Self::O) -> Result<bool, Self::Error>;
    fn same(&mut self, left: Self::O, right: Self::O) -> Result<bool, Self::Error>;
    fn host_flag(&mut self, host: Self::O, field: HostFlag) -> Result<bool, Self::Error>;
    fn index(&mut self, host: Self::O) -> Result<i32, Self::Error>;
    fn count(&mut self, host: Self::O) -> Result<i32, Self::Error>;
    fn uri(&mut self, host: Self::O, index: i32) -> Result<Self::O, Self::Error>;
    fn context(&mut self, host: Self::O) -> Result<Self::O, Self::Error>;
    fn is_frame(&mut self, frame: Self::O) -> Result<bool, Self::Error>;
    fn frame_ready(&mut self, frame: Self::O) -> Result<bool, Self::Error>;
    fn frame_uri(&mut self, frame: Self::O) -> Result<Self::O, Self::Error>;
    fn cancel_legacy(&mut self, host: Self::O) -> Result<(), Self::Error>;
    /// This Java factory retains `new Pending(... host getters ...)` allocation
    /// and argument evaluation order, including constructor/Looper exceptions.
    fn new_pending(
        &mut self,
        host: Self::O,
        state: Self::O,
        index: i32,
    ) -> Result<Self::O, Self::Error>;
    fn load(&mut self, host: Self::O, index: i32, handler: Self::O)
    -> Result<Self::O, Self::Error>;
    /// Original Pending platform block: nullable future.cancel(false), then only
    /// removeCallbacks(this). It deliberately leaves retained message30 queued.
    fn cancel_effects(&mut self, pending: Self::O) -> Result<(), Self::Error>;
    fn remove_callbacks(&mut self, handler: Self::O, runnable: Self::O) -> Result<(), Self::Error>;
    fn post(
        &mut self,
        handler: Self::O,
        runnable: Self::O,
        delay: Option<i64>,
    ) -> Result<(), Self::Error>;
    /// Tiny Java effect reads this.future / this.val$future, preserving VM null
    /// dereference behavior; a done Future never means that its frame committed.
    fn done(&mut self, owner: Self::O, watch: bool) -> Result<bool, Self::Error>;
    fn get(&mut self, pending: Self::O) -> Result<(), Self::Error>;
    fn is_exception(
        &mut self,
        failure: &Self::Error,
        kind: ExceptionKind,
    ) -> Result<bool, Self::Error>;
    fn commit(&mut self, host: Self::O, frame: Self::O, index: i32) -> Result<(), Self::Error>;
    fn show_failure(&mut self, context: Self::O) -> Result<(), Self::Error>;
    fn new_handler(&mut self) -> Result<Self::O, Self::Error>;
    fn new_watch(
        &mut self,
        state: Self::O,
        generation: i64,
        future: Self::O,
        handler: Self::O,
    ) -> Result<Self::O, Self::Error>;
    fn stop_slideshow(&mut self, host: Self::O) -> Result<(), Self::Error>;
}

type Step<E, T> = Result<T, <E as Environment>::Error>;

// A Java helper's temporary references cease rooting objects when that helper
// returns/unwinds. Never keep its weak-host result until the outer event ends.
fn scoped<E: Environment, T>(
    e: &mut E,
    operation: impl FnOnce(&mut E) -> Step<E, T>,
) -> Step<E, T> {
    let mark = e.mark();
    let result = operation(e);
    e.release_since(mark)?;
    result
}
fn same_temps<E: Environment>(e: &mut E, a: E::O, b: E::O) -> Step<E, bool> {
    let result = e.same(a, b);
    e.release(a)?;
    e.release(b)?;
    result
}

// ReaderMode.java:128-135. Clear the live slot before invoking cancellation:
// future.cancel can synchronously install another pending page.
fn cancel_pending<E: Environment>(e: &mut E, state: E::O) -> Step<E, ()> {
    scoped(e, |e| {
        let pending = e.object(state, ObjectField::Pending)?;
        let null = e.null();
        e.put_object(state, ObjectField::Pending, null)?;
        if !e.is_null(pending) {
            e.cancel_effects(pending)?;
        }
        Ok(())
    })
}

pub fn cancel<E: Environment>(e: &mut E, host: E::O) -> Step<E, ()> {
    scoped(e, |e| {
        let state = e.remove_state(host)?;
        if !e.is_null(state) {
            cancel_pending(e, state)?;
            let generation = e.generation(state, Generation::State)?;
            e.put_generation(state, generation.wrapping_add(1))?;
        }
        Ok(())
    })
}

// ReaderMode.java:116-127, including catch(RuntimeException) over fail() and post.
fn start<E: Environment>(e: &mut E, host: E::O, state: E::O, index: i32) -> Step<E, ()> {
    scoped(e, |e| {
        cancel_pending(e, state)?;
        e.cancel_legacy(host)?;
        let pending = e.new_pending(host, state, index)?;
        e.put_object(state, ObjectField::Pending, pending)?;
        let result = (|| {
            let handler = e.object(pending, ObjectField::Handler)?;
            let future = e.load(host, index, handler)?;
            e.put_object(pending, ObjectField::Future, future)?;
            let future = e.object(pending, ObjectField::Future)?;
            if e.is_null(future) {
                fail(e, pending)?;
                return Ok(());
            }
            let handler = e.object(pending, ObjectField::Handler)?;
            e.post(handler, pending, Some(40))
        })();
        match result {
            Err(error) if e.is_exception(&error, ExceptionKind::Runtime)? => fail(e, pending),
            other => other,
        }
    })
}

/// Original ready() prefix is evaluated exactly once in Java before activation.
pub fn before_after_ready<E: Environment>(e: &mut E, host: E::O, picture: E::O) -> Step<E, bool> {
    let state = e.state(host)?;
    if e.flag(state, Flag::Committing)? {
        return Ok(false);
    }
    let pending = e.object(state, ObjectField::Pending)?;
    if !e.is_null(pending) {
        return Ok(true);
    }
    if !e.host_flag(host, HostFlag::Image(-1))? {
        cancel(e, host)?;
        return Ok(false);
    }
    let current = e.uri(host, -1)?;
    let visible = e.object(state, ObjectField::Visible)?;
    let matches = e.same(visible, current);
    e.release(visible)?;
    if matches? {
        return Ok(true);
    }
    if e.is_frame(picture)? && e.frame_ready(picture)? {
        let uri = e.frame_uri(picture)?;
        let matches = e.same(uri, current);
        e.release(uri)?;
        if matches? {
            e.put_object(state, ObjectField::Visible, current)?;
            return Ok(false);
        }
    }
    let index = e.index(host)?;
    start(e, host, state, index)?;
    Ok(true)
}

pub fn turn_after_ready<E: Environment>(e: &mut E, host: E::O, direction: i32) -> Step<E, bool> {
    let count = e.count(host)?;
    if count < 1 || direction == 0 {
        return Ok(false);
    }
    let state = e.state(host)?;
    let pending = e.object(state, ObjectField::Pending)?;
    let base = if e.is_null(pending) {
        e.index(host)?
    } else {
        let pending = e.object(state, ObjectField::Pending)?;
        e.number(pending, Number::Index)?
    };
    if base < 0 || base >= count {
        return Ok(false);
    }
    let offset = if direction > 0 { 1 } else { count - 1 };
    let target = base.wrapping_add(offset) % count;
    if !e.host_flag(host, HostFlag::Image(target))? {
        cancel(e, host)?;
        return Ok(false);
    }
    if target == e.index(host)? {
        let visible = e.object(state, ObjectField::Visible)?;
        let current = e.uri(host, -1)?;
        if same_temps(e, visible, current)? {
            cancel_pending(e, state)?;
            return Ok(true);
        }
    }
    start(e, host, state, target)?;
    Ok(true)
}

pub fn resume_after_ready<E: Environment>(e: &mut E, host: E::O) -> Step<E, ()> {
    if e.host_flag(host, HostFlag::Slideshow)? || !e.host_flag(host, HostFlag::Image(-1))? {
        return Ok(());
    }
    let state = e.state(host)?;
    let pending = e.object(state, ObjectField::Pending)?;
    if e.is_null(pending) {
        let visible = e.object(state, ObjectField::Visible)?;
        let current = e.uri(host, -1)?;
        if !same_temps(e, visible, current)? {
            let index = e.index(host)?;
            start(e, host, state, index)?;
        }
    }
    Ok(())
}

pub fn reload_after_checks<E: Environment>(e: &mut E, host: E::O, index: i32) -> Step<E, ()> {
    let state = e.state(host)?;
    start(e, host, state, index)
}

fn live<E: Environment>(e: &mut E, pending: E::O, host: E::O) -> Step<E, bool> {
    scoped(e, |e| {
        let state = e.object(pending, ObjectField::PendingState)?;
        let current = e.object(state, ObjectField::Pending)?;
        if !e.identical(current, pending)?
            || e.is_null(host)
            || !e.ready(host)?
            || e.host_flag(host, HostFlag::Slideshow)?
        {
            return Ok(false);
        }
        let index = e.index(host)?;
        if index != e.number(pending, Number::BaseIndex)? {
            return Ok(false);
        }
        let uri = e.uri(host, -1)?;
        let base = e.object(pending, ObjectField::BaseUri)?;
        if !same_temps(e, uri, base)? {
            return Ok(false);
        }
        let index = e.number(pending, Number::Index)?;
        let uri = e.uri(host, index)?;
        let target = e.object(pending, ObjectField::Target)?;
        same_temps(e, uri, target)
    })
}

fn fail<E: Environment>(e: &mut E, pending: E::O) -> Step<E, ()> {
    scoped(e, |e| {
        let state = e.object(pending, ObjectField::PendingState)?;
        let host = e.weak_host(state)?;
        let notify = live(e, pending, host)?;
        let current = e.object(state, ObjectField::Pending)?;
        if e.identical(current, pending)? {
            cancel_pending(e, state)?;
        }
        if notify {
            let context = e.context(host)?;
            e.show_failure(context)?;
        }
        Ok(())
    })
}

/// Java keeps the original message what/Frame guard and outer release finally.
pub fn pending_message<E: Environment>(e: &mut E, pending: E::O, frame: E::O) -> Step<E, ()> {
    let state = e.object(pending, ObjectField::PendingState)?;
    let host = e.weak_host(state)?;
    if !live(e, pending, host)? {
        return Ok(());
    }
    let target_matches = if e.frame_ready(frame)? {
        let uri = e.frame_uri(frame)?;
        let target = e.object(pending, ObjectField::Target)?;
        same_temps(e, uri, target)?
    } else {
        false
    };
    if !target_matches {
        fail(e, pending)?;
        return Ok(());
    }
    let null = e.null();
    e.put_object(state, ObjectField::Pending, null)?;
    let handler = e.object(pending, ObjectField::Handler)?;
    e.remove_callbacks(handler, pending)?;
    e.put_flag(state, Flag::Committing, true)?;
    let result = (|| {
        let index = e.number(pending, Number::Index)?;
        e.commit(host, frame, index)?;
        let target = e.object(pending, ObjectField::Target)?;
        e.put_object(state, ObjectField::Visible, target)
    })();
    // A callback Throwable was captured intact by the adapter, so this original
    // finally can run. Its own failure overrides that Throwable, as in Java.
    e.put_flag(state, Flag::Committing, false)?;
    result
}

pub fn pending_run<E: Environment>(e: &mut E, pending: E::O) -> Step<E, ()> {
    let state = e.object(pending, ObjectField::PendingState)?;
    let host = e.weak_host(state)?;
    if !live(e, pending, host)? {
        let current = e.object(state, ObjectField::Pending)?;
        if e.identical(current, pending)? {
            cancel_pending(e, state)?;
        }
        return Ok(());
    }
    if !e.done(pending, false)? {
        let handler = e.object(pending, ObjectField::Handler)?;
        e.post(handler, pending, Some(40))?;
        return Ok(());
    }
    if !e.flag(pending, Flag::PendingCompletionSeen)? {
        e.put_flag(pending, Flag::PendingCompletionSeen, true)?;
        let handler = e.object(pending, ObjectField::Handler)?;
        e.post(handler, pending, None)?;
        return Ok(());
    }
    // Success and caught Exception both fail: Future done is not frame commit.
    if let Err(error) = e.get(pending)
        && !e.is_exception(&error, ExceptionKind::Exception)?
    {
        return Err(error);
    }
    fail(e, pending)
}

pub fn slide_after_checks<E: Environment>(
    e: &mut E,
    host: E::O,
    frame: E::O,
    index: i32,
) -> Step<E, ()> {
    let state = e.state(host)?;
    cancel_pending(e, state)?;
    e.put_flag(state, Flag::Committing, true)?;
    let result = (|| {
        e.commit(host, frame, index)?;
        let uri = e.frame_uri(frame)?;
        e.put_object(state, ObjectField::Visible, uri)
    })();
    e.put_flag(state, Flag::Committing, false)?;
    result
}

pub fn slide_received<E: Environment>(e: &mut E, host: E::O) -> Step<E, ()> {
    let state = e.state(host)?;
    let generation = e.generation(state, Generation::State)?;
    e.put_generation(state, generation.wrapping_add(1))
}

pub fn watch_setup<E: Environment>(e: &mut E, host: E::O, future: E::O) -> Step<E, ()> {
    let state = e.state(host)?;
    cancel_pending(e, state)?;
    let generation = e.generation(state, Generation::State)?.wrapping_add(1);
    e.put_generation(state, generation)?;
    let handler = e.new_handler()?;
    let watch = e.new_watch(state, generation, future, handler)?;
    e.post(handler, watch, Some(40))
}

pub fn watch_run<E: Environment>(e: &mut E, watch: E::O) -> Step<E, ()> {
    let state = e.object(watch, ObjectField::WatchState)?;
    let host = e.weak_host(state)?;
    if e.is_null(host) {
        return Ok(());
    }
    let generation = e.generation(watch, Generation::Watch)?;
    if generation != e.generation(state, Generation::State)?
        || !e.ready(host)?
        || !e.host_flag(host, HostFlag::Slideshow)?
    {
        return Ok(());
    }
    if !e.done(watch, true)? {
        let handler = e.object(watch, ObjectField::WatchHandler)?;
        e.post(handler, watch, Some(40))?;
        return Ok(());
    }
    if !e.flag(watch, Flag::WatchCompletionSeen)? {
        e.put_flag(watch, Flag::WatchCompletionSeen, true)?;
        let handler = e.object(watch, ObjectField::WatchHandler)?;
        e.post(handler, watch, None)?;
        return Ok(());
    }
    if e.host_flag(host, HostFlag::SlideReady)? {
        return Ok(());
    }
    e.stop_slideshow(host)?;
    let context = e.context(host)?;
    e.show_failure(context)
}

pub fn dispatch<E: Environment>(
    e: &mut E,
    event: i32,
    a: E::O,
    b: E::O,
    index: i32,
) -> Step<E, bool> {
    match event {
        1 => return before_after_ready(e, a, b),
        2 => return turn_after_ready(e, a, index),
        3 => resume_after_ready(e, a)?,
        4 => reload_after_checks(e, a, index)?,
        5 => cancel(e, a)?,
        6 => slide_after_checks(e, a, b, index)?,
        7 => slide_received(e, a)?,
        8 => watch_setup(e, a, b)?,
        9 => pending_message(e, a, b)?,
        10 => pending_run(e, a)?,
        11 => watch_run(e, a)?,
        // Only the private, fixed Java wrappers issue these tags. No packet DSL.
        _ => return Ok(false),
    }
    Ok(false)
}
