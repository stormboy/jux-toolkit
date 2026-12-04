// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! WebView creation, navigation, JS evaluation, and DevTools.
//!
//! The webview is created with an IPC handler that bridges `window.ipc.postMessage`
//! to a C callback, which Java registers as a Panama upcall stub.
//!
//! IPC flow:
//! 1. JS calls `__jux.invoke("greet", {name: "World"})`
//! 2. JS generates unique request_id, stores Promise resolve/reject
//! 3. JS calls `window.ipc.postMessage(JSON.stringify({id, cmd, args}))`
//! 4. wry IPC handler fires -> parses JSON -> calls C callback(webview_ptr, request_id, cmd, args, ctx)
//! 5. Java receives via upcall -> dispatches to virtual thread -> handler returns result
//! 6. Java calls `jux_ipc_respond(request_id, result_json)` or `jux_ipc_respond_error(request_id, error)`
//! 7. C side evaluates `__jux_resolve(request_id, true/false, data)` in webview
//! 8. JS Promise resolves/rejects

use std::borrow::Cow;
use std::ffi::{c_char, c_void, CStr, CString};
use std::path::PathBuf;
use std::sync::atomic::{AtomicPtr, Ordering};
use std::sync::{Arc, Mutex};

use raw_window_handle::{HasWindowHandle, RawWindowHandle, WindowHandle};
use wry::http::{header, Response};
use wry::{WebContext, WebViewBuilder};

use crate::window::JuxWindow;
use crate::{ffi_try, JuxIpcCallbackFn, JuxResult};

/// Build a webview that fills a tao window.
///
/// On Linux, WebKitGTK cannot attach via a raw window handle (unsupported on
/// Wayland), so the webview is packed into tao's default GTK vbox instead,
/// which also makes it track the window size automatically.
fn build_for_window<'a>(
    builder: WebViewBuilder<'a>,
    window: &tao::window::Window,
) -> wry::Result<wry::WebView> {
    #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
    {
        use tao::platform::unix::WindowExtUnix;
        use wry::WebViewBuilderExtUnix;
        let vbox = window
            .default_vbox()
            .ok_or(wry::Error::UnsupportedWindowHandle)?;
        let webview = builder.build_gtk(vbox)?;
        crate::chrome::gtk_chrome::attach(&webview, window);
        Ok(webview)
    }
    #[cfg(not(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd")))]
    {
        builder.build(window)
    }
}

/// Opaque webview handle wrapping a `wry::WebView`.
pub struct JuxWebView {
    pub(crate) webview: wry::WebView,
    pub(crate) _context: WebContext,
}

// ── IPC callback registry ───────────────────────────────────────

/// Global IPC callback and context.
struct IpcCallbackEntry {
    cb: JuxIpcCallbackFn,
    ctx: *mut c_void,
}
unsafe impl Send for IpcCallbackEntry {}
unsafe impl Sync for IpcCallbackEntry {}

static IPC_CALLBACK: Mutex<Option<IpcCallbackEntry>> = Mutex::new(None);

/// Register the global IPC callback that receives messages from JavaScript.
/// Must be called before creating any webviews.
///
/// The callback receives:
/// - webview_ptr: the webview handle that received the message
/// - request_id: unique ID for response matching
/// - command: the command name
/// - payload: JSON-encoded arguments
/// - ctx: the opaque context pointer passed here
#[no_mangle]
pub unsafe extern "C" fn jux_ipc_set_handler(callback: JuxIpcCallbackFn, ctx: *mut c_void) {
    let mut guard = IPC_CALLBACK.lock().unwrap();
    *guard = Some(IpcCallbackEntry { cb: callback, ctx });
}

// ── JS initialization script ────────────────────────────────────

