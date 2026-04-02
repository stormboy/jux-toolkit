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

import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry mapping webview native pointers to their owning window's
 * native pointer. Used by the IPC upcall to resolve which window a
 * webview IPC message came from.
 *
 * <p>This class is internal to the {@code jux-ui} module.</p>
 *
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 */
public final class WebViewRegistry {

    /** Map of webview native pointer → owning window native pointer. */
    private static final ConcurrentHashMap<Long, Long> webviewToWindow = new ConcurrentHashMap<>();

    private WebViewRegistry() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Registers a webview-to-window mapping.
     *
     * @param webviewPtr the native webview pointer address
     * @param windowPtr  the native window pointer address
     */
    public static void register(long webviewPtr, long windowPtr) {
        if (webviewPtr != 0) {
            webviewToWindow.put(webviewPtr, windowPtr);
        }
    }

    /**
     * Returns the owning window's native pointer for the given webview.
     *
     * @param webviewPtr the native webview pointer address
     * @return the window pointer, or {@code 0} if not found
     */
    public static long getWindowId(long webviewPtr) {
        Long windowPtr = webviewToWindow.get(webviewPtr);
        return windowPtr != null ? windowPtr : 0L;
    }

    /**
     * Unregisters a webview mapping.
     *
     * @param webviewPtr the native webview pointer address
     */
    public static void unregister(long webviewPtr) {
        webviewToWindow.remove(webviewPtr);
    }
}
