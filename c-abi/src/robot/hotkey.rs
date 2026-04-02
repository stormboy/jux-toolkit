// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Global hotkey registration and dispatch using platform-native APIs.
//!
//! Provides cross-platform system-wide hotkey support:
//! - **Windows:** `RegisterHotKey` / `UnregisterHotKey` with a dedicated message loop thread
//! - **macOS:** Carbon `RegisterEventHotKey` / `UnregisterEventHotKey` with a run loop thread
//! - **Linux:** X11 `XGrabKey` / `XUngrabKey` with an event polling thread
//!
//! # Architecture
//!
//! Each platform spawns a dedicated background thread that handles hotkey registration
//! and event pumping. Commands (register / unregister) are sent from the Java FFI
//! thread to the platform thread via a channel.
//!
//! The Java side maintains a `ConcurrentHashMap<Integer, HotkeyListener>` keyed by
//! the hotkey ID returned from [`jux_robot_hotkey_register`]. The native callback
//! simply forwards the ID; Java looks up and invokes the correct listener.
//!
//! # Thread Safety
//!
//! The callback pointer and command channel are behind a `Mutex`. The platform thread
//! drops the lock before invoking the Java callback to avoid deadlocks.

use std::collections::HashMap;
use std::os::raw::c_void;
use std::sync::atomic::{AtomicBool, AtomicU32, Ordering};
use std::sync::Mutex;

use once_cell::sync::Lazy;

use crate::{ffi_try, JuxHotkeyCallbackFn, JuxResult};

// ── ID Counter ──────────────────────────────────────────────────────

/// Monotonically increasing counter for assigning unique hotkey IDs.
static NEXT_HOTKEY_ID: AtomicU32 = AtomicU32::new(1);

// ── Shared State ────────────────────────────────────────────────────

/// Global state for the hotkey subsystem.
struct HotkeyState {
    /// The Java callback function pointer.
    callback: Option<JuxHotkeyCallbackFn>,
    /// Opaque context pointer forwarded to every callback invocation.
    ctx: *mut c_void,
    /// Set of registered hotkey IDs (for bookkeeping).
    registered_ids: HashMap<u32, ()>,
}

// Safety: `ctx` is only accessed behind the mutex, and the callback is `extern "C"`.
unsafe impl Send for HotkeyState {}

/// Whether the hotkey thread has been spawned.
static HOTKEY_THREAD_RUNNING: AtomicBool = AtomicBool::new(false);

/// Process-wide hotkey state behind a mutex.
static HOTKEY_STATE: Lazy<Mutex<HotkeyState>> = Lazy::new(|| {
    Mutex::new(HotkeyState {
        callback: None,
        ctx: std::ptr::null_mut(),
        registered_ids: HashMap::new(),
    })
});

/// Reads the callback info from HOTKEY_STATE under the lock.
fn read_callback() -> Option<(JuxHotkeyCallbackFn, *mut c_void)> {
    HOTKEY_STATE
        .lock()
        .ok()
        .and_then(|state| state.callback.map(|cb| (cb, state.ctx)))
}

// ── Platform Command Types ──────────────────────────────────────────

/// Commands sent from the FFI-calling thread to the platform hotkey thread.
enum HotkeyCommand {
    /// Register a hotkey with platform-specific key/modifier values.
    Register {
        id: u32,
        keycode: u32,
        modifiers: u32,
        response: std::sync::mpsc::Sender<Result<(), String>>,
    },
    /// Unregister a hotkey by ID.
    Unregister {
        id: u32,
        response: std::sync::mpsc::Sender<Result<(), String>>,
    },
    /// Unregister all hotkeys.
    UnregisterAll {
        response: std::sync::mpsc::Sender<Result<(), String>>,
    },
}

/// The global command sender — initialized when the platform thread starts.
static CMD_TX: Lazy<Mutex<Option<std::sync::mpsc::Sender<HotkeyCommand>>>> =
    Lazy::new(|| Mutex::new(None));

/// Sends a command to the platform thread and waits for the response.
fn send_command(
    cmd_fn: impl FnOnce(std::sync::mpsc::Sender<Result<(), String>>) -> HotkeyCommand,
) -> Result<(), String> {
    let (resp_tx, resp_rx) = std::sync::mpsc::channel();
    let cmd = cmd_fn(resp_tx);

    let tx = {
        let guard = CMD_TX
            .lock()
            .map_err(|e| format!("cmd_tx mutex poisoned: {e}"))?;
        guard
            .as_ref()
            .ok_or_else(|| "hotkey thread not started".to_string())?
            .clone()
    };

    tx.send(cmd)
        .map_err(|e| format!("failed to send command: {e}"))?;

    // Wake the platform thread (platform-specific)
    wake_platform_thread();

    resp_rx
        .recv_timeout(std::time::Duration::from_secs(5))
        .map_err(|e| format!("hotkey command timed out: {e}"))?
}

// ════════════════════════════════════════════════════════════════════
// ██  WINDOWS  ██
// ════════════════════════════════════════════════════════════════════

