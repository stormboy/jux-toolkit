// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! jux-c-abi — C ABI bindings for wry/tao.
//!
//! All public functions are `extern "C"`, `#[no_mangle]`, and `unsafe`.
//! Every fallible function returns `JuxResult` — no panics across FFI.
//! Handle lifecycle: `Box::into_raw` to create, `Box::from_raw` in `_destroy` to reclaim.

pub mod app;
pub mod asset;
pub mod chrome;
pub mod dialog;
pub mod event;
pub mod frames;
pub mod ipc;
pub mod menu;
pub mod notification;
pub mod plugin;
pub mod robot;
pub mod strings;
pub mod title_bar;
pub mod tray;
pub mod webview;
pub mod window;

use std::ffi::{c_char, CString};
use std::os::raw::c_void;

/// ABI version encoded as 0xMMmmpp (major, minor, patch).
/// Returns 0x0002_0000 for version 2.0.0 (multi-window ABI).
#[no_mangle]
pub unsafe extern "C" fn jux_abi_version() -> u32 {
    0x0002_0000
}

/// Result type returned by all fallible C ABI functions.
/// code == 0 means success; code < 0 means error with a heap-allocated message.
/// The caller must free `message` via `jux_free_string()` when non-null.
#[repr(C)]
pub struct JuxResult {
    pub code: i32,
    pub message: *mut c_char,
}

impl JuxResult {
    /// Create a success result.
    pub fn ok() -> Self {
        JuxResult {
            code: 0,
            message: std::ptr::null_mut(),
        }
    }

    /// Create an error result with a heap-allocated message.
    pub fn err(msg: &str) -> Self {
        let c_msg = CString::new(msg).unwrap_or_else(|_| CString::new("unknown error").unwrap());
        JuxResult {
            code: -1,
            message: c_msg.into_raw(),
        }
    }
}

/// Callback for application run events (multi-window).
/// - window_id: native window pointer address (0 for global events)
/// - event_tag: identifies the event type (0=Ready, 1=CloseRequested, etc.)
/// - payload: optional JSON/string payload (may be null)
/// - ctx: opaque context pointer passed back to the caller
pub type JuxRunEventCallback =
    unsafe extern "C" fn(window_id: u64, event_tag: u32, payload: *const c_char, ctx: *mut c_void);

/// IPC handler callback — called when JavaScript invokes `__jux.invoke()`.
/// - webview_ptr: opaque pointer to the webview that sent the message
/// - request_id: unique ID for matching the response back to the JS Promise
/// - command: the command name (e.g. "greet")
/// - payload: JSON-encoded arguments
/// - ctx: opaque context pointer
pub type JuxIpcCallbackFn = unsafe extern "C" fn(
    webview_ptr: *mut c_void,
    request_id: i64,
    command: *const c_char,
    payload: *const c_char,
    ctx: *mut c_void,
);

/// Hit-test callback for custom titlebar regions.
/// Called on the Windows message thread. Must be FAST (no I/O).
/// Returns a Win32 HT* code (HTCLIENT=1, HTCAPTION=2, HTMINBUTTON=8,
/// HTMAXBUTTON=9, HTCLOSE=20, etc.)
///
/// - x: logical X relative to the window's top-left corner
/// - y: logical Y relative to the window's top-left corner
/// - is_on_resize_border: true if the point is within the native resize border
/// - ctx: opaque context pointer
pub type JuxHitTestCallback =
    unsafe extern "C" fn(x: i32, y: i32, is_on_resize_border: bool, ctx: *mut c_void) -> i32;

/// Asset descriptor returned by asset resolver callbacks.
/// The `data` pointer must remain valid until the resolver returns.
#[repr(C)]
pub struct JuxAsset {
    /// Pointer to the asset data bytes.
    pub data: *const u8,
    /// Length of the asset data in bytes.
    pub len: usize,
    /// MIME type of the asset (UTF-8 C string, e.g. "text/html").
    pub mime_type: *const c_char,
}

/// Asset resolver callback type.
/// Called with a URI string and the context pointer. Must return a `JuxAsset`.
/// Return a `JuxAsset` with `data` set to null if the asset is not found.
pub type JuxAssetResolverFn =
    unsafe extern "C" fn(uri: *const c_char, ctx: *mut c_void) -> JuxAsset;

/// Accelerator action callback type.
pub type JuxAcceleratorFn = unsafe extern "C" fn(ctx: *mut c_void);

/// Global hotkey event callback type.
/// - hotkey_id: the u32 ID returned by `jux_robot_hotkey_register`
/// - ctx: opaque context pointer passed back to the caller
pub type JuxHotkeyCallbackFn = unsafe extern "C" fn(hotkey_id: u32, ctx: *mut c_void);

/// Menu event callback type.
/// - event_type: 0 = click
/// - item_id: the string ID of the menu item
/// - checked: current checked state
/// - ctx: opaque context pointer
pub type JuxMenuEventFn = unsafe extern "C" fn(
    event_type: u32,
    item_id: *const c_char,
    checked: bool,
    ctx: *mut c_void,
);

/// Tray icon click callback type.
/// - event_type: 0 = click, 1 = double click
/// - button: 0 = left, 1 = right, 2 = middle
/// - ctx: opaque context pointer
pub type JuxTrayClickFn = unsafe extern "C" fn(
    event_type: u32,
    button: u32,
    ctx: *mut c_void,
);

// Re-export the menu item definition struct for cbindgen.
pub use menu::JuxMenuItemDef;

/// Macro to catch panics at the FFI boundary and convert them to JuxResult.
/// The body must return `Result<(), String>`.
macro_rules! ffi_try {
    ($body:expr) => {
        match std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| -> Result<(), String> {
            $body
        })) {
            Ok(Ok(())) => JuxResult::ok(),
            Ok(Err(e)) => JuxResult::err(&e),
            Err(_) => JuxResult::err("panic caught at FFI boundary"),
        }
    };
}

pub(crate) use ffi_try;
