// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Custom window chrome — WndProc subclass + snap layout overlay.
//!
//! Subclasses the window's WndProc to:
//! - **WM_NCCALCSIZE**: extend client area into the titlebar (hides native
//!   chrome while keeping `WS_CAPTION`, `WS_THICKFRAME`, `WS_MAXIMIZEBOX`
//!   so snap layouts and window management still work).
//! - **WM_NCHITTEST**: call the Java hit-test callback to determine whether
//!   the mouse is on the caption, a button (min/max/close), or client area.
//! - **WM_NCMOUSEMOVE / WM_NCLBUTTONDOWN / WM_NCLBUTTONUP**: forward to
//!   the client area as regular mouse messages so HTML buttons in the
//!   WebView get hover/click events.
//! - **WM_NCRBUTTONUP**: open the system menu on right-click on the caption.
//!
//! A transparent overlay child HWND is positioned over the maximize button
//! and returns `HTMAXBUTTON` from `WM_NCHITTEST`, which triggers the
//! Windows 11 Snap Layouts flyout. The overlay forwards all mouse messages
//! to the WebView so the HTML button still receives hover/click events.

#[cfg(target_os = "windows")]
mod win32 {
    use std::ffi::c_void;
    use std::sync::Mutex;

    use windows_sys::Win32::Foundation::{HWND, LPARAM, LRESULT, WPARAM, RECT, POINT, FALSE};
    use windows_sys::Win32::Graphics::Gdi::*;
    use windows_sys::Win32::System::LibraryLoader::GetModuleHandleW;
    use windows_sys::Win32::UI::HiDpi::GetDpiForWindow;
    use windows_sys::Win32::UI::WindowsAndMessaging::*;

    use crate::{ffi_try, JuxHitTestCallback, JuxResult};
    use crate::window::JuxWindow;

    // GetSystemMetricsForDpi is not in windows-sys 0.59 feature set.
    extern "system" {
        fn GetSystemMetricsForDpi(nIndex: i32, dpi: u32) -> i32;
    }

    // ── Win32 constants ──────────────────────────────────────────

    const HTCLIENT: i32 = 1;
    const HTCAPTION: i32 = 2;
    const HTMINBUTTON: i32 = 8;
    const HTMAXBUTTON: i32 = 9;
    const HTCLOSE: i32 = 20;
    const HTTOP: i32 = 12;

    const WM_NCMOUSEMOVE: u32 = 0x00A0;
    const WM_NCLBUTTONDOWN: u32 = 0x00A1;
    const WM_NCLBUTTONUP: u32 = 0x00A2;
    const WM_NCRBUTTONUP: u32 = 0x00A5;
    const WM_LBUTTONDOWN: u32 = 0x0201;
    const WM_LBUTTONUP: u32 = 0x0202;

    /// DIP → physical pixel conversion, avoiding integer overflow.
    fn mul_div(a: i32, b: i32, c: i32) -> i32 {
        ((a as i64 * b as i64 + c as i64 / 2) / c as i64) as i32
    }

    /// Extract the signed x-coordinate from an LPARAM (low word).
    fn get_x_lparam(lp: LPARAM) -> i32 {
        (lp & 0xFFFF) as i16 as i32
    }

    /// Extract the signed y-coordinate from an LPARAM (high word).
    fn get_y_lparam(lp: LPARAM) -> i32 {
        ((lp >> 16) & 0xFFFF) as i16 as i32
    }

    // ── Chrome state ─────────────────────────────────────────────

    /// Per-window custom chrome state.
    struct ChromeState {
        /// The main window HWND.
        parent: HWND,
        /// The original WndProc before subclassing.
        default_wndproc: WNDPROC,
        /// Java hit-test callback (called on every WM_NCHITTEST).
        hit_test_cb: Option<JuxHitTestCallback>,
        /// Opaque context pointer passed to the callback.
        hit_test_ctx: *mut c_void,
        /// Whether the window is currently fullscreen.
        fullscreen: bool,
        /// WM_SIZE wParam override for maximize (like nfx).
        wm_size_wparam: i32,
        /// Whether chrome has been activated (frame change applied).
        activated: bool,

        // ── Snap layout overlay ──────────────────────────────────
        /// Overlay HWND (child of parent, region-clipped to max button).
        overlay: HWND,
        /// WebView2 child HWND — mouse events from the overlay are
        /// forwarded here so HTML buttons get hover/click.
        webview_child: HWND,
        /// Maximize button rect in DIP.
        max_btn: RECT,
        /// Whether the max button rect has been set.
        max_btn_valid: bool,
        /// Whether the overlay window class has been registered.
        class_registered: bool,
    }

    unsafe impl Send for ChromeState {}
    unsafe impl Sync for ChromeState {}

    static STATE: Mutex<ChromeState> = Mutex::new(ChromeState {
        parent: 0 as HWND,
        default_wndproc: None,
        hit_test_cb: None,
        hit_test_ctx: std::ptr::null_mut(),
        fullscreen: false,
        wm_size_wparam: -1,
        activated: false,
        overlay: 0 as HWND,
        webview_child: 0 as HWND,
        max_btn: RECT { left: 0, top: 0, right: 0, bottom: 0 },
        max_btn_valid: false,
        class_registered: false,
    });

    // ── Helpers ──────────────────────────────────────────────────

