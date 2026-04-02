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

package com.xss.it.jux.ui.lifecycle;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages a single JVM shutdown hook for Jux application cleanup.
 *
 * <p>This class ensures that exactly one shutdown hook is registered at a time.
 * When the JVM begins its shutdown sequence, the installed cleanup runnable
 * is executed to release native resources, close windows, and perform
 * orderly shutdown.</p>
 *
 * <p>The hook is installed during application startup via {@link #install(Runnable)}
 * and can be explicitly removed via {@link #remove()} if the application
 * shuts down cleanly before JVM exit.</p>
 *
 * <p>This class is thread-safe. All operations are guarded by the
 * {@link AtomicReference} holding the hook thread.</p>
 *
 * @author XDSSWAR
 * @since 1.0
 */
public final class ShutdownHook {

    /**
     * Logger for shutdown hook events.
     */
    private static final Logger LOG = Logger.getLogger(ShutdownHook.class.getName());

    /**
     * The currently registered shutdown hook thread, or {@code null} if none.
     */
    private static final AtomicReference<Thread> hookRef = new AtomicReference<>(null);

    /**
     * Private constructor — this is a static utility class.
     */
    private ShutdownHook() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Installs a JVM shutdown hook that runs the given cleanup action.
     *
     * <p>If a hook is already installed, it is removed first before the new
     * one is registered. The cleanup runnable should be idempotent — it may
     * be called even if the application has already performed its own cleanup.</p>
     *
     * <p>The cleanup action runs on a dedicated shutdown thread and should
     * complete quickly. It must not call {@link System#exit(int)} or
     * attempt to register another shutdown hook.</p>
     *
     * @param cleanup the cleanup action to run on JVM shutdown
     * @throws NullPointerException if {@code cleanup} is {@code null}
     */
    public static void install(Runnable cleanup) {
        Objects.requireNonNull(cleanup, "cleanup must not be null");

        // Remove any existing hook first
        remove();

        Thread hook = new Thread(() -> {
            try {
                cleanup.run();
            } catch (Exception e) {
                LOG.log(Level.WARNING, "Exception during shutdown hook execution", e);
            }
        }, "jux-shutdown-hook");

        hookRef.set(hook);

        try {
            Runtime.getRuntime().addShutdownHook(hook);
            LOG.fine("Jux shutdown hook installed");
        } catch (IllegalStateException e) {
            // JVM is already shutting down — cannot register hook
            hookRef.set(null);
            LOG.log(Level.FINE, "Could not install shutdown hook — JVM already shutting down", e);
        }
    }

    /**
     * Removes the currently installed shutdown hook, if any.
     *
     * <p>This should be called when the application shuts down cleanly
     * to avoid running the hook unnecessarily during JVM exit. If no
     * hook is installed, this method is a no-op.</p>
     */
    public static void remove() {
        Thread existing = hookRef.getAndSet(null);
        if (existing != null) {
            try {
                Runtime.getRuntime().removeShutdownHook(existing);
                LOG.fine("Jux shutdown hook removed");
            } catch (IllegalStateException e) {
                // JVM is already shutting down — hook cannot be removed
                LOG.log(Level.FINE, "Could not remove shutdown hook — JVM already shutting down", e);
            }
        }
    }

    /**
     * Returns {@code true} if a shutdown hook is currently installed.
     *
     * @return {@code true} if a hook is registered, {@code false} otherwise
     */
    public static boolean isInstalled() {
        return hookRef.get() != null;
    }
}
