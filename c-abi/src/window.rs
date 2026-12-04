// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Window creation, configuration, and destruction.
//!
//! On Windows, custom chrome is implemented in the `chrome` module by subclassing
//! the WndProc:
//! - WM_NCCALCSIZE: extends client area into the titlebar (hides native chrome)
//! - WM_NCHITTEST: returns HTMAXBUTTON for snap layouts, HTCAPTION for drag
//! - WM_NCxxx mouse: forwards to client area so HTML buttons get hover/click

use std::ffi::{c_char, c_void, CStr, CString};
use std::sync::{Arc, Condvar};

use tao::dpi::{LogicalPosition, LogicalSize, PhysicalSize};
#[cfg(not(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd")))]
use tao::event::{Event, WindowEvent as TaoWindowEvent};
#[cfg(not(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd")))]
use tao::event_loop::{ControlFlow, EventLoopBuilder};
use tao::event_loop::EventLoopProxy;
use tao::window::{Window, WindowBuilder};

use crate::app::{JuxApp, SendPtr, UserEvent};
use crate::{ffi_try, JuxResult};

/// Opaque window handle wrapping a `tao::window::Window`.
/// Optionally holds a proxy to its own event loop (for secondary windows).
pub struct JuxWindow {
    pub(crate) window: Window,
    /// Proxy for this window's own event loop. Only set for secondary
    /// windows created via `jux_window_create_on_thread`. The primary
    /// window uses the global PROXY instead.
    pub(crate) own_proxy: Option<EventLoopProxy<UserEvent>>,
}

/// Create a new window with default settings.
/// The window starts hidden — call `jux_window_set_visible` after content is ready.
#[no_mangle]
pub unsafe extern "C" fn jux_window_create(
    app: *mut c_void,
    out: *mut *mut c_void,
) -> JuxResult {
    ffi_try!({
        if app.is_null() {
            return Err("null app handle".to_string());
        }
        let app = &*(app as *const JuxApp);

        let event_loop = app
            .event_loop
            .as_ref()
            .ok_or_else(|| "event loop already consumed — use pre-allocated window handles from the pool".to_string())?;

        let window = WindowBuilder::new()
            .with_visible(false)
            .build(event_loop)
            .map_err(|e| format!("Failed to create window: {e}"))?;
        #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
        fix_wayland_titlebar_input(&window);

        #[cfg(target_os = "windows")]
        {
            use tao::platform::windows::WindowExtWindows;
            let hwnd = window.hwnd() as windows_sys::Win32::Foundation::HWND;
            let dark_brush =
                windows_sys::Win32::Graphics::Gdi::CreateSolidBrush(0x00181018);
            windows_sys::Win32::UI::WindowsAndMessaging::SetClassLongPtrW(
                hwnd,
                windows_sys::Win32::UI::WindowsAndMessaging::GCLP_HBRBACKGROUND,
                dark_brush as isize,
            );
        }

        let handle = JuxWindow { window, own_proxy: None };
        let raw = Box::into_raw(Box::new(handle));
        let win_ref = &*raw;
        crate::app::register_window(win_ref.window.id(), raw as *mut c_void);
        #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
        report_content_size(&win_ref.window, raw as u64);
        *out = raw as *mut c_void;
        Ok(())
    })
}

/// Secondary windows on GTK platforms.
///
/// Instead of a dedicated thread + event loop (as on Windows), the window is
/// built on the primary GTK event loop. Its `own_proxy` is the primary loop's
/// proxy, so the existing per-window routing (CreateWebView, EvalJs,
/// CloseWindow, ...) keeps working unchanged.
#[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
pub(crate) mod gtk_secondary {
    use super::*;
    use std::cell::Cell;
    use tao::event_loop::EventLoopWindowTarget;

    thread_local! {
        /// The primary loop's window target, recorded on the GTK thread once
        /// the loop is running. Valid until the loop exits.
        static TARGET: Cell<*const EventLoopWindowTarget<UserEvent>> =
            const { Cell::new(std::ptr::null()) };
    }

    /// Record the running loop's window target (called from the main loop).
    pub(crate) fn set_target(target: &EventLoopWindowTarget<UserEvent>) {
        TARGET.with(|t| t.set(target as *const _));
    }

    /// Forget the window target (called when the main loop exits).
    pub(crate) fn clear_target() {
        TARGET.with(|t| t.set(std::ptr::null()));
    }

    /// Build a hidden secondary window. Must run on the GTK thread.
    pub(crate) unsafe fn build(target: &EventLoopWindowTarget<UserEvent>) -> *mut c_void {
        let proxy = match crate::app::PROXY.lock().unwrap().as_ref() {
            Some(p) => p.0.clone(),
            None => return std::ptr::null_mut(),
        };
        let window = match WindowBuilder::new().with_visible(false).build(target) {
            Ok(w) => w,
            Err(e) => {
                eprintln!("[JUX] Failed to create secondary window: {e}");
                return std::ptr::null_mut();
            }
        };
        super::fix_wayland_titlebar_input(&window);
        let raw = Box::into_raw(Box::new(JuxWindow { window, own_proxy: Some(proxy) }));
        crate::app::register_window((*raw).window.id(), raw as *mut c_void);
        super::report_content_size(&(*raw).window, raw as u64);
        raw as *mut c_void
    }