/// The JavaScript bridge injected into every webview.
/// Provides `window.__jux.invoke(cmd, args)` that returns a Promise.
const INIT_SCRIPT: &str = r#"
(function() {
    // Pending promise resolvers keyed by request ID
    const pending = new Map();
    let nextId = 1;

    // Called by the native side via evaluate_script to resolve/reject a pending promise
    window.__jux_resolve = function(id, ok, data) {
        const p = pending.get(id);
        if (p) {
            pending.delete(id);
            if (ok) {
                try { p.resolve(JSON.parse(data)); }
                catch(_) { p.resolve(data); }
            } else {
                p.reject(new Error(data));
            }
        }
    };

    window.__jux = {
        // invoke(command, args) -> Promise
        invoke: function(command, args) {
            return new Promise(function(resolve, reject) {
                const id = nextId++;
                pending.set(id, { resolve, reject });
                const payload = JSON.stringify({
                    id: id,
                    cmd: command,
                    args: args || {}
                });
                window.ipc.postMessage(payload);
            });
        },

        // Event listeners
        _listeners: {},

        // listen(event, callback) -> unlisten function
        listen: function(event, callback) {
            if (!this._listeners[event]) this._listeners[event] = [];
            this._listeners[event].push(callback);
            return function() {
                const arr = window.__jux._listeners[event];
                if (arr) {
                    const idx = arr.indexOf(callback);
                    if (idx >= 0) arr.splice(idx, 1);
                }
            };
        },

        // emit(event, payload) — dispatches to JS listeners
        emit: function(event, payload) {
            const arr = this._listeners[event];
            if (arr) {
                arr.forEach(function(cb) {
                    try { cb(payload); } catch(e) { console.error('Event listener error:', e); }
                });
            }
        }
    };

    // Auto-signal readiness after DOM is fully loaded
    window.addEventListener('load', function() {
        setTimeout(function() {
            window.__jux.invoke('__jux_ready', {}).catch(function(){});
        }, 50);
    });
})();
"#;

// ── Cross-thread webview creation ────────────────────────────────

/// Posts webview creation to a secondary window's event loop and blocks
/// until the result is ready. Returns the webview handle via `out`.
unsafe fn create_webview_on_thread(
    proxy: &tao::event_loop::EventLoopProxy<crate::app::UserEvent>,
    win_ptr: *mut c_void,
    devtools: bool,
    asset_dir: Option<String>,
    initial_url: Option<String>,
    out: *mut *mut c_void,
) -> JuxResult {
    use crate::app::{SendPtr, UserEvent};

    let result_pair = std::sync::Arc::new((
        std::sync::Mutex::new(None::<SendPtr>),
        std::sync::Condvar::new(),
    ));

    if proxy.send_event(UserEvent::CreateWebView {
        win_ptr,
        devtools,
        asset_dir,
        initial_url,
        result: std::sync::Arc::clone(&result_pair),
    }).is_err() {
        return JuxResult::err("event loop closed");
    }

    let (lock, cvar) = &*result_pair;
    let mut created = lock.lock().unwrap();
    while created.is_none() {
        created = cvar.wait(created).unwrap();
    }
    let wv_ptr = created.as_ref().unwrap().0;
    if wv_ptr.is_null() {
        return JuxResult::err("Failed to create webview on window thread");
    }
    *out = wv_ptr;
    JuxResult::ok()
}

