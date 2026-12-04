// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Screen capture, pixel color, display enumeration, image saving, and delay.
//!
//! Screen captures return raw RGBA pixel data as a heap-allocated buffer.
//! The caller is responsible for freeing the buffer via [`jux_robot_free_capture`].
//!
//! Image saving delegates to the `image` crate (PNG, JPEG, BMP) since the Java
//! side cannot use `javax.imageio` (AWT is forbidden).

use std::ffi::{c_char, CStr};
use std::path::Path;

use image::{ImageBuffer, Rgba, ImageFormat};
use xcap::Monitor;

use crate::{ffi_try, JuxResult};

/// Captures the entire screen of the monitor at the given index.
///
/// The pixel data is RGBA, 4 bytes per pixel, row-major order.
/// The caller **must** free the returned buffer via [`jux_robot_free_capture`].
///
/// # Parameters
/// - `monitor_index`: zero-based monitor index (-1 = primary monitor)
/// - `out_width`: receives the capture width in physical pixels
/// - `out_height`: receives the capture height in physical pixels
/// - `out_data`: receives a pointer to the RGBA pixel buffer
/// - `out_len`: receives the byte length of the pixel buffer
#[no_mangle]
pub unsafe extern "C" fn jux_robot_capture_screen(
    monitor_index: i32,
    out_width: *mut i32,
    out_height: *mut i32,
    out_data: *mut *mut u8,
    out_len: *mut usize,
) -> JuxResult {
    ffi_try!({
        if out_width.is_null() || out_height.is_null() || out_data.is_null() || out_len.is_null() {
            return Err("null output pointer".to_string());
        }

        let monitors = Monitor::all().map_err(|e| format!("failed to enumerate monitors: {e}"))?;
        if monitors.is_empty() {
            return Err("no monitors found".to_string());
        }

        // Select monitor: -1 means primary, otherwise use index
        let monitor = if monitor_index < 0 {
            monitors
                .into_iter()
                .find(|m| m.is_primary().unwrap_or(false))
                .ok_or_else(|| "no primary monitor found".to_string())?
        } else {
            let idx = monitor_index as usize;
            if idx >= monitors.len() {
                return Err(format!(
                    "monitor index {idx} out of range (available: {})",
                    monitors.len()
                ));
            }
            monitors.into_iter().nth(idx).unwrap()
        };

        let image = monitor
            .capture_image()
            .map_err(|e| format!("screen capture failed: {e}"))?;

        let width = image.width() as i32;
        let height = image.height() as i32;
        let rgba_data = image.into_raw();

        // Transfer ownership to the caller via a leaked Vec
        let len = rgba_data.len();
        let boxed = rgba_data.into_boxed_slice();
        let ptr = Box::into_raw(boxed) as *mut u8;

        *out_width = width;
        *out_height = height;
        *out_data = ptr;
        *out_len = len;

        Ok(())
    })
}

/// Captures a rectangular region of the screen.
///
/// The coordinates are in absolute virtual desktop coordinates (logical).
/// Automatically finds the correct monitor for the region's top-left corner
/// and captures from it. Works correctly on multi-monitor setups.
///
/// # Parameters
/// - `x`, `y`: top-left corner of the region (absolute screen coords)
/// - `w`, `h`: width and height of the region
/// - `out_width`, `out_height`, `out_data`, `out_len`: same as [`jux_robot_capture_screen`]
#[no_mangle]
pub unsafe extern "C" fn jux_robot_capture_region(
    x: i32,
    y: i32,
    w: i32,
    h: i32,
    out_width: *mut i32,
    out_height: *mut i32,
    out_data: *mut *mut u8,
    out_len: *mut usize,
) -> JuxResult {
    ffi_try!({
        if w <= 0 || h <= 0 {
            return Err(format!("invalid region dimensions: {w}x{h}"));
        }
        if out_width.is_null() || out_height.is_null() || out_data.is_null() || out_len.is_null() {
            return Err("null output pointer".to_string());
        }

        let monitors = Monitor::all().map_err(|e| format!("failed to enumerate monitors: {e}"))?;

        // Find the monitor containing the region's top-left corner
        let (monitor, local_x, local_y) = find_monitor_for_point(&monitors, x, y)
            .ok_or_else(|| format!("region origin ({x}, {y}) is not on any monitor"))?;

        let image = monitor
            .capture_image()
            .map_err(|e| format!("screen capture failed: {e}"))?;

        // Convert logical region coordinates to physical pixels
        let scale = monitor.scale_factor().unwrap_or(1.0) as f64;
        let phys_x = ((local_x as f64) * scale) as i32;
        let phys_y = ((local_y as f64) * scale) as i32;
        let phys_w = ((w as f64) * scale) as i32;
        let phys_h = ((h as f64) * scale) as i32;

        // Clamp to image bounds
        let img_w = image.width() as i32;
        let img_h = image.height() as i32;
        let rx = phys_x.max(0).min(img_w - 1);
        let ry = phys_y.max(0).min(img_h - 1);
        let rw = phys_w.min(img_w - rx);
        let rh = phys_h.min(img_h - ry);

        if rw <= 0 || rh <= 0 {
            return Err("region is entirely outside the screen".to_string());
        }

        // Crop to the requested region
        let cropped = image::imageops::crop_imm(&image, rx as u32, ry as u32, rw as u32, rh as u32)
            .to_image();
        let cw = cropped.width() as i32;
        let ch = cropped.height() as i32;
        let rgba_data = cropped.into_raw();

        let len = rgba_data.len();
        let boxed = rgba_data.into_boxed_slice();
        let ptr = Box::into_raw(boxed) as *mut u8;

        *out_width = cw;
        *out_height = ch;
        *out_data = ptr;
        *out_len = len;

        Ok(())
    })
}

