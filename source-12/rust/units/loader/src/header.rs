//! Original at.h header/cache/decoder setup, transcribed in original effect order.
//! Android source/decoder calls are explicit platform primitives, never another image engine.
use quickpic_loader::port::Platform;

pub trait HeaderPlatform: Platform {
    fn cached_header(&mut self) -> Result<Option<Self::Object>, Self::Error>;
    fn new_header(&mut self) -> Result<Self::Object, Self::Error>;
    /// The Rust adapter performs the six original read/write pairs, in order.
    fn copy_header_to_options(&mut self, header: Self::Object, options: Self::Object)
        -> Result<(), Self::Error>;
    fn set_angle(&mut self, options: Self::Object, value: i32) -> Result<(), Self::Error>;
    fn angle(&mut self, options: Self::Object) -> Result<i32, Self::Error>;
    fn width(&mut self, options: Self::Object) -> Result<i32, Self::Error>;
    fn height(&mut self, options: Self::Object) -> Result<i32, Self::Error>;
    fn set_width(&mut self, options: Self::Object, value: i32) -> Result<(), Self::Error>;
    fn set_height(&mut self, options: Self::Object, value: i32) -> Result<(), Self::Error>;
    /// Atomic placeholder publication/release, translated separately from at.a(true).
    fn publish_header(&mut self) -> Result<(), Self::Error>;
    fn open_source(&mut self) -> Result<Option<Self::Object>, Self::Error>;
    fn install_decoder(&mut self) -> Result<(), Self::Error>;
    fn file_time_seconds(&mut self) -> Result<i64, Self::Error>;
    fn set_task_time(&mut self, seconds: i64) -> Result<(), Self::Error>;
    fn task_time(&mut self) -> Result<i64, Self::Error>;
    fn local_path_present(&mut self) -> Result<bool, Self::Error>;
    fn source_time_millis(&mut self, source: Self::Object) -> Result<i64, Self::Error>;
    fn image_kind(&mut self) -> Result<bool, Self::Error>;
    fn probe_metadata(&mut self, source: Self::Object) -> Result<bool, Self::Error>;
    fn decode_metadata(&mut self, header: Self::Object, millis: i64) -> Result<(), Self::Error>;
    fn probe_bounds(&mut self, source: Self::Object, options: Self::Object)
        -> Result<bool, Self::Error>;
    /// Original width/height/d=0, JPEG-or-PNG flag and MIME assignments in Rust.
    fn copy_bounds_to_header(&mut self, header: Self::Object, options: Self::Object)
        -> Result<(), Self::Error>;
    fn store_header(&mut self, header: Self::Object) -> Result<(), Self::Error>;
    fn tile_candidate(&mut self, header: Self::Object) -> Result<bool, Self::Error>;
    fn use_tiles(&mut self, candidate: bool) -> Result<bool, Self::Error>;
    fn set_task_tiles(&mut self, value: bool) -> Result<(), Self::Error>;
    fn enable_sample_scaling(&mut self, options: Self::Object) -> Result<(), Self::Error>;
}

/// No state/value snapshots span source, decoder, cache or publication callbacks.
/// In particular options are the original captured local, while publish_header reads
/// the task's then-current field as at.a(true) does. A failed bounds probe preserves
/// the original early-null path; resource cleanup remains at the original task caller.
pub fn open<P: HeaderPlatform>(p: &mut P) -> Result<Option<P::Object>, P::Error> {
    p.eink_init()?;
    let options = p.options()?;
    let cached = p.cached_header()?;
    let had_cached = cached.is_some();
    let header = if let Some(header) = cached {
        p.copy_header_to_options(header, options)?;
        p.publish_header()?;
        header
    } else {
        let header = p.new_header()?;
        p.set_angle(options, 360)?;
        header
    };
    let Some(source) = p.open_source()? else {
        return Ok(None);
    };
    p.install_decoder()?;
    let seconds = p.file_time_seconds()?;
    p.set_task_time(seconds)?;
    if p.task_time()? == 0 && p.local_path_present()? {
        let millis = p.source_time_millis(source)?;
        p.set_task_time(millis / 1000)?;
    }
    if p.image_kind()? {
        if p.angle(options)? == 360 && !p.cancelled(options)? {
            if p.probe_metadata(source)? {
                let seconds = p.task_time()?;
                p.decode_metadata(header, seconds.wrapping_mul(1000))?;
                p.copy_header_to_options(header, options)?;
                p.publish_header()?;
            } else {
                p.set_angle(options, 0)?;
            }
        }
        if (p.width(options)? <= 0 || p.height(options)? <= 0) && !p.cancelled(options)? {
            if p.probe_bounds(source, options)? {
                p.copy_bounds_to_header(header, options)?;
                p.publish_header()?;
            } else {
                p.set_height(options, -1)?;
                p.set_width(options, -1)?;
                p.publish_header()?;
                return Ok(None);
            }
        }
    } else {
        p.set_width(options, 512)?;
        p.set_height(options, 384)?;
        p.set_angle(options, 0)?;
        p.publish_header()?;
    }
    if !had_cached {
        p.store_header(header)?;
    }
    if p.request()? == 3 || p.request()? == 4 {
        let candidate = p.tile_candidate(header)?;
        let tiles = p.use_tiles(candidate)?;
        p.set_task_tiles(tiles)?;
    }
    if p.request()? == 4 {
        p.enable_sample_scaling(options)?;
    }
    Ok(Some(source))
}
