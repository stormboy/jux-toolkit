// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! OS notification support.
//!
//! On **Windows**, uses WinRT toast notifications with a properly registered
//! Application User Model ID (AUMID). A Start Menu shortcut is created
//! automatically on first use so the notification shows the app name —
//! no PowerShell branding.
//!
//! On **macOS** and **Linux**, delegates to the `notify-rust` crate.

use std::ffi::{c_char, CStr};
use std::io::Write;
use std::path::PathBuf;

use crate::{ffi_try, JuxResult};

// ── Windows implementation ─────────────────────────────────────────

#[cfg(target_os = "windows")]
mod win32 {
    use std::path::PathBuf;
    use std::sync::Once;

    use windows::core::{Interface, GUID, PCWSTR, HSTRING};
    use windows::Win32::System::Com::{
        CoCreateInstance, CoInitializeEx, CLSCTX_INPROC_SERVER,
        COINIT_APARTMENTTHREADED, IPersistFile,
    };
    use windows::Win32::System::Com::StructuredStorage::{
        InitPropVariantFromStringAsVector, PROPVARIANT,
    };
    use windows::Win32::UI::Shell::{IShellLinkW, ShellLink};
    use windows::Win32::UI::Shell::PropertiesSystem::{
        IPropertyStore, SHGetPropertyStoreFromParsingName, GPS_READWRITE,
    };
    use windows::Win32::Foundation::PROPERTYKEY;

    use tauri_winrt_notification::Toast;

    /// The AUMID used for Jux notifications. Contains dots so Windows
    /// treats it as a registered application identifier.
    const JUX_AUMID: &str = "xss.it.Jux.Toolkit";

    /// PKEY_AppUserModel_ID = {9F4C2855-9F79-4B39-A8D0-E1D42DE1D5F3}, 5
    const PKEY_APPUSERMODEL_ID: PROPERTYKEY = PROPERTYKEY {
        fmtid: GUID::from_u128(0x9F4C2855_9F79_4B39_A8D0_E1D42DE1D5F3u128),
        pid: 5,
    };

    /// Ensures the AUMID shortcut is registered exactly once per process.
    static AUMID_INIT: Once = Once::new();

    /// Encode a Rust string into a null-terminated UTF-16 vector.
    fn to_wide(s: &str) -> Vec<u16> {
        s.encode_utf16().chain(std::iter::once(0)).collect()
    }

    /// Returns the Start Menu Programs folder path.
    fn start_menu_path() -> Option<PathBuf> {
        dirs_next::data_dir().map(|d| {
            d.join("Microsoft")
                .join("Windows")
                .join("Start Menu")
                .join("Programs")
        })
    }

    /// Persistent path for the app icon used by the Start Menu shortcut.
    fn app_icon_path() -> PathBuf {
        let dir = dirs_next::data_dir()
            .unwrap_or_else(std::env::temp_dir)
            .join("JuxToolkit");
        let _ = std::fs::create_dir_all(&dir);
        dir.join("app-icon.ico")
    }

    /// Creates a Start Menu shortcut with the Jux AUMID and app icon.
    fn ensure_aumid_registered(app_name: &str, icon_data: Option<&[u8]>) {
        AUMID_INIT.call_once(|| {
            if let Err(e) = create_aumid_shortcut(app_name, icon_data) {
                log::warn!("Failed to create AUMID shortcut: {e}");
            }
        });
    }