/// Frees a pixel buffer previously returned by a capture function.
///
/// # Safety
/// `data` must be a pointer returned by `jux_robot_capture_screen` or
/// `jux_robot_capture_region`, and `len` must be the associated length.
/// Calling this with any other pointer is undefined behavior.
#[no_mangle]
pub unsafe extern "C" fn jux_robot_free_capture(data: *mut u8, len: usize) {
    if !data.is_null() && len > 0 {
        // Reconstruct the boxed slice and let it drop
        let _ = Box::from_raw(std::slice::from_raw_parts_mut(data, len));
    }
}

/// Retrieves the color of a single pixel at the given absolute screen coordinates.
///
/// Automatically finds the monitor containing the point and converts to
/// monitor-local coordinates. Works correctly on multi-monitor setups where
/// coordinates may be negative (monitors above/left of primary).
///
/// # Parameters
/// - `x`, `y`: absolute screen coordinates (virtual desktop)
/// - `out_r`, `out_g`, `out_b`, `out_a`: receive the RGBA components (0–255)
#[no_mangle]
pub unsafe extern "C" fn jux_robot_pixel_color(
    x: i32,
    y: i32,
    out_r: *mut u8,
    out_g: *mut u8,
    out_b: *mut u8,
    out_a: *mut u8,
) -> JuxResult {
    ffi_try!({
        if out_r.is_null() || out_g.is_null() || out_b.is_null() || out_a.is_null() {
            return Err("null output pointer".to_string());
        }

        let monitors = Monitor::all().map_err(|e| format!("failed to enumerate monitors: {e}"))?;

        // Find the monitor that contains this point
        let (monitor, local_x, local_y) = find_monitor_for_point(&monitors, x, y)
            .ok_or_else(|| format!(
                "pixel ({x}, {y}) is not on any monitor"
            ))?;

        let image = monitor
            .capture_image()
            .map_err(|e| format!("pixel_color capture failed: {e}"))?;

        // Apply scale factor: screen coords are logical, capture is physical
        let scale = monitor.scale_factor().unwrap_or(1.0) as f64;
        let px = ((local_x as f64) * scale) as u32;
        let py = ((local_y as f64) * scale) as u32;

        if px >= image.width() || py >= image.height() {
            return Err(format!(
                "pixel ({x}, {y}) -> local ({px}, {py}) out of capture bounds ({}x{})",
                image.width(),
                image.height()
            ));
        }

        let pixel = image.get_pixel(px, py);
        *out_r = pixel[0];
        *out_g = pixel[1];
        *out_b = pixel[2];
        *out_a = pixel[3];

        Ok(())
    })
}

/// Finds the monitor that contains the given absolute screen point.
///
/// Returns a reference to the monitor and the point converted to
/// monitor-local coordinates. Uses the monitor's logical position
/// and physical size (divided by scale) for hit testing.
fn find_monitor_for_point(monitors: &[Monitor], x: i32, y: i32) -> Option<(&Monitor, i32, i32)> {
    for monitor in monitors {
        let (Ok(mx), Ok(my), Ok(pw), Ok(ph)) =
            (monitor.x(), monitor.y(), monitor.width(), monitor.height())
        else {
            continue;
        };
        let scale = monitor.scale_factor().unwrap_or(1.0) as f64;
        // Monitor dimensions from xcap are in physical pixels;
        // positions are in logical (virtual desktop) coordinates.
        // Logical width = physical width / scale
        let mw = (pw as f64 / scale) as i32;
        let mh = (ph as f64 / scale) as i32;

        if x >= mx && x < mx + mw && y >= my && y < my + mh {
            return Some((monitor, x - mx, y - my));
        }
    }
    // Fallback: if no exact hit, try the primary monitor
    for monitor in monitors {
        if monitor.is_primary().unwrap_or(false) {
            let mx = monitor.x().unwrap_or(0);
            let my = monitor.y().unwrap_or(0);
            return Some((monitor, x - mx, y - my));
        }
    }
    None
}

