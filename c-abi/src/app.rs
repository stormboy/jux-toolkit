// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Application lifecycle — create, configure, run, destroy.
//!
//! The event loop handles window close requests, resize events, and
//! processes JS evaluation requests posted from other threads.
//! Run event tags:
//!   0 = Ready
//!   1 = CloseRequested
//!   3 = LoopDestroyed
//!  10 = Resized
//!  11 = Focused
//!  12 = Moved
//!  13 = Maximized
//!  14 = Minimized
//!  15 = Restored
//!  16 = Fullscreen

use std::collections::HashMap;
use std::ffi::{c_char, c_void, CStr};
use std::sync::Mutex;

use tao::event::{Event, WindowEvent};
use tao::event_loop::{ControlFlow, EventLoop, EventLoopBuilder, EventLoopProxy};
use tao::window::WindowId;

use crate::{ffi_try, JuxResult, JuxRunEventCallback};

// ── Run event callback storage ──────────────────────────────────

/// Wrapper to store callback + ctx in a static.
struct RunEventCb {
    cb: JuxRunEventCallback,
    ctx: *mut c_void,
}
unsafe impl Send for RunEventCb {}
unsafe impl Sync for RunEventCb {}

/// Global run event callback.
static RUN_EVENT_CB: Mutex<Option<RunEventCb>> = Mutex::new(None);

/// Register the run event callback. Called from the host before `jux_run_loop`.
#[no_mangle]
pub unsafe extern "C" fn jux_set_run_event_callback(
    callback: JuxRunEventCallback,
    ctx: *mut c_void,
) {
    let mut guard = RUN_EVENT_CB.lock().unwrap();
    *guard = Some(RunEventCb { cb: callback, ctx });
}

/// Fire a run event to the registered callback with a window identifier.
/// `window_id` is the native window pointer address (0 for global events).
pub(crate) unsafe fn fire_event(window_id: u64, tag: u32, payload: Option<&str>) {
    let guard = RUN_EVENT_CB.lock().unwrap();
    if let Some(ref entry) = *guard {
        match payload {
            Some(s) => {
                if let Ok(cs) = std::ffi::CString::new(s) {
                    (entry.cb)(window_id, tag, cs.as_ptr(), entry.ctx);
                } else {
                    (entry.cb)(window_id, tag, std::ptr::null(), entry.ctx);
                }
            }
            None => (entry.cb)(window_id, tag, std::ptr::null(), entry.ctx),
        }
    }
}

// ── User events ─────────────────────────────────────────────────

/// User events sent to the event loop from other threads.
/// Window-scoped variants carry a pointer to the target window or webview.
#[derive(Debug)]
#[allow(private_interfaces)]
pub enum UserEvent {
    /// Evaluate JS on a specific webview. (webview_ptr, js_string)
    EvalJs(*mut c_void, String),
    /// Load a URL on a specific webview. (webview_ptr, url)
    LoadUrl(*mut c_void, String),
    /// Load HTML on a specific webview. (webview_ptr, html)
    LoadHtml(*mut c_void, String),
    /// Show or hide a specific window. (win_ptr, visible)
    SetWindowVisible(*mut c_void, bool),
    /// Minimize a specific window. (win_ptr)
    MinimizeWindow(*mut c_void),
    /// Maximize/restore a specific window. (win_ptr)
    MaximizeWindow(*mut c_void),
    /// Close a specific window. NULL ptr = exit all. (win_ptr)
    CloseWindow(*mut c_void),
    /// Start drag on a specific window. (win_ptr)
    DragWindow(*mut c_void),
    /// Create a webview on the window's thread (WebView2 requires same thread as HWND).
    /// Used for secondary windows whose event loop runs on a separate OS thread.
    CreateWebView {
        win_ptr: *mut c_void,
        devtools: bool,
        asset_dir: Option<String>,
        initial_url: Option<String>,
        result: std::sync::Arc<(std::sync::Mutex<Option<SendPtr>>, std::sync::Condvar)>,
    },
    /// Execute arbitrary callback on main thread (global, not window-scoped).
    RunCallback {
        callback: unsafe extern "C" fn(*mut c_void),
        ctx: *mut c_void,
    },
    /// Wake the event loop to process pending work.
    Wake,
    /// Create a secondary window on the primary (GTK) event loop.
    #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
    CreateWindow {
        result: std::sync::Arc<(std::sync::Mutex<Option<SendPtr>>, std::sync::Condvar)>,
    },
}