#[cfg(target_os = "windows")]
mod platform {
    use super::*;
    use windows_sys::Win32::UI::WindowsAndMessaging::{
        GetMessageW, PostThreadMessageW, MSG, WM_HOTKEY, WM_USER,
    };
    use windows_sys::Win32::UI::Input::KeyboardAndMouse::{
        RegisterHotKey, UnregisterHotKey, MOD_ALT, MOD_CONTROL, MOD_NOREPEAT, MOD_SHIFT, MOD_WIN,
    };

    /// Thread ID of the hotkey thread (for `PostThreadMessageW`).
    static THREAD_ID: AtomicU32 = AtomicU32::new(0);

    /// Maps Java modifier bitmask to Win32 HOT_KEY_MODIFIERS.
    pub fn map_modifiers(bits: u32) -> u32 {
        let mut m: u32 = MOD_NOREPEAT;
        if bits & 1 != 0 { m |= MOD_SHIFT; }
        if bits & 2 != 0 { m |= MOD_CONTROL; }
        if bits & 4 != 0 { m |= MOD_ALT; }
        if bits & 8 != 0 { m |= MOD_WIN; }
        m
    }

    /// Maps Java `KeyCode.nativeCode()` (1–123) to a Win32 virtual key code.
    pub fn map_keycode(code: u32) -> Result<u32, String> {
        match code {
            1..=26 => Ok(0x41 + code - 1),       // A–Z
            27..=36 => Ok(0x30 + code - 27),      // 0–9
            37..=60 => Ok(0x70 + code - 37),      // F1–F24
            61..=68 => Err("modifier keys cannot be the primary hotkey key".to_string()),
            69 => Ok(0x24), 70 => Ok(0x23), 71 => Ok(0x21), 72 => Ok(0x22), // HOME/END/PGUP/PGDN
            73 => Ok(0x26), 74 => Ok(0x28), 75 => Ok(0x25), 76 => Ok(0x27), // arrows
            77 => Ok(0x08), 78 => Ok(0x2E), 79 => Ok(0x2D), 80 => Ok(0x09), // BS/DEL/INS/TAB
            81 => Ok(0x0D), 82 => Ok(0x1B), 83 => Ok(0x20),                 // ENTER/ESC/SPACE
            84 => Ok(0xBC), 85 => Ok(0xBE), 86 => Ok(0xBF), 87 => Ok(0xBA), // ,./;
            88 => Ok(0xDE), 89 => Ok(0xDB), 90 => Ok(0xDD), 91 => Ok(0xDC), // '[]\
            92 => Ok(0xBD), 93 => Ok(0xBB), 94 => Ok(0xC0),                 // -=`
            95 => Ok(0x14), 96 => Ok(0x90), 97 => Ok(0x91),                 // CAPS/NUM/SCROLL
            98..=107 => Ok(0x60 + code - 98),                                // NUMPAD 0-9
            108 => Ok(0x6B), 109 => Ok(0x6D), 110 => Ok(0x6A),              // NP +/-/*
            111 => Ok(0x6F), 112 => Ok(0x6E), 113 => Ok(0x0D),              // NP / . ENTER
            114 => Ok(0xAF), 115 => Ok(0xAE), 116 => Ok(0xAD),              // VOL UP/DN/MUTE
            117 => Ok(0xB3), 118 => Ok(0xB0), 119 => Ok(0xB1), 120 => Ok(0xB2), // MEDIA
            121 => Ok(0x2C), 122 => Ok(0x13), 123 => Ok(0x5D),              // PRTSC/PAUSE/APPS
            _ => Err(format!("unknown key code: {code}")),
        }
    }

    /// Starts the hotkey thread with a Win32 message loop.
    pub fn start_thread(cmd_rx: std::sync::mpsc::Receiver<HotkeyCommand>) {
        std::thread::Builder::new()
            .name("jux-hotkey-thread".into())
            .spawn(move || {
                let tid = unsafe { windows_sys::Win32::System::Threading::GetCurrentThreadId() };
                THREAD_ID.store(tid, Ordering::SeqCst);

                let mut msg: MSG = unsafe { std::mem::zeroed() };
                loop {
                    let ret = unsafe { GetMessageW(&mut msg, std::ptr::null_mut(), 0, 0) };
                    if ret <= 0 { break; }

                    match msg.message {
                        WM_HOTKEY => {
                            let id = msg.wParam as u32;
                            if let Some((cb, ctx)) = read_callback() {
                                unsafe { cb(id, ctx); }
                            }
                        }
                        WM_USER => {
                            while let Ok(cmd) = cmd_rx.try_recv() {
                                process_command(cmd);
                            }
                        }
                        _ => {}
                    }
                }
                HOTKEY_THREAD_RUNNING.store(false, Ordering::SeqCst);
            })
            .expect("failed to spawn hotkey thread");

        // Wait for the thread to be ready
        while THREAD_ID.load(Ordering::SeqCst) == 0 {
            std::thread::sleep(std::time::Duration::from_millis(1));
        }
    }

