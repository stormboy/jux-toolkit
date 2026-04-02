// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! System tray icon and tray menu.
//!
//! Creates a native system tray icon from PNG image bytes, with tooltip
//! and optional context menu support via the `tray-icon` crate.

use std::ffi::{c_char, c_void, CStr};
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::Mutex;

use tray_icon::{Icon as TrayIconImage, MouseButton, TrayIcon, TrayIconBuilder, TrayIconEvent};
use tray_icon::MouseButtonState;

use crate::menu::JuxMenu;
use crate::{ffi_try, JuxResult, JuxTrayClickFn};

/// Opaque system tray handle wrapping tray-icon's TrayIcon.
pub struct JuxTray {
    tray: TrayIcon,
}

/// Global tray click callback and context pointer.
struct TrayClickEntry {
    cb: JuxTrayClickFn,
    ctx: *mut c_void,
}
unsafe impl Send for TrayClickEntry {}
unsafe impl Sync for TrayClickEntry {}

static TRAY_CLICK_CB: Mutex<Option<TrayClickEntry>> = Mutex::new(None);

/// Whether the tray-icon `TrayIconEvent::set_event_handler` has been installed.
static TRAY_HANDLER_INSTALLED: AtomicBool = AtomicBool::new(false);

/// Convert a tray-icon MouseButton to our wire code: 0=left, 1=right, 2=middle.
fn mouse_button_code(button: &MouseButton) -> u32 {
    match button {
        MouseButton::Left => 0,
        MouseButton::Right => 1,
        MouseButton::Middle => 2,
    }
}

/// Fire a tray click event to the registered handler.
unsafe fn fire_tray_click(event_type: u32, button: u32) {
    let guard = TRAY_CLICK_CB.lock().unwrap();
    if let Some(ref entry) = *guard {
        (entry.cb)(event_type, button, entry.ctx);
    }
}

/// Registers the tray-icon global event handler (once). When any tray icon
/// is clicked, this handler fires the Java callback via `fire_tray_click`.
fn install_tray_event_handler() {
    if TRAY_HANDLER_INSTALLED
        .compare_exchange(false, true, Ordering::SeqCst, Ordering::SeqCst)
        .is_ok()
    {
        TrayIconEvent::set_event_handler(Some(move |event: TrayIconEvent| {
            match event {
                TrayIconEvent::Click { button, button_state, .. } => {
                    // Fire on button up (complete click), not down
                    if matches!(button_state, MouseButtonState::Up) {
                        unsafe { fire_tray_click(0, mouse_button_code(&button)); }
                    }
                }
                TrayIconEvent::DoubleClick { button, .. } => {
                    unsafe { fire_tray_click(1, mouse_button_code(&button)); }
                }
                _ => {}
            }
        }));
    }
}

/// Set the global click handler for tray icon interactions.
///
/// The callback receives:
/// - `event_type`: 0 = left click, 1 = double click.
/// - `ctx`: the opaque context pointer passed here.
#[no_mangle]
pub unsafe extern "C" fn jux_tray_set_click_handler(
    handler: JuxTrayClickFn,
    ctx: *mut c_void,
) -> JuxResult {
    ffi_try!({
        let mut guard = TRAY_CLICK_CB.lock().unwrap();
        *guard = Some(TrayClickEntry { cb: handler, ctx });
        drop(guard);

        // Install the tray-icon event handler once — this bridges
        // tray-icon's internal event system to our fire_tray_click callback.
        install_tray_event_handler();
        Ok(())
    })
}