// Safety: the ctx pointers are managed by the caller.
unsafe impl Send for UserEvent {}

// ── Application handle ──────────────────────────────────────────

/// Opaque application handle wrapping the tao event loop.
pub struct JuxApp {
    pub(crate) event_loop: Option<EventLoop<UserEvent>>,
    pub(crate) proxy: Option<EventLoopProxy<UserEvent>>,
}

// ── Webview/Window registry ─────────────────────────────────────

struct PtrMap(HashMap<WindowId, *mut c_void>);
unsafe impl Send for PtrMap {}
unsafe impl Sync for PtrMap {}

static WEBVIEWS: Mutex<Option<PtrMap>> = Mutex::new(None);
static WINDOWS: Mutex<Option<PtrMap>> = Mutex::new(None);

/// Global event loop proxy — used to post JS eval and callbacks from other threads.
pub(crate) static PROXY: Mutex<Option<ProxyWrapper>> = Mutex::new(None);

/// Send+Sync wrapper for a raw pointer result used in cross-thread signaling.
#[derive(Debug)]
#[allow(private_interfaces)]
pub(crate) struct SendPtr(pub(crate) *mut c_void);
unsafe impl Send for SendPtr {}
unsafe impl Sync for SendPtr {}



pub(crate) struct ProxyWrapper(pub(crate) EventLoopProxy<UserEvent>);
unsafe impl Send for ProxyWrapper {}
unsafe impl Sync for ProxyWrapper {}

/// Register a webview with the event loop for resize handling.
pub(crate) fn register_webview(window_id: WindowId, ptr: *mut c_void) {
    let mut g = WEBVIEWS.lock().unwrap();
    g.get_or_insert_with(|| PtrMap(HashMap::new()))
        .0
        .insert(window_id, ptr);
}

/// Unregister a single webview.
#[allow(dead_code)]
pub(crate) fn unregister_webview(window_id: &WindowId) {
    if let Some(map) = WEBVIEWS.lock().unwrap().as_mut() {
        map.0.remove(window_id);
    }
}

/// Get a webview pointer by window ID.
pub(crate) fn get_webview(window_id: &WindowId) -> Option<*mut c_void> {
    WEBVIEWS
        .lock()
        .unwrap()
        .as_ref()
        .and_then(|m| m.0.get(window_id).copied())
}

/// Returns true if the given window pointer is still registered (alive).
/// Used by sync FFI functions to guard against dereferencing freed windows.
pub(crate) fn is_window_alive(win_ptr: *mut c_void) -> bool {
    WINDOWS
        .lock()
        .unwrap()
        .as_ref()
        .map(|m| m.0.values().any(|&ptr| ptr == win_ptr))
        .unwrap_or(false)
}

/// Returns true if the given webview pointer is still registered (alive).
/// Used to guard against evaluating JS on a freed webview.
pub(crate) fn is_webview_alive(wv_ptr: *mut c_void) -> bool {
    WEBVIEWS
        .lock()
        .unwrap()
        .as_ref()
        .map(|m| m.0.values().any(|&ptr| ptr == wv_ptr))
        .unwrap_or(false)
}

/// Get the first registered webview (for JS eval from other threads).
pub(crate) fn get_any_webview() -> Option<*mut c_void> {
    WEBVIEWS
        .lock()
        .unwrap()
        .as_ref()
        .and_then(|m| m.0.values().next().copied())
}

/// Get the primary window's webview. The primary window is the one
/// without its own event loop proxy (`own_proxy == None`).
///
/// This must be used instead of `get_any_webview()` when the JS must
/// be evaluated on the **main** event loop thread — e.g., chrome overlay
/// hover scripts. Using `get_any_webview()` could return a dialog's
/// WebView2, and evaluating JS on it from the main thread crashes
/// (WebView2 is thread-affine).
pub(crate) fn get_primary_webview() -> Option<*mut c_void> {
    // Collect webview entries under one lock, then release it.
    // Acquiring WEBVIEWS then WINDOWS simultaneously could deadlock
    // if another code path acquires them in reverse order.
    let wv_entries: Vec<(tao::window::WindowId, *mut c_void)> = {
        let guard = WEBVIEWS.lock().unwrap();
        match guard.as_ref() {
            Some(map) => map.0.iter().map(|(&wid, &ptr)| (wid, ptr)).collect(),
            None => return None,
        }
    };
    // Now check WINDOWS under a separate lock (no nesting)
    let win_guard = WINDOWS.lock().unwrap();
    let win_map = win_guard.as_ref()?;
    for (wid, wv_ptr) in wv_entries {
        if let Some(&win_ptr) = win_map.0.get(&wid) {
            if !win_ptr.is_null() {
                let win = unsafe { &*(win_ptr as *const crate::window::JuxWindow) };
                if win.own_proxy.is_none() {
                    return Some(wv_ptr);
                }
            }
        }
    }
    None
}