    /// Creates the .lnk file with AUMID property and icon via COM.
    fn create_aumid_shortcut(app_name: &str, icon_data: Option<&[u8]>) -> Result<(), String> {
        let start_menu = start_menu_path()
            .ok_or("could not determine Start Menu path")?;
        let lnk_path = start_menu.join(format!("{app_name}.lnk"));

        // If the shortcut already exists, skip creation
        if lnk_path.exists() {
            return Ok(());
        }

        std::fs::create_dir_all(&start_menu)
            .map_err(|e| format!("failed to create Start Menu dir: {e}"))?;

        let exe_path = std::env::current_exe()
            .map_err(|e| format!("failed to get current exe: {e}"))?;

        unsafe {
            let _ = CoInitializeEx(None, COINIT_APARTMENTTHREADED);

            // Create and configure the shell link
            let shell_link: IShellLinkW =
                CoCreateInstance(&ShellLink, None, CLSCTX_INPROC_SERVER)
                    .map_err(|e| format!("CoCreateInstance failed: {e}"))?;

            let exe_wide = to_wide(&exe_path.to_string_lossy());
            shell_link
                .SetPath(PCWSTR(exe_wide.as_ptr()))
                .map_err(|e| format!("SetPath failed: {e}"))?;

            // Write icon data to a persistent file and set it on the shortcut
            if let Some(data) = icon_data {
                let ico_path = app_icon_path();
                std::fs::write(&ico_path, data)
                    .map_err(|e| format!("failed to write app icon: {e}"))?;
                let ico_wide = to_wide(&ico_path.to_string_lossy());
                shell_link
                    .SetIconLocation(PCWSTR(ico_wide.as_ptr()), 0)
                    .map_err(|e| format!("SetIconLocation failed: {e}"))?;
            }

            // Save via IPersistFile
            let persist_file: IPersistFile = shell_link
                .cast()
                .map_err(|e| format!("cast to IPersistFile failed: {e}"))?;

            let lnk_wide = to_wide(&lnk_path.to_string_lossy());
            persist_file
                .Save(PCWSTR(lnk_wide.as_ptr()), true)
                .map_err(|e| format!("Save failed: {e}"))?;

            // Set the AUMID property on the saved shortcut
            let store: IPropertyStore = SHGetPropertyStoreFromParsingName(
                PCWSTR(lnk_wide.as_ptr()),
                None,
                GPS_READWRITE,
            )
            .map_err(|e| format!("SHGetPropertyStoreFromParsingName failed: {e}"))?;

            let aumid_hstring = HSTRING::from(JUX_AUMID);
            let aumid_variant: PROPVARIANT = InitPropVariantFromStringAsVector(
                PCWSTR(aumid_hstring.as_ptr()),
            )
            .map_err(|e| format!("InitPropVariantFromString failed: {e}"))?;

            store
                .SetValue(&PKEY_APPUSERMODEL_ID, &aumid_variant)
                .map_err(|e| format!("SetValue(AUMID) failed: {e}"))?;
            store
                .Commit()
                .map_err(|e| format!("Commit failed: {e}"))?;
        }

        Ok(())
    }

    /// Show a toast notification using WinRT with our registered AUMID.
    pub(super) fn show_notification(
        app_name: &str,
        title: &str,
        body: &str,
        _notif_type: u32,
        sound_name: Option<&str>,
        icon_path: Option<&str>,
        app_icon_data: Option<&[u8]>,
    ) -> Result<(), String> {
        ensure_aumid_registered(app_name, app_icon_data);

        let mut toast = Toast::new(JUX_AUMID)
            .title(title)
            .text1(body);

        // Sound
        if let Some(name) = sound_name {
            let sound = std::str::FromStr::from_str(name).ok();
            toast = toast.sound(sound);
        } else {
            toast = toast.sound(None);
        }

        // Icon (inline image)
        if let Some(path) = icon_path {
            toast = toast.image(std::path::Path::new(path), "");
        }

        toast
            .show()
            .map_err(|e| format!("toast notification failed: {e:?}"))
    }
}

// ── macOS / Linux implementation ───────────────────────────────────

#[cfg(not(target_os = "windows"))]
mod unix {
    use notify_rust::Notification;

    /// Show a notification using notify-rust (macOS / Linux).
    pub(super) fn show_notification(
        app_name: &str,
        title: &str,
        body: &str,
        notif_type: u32,
        sound_name: Option<&str>,
        icon_path: Option<&str>,
    ) -> Result<(), String> {
        let mut notif = Notification::new();
        notif.summary(title).body(body).appname(app_name);

        #[cfg(target_os = "linux")]
        {
            use notify_rust::Urgency;
            notif.urgency(match notif_type {
                1 => Urgency::Normal,
                2 => Urgency::Critical,
                _ => Urgency::Low,
            });
        }

        #[cfg(not(target_os = "linux"))]
        let _ = notif_type;

        if let Some(name) = sound_name {
            notif.sound_name(name);
        }

        if let Some(path) = icon_path {
            notif.icon(path);
        }

        notif
            .show()
            .map_err(|e| format!("failed to show notification: {e}"))?;

        Ok(())
    }
}