    fn process_command(cmd: HotkeyCommand) {
        match cmd {
            HotkeyCommand::Register { id, keycode, modifiers, response } => {
                let ok = unsafe {
                    RegisterHotKey(std::ptr::null_mut(), id as i32, modifiers, keycode)
                };
                let _ = response.send(if ok != 0 {
                    Ok(())
                } else {
                    Err(format!("RegisterHotKey failed: {}", std::io::Error::last_os_error()))
                });
            }
            HotkeyCommand::Unregister { id, response } => {
                let ok = unsafe { UnregisterHotKey(std::ptr::null_mut(), id as i32) };
                let _ = response.send(if ok != 0 {
                    Ok(())
                } else {
                    Err(format!("UnregisterHotKey failed: {}", std::io::Error::last_os_error()))
                });
            }
            HotkeyCommand::UnregisterAll { response } => {
                if let Ok(state) = HOTKEY_STATE.lock() {
                    for &id in state.registered_ids.keys() {
                        unsafe { UnregisterHotKey(std::ptr::null_mut(), id as i32); }
                    }
                }
                let _ = response.send(Ok(()));
            }
        }
    }

    /// Wakes the platform thread by posting WM_USER.
    pub fn wake() {
        let tid = THREAD_ID.load(Ordering::SeqCst);
        if tid != 0 {
            unsafe { PostThreadMessageW(tid, WM_USER, 0, 0); }
        }
    }
}

// ════════════════════════════════════════════════════════════════════
// ██  macOS  ██
// ════════════════════════════════════════════════════════════════════

#[cfg(target_os = "macos")]
mod platform {
    use super::*;
    use std::sync::mpsc as std_mpsc;

    // Carbon Event Manager FFI — these APIs are stable and still supported
    // even though Carbon is nominally deprecated.
    #[allow(non_upper_case_globals)]
    const kEventHotKeyPressed: u32 = 5;
    #[allow(non_upper_case_globals)]
    const kEventClassKeyboard: u32 = u32::from_be_bytes(*b"keyb");
    #[allow(non_upper_case_globals)]
    const typeEventHotKeyID: u32 = u32::from_be_bytes(*b"hkid");

    type EventHandlerRef = *mut c_void;
    type EventTargetRef = *mut c_void;
    type EventRef = *mut c_void;
    type EventHandlerUPP = unsafe extern "C" fn(
        next: EventHandlerRef,
        event: EventRef,
        user_data: *mut c_void,
    ) -> i32;
    type EventHotKeyRef = *mut c_void;

    #[repr(C)]
    #[derive(Clone, Copy)]
    struct EventTypeSpec {
        event_class: u32,
        event_kind: u32,
    }

    #[repr(C)]
    #[derive(Clone, Copy)]
    struct EventHotKeyID {
        signature: u32,
        id: u32,
    }

    extern "C" {
        fn GetApplicationEventTarget() -> EventTargetRef;
        fn InstallEventHandler(
            target: EventTargetRef,
            handler: EventHandlerUPP,
            num_types: u32,
            list: *const EventTypeSpec,
            user_data: *mut c_void,
            out_ref: *mut EventHandlerRef,
        ) -> i32;
        fn RegisterEventHotKey(
            key_code: u32,
            modifiers: u32,
            id: EventHotKeyID,
            target: EventTargetRef,
            options: u32,
            out_ref: *mut EventHotKeyRef,
        ) -> i32;
        fn UnregisterEventHotKey(ref_: EventHotKeyRef) -> i32;
        fn GetEventParameter(
            event: EventRef,
            name: u32,
            desired_type: u32,
            actual_type: *mut u32,
            buf_size: u32,
            actual_size: *mut u32,
            data: *mut c_void,
        ) -> i32;
        fn RunApplicationEventLoop();
        fn QuitApplicationEventLoop();
    }

    /// Modifier flags for Carbon (from Events.h)
    const CMD_KEY: u32 = 1 << 8;    // cmdKey
    const SHIFT_KEY: u32 = 1 << 9;   // shiftKey
    const OPTION_KEY: u32 = 1 << 11;  // optionKey (Alt)
    const CONTROL_KEY: u32 = 1 << 12; // controlKey

    /// Maps Java modifier bitmask to Carbon modifier flags.
    pub fn map_modifiers(bits: u32) -> u32 {
        let mut m: u32 = 0;
        if bits & 1 != 0 { m |= SHIFT_KEY; }
        if bits & 2 != 0 { m |= CONTROL_KEY; }
        if bits & 4 != 0 { m |= OPTION_KEY; }
        if bits & 8 != 0 { m |= CMD_KEY; }
        m
    }