/// Register a window with the event loop.
pub(crate) fn register_window(window_id: WindowId, ptr: *mut c_void) {
    let mut g = WINDOWS.lock().unwrap();
    g.get_or_insert_with(|| PtrMap(HashMap::new()))
        .0
        .insert(window_id, ptr);
}

/// Unregister a single window.
pub(crate) fn unregister_window(window_id: &WindowId) {
    if let Some(map) = WINDOWS.lock().unwrap().as_mut() {
        map.0.remove(window_id);
    }
}

/// Get a window pointer by window ID.
pub(crate) fn get_window(window_id: &WindowId) -> Option<*mut c_void> {
    WINDOWS
        .lock()
        .unwrap()
        .as_ref()
        .and_then(|m| m.0.get(window_id).copied())
}

/// Per-window tracked state for deduplication: 0=Normal, 1=Maximized, 2=Minimized, 3=Fullscreen.
/// Keyed by WindowId so each window tracks its own state independently.
pub(crate) static TRACKED_STATES: Mutex<Option<HashMap<WindowId, u8>>> = Mutex::new(None);

/// Set the tracked state for a window. Returns the old state.
pub(crate) fn set_tracked_state(window_id: &WindowId, state: u8) -> u8 {
    let mut guard = TRACKED_STATES.lock().unwrap();
    let map = guard.get_or_insert_with(HashMap::new);
    let old = map.get(window_id).copied().unwrap_or(0);
    map.insert(*window_id, state);
    old
}

/// Remove tracked state for a window (on close).
pub(crate) fn remove_tracked_state(window_id: &WindowId) {
    if let Some(map) = TRACKED_STATES.lock().unwrap().as_mut() {
        map.remove(window_id);
    }
}

/// Resize a webview to fill its parent window completely.
/// Also re-attaches the chrome subclass on WebView2 child HWNDs
/// (they may be created asynchronously by the WebView2 runtime).
pub(crate) unsafe fn resize_webview_to_window(window_id: &WindowId) {
    let wv_ptr = get_webview(window_id);
    let win_ptr = get_window(window_id);
    if let (Some(wv_ptr), Some(win_ptr)) = (wv_ptr, win_ptr) {
        let wv = &*(wv_ptr as *const crate::webview::JuxWebView);
        let win = &*(win_ptr as *const crate::window::JuxWindow);
        let inner = win.window.inner_size();
        let _ = wv.webview.set_bounds(wry::Rect {
            position: wry::dpi::Position::Physical(wry::dpi::PhysicalPosition::new(0, 0)),
            size: wry::dpi::Size::Physical(wry::dpi::PhysicalSize::new(
                inner.width,
                inner.height,
            )),
        });

    }
}

// ── App create/destroy ──────────────────────────────────────────

/// Create a new Jux application with a user event loop.
/// Writes the opaque handle to `*out`.
#[no_mangle]
pub unsafe extern "C" fn jux_app_create(out: *mut *mut c_void) -> JuxResult {
    ffi_try!({
        let event_loop = {
            let mut builder = EventLoopBuilder::<UserEvent>::with_user_event();
            // The `java` launcher runs main() on a secondary thread, not the
            // process main thread. GTK only needs every call to come from the
            // thread that initialized it, so allow any thread here.
            #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
            {
                use tao::platform::unix::EventLoopBuilderExtUnix;
                builder.with_any_thread(true);
            }
            builder.build()
        };
        let proxy = event_loop.create_proxy();

        // GTK has started (building the event loop starts it): keep the title bar text unscaled by GDK_DPI_SCALE.
        #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
        crate::title_bar::keep_title_unscaled();

        // Store proxy globally so other threads can post work
        *PROXY.lock().unwrap() = Some(ProxyWrapper(proxy.clone()));

        let app = JuxApp {
            event_loop: Some(event_loop),
            proxy: Some(proxy),
        };
        *out = Box::into_raw(Box::new(app)) as *mut c_void;
        Ok(())
    })
}