/// Internal webview creation — called on the window's own thread.
/// Returns the raw webview pointer (null on failure).
pub(crate) unsafe fn create_webview_impl(
    win_ptr: *mut c_void,
    devtools: bool,
    asset_dir: Option<&str>,
    initial_url: Option<&str>,
) -> *mut c_void {
    if win_ptr.is_null() {
        return std::ptr::null_mut();
    }
    let win = &*(win_ptr as *const JuxWindow);

    let data_dir: PathBuf = dirs_next::data_local_dir()
        .unwrap_or_else(|| PathBuf::from("."))
        .join(".jux")
        .join("webview");
    std::fs::create_dir_all(&data_dir).ok();

    let mut context = wry::WebContext::new(Some(data_dir));

    let mut builder = wry::WebViewBuilder::with_web_context(&mut context)
        .with_devtools(devtools)
        .with_initialization_script(INIT_SCRIPT)
        .with_background_color((16, 16, 24, 255));

    // Shared pointer for IPC handler
    let wv_ptr_holder: Arc<AtomicPtr<c_void>> =
        Arc::new(AtomicPtr::new(std::ptr::null_mut()));
    let wv_ptr_for_ipc = Arc::clone(&wv_ptr_holder);

    builder = builder.with_ipc_handler(move |request| {
        let body = request.body();
        let callback_entry = {
            let guard = IPC_CALLBACK.lock().unwrap();
            guard.as_ref().map(|e| (e.cb, e.ctx))
        };
        if let Some((cb, ctx)) = callback_entry {
            if let Ok(parsed) = serde_json::from_str::<serde_json::Value>(body.as_str()) {
                let request_id = parsed.get("id").and_then(|v| v.as_i64()).unwrap_or(0);
                let command = parsed.get("cmd").and_then(|v| v.as_str()).unwrap_or("");
                let args = parsed.get("args").map(|v| v.to_string()).unwrap_or_else(|| "{}".to_string());
                if let (Ok(c_cmd), Ok(c_args)) = (CString::new(command), CString::new(args)) {
                    let wv = wv_ptr_for_ipc.load(Ordering::Relaxed);
                    crate::ipc::register_pending_request(request_id, wv);
                    let _ = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
                        cb(wv, request_id, c_cmd.as_ptr(), c_args.as_ptr(), ctx);
                    }));
                }
            }
        }
    });

    // Asset protocol
    if let Some(dir) = asset_dir {
        let base = PathBuf::from(dir);
        builder = builder.with_custom_protocol("jux".to_string(), move |_id, request| {
            let path = request.uri().path();
            // Raw video frames published from the host (frames.rs)
            if let Some(response) = crate::frames::frame_response(path) {
                return response;
            }
            let path = if path == "/" { "/index.html" } else { path };
            let file_path = base.join(path.trim_start_matches('/'));
            let canonical = match file_path.canonicalize() {
                Ok(p) => p,
                Err(_) => return wry::http::Response::builder()
                    .status(404)
                    .body(Cow::Borrowed(b"Not Found" as &[u8]))
                    .unwrap(),
            };
            if !canonical.starts_with(&base) {
                return wry::http::Response::builder()
                    .status(403)
                    .body(Cow::Borrowed(b"Forbidden" as &[u8]))
                    .unwrap();
            }
            match std::fs::read(&canonical) {
                Ok(data) => {
                    let mime = guess_mime(canonical.to_str().unwrap_or(""));
                    wry::http::Response::builder()
                        .header(wry::http::header::CONTENT_TYPE, mime)
                        .body(Cow::Owned(data))
                        .unwrap()
                }
                Err(_) => wry::http::Response::builder()
                    .status(404)
                    .body(Cow::Borrowed(b"Not Found" as &[u8]))
                    .unwrap(),
            }
        });
    }

    // Initial URL
    if let Some(url) = initial_url {
        builder = builder.with_url(url);
    }

    let result = build_for_window(builder, &win.window);

    match result {
        Ok(webview) => {
            #[cfg(target_os = "windows")]
            {
                set_status_bar_enabled_impl(&webview, false);
            }
            let handle = JuxWebView { webview, _context: context };
            let raw = Box::into_raw(Box::new(handle));
            wv_ptr_holder.store(raw as *mut c_void, Ordering::Relaxed);
            crate::app::register_webview(win.window.id(), raw as *mut c_void);
            raw as *mut c_void
        }
        Err(e) => {
            eprintln!("[JUX] Failed to create webview: {e}");
            std::ptr::null_mut()
        }
    }
}

// ── WebView creation (main thread) ──────────────────────────────

/// Create a webview attached to the given window.
/// If the window has its own event loop (secondary window), the creation is
/// posted to that thread (WebView2 requires same-thread creation) and this
/// call blocks until the webview is ready.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_create(
    win: *mut c_void,
    devtools_enabled: bool,
    out: *mut *mut c_void,
) -> JuxResult {
    // Check if this is a secondary window with its own event loop
    if !win.is_null() {
        let jux_win = &*(win as *const crate::window::JuxWindow);
        if let Some(ref proxy) = jux_win.own_proxy {
            return create_webview_on_thread(proxy, win, devtools_enabled, None, None, out);
        }
    }
    jux_webview_create_with_assets(
        win,
        devtools_enabled,
        std::ptr::null(),
        std::ptr::null(),
        out,
    )
}

