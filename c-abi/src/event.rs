// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Event system — emit, listen, unlisten.
//!
//! Provides a simple pub/sub event bus that works across the FFI boundary.
//! Events are identified by name strings and carry JSON payloads.
//! Listeners are registered with a callback and context pointer and
//! receive an opaque listener ID for later removal.

use std::collections::HashMap;
use std::ffi::{c_char, c_void, CStr, CString};
use std::sync::atomic::{AtomicI64, Ordering};
use std::sync::Mutex;

use crate::{ffi_try, JuxResult};

/// Callback type for event listeners.
type EventCallbackFn =
    unsafe extern "C" fn(event_name: *const c_char, payload: *const c_char, ctx: *mut c_void);

/// A registered event listener.
struct Listener {
    #[allow(dead_code)]
    id: i64,
    event_name: String,
    callback: EventCallbackFn,
    ctx: *mut c_void,
}

unsafe impl Send for Listener {}
unsafe impl Sync for Listener {}

/// Global listener registry.
static LISTENERS: Mutex<Option<HashMap<i64, Listener>>> = Mutex::new(None);

/// Monotonically increasing listener ID.
static NEXT_LISTENER_ID: AtomicI64 = AtomicI64::new(1);

/// Emit an event with a JSON payload to all registered listeners.
/// The event is dispatched synchronously to all matching listeners.
/// Also evaluates `__jux.emit(event, payload)` in the webview for JS listeners.
#[no_mangle]
pub unsafe extern "C" fn jux_event_emit(
    _proxy: *mut c_void,
    event_name: *const c_char,
    payload: *const c_char,
) -> JuxResult {
    ffi_try!({
        if event_name.is_null() {
            return Err("null event_name".to_string());
        }
        let name = CStr::from_ptr(event_name)
            .to_str()
            .map_err(|e| format!("{e}"))?
            .to_string();

        let payload_str = if payload.is_null() {
            "null".to_string()
        } else {
            CStr::from_ptr(payload)
                .to_str()
                .map_err(|e| format!("{e}"))?
                .to_string()
        };

        // Dispatch to native listeners
        {
            let guard = LISTENERS.lock().unwrap();
            if let Some(ref map) = *guard {
                let c_name =
                    CString::new(name.as_str()).map_err(|e| format!("{e}"))?;
                let c_payload =
                    CString::new(payload_str.as_str()).map_err(|e| format!("{e}"))?;
                for listener in map.values() {
                    if listener.event_name == name {
                        (listener.callback)(
                            c_name.as_ptr(),
                            c_payload.as_ptr(),
                            listener.ctx,
                        );
                    }
                }
            }
        }

        // Also dispatch to JS listeners via webview
        let escaped_name = name.replace('\\', "\\\\").replace('\'', "\\'");
        let escaped_payload = payload_str
            .replace('\\', "\\\\")
            .replace('\'', "\\'")
            .replace('\n', "\\n")
            .replace('\r', "\\r");
        let script = format!(
            "if(window.__jux){{try{{window.__jux.emit('{escaped_name}','{escaped_payload}')}}catch(e){{}}}}"
        );

        if let Some(wv_ptr) = crate::app::get_any_webview() {
            let wv = &*(wv_ptr as *const crate::webview::JuxWebView);
            let _ = wv.webview.evaluate_script(&script);
        }

        Ok(())
    })
}

/// Register an event listener. Returns a listener ID that can be passed
/// to `jux_event_unlisten` to remove the listener.
/// Returns 0 on error (null event_name or null callback).
#[no_mangle]
pub unsafe extern "C" fn jux_event_listen(
    _proxy: *mut c_void,
    event_name: *const c_char,
    cb: EventCallbackFn,
    ctx: *mut c_void,
) -> i64 {
    if event_name.is_null() {
        return 0;
    }
    let name = match CStr::from_ptr(event_name).to_str() {
        Ok(s) => s.to_string(),
        Err(_) => return 0,
    };

    let id = NEXT_LISTENER_ID.fetch_add(1, Ordering::Relaxed);

    let listener = Listener {
        id,
        event_name: name,
        callback: cb,
        ctx,
    };

    let mut guard = LISTENERS.lock().unwrap();
    let map = guard.get_or_insert_with(HashMap::new);
    map.insert(id, listener);

    id
}

/// Remove a previously registered event listener by its ID.
#[no_mangle]
pub unsafe extern "C" fn jux_event_unlisten(listener_id: i64) -> JuxResult {
    ffi_try!({
        let mut guard = LISTENERS.lock().unwrap();
        if let Some(ref mut map) = *guard {
            if map.remove(&listener_id).is_none() {
                return Err(format!("no listener with id {listener_id}"));
            }
        } else {
            return Err("no listeners registered".to_string());
        }
        Ok(())
    })
}