/// Returns the number of connected monitors.
///
/// # Parameters
/// - `out_count`: receives the monitor count
#[no_mangle]
pub unsafe extern "C" fn jux_robot_screen_count(out_count: *mut i32) -> JuxResult {
    ffi_try!({
        if out_count.is_null() {
            return Err("null output pointer".to_string());
        }
        let monitors = Monitor::all().map_err(|e| format!("failed to enumerate monitors: {e}"))?;
        *out_count = monitors.len() as i32;
        Ok(())
    })
}

/// Retrieves information about a specific monitor.
///
/// # Parameters
/// - `index`: zero-based monitor index
/// - `out_x`, `out_y`: receive the monitor's top-left position in virtual desktop coords
/// - `out_w`, `out_h`: receive the monitor's resolution in physical pixels
/// - `out_scale`: receives the DPI scale factor (e.g. 1.0, 1.25, 2.0)
/// - `out_primary`: receives 1 if this is the primary monitor, 0 otherwise
#[no_mangle]
pub unsafe extern "C" fn jux_robot_screen_info(
    index: i32,
    out_x: *mut i32,
    out_y: *mut i32,
    out_w: *mut i32,
    out_h: *mut i32,
    out_scale: *mut f64,
    out_primary: *mut i32,
) -> JuxResult {
    ffi_try!({
        if out_x.is_null()
            || out_y.is_null()
            || out_w.is_null()
            || out_h.is_null()
            || out_scale.is_null()
            || out_primary.is_null()
        {
            return Err("null output pointer".to_string());
        }

        let monitors = Monitor::all().map_err(|e| format!("failed to enumerate monitors: {e}"))?;
        let idx = index as usize;
        if idx >= monitors.len() {
            return Err(format!(
                "monitor index {idx} out of range (available: {})",
                monitors.len()
            ));
        }

        let monitor = &monitors[idx];

        let err = |e: xcap::XCapError| format!("failed to query monitor {idx}: {e}");
        *out_x = monitor.x().map_err(err)?;
        *out_y = monitor.y().map_err(err)?;
        *out_w = monitor.width().map_err(err)? as i32;
        *out_h = monitor.height().map_err(err)? as i32;
        *out_scale = monitor.scale_factor().map_err(err)? as f64;
        *out_primary = if monitor.is_primary().map_err(err)? { 1 } else { 0 };

        Ok(())
    })
}

/// Encodes raw RGBA pixel data as PNG in memory and returns the bytes.
///
/// This avoids file I/O and is much faster for small images (e.g., magnifier
/// frames). The caller must free the returned buffer via [`jux_robot_free_capture`].
///
/// # Parameters
/// - `data`: pointer to RGBA pixel data
/// - `len`: byte length of the pixel data
/// - `width`, `height`: image dimensions
/// - `out_png`: receives a pointer to the PNG byte buffer
/// - `out_png_len`: receives the byte length of the PNG buffer
#[no_mangle]
pub unsafe extern "C" fn jux_robot_encode_png(
    data: *const u8,
    len: usize,
    width: i32,
    height: i32,
    out_png: *mut *mut u8,
    out_png_len: *mut usize,
) -> JuxResult {
    ffi_try!({
        if data.is_null() || out_png.is_null() || out_png_len.is_null() {
            return Err("null pointer".to_string());
        }
        if width <= 0 || height <= 0 {
            return Err(format!("invalid dimensions: {width}x{height}"));
        }
        let expected_len = (width as usize) * (height as usize) * 4;
        if len != expected_len {
            return Err(format!("data length mismatch: expected {expected_len}, got {len}"));
        }

        let slice = std::slice::from_raw_parts(data, len);
        let img: ImageBuffer<Rgba<u8>, _> =
            ImageBuffer::from_raw(width as u32, height as u32, slice.to_vec())
                .ok_or_else(|| "failed to create image buffer".to_string())?;

        // Encode to PNG in memory
        let mut png_buf = Vec::new();
        let encoder = image::codecs::png::PngEncoder::new(std::io::Cursor::new(&mut png_buf));
        img.write_with_encoder(encoder)
            .map_err(|e| format!("PNG encoding failed: {e}"))?;

        let png_len = png_buf.len();
        let boxed = png_buf.into_boxed_slice();
        let ptr = Box::into_raw(boxed) as *mut u8;

        *out_png = ptr;
        *out_png_len = png_len;

        Ok(())
    })
}