/// Create a webview with asset protocol and optional initial URL.
///
/// - `asset_dir_ptr`: path to a directory for the `jux://` protocol. NULL to disable.
/// - `initial_url_ptr`: URL to load initially. NULL to load nothing.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_create_with_assets(
    win: *mut c_void,
    devtools_enabled: bool,
    asset_dir_ptr: *const c_char,
    initial_url_ptr: *const c_char,
    out: *mut *mut c_void,
) -> JuxResult {
    // Check if this is a secondary window — route creation to its thread
    if !win.is_null() {
        let jux_win = &*(win as *const JuxWindow);
        if let Some(ref proxy) = jux_win.own_proxy {
            let asset_dir = if !asset_dir_ptr.is_null() {
                Some(CStr::from_ptr(asset_dir_ptr).to_str().unwrap_or("").to_string())
            } else { None };
            let initial_url = if !initial_url_ptr.is_null() {
                Some(CStr::from_ptr(initial_url_ptr).to_str().unwrap_or("").to_string())
            } else { None };
            return create_webview_on_thread(proxy, win, devtools_enabled, asset_dir, initial_url, out);
        }
    }

    ffi_try!({
        if win.is_null() {
            return Err("null window handle".to_string());
        }
        let win = &*(win as *const JuxWindow);

        // WebView2 on Windows needs a writable data directory
        let data_dir: PathBuf = dirs_next::data_local_dir()
            .unwrap_or_else(|| PathBuf::from("."))
            .join(".jux")
            .join("webview");
        std::fs::create_dir_all(&data_dir).ok();

        let mut context = WebContext::new(Some(data_dir));

        let mut builder = WebViewBuilder::with_web_context(&mut context)
            .with_devtools(devtools_enabled)
            .with_initialization_script(INIT_SCRIPT)
            // Dark background to prevent white flash before content renders
            .with_background_color((16, 16, 24, 255));

        // Shared pointer to the webview — set after Box::into_raw below.
        // The IPC closure captures this Arc so it can pass the webview pointer
        // to register_pending_request and the IPC callback.
        let wv_ptr_holder: Arc<AtomicPtr<c_void>> =
            Arc::new(AtomicPtr::new(std::ptr::null_mut()));
        let wv_ptr_for_ipc = Arc::clone(&wv_ptr_holder);

        // Set up IPC handler — parses JSON, extracts id/cmd/args, calls C callback
        builder = builder.with_ipc_handler(move |request| {
            let body = request.body();
            let callback_entry = {
                let guard = IPC_CALLBACK.lock().unwrap();
                guard.as_ref().map(|e| (e.cb, e.ctx))
            };
            if let Some((cb, ctx)) = callback_entry {
                if let Ok(parsed) = serde_json::from_str::<serde_json::Value>(body.as_str()) {
                    let request_id = parsed
                        .get("id")
                        .and_then(|v| v.as_i64())
                        .unwrap_or(0);
                    let command = parsed
                        .get("cmd")
                        .and_then(|v| v.as_str())
                        .unwrap_or("");
                    let args = parsed
                        .get("args")
                        .map(|v| v.to_string())
                        .unwrap_or_else(|| "{}".to_string());

                    if let (Ok(c_cmd), Ok(c_args)) =
                        (CString::new(command), CString::new(args))
                    {
                        // Get the webview pointer for this IPC request
                        let wv_ptr = wv_ptr_for_ipc.load(Ordering::Relaxed);

                        // Register with the webview pointer for response routing
                        crate::ipc::register_pending_request(request_id, wv_ptr);

                        let result = std::panic::catch_unwind(
                            std::panic::AssertUnwindSafe(|| unsafe {
                                cb(
                                    wv_ptr,
                                    request_id,
                                    c_cmd.as_ptr(),
                                    c_args.as_ptr(),
                                    ctx,
                                );
                            }),
                        );
                        if result.is_err() {
                            eprintln!(
                                "[JUX] Panic in IPC callback for request {request_id}"
                            );
                        }
                    }
                }
            }
        });

        // Register custom protocol to serve assets from a directory
        let asset_dir_str = if !asset_dir_ptr.is_null() {
            Some(
                CStr::from_ptr(asset_dir_ptr)
                    .to_str()
                    .unwrap_or("")
                    .to_string(),
            )
        } else {
            None
        };

        if let Some(ref dir) = asset_dir_str {
            let base = PathBuf::from(dir.clone());
            builder =
                builder.with_custom_protocol("jux".to_string(), move |_id, request| {
                    let path = request.uri().path();
                    // Raw video frames published from the host (frames.rs)
                    if let Some(response) = crate::frames::frame_response(path) {
                        return response;
                    }
                    let path = if path == "/" { "/index.html" } else { path };
                    let file_path = base.join(path.trim_start_matches('/'));

                    // Prevent path traversal — canonicalize and verify the resolved
                    // path stays within the asset base directory.
                    let canonical = match file_path.canonicalize() {
                        Ok(p) => p,
                        Err(_) => return not_found_response(),
                    };
                    let canonical_base = match base.canonicalize() {
                        Ok(p) => p,
                        Err(_) => return not_found_response(),
                    };
                    if !canonical.starts_with(&canonical_base) {
                        return not_found_response();
                    }

                    match std::fs::read(&canonical) {
                        Ok(data) => {
                            let mime = guess_mime(path);
                            Response::builder()
                                .header(header::CONTENT_TYPE, mime)
                                .body(Cow::from(data))
                                .unwrap()
                        }
                        Err(_) => not_found_response(),
                    }
                });
        }

        // Set initial URL on the builder if provided
        if !initial_url_ptr.is_null() {
            let url = CStr::from_ptr(initial_url_ptr).to_str().unwrap_or("");
            if !url.is_empty() {
                builder = builder.with_url(url);
            }
        }

        let webview = build_for_window(builder, &win.window)
            .map_err(|e| format!("Failed to create webview: {e}"))?;

        // Disable the WebView2 status bar by default on Windows — it shows a
        // "width × height" overlay in the bottom-left corner during window resize.
        #[cfg(target_os = "windows")]
        {
            set_status_bar_enabled_impl(&webview, false);
        }

        let handle = JuxWebView {
            webview,
            _context: context,
        };
        let raw = Box::into_raw(Box::new(handle));

        // Set the webview pointer so the IPC handler closure can access it
        wv_ptr_holder.store(raw as *mut c_void, Ordering::Relaxed);

        // Register with the event loop so resize events reach this webview
        crate::app::register_webview(win.window.id(), raw as *mut c_void);

        *out = raw as *mut c_void;
        Ok(())
    })
}

