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

package xss.it.jux.ui.gui;

import xss.it.jux.ui.gui.events.WindowEvent;

/**
 * Functional interface for handling {@link WindowEvent}s.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@FunctionalInterface
public interface WindowEventHandler {

    /**
     * Called when a window event occurs.
     *
     * @param event the window event
     */
    void handle(WindowEvent event);
}
