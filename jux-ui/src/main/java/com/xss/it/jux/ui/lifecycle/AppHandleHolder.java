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

import com.xss.it.jux.ui.handle.AppHandle;

/**
 * Static holder for the application-wide {@link AppHandle}.
 *
 * <p>Set once during {@link xss.it.jux.ui.Application#launch(String...)} after
 * the native app is created. Used by {@link xss.it.jux.ui.dialog.Dialog} to
 * create native windows at runtime without needing a reference to the
 * application handle.</p>
 *
 * <p>This class lives in a non-exported package — application code cannot
 * access it directly.</p>
 *
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 */
public final class AppHandleHolder {

    /** The singleton app handle, set once during launch. */
    private static volatile AppHandle appHandle;

    private AppHandleHolder() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Stores the application handle. Must be called exactly once during
     * {@link xss.it.jux.ui.Application#launch(String...)}.
     *
     * @param handle the app handle to store; must not be {@code null}
     * @throws IllegalStateException if already set
     */
    public static void set(AppHandle handle) {
        if (appHandle != null) {
            throw new IllegalStateException("AppHandleHolder already initialized");
        }
        appHandle = handle;
    }

    /**
     * Returns the stored application handle.
     *
     * @return the app handle
     * @throws IllegalStateException if not yet initialized (Application not launched)
     */
    public static AppHandle get() {
        AppHandle h = appHandle;
        if (h == null) {
            throw new IllegalStateException(
                "AppHandleHolder not initialized — Application.launch() has not been called");
        }
        return h;
    }

    /**
     * Returns {@code true} if the application handle has been set.
     *
     * @return {@code true} if initialized
     */
    public static boolean isInitialized() {
        return appHandle != null;
    }

    /**
     * Clears the application handle. Called during shutdown to prevent
     * lazy window creation (via {@link xss.it.jux.ui.gui.Window#ensureAlive()})
     * after the native event loop has been signaled to exit.
     */
    public static void clear() {
        appHandle = null;
    }
}
