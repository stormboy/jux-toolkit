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

package xss.it.jux.ui.tray;

import xss.it.jux.ui.gui.MouseButton;

/**
 * Events dispatched by a {@link TrayIcon} in response to user interaction.
 *
 * <p>This is a sealed interface with two permitted record implementations,
 * each carrying the {@link MouseButton} that triggered the event:</p>
 * <ul>
 *   <li>{@link Click} — fired on a single click of the tray icon</li>
 *   <li>{@link DoubleClick} — fired on a double-click of the tray icon</li>
 * </ul>
 *
 * <h3>Pattern matching example</h3>
 * <pre>{@code
 * tray.setOnEvent(event -> {
 *     switch (event) {
 *         case TrayEvent.DoubleClick dbl
 *             when dbl.button() == MouseButton.LEFT -> showMainWindow();
 *         case TrayEvent.Click click
 *             when click.button() == MouseButton.RIGHT -> { }
 *         default -> { }
 *     }
 * });
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
public sealed interface TrayEvent permits TrayEvent.Click, TrayEvent.DoubleClick {

    /**
     * Returns the mouse button that triggered this event.
     *
     * @return the mouse button
     */
    MouseButton button();

    /**
     * A single click on the tray icon.
     *
     * @param button the mouse button that was clicked
     */
    record Click(MouseButton button) implements TrayEvent {}

    /**
     * A double-click on the tray icon.
     *
     * <p>Typically used to show the main application window.</p>
     *
     * @param button the mouse button that was double-clicked
     */
    record DoubleClick(MouseButton button) implements TrayEvent {}
}
