// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Mouse control FFI functions.
//!
//! Provides cursor movement (instant and smooth), clicking, pressing/releasing,
//! scrolling, dragging, and position querying. All coordinates are in logical
//! (unscaled) screen pixels using the virtual desktop coordinate system.

use enigo::{Button, Coordinate, Direction, Mouse};

use crate::{ffi_try, JuxResult};
use super::with_enigo;

/// Maps a native button code to an `enigo::Button`.
/// Codes: 0 = Left, 1 = Right, 2 = Middle.
fn map_button(code: u32) -> Result<Button, String> {
    match code {
        0 => Ok(Button::Left),
        1 => Ok(Button::Right),
        2 => Ok(Button::Middle),
        _ => Err(format!("invalid mouse button code: {code}")),
    }
}

/// Moves the mouse cursor to the given absolute screen coordinates.
///
/// # Parameters
/// - `x`: horizontal position in logical pixels
/// - `y`: vertical position in logical pixels
#[no_mangle]
pub unsafe extern "C" fn jux_robot_mouse_move(x: i32, y: i32) -> JuxResult {
    ffi_try!({
        with_enigo(|e| {
            e.move_mouse(x, y, Coordinate::Abs)
                .map_err(|err| format!("mouse_move failed: {err}"))
        })
    })
}

/// Moves the mouse cursor smoothly (linearly interpolated) to the target
/// coordinates over the specified duration.
///
/// # Parameters
/// - `x`: target horizontal position in logical pixels
/// - `y`: target vertical position in logical pixels
/// - `duration_ms`: animation duration in milliseconds (0 = instant)
#[no_mangle]
pub unsafe extern "C" fn jux_robot_mouse_move_smooth(
    x: i32,
    y: i32,
    duration_ms: u32,
) -> JuxResult {
    ffi_try!({
        if duration_ms == 0 {
            return with_enigo(|e| {
                e.move_mouse(x, y, Coordinate::Abs)
                    .map_err(|err| format!("mouse_move_smooth failed: {err}"))
            });
        }

        // Get current position
        let (start_x, start_y) = with_enigo(|e| {
            e.location()
                .map_err(|err| format!("mouse_move_smooth: cannot get position: {err}"))
        })?;

        // Interpolate across steps (~60 fps or at least 1 step per ms)
        let steps = (duration_ms as u64).max(1).min(1000);
        let sleep_per_step =
            std::time::Duration::from_millis(duration_ms as u64) / steps as u32;

        for i in 1..=steps {
            let t = i as f64 / steps as f64;
            // Ease-in-out (smoothstep) for natural-feeling movement
            let t = t * t * (3.0 - 2.0 * t);
            let cx = start_x as f64 + (x as f64 - start_x as f64) * t;
            let cy = start_y as f64 + (y as f64 - start_y as f64) * t;

            with_enigo(|e| {
                e.move_mouse(cx as i32, cy as i32, Coordinate::Abs)
                    .map_err(|err| format!("mouse_move_smooth step failed: {err}"))
            })?;

            std::thread::sleep(sleep_per_step);
        }

        Ok(())
    })
}

/// Simulates a single mouse button click (press + release) at the current position.
///
/// # Parameters
/// - `button`: 0 = Left, 1 = Right, 2 = Middle
#[no_mangle]
pub unsafe extern "C" fn jux_robot_mouse_click(button: u32) -> JuxResult {
    ffi_try!({
        let btn = map_button(button)?;
        with_enigo(|e| {
            e.button(btn, Direction::Click)
                .map_err(|err| format!("mouse_click failed: {err}"))
        })
    })
}

/// Simulates a double-click at the current position.
///
/// # Parameters
/// - `button`: 0 = Left, 1 = Right, 2 = Middle
#[no_mangle]
pub unsafe extern "C" fn jux_robot_mouse_double_click(button: u32) -> JuxResult {
    ffi_try!({
        let btn = map_button(button)?;
        with_enigo(|e| {
            e.button(btn, Direction::Click)
                .map_err(|err| format!("mouse_double_click (1st) failed: {err}"))?;
            e.button(btn, Direction::Click)
                .map_err(|err| format!("mouse_double_click (2nd) failed: {err}"))
        })
    })
}

