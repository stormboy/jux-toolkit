// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Menu and context menu system.
//!
//! Builds native context menus from C struct arrays using the `muda` crate.
//! Menu items support normal, separator, checkbox, and radio types.
//! A global event handler callback is dispatched when items are clicked.

use std::collections::HashMap;
use std::ffi::{c_char, c_void, CStr, CString};
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::Mutex;

use muda::{ContextMenu as MudaContextMenu, Icon as MudaIcon, Menu, MenuEvent, MenuItem, IconMenuItem, PredefinedMenuItem, CheckMenuItem};

use crate::{ffi_try, JuxMenuEventFn, JuxResult};

/// Decode PNG bytes to a muda Icon (RGBA).
/// Returns None if decoding fails or data is null/empty.
unsafe fn decode_icon(data: *const u8, len: usize) -> Option<MudaIcon> {
    if data.is_null() || len == 0 {
        return None;
    }
    let bytes = std::slice::from_raw_parts(data, len);
    let img = image::load_from_memory(bytes).ok()?.into_rgba8();
    let (w, h) = img.dimensions();
    let rgba = img.into_raw();
    MudaIcon::from_rgba(rgba, w, h).ok()
}

/// C-compatible menu item definition.
/// Passed as an array from the host to build a native context menu.
#[repr(C)]
pub struct JuxMenuItemDef {
    /// Unique item identifier (UTF-8 C string).
    pub id: *const c_char,
    /// Display label (UTF-8 C string). Ignored for separators.
    pub label: *const c_char,
    /// Item type: 0 = normal, 1 = separator, 2 = checkbox, 3 = radio.
    pub item_type: u32,
    /// Whether a checkbox/radio item is initially checked.
    pub checked: bool,
    /// Whether the item is enabled (clickable).
    pub enabled: bool,
    /// Pointer to PNG icon bytes, or null for no icon.
    pub icon_data: *const u8,
    /// Length of the icon data in bytes.
    pub icon_len: usize,
}

/// A menu item handle that can be a normal, icon, or check item.
enum MenuItemHandle {
    Normal(MenuItem),
    Icon(IconMenuItem),
    Check(CheckMenuItem),
}

/// Runtime state for a built context menu.
pub struct JuxMenu {
    pub(crate) menu: Menu,
    /// Map from caller string ID to the item handle for later mutation.
    items: HashMap<String, MenuItemHandle>,
}

/// Global menu event handler callback and context pointer.
struct MenuEventEntry {
    cb: JuxMenuEventFn,
    ctx: *mut c_void,
}
unsafe impl Send for MenuEventEntry {}
unsafe impl Sync for MenuEventEntry {}

static MENU_EVENT_CB: Mutex<Option<MenuEventEntry>> = Mutex::new(None);

/// Global map from muda's internal MenuId string to the caller-provided
/// user string ID. Populated when menus are built, queried when menu
/// events fire. This allows the muda event handler to translate opaque
/// muda IDs back to the application's item identifiers.
static GLOBAL_ID_MAP: Mutex<Option<HashMap<String, String>>> = Mutex::new(None);

/// Whether the muda `MenuEvent::set_event_handler` has been installed.
static MUDA_HANDLER_INSTALLED: AtomicBool = AtomicBool::new(false);

/// Registers the muda global event handler (once). When any muda menu
/// item is clicked, this handler translates the muda MenuId to the user
/// string ID and fires the Java callback via `fire_menu_event`.
fn install_muda_event_handler() {
    if MUDA_HANDLER_INSTALLED
        .compare_exchange(false, true, Ordering::SeqCst, Ordering::SeqCst)
        .is_ok()
    {
        MenuEvent::set_event_handler(Some(move |event: MenuEvent| {
            let muda_id = event.id.as_ref().to_string();
            let user_id = {
                let guard = GLOBAL_ID_MAP.lock().unwrap();
                guard
                    .as_ref()
                    .and_then(|map| map.get(&muda_id).cloned())
            };
            if let Some(user_id) = user_id {
                // checked=false for now — muda MenuEvent doesn't carry state
                unsafe {
                    fire_menu_event(&user_id, false);
                }
            }
        }));
    }
}

/// Fire a menu event to the registered handler.
pub(crate) unsafe fn fire_menu_event(item_id: &str, checked: bool) {
    let guard = MENU_EVENT_CB.lock().unwrap();
    if let Some(ref entry) = *guard {
        if let Ok(c_id) = CString::new(item_id) {
            // event_type 0 = click
            (entry.cb)(0, c_id.as_ptr(), checked, entry.ctx);
        }
    }
}

