// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Keeps the title bar text at its normal size when `GDK_DPI_SCALE` is set.
//!
//! `GDK_DPI_SCALE` is the usual way to zoom a WebKitGTK page: WebKitGTK zooms the whole page by it. But GTK scales
//! all of the app's text by it, including the window title, which GTK draws itself on Wayland (on X11 the window
//! manager draws the title, so it is not scaled). This adds a style rule, above the theme but below the user's own
//! gtk.css, that enlarges the title by the inverse of the scale: at 0.5 the title is drawn at 200% of its scaled
//! size, which is its normal size.
//!
//! Set `JUX_SCALE_TITLE_BAR=1` (or `true`) to leave the title scaled with everything else.

/// Turns the rule off when set to `1` or `true`.
pub const SCALE_TITLE_BAR_ENV: &str = "JUX_SCALE_TITLE_BAR";

/// GTK's DPI scale as GTK reads it: a positive number, else none (which GTK treats as 1).
pub fn dpi_scale(env: Option<&str>) -> Option<f64> {
    let scale: f64 = env?.trim().parse().ok()?;
    (scale.is_finite() && scale > 0.0).then_some(scale)
}

/// Whether `JUX_SCALE_TITLE_BAR` asks for the title to be scaled with everything else.
pub fn scale_title_bar(env: Option<&str>) -> bool {
    matches!(env.map(str::trim), Some(v) if v == "1" || v.eq_ignore_ascii_case("true"))
}

/// The CSS that undoes the DPI scale on the title bar's labels, or none if there is nothing to undo.
pub fn css(dpi_scale: f64) -> Option<String> {
    if (dpi_scale - 1.0).abs() < 1e-9 {
        return None;
    }
    Some(format!(
        ".titlebar .title, .titlebar .subtitle {{ font-size: {:.4}%; }}",
        100.0 / dpi_scale
    ))
}

/// Adds the rule for every window of the app. Call on the GTK thread, once GTK has started.
#[cfg(any(target_os = "linux", target_os = "freebsd", target_os = "openbsd"))]
pub fn keep_title_unscaled() {
    use gtk::prelude::*;

    if scale_title_bar(std::env::var(SCALE_TITLE_BAR_ENV).ok().as_deref()) {
        return;
    }
    let Some(css) = dpi_scale(std::env::var("GDK_DPI_SCALE").ok().as_deref()).and_then(css) else {
        return;
    };
    let Some(screen) = gtk::gdk::Screen::default() else {
        return;
    };
    let provider = gtk::CssProvider::new();
    if let Err(e) = provider.load_from_data(css.as_bytes()) {
        eprintln!("[jux] could not keep the title bar unscaled: {e}");
        return;
    }
    gtk::StyleContext::add_provider_for_screen(
        &screen,
        &provider,
        gtk::STYLE_PROVIDER_PRIORITY_APPLICATION,
    );
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn reads_the_dpi_scale_as_gtk_does() {
        assert_eq!(dpi_scale(None), None);
        assert_eq!(dpi_scale(Some("lots")), None);
        assert_eq!(dpi_scale(Some("-2")), None);
        assert_eq!(dpi_scale(Some(" 0.5 ")), Some(0.5));
    }

    #[test]
    fn enlarges_the_title_by_the_inverse_of_the_scale() {
        assert_eq!(css(1.0), None);
        assert_eq!(
            css(0.5).unwrap(),
            ".titlebar .title, .titlebar .subtitle { font-size: 200.0000%; }"
        );
        assert!(css(0.75).unwrap().contains("133.3333%"));
    }

    #[test]
    fn can_be_turned_off() {
        assert!(!scale_title_bar(None));
        assert!(!scale_title_bar(Some("0")));
        assert!(scale_title_bar(Some("1")));
        assert!(scale_title_bar(Some("TRUE")));
    }
}
