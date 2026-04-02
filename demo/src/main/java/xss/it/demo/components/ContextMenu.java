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

package xss.it.demo.components;

import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.event.MouseEvent;

import java.util.Objects;

/**
 * A reusable context menu controller that binds to an existing HTML element
 * by ID. Handles showing, hiding, viewport-aware positioning, and
 * auto-dismiss on outside click.
 *
 * <p>The HTML element must already exist in the DOM (defined in an HTML file).
 * This class uses only DOM write operations (addClass, removeClass, setStyle,
 * setAttribute) — no raw JS, no synchronous DOM reads.</p>
 *
 * <p>Menu items inside the element are wired up via {@link #onItem(String, Runnable)}
 * which registers a click handler on the item by ID.</p>
 *
 * <p>Viewport-aware positioning is handled by the global {@code __juxCtxShow(id, x, y)}
 * function defined in {@code index.html}, which measures the menu and clamps
 * coordinates to stay within the visible area.</p>
 *
 * <p>Usage:</p>
 * <pre>{@code
 * ContextMenu menu = new ContextMenu(document, "ctx-menu");
 * menu.onItem("ctx-copy", () -> doCopy());
 * menu.onItem("ctx-paste", () -> doPaste());
 * menu.attachTo(document.select("body"));
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
public class ContextMenu {

    /** The document this menu lives in. */
    private final Document document;

    /** The root menu element ID. */
    private final String menuId;

    /** The root menu element. */
    private final Element menuElement;

    /**
     * Creates a context menu controller bound to an existing HTML element.
     *
     * @param document the document
     * @param menuId   the ID of the menu element in the DOM
     */
    public ContextMenu(Document document, String menuId) {
        this.document = Objects.requireNonNull(document, "document");
        this.menuId = Objects.requireNonNull(menuId, "menuId");
        this.menuElement = document.byId(menuId);
    }

    /**
     * Registers a click handler on a menu item by ID.
     * The menu is automatically hidden when the item is clicked.
     *
     * @param itemId the ID of the menu item element
     * @param action the action to run when clicked
     * @return this menu for fluent chaining
     */
    public ContextMenu onItem(String itemId, Runnable action) {
        Objects.requireNonNull(itemId, "itemId");
        Objects.requireNonNull(action, "action");
        document.byId(itemId).addEventHandler(MouseEvent.CLICK, e -> {
            hide();
            action.run();
        });
        return this;
    }

    /**
     * Attaches this context menu to a target element. Right-clicking the
     * target will show the menu at the cursor position, clamped to the
     * viewport bounds.
     *
     * <p>Also registers a global click handler to auto-dismiss the menu
     * when clicking anywhere else.</p>
     *
     * @param target the element to attach to (e.g., {@code document.select("body")})
     * @return this menu for fluent chaining
     */
    public ContextMenu attachTo(Element target) {
        Objects.requireNonNull(target, "target");

        // Show on right-click with viewport-clamped positioning
        target.addEventHandler(MouseEvent.CONTEXTMENU, e -> {
            show(e.getClientX(), e.getClientY());
        });

        // Dismiss on left-click anywhere
        target.addEventHandler(MouseEvent.CLICK, e -> hide());

        return this;
    }

    /**
     * Shows the context menu at the given coordinates, clamped to stay
     * within the viewport. Uses the global {@code __juxCtxShow} function
     * defined in the HTML page for viewport-aware positioning.
     *
     * @param x the x coordinate (clientX from the mouse event)
     * @param y the y coordinate (clientY from the mouse event)
     */
    public void show(double x, double y) {
        // Call the global positioning function defined in index.html
        // which measures the menu and clamps to viewport
        document.executeScript("__juxCtxShow('" + menuId + "'," + x + "," + y + ")");
    }

    /**
     * Hides the context menu.
     */
    public void hide() {
        menuElement.addClass("hidden");
    }
}
