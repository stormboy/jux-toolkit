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
 * JavaFX-style event system for DOM interactions. Provides a typed event hierarchy
 * rooted at {@link xss.it.jux.dom.event.Event} with {@link xss.it.jux.dom.event.EventType}
 * for type-safe dispatch. Includes {@link xss.it.jux.dom.event.MouseEvent},
 * {@link xss.it.jux.dom.event.KeyEvent}, {@link xss.it.jux.dom.event.InputEvent},
 * {@link xss.it.jux.dom.event.FocusEvent}, {@link xss.it.jux.dom.event.ScrollEvent},
 * and {@link xss.it.jux.dom.event.DragEvent}. Handlers are registered via
 * {@link xss.it.jux.dom.event.EventHandler} and removed via
 * {@link xss.it.jux.dom.event.EventRegistration}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
package xss.it.jux.dom.event;