/// Destroy the application handle and release resources.
#[no_mangle]
pub unsafe extern "C" fn jux_app_destroy(ptr: *mut c_void) {
    if !ptr.is_null() {
        drop(Box::from_raw(ptr as *mut JuxApp));
    }
}

/// Get the event loop proxy handle for posting work from other threads.
/// The proxy must be freed with `jux_event_loop_proxy_destroy`.
#[no_mangle]
pub unsafe extern "C" fn jux_app_get_proxy(
    app: *mut c_void,
    out: *mut *mut c_void,
) -> JuxResult {
    ffi_try!({
        if app.is_null() {
            return Err("null app handle".to_string());
        }
        let app = &*(app as *const JuxApp);
        let proxy = app
            .proxy
            .as_ref()
            .ok_or_else(|| "no proxy available".to_string())?
            .clone();
        *out = Box::into_raw(Box::new(proxy)) as *mut c_void;
        Ok(())
    })
}

/// Destroy a proxy handle obtained from `jux_app_get_proxy`.
#[no_mangle]
pub unsafe extern "C" fn jux_event_loop_proxy_destroy(ptr: *mut c_void) {
    if !ptr.is_null() {
        drop(Box::from_raw(ptr as *mut EventLoopProxy<UserEvent>));
    }
}

// ── Proxy resolution ────────────────────────────────────────────

/// Resolve the correct event loop proxy for a window pointer.
/// Secondary windows (created via `jux_window_create_on_thread`) have their
/// own proxy stored on `JuxWindow::own_proxy`. The primary window and
/// global operations use the global `PROXY`.
pub(crate) unsafe fn resolve_proxy(win_ptr: *mut c_void) -> Option<EventLoopProxy<UserEvent>> {
    if !win_ptr.is_null() {
        let win = &*(win_ptr as *const crate::window::JuxWindow);
        if let Some(ref proxy) = win.own_proxy {
            return Some(proxy.clone());
        }
    }
    // Fall back to global proxy (primary window)
    PROXY.lock().unwrap().as_ref().map(|p| p.0.clone())
}

/// Returns the proxy for a webview's owning window.
///
/// - If the webview is still registered and belongs to a secondary window,
///   returns that window's own proxy.
/// - If the webview is still registered and belongs to the primary window
///   (no own proxy), returns the global proxy.
/// - If the webview is **not registered** (already freed by `CloseWindow`),
///   returns `None`. This prevents IPC responses from being sent to the
///   global proxy with a dangling webview pointer, which would crash.
pub(crate) unsafe fn resolve_proxy_for_webview(wv_ptr: *mut c_void) -> Option<EventLoopProxy<UserEvent>> {
    if wv_ptr.is_null() {
        return PROXY.lock().unwrap().as_ref().map(|p| p.0.clone());
    }

    // Look up the webview in the registry
    let wid_opt = {
        let guard = WEBVIEWS.lock().unwrap();
        guard.as_ref().and_then(|map| {
            map.0.iter()
                .find(|(_, &ptr)| ptr == wv_ptr)
                .map(|(wid, _)| *wid)
        })
    };

    match wid_opt {
        None => {
            // Webview not found — it was already unregistered and freed.
            // Do NOT fall back to the global proxy; the pointer is dangling.
            None
        }
        Some(wid) => {
            // Webview exists — check if its window has its own proxy
            if let Some(win_ptr) = get_window(&wid) {
                let win = &*(win_ptr as *const crate::window::JuxWindow);
                if let Some(ref proxy) = win.own_proxy {
                    return Some(proxy.clone());
                }
            }
            // Primary window (no own_proxy) — use global proxy
            PROXY.lock().unwrap().as_ref().map(|p| p.0.clone())
        }
    }
}

/// Returns the proxy ONLY if the webview belongs to a secondary window
/// (one with its own event loop). Returns None for primary window webviews.
/// Used by synchronous webview calls to decide whether to route through proxy.
pub(crate) unsafe fn resolve_own_proxy_for_webview(wv_ptr: *mut c_void) -> Option<EventLoopProxy<UserEvent>> {
    if wv_ptr.is_null() {
        return None;
    }
    let wid_opt = {
        let guard = WEBVIEWS.lock().unwrap();
        guard.as_ref().and_then(|map| {
            map.0.iter()
                .find(|(_, &ptr)| ptr == wv_ptr)
                .map(|(wid, _)| *wid)
        })
    };
    if let Some(wid) = wid_opt {
        if let Some(win_ptr) = get_window(&wid) {
            let win = &*(win_ptr as *const crate::window::JuxWindow);
            if let Some(ref proxy) = win.own_proxy {
                return Some(proxy.clone());
            }
        }
    }
    None
}

