// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Desktop automation (Robot) module.
//!
//! Provides cross-platform mouse control, keyboard simulation, screen capture,
//! pixel color sampling, and display enumeration. All functions are exposed as
//! `extern "C"` with `#[no_mangle]` for consumption by the Java Panama FFI layer.
//!
//! # Thread Safety
//!
//! The underlying `enigo::Enigo` instance is **not** `Send`/`Sync`. A process-wide
//! `Mutex<Option<Enigo>>` is lazily initialized on first use, and every FFI call
//! acquires the lock for the duration of the operation.

pub mod hotkey;
pub mod keyboard;
pub mod mouse;
pub mod screen;

use enigo::{Enigo, Settings};
use std::sync::Mutex;

/// Process-wide lazy-initialized `Enigo` instance behind a mutex.
/// `Enigo` is not `Send`/`Sync`, so we wrap it to allow safe access
/// from any thread that the Java side may call from.
static ENIGO: once_cell::sync::Lazy<Mutex<Enigo>> = once_cell::sync::Lazy::new(|| {
    let settings = Settings::default();
    let enigo = Enigo::new(&settings).expect("failed to initialize enigo");
    Mutex::new(enigo)
});

/// Acquires the global `Enigo` mutex and runs the given closure.
/// Returns `Err(String)` if the mutex is poisoned.
fn with_enigo<F, R>(f: F) -> Result<R, String>
where
    F: FnOnce(&mut Enigo) -> Result<R, String>,
{
    let mut guard = ENIGO
        .lock()
        .map_err(|e| format!("enigo mutex poisoned: {e}"))?;
    f(&mut guard)
}