    /// Convert screen coordinates (LPARAM) to client-relative coords
    /// for the given window, packed back into an LPARAM.
    unsafe fn screen_to_client_lparam(hwnd: HWND, lp: LPARAM) -> LPARAM {
        let mut pt = POINT {
            x: get_x_lparam(lp),
            y: get_y_lparam(lp),
        };
        ScreenToClient(hwnd, &mut pt);
        ((pt.y as u16 as LPARAM) << 16) | (pt.x as u16 as LPARAM)
    }

    /// Forward a non-client mouse message to a target HWND as a
    /// regular client-area mouse message (screen → client coords).
    unsafe fn send_mouse_to(target: HWND, client_msg: u32, screen_lp: LPARAM) {
        let client_lp = screen_to_client_lparam(target, screen_lp);
        SendMessageW(target, client_msg, 0, client_lp);
    }

    /// Open the window system menu at the given screen position.
    unsafe fn open_system_menu(hwnd: HWND, x: i32, y: i32) {
        let menu = GetSystemMenu(hwnd, FALSE);
        if menu == 0 as _ { return; }

        let is_max = IsZoomed(hwnd) != 0;
        EnableMenuItem(menu, SC_RESTORE,
            MF_BYCOMMAND | if is_max { MF_ENABLED } else { MF_GRAYED });
        EnableMenuItem(menu, SC_MOVE,
            MF_BYCOMMAND | if is_max { MF_GRAYED } else { MF_ENABLED });
        EnableMenuItem(menu, SC_SIZE,
            MF_BYCOMMAND | if is_max { MF_GRAYED } else { MF_ENABLED });
        EnableMenuItem(menu, SC_MINIMIZE, MF_BYCOMMAND | MF_ENABLED);
        EnableMenuItem(menu, SC_MAXIMIZE,
            MF_BYCOMMAND | if is_max { MF_GRAYED } else { MF_ENABLED });
        EnableMenuItem(menu, SC_CLOSE, MF_BYCOMMAND | MF_ENABLED);
        SetMenuDefaultItem(menu, SC_CLOSE, 0);

        let cmd = TrackPopupMenu(
            menu, TPM_RETURNCMD | TPM_LEFTBUTTON,
            x, y, 0, hwnd, std::ptr::null(),
        );
        if cmd != 0 {
            PostMessageW(hwnd, WM_SYSCOMMAND, cmd as usize, 0);
        }
    }

    // ── JS-based hover state for chrome buttons ───────────────────
    //
    // CSS :hover cannot be triggered by synthetic Win32 messages.
    // Instead, we toggle a `data-jux-snap-hover` attribute on the
    // hovered button via JS, and clear it from all others. The
    // companion CSS rule (injected or author-defined) styles it.

    /// The name of the button currently hovered via WM_NCMOUSEMOVE
    /// ("minimize", "maximize", "close"), or empty if none.
    /// Used for debouncing — only posts JS when state changes.
    static CHROME_HOVER: Mutex<&str> = Mutex::new("");

    /// CSS cursor name → native cursor ID mapping.
    /// Used by the hover JS to resolve the CSS `cursor` property.
    const JS_CURSOR_MAP: &str =
        "var __juxCursorMap={pointer:1,crosshair:2,text:3,move:4,\
         'not-allowed':5,wait:6,progress:7,help:8,default:0,auto:0};";

    /// Set hover on the named button, clearing any previous hover.
    /// Also reads the CSS `cursor` property from the element and
    /// sends the mapped cursor ID to the native layer via IPC.
    fn set_chrome_hover(name: &'static str) {
        let mut current = CHROME_HOVER.lock().unwrap();
        if *current == name { return; } // debounce
        *current = name;
        drop(current);
        // Remove attribute from ALL hit buttons, add to the target.
        // Also read the CSS cursor and send it to native so the
        // overlay HWND shows the correct cursor.
        post_js(&format!(
            "(function(){{\
               document.querySelectorAll('[data-jux-snap-hover]')\
                 .forEach(function(e){{e.removeAttribute('data-jux-snap-hover')}});\
               var e=document.querySelector('[data-jux-hit=\"{}\"]');\
               if(e){{\
                 e.setAttribute('data-jux-snap-hover','');\
                 {}\
                 var cs=getComputedStyle(e).cursor||'default';\
                 var id=__juxCursorMap[cs];\
                 if(id===undefined)id=0;\
                 if(window.__jux&&window.__jux.invoke)\
                   window.__jux.invoke('__jux_set_snap_cursor',{{cursor:id}})\
               }}\
             }})()", name, JS_CURSOR_MAP));
    }

    /// Clear hover from all chrome buttons.
    fn clear_chrome_hover() {
        let mut current = CHROME_HOVER.lock().unwrap();
        if current.is_empty() { return; } // debounce
        *current = "";
        drop(current);
        post_js(
            "(function(){\
               document.querySelectorAll('[data-jux-snap-hover]')\
                 .forEach(function(e){e.removeAttribute('data-jux-snap-hover')})\
             })()");
    }

    // ── Main window WndProc subclass ─────────────────────────────

