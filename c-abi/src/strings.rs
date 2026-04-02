// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! String memory management across the FFI boundary.
//!
//! C strings returned by this crate are heap-allocated via `CString::into_raw()`.
//! The caller must call `jux_free_string()` to reclaim them.

use std::ffi::{c_char, CString};

/// Free a C string that was allocated by this crate.
/// Safe to call with null — no-op in that case.
#[no_mangle]
pub unsafe extern "C" fn jux_free_string(ptr: *mut c_char) {
    if !ptr.is_null() {
        drop(CString::from_raw(ptr));
    }
}
