// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Native file and message dialog wrappers.
//!
//! Uses the `rfd` crate for cross-platform file dialogs and message boxes.
//! Filter strings use the format `"Description|ext1,ext2;Description2|ext3"`.

use std::ffi::{c_char, c_void, CStr, CString};

use crate::window::JuxWindow;

/// Open a native file-open dialog.
///
/// - `owner`: optional owner window handle (may be null). When non-null, the dialog
///   is shown as a modal child of this window on platforms that support it.
/// - `title`: dialog title (UTF-8 C string, may be null for default).
/// - `default_path`: initial directory or file path (may be null).
/// - `filters`: filter string in the format `"Images|png,jpg;All|*"` (may be null).
///
/// Returns a heap-allocated path string on success, or null if the user cancelled.
/// The caller must free the result with `jux_free_string`.
#[no_mangle]
pub unsafe extern "C" fn jux_dialog_open_file(
    owner: *mut c_void,
    title: *const c_char,
    default_path: *const c_char,
    filters: *const c_char,
) -> *mut c_char {
    let result = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
        let mut dialog = rfd::FileDialog::new();

        // Set parent window — dialog inherits the owner's icon and is modal
        if !owner.is_null() {
            let win = &*(owner as *const JuxWindow);
            dialog = dialog.set_parent(&win.window);
        }

        if !title.is_null() {
            if let Ok(s) = CStr::from_ptr(title).to_str() {
                dialog = dialog.set_title(s);
            }
        }

        if !default_path.is_null() {
            if let Ok(s) = CStr::from_ptr(default_path).to_str() {
                let path = std::path::Path::new(s);
                if path.is_dir() {
                    dialog = dialog.set_directory(path);
                } else {
                    if let Some(parent) = path.parent() {
                        dialog = dialog.set_directory(parent);
                    }
                    if let Some(name) = path.file_name().and_then(|n| n.to_str()) {
                        dialog = dialog.set_file_name(name);
                    }
                }
            }
        }

        if !filters.is_null() {
            if let Ok(s) = CStr::from_ptr(filters).to_str() {
                dialog = apply_filters(dialog, s);
            }
        }

        dialog.pick_file()
    }));

    match result {
        Ok(Some(path)) => {
            let path_str = path.to_string_lossy().to_string();
            CString::new(path_str)
                .map(|cs| cs.into_raw())
                .unwrap_or(std::ptr::null_mut())
        }
        _ => std::ptr::null_mut(),
    }
}

/// Open a native file-save dialog.
///
/// - `title`: dialog title (UTF-8 C string, may be null for default).
/// - `default_path`: initial directory or file path (may be null).
/// - `filters`: filter string in the format `"Images|png,jpg;All|*"` (may be null).
///
/// Returns a heap-allocated path string on success, or null if the user cancelled.
/// The caller must free the result with `jux_free_string`.
#[no_mangle]
pub unsafe extern "C" fn jux_dialog_save_file(
    owner: *mut c_void,
    title: *const c_char,
    default_path: *const c_char,
    filters: *const c_char,
) -> *mut c_char {
    let result = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
        let mut dialog = rfd::FileDialog::new();

        // Set parent window — dialog inherits the owner's icon and is modal
        if !owner.is_null() {
            let win = &*(owner as *const JuxWindow);
            dialog = dialog.set_parent(&win.window);
        }

        if !title.is_null() {
            if let Ok(s) = CStr::from_ptr(title).to_str() {
                dialog = dialog.set_title(s);
            }
        }

        if !default_path.is_null() {
            if let Ok(s) = CStr::from_ptr(default_path).to_str() {
                let path = std::path::Path::new(s);
                if path.is_dir() {
                    dialog = dialog.set_directory(path);
                } else {
                    if let Some(parent) = path.parent() {
                        dialog = dialog.set_directory(parent);
                    }
                    if let Some(name) = path.file_name().and_then(|n| n.to_str()) {
                        dialog = dialog.set_file_name(name);
                    }
                }
            }
        }

        if !filters.is_null() {
            if let Ok(s) = CStr::from_ptr(filters).to_str() {
                dialog = apply_filters(dialog, s);
            }
        }

        dialog.save_file()
    }));

    match result {
        Ok(Some(path)) => {
            let path_str = path.to_string_lossy().to_string();
            CString::new(path_str)
                .map(|cs| cs.into_raw())
                .unwrap_or(std::ptr::null_mut())
        }
        _ => std::ptr::null_mut(),
    }
}

/// Show a native message dialog.
///
/// - `title`: dialog title (UTF-8 C string, may be null).
/// - `body`: dialog body text (UTF-8 C string, may be null).
/// - `dialog_type`: 0 = info, 1 = warning, 2 = error, 3 = confirm (yes/no).
///
/// Returns: 0 = ok/yes, 1 = yes (same as 0 for confirm), 2 = no.
#[no_mangle]
pub unsafe extern "C" fn jux_dialog_message(
    owner: *mut c_void,
    title: *const c_char,
    body: *const c_char,
    dialog_type: u32,
) -> i32 {
    let result = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
        let title_str = if title.is_null() {
            ""
        } else {
            CStr::from_ptr(title).to_str().unwrap_or("")
        };

        let body_str = if body.is_null() {
            ""
        } else {
            CStr::from_ptr(body).to_str().unwrap_or("")
        };

        let level = match dialog_type {
            1 => rfd::MessageLevel::Warning,
            2 => rfd::MessageLevel::Error,
            _ => rfd::MessageLevel::Info,
        };

        if dialog_type == 3 {
            // Confirmation dialog with Yes/No buttons
            let mut dlg = rfd::MessageDialog::new()
                .set_title(title_str)
                .set_description(body_str)
                .set_level(level)
                .set_buttons(rfd::MessageButtons::YesNo);
            if !owner.is_null() {
                let win = &*(owner as *const JuxWindow);
                dlg = dlg.set_parent(&win.window);
            }
            let result = dlg.show();
            match result {
                rfd::MessageDialogResult::Yes | rfd::MessageDialogResult::Ok => 0i32,
                rfd::MessageDialogResult::No => 2i32,
                _ => 2i32,
            }
        } else {
            // Info/warning/error with OK button
            let mut dlg = rfd::MessageDialog::new()
                .set_title(title_str)
                .set_description(body_str)
                .set_level(level)
                .set_buttons(rfd::MessageButtons::Ok);
            if !owner.is_null() {
                let win = &*(owner as *const JuxWindow);
                dlg = dlg.set_parent(&win.window);
            }
            dlg.show();
            0i32
        }
    }));

    result.unwrap_or(0)
}

/// Parse a filter string like `"Images|png,jpg;Documents|pdf,doc"` and apply
/// each group to the file dialog.
fn apply_filters(mut dialog: rfd::FileDialog, filters: &str) -> rfd::FileDialog {
    for group in filters.split(';') {
        let group = group.trim();
        if group.is_empty() {
            continue;
        }
        if let Some((desc, exts)) = group.split_once('|') {
            let ext_list: Vec<&str> = exts.split(',').map(|e| e.trim()).collect();
            dialog = dialog.add_filter(desc.trim(), &ext_list);
        }
    }
    dialog
}