    /// The subclass WndProc that handles custom chrome behavior.
    unsafe extern "system" fn chrome_wndproc(
        hwnd: HWND, msg: u32, wp: WPARAM, lp: LPARAM,
    ) -> LRESULT {
        let s = STATE.lock().unwrap();
        let default_wndproc = s.default_wndproc;
        let hit_test_cb = s.hit_test_cb;
        let hit_test_ctx = s.hit_test_ctx;
        let fullscreen = s.fullscreen;
        let wm_size_wparam = s.wm_size_wparam;
        drop(s);

        match msg {
            // ── WM_NCCALCSIZE ────────────────────────────────────
            WM_NCCALCSIZE => {
                if wp == 0 || fullscreen {
                    return CallWindowProcW(default_wndproc, hwnd, msg, wp, lp);
                }

                let params = &mut *(lp as *mut NCCALCSIZE_PARAMS);
                let original_top = params.rgrc[0].top;

                let result = CallWindowProcW(default_wndproc, hwnd, msg, wp, lp);
                if result != 0 { return result; }

                // Restore original top — removes the titlebar by extending
                // client area upward, keeping left/right/bottom frame.
                params.rgrc[0].top = original_top;

                // When maximized, inset by frame thickness to prevent
                // content bleeding under the taskbar.
                if IsZoomed(hwnd) != 0 {
                    let dpi = GetDpiForWindow(hwnd);
                    let dpi = if dpi == 0 { 96 } else { dpi } as u32;
                    let resize_h = GetSystemMetricsForDpi(SM_CXPADDEDBORDER, dpi)
                                 + GetSystemMetricsForDpi(SM_CYSIZEFRAME, dpi);
                    params.rgrc[0].top += resize_h;
                }

                return result;
            }

            // ── WM_NCHITTEST ─────────────────────────────────────
            WM_NCHITTEST => {
                if fullscreen {
                    return CallWindowProcW(default_wndproc, hwnd, msg, wp, lp);
                }

                let default_hit = CallWindowProcW(default_wndproc, hwnd, msg, wp, lp) as i32;

                // Preserve native resize borders on all edges.
                if matches!(default_hit, 10 | 11 | 12 | 13 | 14 | 15 | 16 | 17) {
                    return default_hit as LRESULT;
                }

                // Convert screen → client DIP coords.
                let mut pt = POINT { x: get_x_lparam(lp), y: get_y_lparam(lp) };
                ScreenToClient(hwnd, &mut pt);

                let dpi = GetDpiForWindow(hwnd);
                let dpi = if dpi == 0 { 96 } else { dpi } as i32;
                let dip_x = mul_div(pt.x, 96, dpi);
                let dip_y = mul_div(pt.y, 96, dpi);

                // Thin top resize border within client area.
                if IsZoomed(hwnd) == 0 {
                    let resize_h = mul_div(
                        GetSystemMetricsForDpi(SM_CYFRAME, dpi as u32)
                            + GetSystemMetricsForDpi(SM_CXPADDEDBORDER, dpi as u32),
                        96, dpi);
                    if dip_y >= 0 && dip_y < resize_h {
                        return HTTOP as LRESULT;
                    }
                }

                // Java hit-test callback.
                if let Some(cb) = hit_test_cb {
                    let result = cb(dip_x, dip_y, false, hit_test_ctx);
                    if result != 0 {
                        return result as LRESULT;
                    }
                }

                return HTCLIENT as LRESULT;
            }

            // ── WM_NCMOUSEMOVE ───────────────────────────────────
            // Toggle data-jux-snap-hover attribute via JS so the
            // HTML button shows hover styling. CSS :hover doesn't
            // trigger from synthetic Win32 messages, so we use JS
            // to set the attribute and a CSS rule to style it.
            WM_NCMOUSEMOVE => {
                let hit = wp as i32;
                let hit_name = match hit {
                    HTMINBUTTON => Some("minimize"),
                    HTCLOSE     => Some("close"),
                    _ => None,
                };
                if let Some(name) = hit_name {
                    set_chrome_hover(name);
                }
                // For HTCAPTION, clear any button hover
                if hit == HTCAPTION {
                    clear_chrome_hover();
                }
            }

            // ── WM_NCLBUTTONDOWN / WM_NCLBUTTONUP ───────────────
            WM_NCLBUTTONDOWN | WM_NCLBUTTONUP => {
                let hit = wp as i32;
                if hit == HTMINBUTTON || hit == HTMAXBUTTON || hit == HTCLOSE {
                    let client_msg = if msg == WM_NCLBUTTONDOWN {
                        WM_LBUTTONDOWN
                    } else {
                        WM_LBUTTONUP
                    };
                    send_mouse_to(hwnd, client_msg, lp);
                    return 0;
                }
            }

            // ── WM_NCRBUTTONUP ───────────────────────────────────
            WM_NCRBUTTONUP => {
                let hit = wp as i32;
                if hit == HTCAPTION || hit == 3 /* HTSYSMENU */ {
                    open_system_menu(hwnd, get_x_lparam(lp), get_y_lparam(lp));
                    return 0;
                }
            }

            // ── WM_SIZE ──────────────────────────────────────────
            WM_SIZE => {
                let effective_wp = if wm_size_wparam >= 0 {
                    wm_size_wparam as WPARAM
                } else {
                    wp
                };
                return CallWindowProcW(default_wndproc, hwnd, msg, effective_wp, lp);
            }

            _ => {}
        }

        CallWindowProcW(default_wndproc, hwnd, msg, wp, lp)
    }

    // ── Snap layout overlay ──────────────────────────────────────
    //
    // A transparent child HWND whose region covers only the maximize
    // button. Returns HTMAXBUTTON from WM_NCHITTEST so Windows 11
    // shows the Snap Layouts flyout. All mouse events are forwarded
    // to the WebView child HWND so the HTML button still gets
    // hover/click styling.

