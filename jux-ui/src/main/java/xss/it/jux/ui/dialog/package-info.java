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

/**
 * Dialog support — native file/message dialogs and custom webview dialogs.
 *
 * <ul>
 *   <li>{@link xss.it.jux.ui.dialog.Dialog Dialog&lt;T&gt;} — a custom dialog window
 *       that extends the internal {@code BaseWindow}, with an optional owner
 *       {@link xss.it.jux.ui.gui.Window Window}, a typed result property, and
 *       blocking {@code showAndWait()} support</li>
 *   <li>{@link xss.it.jux.ui.dialog.FileDialogBuilder} — OS-native file open/save dialogs</li>
 *   <li>{@link xss.it.jux.ui.dialog.MessageDialog} — OS-native informational, warning,
 *       error, and confirmation dialogs</li>
 * </ul>
 */
package xss.it.jux.ui.dialog;
