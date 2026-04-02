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
import com.xss.it.jux.ui.ipc.MessageDispatcher;

import java.lang.foreign.MemorySegment;
import java.util.function.Function;

/**
 * Internal bridge that provides access to {@link BaseWindow} internals
 * without exposing them in the public API. Used by framework-internal
 * classes (dialogs, menus, upcall registry) that need the native segment
 * or hit-test callback.
 *
 * <p>The accessor functions are installed once by {@link BaseWindow} during
 * class initialization. External code cannot call them because this
 * class lives in a non-exported package.</p>
 *
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 */
public final class WindowAccessor {

    /** Extracts the native window segment from a BaseWindow. */
    private static volatile Function<BaseWindow, MemorySegment> segmentAccessor;

    /** Invokes hit-test on a BaseWindow. */
    private static volatile HitTestFunction hitTestAccessor;

    /** Extracts the MessageDispatcher from a BaseWindow. */
    private static volatile Function<BaseWindow, MessageDispatcher> messageDispatcherAccessor;

    private WindowAccessor() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Functional interface for the hit-test callback.
     */
    @FunctionalInterface
    public interface HitTestFunction {
        /**
         * Performs a hit-test on the given window.
         *
         * @param window          the window to test
         * @param px              the x-coordinate in DIP
         * @param py              the y-coordinate in DIP
         * @param isOnResizeBorder whether the point is on the resize border
         * @return the hit-test code
         */
        int hitTest(BaseWindow window, double px, double py, boolean isOnResizeBorder);
    }

    /**
     * Installs the native segment accessor. Called once from
     * {@link BaseWindow}'s static initializer.
     *
     * @param fn the function that extracts the native segment from a BaseWindow
     */
    public static void setAccessor(Function<BaseWindow, MemorySegment> fn) {
        if (segmentAccessor != null) {
            throw new IllegalStateException("WindowAccessor already initialized");
        }
        segmentAccessor = fn;
    }

    /**
     * Installs the hit-test accessor. Called once from
     * {@link BaseWindow}'s static initializer.
     *
     * @param fn the function that invokes hit-test on a BaseWindow
     */
    public static void setHitTestAccessor(HitTestFunction fn) {
        if (hitTestAccessor != null) {
            throw new IllegalStateException("HitTest accessor already initialized");
        }
        hitTestAccessor = fn;
    }

    /**
     * Returns the native window handle segment for the given window.
     *
     * @param window the window (any BaseWindow subclass)
     * @return the native segment, or {@code null} if the window is {@code null}
     * @throws IllegalStateException if the accessor has not been installed
     */
    @SuppressWarnings("restricted")
    public static MemorySegment getNativeSegment(BaseWindow window) {
        if (window == null) return null;
        Function<BaseWindow, MemorySegment> fn = segmentAccessor;
        if (fn == null) {
            throw new IllegalStateException("WindowAccessor not initialized");
        }
        return fn.apply(window);
    }

    /**
     * Invokes the hit-test callback on the given window.
     *
     * @param window          the window to test
     * @param px              the x-coordinate in DIP
     * @param py              the y-coordinate in DIP
     * @param isOnResizeBorder whether the point is on the resize border
     * @return the hit-test code
     * @throws IllegalStateException if the accessor has not been installed
     */
    public static int hitTest(BaseWindow window, double px, double py, boolean isOnResizeBorder) {
        HitTestFunction fn = hitTestAccessor;
        if (fn == null) {
            throw new IllegalStateException("HitTest accessor not initialized");
        }
        return fn.hitTest(window, px, py, isOnResizeBorder);
    }

    /**
     * Installs the message dispatcher accessor.
     *
     * @param fn the function that extracts the MessageDispatcher from a BaseWindow
     */
    public static void setMessageDispatcherAccessor(Function<BaseWindow, MessageDispatcher> fn) {
        if (messageDispatcherAccessor != null) {
            throw new IllegalStateException("MessageDispatcher accessor already initialized");
        }
        messageDispatcherAccessor = fn;
    }

    /**
     * Returns the MessageDispatcher for the given window.
     *
     * @param window the window
     * @return the message dispatcher
     */
    public static MessageDispatcher getMessageDispatcher(BaseWindow window) {
        Function<BaseWindow, MessageDispatcher> fn = messageDispatcherAccessor;
        if (fn == null) {
            throw new IllegalStateException("MessageDispatcher accessor not initialized");
        }
        return fn.apply(window);
    }
}