/// Build a context menu from an array of `JuxMenuItemDef` structs.
///
/// - `_app`: application handle (reserved for future use).
/// - `items`: pointer to a contiguous array of `JuxMenuItemDef`.
/// - `count`: number of items in the array.
/// - `out`: receives the opaque `JuxMenu*` handle on success.
#[no_mangle]
pub unsafe extern "C" fn jux_context_menu_build(
    _app: *mut c_void,
    items: *const JuxMenuItemDef,
    count: usize,
    out: *mut *mut c_void,
) -> JuxResult {
    ffi_try!({
        if out.is_null() {
            return Err("null out pointer".to_string());
        }
        if items.is_null() && count > 0 {
            return Err("null items pointer with non-zero count".to_string());
        }

        let menu = Menu::new();
        let mut item_handles = HashMap::new();

        let defs = if count > 0 {
            std::slice::from_raw_parts(items, count)
        } else {
            &[]
        };

        for def in defs {
            // Separators have no ID or label
            if def.item_type == 1 {
                let sep = PredefinedMenuItem::separator();
                menu.append(&sep).map_err(|e| format!("menu append error: {e}"))?;
                continue;
            }

            let id_str = if def.id.is_null() {
                String::new()
            } else {
                CStr::from_ptr(def.id)
                    .to_str()
                    .map_err(|e| format!("invalid id: {e}"))?
                    .to_string()
            };

            let label = if def.label.is_null() {
                ""
            } else {
                CStr::from_ptr(def.label)
                    .to_str()
                    .map_err(|e| format!("invalid label: {e}"))?
            };

            match def.item_type {
                2 | 3 => {
                    // Checkbox or radio (muda treats both as CheckMenuItem)
                    let item = CheckMenuItem::new(label, def.enabled, def.checked, None);
                    let menu_id = item.id().as_ref().to_string();
                    menu.append(&item).map_err(|e| format!("menu append error: {e}"))?;
                    // Register in the global map for event dispatch
                    let mut global = GLOBAL_ID_MAP.lock().unwrap();
                    global.get_or_insert_with(HashMap::new)
                        .insert(menu_id, id_str.clone());
                    item_handles.insert(id_str, MenuItemHandle::Check(item));
                }
                _ => {
                    // Normal or icon item (type 0 or default)
                    let icon = decode_icon(def.icon_data, def.icon_len);
                    if let Some(icon) = icon {
                        let item = IconMenuItem::new(label, def.enabled, Some(icon), None);
                        let menu_id = item.id().as_ref().to_string();
                        menu.append(&item).map_err(|e| format!("menu append error: {e}"))?;
                        let mut global = GLOBAL_ID_MAP.lock().unwrap();
                        global.get_or_insert_with(HashMap::new)
                            .insert(menu_id, id_str.clone());
                        item_handles.insert(id_str, MenuItemHandle::Icon(item));
                    } else {
                        let item = MenuItem::new(label, def.enabled, None);
                        let menu_id = item.id().as_ref().to_string();
                        menu.append(&item).map_err(|e| format!("menu append error: {e}"))?;
                        let mut global = GLOBAL_ID_MAP.lock().unwrap();
                        global.get_or_insert_with(HashMap::new)
                            .insert(menu_id, id_str.clone());
                        item_handles.insert(id_str, MenuItemHandle::Normal(item));
                    }
                }
            }
        }

        let handle = JuxMenu {
            menu,
            items: item_handles,
        };
        *out = Box::into_raw(Box::new(handle)) as *mut c_void;
        Ok(())
    })
}

/// Show a context menu at the given position on the specified window.
///
/// - `win`: the window handle.
/// - `menu`: the menu handle from `jux_context_menu_build`.
/// - `x`, `y`: logical pixel coordinates relative to the window (currently unused;
///   the OS places the menu at the cursor position).
#[no_mangle]
pub unsafe extern "C" fn jux_context_menu_popup(
    win: *mut c_void,
    menu: *mut c_void,
    _x: i32,
    _y: i32,
) -> JuxResult {
    ffi_try!({
        if win.is_null() || menu.is_null() {
            return Err("null argument".to_string());
        }
        let win = &*(win as *const crate::window::JuxWindow);
        let jux_menu = &*(menu as *const JuxMenu);

        #[cfg(target_os = "windows")]
        {
            use tao::platform::windows::WindowExtWindows;
            let hwnd = win.window.hwnd();
            jux_menu.menu.show_context_menu_for_hwnd(hwnd, None);
        }

        #[cfg(target_os = "linux")]
        {
            use tao::platform::unix::WindowExtUnix;
            if let Some(gtk_win) = win.window.gtk_window() {
                jux_menu
                    .menu
                    .show_context_menu_for_gtk_window(&gtk_win, None)
                    .map_err(|e| format!("popup menu error: {e}"))?;
            }
        }

        #[cfg(target_os = "macos")]
        {
            use tao::platform::macos::WindowExtMacOS;
            let ns_view = win.window.ns_view();
            jux_menu
                .menu
                .show_context_menu_for_nsview(ns_view as _, None)
                .map_err(|e| format!("popup menu error: {e}"))?;
        }

        Ok(())
    })
}

