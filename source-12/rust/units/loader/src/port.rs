//! Task/request/decoder control flow translated from ao/as/at, not a new image engine.
//! Handles remain local to the platform invocation; no lock or borrow spans a callback.
pub trait Platform {
    type Object: Copy;
    type Error;
    fn request(&mut self) -> Result<i32, Self::Error>;
    fn queued(&mut self) -> Result<bool, Self::Error>;
    fn retain_task(&mut self) -> Result<(), Self::Error>;
    fn enqueue(&mut self) -> Result<(), Self::Error>;
    fn install_options(&mut self) -> Result<(), Self::Error>;
    fn uri(&mut self) -> Result<Self::Object, Self::Error>;
    fn open_header(&mut self) -> Result<Option<Self::Object>, Self::Error>;
    fn options(&mut self) -> Result<Self::Object, Self::Error>;
    fn cancelled(&mut self, options: Self::Object) -> Result<bool, Self::Error>;
    fn current_frame(&mut self) -> Result<Option<Self::Object>, Self::Error>;
    fn send(&mut self, frame: Option<Self::Object>) -> Result<(), Self::Error>;
    fn video_kind(&mut self) -> Result<bool, Self::Error>;
    fn thumbnail(
        &mut self,
        source: Self::Object,
        uri: Self::Object,
    ) -> Result<Option<Self::Object>, Self::Error>;
    fn release_frame(&mut self, frame: Self::Object) -> Result<(), Self::Error>;
    fn succeeded(&mut self) -> Result<(), Self::Error>;
    fn close_decoder(&mut self) -> Result<(), Self::Error>;
    fn clear_decoder(&mut self) -> Result<(), Self::Error>;
    fn close_source(&mut self, source: Self::Object) -> Result<(), Self::Error>;
    fn release_options(&mut self) -> Result<(), Self::Error>;
    fn dequeue(&mut self) -> Result<(), Self::Error>;
    fn release_task(&mut self) -> Result<(), Self::Error>;
    fn video_header(&mut self) -> Result<bool, Self::Error>;
    fn video_frame(
        &mut self,
        source: Self::Object,
        uri: Self::Object,
        options: Self::Object,
    ) -> Result<Option<Self::Object>, Self::Error>;
    fn animation_candidate(&mut self, options: Self::Object) -> Result<bool, Self::Error>;
    fn animation_frame(
        &mut self,
        source: Self::Object,
        uri: Self::Object,
    ) -> Result<Option<Self::Object>, Self::Error>;
    fn orientation(
        &mut self,
        frame: Self::Object,
        options: Self::Object,
    ) -> Result<(), Self::Error>;
    fn animation_instance(&mut self, frame: Self::Object) -> Result<bool, Self::Error>;
    fn prime_animation(&mut self, frame: Self::Object) -> Result<bool, Self::Error>;
    fn before_decode(&mut self) -> Result<(), Self::Error>;
    fn after_decode(&mut self) -> Result<(), Self::Error>;
    fn screen_decode(
        &mut self,
        source: Self::Object,
        options: Self::Object,
    ) -> Result<Option<Self::Object>, Self::Error>;
    fn screen_scale(&mut self, bitmap: Self::Object) -> Result<Self::Object, Self::Error>;
    fn bitmap_frame(
        &mut self,
        bitmap: Self::Object,
        stage: i32,
        uri: Self::Object,
        options: Self::Object,
    ) -> Result<Self::Object, Self::Error>;
    fn eink_init(&mut self) -> Result<(), Self::Error>;
    fn decode_limit(&mut self) -> Result<i32, Self::Error>;
    fn reset_decode_options(&mut self, options: Self::Object) -> Result<(), Self::Error>;
    fn eink_decode(
        &mut self,
        uri: Self::Object,
        options: Self::Object,
    ) -> Result<Option<Self::Object>, Self::Error>;
    fn full_decode(
        &mut self,
        source: Self::Object,
        limit: i32,
        options: Self::Object,
    ) -> Result<Option<Self::Object>, Self::Error>;
    fn may_retry(&mut self, options: Self::Object) -> Result<bool, Self::Error>;
    fn recycle_bitmap(&mut self, bitmap: Self::Object) -> Result<(), Self::Error>;
}

