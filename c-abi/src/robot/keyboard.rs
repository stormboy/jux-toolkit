// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Keyboard simulation FFI functions.
//!
//! Provides key press, release, type (press+release), and text entry.
//! Key codes are platform-agnostic integers defined by the Java `KeyCode` enum;
//! the `map_keycode` function translates them to `enigo::Key` variants.

use std::ffi::{c_char, CStr};

use enigo::{Direction, Key, Keyboard};

use crate::{ffi_try, JuxResult};
use super::with_enigo;

/// Maps a platform-agnostic key code (from the Java `KeyCode` enum ordinal)
/// to an `enigo::Key`.
///
/// The numeric codes are assigned in the Java `KeyCode` enum. This function
/// must stay in sync with that enum. Unknown codes produce an error.
fn map_keycode(code: u32) -> Result<Key, String> {
    match code {
        // ── Letters (1–26) ──────────────────────────────────────
        1  => Ok(Key::Unicode('a')),
        2  => Ok(Key::Unicode('b')),
        3  => Ok(Key::Unicode('c')),
        4  => Ok(Key::Unicode('d')),
        5  => Ok(Key::Unicode('e')),
        6  => Ok(Key::Unicode('f')),
        7  => Ok(Key::Unicode('g')),
        8  => Ok(Key::Unicode('h')),
        9  => Ok(Key::Unicode('i')),
        10 => Ok(Key::Unicode('j')),
        11 => Ok(Key::Unicode('k')),
        12 => Ok(Key::Unicode('l')),
        13 => Ok(Key::Unicode('m')),
        14 => Ok(Key::Unicode('n')),
        15 => Ok(Key::Unicode('o')),
        16 => Ok(Key::Unicode('p')),
        17 => Ok(Key::Unicode('q')),
        18 => Ok(Key::Unicode('r')),
        19 => Ok(Key::Unicode('s')),
        20 => Ok(Key::Unicode('t')),
        21 => Ok(Key::Unicode('u')),
        22 => Ok(Key::Unicode('v')),
        23 => Ok(Key::Unicode('w')),
        24 => Ok(Key::Unicode('x')),
        25 => Ok(Key::Unicode('y')),
        26 => Ok(Key::Unicode('z')),

        // ── Digits (27–36) ─────────────────────────────────────
        27 => Ok(Key::Unicode('0')),
        28 => Ok(Key::Unicode('1')),
        29 => Ok(Key::Unicode('2')),
        30 => Ok(Key::Unicode('3')),
        31 => Ok(Key::Unicode('4')),
        32 => Ok(Key::Unicode('5')),
        33 => Ok(Key::Unicode('6')),
        34 => Ok(Key::Unicode('7')),
        35 => Ok(Key::Unicode('8')),
        36 => Ok(Key::Unicode('9')),

        // ── Function keys (37–60) ──────────────────────────────
        37 => Ok(Key::F1),
        38 => Ok(Key::F2),
        39 => Ok(Key::F3),
        40 => Ok(Key::F4),
        41 => Ok(Key::F5),
        42 => Ok(Key::F6),
        43 => Ok(Key::F7),
        44 => Ok(Key::F8),
        45 => Ok(Key::F9),
        46 => Ok(Key::F10),
        47 => Ok(Key::F11),
        48 => Ok(Key::F12),
        49 => Ok(Key::F13),
        50 => Ok(Key::F14),
        51 => Ok(Key::F15),
        52 => Ok(Key::F16),
        53 => Ok(Key::F17),
        54 => Ok(Key::F18),
        55 => Ok(Key::F19),
        56 => Ok(Key::F20),
        // F21–F24 are rare; map to F20 as fallback
        57..=60 => Ok(Key::F20),

        // ── Modifiers (61–68) ──────────────────────────────────
        61 => Ok(Key::Shift),      // SHIFT_LEFT
        62 => Ok(Key::Shift),      // SHIFT_RIGHT
        63 => Ok(Key::Control),    // CONTROL_LEFT
        64 => Ok(Key::Control),    // CONTROL_RIGHT
        65 => Ok(Key::Alt),        // ALT_LEFT
        66 => Ok(Key::Alt),        // ALT_RIGHT
        67 => Ok(Key::Meta),       // META_LEFT  (Win/Cmd)
        68 => Ok(Key::Meta),       // META_RIGHT (Win/Cmd)

        // ── Navigation (69–76) ─────────────────────────────────
        69 => Ok(Key::Home),
        70 => Ok(Key::End),
        71 => Ok(Key::PageUp),
        72 => Ok(Key::PageDown),
        73 => Ok(Key::UpArrow),
        74 => Ok(Key::DownArrow),
        75 => Ok(Key::LeftArrow),
        76 => Ok(Key::RightArrow),

        // ── Editing (77–83) ────────────────────────────────────
        77 => Ok(Key::Backspace),
        78 => Ok(Key::Delete),
        #[cfg(not(target_os = "macos"))]
        79 => Ok(Key::Other(0x2D)),  // INSERT — no direct enigo mapping on non-mac
        #[cfg(target_os = "macos")]
        79 => Ok(Key::Other(0x72)),  // INSERT (Help key on macOS)
        80 => Ok(Key::Tab),
        81 => Ok(Key::Return),
        82 => Ok(Key::Escape),
        83 => Ok(Key::Space),

        // ── Symbols (84–94) ────────────────────────────────────
        84 => Ok(Key::Unicode(',')),   // COMMA
        85 => Ok(Key::Unicode('.')),   // PERIOD
        86 => Ok(Key::Unicode('/')),   // SLASH
        87 => Ok(Key::Unicode(';')),   // SEMICOLON
        88 => Ok(Key::Unicode('\'')),  // QUOTE
        89 => Ok(Key::Unicode('[')),   // BRACKET_LEFT
        90 => Ok(Key::Unicode(']')),   // BRACKET_RIGHT
        91 => Ok(Key::Unicode('\\')),  // BACKSLASH
        92 => Ok(Key::Unicode('-')),   // MINUS
        93 => Ok(Key::Unicode('=')),   // EQUALS
        94 => Ok(Key::Unicode('`')),   // GRAVE

        // ── Lock keys (95–97) ──────────────────────────────────
        95 => Ok(Key::CapsLock),
        96 => Ok(Key::Other(0x90)),  // NUM_LOCK (VK_NUMLOCK on Windows)
        97 => Ok(Key::Other(0x91)),  // SCROLL_LOCK (VK_SCROLL on Windows)

        // ── Numpad (98–113) ────────────────────────────────────
        98  => Ok(Key::Unicode('0')),  // NUMPAD_0
        99  => Ok(Key::Unicode('1')),  // NUMPAD_1
        100 => Ok(Key::Unicode('2')),  // NUMPAD_2
        101 => Ok(Key::Unicode('3')),  // NUMPAD_3
        102 => Ok(Key::Unicode('4')),  // NUMPAD_4
        103 => Ok(Key::Unicode('5')),  // NUMPAD_5
        104 => Ok(Key::Unicode('6')),  // NUMPAD_6
        105 => Ok(Key::Unicode('7')),  // NUMPAD_7
        106 => Ok(Key::Unicode('8')),  // NUMPAD_8
        107 => Ok(Key::Unicode('9')),  // NUMPAD_9
        108 => Ok(Key::Unicode('+')),  // NUMPAD_ADD
        109 => Ok(Key::Unicode('-')),  // NUMPAD_SUBTRACT
        110 => Ok(Key::Unicode('*')),  // NUMPAD_MULTIPLY
        111 => Ok(Key::Unicode('/')),  // NUMPAD_DIVIDE
        112 => Ok(Key::Unicode('.')),  // NUMPAD_DECIMAL
        113 => Ok(Key::Return),        // NUMPAD_ENTER

        // ── Media (114–120) ────────────────────────────────────
        // Media keys use platform-specific VK codes via Key::Other
        114 => Ok(Key::Other(0xAF)),  // VOLUME_UP
        115 => Ok(Key::Other(0xAE)),  // VOLUME_DOWN
        116 => Ok(Key::Other(0xAD)),  // VOLUME_MUTE
        117 => Ok(Key::Other(0xB3)),  // MEDIA_PLAY_PAUSE
        118 => Ok(Key::Other(0xB0)),  // MEDIA_NEXT
        119 => Ok(Key::Other(0xB1)),  // MEDIA_PREVIOUS
        120 => Ok(Key::Other(0xB2)),  // MEDIA_STOP

        // ── System (121–123) ───────────────────────────────────
        121 => Ok(Key::Other(0x2C)),  // PRINT_SCREEN (VK_SNAPSHOT)
        122 => Ok(Key::Other(0x13)),  // PAUSE (VK_PAUSE)
        123 => Ok(Key::Other(0x5D)),  // CONTEXT_MENU (VK_APPS)

        _ => Err(format!("unknown key code: {code}")),
    }
}