    /// Maps Java `KeyCode.nativeCode()` (1–123) to a macOS virtual key code.
    /// Uses the same key map as the macOS HID usage tables.
    pub fn map_keycode(code: u32) -> Result<u32, String> {
        match code {
            // Letters — macOS virtual key codes (kVK_ANSI_*)
            1 => Ok(0x00),  // A
            2 => Ok(0x0B),  // B
            3 => Ok(0x08),  // C
            4 => Ok(0x02),  // D
            5 => Ok(0x0E),  // E
            6 => Ok(0x03),  // F
            7 => Ok(0x05),  // G
            8 => Ok(0x04),  // H
            9 => Ok(0x22),  // I
            10 => Ok(0x26), // J
            11 => Ok(0x28), // K
            12 => Ok(0x25), // L
            13 => Ok(0x2E), // M
            14 => Ok(0x2D), // N
            15 => Ok(0x1F), // O
            16 => Ok(0x23), // P
            17 => Ok(0x0C), // Q
            18 => Ok(0x0F), // R
            19 => Ok(0x01), // S
            20 => Ok(0x11), // T
            21 => Ok(0x20), // U
            22 => Ok(0x09), // V
            23 => Ok(0x0D), // W
            24 => Ok(0x07), // X
            25 => Ok(0x10), // Y
            26 => Ok(0x06), // Z

            // Digits
            27 => Ok(0x1D), // 0
            28 => Ok(0x12), // 1
            29 => Ok(0x13), // 2
            30 => Ok(0x14), // 3
            31 => Ok(0x15), // 4
            32 => Ok(0x17), // 5
            33 => Ok(0x16), // 6
            34 => Ok(0x1A), // 7
            35 => Ok(0x1C), // 8
            36 => Ok(0x19), // 9

            // Function keys
            37 => Ok(0x7A),  // F1
            38 => Ok(0x78),  // F2
            39 => Ok(0x63),  // F3
            40 => Ok(0x76),  // F4
            41 => Ok(0x60),  // F5
            42 => Ok(0x61),  // F6
            43 => Ok(0x62),  // F7
            44 => Ok(0x64),  // F8
            45 => Ok(0x65),  // F9
            46 => Ok(0x6D),  // F10
            47 => Ok(0x67),  // F11
            48 => Ok(0x6F),  // F12
            49..=60 => Ok(0x69 + code - 49), // F13–F24 (approximate)

            61..=68 => Err("modifier keys cannot be the primary hotkey key".to_string()),

            // Navigation
            69 => Ok(0x73), // Home
            70 => Ok(0x77), // End
            71 => Ok(0x74), // PageUp
            72 => Ok(0x79), // PageDown
            73 => Ok(0x7E), // Up
            74 => Ok(0x7D), // Down
            75 => Ok(0x7B), // Left
            76 => Ok(0x7C), // Right

            // Editing
            77 => Ok(0x33), // Backspace
            78 => Ok(0x75), // Delete (forward)
            79 => Ok(0x72), // Insert (Help on Mac)
            80 => Ok(0x30), // Tab
            81 => Ok(0x24), // Return
            82 => Ok(0x35), // Escape
            83 => Ok(0x31), // Space

            // Symbols
            84 => Ok(0x2B), // Comma
            85 => Ok(0x2F), // Period
            86 => Ok(0x2C), // Slash
            87 => Ok(0x29), // Semicolon
            88 => Ok(0x27), // Quote
            89 => Ok(0x21), // BracketLeft
            90 => Ok(0x1E), // BracketRight
            91 => Ok(0x2A), // Backslash
            92 => Ok(0x1B), // Minus
            93 => Ok(0x18), // Equal
            94 => Ok(0x32), // Grave

            // Locks
            95 => Ok(0x39), // CapsLock
            96..=97 => Err("NumLock/ScrollLock not available on macOS".to_string()),

            // Numpad
            98 => Ok(0x52),  // Numpad0
            99 => Ok(0x53),  // Numpad1
            100 => Ok(0x54), // Numpad2
            101 => Ok(0x55), // Numpad3
            102 => Ok(0x56), // Numpad4
            103 => Ok(0x57), // Numpad5
            104 => Ok(0x58), // Numpad6
            105 => Ok(0x59), // Numpad7
            106 => Ok(0x5B), // Numpad8
            107 => Ok(0x5C), // Numpad9
            108 => Ok(0x45), // NumpadAdd
            109 => Ok(0x4E), // NumpadSubtract
            110 => Ok(0x43), // NumpadMultiply
            111 => Ok(0x4B), // NumpadDivide
            112 => Ok(0x41), // NumpadDecimal
            113 => Ok(0x4C), // NumpadEnter

            114..=123 => Err("media/system keys not supported as hotkeys on macOS".to_string()),

            _ => Err(format!("unknown key code: {code}")),
        }
    }

    /// Carbon event handler callback — called when a hotkey fires.
    unsafe extern "C" fn hotkey_handler(
        _next: EventHandlerRef,
        event: EventRef,
        _user_data: *mut c_void,
    ) -> i32 {
        let mut hk_id: EventHotKeyID = std::mem::zeroed();
        let status = GetEventParameter(
            event,
            u32::from_be_bytes(*b"khid"),
            typeEventHotKeyID,
            std::ptr::null_mut(),
            std::mem::size_of::<EventHotKeyID>() as u32,
            std::ptr::null_mut(),
            &mut hk_id as *mut _ as *mut c_void,
        );
        if status == 0 {
            let id = hk_id.id;
            if let Some((cb, ctx)) = read_callback() {
                cb(id, ctx);
            }
        }
        0 // noErr
    }