pub fn run<P: Platform>(p: &mut P) -> Result<(), P::Error> {
    let small = p.request()? < 3;
    if small && p.queued()? {
        return Ok(());
    }
    p.retain_task()?;
    if small {
        p.enqueue()?;
    }
    p.install_options()?;
    let uri = p.uri()?;
    let source = p.open_header()?;
    let options = p.options()?;
    if let Some(source) = source {
        if !p.cancelled(options)? {
            let frame = if p.request()? <= 1 || p.video_kind()? {
                p.thumbnail(source, uri)?
            } else if p.request()? == 2 {
                screen(p, source, uri)?
            } else {
                full(p, source, uri)?
            };
            if let Some(frame) = frame {
                p.release_frame(frame)?;
                p.succeeded()?;
            }
        }
    } else if !p.cancelled(options)? {
        let frame = p.current_frame()?;
        p.send(frame)?;
    }
    p.close_decoder()?;
    p.clear_decoder()?;
    if let Some(source) = source {
        p.close_source(source)?;
    }
    p.release_options()?;
    if small {
        p.dequeue()?;
    }
    p.release_task()?;
    Ok(())
}

pub fn screen<P: Platform>(
    p: &mut P,
    source: P::Object,
    uri: P::Object,
) -> Result<Option<P::Object>, P::Error> {
    let options = p.options()?;
    let mut frame = None;
    if p.animation_candidate(options)? && !p.cancelled(options)? {
        frame = p.animation_frame(source, uri)?;
    }
    if let Some(frame) = frame {
        p.orientation(frame, options)?;
        if !p.cancelled(options)? {
            p.send(Some(frame))?;
        }
        return Ok(Some(frame));
    }
    if p.cancelled(options)? {
        return Ok(None);
    }
    p.before_decode()?;
    let bitmap = p.screen_decode(source, options)?;
    p.after_decode()?;
    let Some(bitmap) = bitmap else {
        return Ok(None);
    };
    let bitmap = p.screen_scale(bitmap)?;
    let frame = p.bitmap_frame(bitmap, 1, uri, options)?;
    p.send(Some(frame))?;
    Ok(Some(frame))
}

pub fn full<P: Platform>(
    p: &mut P,
    source: P::Object,
    uri: P::Object,
) -> Result<Option<P::Object>, P::Error> {
    p.eink_init()?;
    let options = p.options()?;
    let mut frame = None;
    if p.video_header()? && !p.cancelled(options)? {
        frame = p.video_frame(source, uri, options)?;
    } else if p.animation_candidate(options)? && !p.cancelled(options)? {
        frame = p.animation_frame(source, uri)?;
    }
    if let Some(frame) = frame {
        p.orientation(frame, options)?;
        if !p.cancelled(options)? {
            if p.request()? == 5 && p.animation_instance(frame)? && !p.prime_animation(frame)? {
                p.release_frame(frame)?;
                return Ok(None);
            }
            p.send(Some(frame))?;
        }
        return Ok(Some(frame));
    }
    if p.cancelled(options)? {
        return Ok(None);
    }
    p.before_decode()?;
    let mut bitmap = if p.decode_limit()? != 0 {
        p.reset_decode_options(options)?;
        let bitmap = p.eink_decode(uri, options)?;
        if bitmap.is_some() {
            bitmap
        } else {
            let limit = p.decode_limit()?;
            p.full_decode(source, limit, options)?
        }
    } else {
        p.full_decode(source, 0, options)?
    };
    if bitmap.is_none() && !p.cancelled(options)? && p.may_retry(options)? {
        p.reset_decode_options(options)?;
        bitmap = p.full_decode(source, 0x300000, options)?;
    }
    p.after_decode()?;
    if let Some(value) = bitmap
        && p.cancelled(options)?
    {
        p.recycle_bitmap(value)?;
        bitmap = None;
    }
    let Some(bitmap) = bitmap else {
        return Ok(None);
    };
    let frame = p.bitmap_frame(bitmap, 2, uri, options)?;
    p.send(Some(frame))?;
    Ok(Some(frame))
}