    pub(super) unsafe fn create(app: *mut c_void, out: *mut *mut c_void) -> JuxResult {
        ffi_try!({
            if out.is_null() {
                return Err("null output pointer".to_string());
            }

            // Already on the GTK thread: build directly (posting and waiting
            // would deadlock the loop we are running on).
            if gtk::is_initialized_main_thread() {
                let target = TARGET.with(|t| t.get());
                let ptr = if !target.is_null() {
                    build(&*target)
                } else if let Some(el) = (!app.is_null())
                    .then(|| (*(app as *mut JuxApp)).event_loop.as_ref())
                    .flatten()
                {
                    // Loop not running yet — the EventLoop derefs to its target.
                    build(el)
                } else {
                    return Err("event loop not available".to_string());
                };
                if ptr.is_null() {
                    return Err("window creation failed".to_string());
                }
                *out = ptr;
                return Ok(());
            }

            let proxy = crate::app::PROXY.lock().unwrap().as_ref().map(|p| p.0.clone())
                .ok_or_else(|| "event loop not running".to_string())?;
            let result = Arc::new((std::sync::Mutex::new(None::<SendPtr>), Condvar::new()));
            proxy
                .send_event(UserEvent::CreateWindow { result: Arc::clone(&result) })
                .map_err(|_| "event loop closed".to_string())?;

            let (lock, cvar) = &*result;
            let mut created = lock.lock().unwrap();
            let timeout = std::time::Duration::from_secs(10);
            while created.is_none() {
                let (guard, wait_result) = cvar.wait_timeout(created, timeout).unwrap();
                created = guard;
                if wait_result.timed_out() {
                    return Err("window creation timed out after 10s".to_string());
                }
            }
            let ptr = created.as_ref().unwrap().0;
            if ptr.is_null() {
                return Err("window creation failed".to_string());
            }
            *out = ptr;
            Ok(())
        })
    }
}

/// Unregister and free a secondary window and its webview.
/// Must run on the thread that owns the window's event loop.
///
/// # Safety
/// `win_ptr` must be a pointer from `jux_window_create_on_thread` (or null).
pub(crate) unsafe fn destroy_secondary_window(win_ptr: *mut c_void) {
    if win_ptr.is_null() {
        return;
    }
    // Guard: check the window is still registered before dereferencing.
    // If a second CloseWindow arrives after the first already freed the
    // memory, skip it — the window pointer is dangling.
    if !crate::app::is_window_alive(win_ptr) {
        return;
    }
    let win_ref = &*(win_ptr as *const JuxWindow);
    let wid = win_ref.window.id();

    // 1. Grab the webview pointer while it's still registered.
    let wv_ptr = crate::app::get_webview(&wid);

    // 2. UNREGISTER FIRST — removes pointers from all maps so
    //    no other thread can discover or use them after this point.
    crate::app::unregister_webview(&wid);
    crate::app::unregister_window(&wid);
    crate::app::remove_tracked_state(&wid);

    // 3. Clear pending IPC requests for this webview.
    if let Some(wv) = wv_ptr {
        crate::ipc::clear_pending_for_webview(wv);
    }

    // 4. NOW safe to free — no thread can obtain these pointers.
    //    Free webview BEFORE window (wry::WebView references tao::Window).
    if let Some(wv) = wv_ptr {
        drop(Box::from_raw(wv as *mut crate::webview::JuxWebView));
    }
    jux_window_destroy(win_ptr);
}

