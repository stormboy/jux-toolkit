/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 *
 * Jux Toolkit is dual-licensed:
 *   - AGPL-3.0 for open-source use (see LICENSE)
 *   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
 *
 * Unless you have a commercial license, you must comply with the AGPL-3.0.
 */

package xss.it.jux.ui.dialog;

import com.xss.it.jux.ui.ffi.JuxLib;
import xss.it.jux.ui.gui.Window;

import java.lang.foreign.MemorySegment;
import java.util.Objects;

/**
 * Static utility for showing native message dialogs.
 *
 * <p>Provides informational, warning, error, and confirmation dialogs backed by
 * the OS-native dialog system (e.g., Win32 MessageBox, macOS NSAlert, GTK dialog).</p>
 *
 * <p>All methods block the calling thread until the user dismisses the dialog.
 * Use from a virtual thread to avoid blocking platform threads.</p>
 *
 * <p>Example usage:
 * <pre>{@code
 * MessageDialog.info("Welcome", "Application started successfully.");
 * MessageDialog.warning("Low Disk Space", "Less than 100 MB remaining.");
 * MessageDialog.error("Fatal Error", "Could not connect to database.");
 *
 * boolean proceed = MessageDialog.confirm("Delete File", "Are you sure?");
 * if (proceed) {
 *     // user confirmed
 * }
 * }</pre>
 *
 * @author XDSSWAR
 * @since 1.0
 */
public final class MessageDialog {

    /** Dialog type constant for informational dialogs. */
    private static final int TYPE_INFO = 0;

    /** Dialog type constant for warning dialogs. */
    private static final int TYPE_WARNING = 1;

    /** Dialog type constant for error dialogs. */
    private static final int TYPE_ERROR = 2;

    /** Dialog type constant for confirmation dialogs. */
    private static final int TYPE_CONFIRM = 3;

    /** Native return value indicating the user confirmed (OK/Yes). */
    private static final int RESULT_OK = 0;

    /**
     * Private constructor — this is a static utility class.
     */
    private MessageDialog() {
        // No instantiation
    }

    // ── No-owner convenience methods ──────────────────────────

    /**
     * Shows an informational message dialog with no owner window.
     *
     * @param title the dialog title
     * @param body  the dialog body text
     * @throws NullPointerException if {@code title} or {@code body} is {@code null}
     */
    public static void info(String title, String body) {
        info(null, title, body);
    }

    /**
     * Shows a warning message dialog with no owner window.
     *
     * @param title the dialog title
     * @param body  the dialog body text
     * @throws NullPointerException if {@code title} or {@code body} is {@code null}
     */
    public static void warning(String title, String body) {
        warning(null, title, body);
    }

    /**
     * Shows an error message dialog with no owner window.
     *
     * @param title the dialog title
     * @param body  the dialog body text
     * @throws NullPointerException if {@code title} or {@code body} is {@code null}
     */
    public static void error(String title, String body) {
        error(null, title, body);
    }

    /**
     * Shows a confirmation dialog with no owner window.
     *
     * @param title the dialog title
     * @param body  the dialog body text
     * @return {@code true} if the user confirmed (OK/Yes), {@code false} otherwise
     * @throws NullPointerException if {@code title} or {@code body} is {@code null}
     */
    public static boolean confirm(String title, String body) {
        return confirm(null, title, body);
    }

    // ── Owner-aware methods ─────────────────────────────────────

    /**
     * Shows an informational message dialog owned by the given window.
     *
     * <p>When an owner is specified, the dialog appears as a modal child of
     * that window on platforms that support it.</p>
     *
     * @param owner the owner window (may be {@code null} for no owner)
     * @param title the dialog title
     * @param body  the dialog body text
     * @throws NullPointerException if {@code title} or {@code body} is {@code null}
     */
    public static void info(Window owner, String title, String body) {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(body, "body");
        JuxLib.jux_dialog_message(ownerSegment(owner), title, body, TYPE_INFO);
    }

    /**
     * Shows a warning message dialog owned by the given window.
     *
     * @param owner the owner window (may be {@code null} for no owner)
     * @param title the dialog title
     * @param body  the dialog body text
     * @throws NullPointerException if {@code title} or {@code body} is {@code null}
     */
    public static void warning(Window owner, String title, String body) {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(body, "body");
        JuxLib.jux_dialog_message(ownerSegment(owner), title, body, TYPE_WARNING);
    }

    /**
     * Shows an error message dialog owned by the given window.
     *
     * @param owner the owner window (may be {@code null} for no owner)
     * @param title the dialog title
     * @param body  the dialog body text
     * @throws NullPointerException if {@code title} or {@code body} is {@code null}
     */
    public static void error(Window owner, String title, String body) {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(body, "body");
        JuxLib.jux_dialog_message(ownerSegment(owner), title, body, TYPE_ERROR);
    }

    /**
     * Shows a confirmation dialog owned by the given window.
     *
     * @param owner the owner window (may be {@code null} for no owner)
     * @param title the dialog title
     * @param body  the dialog body text
     * @return {@code true} if the user confirmed (OK/Yes), {@code false} otherwise
     * @throws NullPointerException if {@code title} or {@code body} is {@code null}
     */
    public static boolean confirm(Window owner, String title, String body) {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(body, "body");
        int result = JuxLib.jux_dialog_message(ownerSegment(owner), title, body, TYPE_CONFIRM);
        return result == RESULT_OK;
    }

    /**
     * Extracts the native window segment from a Window, or returns {@code null}.
     *
     * @param owner the owner window (may be {@code null})
     * @return the native segment, or {@code null}
     */
    private static MemorySegment ownerSegment(Window owner) {
        return com.xss.it.jux.ui.handle.WindowAccessor.getNativeSegment(owner);
    }
}
