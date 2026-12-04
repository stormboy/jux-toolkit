// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Raw video frames served to the page over the `jux://` protocol.
//!
//! A producer (for example a camera thread in Java) opens a named stream with [`jux_frames_open`], publishes
//! the latest frame with [`jux_frames_publish`], which copies the pixels once into a native buffer, and closes
//! it with [`jux_frames_close`]. The page fetches
//! `jux://localhost/__jux/frames/<name>`; the protocol handler hands that buffer to the webview as the response
//! body without copying it again, and the stream is empty until the next frame is published. A request with no
//! new frame gets `204 No Content`, so a page polling faster than the producer does not redraw old frames.
//!
//! Each body is a 16-byte little-endian header followed by the pixels, so the page needs no response headers:
//!
//! | bytes | value                                          |
//! |-------|------------------------------------------------|
//! | 0..4  | magic `JXF1`                                   |
//! | 4..8  | width (u32)                                    |
//! | 8..12 | height (u32)                                   |
//! | 12    | pixel format: 0 = BGRA, 1 = RGBA, 2 = RGB      |
//! | 13..16| reserved (0)                                   |
//!
//! Rows are tightly packed (`width * bytes_per_pixel`); the publisher removes any row padding.

use std::borrow::Cow;
use std::collections::HashMap;
use std::ffi::{c_char, CStr};
use std::sync::Mutex;

use wry::http::{header, Response};

use crate::{ffi_try, JuxResult};

/// Path prefix of frame streams on the `jux://` protocol.
pub(crate) const FRAMES_PATH: &str = "/__jux/frames/";

/// Size of the header before the pixels.
const HEADER_LEN: usize = 16;

/// Pixel formats, as the header's format byte.
const FORMAT_BGRA: u8 = 0;
const FORMAT_RGBA: u8 = 1;
const FORMAT_RGB: u8 = 2;

/// The latest unread frame of each stream, ready to be the response body.
static FRAMES: Mutex<Option<HashMap<String, Vec<u8>>>> = Mutex::new(None);

fn bytes_per_pixel(format: u8) -> Option<usize> {
    match format {
        FORMAT_BGRA | FORMAT_RGBA => Some(4),
        FORMAT_RGB => Some(3),
        _ => None,
    }
}

fn valid_name(name: &str) -> bool {
    !name.is_empty()
        && name.len() <= 64
        && name.bytes().all(|b| b.is_ascii_alphanumeric() || b == b'-' || b == b'_')
}

/// Publish the latest frame of a stream, replacing any frame the page has not fetched yet. The stream need not be
/// open, but until it is, a request with no frame waiting gets `404`.
///
/// - `name`: the stream name, `[A-Za-z0-9_-]{1,64}`; the page fetches `jux://localhost/__jux/frames/<name>`.
/// - `pixels`: the first pixel of the image.
/// - `width`, `height`: the image size in pixels.
/// - `stride`: bytes from one row to the next in `pixels` (at least `width * bytes per pixel`).
/// - `format`: 0 = BGRA, 1 = RGBA, 2 = RGB.
///
/// Safe to call from any thread. The pixels are copied before this returns.
#[no_mangle]
pub unsafe extern "C" fn jux_frames_publish(
    name: *const c_char,
    pixels: *const u8,
    width: u32,
    height: u32,
    stride: u32,
    format: u8,
) -> JuxResult {
    ffi_try!({
        if name.is_null() || pixels.is_null() {
            return Err("null name or pixels".to_string());
        }
        let name = CStr::from_ptr(name).to_str().map_err(|e| e.to_string())?;
        if !valid_name(name) {
            return Err(format!("invalid frame stream name: {name}"));
        }
        let bpp = bytes_per_pixel(format).ok_or_else(|| format!("unknown pixel format: {format}"))?;
        let (w, h, stride) = (width as usize, height as usize, stride as usize);
        let row = w.checked_mul(bpp).ok_or("frame too large")?;
        if w == 0 || h == 0 || stride < row {
            return Err(format!("bad frame size {width}x{height}, stride {stride}"));
        }

        // One allocation and one copy: header, then the rows without padding.
        let mut body = Vec::with_capacity(HEADER_LEN + row * h);
        body.extend_from_slice(b"JXF1");
        body.extend_from_slice(&width.to_le_bytes());
        body.extend_from_slice(&height.to_le_bytes());
        body.extend_from_slice(&[format, 0, 0, 0]);
        if stride == row {
            body.extend_from_slice(std::slice::from_raw_parts(pixels, row * h));
        } else {
            for y in 0..h {
                body.extend_from_slice(std::slice::from_raw_parts(pixels.add(y * stride), row));
            }
        }

        let mut guard = FRAMES.lock().unwrap();
        guard.get_or_insert_with(HashMap::new).insert(name.to_string(), body);
        Ok(())
    })
}

/// Marks a stream as existing without a frame yet, so the page gets `204` rather than `404` until the first frame.
#[no_mangle]
pub unsafe extern "C" fn jux_frames_open(name: *const c_char) -> JuxResult {
    ffi_try!({
        if name.is_null() {
            return Err("null name".to_string());
        }
        let name = CStr::from_ptr(name).to_str().map_err(|e| e.to_string())?;
        if !valid_name(name) {
            return Err(format!("invalid frame stream name: {name}"));
        }
        OPEN.lock().unwrap().get_or_insert_with(Vec::new).push(name.to_string());
        Ok(())
    })
}

/// Streams opened and not removed, so an empty stream answers 204, an unknown one 404.
static OPEN: Mutex<Option<Vec<String>>> = Mutex::new(None);

fn is_open(name: &str) -> bool {
    OPEN.lock().unwrap().as_ref().is_some_and(|names| names.iter().any(|n| n == name))
}

/// Forget a stream opened with `jux_frames_open`.
#[no_mangle]
pub unsafe extern "C" fn jux_frames_close(name: *const c_char) -> JuxResult {
    ffi_try!({
        if name.is_null() {
            return Err("null name".to_string());
        }
        let name = CStr::from_ptr(name).to_str().map_err(|e| e.to_string())?;
        if let Some(names) = OPEN.lock().unwrap().as_mut() {
            names.retain(|n| n != name);
        }
        if let Some(map) = FRAMES.lock().unwrap().as_mut() {
            map.remove(name);
        }
        Ok(())
    })
}

/// Answers a `jux://` request for a frame stream, or returns `None` if the path is not one, for the asset handler.
pub(crate) fn frame_response(path: &str) -> Option<Response<Cow<'static, [u8]>>> {
    let name = path.strip_prefix(FRAMES_PATH)?;
    let frame = FRAMES.lock().unwrap().as_mut().and_then(|map| map.remove(name));
    let response = Response::builder()
        .header(header::CACHE_CONTROL, "no-store")
        .header(header::ACCESS_CONTROL_ALLOW_ORIGIN, "*");
    Some(match frame {
        // The frame's buffer becomes the body: no copy.
        Some(body) => response
            .header(header::CONTENT_TYPE, "application/octet-stream")
            .body(Cow::Owned(body))
            .unwrap(),
        None if is_open(name) => response.status(204).body(Cow::Borrowed(&[][..])).unwrap(),
        None => response.status(404).body(Cow::Borrowed(&b"No such frame stream"[..])).unwrap(),
    })
}
