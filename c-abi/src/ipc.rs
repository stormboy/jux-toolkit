// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! IPC response tracking and dispatch.
//!
//! When JavaScript calls `__jux.invoke()`, the webview's IPC handler fires and
//! registers the request_id in a global map. The host (Java) processes the command
//! and then calls `jux_ipc_respond` or `jux_ipc_respond_error`, which looks up
//! the webview and evaluates `__jux_resolve(id, ok/err, data)` to settle the Promise.

use std::collections::HashMap;
use std::ffi::{c_char, c_void, CStr};
use std::sync::Mutex;

use crate::{ffi_try, JuxResult};

// ── Pending request tracking ────────────────────────────────────

/// Wrapper around the pending requests map to satisfy Send + Sync.
/// Safety: webview pointers are managed by the caller and valid for
/// the lifetime of the webview.
struct PendingMap(HashMap<i64, *mut c_void>);
unsafe impl Send for PendingMap {}
unsafe impl Sync for PendingMap {}

/// Map of pending request IDs to their originating webview pointer.
/// We track which requests are in-flight and which webview they came
/// from so responses are routed to the correct webview.
static PENDING_REQUESTS: Mutex<Option<PendingMap>> = Mutex::new(None);

/// Register a pending IPC request with the originating webview pointer.
/// Called from the webview IPC handler.
pub(crate) fn register_pending_request(request_id: i64, wv_ptr: *mut c_void) {
    let mut guard = PENDING_REQUESTS.lock().unwrap();
    let map = guard.get_or_insert_with(|| PendingMap(HashMap::new()));
    map.0.insert(request_id, wv_ptr);
}

/// Remove a pending request and return the webview pointer, if present.
fn take_pending_request(request_id: i64) -> Option<*mut c_void> {
    let mut guard = PENDING_REQUESTS.lock().unwrap();
    if let Some(map) = guard.as_mut() {
        map.0.remove(&request_id)
    } else {
        None
    }
}

/// Remove all pending IPC requests that belong to a specific webview.
/// Called before the webview is freed (e.g., on `CloseWindow` for secondary
/// windows) so that in-flight IPC responses safely become no-ops instead of
/// dereferencing a freed pointer.
pub(crate) fn clear_pending_for_webview(wv_ptr: *mut c_void) {
    let mut guard = PENDING_REQUESTS.lock().unwrap();
    if let Some(map) = guard.as_mut() {
        map.0.retain(|_, ptr| *ptr != wv_ptr);
    }
}

// ── Response functions ──────────────────────────────────────────

/// Respond to an IPC command with a success JSON payload.
/// This evaluates `__jux_resolve(id, true, data)` in the originating webview.
/// The request_id must match a pending request from `__jux.invoke()`.
#[no_mangle]
pub unsafe extern "C" fn jux_ipc_respond(
    request_id: i64,
    json: *const c_char,
) -> JuxResult {
    ffi_try!({
        let wv_ptr = match take_pending_request(request_id) {
            Some(ptr) => ptr,
            None => return Ok(()), // already cleared (dialog dismissed) — silently skip
        };

        // If the webview was already freed (dialog closed), silently drop
        // the response instead of dereferencing a dangling pointer.
        if !crate::app::is_webview_alive(wv_ptr) {
            return Ok(());
        }

        let json_str = if json.is_null() {
            "null".to_string()
        } else {
            CStr::from_ptr(json)
                .to_str()
                .map_err(|e| format!("{e}"))?
                .to_string()
        };

        let script = format!("__jux_resolve({request_id}, true, {json_str})");
        eval_on_main_thread(wv_ptr, &script)?;
        Ok(())
    })
}

/// Respond to an IPC command with an error message.
/// This evaluates `__jux_resolve(id, false, error)` in the originating webview.
/// The request_id must match a pending request from `__jux.invoke()`.
#[no_mangle]
pub unsafe extern "C" fn jux_ipc_respond_error(
    request_id: i64,
    error: *const c_char,
) -> JuxResult {
    ffi_try!({
        let wv_ptr = match take_pending_request(request_id) {
            Some(ptr) => ptr,
            None => return Ok(()), // already cleared (dialog dismissed) — silently skip
        };

        // If the webview was already freed (dialog closed), silently drop
        // the response instead of dereferencing a dangling pointer.
        if !crate::app::is_webview_alive(wv_ptr) {
            return Ok(());
        }

        let error_str = if error.is_null() {
            "unknown error".to_string()
        } else {
            CStr::from_ptr(error)
                .to_str()
                .map_err(|e| format!("{e}"))?
                .to_string()
        };

        let json_escaped = serde_json::to_string(&error_str)
            .map_err(|e| format!("Failed to JSON-encode error: {e}"))?;

        let script = format!("__jux_resolve({request_id}, false, {json_escaped})");
        eval_on_main_thread(wv_ptr, &script)?;
        Ok(())
    })
}

/// Drop a response token — cleanup for cancelled requests.
/// Removes the request_id from the pending map without sending a response.
#[no_mangle]
pub unsafe extern "C" fn jux_response_token_drop(request_id: i64) {
    take_pending_request(request_id);
}

/// Clear all pending IPC requests for a specific webview.
/// Called from Java when a dialog is dismissed — the result is already
/// captured in Java, so the IPC response back to the webview is unnecessary.
/// This prevents any in-flight response from touching the webview after
/// it is freed.
#[no_mangle]
pub unsafe extern "C" fn jux_ipc_clear_pending(wv: *mut c_void) {
    if !wv.is_null() {
        clear_pending_for_webview(wv);
    }
}

// ── Internal helpers ────────────────────────────────────────────

/// Evaluate a JS script on the specific webview via the event loop proxy.
/// WebView2 requires evaluate_script to be called from the creating thread.
fn eval_on_main_thread(wv_ptr: *mut c_void, script: &str) -> Result<(), String> {
    use crate::app::UserEvent;

    // Route through the correct proxy — secondary windows have their own
    let proxy = unsafe { crate::app::resolve_proxy_for_webview(wv_ptr) }
        .ok_or_else(|| "no event loop proxy available for IPC response".to_string())?;
    proxy.send_event(UserEvent::EvalJs(wv_ptr, script.to_string()))
        .map_err(|_| "event loop closed".to_string())?;
    Ok(())
}
