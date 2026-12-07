//! Production Rows JNI shared by Android and host real-JVM verification.
//! No Android-native APIs, packet transport, or whole-image copy.
//! The App JNI boundary depends on the separately verified resampling core.
//! Two Java int row arrays add 4 * (sw + dw) payload bytes, at most 320 KiB
//! per concurrent call, plus two array headers and constant JNI/stack metadata.

#![cfg_attr(feature = "clean-app", allow(dead_code, non_snake_case))]
#![deny(unsafe_op_in_unsafe_fn)]
#![deny(clippy::undocumented_unsafe_blocks)]

#[cfg(any(test, not(feature = "clean-app")))]
#[path = "reader_native/mod.rs"]
mod reader;
#[cfg(all(not(feature = "clean-app"), feature = "prototype-reader-hooks"))]
#[path = "../../units/loader/src/android.rs"]
mod loader;
#[cfg(any(test, all(not(feature = "clean-app"), feature = "prototype-reader-hooks")))]
mod reader_pages;
mod local_reading;
#[cfg(any(test, not(feature = "clean-app")))]
mod local_prefetch;
mod ordinary_reader;
mod slideshow;
mod screensaver;
mod text_search;
mod folder_inspection;
#[cfg(any(test, not(feature = "clean-app")))]
mod image_cache;
#[cfg(any(test, not(feature = "clean-app")))]
mod image_scheduler;
#[cfg(any(test, not(feature = "clean-app")))]
mod scanner_entry;
#[cfg(any(test, not(feature = "clean-app")))]
mod dates;
#[cfg(not(feature = "clean-app"))]
mod dates_posix;
#[cfg(any(test, not(feature = "clean-app")))]
mod maintenance_logic;
#[cfg(any(test, not(feature = "clean-app")))]
mod webp_animation;
#[cfg(any(test, not(feature = "clean-app")))]
mod page_list;
mod directory;
mod dates_scan_time;

#[cfg(not(panic = "unwind"))]
compile_error!("Android Rows JNI requires panic=unwind for its catch_unwind boundary");

#[cfg(any(test, not(feature = "clean-app")))]
include!("legacy_rows.rs");

#[cfg(feature = "clean-app")]
mod clean_core;

// Import the same vetted math source without linking the fixture JNI in its crate root.
#[cfg(feature = "clean-app")]
#[path = "../../units/eink/src/port.rs"]
mod eink_math;

#[cfg(test)]
mod task405_media_tests;

#[cfg(any(test, not(feature = "clean-app")))]
mod gif_structure;
#[cfg(any(test, not(feature = "clean-app")))]
mod png_verify;

#[cfg(test)]
mod task405_exif_tests;

#[cfg(any(test, not(feature = "clean-app")))]
mod exif;

#[cfg(test)]
mod task405_file_tests;

#[cfg(any(test, not(feature = "clean-app")))]
mod file_ops;

#[cfg(test)]
mod task406_contract;

#[cfg(any(test, not(feature = "clean-app")))]
mod lock_credentials;
#[cfg(any(test, not(feature = "clean-app")))]
mod svg_path;

#[cfg(not(feature = "clean-app"))]
mod maintenance_rules;

#[cfg(not(feature = "clean-app"))]
mod original_folder_delete;