    const TME_LEAVE: u32 = 0x00000002;
    const TME_NONCLIENT: u32 = 0x00000010;
    const WM_NCMOUSELEAVE: u32 = 0x02A2;

    /// TRACKMOUSEEVENT structure for TrackMouseEvent.
    #[repr(C)]
    struct TRACKMOUSEEVENT {
        cb_size: u32,
        dw_flags: u32,
        hwnd_track: HWND,
        dw_hover_time: u32,
    }

    extern "system" {
        fn TrackMouseEvent(lpEventTrack: *mut TRACKMOUSEEVENT) -> i32;
    }

    /// Post a JS snippet to the main event loop for evaluation on the
    /// **primary window's** webview. Custom chrome is only installed on
    /// the primary window, so hover/cursor JS must target its webview.
    ///
    /// MUST NOT use `get_any_webview()` — that could return a dialog's
    /// WebView2. Evaluating JS on a dialog's WebView2 from the main
    /// thread crashes (WebView2 is thread-affine).
    fn post_js(js: &str) {
        let wv_ptr = crate::app::get_primary_webview().unwrap_or(std::ptr::null_mut());
        if wv_ptr.is_null() { return; }
        if let Ok(guard) = crate::app::PROXY.lock() {
            if let Some(ref proxy) = *guard {
                let _ = proxy.0.send_event(
                    crate::app::UserEvent::EvalJs(wv_ptr, js.to_string()));
            }
        }
    }

    /// Overlay WndProc — triggers snap layouts and uses the shared
    /// JS hover system for visual feedback on the maximize button.
    unsafe extern "system" fn overlay_wndproc(
        hwnd: HWND, msg: u32, wp: WPARAM, lp: LPARAM,
    ) -> LRESULT {
        match msg {
            // Return HTMAXBUTTON so Windows shows snap layouts.
            WM_NCHITTEST => {
                return HTMAXBUTTON as LRESULT;
            }

            // Let the CSS `cursor` property on the HTML button drive
            // the native cursor. We read the cursor from the
            // `data-jux-snap-cursor` attribute (set by the hover JS)
            // and map it to a Win32 cursor. This makes `cursor: pointer`,
            // `cursor: default`, etc. in CSS work automatically.
            WM_SETCURSOR => {
                let cursor_id = SNAP_CURSOR.lock().map(|c| *c).unwrap_or(0);
                let cursor = LoadCursorW(0 as _, match cursor_id {
                    1 => IDC_HAND,
                    2 => IDC_CROSS,
                    3 => IDC_IBEAM,
                    4 => IDC_SIZEALL,
                    5 => IDC_NO,
                    6 => IDC_WAIT,
                    7 => IDC_APPSTARTING,
                    8 => IDC_HELP,
                    _ => IDC_ARROW,
                });
                SetCursor(cursor);
                return 1; // TRUE — we handled it
            }

            // Mouse over overlay → hover the maximize button via JS.
            // The JS also reads the CSS cursor and caches the ID.
            WM_NCMOUSEMOVE => {
                set_chrome_hover("maximize");
                // Request leave notification so we can clear hover.
                let mut tme = TRACKMOUSEEVENT {
                    cb_size: std::mem::size_of::<TRACKMOUSEEVENT>() as u32,
                    dw_flags: TME_LEAVE | TME_NONCLIENT,
                    hwnd_track: hwnd,
                    dw_hover_time: 0,
                };
                TrackMouseEvent(&mut tme);
                return 0;
            }

            // Forward clicks to WebView content HWND, return 0 to
            // prevent Windows from handling the HTMAXBUTTON natively.
            WM_NCLBUTTONDOWN => {
                let wv = STATE.lock().unwrap().webview_child;
                if wv != 0 as HWND {
                    send_mouse_to(wv, WM_LBUTTONDOWN, lp);
                }
                return 0;
            }

            WM_NCLBUTTONUP => {
                let wv = STATE.lock().unwrap().webview_child;
                if wv != 0 as HWND {
                    send_mouse_to(wv, WM_LBUTTONUP, lp);
                }
                return 0;
            }

            // Mouse left the overlay → clear hover.
            WM_NCMOUSELEAVE | 0x02A3 /* WM_MOUSELEAVE */ => {
                clear_chrome_hover();
                return 0;
            }

            _ => {}
        }
        DefWindowProcW(hwnd, msg, wp, lp)
    }

    /// Cached cursor ID for the snap overlay. Set from JS via IPC.
    /// 0=arrow(default), 1=pointer, 2=crosshair, 3=text, 4=move,
    /// 5=not-allowed, 6=wait, 7=progress, 8=help.
    static SNAP_CURSOR: Mutex<i32> = Mutex::new(0);

    /// Set the snap overlay cursor. Called from Java (via IPC from JS
    /// reading the CSS `cursor` property on the HTML button).
    #[no_mangle]
    pub unsafe extern "C" fn jux_chrome_set_snap_cursor(cursor_id: i32) {
        if let Ok(mut c) = SNAP_CURSOR.lock() {
            *c = cursor_id;
        }
    }

