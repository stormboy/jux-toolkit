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

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import xss.it.jux.dom.event.DomEvent;
import xss.it.jux.dom.event.EventHandler;
import xss.it.jux.dom.event.EventType;

/**
 * Tracks event listener registrations, mapping listener IDs to their metadata
 * for cleanup and lifecycle management.
 *
 * <p>Provides lookup by listener ID and by CSS selector, enabling both
 * individual removal and bulk removal of all listeners for a given element.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
final class ListenerRegistry {

    /**
     * Metadata for a single event listener registration.
     *
     * @param listenerId the unique listener identifier
     * @param selector   the CSS selector the listener is bound to
     * @param eventType  the event type the listener handles
     */
    record Registration(
            String listenerId,
            String selector,
            EventType<?> eventType
    ) {}

    /**
     * Map of listener IDs to their registration metadata.
     */
    private final ConcurrentHashMap<String, Registration> byListenerId =
            new ConcurrentHashMap<>();

    /**
     * Map of CSS selectors to lists of listener IDs registered for that selector.
     */
    private final ConcurrentHashMap<String, List<String>> bySelector =
            new ConcurrentHashMap<>();

    /**
     * The event dispatcher that this registry delegates handler storage to.
     */
    private final DomEventDispatcher dispatcher;

    /**
     * Creates a new {@code ListenerRegistry} with its own {@link DomEventDispatcher}.
     */
    ListenerRegistry() {
        this.dispatcher = new DomEventDispatcher();
    }

    /**
     * Registers a new event listener and returns its unique listener ID.
     *
     * <p>The handler is registered in both the {@link DomEventDispatcher} and this
     * registry for later lookup and cleanup.</p>
     *
     * @param selector the CSS selector to listen on
     * @param type     the event type to listen for
     * @param handler  the handler to invoke when the event fires
     * @return the unique listener ID assigned to this registration
     */
    @SuppressWarnings("unchecked")
    String register(String selector, EventType<?> type, EventHandler<?> handler) {
        String listenerId = UUID.randomUUID().toString();

        Registration reg = new Registration(listenerId, selector, type);
        byListenerId.put(listenerId, reg);
        bySelector.computeIfAbsent(selector, _ -> new CopyOnWriteArrayList<>()).add(listenerId);

        dispatcher.register(listenerId,
                (EventHandler<? super DomEvent>) handler,
                (EventType<? extends DomEvent>) type);

        return listenerId;
    }

    /**
     * Unregisters a single event listener by its listener ID.
     *
     * <p>Removes the handler from both the {@link DomEventDispatcher} and this
     * registry.</p>
     *
     * @param listenerId the unique listener identifier to remove
     */
    void unregister(String listenerId) {
        Registration reg = byListenerId.remove(listenerId);
        if (reg == null) return;

        List<String> ids = bySelector.get(reg.selector());
        if (ids != null) {
            ids.remove(listenerId);
        }
        dispatcher.unregister(listenerId);
    }

    /**
     * Unregisters all event listeners bound to the given CSS selector.
     *
     * @param selector the CSS selector whose listeners should be removed
     */
    void unregisterAll(String selector) {
        List<String> ids = bySelector.remove(selector);
        if (ids == null) return;

        for (String id : ids) {
            byListenerId.remove(id);
            dispatcher.unregister(id);
        }
    }

    /**
     * Returns the total number of registered listeners. Intended for testing.
     *
     * @return the number of active listener registrations
     */
    int count() {
        return byListenerId.size();
    }

    /**
     * Clears all listener registrations. Used during window close cleanup.
     */
    void clear() {
        byListenerId.clear();
        bySelector.clear();
        dispatcher.clear();
    }

    /**
     * Returns the {@link DomEventDispatcher} owned by this registry.
     * Used by {@link DomFactory} to dispatch events to the correct
     * per-document dispatcher.
     *
     * @return the event dispatcher for this registry
     */
    DomEventDispatcher dispatcher() {
        return dispatcher;
    }
}
