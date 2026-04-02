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
 * Animation and transition utilities for the Jux toolkit.
 *
 * <p>This package provides JavaFX-style timed transitions for scheduling
 * delayed actions on the UI thread. All callbacks are dispatched via
 * {@link xss.it.jux.ui.Platform#runLater(Runnable)}.</p>
 *
 * <h3>Key classes</h3>
 * <ul>
 *   <li>{@link xss.it.jux.ui.animation.PauseTransition} — waits for a
 *       duration, then executes an action on the UI thread</li>
 * </ul>
 */
package xss.it.jux.ui.animation;