/// Create a new window on a dedicated OS thread with its own event loop.
/// This is used for secondary windows (Dialog, etc.) created at runtime
/// after the main event loop has started. The window gets its own event
/// loop so it can process events independently without re-entering the
/// main loop.
///
/// The calling thread blocks until the window is created and returned.
/// The window's event loop runs in the background on its own OS thread.
#[no_mangle]
pub unsafe extern "C" fn jux_window_create_on_thread(
    _app: *mut c_void,
    out: *mut *mut c_void,
) -> JuxResult {
    // GTK is single-threaded: every window must live on the thread that
    // initialized it, so secondary windows join the primary event loop.
    #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
    {
        gtk_secondary::create(_app, out)
    }

    #[cfg(not(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd")))]
    ffi_try!({
        // Shared state for signaling window creation to the calling thread
        let pair = Arc::new((
            std::sync::Mutex::new(None::<SendPtr>),
            Condvar::new(),
        ));
        let pair2 = Arc::clone(&pair);

        // Spawn a dedicated OS thread for this window's event loop.
        // Wrapped in catch_unwind so the Condvar is signaled even if
        // window creation panics — prevents the caller from hanging.
        std::thread::Builder::new()
            .name("jux-window-thread".into())
            .spawn(move || {
                let pair_panic = Arc::clone(&pair2);
                let result = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
                #[cfg(target_os = "windows")]
                use tao::platform::windows::EventLoopBuilderExtWindows;
                use tao::platform::run_return::EventLoopExtRunReturn;
                let mut event_loop = {
                    let mut builder = EventLoopBuilder::<UserEvent>::with_user_event();
                    #[cfg(target_os = "windows")]
                    builder.with_any_thread(true);
                    builder.build()
                };
                let proxy = event_loop.create_proxy();

                let window = WindowBuilder::new()
                    .with_visible(false)
                    .build(&event_loop)
                    .expect("Failed to create window on thread");

                // Dark background
                #[cfg(target_os = "windows")]
                {
                    use tao::platform::windows::WindowExtWindows;
                    let hwnd = window.hwnd() as windows_sys::Win32::Foundation::HWND;
                    let dark_brush =
                        windows_sys::Win32::Graphics::Gdi::CreateSolidBrush(0x00181018);
                    windows_sys::Win32::UI::WindowsAndMessaging::SetClassLongPtrW(
                        hwnd,
                        windows_sys::Win32::UI::WindowsAndMessaging::GCLP_HBRBACKGROUND,
                        dark_brush as isize,
                    );
                }

                let handle = JuxWindow {
                    window,
                    own_proxy: Some(proxy),
                };
                let raw = Box::into_raw(Box::new(handle));
                let win_ref = &*raw;
                crate::app::register_window(win_ref.window.id(), raw as *mut c_void);

                // Signal the calling thread with the window handle
                {
                    let (lock, cvar) = &*pair2;
                    *lock.lock().unwrap() = Some(SendPtr(raw as *mut c_void));
                    cvar.notify_one();
                }

                // Run this window's event loop — processes events for this window only.
                // MUST use run_return(), NOT run(). tao's run() calls
                // std::process::exit(0) when the loop exits, which would kill
                // the entire JVM process. run_return() returns normally so
                // the thread can exit cleanly without affecting the application.
                event_loop.run_return(move |event, _, control_flow| {
                    *control_flow = ControlFlow::Wait;

                    match event {
                        Event::WindowEvent { event, window_id, .. } => {
                            let win_ptr = crate::app::get_window(&window_id)
                                .unwrap_or(std::ptr::null_mut());
                            let win_id = win_ptr as u64;
                            match event {
                                TaoWindowEvent::CloseRequested => {
                                    crate::app::fire_event(win_id, 1, None);
                                }
                                TaoWindowEvent::Resized(size) => {
                                    // Resize the webview to fill the new window bounds.
                                    // Without this, the webview stays at its old size
                                    // when the window is maximized or restored.
                                    crate::app::resize_webview_to_window(&window_id);

                                    // Detect state changes (same as main loop).
                                    // Skip if hidden — hiding triggers Resized with
                                    // is_minimized()=true which would corrupt state.
                                    if !win_ptr.is_null() {
                                        let win = &*(win_ptr as *const JuxWindow);
                                        if win.window.is_visible() {
                                            let new_state: u8 = if win.window.is_minimized() {
                                                2
                                            } else if win.window.is_maximized() {
                                                1
                                            } else {
                                                0
                                            };
                                            let old = crate::app::set_tracked_state(&window_id, new_state);
                                            if old != new_state {
                                                match new_state {
                                                    1 => crate::app::fire_event(win_id, 13, None),
                                                    2 => crate::app::fire_event(win_id, 14, None),
                                                    _ => crate::app::fire_event(win_id, 15, None),
                                                }
                                            }
                                        }
                                    }
                                    let scale = if !win_ptr.is_null() {
                                        (&*(win_ptr as *const JuxWindow)).window.scale_factor()
                                    } else { 1.0 };
                                    let size: LogicalSize<f64> = size.to_logical(scale);
                                    crate::app::fire_event(win_id, 10, Some(&format!("{},{}", size.width, size.height)));
                                }
                                TaoWindowEvent::Focused(f) => {
                                    crate::app::fire_event(win_id, 11, Some(if f { "true" } else { "false" }));
                                }
                                TaoWindowEvent::Moved(pos) => {
                                    crate::app::fire_event(win_id, 12, Some(&format!("{},{}", pos.x, pos.y)));
                                }
                                _ => {}
                            }
                        }

                        // Handle per-window user events
                        Event::UserEvent(UserEvent::EvalJs(wv_ptr, ref js)) => {
                            if !wv_ptr.is_null() && crate::app::is_webview_alive(wv_ptr) {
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
                                (&*(win_ptr as *const JuxWindow)).window.set_visible(visible);
                            }
                        }
                        Event::UserEvent(UserEvent::CloseWindow(win_ptr)) => {
                            destroy_secondary_window(win_ptr);
                            *control_flow = ControlFlow::Exit;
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
                        Event::UserEvent(UserEvent::RunCallback { callback, ctx }) => {
                            (callback)(ctx);
                        }
                        _ => {}
                    }
                });
                })); // end catch_unwind
                if result.is_err() {
                    // Thread panicked — signal the caller with a null pointer
                    // so it doesn't hang forever on the Condvar.
                    let (lock, cvar) = &*pair_panic;
                    *lock.lock().unwrap() = Some(SendPtr(std::ptr::null_mut()));
                    cvar.notify_one();
                }
            })
            .map_err(|e| format!("Failed to spawn window thread: {e}"))?;

        // Wait for the window to be created on the new thread.
        // Timeout prevents hanging forever if the thread dies silently.
        let (lock, cvar) = &*pair;
        let mut created = lock.lock().unwrap();
        let timeout = std::time::Duration::from_secs(10);
        while created.is_none() {
            let (guard, wait_result) = cvar.wait_timeout(created, timeout).unwrap();
            created = guard;
            if wait_result.timed_out() {
                return Err("window creation timed out after 10s".to_string());
            }
        }
        let ptr = created.as_ref().unwrap().0;
        if ptr.is_null() {
            return Err("window creation failed (thread panicked)".to_string());
        }
        *out = ptr;
        Ok(())
    })
}

/// Destroy a window handle and close the OS window.
#[no_mangle]
pub unsafe extern "C" fn jux_window_destroy(ptr: *mut c_void) {
    if !ptr.is_null() {
        let win = Box::from_raw(ptr as *mut JuxWindow);
        #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
        crate::chrome::gtk_chrome::remove(win.window.id());
        drop(win);
    }
}

/// Set the window title.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_title(
    win: *mut c_void,
    title: *const c_char,
) -> JuxResult {
    ffi_try!({
        if win.is_null() || title.is_null() {
            return Err("null argument".to_string());
        }
        let win = &*(win as *const JuxWindow);
        let title = CStr::from_ptr(title).to_str().map_err(|e| format!("{e}"))?;
        win.window.set_title(title);
        #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
        set_wayland_header_title(&win.window, title);
        Ok(())
    })
}

