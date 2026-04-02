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

/**
 * Defines the modality type for a {@link Dialog}.
 *
 * <p>Modality determines which windows are blocked from receiving user
 * input while the dialog is showing. The modality type must be set at
 * construction time via the {@link Dialog#Dialog(xss.it.jux.ui.gui.Window, Modality)}
 * constructor and cannot be changed after the dialog has been shown.</p>
 *
 * <h3>Modality types</h3>
 * <ul>
 *   <li>{@link #NONE} — the dialog does not block any window. The user
 *       can interact with both the dialog and other windows freely.</li>
 *   <li>{@link #WINDOW_MODAL} — the dialog blocks input to its owner
 *       window. Other windows in the application remain interactive.
 *       Requires an owner to be set; if no owner is provided, behaves
 *       like {@link #NONE}.</li>
 *   <li>{@link #APPLICATION_MODAL} — the dialog blocks input to all
 *       other windows in the application. Only the dialog itself
 *       accepts user input.</li>
 * </ul>
 *
 * <p>This design mirrors JavaFX's {@code javafx.stage.Modality} enum.</p>
 *
 * @author XDSSWAR
 * Created on 04/01/2026
 * Project: jux-toolkit
 */
public enum Modality {

    /**
     * The dialog does not block any other window. This is the default.
     */
    NONE,

    /**
     * The dialog blocks input to its owner window only. Other windows
     * remain interactive. If no owner is set, this behaves like {@link #NONE}.
     */
    WINDOW_MODAL,

    /**
     * The dialog blocks input to all windows in the application.
     * Only the dialog itself accepts user input.
     */
    APPLICATION_MODAL
}
