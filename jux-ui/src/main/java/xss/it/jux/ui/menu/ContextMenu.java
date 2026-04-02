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

import com.xss.it.jux.ui.ffi.JuxLib;
import com.xss.it.jux.ui.handle.MenuHandle;

import java.lang.foreign.MemorySegment;
import java.util.List;

/**
 * A native context menu that can be shown at a specific screen position.
 *
 * <p>{@code ContextMenu} extends {@link Menu} with the ability to pop up
 * at a given coordinate on a window. It inherits all item mutation methods
 * (enable, disable, check, relabel) from its parent.</p>
 *
 * <p>Context menus are built using {@link ContextMenuBuilder}:</p>
 * <pre>{@code
 * ContextMenu menu = new ContextMenuBuilder()
 *     .item("cut", "Cut")
 *     .item("copy", "Copy")
 *     .item("paste", "Paste")
 *     .separator()
 *     .checkItem("bold", "Bold", false)
 *     .build();
 * }</pre>
 *
 * <p>The popup display is typically triggered internally by the framework
 * in response to a right-click event. Application code registers context menus
 * on a {@code Window}, which handles the native popup lifecycle.</p>
 *
 * <h3>Thread safety</h3>
 * <p>Inherits thread-safe close semantics from {@link Menu}. The
 * {@link #popupAt(MemorySegment, int, int)} method must be called from the
 * UI thread (typically via {@code Platform.runLater}).</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 *
 * @see ContextMenuBuilder
 * @see Menu
 */
public final class ContextMenu extends Menu {

    /**
     * Constructs a {@code ContextMenu} wrapping the given native handle.
     *
     * <p>Package-private — context menus are created exclusively through
     * {@link ContextMenuBuilder#build()}.</p>
     *
     * @param handle  the native menu handle
     * @param itemIds the list of item IDs in this menu
     */
    ContextMenu(MenuHandle handle, List<String> itemIds) {
        super(handle, itemIds);
    }

    /**
     * Shows this context menu at the specified coordinates on the given window.
     *
     * <p>This method is package-private because popup display is managed by
     * the framework's internal event handling. Application code should register
     * context menus on a {@code Window} rather than calling this directly.</p>
     *
     * <p>Must be called on the UI thread.</p>
     *
     * @param windowSegment the native window handle as a {@link MemorySegment}
     * @param x             the x-coordinate for the popup position
     * @param y             the y-coordinate for the popup position
     * @throws IllegalStateException if this menu has been closed
     */
    @SuppressWarnings("restricted")
    void popupAt(MemorySegment windowSegment, int x, int y) {
        JuxLib.jux_context_menu_popup(windowSegment, handle().segment(), x, y);
    }
}