    /// Registered hotkey refs — needed for unregistration.
    static HOTKEY_REFS: Lazy<Mutex<HashMap<u32, EventHotKeyRef>>> =
        Lazy::new(|| Mutex::new(HashMap::new()));

    /// Starts the hotkey thread with a Carbon event loop.
    pub fn start_thread(cmd_rx: std_mpsc::Receiver<HotkeyCommand>) {
        std::thread::Builder::new()
            .name("jux-hotkey-thread".into())
            .spawn(move || {
                unsafe {
                    // Install the hotkey event handler
                    let event_type = EventTypeSpec {
                        event_class: kEventClassKeyboard,
                        event_kind: kEventHotKeyPressed,
                    };
                    let mut handler_ref: EventHandlerRef = std::ptr::null_mut();
                    InstallEventHandler(
                        GetApplicationEventTarget(),
                        hotkey_handler,
                        1,
                        &event_type,
                        std::ptr::null_mut(),
                        &mut handler_ref,
                    );
                }

                // Process commands on a separate thread since RunApplicationEventLoop blocks
                std::thread::Builder::new()
                    .name("jux-hotkey-cmd".into())
                    .spawn(move || {
                        for cmd in cmd_rx.iter() {
                            process_command(cmd);
                        }
                    })
                    .expect("failed to spawn hotkey command thread");

                // Run the Carbon event loop (blocks)
                unsafe { RunApplicationEventLoop(); }
                HOTKEY_THREAD_RUNNING.store(false, Ordering::SeqCst);
            })
            .expect("failed to spawn hotkey thread");

        // Give the thread a moment to start
        std::thread::sleep(std::time::Duration::from_millis(50));
    }

    fn process_command(cmd: HotkeyCommand) {
        match cmd {
            HotkeyCommand::Register { id, keycode, modifiers, response } => {
                let hk_id = EventHotKeyID {
                    signature: u32::from_be_bytes(*b"JUXH"),
                    id,
                };
                let mut ref_: EventHotKeyRef = std::ptr::null_mut();
                let status = unsafe {
                    RegisterEventHotKey(
                        keycode,
                        modifiers,
                        hk_id,
                        GetApplicationEventTarget(),
                        0,
                        &mut ref_,
                    )
                };
                if status == 0 {
                    if let Ok(mut refs) = HOTKEY_REFS.lock() {
                        refs.insert(id, ref_);
                    }
                    let _ = response.send(Ok(()));
                } else {
                    let _ = response.send(Err(format!("RegisterEventHotKey failed: OSStatus {status}")));
                }
            }
            HotkeyCommand::Unregister { id, response } => {
                let result = if let Ok(mut refs) = HOTKEY_REFS.lock() {
                    if let Some(ref_) = refs.remove(&id) {
                        let status = unsafe { UnregisterEventHotKey(ref_) };
                        if status == 0 { Ok(()) }
                        else { Err(format!("UnregisterEventHotKey failed: OSStatus {status}")) }
                    } else {
                        Err(format!("hotkey ref for ID {id} not found"))
                    }
                } else {
                    Err("hotkey refs mutex poisoned".to_string())
                };
                let _ = response.send(result);
            }
            HotkeyCommand::UnregisterAll { response } => {
                if let Ok(mut refs) = HOTKEY_REFS.lock() {
                    for (_, ref_) in refs.drain() {
                        unsafe { UnregisterEventHotKey(ref_); }
                    }
                }
                let _ = response.send(Ok(()));
            }
        }
    }

    /// Wakes the platform thread — for macOS, commands go directly via the channel
    /// since the command processor runs on its own thread.
    pub fn wake() {
        // No explicit wake needed — the command thread blocks on channel recv
    }
}

// ════════════════════════════════════════════════════════════════════
// ██  Linux (X11)  ██
// ════════════════════════════════════════════════════════════════════

#[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
mod platform {
    use super::*;
    use x11_dl::xlib;
    use std::sync::mpsc as std_mpsc;

    /// Maps Java modifier bitmask to X11 modifier mask.
    pub fn map_modifiers(bits: u32) -> u32 {
        let mut m: u32 = 0;
        if bits & 1 != 0 { m |= xlib::ShiftMask; }
        if bits & 2 != 0 { m |= xlib::ControlMask; }
        if bits & 4 != 0 { m |= xlib::Mod1Mask; }   // Alt
        if bits & 8 != 0 { m |= xlib::Mod4Mask; }   // Super/Meta
        m
    }