/// Destroy a webview handle.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_destroy(ptr: *mut c_void) {
    if !ptr.is_null() {
        drop(Box::from_raw(ptr as *mut JuxWebView));
    }
}

// ── Navigation ──────────────────────────────────────────────────

/// Navigate the webview to a URL.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_load_url(
    wv: *mut c_void,
    url: *const c_char,
) -> JuxResult {
    ffi_try!({
        if wv.is_null() || url.is_null() {
            return Err("null argument".to_string());
        }
        let url_str = CStr::from_ptr(url).to_str().map_err(|e| format!("{e}"))?.to_string();
        // Route through proxy if this webview is on a secondary thread
        if let Some(proxy) = crate::app::resolve_own_proxy_for_webview(wv) {
            proxy.send_event(crate::app::UserEvent::LoadUrl(wv, url_str))
                .map_err(|_| "event loop closed".to_string())?;
        } else {
            let wv_ref = &*(wv as *const JuxWebView);
            wv_ref.webview.load_url(&url_str).map_err(|e| format!("{e}"))?;
        }
        Ok(())
    })
}

/// Load HTML content directly into the webview.
/// Routes through the window's event loop if on a secondary thread.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_load_html(
    wv: *mut c_void,
    html: *const c_char,
) -> JuxResult {
    ffi_try!({
        if wv.is_null() || html.is_null() {
            return Err("null argument".to_string());
        }
        let html_str = CStr::from_ptr(html).to_str().map_err(|e| format!("{e}"))?.to_string();
        if let Some(proxy) = crate::app::resolve_own_proxy_for_webview(wv) {
            proxy.send_event(crate::app::UserEvent::LoadHtml(wv, html_str))
                .map_err(|_| "event loop closed".to_string())?;
        } else {
            let wv_ref = &*(wv as *const JuxWebView);
            wv_ref.webview.load_html(&html_str).map_err(|e| format!("{e}"))?;
        }
        Ok(())
    })
}

// ── JS Evaluation ───────────────────────────────────────────────

/// Evaluate JavaScript in the webview. Fire-and-forget — no result callback.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_evaluate_script(
    wv: *mut c_void,
    js: *const c_char,
) -> JuxResult {
    ffi_try!({
        if wv.is_null() || js.is_null() {
            return Err("null argument".to_string());
        }
        let js_str = CStr::from_ptr(js).to_str().map_err(|e| format!("{e}"))?.to_string();
        if let Some(proxy) = crate::app::resolve_own_proxy_for_webview(wv) {
            proxy.send_event(crate::app::UserEvent::EvalJs(wv, js_str))
                .map_err(|_| "event loop closed".to_string())?;
        } else {
            let wv_ref = &*(wv as *const JuxWebView);
            wv_ref.webview.evaluate_script(&js_str).map_err(|e| format!("{e}"))?;
        }
        Ok(())
    })
}

// ── DevTools ────────────────────────────────────────────────────

/// Open the browser DevTools panel for the webview.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_open_devtools(wv: *mut c_void) {
    if wv.is_null() {
        return;
    }
    let wv = &*(wv as *const JuxWebView);
    #[cfg(any(
        debug_assertions,
        target_os = "macos",
        target_os = "windows",
        target_os = "linux"
    ))]
    {
        wv.webview.open_devtools();
    }
}

/// Close the browser DevTools panel for the webview.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_close_devtools(wv: *mut c_void) {
    if wv.is_null() {
        return;
    }
    let wv = &*(wv as *const JuxWebView);
    #[cfg(any(
        debug_assertions,
        target_os = "macos",
        target_os = "windows",
        target_os = "linux"
    ))]
    {
        wv.webview.close_devtools();
    }
}