/// Destroy a menu handle and free all associated resources.
#[no_mangle]
pub unsafe extern "C" fn jux_menu_destroy(ptr: *mut c_void) {
    if !ptr.is_null() {
        drop(Box::from_raw(ptr as *mut JuxMenu));
    }
}

/// Set the global event handler for menu item clicks.
///
/// The callback receives:
/// - `event_type`: 0 = click.
/// - `item_id`: the string ID of the clicked item.
/// - `checked`: current checked state (for checkbox/radio items).
/// - `ctx`: the opaque context pointer passed here.
#[no_mangle]
pub unsafe extern "C" fn jux_menu_set_event_handler(
    _win: *mut c_void,
    handler: JuxMenuEventFn,
    ctx: *mut c_void,
) -> JuxResult {
    ffi_try!({
        let mut guard = MENU_EVENT_CB.lock().unwrap();
        *guard = Some(MenuEventEntry { cb: handler, ctx });
        drop(guard);

        // Install the muda event handler once — this bridges muda's
        // internal event system to our fire_menu_event callback.
        install_muda_event_handler();
        Ok(())
    })
}

/// Enable or disable a menu item by its string ID.
#[no_mangle]
pub unsafe extern "C" fn jux_menu_item_set_enabled(
    menu: *mut c_void,
    id: *const c_char,
    enabled: bool,
) -> JuxResult {
    ffi_try!({
        if menu.is_null() || id.is_null() {
            return Err("null argument".to_string());
        }
        let menu = &*(menu as *const JuxMenu);
        let id_str = CStr::from_ptr(id)
            .to_str()
            .map_err(|e| format!("{e}"))?;
        match menu.items.get(id_str) {
            Some(MenuItemHandle::Normal(item)) => item.set_enabled(enabled),
            Some(MenuItemHandle::Icon(item)) => item.set_enabled(enabled),
            Some(MenuItemHandle::Check(item)) => item.set_enabled(enabled),
            None => return Err(format!("menu item not found: {id_str}")),
        }
        Ok(())
    })
}

/// Set the checked state of a menu item by its string ID.
/// Only meaningful for checkbox (type 2) and radio (type 3) items.
#[no_mangle]
pub unsafe extern "C" fn jux_menu_item_set_checked(
    menu: *mut c_void,
    id: *const c_char,
    checked: bool,
) -> JuxResult {
    ffi_try!({
        if menu.is_null() || id.is_null() {
            return Err("null argument".to_string());
        }
        let menu = &*(menu as *const JuxMenu);
        let id_str = CStr::from_ptr(id)
            .to_str()
            .map_err(|e| format!("{e}"))?;
        match menu.items.get(id_str) {
            Some(MenuItemHandle::Check(item)) => item.set_checked(checked),
            Some(MenuItemHandle::Normal(_) | MenuItemHandle::Icon(_)) => {
                return Err(format!("item {id_str} is not a check item"));
            }
            None => return Err(format!("menu item not found: {id_str}")),
        }
        Ok(())
    })
}

/// Set the label text of a menu item by its string ID.
#[no_mangle]
pub unsafe extern "C" fn jux_menu_item_set_label(
    menu: *mut c_void,
    id: *const c_char,
    label: *const c_char,
) -> JuxResult {
    ffi_try!({
        if menu.is_null() || id.is_null() || label.is_null() {
            return Err("null argument".to_string());
        }
        let menu = &*(menu as *const JuxMenu);
        let id_str = CStr::from_ptr(id)
            .to_str()
            .map_err(|e| format!("{e}"))?;
        let label_str = CStr::from_ptr(label)
            .to_str()
            .map_err(|e| format!("{e}"))?;
        match menu.items.get(id_str) {
            Some(MenuItemHandle::Normal(item)) => item.set_text(label_str),
            Some(MenuItemHandle::Icon(item)) => item.set_text(label_str),
            Some(MenuItemHandle::Check(item)) => item.set_text(label_str),
            None => return Err(format!("menu item not found: {id_str}")),
        }
        Ok(())
    })
}