/// Create a system tray icon from raw PNG bytes.
///
/// - `_app`: application handle (reserved for future use).
/// - `icon_data`: pointer to PNG image bytes.
/// - `icon_len`: length of the PNG data in bytes.
/// - `tooltip`: tooltip text shown on hover (UTF-8 C string, may be null).
/// - `out`: receives the opaque `JuxTray*` handle on success.
#[no_mangle]
pub unsafe extern "C" fn jux_tray_create(
    _app: *mut c_void,
    icon_data: *const u8,
    icon_len: usize,
    tooltip: *const c_char,
    out: *mut *mut c_void,
) -> JuxResult {
    ffi_try!({
        if out.is_null() {
            return Err("null out pointer".to_string());
        }
        if icon_data.is_null() || icon_len == 0 {
            return Err("null or empty icon data".to_string());
        }

        let bytes = std::slice::from_raw_parts(icon_data, icon_len);
        let img = image::load_from_memory(bytes)
            .map_err(|e| format!("Failed to decode tray icon: {e}"))?
            .into_rgba8();
        let (w, h) = img.dimensions();
        let rgba = img.into_raw();

        let icon = TrayIconImage::from_rgba(rgba, w, h)
            .map_err(|e| format!("Failed to create tray icon: {e}"))?;

        let mut builder = TrayIconBuilder::new()
            .with_icon(icon)
            .with_menu_on_left_click(false);

        if !tooltip.is_null() {
            if let Ok(s) = CStr::from_ptr(tooltip).to_str() {
                builder = builder.with_tooltip(s);
            }
        }

        let tray = builder
            .build()
            .map_err(|e| format!("Failed to build system tray: {e}"))?;

        let handle = JuxTray { tray };
        let raw = Box::into_raw(Box::new(handle));
        *out = raw as *mut c_void;
        Ok(())
    })
}

/// Destroy a system tray icon handle and remove it from the notification area.
#[no_mangle]
pub unsafe extern "C" fn jux_tray_destroy(ptr: *mut c_void) {
    if !ptr.is_null() {
        drop(Box::from_raw(ptr as *mut JuxTray));
    }
}

/// Update the tooltip text of the tray icon.
///
/// - `tray`: the tray handle.
/// - `tooltip`: new tooltip text (UTF-8 C string).
#[no_mangle]
pub unsafe extern "C" fn jux_tray_set_tooltip(
    tray: *mut c_void,
    tooltip: *const c_char,
) -> JuxResult {
    ffi_try!({
        if tray.is_null() || tooltip.is_null() {
            return Err("null argument".to_string());
        }
        let tray = &mut *(tray as *mut JuxTray);
        let text = CStr::from_ptr(tooltip)
            .to_str()
            .map_err(|e| format!("{e}"))?;
        tray.tray
            .set_tooltip(Some(text))
            .map_err(|e| format!("set tooltip error: {e}"))?;
        Ok(())
    })
}

/// Update the tray icon from raw PNG bytes.
///
/// - `tray`: the tray handle.
/// - `icon_data`: pointer to PNG image bytes.
/// - `icon_len`: length of the PNG data in bytes.
#[no_mangle]
pub unsafe extern "C" fn jux_tray_set_icon(
    tray: *mut c_void,
    icon_data: *const u8,
    icon_len: usize,
) -> JuxResult {
    ffi_try!({
        if tray.is_null() || icon_data.is_null() || icon_len == 0 {
            return Err("null argument".to_string());
        }
        let tray = &mut *(tray as *mut JuxTray);
        let bytes = std::slice::from_raw_parts(icon_data, icon_len);
        let img = image::load_from_memory(bytes)
            .map_err(|e| format!("Failed to decode icon: {e}"))?
            .into_rgba8();
        let (w, h) = img.dimensions();
        let rgba = img.into_raw();

        let icon = TrayIconImage::from_rgba(rgba, w, h)
            .map_err(|e| format!("Failed to create icon: {e}"))?;
        tray.tray
            .set_icon(Some(icon))
            .map_err(|e| format!("set icon error: {e}"))?;
        Ok(())
    })
}

/// Attach a context menu to the tray icon.
///
/// The menu is shown when the user right-clicks (or control-clicks on macOS)
/// the tray icon. The menu handle remains owned by the caller — do not destroy
/// it while it is attached to the tray.
///
/// - `tray`: the tray handle.
/// - `menu`: the menu handle from `jux_context_menu_build`.
#[no_mangle]
pub unsafe extern "C" fn jux_tray_set_menu(
    tray: *mut c_void,
    menu: *mut c_void,
) -> JuxResult {
    ffi_try!({
        if tray.is_null() || menu.is_null() {
            return Err("null argument".to_string());
        }
        let tray = &mut *(tray as *mut JuxTray);
        let jux_menu = &*(menu as *const JuxMenu);
        tray.tray
            .set_menu(Some(Box::new(jux_menu.menu.clone())));
        Ok(())
    })
}