    /// Register the overlay window class (once).
    unsafe fn ensure_overlay_class_registered() {
        let mut s = STATE.lock().unwrap();
        if s.class_registered { return; }

        let class_name: Vec<u16> = "JuxSnapOverlay\0".encode_utf16().collect();
        let wc = WNDCLASSEXW {
            cbSize: std::mem::size_of::<WNDCLASSEXW>() as u32,
            style: 0,
            lpfnWndProc: Some(overlay_wndproc),
            cbClsExtra: 0,
            cbWndExtra: 0,
            hInstance: GetModuleHandleW(std::ptr::null()),
            hIcon: 0 as _,
            hCursor: 0 as _,
            hbrBackground: 0 as _,
            lpszMenuName: std::ptr::null(),
            lpszClassName: class_name.as_ptr(),
            hIconSm: 0 as _,
        };
        RegisterClassExW(&wc);
        s.class_registered = true;
    }

    /// Create the overlay child HWND with an empty region.
    unsafe fn create_overlay(parent: HWND) -> HWND {
        ensure_overlay_class_registered();

        let class_name: Vec<u16> = "JuxSnapOverlay\0".encode_utf16().collect();
        let mut rc: RECT = std::mem::zeroed();
        GetClientRect(parent, &mut rc);

        let overlay = CreateWindowExW(
            WS_EX_NOACTIVATE,
            class_name.as_ptr(),
            std::ptr::null(),
            WS_CHILD | WS_VISIBLE | WS_CLIPSIBLINGS,
            0, 0, rc.right, rc.bottom,
            parent,
            0 as _,
            GetModuleHandleW(std::ptr::null()),
            std::ptr::null(),
        );

        if overlay == 0 as HWND {

            return 0 as HWND;
        }

        // Start with empty region (invisible until max button rect is set)
        let rgn = CreateRectRgn(0, 0, 0, 0);
        SetWindowRgn(overlay, rgn, 1);

        SetWindowPos(overlay, HWND_TOP, 0, 0, 0, 0,
            SWP_NOACTIVATE | SWP_NOMOVE | SWP_NOSIZE);

        overlay
    }

    /// Recompute the overlay region from the stored max button rect.
    unsafe fn update_overlay_region() {
        let s = STATE.lock().unwrap();
        if s.overlay == 0 as HWND || !s.max_btn_valid { return; }

        let parent = s.parent;
        let overlay = s.overlay;
        let webview = s.webview_child;
        let btn = s.max_btn;
        drop(s);

        let dpi = GetDpiForWindow(parent);
        let dpi = if dpi == 0 { 96 } else { dpi } as i32;

        // DIP → physical pixels
        let x = mul_div(btn.left, dpi, 96);
        let y = mul_div(btn.top, dpi, 96);
        let r = mul_div(btn.right, dpi, 96);
        let b = mul_div(btn.bottom, dpi, 96);

        // Offset from WebView child to parent
        let mut offset = POINT { x: 0, y: 0 };
        if webview != 0 as HWND {
            MapWindowPoints(webview, parent, &mut offset, 1);
        }

        let rgn = CreateRectRgn(
            x + offset.x, y + offset.y,
            r + offset.x, b + offset.y,
        );
        SetWindowRgn(overlay, rgn, 1);

        // Resize overlay to match parent
        let mut rc: RECT = std::mem::zeroed();
        GetClientRect(parent, &mut rc);
        SetWindowPos(overlay, HWND_TOP, 0, 0, rc.right, rc.bottom,
            SWP_NOACTIVATE | SWP_NOMOVE);
    }

    // ── Public API ───────────────────────────────────────────────

    /// Set the fullscreen flag so WM_NCCALCSIZE and WM_NCHITTEST
    /// fall through to the default WndProc during fullscreen.
    pub fn set_fullscreen_flag(fullscreen: bool) {
        if let Ok(mut s) = STATE.lock() {
            s.fullscreen = fullscreen;
        }
    }

    /// Install custom chrome on the given window by subclassing its
    /// WndProc. Called from the main thread during `start()`.
    #[no_mangle]
    pub unsafe extern "C" fn jux_window_install_custom_chrome(
        win: *mut c_void,
        hit_test_callback: JuxHitTestCallback,
        ctx: *mut c_void,
    ) -> JuxResult {
        ffi_try!({
            if win.is_null() {
                return Err("null window handle".to_string());
            }
            let win = &*(win as *const JuxWindow);

            let hwnd = {
                use tao::platform::windows::WindowExtWindows;
                win.window.hwnd() as HWND
            };

            let old_wndproc = std::mem::transmute::<isize, WNDPROC>(
                SetWindowLongPtrW(hwnd, GWLP_WNDPROC,
                    chrome_wndproc as usize as isize)
            );

            {
                let mut s = STATE.lock().unwrap();
                s.parent = hwnd;
                s.default_wndproc = old_wndproc;
                s.hit_test_cb = Some(hit_test_callback);
                s.hit_test_ctx = ctx;
            }

            // Do NOT call SWP_FRAMECHANGED here — deferred to
            // jux_chrome_create_overlay after window is shown.
            Ok(())
        })
    }

    /// Walk the child window hierarchy to find the deepest (innermost)
    /// child HWND. WebView2 nests several HWNDs; the Chromium content
    /// surface is the deepest one and is the only one that responds to
    /// synthetic mouse messages for hover/click.
    unsafe fn find_deepest_child(parent: HWND) -> HWND {
        let mut current = parent;
        loop {
            let child = FindWindowExW(current, 0 as HWND,
                std::ptr::null(), std::ptr::null());
            if child == 0 as HWND {
                return current;
            }
            current = child;
        }
    }

