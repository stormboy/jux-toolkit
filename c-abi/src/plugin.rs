// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Plugin registry.
//!
//! A simple named-plugin registry backed by a `HashSet<String>`. Plugins are
//! identified by name and can be registered, unregistered, and queried.

use std::collections::HashSet;
use std::ffi::{c_char, c_void, CStr};
use std::sync::Mutex;

use crate::{ffi_try, JuxResult};

/// Global plugin registry.
static PLUGINS: Mutex<Option<HashSet<String>>> = Mutex::new(None);

/// Register a named plugin with the application.
///
/// - `_app`: application handle (reserved for future per-app registries).
/// - `name`: plugin name (UTF-8 C string).
///
/// Returns success if the plugin was registered. Returns an error if the
/// name is null or the plugin is already registered.
#[no_mangle]
pub unsafe extern "C" fn jux_plugin_register(
    _app: *mut c_void,
    name: *const c_char,
) -> JuxResult {
    ffi_try!({
        if name.is_null() {
            return Err("null plugin name".to_string());
        }
        let name_str = CStr::from_ptr(name)
            .to_str()
            .map_err(|e| format!("invalid plugin name: {e}"))?
            .to_string();

        let mut guard = PLUGINS.lock().unwrap();
        let set = guard.get_or_insert_with(HashSet::new);
        if !set.insert(name_str.clone()) {
            return Err(format!("plugin already registered: {name_str}"));
        }
        Ok(())
    })
}

/// Unregister a named plugin from the application.
///
/// - `_app`: application handle (reserved for future per-app registries).
/// - `name`: plugin name (UTF-8 C string).
///
/// Returns success if the plugin was found and removed. Returns an error
/// if the name is null or the plugin was not registered.
#[no_mangle]
pub unsafe extern "C" fn jux_plugin_unregister(
    _app: *mut c_void,
    name: *const c_char,
) -> JuxResult {
    ffi_try!({
        if name.is_null() {
            return Err("null plugin name".to_string());
        }
        let name_str = CStr::from_ptr(name)
            .to_str()
            .map_err(|e| format!("invalid plugin name: {e}"))?;

        let mut guard = PLUGINS.lock().unwrap();
        if let Some(ref mut set) = *guard {
            if !set.remove(name_str) {
                return Err(format!("plugin not registered: {name_str}"));
            }
        } else {
            return Err(format!("plugin not registered: {name_str}"));
        }
        Ok(())
    })
}

/// Check whether a named plugin is currently registered.
///
/// - `_app`: application handle (reserved for future per-app registries).
/// - `name`: plugin name (UTF-8 C string).
///
/// Returns `true` if the plugin is registered, `false` otherwise (including
/// if `name` is null).
#[no_mangle]
pub unsafe extern "C" fn jux_plugin_is_registered(
    _app: *mut c_void,
    name: *const c_char,
) -> bool {
    if name.is_null() {
        return false;
    }
    let name_str = match CStr::from_ptr(name).to_str() {
        Ok(s) => s,
        Err(_) => return false,
    };

    let guard = PLUGINS.lock().unwrap();
    guard
        .as_ref()
        .map(|set| set.contains(name_str))
        .unwrap_or(false)
}