/// Get the window title. Returns a heap-allocated C string.
/// The caller must free the result with `jux_free_string`.
#[no_mangle]
pub unsafe extern "C" fn jux_window_get_title(win: *mut c_void) -> *mut c_char {
    if win.is_null() {
        return std::ptr::null_mut();
    }
    let win = &*(win as *const JuxWindow);
    CString::new(win.window.title())
        .map(|cs| cs.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

/// Set the inner size in logical pixels.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_inner_size(
    win: *mut c_void,
    width: f64,
    height: f64,
) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        let win = &*(win as *const JuxWindow);
        let _ = win.window.set_inner_size(LogicalSize::new(width, height));
        Ok(())
    })
}

/// Get the inner size of the window in physical pixels.
/// Writes width and height to the output pointers.
#[no_mangle]
pub unsafe extern "C" fn jux_window_get_inner_size(
    win: *mut c_void,
    w_out: *mut u32,
    h_out: *mut u32,
) -> JuxResult {
    ffi_try!({
        if win.is_null() || w_out.is_null() || h_out.is_null() {
            return Err("null argument".to_string());
        }
        let win = &*(win as *const JuxWindow);
        let size: PhysicalSize<u32> = content_size(&win.window, win.window.inner_size())
            .to_physical(win.window.scale_factor());
        *w_out = size.width;
        *h_out = size.height;
        Ok(())
    })
}

/// Get the outer position of the window in physical pixels.
/// Writes x and y to the output pointers.
#[no_mangle]
pub unsafe extern "C" fn jux_window_get_position(
    win: *mut c_void,
    x_out: *mut i32,
    y_out: *mut i32,
) -> JuxResult {
    ffi_try!({
        if win.is_null() || x_out.is_null() || y_out.is_null() {
            return Err("null argument".to_string());
        }
        let win = &*(win as *const JuxWindow);
        let pos = win.window.outer_position().map_err(|e| format!("{e}"))?;
        *x_out = pos.x;
        *y_out = pos.y;
        Ok(())
    })
}

/// Set minimum inner size in logical pixels.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_min_inner_size(
    win: *mut c_void,
    width: f64,
    height: f64,
) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        let win = &*(win as *const JuxWindow);
        win.window
            .set_min_inner_size(Some(LogicalSize::new(width, height)));
        Ok(())
    })
}

/// Make the title-bar buttons of tao's Wayland header bar clickable.
///
/// On Wayland, tao (0.33) builds its own client-side title bar: a
/// `GtkHeaderBar` wrapped in a `GtkEventBox` with `above_child = true`. That
/// puts the event box's input window on top of the header bar's children, so
/// the minimize / maximize / close buttons never receive clicks (dragging and
/// double-click still work, because the header bar handles those via the
/// event box's propagated events). The buttons only start working once a
/// maximize re-stacks their input windows above it.
///
/// Turning `above_child` off lets the buttons receive their own events while
/// presses elsewhere still propagate up to the header bar. tao 0.38 removed
/// this custom header bar entirely; this can go once tao is upgraded.
///
/// Must run on the GTK thread, right after the window is built.
#[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
pub(crate) fn fix_wayland_titlebar_input(window: &Window) {
    use gtk::prelude::*;
    use tao::platform::unix::WindowExtUnix;
    if let Some(event_box) = window
        .gtk_window()
        .titlebar()
        .and_then(|t| t.downcast::<gtk::EventBox>().ok())
    {
        event_box.set_above_child(false);
    }
}

/// The window's content size in logical pixels: the area the webview fills.
///
/// On GTK this is the window's own size, which leaves out client-side decorations. tao (0.33) reports the size
/// of the whole GTK window allocation instead (in `inner_size()` and `WindowEvent::Resized`), which on Wayland,
/// where GTK draws the decorations itself, also takes in the header bar and the drop shadow around the window:
/// 52 px wider and 99 px taller than the content with the default theme. Passing that size back to
/// `set_inner_size` would grow the window by the decorations each time.
///
/// Elsewhere tao's inner size is already the content size: `reported` (tao's physical size) is used as it is.
/// Call on the event loop thread.
pub(crate) fn content_size(window: &Window, reported: PhysicalSize<u32>) -> LogicalSize<f64> {
    #[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
    {
        use gtk::prelude::*;
        use tao::platform::unix::WindowExtUnix;
        if gtk::is_initialized_main_thread() {
            let (w, h) = window.gtk_window().size();
            if w > 0 && h > 0 {
                return LogicalSize::new(w as f64, h as f64);
            }
        }
    }
    reported.to_logical(window.scale_factor())
}

/// Reports the window's content size to Java (event tag 10, Resized) each time GTK lays out the webview's box at
/// a new size, in place of tao's `Resized`, whose size includes Wayland's client-side decorations (see
/// [`content_size`]).
///
/// tao sends `Resized` from the window's configure event, and right after a maximize or restore GTK has not yet
/// updated its decoration margins, so even the window's own size is briefly off by the shadow. The box's
/// allocation is the size the page actually gets; the last one of each layout pass is reported.
///
/// Call on the GTK thread, once, right after the window is built and registered; `win_id` is the `JuxWindow`
/// pointer Java knows the window by.
#[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
pub(crate) fn report_content_size(window: &Window, win_id: u64) {
    use gtk::prelude::*;
    use std::cell::Cell;
    use tao::platform::unix::WindowExtUnix;
    if let Some(vbox) = window.default_vbox() {
        // The latest allocation, the last one reported, and whether a report is already waiting.
        let state = std::rc::Rc::new((Cell::new((0, 0)), Cell::new((0, 0)), Cell::new(false)));
        vbox.connect_size_allocate(move |_, allocation| {
            let size = (allocation.width(), allocation.height());
            // GTK gives a 1x1 placeholder allocation before the window is first shown.
            if size.0 <= 1 || size.1 <= 1 {
                return;
            }
            state.0.set(size);
            if state.2.replace(true) {
                return;
            }
            // Report once the layout pass is over: on a maximize or restore GTK allocates twice in one pass, first
            // with the old decoration margins, and only the second size is right.
            let state = state.clone();
            gtk::glib::idle_add_local_once(move || {
                state.2.set(false);
                let size = state.0.get();
                if state.1.replace(size) != size {
                    unsafe { crate::app::fire_event(win_id, 10, Some(&format!("{},{}", size.0, size.1))) };
                }
            });
        });
    }
}