/// Check whether the DevTools panel is currently open.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_is_devtools_open(wv: *mut c_void) -> bool {
    if wv.is_null() {
        return false;
    }
    let wv = &*(wv as *const JuxWebView);
    #[cfg(any(
        debug_assertions,
        target_os = "macos",
        target_os = "windows",
        target_os = "linux"
    ))]
    {
        return wv.webview.is_devtools_open();
    }
    #[cfg(not(any(
        debug_assertions,
        target_os = "macos",
        target_os = "windows",
        target_os = "linux"
    )))]
    {
        false
    }
}

// ── Other controls ──────────────────────────────────────────────

/// Set the zoom level of the webview. 1.0 = 100%.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_set_zoom(
    wv: *mut c_void,
    factor: f64,
) -> JuxResult {
    ffi_try!({
        if wv.is_null() {
            return Err("null webview".to_string());
        }
        let wv = &*(wv as *const JuxWebView);
        wv.webview.zoom(factor).map_err(|e| format!("{e}"))?;
        Ok(())
    })
}

/// Set the background color of the webview (RGBA).
#[no_mangle]
pub unsafe extern "C" fn jux_webview_set_background_color(
    wv: *mut c_void,
    r: u8,
    g: u8,
    b: u8,
    a: u8,
) -> JuxResult {
    ffi_try!({
        if wv.is_null() {
            return Err("null webview".to_string());
        }
        let wv = &*(wv as *const JuxWebView);
        wv.webview
            .set_background_color((r, g, b, a))
            .map_err(|e| format!("{e}"))?;
        Ok(())
    })
}

/// Clear all browsing data (cookies, cache, local storage, etc.)
#[no_mangle]
pub unsafe extern "C" fn jux_webview_clear_all_browsing_data(
    wv: *mut c_void,
) -> JuxResult {
    ffi_try!({
        if wv.is_null() {
            return Err("null webview".to_string());
        }
        let wv = &*(wv as *const JuxWebView);
        wv.webview
            .clear_all_browsing_data()
            .map_err(|e| format!("{e}"))?;
        Ok(())
    })
}

/// Print the current webview content.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_print(wv: *mut c_void) -> JuxResult {
    ffi_try!({
        if wv.is_null() {
            return Err("null webview".to_string());
        }
        let wv = &*(wv as *const JuxWebView);
        wv.webview.print().map_err(|e| format!("{e}"))?;
        Ok(())
    })
}

// ── Child webview (embedded in external HWND) ───────────────────

/// Wrapper around a raw window handle (HWND on Windows) so we can implement
/// `HasWindowHandle` for wry's `build_as_child`.
struct ParentWindow(isize);

#[cfg(target_os = "windows")]
impl HasWindowHandle for ParentWindow {
    fn window_handle(&self) -> Result<WindowHandle<'_>, raw_window_handle::HandleError> {
        let handle = raw_window_handle::Win32WindowHandle::new(
            std::num::NonZeroIsize::new(self.0)
                .ok_or(raw_window_handle::HandleError::Unavailable)?,
        );
        let raw = RawWindowHandle::Win32(handle);
        Ok(unsafe { WindowHandle::borrow_raw(raw) })
    }
}

#[cfg(target_os = "macos")]
impl HasWindowHandle for ParentWindow {
    fn window_handle(&self) -> Result<WindowHandle<'_>, raw_window_handle::HandleError> {
        let mut handle = raw_window_handle::AppKitWindowHandle::new(
            std::ptr::NonNull::new(self.0 as *mut std::ffi::c_void)
                .ok_or(raw_window_handle::HandleError::Unavailable)?,
        );
        let raw = RawWindowHandle::AppKit(handle);
        Ok(unsafe { WindowHandle::borrow_raw(raw) })
    }
}

#[cfg(target_os = "linux")]
impl HasWindowHandle for ParentWindow {
    fn window_handle(&self) -> Result<WindowHandle<'_>, raw_window_handle::HandleError> {
        let handle = raw_window_handle::XlibWindowHandle::new(self.0 as u64);
        let raw = RawWindowHandle::Xlib(handle);
        Ok(unsafe { WindowHandle::borrow_raw(raw) })
    }
}