// ── Post work to main thread ────────────────────────────────────

/// Post a callback to be executed on the main/event-loop thread.
/// This is thread-safe — it uses the event loop proxy internally.
/// The callback receives the ctx pointer as its sole argument.
#[no_mangle]
pub unsafe extern "C" fn jux_run_on_main_thread(
    _proxy: *mut c_void,
    callback: unsafe extern "C" fn(*mut c_void),
    ctx: *mut c_void,
) -> JuxResult {
    ffi_try!({
        let guard = PROXY.lock().unwrap();
        if let Some(ref proxy) = *guard {
            proxy
                .0
                .send_event(UserEvent::RunCallback { callback, ctx })
                .map_err(|_| "event loop closed".to_string())?;
        } else {
            return Err("no event loop proxy available".to_string());
        }
        Ok(())
    })
}

// ── Evaluate JS on main thread ──────────────────────────────────

/// Evaluate JavaScript on a specific webview from any thread.
/// This is thread-safe — it posts to the event loop via the proxy.
/// The JS is executed on the next event loop tick on the target webview.
#[no_mangle]
pub unsafe extern "C" fn jux_webview_evaluate_script_main_thread(
    wv: *mut c_void,
    js: *const c_char,
) -> JuxResult {
    ffi_try!({
        if js.is_null() {
            return Err("null js".to_string());
        }
        let js_str = CStr::from_ptr(js)
            .to_str()
            .map_err(|e| format!("{e}"))?
            .to_string();

        let proxy = resolve_proxy_for_webview(wv)
            .ok_or_else(|| "no event loop proxy available".to_string())?;
        proxy.send_event(UserEvent::EvalJs(wv, js_str))
            .map_err(|_| "event loop closed".to_string())?;
        Ok(())
    })
}

/// Show or hide a specific window from any thread (posts to event loop).
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_visible_async(
    win: *mut c_void,
    visible: bool,
) -> JuxResult {
    ffi_try!({
        let proxy = resolve_proxy(win)
            .ok_or_else(|| "no proxy".to_string())?;
        proxy.send_event(UserEvent::SetWindowVisible(win, visible))
            .map_err(|_| "event loop closed".to_string())?;
        Ok(())
    })
}

/// Minimize a specific window from any thread.
#[no_mangle]
pub unsafe extern "C" fn jux_window_minimize_async(win: *mut c_void) -> JuxResult {
    ffi_try!({
        let proxy = resolve_proxy(win)
            .ok_or_else(|| "no proxy".to_string())?;
        proxy.send_event(UserEvent::MinimizeWindow(win))
            .map_err(|_| "closed".to_string())?;
        Ok(())
    })
}

/// Toggle maximize/restore on a specific window from any thread.
#[no_mangle]
pub unsafe extern "C" fn jux_window_maximize_async(win: *mut c_void) -> JuxResult {
    ffi_try!({
        let proxy = resolve_proxy(win)
            .ok_or_else(|| "no proxy".to_string())?;
        proxy.send_event(UserEvent::MaximizeWindow(win))
            .map_err(|_| "closed".to_string())?;
        Ok(())
    })
}

/// Close a specific window from any thread. Pass NULL to exit all windows.
#[no_mangle]
pub unsafe extern "C" fn jux_window_close_async(win: *mut c_void) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            // NULL = exit all — use global proxy
            let guard = PROXY.lock().unwrap();
            if let Some(ref proxy) = *guard {
                proxy.0.send_event(UserEvent::CloseWindow(win))
                    .map_err(|_| "closed".to_string())?;
            }
        } else {
            let proxy = resolve_proxy(win)
                .ok_or_else(|| "no proxy".to_string())?;
            proxy.send_event(UserEvent::CloseWindow(win))
                .map_err(|_| "closed".to_string())?;
        }
        Ok(())
    })
}

/// Start drag on a specific window from any thread (for custom titlebar).
#[no_mangle]
pub unsafe extern "C" fn jux_window_drag_async(win: *mut c_void) -> JuxResult {
    ffi_try!({
        let proxy = resolve_proxy(win)
            .ok_or_else(|| "no proxy".to_string())?;
        proxy.send_event(UserEvent::DragWindow(win))
            .map_err(|_| "closed".to_string())?;
        Ok(())
    })
}