    /// Activate chrome and create overlay. MUST run on main thread.
    unsafe fn do_activate_chrome() {
        let mut s = STATE.lock().unwrap();
        let parent = s.parent;
        if parent == 0 as HWND || s.activated {
            return;
        }
        s.activated = true;
        drop(s);

        // Trigger the frame change — fires WM_NCCALCSIZE to remove titlebar.
        SetWindowPos(parent, 0 as _, 0, 0, 0, 0,
            SWP_NOMOVE | SWP_NOSIZE | SWP_NOZORDER | SWP_NOACTIVATE | SWP_FRAMECHANGED);

        // Find the WebView2 top-level child HWND (before overlay exists)
        let wv_host = FindWindowExW(parent, 0 as HWND,
            std::ptr::null(), std::ptr::null());

        // Walk down to the deepest child — the Chromium content surface.
        // WebView2 nests: host → intermediate → Chrome_WidgetWin_0.
        // Only the deepest child responds to synthetic mouse messages.
        let wv_content = if wv_host != 0 as HWND {
            find_deepest_child(wv_host)
        } else {
            0 as HWND
        };

        // Create the snap layout overlay
        let overlay = create_overlay(parent);

        {
            let mut s = STATE.lock().unwrap();
            s.webview_child = wv_content;
            if overlay != 0 as HWND {
                s.overlay = overlay;
            }
        }

        // Inject a default CSS rule for the snap-hover attribute.
        // Apps can override with their own [data-jux-snap-hover] rule
        // or by setting --jux-snap-hover-bg.
        post_js(
            "(function(){\
               if(document.getElementById('__jux_snap_css'))return;\
               var s=document.createElement('style');\
               s.id='__jux_snap_css';\
               s.textContent='[data-jux-hit][data-jux-snap-hover]{background-color:var(--jux-snap-hover-bg,var(--winctrl-hover,rgba(55,65,81,0.6)))}';\
               document.head.appendChild(s)\
             })()"
        );

    }

    /// Trampoline for RunCallback user event.
    unsafe extern "C" fn activate_chrome_on_main(_ctx: *mut c_void) {
        do_activate_chrome();
    }

    /// Called after WebView2 is ready. Posts chrome activation to the
    /// main thread via the event loop proxy.
    #[no_mangle]
    pub unsafe extern "C" fn jux_chrome_create_overlay() {
        let guard = crate::app::PROXY.lock().unwrap();
        if let Some(ref proxy) = *guard {
            let _ = proxy.0.send_event(crate::app::UserEvent::RunCallback {
                callback: activate_chrome_on_main,
                ctx: std::ptr::null_mut(),
            });
        }
    }

    /// Update the maximize button rect (DIP coordinates).
    /// Called from Java when the button position is polled from DOM.
    #[no_mangle]
    pub unsafe extern "C" fn jux_chrome_update_max_btn(
        x: i32, y: i32, w: i32, h: i32,
    ) {
        {
            let mut s = STATE.lock().unwrap();
            s.max_btn = RECT { left: x, top: y, right: x + w, bottom: y + h };
            s.max_btn_valid = true;
        }
        // Post region update to main thread
        let guard = crate::app::PROXY.lock().unwrap();
        if let Some(ref proxy) = *guard {
            let _ = proxy.0.send_event(crate::app::UserEvent::RunCallback {
                callback: update_overlay_on_main,
                ctx: std::ptr::null_mut(),
            });
        }
    }

    /// Trampoline for overlay region update on main thread.
    unsafe extern "C" fn update_overlay_on_main(_ctx: *mut c_void) {
        update_overlay_region();
    }

    /// Set the hit-test callback.
    #[no_mangle]
    pub unsafe extern "C" fn jux_set_hit_test_callback(
        callback: JuxHitTestCallback,
        ctx: *mut c_void,
    ) {
        let mut s = STATE.lock().unwrap();
        s.hit_test_cb = Some(callback);
        s.hit_test_ctx = ctx;
    }

    /// Request focus for the window.
    #[no_mangle]
    pub unsafe extern "C" fn jux_window_request_focus(win: *mut c_void) -> JuxResult {
        ffi_try!({
            if win.is_null() {
                return Err("null".to_string());
            }
            let win = &*(win as *const JuxWindow);
            win.window.set_focus();
            Ok(())
        })
    }
}

#[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
pub(crate) mod gtk_chrome {
    //! Custom chrome for GTK (Linux/BSD).
    //!
    //! There is no WM_NCHITTEST equivalent on GTK, and the WebKitGTK widget
    //! consumes all pointer events before they reach the toplevel window.
    //! Instead, `button-press-event` / `motion-notify-event` handlers are
    //! connected on the webview widget itself. User handlers run before
    //! WebKit's class handler, so they can claim presses on:
    //! - **resize edges** of undecorated, resizable windows (tao's own edge
    //!   handling lives on the toplevel and never sees these events), and
    //! - **caption** regions reported by the Java hit-test callback, which
    //!   start a window move (double-click toggles maximize, right-click
    //!   opens the window-manager menu).
    //!
    //! All other events, including those on HTML min/max/close buttons,
    //! propagate to the page unchanged.

    use std::cell::Cell;
    use std::collections::HashMap;
    use std::ffi::c_void;
    use std::rc::Rc;
    use std::sync::Mutex;