/// Create a webview as a child of an existing native window handle (HWND on Windows).
/// This can be used to embed a webview inside an external host window.
///
/// # Parameters
/// - `parent_hwnd`: The native window handle (HWND on Windows, NSView* on macOS, XWindow on Linux)
/// - `x, y, width, height`: Position and size within the parent window (logical pixels)
/// - `devtools`: Whether to enable DevTools
/// - `out`: Output pointer for the created webview handle
#[no_mangle]
pub unsafe extern "C" fn jux_webview_create_child(
    parent_hwnd: isize,
    x: i32,
    y: i32,
    width: i32,
    height: i32,
    devtools: bool,
    out: *mut *mut c_void,
) -> JuxResult {
    ffi_try!({
        if parent_hwnd == 0 {
            return Err("null parent window handle".to_string());
        }
        if out.is_null() {
            return Err("null output pointer".to_string());
        }

        let parent = ParentWindow(parent_hwnd);

        // WebView2 on Windows needs a writable data directory
        let data_dir: PathBuf = dirs_next::data_local_dir()
            .unwrap_or_else(|| PathBuf::from("."))
            .join(".jux")
            .join("webview");
        std::fs::create_dir_all(&data_dir).ok();

        let mut context = WebContext::new(Some(data_dir));

        let mut builder = WebViewBuilder::with_web_context(&mut context)
            .with_devtools(devtools)
            .with_initialization_script(INIT_SCRIPT)
            .with_background_color((16, 16, 24, 255))
            .with_bounds(wry::Rect {
                position: wry::dpi::Position::Logical(wry::dpi::LogicalPosition::new(
                    x as f64, y as f64,
                )),
                size: wry::dpi::Size::Logical(wry::dpi::LogicalSize::new(
                    width as f64,
                    height as f64,
                )),
            });

        // Shared pointer for child webview — same pattern as jux_webview_create_with_assets
        let child_wv_ptr: Arc<AtomicPtr<c_void>> =
            Arc::new(AtomicPtr::new(std::ptr::null_mut()));
        let child_wv_for_ipc = Arc::clone(&child_wv_ptr);

        // Set up IPC handler — same as jux_webview_create_with_assets
        builder = builder.with_ipc_handler(move |request| {
            let body = request.body();
            let callback_entry = {
                let guard = IPC_CALLBACK.lock().unwrap();
                guard.as_ref().map(|e| (e.cb, e.ctx))
            };
            if let Some((cb, ctx)) = callback_entry {
                if let Ok(parsed) = serde_json::from_str::<serde_json::Value>(body.as_str()) {
                    let request_id = parsed
                        .get("id")
                        .and_then(|v| v.as_i64())
                        .unwrap_or(0);
                    let command = parsed
                        .get("cmd")
                        .and_then(|v| v.as_str())
                        .unwrap_or("");
                    let args = parsed
                        .get("args")
                        .map(|v| v.to_string())
                        .unwrap_or_else(|| "{}".to_string());

                    if let (Ok(c_cmd), Ok(c_args)) =
                        (CString::new(command), CString::new(args))
                    {
                        let wv_ptr = child_wv_for_ipc.load(Ordering::Relaxed);
                        crate::ipc::register_pending_request(request_id, wv_ptr);

                        unsafe {
                            cb(
                                wv_ptr,
                                request_id,
                                c_cmd.as_ptr(),
                                c_args.as_ptr(),
                                ctx,
                            );
                        }
                    }
                }
            }
        });

        let webview = builder
            .build_as_child(&parent)
            .map_err(|e| format!("Failed to create child webview: {e}"))?;

        let handle = JuxWebView {
            webview,
            _context: context,
        };
        let raw = Box::into_raw(Box::new(handle));

        // Set the pointer so the IPC handler can access it
        child_wv_ptr.store(raw as *mut c_void, Ordering::Relaxed);
        *out = raw as *mut c_void;
        Ok(())
    })
}

/// Resize and reposition a child webview within its parent.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_set_bounds(
    wv: *mut c_void,
    x: i32,
    y: i32,
    width: i32,
    height: i32,
) -> JuxResult {
    ffi_try!({
        if wv.is_null() {
            return Err("null webview".to_string());
        }
        let wv = &*(wv as *const JuxWebView);
        wv.webview
            .set_bounds(wry::Rect {
                position: wry::dpi::Position::Logical(wry::dpi::LogicalPosition::new(
                    x as f64, y as f64,
                )),
                size: wry::dpi::Size::Logical(wry::dpi::LogicalSize::new(
                    width as f64,
                    height as f64,
                )),
            })
            .map_err(|e| format!("Failed to set bounds: {e}"))?;
        Ok(())
    })
}