// ── FFI entry point ────────────────────────────────────────────────

/// Show an OS notification.
///
/// - `app_name`: application name (UTF-8, must not be null).
/// - `title`: notification title (UTF-8, must not be null).
/// - `body`: notification body text (UTF-8, must not be null).
/// - `notif_type`: notification type (0 = info, 1 = warning, 2 = error).
/// - `sound_name`: sound name (UTF-8), or null for silent.
/// - `icon_data`: pointer to image bytes (PNG/JPEG) for the notification body, or null.
/// - `icon_len`: length of the icon data in bytes.
/// - `app_icon_data`: pointer to ICO bytes for the app identity icon, or null.
/// - `app_icon_len`: length of the app icon data in bytes.
#[no_mangle]
pub unsafe extern "C" fn jux_notification_show(
    app_name: *const c_char,
    title: *const c_char,
    body: *const c_char,
    notif_type: u32,
    sound_name: *const c_char,
    icon_data: *const u8,
    icon_len: usize,
    app_icon_data: *const u8,
    app_icon_len: usize,
) -> JuxResult {
    ffi_try!({
        if app_name.is_null() {
            return Err("null app_name pointer".to_string());
        }
        if title.is_null() {
            return Err("null title pointer".to_string());
        }
        if body.is_null() {
            return Err("null body pointer".to_string());
        }

        let app_name_str = CStr::from_ptr(app_name)
            .to_str()
            .map_err(|e| format!("invalid app_name: {e}"))?;
        let title_str = CStr::from_ptr(title)
            .to_str()
            .map_err(|e| format!("invalid title: {e}"))?;
        let body_str = CStr::from_ptr(body)
            .to_str()
            .map_err(|e| format!("invalid body: {e}"))?;

        let sound_str = if !sound_name.is_null() {
            Some(CStr::from_ptr(sound_name)
                .to_str()
                .map_err(|e| format!("invalid sound_name: {e}"))?)
        } else {
            None
        };

        // Write notification icon bytes to temp file if provided
        let icon_path = if !icon_data.is_null() && icon_len > 0 {
            let bytes = std::slice::from_raw_parts(icon_data, icon_len);
            Some(write_icon_file(bytes)?)
        } else {
            None
        };
        let icon_path_str = icon_path.as_ref().map(|p| p.to_string_lossy().to_string());

        // App identity icon (ICO) for the notification header
        let app_icon_bytes = if !app_icon_data.is_null() && app_icon_len > 0 {
            Some(std::slice::from_raw_parts(app_icon_data, app_icon_len))
        } else {
            None
        };

        #[cfg(target_os = "windows")]
        win32::show_notification(
            app_name_str,
            title_str,
            body_str,
            notif_type,
            sound_str,
            icon_path_str.as_deref(),
            app_icon_bytes,
        )?;

        #[cfg(not(target_os = "windows"))]
        {
            let _ = app_icon_bytes; // not used on macOS/Linux
            unix::show_notification(
                app_name_str,
                title_str,
                body_str,
                notif_type,
                sound_str,
                icon_path_str.as_deref(),
            )?;
        }

        Ok(())
    })
}

/// Writes icon bytes to a persistent temp file and returns the path.
fn write_icon_file(bytes: &[u8]) -> Result<PathBuf, String> {
    let dir = std::env::temp_dir();
    let name = format!("jux_notif_{}.png", std::process::id());
    let path = dir.join(name);
    let mut file = std::fs::File::create(&path)
        .map_err(|e| format!("failed to create icon temp file: {e}"))?;
    file.write_all(bytes)
        .map_err(|e| format!("failed to write icon temp file: {e}"))?;
    file.flush()
        .map_err(|e| format!("failed to flush icon temp file: {e}"))?;
    Ok(path)
}
