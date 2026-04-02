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

package xss.it.jux.ui.menu;

import xss.it.jux.dom.DomRect;
import xss.it.jux.ui.gui.Window;

import java.util.Map;
import java.util.Objects;

/**
 * Contextual information about a right-click (context menu) request from the webview.
 *
 * <p>When the user right-clicks inside the webview, the framework captures the
 * cursor position, the target element's bounding rectangle, and any custom
 * data attributes. This record bundles all of that context so that application
 * code can decide which {@link ContextMenu} to display and how to populate it.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * window.setOnContextMenuRequested(request -> {
 *     if ("img".equals(request.elementType())) {
 *         return imageContextMenu;
 *     }
 *     return defaultContextMenu;
 * });
 * }</pre>
 *
 * @param cursorX       the x-coordinate of the cursor at the time of the request
 * @param cursorY       the y-coordinate of the cursor at the time of the request
 * @param elementBounds the bounding rectangle of the right-clicked DOM element
 * @param elementId     the {@code id} attribute of the target element, or empty string if none
 * @param elementType   the lowercase tag name of the target element (e.g., {@code "div"}, {@code "img"})
 * @param data          custom {@code data-*} attributes from the target element as key-value pairs
 * @param window        the window in which the context menu was requested
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
public record ContextMenuRequest(
        double cursorX,
        double cursorY,
        DomRect elementBounds,
        String elementId,
        String elementType,
        Map<String, String> data,
        Window window
) {

    /**
     * Validates that required fields are non-null.
     *
     * @throws NullPointerException if {@code elementBounds}, {@code elementId},
     *                              {@code elementType}, {@code data}, or {@code window} is {@code null}
     */
    public ContextMenuRequest {
        Objects.requireNonNull(elementBounds, "elementBounds must not be null");
        Objects.requireNonNull(elementId, "elementId must not be null");
        Objects.requireNonNull(elementType, "elementType must not be null");
        Objects.requireNonNull(data, "data must not be null");
        Objects.requireNonNull(window, "window must not be null");

        /* Defensive copy to prevent external mutation */
        data = Map.copyOf(data);
    }
}