    use gtk::gdk;
    use gtk::glib::Propagation;
    use gtk::prelude::*;
    use once_cell::sync::Lazy;
    use tao::window::WindowId;

    use crate::window::JuxWindow;
    use crate::{ffi_try, JuxHitTestCallback, JuxResult};

    const HTCAPTION: i32 = 2;
    /// Resize border width in logical pixels (matches tao's default).
    const RESIZE_BORDER: f64 = 5.0;

    #[derive(Clone, Copy)]
    struct HitTest {
        cb: JuxHitTestCallback,
        ctx: *mut c_void,
    }

    // The ctx pointer is opaque and only handed back to the callback.
    unsafe impl Send for HitTest {}

    static HIT_TESTS: Lazy<Mutex<HashMap<WindowId, HitTest>>> =
        Lazy::new(|| Mutex::new(HashMap::new()));

    /// Fallback callback set via `jux_set_hit_test_callback`.
    static GLOBAL_HIT_TEST: Mutex<Option<HitTest>> = Mutex::new(None);

    fn hit_test_for(id: WindowId) -> Option<HitTest> {
        HIT_TESTS
            .lock()
            .ok()
            .and_then(|m| m.get(&id).copied())
            .or_else(|| GLOBAL_HIT_TEST.lock().ok().and_then(|g| *g))
    }

    /// Returns the GDK edge under (x, y) in toplevel coordinates, if the
    /// window can currently be resized from its edges.
    fn resize_edge(win: &gtk::Window, x: f64, y: f64) -> Option<gdk::WindowEdge> {
        if win.is_decorated() || !win.is_resizable() || win.is_maximized() {
            return None;
        }
        if let Some(gdk_win) = win.window() {
            if gdk_win.state().contains(gdk::WindowState::FULLSCREEN) {
                return None;
            }
        }
        let (w, h) = (win.allocated_width() as f64, win.allocated_height() as f64);
        let left = x < RESIZE_BORDER;
        let right = x >= w - RESIZE_BORDER;
        let top = y < RESIZE_BORDER;
        let bottom = y >= h - RESIZE_BORDER;
        match (left, right, top, bottom) {
            (true, _, true, _) => Some(gdk::WindowEdge::NorthWest),
            (_, true, true, _) => Some(gdk::WindowEdge::NorthEast),
            (true, _, _, true) => Some(gdk::WindowEdge::SouthWest),
            (_, true, _, true) => Some(gdk::WindowEdge::SouthEast),
            (true, ..) => Some(gdk::WindowEdge::West),
            (_, true, ..) => Some(gdk::WindowEdge::East),
            (_, _, true, _) => Some(gdk::WindowEdge::North),
            (_, _, _, true) => Some(gdk::WindowEdge::South),
            _ => None,
        }
    }