/// Show the title in tao's Wayland header bar.
///
/// On Wayland, tao (0.33) gives its `GtkHeaderBar` (inside a `GtkEventBox`, see
/// [`fix_wayland_titlebar_input`]) an explicit title when the window is built,
/// which is "tao window" since jux builds windows before their title is known.
/// An explicit header bar title overrides the window's, so `set_title` alone
/// never changes what the title bar shows. Setting the header bar's title too
/// fixes that. Off Wayland there is no such header bar and this does nothing.
///
/// Only touches GTK on the GTK thread; window properties are set there.
#[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
fn set_wayland_header_title(window: &Window, title: &str) {
    use gtk::prelude::*;
    use tao::platform::unix::WindowExtUnix;
    if !gtk::is_initialized_main_thread() {
        return;
    }
    if let Some(header) = window
        .gtk_window()
        .titlebar()
        .and_then(|t| t.downcast::<gtk::EventBox>().ok())
        .and_then(|event_box| event_box.child())
        .and_then(|child| child.downcast::<gtk::HeaderBar>().ok())
    {
        header.set_title(Some(title));
    }
}

/// Set the window position in logical pixels.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_position(
    win: *mut c_void,
    x: f64,
    y: f64,
) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        let win = &*(win as *const JuxWindow);
        win.window
            .set_outer_position(LogicalPosition::new(x, y));
        Ok(())
    })
}

/// Set whether the window is resizable.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_resizable(
    win: *mut c_void,
    v: bool,
) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        (&*(win as *const JuxWindow)).window.set_resizable(v);
        Ok(())
    })
}

/// Set whether the window can be minimized.
/// On Windows this removes the `WS_MINIMIZEBOX` style.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_minimizable(
    win: *mut c_void,
    v: bool,
) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        (&*(win as *const JuxWindow)).window.set_minimizable(v);
        Ok(())
    })
}

/// Set whether the window can be maximized.
/// On Windows this removes the `WS_MAXIMIZEBOX` style.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_maximizable(
    win: *mut c_void,
    v: bool,
) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        (&*(win as *const JuxWindow)).window.set_maximizable(v);
        Ok(())
    })
}

/// Set whether the window has native OS decorations.
/// On Windows, also enables shadow for undecorated windows.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_decorations(
    win: *mut c_void,
    decorations: bool,
) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        let win = &*(win as *const JuxWindow);
        win.window.set_decorations(decorations);
        #[cfg(target_os = "windows")]
        if !decorations {
            use tao::platform::windows::WindowExtWindows;
            win.window.set_undecorated_shadow(true);
        }
        Ok(())
    })
}

/// Set the window always-on-top state.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_always_on_top(
    win: *mut c_void,
    v: bool,
) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        (&*(win as *const JuxWindow)).window.set_always_on_top(v);
        Ok(())
    })
}

/// Set the window visibility. When showing a minimized window,
/// restores it first — `set_visible(true)` alone uses `SW_SHOW`
/// which does not un-minimize on Windows.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_visible(
    win: *mut c_void,
    visible: bool,
) -> JuxResult {
    ffi_try!({
        if win.is_null() || !crate::app::is_window_alive(win) {
            return Err("null or freed window".to_string());
        }
        let w = &*(win as *const JuxWindow);
        if visible && w.window.is_minimized() {
            w.window.set_minimized(false);
        }
        w.window.set_visible(visible);
        if visible {
            w.window.set_focus();
        }
        Ok(())
    })
}

/// Set the window fullscreen mode using tao's API.
/// tao manages window style save/restore internally.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_fullscreen(
    win: *mut c_void,
    fullscreen: bool,
) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        let win = &*(win as *const JuxWindow);

        // Set chrome flag BEFORE tao transitions — WM_NCCALCSIZE needs it
        crate::chrome::set_fullscreen_flag(fullscreen);

        let wid = win.window.id();
        let win_id = (win as *const JuxWindow) as u64;
        if fullscreen {
            win.window
                .set_fullscreen(Some(tao::window::Fullscreen::Borderless(None)));
            let old = crate::app::set_tracked_state(&wid, 3);
            if old != 3 { crate::app::fire_event(win_id, 16, None); }
        } else {
            win.window.set_fullscreen(None);
            let old = crate::app::set_tracked_state(&wid, 0);
            if old != 0 { crate::app::fire_event(win_id, 15, None); }
        }

        Ok(())
    })
}

/// Minimize the window.
#[no_mangle]
pub unsafe extern "C" fn jux_window_minimize(win: *mut c_void) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        (&*(win as *const JuxWindow)).window.set_minimized(true);
        Ok(())
    })
}

/// Maximize the window.
#[no_mangle]
pub unsafe extern "C" fn jux_window_maximize(win: *mut c_void) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        (&*(win as *const JuxWindow)).window.set_maximized(true);
        Ok(())
    })
}