/// Saves raw RGBA pixel data as a PNG file.
///
/// # Parameters
/// - `data`: pointer to RGBA pixel data
/// - `len`: byte length of the pixel data
/// - `width`, `height`: image dimensions
/// - `path`: UTF-8 file path to save to
#[no_mangle]
pub unsafe extern "C" fn jux_robot_save_png(
    data: *const u8,
    len: usize,
    width: i32,
    height: i32,
    path: *const c_char,
) -> JuxResult {
    save_image(data, len, width, height, path, ImageFormat::Png, 0)
}

/// Saves raw RGBA pixel data as a JPEG file.
///
/// # Parameters
/// - `data`: pointer to RGBA pixel data
/// - `len`: byte length of the pixel data
/// - `width`, `height`: image dimensions
/// - `path`: UTF-8 file path to save to
/// - `quality`: JPEG quality (1–100)
#[no_mangle]
pub unsafe extern "C" fn jux_robot_save_jpeg(
    data: *const u8,
    len: usize,
    width: i32,
    height: i32,
    path: *const c_char,
    quality: u8,
) -> JuxResult {
    save_image(data, len, width, height, path, ImageFormat::Jpeg, quality)
}

/// Saves raw RGBA pixel data as a BMP file.
///
/// # Parameters
/// - `data`: pointer to RGBA pixel data
/// - `len`: byte length of the pixel data
/// - `width`, `height`: image dimensions
/// - `path`: UTF-8 file path to save to
#[no_mangle]
pub unsafe extern "C" fn jux_robot_save_bmp(
    data: *const u8,
    len: usize,
    width: i32,
    height: i32,
    path: *const c_char,
) -> JuxResult {
    save_image(data, len, width, height, path, ImageFormat::Bmp, 0)
}

/// Internal helper: saves RGBA data to a file in the given format.
unsafe fn save_image(
    data: *const u8,
    len: usize,
    width: i32,
    height: i32,
    path: *const c_char,
    format: ImageFormat,
    quality: u8,
) -> JuxResult {
    ffi_try!({
        if data.is_null() {
            return Err("null data pointer".to_string());
        }
        if path.is_null() {
            return Err("null path pointer".to_string());
        }
        if width <= 0 || height <= 0 {
            return Err(format!("invalid dimensions: {width}x{height}"));
        }

        let expected_len = (width as usize) * (height as usize) * 4;
        if len != expected_len {
            return Err(format!(
                "data length mismatch: expected {expected_len}, got {len}"
            ));
        }

        let path_str = CStr::from_ptr(path)
            .to_str()
            .map_err(|e| format!("invalid UTF-8 in path: {e}"))?;
        let file_path = Path::new(path_str);

        // Ensure parent directory exists
        if let Some(parent) = file_path.parent() {
            if !parent.exists() {
                std::fs::create_dir_all(parent)
                    .map_err(|e| format!("failed to create directory: {e}"))?;
            }
        }

        let slice = std::slice::from_raw_parts(data, len);

        let img: ImageBuffer<Rgba<u8>, _> =
            ImageBuffer::from_raw(width as u32, height as u32, slice.to_vec())
                .ok_or_else(|| "failed to create image buffer".to_string())?;

        // For JPEG, we need to convert RGBA to RGB (JPEG doesn't support alpha)
        if format == ImageFormat::Jpeg {
            let rgb_img = image::DynamicImage::ImageRgba8(img).to_rgb8();
            let q = if quality == 0 { 85 } else { quality };
            let mut buf = std::io::BufWriter::new(
                std::fs::File::create(file_path)
                    .map_err(|e| format!("failed to create file: {e}"))?,
            );
            let encoder = image::codecs::jpeg::JpegEncoder::new_with_quality(&mut buf, q);
            rgb_img
                .write_with_encoder(encoder)
                .map_err(|e| format!("JPEG encoding failed: {e}"))?;
        } else {
            img.save_with_format(file_path, format)
                .map_err(|e| format!("image save failed: {e}"))?;
        }

        Ok(())
    })
}

/// Sleeps for the specified number of milliseconds.
///
/// This is a simple utility exposed via FFI so the Java side does not need
/// `Thread.sleep` (which requires handling `InterruptedException`).
///
/// # Parameters
/// - `millis`: sleep duration in milliseconds
#[no_mangle]
pub unsafe extern "C" fn jux_robot_delay(millis: u32) {
    std::thread::sleep(std::time::Duration::from_millis(millis as u64));
}