// ── Run the event loop ──────────────────────────────────────────

/// Run the event loop. Never returns on macOS/Windows.
/// The `callback` and `ctx` parameters are stored as the run event callback
/// if `jux_set_run_event_callback` has not already been called.
#[no_mangle]
pub unsafe extern "C" fn jux_run_loop(
    app: *mut c_void,
    callback: JuxRunEventCallback,
    ctx: *mut c_void,
) {
    if app.is_null() {
        return;
    }

    // If a callback is provided directly, install it
    {
        let guard = RUN_EVENT_CB.lock().unwrap();
        if guard.is_none() {
            drop(guard);
            jux_set_run_event_callback(callback, ctx);
        }
    }

    let app = &mut *(app as *mut JuxApp);
    let event_loop = match app.event_loop.take() {
        Some(el) => el,
        None => return,
    };

    // Fire Ready for the primary window (first registered) before entering the loop.
    // Secondary windows fire Ready via __jux_ready IPC or Dialog.show().
    {
        let guard = WINDOWS.lock().unwrap();
        let primary_id = guard.as_ref()
            .and_then(|m| m.0.values().next().copied())
            .unwrap_or(std::ptr::null_mut()) as u64;
        fire_event(primary_id, 0, None);
    }

    event_loop.run(move |event, _event_loop_target, control_flow| {
        *control_flow = ControlFlow::Wait;

        // Let secondary-window creation reach the running loop's target.
        #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
        crate::window::gtk_secondary::set_target(_event_loop_target);

        match event {
            Event::WindowEvent {
                event, window_id, ..
            } => {
                // Resolve the native window pointer for this WindowId
                let win_ptr = get_window(&window_id).unwrap_or(std::ptr::null_mut());
                let win_id = win_ptr as u64;

                match event {
                    WindowEvent::CloseRequested => {
                        // Fire tag 1 to Java with the specific window ID.
                        // Java decides whether to close — if it does, it posts
                        // CloseWindow which destroys this window.
                        fire_event(win_id, 1, None);
                    }
                    WindowEvent::Resized(size) => {
                        resize_webview_to_window(&window_id);

                        // Detect window state changes that arrive as Resized
                        // events from the OS (e.g., user clicks the native
                        // minimize/maximize button or the taskbar). tao doesn't
                        // have explicit Minimized/Maximized/Restored events —
                        // state changes manifest as Resized with different sizes.
                        // Skip state detection if the window is hidden — hiding
                        // a window can trigger Resized with is_minimized()=true,
                        // which would incorrectly set the state to ICONIFIED.
                        // When re-shown, the window would come back minimized.
                        if !win_ptr.is_null() {
                            let win = &*(win_ptr as *const crate::window::JuxWindow);
                            if win.window.is_visible() {
                                let new_state: u8 = if win.window.is_minimized() {
                                    2 // Minimized
                                } else if win.window.is_maximized() {
                                    1 // Maximized
                                } else {
                                    0 // Normal
                                };
                                let old = set_tracked_state(&window_id, new_state);
                                if old != new_state {
                                    match new_state {
                                        1 => fire_event(win_id, 13, None), // Maximized
                                        2 => fire_event(win_id, 14, None), // Minimized
                                        _ => fire_event(win_id, 15, None), // Restored
                                    }
                                }
                            }
                        }

                        // On GTK, report_content_size sends the size instead: tao's includes Wayland's
                        // client-side decorations.
                        #[cfg(not(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd")))]
                        {
                            let scale = if !win_ptr.is_null() {
                                (&*(win_ptr as *const crate::window::JuxWindow))
                                    .window.scale_factor()
                            } else {
                                1.0
                            };
                            let lw = size.width as f64 / scale;
                            let lh = size.height as f64 / scale;
                            fire_event(win_id, 10, Some(&format!("{},{}", lw, lh)));
                        }
                        #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
                        let _ = size;
                    }
                    WindowEvent::Focused(f) => {
                        fire_event(win_id, 11, Some(if f { "true" } else { "false" }));
                    }
                    WindowEvent::Moved(pos) => {
                        fire_event(win_id, 12, Some(&format!("{},{}", pos.x, pos.y)));
                    }
                    _ => {}
                }
            },

            // ── Per-window user events ──────────────────────────────

            Event::UserEvent(UserEvent::EvalJs(wv_ptr, ref js)) => {
                if !wv_ptr.is_null() && is_webview_alive(wv_ptr) {
                    let wv = &*(wv_ptr as *const crate::webview::JuxWebView);
                    let _ = wv.webview.evaluate_script(js);
                }
            }
            Event::UserEvent(UserEvent::LoadUrl(wv_ptr, ref url)) => {
                if !wv_ptr.is_null() {
                    let wv = &*(wv_ptr as *const crate::webview::JuxWebView);
                    let _ = wv.webview.load_url(url);
                }
            }
            Event::UserEvent(UserEvent::LoadHtml(wv_ptr, ref html)) => {
                if !wv_ptr.is_null() {
                    let wv = &*(wv_ptr as *const crate::webview::JuxWebView);
                    let _ = wv.webview.load_html(html);
                }
            }

            Event::UserEvent(UserEvent::SetWindowVisible(win_ptr, visible)) => {
                if !win_ptr.is_null() {
                    let win = &*(win_ptr as *const crate::window::JuxWindow);
                    let wid = win.window.id();
                    if visible {
                        // If the window was minimized at the OS level (e.g.,
                        // hidden while secondary windows were closing), restore
                        // it first. tao's set_visible(true) calls ShowWindow(SW_SHOW)
                        // which does NOT un-minimize — the window would appear
                        // as a minimized taskbar entry instead of a normal window.
                        if win.window.is_minimized() {
                            win.window.set_minimized(false);
                        }
                        win.window.set_visible(true);
                        // Also bring to front and request focus
                        win.window.set_focus();
                    } else {
                        win.window.set_visible(false);
                    }
                    // Resync tracked state on show
                    if visible {
                        let actual_state = if win.window.is_maximized() {
                            1u8
                        } else if win.window.is_minimized() {
                            2u8
                        } else {
                            0u8
                        };
                        let old = set_tracked_state(&wid, actual_state);
                        if old != actual_state {
                            let win_id = win_ptr as u64;
                            match actual_state {
                                1 => fire_event(win_id, 13, None),
                                2 => fire_event(win_id, 14, None),
                                _ => fire_event(win_id, 15, None),
                            }
                        }
                    }
                }
            }

            Event::UserEvent(UserEvent::MinimizeWindow(win_ptr)) => {
                if !win_ptr.is_null() {
                    let win = &*(win_ptr as *const crate::window::JuxWindow);
                    let wid = win.window.id();
                    win.window.set_minimized(true);
                    let old = set_tracked_state(&wid, 2);
                    if old != 2 { fire_event(win_ptr as u64, 14, None); }
                }
            }

            Event::UserEvent(UserEvent::MaximizeWindow(win_ptr)) => {
                if !win_ptr.is_null() {
                    let win = &*(win_ptr as *const crate::window::JuxWindow);
                    let wid = win.window.id();
                    let was_maximized = win.window.is_maximized();
                    win.window.set_maximized(!was_maximized);
                    let toggled_to_maximized = !was_maximized;
                    let win_id = win_ptr as u64;
                    if toggled_to_maximized {
                        let old = set_tracked_state(&wid, 1);
                        if old != 1 { fire_event(win_id, 13, None); }
                    } else {
                        let old = set_tracked_state(&wid, 0);
                        if old != 0 { fire_event(win_id, 15, None); }
                    }
                }
            }

            Event::UserEvent(UserEvent::CloseWindow(win_ptr)) => {
                if win_ptr.is_null() {
                    // NULL ptr = exit all (Platform.exit())
                    //
                    // We intentionally do NOT free native windows/webviews here.
                    //
                    // Dropping a tao::Window or wry::WebView on the main thread
                    // triggers Win32 DestroyWindow / WebView2 teardown, which
                    // dispatches synchronous messages that can reach dialog
                    // WebView2 instances living on other threads — causing a
                    // cross-thread use-after-free crash in EmbeddedBrowserWebView.dll.
                    //
                    // Instead we:
                    //  1. Tell secondary window threads to clean up their own
                    //     WebView2 instances (on the correct thread).
                    //  2. Wait briefly for them to finish.
                    //  3. Unregister everything from the maps so no further
                    //     lookups can find stale pointers.
                    //  4. Exit the event loop. tao calls std::process::exit(0),
                    //     which calls ExitProcess() — the OS reclaims all
                    //     native memory, HWNDs, and COM objects safely.

                    // Phase 1: Tell secondary windows to clean up on their own thread.
                    #[cfg_attr(
                        any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"),
                        allow(unused_mut)
                    )]
                    let mut secondary_ids: Vec<tao::window::WindowId> = Vec::new();
                    {
                        let win_guard = WINDOWS.lock().unwrap();
                        if let Some(ref map) = *win_guard {
                            for (&wid, &w_ptr) in map.0.iter() {
                                if w_ptr.is_null() { continue; }
                                let win = &*(w_ptr as *const crate::window::JuxWindow);
                                // On GTK, secondary windows share this loop, so
                                // there is no other thread to wait for.
                                #[cfg(not(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd")))]
                                if let Some(ref proxy) = win.own_proxy {
                                    let _ = proxy.send_event(
                                        UserEvent::CloseWindow(w_ptr));
                                    secondary_ids.push(wid);
                                }
                                #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
                                let _ = (wid, win);
                            }
                        }
                    }

                    // Phase 2: Wait for secondary loops to finish cleanup.
                    if !secondary_ids.is_empty() {
                        for _ in 0..50 {
                            let all_gone = {
                                let win_guard = WINDOWS.lock().unwrap();
                                match *win_guard {
                                    Some(ref map) => secondary_ids.iter()
                                        .all(|wid| !map.0.contains_key(wid)),
                                    None => true,
                                }
                            };
                            if all_gone { break; }
                            std::thread::sleep(std::time::Duration::from_millis(10));
                        }
                    }

                    // Phase 3: Clear all registrations. Do NOT drop/free — just
                    // forget the pointers. std::process::exit(0) → ExitProcess()
                    // handles final cleanup at the OS level.
                    {
                        let mut wv_guard = WEBVIEWS.lock().unwrap();
                        if let Some(map) = wv_guard.take() {
                            for (_, wv_ptr) in map.0 {
                                if !wv_ptr.is_null() {
                                    crate::ipc::clear_pending_for_webview(wv_ptr);
                                }
                            }
                            // Intentionally leaked — ExitProcess will reclaim
                        }
                    }
                    {
                        let mut win_guard = WINDOWS.lock().unwrap();
                        let _ = win_guard.take();
                        // Intentionally leaked — ExitProcess will reclaim
                    }

                    fire_event(0, 3, None); // LoopDestroyed
                    *control_flow = ControlFlow::Exit;
                } else {
                    // Close specific window — unregister but do NOT exit the main
                    // event loop. Only Platform.exit() (null ptr) can exit the loop.
                    // This prevents secondary windows or dialogs from accidentally
                    // terminating the application.
                    let win = &*(win_ptr as *const crate::window::JuxWindow);
                    if win.own_proxy.is_some() {
                        // Secondary window hosted on this loop (GTK platforms):
                        // free it here, as its own loop would elsewhere.
                        crate::window::destroy_secondary_window(win_ptr);
                    } else {
                        let wid = win.window.id();
                        unregister_webview(&wid);
                        unregister_window(&wid);
                        remove_tracked_state(&wid);
                    }
                }
            }

            Event::UserEvent(UserEvent::CreateWebView {
                win_ptr, devtools, ref asset_dir, ref initial_url, ref result
            }) => {
                let wv_ptr = crate::webview::create_webview_impl(
                    win_ptr, devtools,
                    asset_dir.as_deref(), initial_url.as_deref(),
                );
                let (lock, cvar) = &**result;
                *lock.lock().unwrap() = Some(SendPtr(wv_ptr));
                cvar.notify_one();
            }

            #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
            Event::UserEvent(UserEvent::CreateWindow { ref result }) => {
                let ptr = crate::window::gtk_secondary::build(_event_loop_target);
                let (lock, cvar) = &**result;
                *lock.lock().unwrap() = Some(SendPtr(ptr));
                cvar.notify_one();
            }

            Event::UserEvent(UserEvent::DragWindow(win_ptr)) => {
                if !win_ptr.is_null() {
                    let win = &*(win_ptr as *const crate::window::JuxWindow);
                    let _ = win.window.drag_window();
                }
            }

            Event::UserEvent(UserEvent::RunCallback { callback, ctx }) => {
                (callback)(ctx);
            }
            Event::UserEvent(UserEvent::Wake) => {}

            Event::LoopDestroyed => {
                #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
                crate::window::gtk_secondary::clear_target();
                fire_event(0, 3, None);
            }
            _ => {}
        }
    });
}
