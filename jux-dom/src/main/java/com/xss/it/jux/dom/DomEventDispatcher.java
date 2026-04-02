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

package com.xss.it.jux.dom;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import xss.it.jux.dom.event.DomEvent;
import xss.it.jux.dom.event.EventHandler;
import xss.it.jux.dom.event.EventType;

/**
 * Routes incoming DOM event IPC calls to the correct Java handler.
 *
 * <p>Handlers are dispatched on a virtual thread from the worker pool, never
 * on the IPC callback thread. This ensures that handler code can safely perform
 * blocking operations (such as DOM reads) without deadlocking the IPC channel.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
final class DomEventDispatcher {

    /**
     * Logger for reporting handler exceptions.
     */
    private static final System.Logger LOG =
            System.getLogger(DomEventDispatcher.class.getName());

    /**
     * Internal record that pairs a handler with its event type for dispatch.
     *
     * @param handler   the event handler
     * @param eventType the event type this handler is registered for
     */
    private record HandlerEntry(
            EventHandler<? super DomEvent> handler,
            EventType<? extends DomEvent> eventType
    ) {}

    /**
     * Map of listener IDs to their handler entries.
     */
    private final Map<String, HandlerEntry> handlers = new ConcurrentHashMap<>();

    /**
     * Virtual thread executor used to dispatch event handlers off the IPC thread.
     */
    private final ExecutorService workers = Executors.newVirtualThreadPerTaskExecutor();

    /**
     * Creates a new {@code DomEventDispatcher} instance.
     */
    DomEventDispatcher() {}

    /**
     * Registers an event handler for the given listener ID.
     *
     * @param listenerId the unique listener identifier
     * @param handler    the event handler to invoke when the event fires
     * @param type       the event type this handler is registered for
     */
    void register(String listenerId, EventHandler<? super DomEvent> handler,
                  EventType<? extends DomEvent> type) {
        handlers.put(listenerId, new HandlerEntry(handler, type));
    }

    /**
     * Unregisters the event handler associated with the given listener ID.
     *
     * @param listenerId the unique listener identifier to remove
     */
    void unregister(String listenerId) {
        handlers.remove(listenerId);
    }

    /**
     * Dispatches a DOM event to the handler registered for the given listener ID.
     *
     * <p>The handler is executed on a virtual thread from the worker pool.
     * This method returns immediately. If no handler is registered for the
     * given listener ID, the event is silently dropped.</p>
     *
     * @param listenerId the listener ID that identifies the target handler
     * @param event      the DOM event to dispatch
     */
    void dispatch(String listenerId, DomEvent event) {
        var entry = handlers.get(listenerId);
        if (entry == null) return;

        workers.submit(() -> {
            try {
                entry.handler().handle(event);
            } catch (Throwable ex) {
                LOG.log(System.Logger.Level.WARNING,
                        "DOM event handler threw for listener " + listenerId, ex);
            }
        });
    }

    /**
     * Returns the number of registered handlers. Intended for testing.
     *
     * @return the number of currently registered handlers
     */
    int registeredCount() {
        return handlers.size();
    }

    /**
     * Clears all registered handlers. Used during window close cleanup.
     */
    void clear() {
        handlers.clear();
    }
}