/// Presses a key down without releasing it.
///
/// # Parameters
/// - `keycode`: platform-agnostic key code from the Java `KeyCode` enum
#[no_mangle]
pub unsafe extern "C" fn jux_robot_key_press(keycode: u32) -> JuxResult {
    ffi_try!({
        let key = map_keycode(keycode)?;
        with_enigo(|e| {
            e.key(key, Direction::Press)
                .map_err(|err| format!("key_press failed: {err}"))
        })
    })
}

/// Releases a previously pressed key.
///
/// # Parameters
/// - `keycode`: platform-agnostic key code from the Java `KeyCode` enum
#[no_mangle]
pub unsafe extern "C" fn jux_robot_key_release(keycode: u32) -> JuxResult {
    ffi_try!({
        let key = map_keycode(keycode)?;
        with_enigo(|e| {
            e.key(key, Direction::Release)
                .map_err(|err| format!("key_release failed: {err}"))
        })
    })
}

/// Types a key (press then release).
///
/// # Parameters
/// - `keycode`: platform-agnostic key code from the Java `KeyCode` enum
#[no_mangle]
pub unsafe extern "C" fn jux_robot_key_type(keycode: u32) -> JuxResult {
    ffi_try!({
        let key = map_keycode(keycode)?;
        with_enigo(|e| {
            e.key(key, Direction::Click)
                .map_err(|err| format!("key_type failed: {err}"))
        })
    })
}

/// Types an entire text string, handling Unicode and keyboard layout translation.
///
/// This is the preferred way to enter text (as opposed to individual key codes)
/// because `enigo` handles character-to-keystroke translation internally.
///
/// # Parameters
/// - `text`: UTF-8 C string to type
#[no_mangle]
pub unsafe extern "C" fn jux_robot_type_text(text: *const c_char) -> JuxResult {
    ffi_try!({
        if text.is_null() {
            return Err("null text pointer".to_string());
        }
        let text_str = CStr::from_ptr(text)
            .to_str()
            .map_err(|e| format!("invalid UTF-8 in text: {e}"))?;

        if text_str.is_empty() {
            return Ok(()); // Nothing to type
        }

        with_enigo(|e| {
            e.text(text_str)
                .map_err(|err| format!("type_text failed: {err}"))
        })
    })
}
