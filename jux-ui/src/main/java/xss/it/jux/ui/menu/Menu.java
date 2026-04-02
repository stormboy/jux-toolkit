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
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * A native menu backed by a platform menu resource.
 *
 * <p>{@code Menu} wraps a {@link MenuHandle} and provides methods to mutate
 * individual menu items by their string ID — enabling, disabling, checking,
 * unchecking, and relabeling items after the menu has been built.</p>
 *
 * <p>This class implements {@link AutoCloseable}. When closed (or garbage-collected),
 * the underlying native menu resource is released exactly once via
 * {@link MenuHandle#close()}.</p>
 *
 * <p>Subclasses such as {@link ContextMenu} extend this class with additional
 * display behavior while sharing the same item mutation API.</p>
 *
 * <h3>Thread safety</h3>
 * <p>The underlying handle uses atomic pointer management, so {@link #close()}
 * may be called safely from any thread. Item mutation methods delegate to the
 * native layer which serializes access internally.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
public class Menu implements AutoCloseable {

    /**
     * Global registry mapping menu item IDs to their click handlers.
     * When a native menu event arrives, the item ID is looked up here
     * to dispatch the event to the correct handler. This is a static
     * map because the native layer uses a single global callback.
     */
    private static final Map<String, Consumer<MenuEvent>> ITEM_HANDLERS = new ConcurrentHashMap<>();

    /**
     * Dispatches a native menu event to the registered handler.
     *
     * <p><strong>Internal API</strong> — called by the framework's upcall
     * registry when the native layer fires a menu item click event.
     * Runs the handler on a virtual thread so it can safely block.</p>
     *
     * @param itemId  the unique identifier of the clicked item
     * @param checked the checked state of the item after the click
     */
    public static void dispatchNativeEvent(String itemId, boolean checked) {
        Consumer<MenuEvent> handler = ITEM_HANDLERS.get(itemId);
        if (handler != null) {
            Thread.startVirtualThread(() -> handler.accept(new MenuEvent(itemId, checked)));
        }
    }

    /** The native menu handle — never exposed publicly. */
    private final MenuHandle menuHandle;

    /** The item IDs contained in this menu (excludes separators). */
    private final List<String> itemIds;

    /** The current item click handler, or null if none. */
    private volatile Consumer<MenuEvent> onItemClick;

    /**
     * Constructs a {@code Menu} wrapping the given native handle.
     *
     * <p>Package-private — menus are created through builders
     * ({@link ContextMenuBuilder}) rather than constructed directly.</p>
     *
     * @param handle  the native menu handle
     * @param itemIds the list of item IDs in this menu (excludes separators)
     * @throws NullPointerException if {@code handle} or {@code itemIds} is {@code null}
     */
    Menu(MenuHandle handle, List<String> itemIds) {
        this.menuHandle = Objects.requireNonNull(handle, "handle must not be null");
        this.itemIds = List.copyOf(Objects.requireNonNull(itemIds, "itemIds must not be null"));
    }

    /**
     * Enables or disables a menu item identified by its string ID.
     *
     * <p>Disabled items appear grayed out and do not fire events when clicked.</p>
     *
     * @param id      the unique identifier of the item to modify
     * @param enabled {@code true} to enable, {@code false} to disable
     * @throws NullPointerException  if {@code id} is {@code null}
     * @throws IllegalStateException if this menu has been closed
     */
    public void setItemEnabled(String id, boolean enabled) {
        Objects.requireNonNull(id, "id must not be null");
        JuxLib.jux_menu_item_set_enabled(menuHandle.segment(), id, enabled);
    }

    /**
     * Sets the checked state of a checkbox or radio menu item.
     *
     * <p>Has no visible effect on normal or separator items.</p>
     *
     * @param id      the unique identifier of the item to modify
     * @param checked {@code true} to show a checkmark, {@code false} to clear it
     * @throws NullPointerException  if {@code id} is {@code null}
     * @throws IllegalStateException if this menu has been closed
     */
    public void setItemChecked(String id, boolean checked) {
        Objects.requireNonNull(id, "id must not be null");
        JuxLib.jux_menu_item_set_checked(menuHandle.segment(), id, checked);
    }

    /**
     * Changes the display label of a menu item.
     *
     * @param id    the unique identifier of the item to modify
     * @param label the new label text
     * @throws NullPointerException  if {@code id} or {@code label} is {@code null}
     * @throws IllegalStateException if this menu has been closed
     */
    public void setItemLabel(String id, String label) {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(label, "label must not be null");
        JuxLib.jux_menu_item_set_label(menuHandle.segment(), id, label);
    }

    /**
     * Sets the handler invoked when any item in this menu is clicked.
     *
     * <p>The handler receives a {@link MenuEvent} containing the item ID
     * and checked state. It runs on a virtual thread, so blocking I/O
     * is safe inside the handler.</p>
     *
     * <p>Only one handler per menu is active — setting a new handler replaces
     * the previous one. Pass {@code null} to clear the handler.</p>
     *
     * <h3>Example</h3>
     * <pre>{@code
     * menu.setOnItemClick(event -> {
     *     switch (event.itemId()) {
     *         case "show" -> window.show();
     *         case "exit" -> Platform.exit();
     *     }
     * });
     * }</pre>
     *
     * @param handler the handler for item click events, or {@code null} to clear
     */
    public void setOnItemClick(Consumer<MenuEvent> handler) {
        // Unregister previous handler entries
        if (onItemClick != null) {
            for (String id : itemIds) {
                ITEM_HANDLERS.remove(id);
            }
        }
        this.onItemClick = handler;
        // Register new handler entries
        if (handler != null) {
            for (String id : itemIds) {
                ITEM_HANDLERS.put(id, handler);
            }
        }
    }

    /**
     * Returns the currently registered item click handler.
     *
     * @return the current handler, or {@code null} if none is set
     */
    public Consumer<MenuEvent> getOnItemClick() {
        return onItemClick;
    }

    /**
     * Returns {@code true} if the underlying native resource is still alive.
     *
     * @return {@code true} if this menu has not been closed
     */
    public boolean isAlive() {
        return menuHandle.isAlive();
    }

    /**
     * Releases the underlying native menu resource and unregisters all
     * item click handlers.
     *
     * <p>Safe to call multiple times — only the first invocation performs the
     * actual destruction. Subsequent calls are no-ops.</p>
     */
    @Override
    public void close() {
        // Unregister handlers from the global dispatch map
        for (String id : itemIds) {
            ITEM_HANDLERS.remove(id);
        }
        onItemClick = null;
        menuHandle.close();
    }

    /**
     * Returns the native menu handle as a {@link MemorySegment}.
     *
     * <p><strong>Internal API</strong> — used by framework components (tray icons)
     * that need the native menu pointer. Not intended for application code.</p>
     *
     * @return the native menu segment
     * @throws IllegalStateException if the menu handle is closed
     */
    @SuppressWarnings("restricted")
    public MemorySegment nativeSegment() {
        return menuHandle.segment();
    }

    /**
     * Returns the native menu handle for internal use by sibling classes
     * in this package (e.g., {@link ContextMenu}, tray integration).
     *
     * <p>Package-private — never exposed in the public API.</p>
     *
     * @return the native menu handle
     */
    MenuHandle handle() {
        return menuHandle;
    }
}
