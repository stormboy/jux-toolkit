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

package xss.it.jux.robot;

/**
 * Callback interface for global hotkey events.
 *
 * <p>Implementations are invoked on a <strong>virtual thread</strong>, not the
 * platform/UI thread. If you need to update the UI in response to a hotkey,
 * use {@code Platform.runLater()} to dispatch to the main thread.</p>
 *
 * <h2>Example</h2>
 * <pre>{@code
 * GlobalHotkey hotkey = GlobalHotkey.register(
 *         KeyCode.X, () -> System.out.println("Alt+X pressed!"), Modifier.ALT);
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 04/02/2026
 * Project: jux-toolkit
 * @see GlobalHotkey
 */
@FunctionalInterface
public interface HotkeyListener {

    /**
     * Called when the registered hotkey combination is pressed.
     *
     * <p>This method is invoked on a virtual thread. Implementations should
     * be reasonably fast to avoid blocking hotkey dispatch for other
     * registered hotkeys.</p>
     */
    void onHotkeyPressed();
}
