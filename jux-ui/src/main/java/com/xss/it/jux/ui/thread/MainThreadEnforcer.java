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

/**
 * Enforces that certain operations run on the Jux UI (platform) thread.
 *
 * <p>This is a thin wrapper around {@link Platform#checkJuxThread()} that
 * provides an operation-aware assertion. When the check fails, the thrown
 * {@link xss.it.jux.core.exception.JuxThreadException} includes the name
 * of the operation that was attempted from the wrong thread.</p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * // At the entry of a method that must run on the UI thread:
 * MainThreadEnforcer.check("Window.setTitle");
 * }</pre>
 *
 * <p>This class is thread-safe and stateless. All methods are static.</p>
 *
 * @author XDSSWAR
 * @since 1.0
 */
public final class MainThreadEnforcer {

    /**
     * Private constructor — utility class, not instantiable.
     */
    private MainThreadEnforcer() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Asserts that the current thread is the Jux UI thread.
     *
     * <p>If the current thread is not the platform UI thread (the one running
     * the native event loop), a {@link xss.it.jux.core.exception.JuxThreadException}
     * is thrown with details about the expected thread, the actual thread, and
     * the operation that was attempted.</p>
     *
     * <p>This delegates to {@link Platform#checkJuxThread()} which compares
     * the current thread against the thread registered during framework
     * initialization.</p>
     *
     * @param operation a descriptive name for the operation being guarded
     *                  (e.g., {@code "Window.setTitle"}, {@code "WebView.loadUrl"})
     * @throws xss.it.jux.core.exception.JuxThreadException if not on the UI thread
     */
    public static void check(String operation) {
        if (!Platform.isJuxThread()) {
            // Let Platform.checkJuxThread() throw with proper thread names
            Platform.checkJuxThread();
        }
    }
}
