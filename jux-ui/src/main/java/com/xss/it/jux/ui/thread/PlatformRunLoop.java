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

package com.xss.it.jux.ui.thread;

import com.xss.it.jux.core.Platform;

import java.util.Objects;

/**
 * Abstracts posting work to the native event loop.
 *
 * <p>This class provides a clean internal API for scheduling tasks on the
 * platform's UI thread (the thread running the native event loop via
 * {@code tao}/{@code AppKit}/{@code Win32}/{@code GTK}). It delegates to
 * {@link Platform#runLater(Runnable)} for asynchronous dispatch.</p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * // Post a task to the native event loop
 * PlatformRunLoop.post(() -> {
 *     nativeHandle.setTitle("Updated");
 * });
 *
 * // Check if already on the run loop thread
 * if (PlatformRunLoop.isOnRunLoopThread()) {
 *     // Execute directly
 * } else {
 *     PlatformRunLoop.post(() -> { ... });
 * }
 * }</pre>
 *
 * <p>This class is thread-safe and stateless. All methods are static.</p>
 *
 * @author XDSSWAR
 * @since 1.0
 */
public final class PlatformRunLoop {

    /**
     * Private constructor — utility class, not instantiable.
     */
    private PlatformRunLoop() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Posts a task to be executed on the native event loop thread.
     *
     * <p>The task is scheduled asynchronously — this method returns immediately.
     * The task will be executed at some point in the future on the UI thread.
     * Even if called from the UI thread itself, the task is still scheduled
     * (not executed inline) to avoid re-entrancy issues.</p>
     *
     * <p>The task must complete quickly — long-running work should be delegated
     * to a virtual thread. Blocking the native event loop causes the UI to
     * freeze.</p>
     *
     * @param task the task to execute on the event loop thread
     * @throws NullPointerException if {@code task} is {@code null}
     */
    public static void post(Runnable task) {
        Objects.requireNonNull(task, "task must not be null");
        Platform.runLater(task);
    }

    /**
     * Returns {@code true} if the current thread is the native event loop thread.
     *
     * <p>This is equivalent to {@link Platform#isJuxThread()} and can be used
     * to decide whether to execute work directly or schedule it via
     * {@link #post(Runnable)}.</p>
     *
     * @return {@code true} if the calling thread is the event loop thread
     */
    public static boolean isOnRunLoopThread() {
        return Platform.isJuxThread();
    }
}