/// Check if the window is maximized.
#[no_mangle]
pub unsafe extern "C" fn jux_window_is_maximized(win: *mut c_void) -> bool {
    if win.is_null() {
        return false;
    }
    (&*(win as *const JuxWindow)).window.is_maximized()
}

/// Check if the window is minimized.
#[no_mangle]
pub unsafe extern "C" fn jux_window_is_minimized(win: *mut c_void) -> bool {
    if win.is_null() {
        return false;
    }
    (&*(win as *const JuxWindow)).window.is_minimized()
}

/// Check if the window is currently visible.
#[no_mangle]
pub unsafe extern "C" fn jux_window_is_visible(win: *mut c_void) -> bool {
    if win.is_null() {
        return false;
    }
    (&*(win as *const JuxWindow)).window.is_visible()
}

/// Check if the window is focused.
#[no_mangle]
pub unsafe extern "C" fn jux_window_is_focused(win: *mut c_void) -> bool {
    if win.is_null() {
        return false;
    }
    (&*(win as *const JuxWindow)).window.is_focused()
}

/// Release focus from the window.
///
/// On Windows this sets the foreground window to the desktop, effectively
/// unfocusing the calling window. On Linux/X11 this lowers the window in
/// the stacking order. On macOS and Wayland this is currently a no-op.
///
/// # Safety
/// `win` must be a valid pointer to a `JuxWindow` or null.
#[no_mangle]
pub unsafe extern "C" fn jux_window_release_focus(
    win: *mut c_void,
) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        let _win = &*(win as *const JuxWindow);

        #[cfg(target_os = "windows")]
        {
            // Set the foreground window to the desktop, which effectively
            // removes keyboard focus from our window without minimizing it.
            let desktop = windows_sys::Win32::UI::WindowsAndMessaging::GetDesktopWindow();
            windows_sys::Win32::UI::WindowsAndMessaging::SetForegroundWindow(desktop);
        }

        #[cfg(target_os = "linux")]
        {
            // On X11, lower the window in the stacking order to release
            // focus. Wayland compositors do not allow client-side unfocus,
            // so this is effectively a no-op there.
            use gtk::prelude::WidgetExt;
            use tao::platform::unix::WindowExtUnix;
            if let Some(gdk_win) = _win.window.gtk_window().window() {
                gdk_win.lower();
            }
        }

        #[cfg(target_os = "macos")]
        {
            // No objc runtime crate available — no-op for now.
            // A future implementation could call [NSWindow resignKeyWindow].
        }

        Ok(())
    })
}

/// Set the window opacity (0.0 = fully transparent, 1.0 = fully opaque).
/// Note: on some platforms this may be a no-op.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_opacity(
    win: *mut c_void,
    _opacity: f64,
) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        // tao does not have a cross-platform set_opacity method.
        // On Windows, we can use the Win32 API directly.
        #[cfg(target_os = "windows")]
        {
            use tao::platform::windows::WindowExtWindows;
            let win = &*(win as *const JuxWindow);
            let hwnd = win.window.hwnd() as windows_sys::Win32::Foundation::HWND;
            // Get current extended style
            let ex_style = windows_sys::Win32::UI::WindowsAndMessaging::GetWindowLongPtrW(
                hwnd,
                windows_sys::Win32::UI::WindowsAndMessaging::GWL_EXSTYLE,
            );
            // Add WS_EX_LAYERED
            windows_sys::Win32::UI::WindowsAndMessaging::SetWindowLongPtrW(
                hwnd,
                windows_sys::Win32::UI::WindowsAndMessaging::GWL_EXSTYLE,
                ex_style | 0x00080000, // WS_EX_LAYERED
            );
            let alpha = (_opacity.clamp(0.0, 1.0) * 255.0) as u8;
            windows_sys::Win32::UI::WindowsAndMessaging::SetLayeredWindowAttributes(
                hwnd,
                0,
                alpha,
                0x00000002, // LWA_ALPHA
            );
        }
        #[cfg(not(target_os = "windows"))]
        {
            let _ = _opacity; // suppress unused warning
        }
        Ok(())
    })
}

/// Center the window on its current monitor.
#[no_mangle]
pub unsafe extern "C" fn jux_window_center(win: *mut c_void) -> JuxResult {
    ffi_try!({
        if win.is_null() {
            return Err("null".to_string());
        }
        let win = &*(win as *const JuxWindow);
        if let Some(monitor) = win.window.current_monitor() {
            let monitor_size = monitor.size();
            let monitor_pos = monitor.position();
            let win_size = win.window.outer_size();
            let x =
                monitor_pos.x + ((monitor_size.width as i32 - win_size.width as i32) / 2);
            let y =
                monitor_pos.y + ((monitor_size.height as i32 - win_size.height as i32) / 2);
            win.window
                .set_outer_position(tao::dpi::PhysicalPosition::new(x, y));
        }
        Ok(())
    })
}

/// Center the child window on the same monitor as the owner window.
///
/// Finds the monitor that the owner window is currently on, then centers
/// the child window on that monitor.  If `owner` is null, falls back to
/// centering on the child's own (primary) monitor.
#[no_mangle]
pub unsafe extern "C" fn jux_window_center_on_owner(
    child_win: *mut c_void,
    owner_win: *mut c_void,
) -> JuxResult {
    ffi_try!({
        if child_win.is_null() {
            return Err("null child window".to_string());
        }

        let child = &*(child_win as *const JuxWindow);

        // Determine which monitor to center on: the owner's monitor if
        // available, otherwise the child's own (primary) monitor.
        let monitor = if !owner_win.is_null() {
            let owner = &*(owner_win as *const JuxWindow);
            owner.window.current_monitor()
        } else {
            child.window.current_monitor()
        };

        if let Some(monitor) = monitor {
            let ms = monitor.size();
            let mp = monitor.position();
            let cs = child.window.outer_size();
            let x = mp.x + ((ms.width as i32 - cs.width as i32) / 2);
            let y = mp.y + ((ms.height as i32 - cs.height as i32) / 2);
            child.window.set_outer_position(tao::dpi::PhysicalPosition::new(x, y));
        }
        Ok(())
    })
}

