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
package com.xss.it.jux.ui;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Runs one window's native events in the order the event loop sent them, off the event loop thread.
 *
 * <p>{@link #submit} never blocks: it queues the event and, if no thread is draining this queue, starts a virtual
 * thread that runs the queued events one after another until the queue is empty. Each window has its own queue, so a
 * slow handler in one window holds up only that window's later events, never another window's or the event loop.</p>
 */
final class NativeEventQueue {

    private final Queue<Runnable> events = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean draining = new AtomicBoolean();
    private final String name;

    NativeEventQueue(String name) {
        this.name = name;
    }

    /** Queues an event to run after every event queued before it. Safe to call from any thread. */
    void submit(Runnable event) {
        events.add(event);
        if (draining.compareAndSet(false, true)) {
            Thread.ofVirtual().name(name).start(this::drain);
        }
    }

    private void drain() {
        do {
            for (Runnable event; (event = events.poll()) != null; ) {
                try {
                    event.run();
                } catch (Throwable t) {
                    // Report it as an uncaught exception would be, and carry on with the next event.
                    Thread current = Thread.currentThread();
                    current.getUncaughtExceptionHandler().uncaughtException(current, t);
                }
            }
            draining.set(false);
            // An event queued after the last poll but before draining was cleared found draining still set and
            // started no thread: take it on here, unless a new drainer already has.
        } while (!events.isEmpty() && draining.compareAndSet(false, true));
    }
}
