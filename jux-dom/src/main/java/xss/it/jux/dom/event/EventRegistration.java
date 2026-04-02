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

package xss.it.jux.dom.event;

/**
 * A removal token returned when an event handler is registered.
 *
 * <p>Calling {@link #remove()} unregisters the associated handler so that
 * it will no longer receive events. This allows callers to manage handler
 * lifecycles without needing to retain a reference to the handler itself.</p>
 *
 * <p>Example usage:</p>
 * <pre>{@code
 * EventRegistration reg = element.addEventHandler(MouseEvent.CLICK, e -> { ... });
 * // Later, when the handler is no longer needed:
 * reg.remove();
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface EventRegistration {

    /**
     * Removes the associated event handler. After this method returns,
     * the handler will no longer be invoked for matching events.
     *
     * <p>Calling this method more than once has no additional effect.</p>
     */
    void remove();
}