/// Set the window icon from raw image bytes (PNG or JPEG).
/// The image is decoded to RGBA, resized to both small (16x16) and
/// large (256x256) variants, and set via WM_SETICON on Windows so the
/// OS picks the best size for each context (title bar, taskbar, alt-tab).
/// On other platforms, falls back to tao's single-icon API.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_icon(
    win: *mut c_void,
    data: *const u8,
    len: usize,
) -> JuxResult {
    ffi_try!({
        if win.is_null() || data.is_null() || len == 0 {
            return Err("null argument".to_string());
        }
        // Reject absurdly large icon data to prevent memory issues
        if len > 100 * 1024 * 1024 {
            return Err("icon data exceeds 100 MB limit".to_string());
        }
        let win = &*(win as *const JuxWindow);
        let bytes = std::slice::from_raw_parts(data, len);

        let img = image::load_from_memory(bytes)
            .map_err(|e| format!("Failed to decode icon: {e}"))?;

        #[cfg(target_os = "windows")]
        {
            use tao::platform::windows::WindowExtWindows;
            let hwnd = win.window.hwnd() as windows_sys::Win32::Foundation::HWND;

            // Create small icon (16x16) for title bar
            let small = img.resize_exact(16, 16, image::imageops::FilterType::Lanczos3).into_rgba8();
            set_win32_icon(hwnd, &small, 0 /* ICON_SMALL */);

            // Create large icon (48x48) for taskbar / alt-tab
            let large = img.resize_exact(48, 48, image::imageops::FilterType::Lanczos3).into_rgba8();
            set_win32_icon(hwnd, &large, 1 /* ICON_BIG */);
        }

        #[cfg(not(target_os = "windows"))]
        {
            let rgba = img.into_rgba8();
            let (w, h) = rgba.dimensions();
            let icon = tao::window::Icon::from_rgba(rgba.into_raw(), w, h)
                .map_err(|e| format!("Failed to create icon: {e}"))?;
            win.window.set_window_icon(Some(icon));
        }

        Ok(())
    })
}

/// Create a Win32 HICON from an RGBA image and send it via WM_SETICON.
/// `icon_type`: 0 = ICON_SMALL, 1 = ICON_BIG
#[cfg(target_os = "windows")]
unsafe fn set_win32_icon(
    hwnd: windows_sys::Win32::Foundation::HWND,
    img: &image::RgbaImage,
    icon_type: usize,
) {
    let (w, h) = img.dimensions();

    // Convert RGBA to BGRA (Windows expects BGRA for CreateIcon)
    let mut bgra: Vec<u8> = Vec::with_capacity((w * h * 4) as usize);
    for pixel in img.pixels() {
        bgra.push(pixel[2]); // B
        bgra.push(pixel[1]); // G
        bgra.push(pixel[0]); // R
        bgra.push(pixel[3]); // A
    }

    let hicon = windows_sys::Win32::UI::WindowsAndMessaging::CreateIcon(
        0 as _, // hInstance
        w as i32,
        h as i32,
        1,  // planes
        32, // bits per pixel
        std::ptr::null(), // AND mask (unused for 32-bit icons)
        bgra.as_ptr(),    // XOR mask (BGRA data)
    );

    if !hicon.is_null() {
        const WM_SETICON: u32 = 0x0080;
        windows_sys::Win32::UI::WindowsAndMessaging::SendMessageW(
            hwnd, WM_SETICON, icon_type, hicon as isize,
        );
    }
}

/// Set the hit-test handler for custom titlebar regions.
/// This is a legacy stub — use `jux_window_install_custom_chrome` in the
/// `chrome` module for full custom chrome support.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_hittest_handler(
    _win: *mut c_void,
    _handler: *mut c_void,
    _ctx: *mut c_void,
) -> JuxResult {
    JuxResult::ok()
}

/// Register a keyboard accelerator. Reserved for future use.
#[no_mangle]
pub unsafe extern "C" fn jux_window_register_accelerator(
    _win: *mut c_void,
    _accel: *const c_char,
    _cb: *mut c_void,
    _ctx: *mut c_void,
) -> JuxResult {
    JuxResult::ok()
}

// ═══════════════════════════════════════════════════════════════
// Owner / child relationship
// ═══════════════════════════════════════════════════════════════

/// Set or clear the owner of a window.
///
/// On Windows this uses `SetWindowLongPtrW(GWLP_HWNDPARENT)` so the child
/// window always stays in front of its owner in Z-order.  Owned windows are
/// hidden when the owner is minimized and are brought forward automatically
/// by the window manager.
///
/// Pass **null** for `owner` to clear ownership.
///
/// On non-Windows platforms this is currently a no-op (returns OK).
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_owner(
    child_win: *mut c_void,
    owner_win: *mut c_void,
) -> JuxResult {
    ffi_try!({
        if child_win.is_null() {
            return Err("null child window".to_string());
        }

        #[cfg(target_os = "windows")]
        {
            use tao::platform::windows::WindowExtWindows;

            let child = &*(child_win as *const JuxWindow);
            let child_hwnd = child.window.hwnd() as windows_sys::Win32::Foundation::HWND;

            // GWLP_HWNDPARENT = -8 — sets the owner for a top-level window.
            const GWLP_HWNDPARENT: i32 = -8;

            let owner_hwnd: isize = if owner_win.is_null() {
                0
            } else {
                let owner = &*(owner_win as *const JuxWindow);
                owner.window.hwnd() as isize
            };

            windows_sys::Win32::UI::WindowsAndMessaging::SetWindowLongPtrW(
                child_hwnd,
                GWLP_HWNDPARENT,
                owner_hwnd,
            );
        }

        #[cfg(not(target_os = "windows"))]
        {
            let _ = owner_win;
        }

        Ok(())
    })
}

