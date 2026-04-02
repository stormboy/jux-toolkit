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

package com.xss.it.jux.ui.handle;

import com.xss.it.jux.ui.BaseWindow;

import java.util.function.BiConsumer;

/**
 * Internal bridge that allows the framework to inject a {@link WindowHandle}
 * into a {@link BaseWindow} subclass without exposing {@code initHandle} as
 * a public method.
 *
 * <p>The initializer function is installed once by {@link BaseWindow} during
 * class initialization. External code cannot call it because this class
 * lives in a non-exported package.</p>
 *
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 */
public final class WindowInitializer {

    private static volatile BiConsumer<BaseWindow, WindowHandle> initializer;

    private WindowInitializer() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Installs the initializer function. Called once from {@link BaseWindow}'s
     * static initializer.
     *
     * @param fn the function that injects a WindowHandle into a BaseWindow
     */
    public static void setInitializer(BiConsumer<BaseWindow, WindowHandle> fn) {
        if (initializer != null) {
            throw new IllegalStateException("WindowInitializer already initialized");
        }
        initializer = fn;
    }

    /**
     * Injects the native window handle into the given window.
     *
     * @param window the window to initialize
     * @param handle the native window handle
     * @throws IllegalStateException if the initializer has not been installed
     */
    public static void initHandle(BaseWindow window, WindowHandle handle) {
        BiConsumer<BaseWindow, WindowHandle> fn = initializer;
        if (fn == null) {
            throw new IllegalStateException("WindowInitializer not initialized");
        }
        fn.accept(window, handle);
    }
}