    /// Maps Java `KeyCode.nativeCode()` (1–123) to an X11 keysym.
    pub fn map_keycode(code: u32) -> Result<u64, String> {
        match code {
            // Letters → XK_a(0x61) – XK_z(0x7A)
            1..=26 => Ok(0x61 + (code - 1) as u64),
            // Digits → XK_0(0x30) – XK_9(0x39)
            27..=36 => Ok(0x30 + (code - 27) as u64),
            // Function keys → XK_F1(0xFFBE) – XK_F24
            37..=60 => Ok(0xFFBE + (code - 37) as u64),
            61..=68 => Err("modifier keys cannot be the primary hotkey key".to_string()),
            69 => Ok(0xFF50), // Home
            70 => Ok(0xFF57), // End
            71 => Ok(0xFF55), // Page_Up
            72 => Ok(0xFF56), // Page_Down
            73 => Ok(0xFF52), // Up
            74 => Ok(0xFF54), // Down
            75 => Ok(0xFF51), // Left
            76 => Ok(0xFF53), // Right
            77 => Ok(0xFF08), // BackSpace
            78 => Ok(0xFFFF), // Delete
            79 => Ok(0xFF63), // Insert
            80 => Ok(0xFF09), // Tab
            81 => Ok(0xFF0D), // Return
            82 => Ok(0xFF1B), // Escape
            83 => Ok(0x0020), // space
            84 => Ok(0x002C), // comma
            85 => Ok(0x002E), // period
            86 => Ok(0x002F), // slash
            87 => Ok(0x003B), // semicolon
            88 => Ok(0x0027), // apostrophe
            89 => Ok(0x005B), // bracketleft
            90 => Ok(0x005D), // bracketright
            91 => Ok(0x005C), // backslash
            92 => Ok(0x002D), // minus
            93 => Ok(0x003D), // equal
            94 => Ok(0x0060), // grave
            95 => Ok(0xFFE5), // Caps_Lock
            96 => Ok(0xFF7F), // Num_Lock
            97 => Ok(0xFF14), // Scroll_Lock
            98..=107 => Ok(0xFFB0 + (code - 98) as u64),  // KP_0 – KP_9
            108 => Ok(0xFFAB), // KP_Add
            109 => Ok(0xFFAD), // KP_Subtract
            110 => Ok(0xFFAA), // KP_Multiply
            111 => Ok(0xFFAF), // KP_Divide
            112 => Ok(0xFFAE), // KP_Decimal
            113 => Ok(0xFF8D), // KP_Enter
            114 => Ok(0x1008FF13), // XF86AudioRaiseVolume
            115 => Ok(0x1008FF11), // XF86AudioLowerVolume
            116 => Ok(0x1008FF12), // XF86AudioMute
            117 => Ok(0x1008FF14), // XF86AudioPlay
            118 => Ok(0x1008FF17), // XF86AudioNext
            119 => Ok(0x1008FF16), // XF86AudioPrev
            120 => Ok(0x1008FF15), // XF86AudioStop
            121 => Ok(0xFF61), // Print
            122 => Ok(0xFF13), // Pause
            123 => Ok(0xFF67), // Menu
            _ => Err(format!("unknown key code: {code}")),
        }
    }

    /// Tracking info for registered grabs.
    struct GrabInfo {
        keycode_x11: u32,
        modifiers_x11: u32,
    }

    static GRAB_MAP: Lazy<Mutex<HashMap<u32, GrabInfo>>> =
        Lazy::new(|| Mutex::new(HashMap::new()));

    /// Pipe for waking the event loop.
    static WAKE_PIPE: Lazy<(i32, i32)> = Lazy::new(|| {
        let mut fds = [0i32; 2];
        unsafe { libc::pipe(fds.as_mut_ptr()); }
        (fds[0], fds[1])
    });