/// Enables or disables a window for user input.
///
/// When disabled, the window does not receive keyboard or mouse input — this
/// is the standard Win32 mechanism for modal dialog behavior. The window
/// remains visible and painted but is unresponsive to user interaction.
///
/// On Windows this calls `EnableWindow(hwnd, enabled)`. On other platforms
/// this is currently a no-op.
///
/// # Safety
/// `win` must be a valid pointer to a `JuxWindow` or null.
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_enabled(
    win: *mut c_void,
    enabled: bool,
) -> JuxResult {
    ffi_try!({
        if win.is_null() || !crate::app::is_window_alive(win) {
            return Err("null or freed window".to_string());
        }

        #[cfg(target_os = "windows")]
        {
            use tao::platform::windows::WindowExtWindows;

            let w = &*(win as *const JuxWindow);
            let hwnd = w.window.hwnd() as windows_sys::Win32::Foundation::HWND;
            windows_sys::Win32::UI::Input::KeyboardAndMouse::EnableWindow(
                hwnd,
                enabled as i32,
            );
        }

        #[cfg(not(target_os = "windows"))]
        {
            let _ = enabled;
        }

        Ok(())
    })
}

// ═══════════════════════════════════════════════════════════════
// HWND finder — locates a Jux Window's native window handle
// ═══════════════════════════════════════════════════════════════

/// Finds the native window handle (HWND on Windows) of a Jux Window
/// by matching process ID, visibility, and screen bounds.
///
/// This function enumerates all top-level windows belonging to the current
/// process and returns the first visible window whose bounds match the
/// given position and size within a tolerance of ±10 pixels (to account
/// for DPI scaling and window frame adjustments).
///
/// # Parameters
/// - `x`: Expected screen X position of the window (logical pixels)
/// - `y`: Expected screen Y position of the window (logical pixels)
/// - `width`: Expected width of the window (logical pixels)
/// - `height`: Expected height of the window (logical pixels)
///
/// # Returns
/// The native window handle as an `isize` (HWND on Windows), or `0` if
/// no matching window was found.
///
/// # Platform support
/// - **Windows**: Full implementation using Win32 `EnumWindows`.
/// - **macOS/Linux**: Returns `0` (not yet implemented — use platform-specific APIs).
#[no_mangle]
pub unsafe extern "C" fn jux_find_window_handle(
    x: i32,
    y: i32,
    width: i32,
    height: i32,
) -> isize {
    #[cfg(target_os = "windows")]
    {
        find_hwnd_windows(x, y, width, height)
    }
    #[cfg(not(target_os = "windows"))]
    {
        let _ = (x, y, width, height);
        0
    }
}

/// Windows implementation: enumerate top-level windows and match by
/// process ID + bounds.
#[cfg(target_os = "windows")]
unsafe fn find_hwnd_windows(x: i32, y: i32, width: i32, height: i32) -> isize {
    use windows_sys::Win32::Foundation::{BOOL, HWND, LPARAM, RECT, TRUE};
    use windows_sys::Win32::UI::WindowsAndMessaging::{
        EnumWindows, GetWindowRect, IsWindowVisible, GetWindowThreadProcessId,
    };

    /// Context struct passed through the EnumWindows callback.
    #[repr(C)]
    struct FindCtx {
        target_x: i32,
        target_y: i32,
        target_w: i32,
        target_h: i32,
        current_pid: u32,
        found_hwnd: isize,
    }

    /// EnumWindows callback — called once per top-level window.
    /// Returns TRUE to continue enumeration, FALSE to stop.
    unsafe extern "system" fn enum_callback(hwnd: HWND, lparam: LPARAM) -> BOOL {
        let ctx = &mut *(lparam as *mut FindCtx);

        // Check if this window belongs to our process
        let mut window_pid: u32 = 0;
        GetWindowThreadProcessId(hwnd, &mut window_pid);
        if window_pid != ctx.current_pid {
            return TRUE; // continue
        }

        // Check if visible
        if IsWindowVisible(hwnd) == 0 {
            return TRUE; // continue
        }

        // Get window bounds
        let mut rect: RECT = std::mem::zeroed();
        if GetWindowRect(hwnd, &mut rect) == 0 {
            return TRUE; // continue
        }

        let w = rect.right - rect.left;
        let h = rect.bottom - rect.top;
        let tolerance = 10;

        // Match bounds within tolerance
        if (rect.left - ctx.target_x).abs() <= tolerance
            && (rect.top - ctx.target_y).abs() <= tolerance
            && (w - ctx.target_w).abs() <= tolerance
            && (h - ctx.target_h).abs() <= tolerance
        {
            ctx.found_hwnd = hwnd as isize;
            return 0; // FALSE — stop enumeration
        }

        TRUE // continue
    }

    let mut ctx = FindCtx {
        target_x: x,
        target_y: y,
        target_w: width,
        target_h: height,
        current_pid: std::process::id(),
        found_hwnd: 0,
    };

    EnumWindows(Some(enum_callback), &mut ctx as *mut FindCtx as LPARAM);

    ctx.found_hwnd
}
