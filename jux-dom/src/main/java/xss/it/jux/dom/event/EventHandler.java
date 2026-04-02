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
 * Functional interface for handling events of a specific type.
 *
 * <p>Implementations receive a single event object and may inspect it,
 * act on it, or {@linkplain Event#consume() consume} it to stop further
 * propagation.</p>
 *
 * <p>This interface is designed for use with lambda expressions:</p>
 * <pre>{@code
 * EventHandler<MouseEvent> handler = event -> {
 *     System.out.println("Clicked at: " + event.getClientX() + ", " + event.getClientY());
 * };
 * }</pre>
 *
 * @param <T> the type of event this handler accepts
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@FunctionalInterface
public interface EventHandler<T extends Event> {

    /**
     * Handles the given event.
     *
     * @param event the event to handle; never {@code null}
     */
    void handle(T event);
}