    fn edge_cursor_name(edge: gdk::WindowEdge) -> &'static str {
        match edge {
            gdk::WindowEdge::NorthWest => "nw-resize",
            gdk::WindowEdge::NorthEast => "ne-resize",
            gdk::WindowEdge::SouthWest => "sw-resize",
            gdk::WindowEdge::SouthEast => "se-resize",
            gdk::WindowEdge::West => "w-resize",
            gdk::WindowEdge::East => "e-resize",
            gdk::WindowEdge::North => "n-resize",
            _ => "s-resize",
        }
    }

    /// Translate webview-relative coordinates to toplevel coordinates.
    fn to_toplevel(widget: &gtk::Widget, win: &gtk::Window, x: f64, y: f64) -> (f64, f64) {
        widget
            .translate_coordinates(win, x as i32, y as i32)
            .map(|(tx, ty)| (tx as f64, ty as f64))
            .unwrap_or((x, y))
    }

    /// Connect the chrome event handlers to a freshly built webview.
    /// Must be called on the GTK thread.
    pub(crate) fn attach(webview: &wry::WebView, window: &tao::window::Window) {
        use tao::platform::unix::WindowExtUnix;
        use wry::WebViewExtUnix;

        let widget: gtk::Widget = webview.webview().upcast();
        let toplevel: gtk::Window = window.gtk_window().clone().upcast();
        let window_id = window.id();

        // Track whether we overrode WebKit's cursor so it can be restored.
        let cursor_overridden = Rc::new(Cell::new(false));

        {
            let toplevel = toplevel.clone();
            let cursor_overridden = Rc::clone(&cursor_overridden);
            widget.connect_motion_notify_event(move |widget, event| {
                let (x, y) = event.position();
                let (tx, ty) = to_toplevel(widget, &toplevel, x, y);
                match resize_edge(&toplevel, tx, ty) {
                    Some(edge) => {
                        if let Some(gdk_win) = widget.window() {
                            let cursor = gdk::Cursor::from_name(
                                &widget.display(), edge_cursor_name(edge));
                            gdk_win.set_cursor(cursor.as_ref());
                        }
                        cursor_overridden.set(true);
                        // Stop so WebKit doesn't immediately reset the cursor.
                        Propagation::Stop
                    }
                    None => {
                        if cursor_overridden.replace(false) {
                            if let Some(gdk_win) = widget.window() {
                                gdk_win.set_cursor(None);
                            }
                        }
                        Propagation::Proceed
                    }
                }
            });
        }

        widget.connect_button_press_event(move |widget, event| {
            let (x, y) = event.position();
            let (root_x, root_y) = event.root();
            let button = event.button();

            // Resize edges take priority over everything else.
            if button == 1 && event.event_type() == gdk::EventType::ButtonPress {
                let (tx, ty) = to_toplevel(widget, &toplevel, x, y);
                if let Some(edge) = resize_edge(&toplevel, tx, ty) {
                    toplevel.begin_resize_drag(
                        edge, button as i32, root_x as i32, root_y as i32, event.time());
                    return Propagation::Stop;
                }
            }

            let Some(ht) = hit_test_for(window_id) else {
                return Propagation::Proceed;
            };
            // Webview coordinates are logical and match DOM client coords.
            let hit = unsafe { (ht.cb)(x as i32, y as i32, false, ht.ctx) };
            if hit != HTCAPTION {
                return Propagation::Proceed;
            }

            match (button, event.event_type()) {
                (1, gdk::EventType::DoubleButtonPress) => {
                    if toplevel.is_maximized() {
                        toplevel.unmaximize();
                    } else {
                        toplevel.maximize();
                    }
                }
                (1, gdk::EventType::ButtonPress) => {
                    toplevel.begin_move_drag(
                        button as i32, root_x as i32, root_y as i32, event.time());
                }
                (3, gdk::EventType::ButtonPress) => {
                    if let Some(gdk_win) = toplevel.window() {
                        let mut ev: gdk::Event = (**event).clone();
                        gdk_win.show_window_menu(&mut ev);
                    }
                }
                _ => {}
            }
            Propagation::Stop
        });
    }

    /// Install custom chrome: remove native decorations and register the
    /// Java hit-test callback for this window.
    #[no_mangle]
    pub unsafe extern "C" fn jux_window_install_custom_chrome(
        win: *mut c_void,
        hit_test_callback: JuxHitTestCallback,
        ctx: *mut c_void,
    ) -> JuxResult {
        ffi_try!({
            if win.is_null() {
                return Err("null window handle".to_string());
            }
            let win = &*(win as *const JuxWindow);
            // tao forwards this to the GTK thread, so it is safe from any thread.
            win.window.set_decorations(false);
            HIT_TESTS
                .lock()
                .map_err(|_| "hit-test registry poisoned".to_string())?
                .insert(win.window.id(), HitTest { cb: hit_test_callback, ctx });
            Ok(())
        })
    }

    /// Forget the hit-test callback for a window (called on window destroy).
    pub(crate) fn remove(id: WindowId) {
        if let Ok(mut m) = HIT_TESTS.lock() {
            m.remove(&id);
        }
    }

    // Snap layouts are a Windows 11 feature — nothing to do on GTK.
    #[no_mangle]
    pub unsafe extern "C" fn jux_chrome_create_overlay() {}

    #[no_mangle]
    pub unsafe extern "C" fn jux_chrome_update_max_btn(_x: i32, _y: i32, _w: i32, _h: i32) {}

    #[no_mangle]
    pub unsafe extern "C" fn jux_chrome_set_snap_cursor(_cursor_id: i32) {}

    #[no_mangle]
    pub unsafe extern "C" fn jux_set_hit_test_callback(
        callback: JuxHitTestCallback,
        ctx: *mut c_void,
    ) {
        if let Ok(mut g) = GLOBAL_HIT_TEST.lock() {
            *g = Some(HitTest { cb: callback, ctx });
        }
    }

    #[no_mangle]
    pub unsafe extern "C" fn jux_window_request_focus(win: *mut c_void) -> JuxResult {
        ffi_try!({
            if win.is_null() {
                return Err("null window".to_string());
            }
            let win = &*(win as *const JuxWindow);
            win.window.set_focus();
            Ok(())
        })
    }
}

#[cfg(not(any(
    target_os = "windows",
    target_os = "linux",
    target_os = "freebsd",
    target_os = "openbsd"
)))]
mod fallback {
    use std::ffi::c_void;
    use crate::{JuxHitTestCallback, JuxResult};

    #[no_mangle]
    pub unsafe extern "C" fn jux_window_install_custom_chrome(
        _win: *mut c_void, _cb: JuxHitTestCallback, _ctx: *mut c_void,
    ) -> JuxResult { JuxResult::ok() }

    #[no_mangle]
    pub unsafe extern "C" fn jux_chrome_create_overlay() {}

    #[no_mangle]
    pub unsafe extern "C" fn jux_chrome_update_max_btn(_x: i32, _y: i32, _w: i32, _h: i32) {}

    #[no_mangle]
    pub unsafe extern "C" fn jux_set_hit_test_callback(
        _cb: JuxHitTestCallback, _ctx: *mut c_void) {}

    #[no_mangle]
    pub unsafe extern "C" fn jux_chrome_set_snap_cursor(_cursor_id: i32) {}

    #[no_mangle]
    pub unsafe extern "C" fn jux_window_request_focus(win: *mut c_void) -> JuxResult {
        crate::ffi_try!({
            if win.is_null() {
                return Err("null window".to_string());
            }
            let win = &*(win as *const crate::window::JuxWindow);
            win.window.set_focus();
            Ok(())
        })
    }
}

/// Set the fullscreen flag (delegates to the platform module).
pub fn set_fullscreen_flag(fullscreen: bool) {
    #[cfg(target_os = "windows")]
    win32::set_fullscreen_flag(fullscreen);
    #[cfg(not(target_os = "windows"))]
    { let _ = fullscreen; }
}