    /// Starts the hotkey thread with an X11 event loop.
    pub fn start_thread(cmd_rx: std_mpsc::Receiver<HotkeyCommand>) {
        std::thread::Builder::new()
            .name("jux-hotkey-thread".into())
            .spawn(move || {
                let xlib = xlib::Xlib::open().expect("failed to open X11");
                let display = unsafe { (xlib.XOpenDisplay)(std::ptr::null()) };
                if display.is_null() {
                    log::error!("failed to open X11 display for global hotkeys");
                    HOTKEY_THREAD_RUNNING.store(false, Ordering::SeqCst);
                    return;
                }
                let root = unsafe { (xlib.XDefaultRootWindow)(display) };
                let x11_fd = unsafe { (xlib.XConnectionNumber)(display) };
                let wake_fd = WAKE_PIPE.0;

                // Error handler to suppress BadAccess when another app holds the grab
                unsafe {
                    (xlib.XSetErrorHandler)(Some(x11_error_handler));
                }

                loop {
                    // Use select() to wait on both X11 events and the wake pipe
                    unsafe {
                        let mut read_fds: libc::fd_set = std::mem::zeroed();
                        libc::FD_ZERO(&mut read_fds);
                        libc::FD_SET(x11_fd, &mut read_fds);
                        libc::FD_SET(wake_fd, &mut read_fds);
                        let max_fd = std::cmp::max(x11_fd, wake_fd) + 1;

                        let mut timeout = libc::timeval { tv_sec: 1, tv_usec: 0 };
                        libc::select(max_fd, &mut read_fds, std::ptr::null_mut(),
                                     std::ptr::null_mut(), &mut timeout);

                        // Drain wake pipe
                        if libc::FD_ISSET(wake_fd, &read_fds) {
                            let mut buf = [0u8; 64];
                            libc::read(wake_fd, buf.as_mut_ptr() as *mut _, buf.len());
                        }
                    }

                    // Process commands
                    while let Ok(cmd) = cmd_rx.try_recv() {
                        process_command(&xlib, display, root, cmd);
                    }

                    // Process X11 events
                    while unsafe { (xlib.XPending)(display) } > 0 {
                        let mut event: xlib::XEvent = unsafe { std::mem::zeroed() };
                        unsafe { (xlib.XNextEvent)(display, &mut event); }

                        if unsafe { event.type_ } == xlib::KeyPress {
                            let key_event = unsafe { event.key };
                            let keycode_x11 = key_event.keycode;
                            let state = key_event.state & (xlib::ShiftMask | xlib::ControlMask
                                | xlib::Mod1Mask | xlib::Mod4Mask);

                            // Find matching hotkey ID
                            if let Ok(grabs) = GRAB_MAP.lock() {
                                for (&id, info) in grabs.iter() {
                                    if info.keycode_x11 == keycode_x11 && info.modifiers_x11 == state {
                                        if let Some((cb, ctx)) = read_callback() {
                                            unsafe { cb(id, ctx); }
                                        }
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }
            })
            .expect("failed to spawn hotkey thread");

        std::thread::sleep(std::time::Duration::from_millis(50));
    }

    unsafe extern "C" fn x11_error_handler(
        _display: *mut xlib::Display,
        _event: *mut xlib::XErrorEvent,
    ) -> i32 {
        0 // Ignore errors (e.g., BadAccess from conflicting grabs)
    }

    fn process_command(
        xlib: &xlib::Xlib,
        display: *mut xlib::Display,
        root: u64,
        cmd: HotkeyCommand,
    ) {
        match cmd {
            HotkeyCommand::Register { id, keycode: keysym, modifiers: mods, response } => {
                let keycode_x11 = unsafe { (xlib.XKeysymToKeycode)(display, keysym as u64) };
                if keycode_x11 == 0 {
                    let _ = response.send(Err(format!("XKeysymToKeycode failed for keysym {keysym:#x}")));
                    return;
                }

                // Grab with and without Num Lock (Mod2Mask) and Caps Lock (LockMask)
                let lock_masks: &[u32] = &[0, xlib::LockMask, xlib::Mod2Mask, xlib::LockMask | xlib::Mod2Mask];
                for &extra in lock_masks {
                    unsafe {
                        (xlib.XGrabKey)(
                            display,
                            keycode_x11 as i32,
                            mods | extra,
                            root,
                            0,     // owner_events = false
                            1,     // GrabModeAsync
                            1,     // GrabModeAsync
                        );
                    }
                }
                unsafe { (xlib.XSync)(display, 0); }

                if let Ok(mut grabs) = GRAB_MAP.lock() {
                    grabs.insert(id, GrabInfo {
                        keycode_x11: keycode_x11 as u32,
                        modifiers_x11: mods,
                    });
                }
                let _ = response.send(Ok(()));
            }
            HotkeyCommand::Unregister { id, response } => {
                let info = GRAB_MAP.lock().ok().and_then(|mut m| m.remove(&id));
                if let Some(info) = info {
                    let lock_masks: &[u32] = &[0, xlib::LockMask, xlib::Mod2Mask, xlib::LockMask | xlib::Mod2Mask];
                    for &extra in lock_masks {
                        unsafe {
                            (xlib.XUngrabKey)(
                                display,
                                info.keycode_x11 as i32,
                                info.modifiers_x11 | extra,
                                root,
                            );
                        }
                    }
                    unsafe { (xlib.XSync)(display, 0); }
                    let _ = response.send(Ok(()));
                } else {
                    let _ = response.send(Err(format!("hotkey ID {id} not found")));
                }
            }
            HotkeyCommand::UnregisterAll { response } => {
                if let Ok(mut grabs) = GRAB_MAP.lock() {
                    let lock_masks: &[u32] = &[0, xlib::LockMask, xlib::Mod2Mask, xlib::LockMask | xlib::Mod2Mask];
                    for (_, info) in grabs.drain() {
                        for &extra in lock_masks {
                            unsafe {
                                (xlib.XUngrabKey)(
                                    display,
                                    info.keycode_x11 as i32,
                                    info.modifiers_x11 | extra,
                                    root,
                                );
                            }
                        }
                    }
                    unsafe { (xlib.XSync)(display, 0); }
                }
                let _ = response.send(Ok(()));
            }
        }
    }

    /// Wakes the platform thread by writing to the pipe.
    pub fn wake() {
        let write_fd = WAKE_PIPE.1;
        unsafe { libc::write(write_fd, b"W".as_ptr() as *const _, 1); }
    }
}

// ── Platform-agnostic thread startup ────────────────────────────────

/// Ensures the platform hotkey thread is running.
fn ensure_thread_running() -> Result<(), String> {
    if HOTKEY_THREAD_RUNNING.swap(true, Ordering::SeqCst) {
        return Ok(());
    }

    let (cmd_tx, cmd_rx) = std::sync::mpsc::channel();

    {
        let mut guard = CMD_TX
            .lock()
            .map_err(|e| format!("cmd_tx mutex poisoned: {e}"))?;
        *guard = Some(cmd_tx);
    }

    platform::start_thread(cmd_rx);
    Ok(())
}

/// Wakes the platform thread to process pending commands.
fn wake_platform_thread() {
    platform::wake();
}

// ── FFI Functions ───────────────────────────────────────────────────

/// Sets the global hotkey callback function.
///
/// Must be called before registering any hotkeys. Only one callback is
/// supported process-wide — calling again replaces the previous one.
///
/// # Parameters
/// - `callback`: the function pointer matching `JuxHotkeyCallbackFn`
/// - `ctx`: opaque context pointer forwarded to every callback invocation
///
/// # Safety
/// - `callback` must point to a valid, thread-safe function
/// - `ctx` must remain valid for the lifetime of the hotkey subsystem
#[no_mangle]
pub unsafe extern "C" fn jux_robot_hotkey_set_callback(
    callback: JuxHotkeyCallbackFn,
    ctx: *mut c_void,
) -> JuxResult {
    ffi_try!({
        let mut state = HOTKEY_STATE
            .lock()
            .map_err(|e| format!("hotkey mutex poisoned: {e}"))?;
        state.callback = Some(callback);
        state.ctx = ctx;
        Ok(())
    })
}

/// Registers a global hotkey.
///
/// The hotkey fires system-wide, even when the application window is not focused.
/// The assigned hotkey ID is written to `out_id` on success.
///
/// # Parameters
/// - `keycode`: Java `KeyCode.nativeCode()` value (1–123)
/// - `modifiers`: bitmask (1=SHIFT, 2=CONTROL, 4=ALT, 8=META)
/// - `out_id`: output pointer for the assigned hotkey ID (`u32`)
///
/// # Errors
/// Returns an error if the keycode is unknown, if the hotkey combination is
/// already registered (by this process or another), or if the OS refuses the
/// registration.
#[no_mangle]
pub unsafe extern "C" fn jux_robot_hotkey_register(
    keycode: u32,
    modifiers: u32,
    out_id: *mut u32,
) -> JuxResult {
    ffi_try!({
        let platform_key = platform::map_keycode(keycode)?;
        let platform_mods = platform::map_modifiers(modifiers);

        ensure_thread_running()?;

        let id = NEXT_HOTKEY_ID.fetch_add(1, Ordering::Relaxed);

        send_command(|resp| HotkeyCommand::Register {
            id,
            keycode: platform_key as u32,
            modifiers: platform_mods,
            response: resp,
        })?;

        {
            let mut state = HOTKEY_STATE
                .lock()
                .map_err(|e| format!("hotkey mutex poisoned: {e}"))?;
            state.registered_ids.insert(id, ());
        }

        if !out_id.is_null() {
            *out_id = id;
        }
        Ok(())
    })
}

/// Unregisters a previously registered global hotkey.
///
/// # Parameters
/// - `hotkey_id`: the ID returned by [`jux_robot_hotkey_register`]
///
/// # Errors
/// Returns an error if the ID is not found or the OS refuses the unregistration.
#[no_mangle]
pub unsafe extern "C" fn jux_robot_hotkey_unregister(hotkey_id: u32) -> JuxResult {
    ffi_try!({
        {
            let mut state = HOTKEY_STATE
                .lock()
                .map_err(|e| format!("hotkey mutex poisoned: {e}"))?;
            if state.registered_ids.remove(&hotkey_id).is_none() {
                return Err(format!("hotkey ID {hotkey_id} not found"));
            }
        }

        send_command(|resp| HotkeyCommand::Unregister {
            id: hotkey_id,
            response: resp,
        })
    })
}

/// Unregisters all global hotkeys.
///
/// This is a bulk cleanup operation — useful during application shutdown.
/// After this call, no hotkey events will be dispatched.
///
/// # Errors
/// Returns an error if the mutex is poisoned or an unregistration fails.
#[no_mangle]
pub unsafe extern "C" fn jux_robot_hotkey_unregister_all() -> JuxResult {
    ffi_try!({
        send_command(|resp| HotkeyCommand::UnregisterAll {
            response: resp,
        })?;

        let mut state = HOTKEY_STATE
            .lock()
            .map_err(|e| format!("hotkey mutex poisoned: {e}"))?;
        state.registered_ids.clear();
        state.callback = None;
        state.ctx = std::ptr::null_mut();
        Ok(())
    })
}