/// Presses a mouse button down without releasing it.
///
/// # Parameters
/// - `button`: 0 = Left, 1 = Right, 2 = Middle
#[no_mangle]
pub unsafe extern "C" fn jux_robot_mouse_press(button: u32) -> JuxResult {
    ffi_try!({
        let btn = map_button(button)?;
        with_enigo(|e| {
            e.button(btn, Direction::Press)
                .map_err(|err| format!("mouse_press failed: {err}"))
        })
    })
}

/// Releases a previously pressed mouse button.
///
/// # Parameters
/// - `button`: 0 = Left, 1 = Right, 2 = Middle
#[no_mangle]
pub unsafe extern "C" fn jux_robot_mouse_release(button: u32) -> JuxResult {
    ffi_try!({
        let btn = map_button(button)?;
        with_enigo(|e| {
            e.button(btn, Direction::Release)
                .map_err(|err| format!("mouse_release failed: {err}"))
        })
    })
}

/// Scrolls the mouse wheel by the given deltas.
///
/// # Parameters
/// - `delta_x`: horizontal scroll amount (positive = right)
/// - `delta_y`: vertical scroll amount (positive = down/away from user)
#[no_mangle]
pub unsafe extern "C" fn jux_robot_mouse_scroll(delta_x: i32, delta_y: i32) -> JuxResult {
    ffi_try!({
        with_enigo(|e| {
            if delta_y != 0 {
                e.scroll(delta_y, enigo::Axis::Vertical)
                    .map_err(|err| format!("mouse_scroll vertical failed: {err}"))?;
            }
            if delta_x != 0 {
                e.scroll(delta_x, enigo::Axis::Horizontal)
                    .map_err(|err| format!("mouse_scroll horizontal failed: {err}"))?;
            }
            Ok(())
        })
    })
}

/// Simulates a mouse drag from one position to another.
///
/// Moves to `(from_x, from_y)`, presses the button, smoothly moves to
/// `(to_x, to_y)`, then releases the button.
///
/// # Parameters
/// - `from_x`, `from_y`: start position
/// - `to_x`, `to_y`: end position
/// - `button`: 0 = Left, 1 = Right, 2 = Middle
#[no_mangle]
pub unsafe extern "C" fn jux_robot_mouse_drag(
    from_x: i32,
    from_y: i32,
    to_x: i32,
    to_y: i32,
    button: u32,
) -> JuxResult {
    ffi_try!({
        let btn = map_button(button)?;

        // Move to start
        with_enigo(|e| {
            e.move_mouse(from_x, from_y, Coordinate::Abs)
                .map_err(|err| format!("mouse_drag: move to start failed: {err}"))
        })?;

        // Small delay so the OS registers the position
        std::thread::sleep(std::time::Duration::from_millis(10));

        // Press
        with_enigo(|e| {
            e.button(btn, Direction::Press)
                .map_err(|err| format!("mouse_drag: press failed: {err}"))
        })?;

        std::thread::sleep(std::time::Duration::from_millis(10));

        // Interpolate drag movement (linear, ~20 steps)
        let steps: i32 = 20;
        for i in 1..=steps {
            let t = i as f64 / steps as f64;
            let cx = from_x as f64 + (to_x as f64 - from_x as f64) * t;
            let cy = from_y as f64 + (to_y as f64 - from_y as f64) * t;
            with_enigo(|e| {
                e.move_mouse(cx as i32, cy as i32, Coordinate::Abs)
                    .map_err(|err| format!("mouse_drag: move step failed: {err}"))
            })?;
            std::thread::sleep(std::time::Duration::from_millis(5));
        }

        std::thread::sleep(std::time::Duration::from_millis(10));

        // Release
        with_enigo(|e| {
            e.button(btn, Direction::Release)
                .map_err(|err| format!("mouse_drag: release failed: {err}"))
        })
    })
}

/// Retrieves the current mouse cursor position.
///
/// # Parameters
/// - `out_x`: pointer to receive the horizontal position
/// - `out_y`: pointer to receive the vertical position
#[no_mangle]
pub unsafe extern "C" fn jux_robot_mouse_position(
    out_x: *mut i32,
    out_y: *mut i32,
) -> JuxResult {
    ffi_try!({
        if out_x.is_null() || out_y.is_null() {
            return Err("null output pointer".to_string());
        }

        let (x, y) = with_enigo(|e| {
            e.location()
                .map_err(|err| format!("mouse_position failed: {err}"))
        })?;

        *out_x = x;
        *out_y = y;
        Ok(())
    })
}