/// Forward a mouse event to the webview. Typically not needed on Windows
/// since child HWNDs receive mouse events automatically.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_send_mouse_event(
    wv: *mut c_void,
    _event_type: i32, // 0=move, 1=down, 2=up, 3=wheel
    _x: i32,
    _y: i32,
    _button: i32, // 0=left, 1=right, 2=middle
    _delta: i32,  // scroll delta for wheel events
) -> JuxResult {
    ffi_try!({
        if wv.is_null() {
            return Err("null webview".to_string());
        }
        // On Windows, child HWNDs receive mouse events automatically via the
        // message pump. This stub exists for future platform support where
        // manual event forwarding may be required.
        Ok(())
    })
}

/// Forward a key event to the webview. Typically not needed on Windows.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_send_key_event(
    wv: *mut c_void,
    _event_type: i32, // 0=keydown, 1=keyup
    _key_code: i32,
    _modifiers: i32, // bitmask: 1=ctrl, 2=shift, 4=alt, 8=meta
) -> JuxResult {
    ffi_try!({
        if wv.is_null() {
            return Err("null webview".to_string());
        }
        // On Windows, child HWNDs receive key events automatically via the
        // message pump. This stub exists for future platform support where
        // manual event forwarding may be required.
        Ok(())
    })
}

// ── Helpers ─────────────────────────────────────────────────────

/// Returns a 404 "Not Found" HTTP response for the custom protocol handler.
fn not_found_response() -> Response<Cow<'static, [u8]>> {
    Response::builder()
        .status(404)
        .body(Cow::from(b"Not Found".to_vec()))
        .unwrap()
}

/// Guess MIME type from file path extension.
fn guess_mime(path: &str) -> &'static str {
    if path.ends_with(".html") || path.ends_with(".htm") {
        return "text/html";
    }
    if path.ends_with(".css") {
        return "text/css";
    }
    if path.ends_with(".js") || path.ends_with(".mjs") {
        return "application/javascript";
    }
    if path.ends_with(".json") {
        return "application/json";
    }
    if path.ends_with(".png") {
        return "image/png";
    }
    if path.ends_with(".jpg") || path.ends_with(".jpeg") {
        return "image/jpeg";
    }
    if path.ends_with(".gif") {
        return "image/gif";
    }
    if path.ends_with(".svg") {
        return "image/svg+xml";
    }
    if path.ends_with(".ico") {
        return "image/x-icon";
    }
    if path.ends_with(".woff") {
        return "font/woff";
    }
    if path.ends_with(".woff2") {
        return "font/woff2";
    }
    if path.ends_with(".ttf") {
        return "font/ttf";
    }
    if path.ends_with(".otf") {
        return "font/otf";
    }
    if path.ends_with(".wasm") {
        return "application/wasm";
    }
    if path.ends_with(".mp3") {
        return "audio/mpeg";
    }
    if path.ends_with(".mp4") {
        return "video/mp4";
    }
    if path.ends_with(".webp") {
        return "image/webp";
    }
    if path.ends_with(".webm") {
        return "video/webm";
    }
    "application/octet-stream"
}

// ── Status Bar ──────────────────────────────────────────────────

/// Internal helper: enable or disable the WebView2 status bar.
///
/// The status bar is the overlay in the bottom-left corner that shows
/// the current page dimensions ("width × height") during window resize,
/// and also shows link URLs on hover. On non-Windows platforms this is
/// a no-op.
#[cfg(target_os = "windows")]
fn set_status_bar_enabled_impl(webview: &wry::WebView, enabled: bool) {
    use wry::WebViewExtWindows;
    unsafe {
        let controller = webview.controller();
        if let Ok(wv) = controller.CoreWebView2() {
            if let Ok(settings) = wv.Settings() {
                let _ = settings.SetIsStatusBarEnabled(enabled);
            }
        }
    }
}

/// Enable or disable the WebView2 status bar for a webview.
///
/// When disabled, the resize dimension overlay ("width × height") and
/// link-hover URL display in the bottom-left corner are hidden.
///
/// On non-Windows platforms this is a no-op and always returns success.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_set_status_bar_enabled(
    ptr: *mut c_void,
    enabled: bool,
) -> JuxResult {
    ffi_try!({
        if ptr.is_null() {
            return Err("webview pointer is null".into());
        }
        let wv = &*(ptr as *const JuxWebView);
        #[cfg(target_os = "windows")]
        {
            set_status_bar_enabled_impl(&wv.webview, enabled);
        }
        #[cfg(not(target_os = "windows"))]
        {
            let _ = (wv, enabled);
        }
        Ok(())
    })
}
