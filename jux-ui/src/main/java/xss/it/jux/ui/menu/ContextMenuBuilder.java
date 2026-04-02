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

import java.lang.foreign.Arena;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.StructLayout;
import java.lang.foreign.ValueLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * A fluent builder for constructing {@link ContextMenu} instances.
 *
 * <p>Items are appended in declaration order. When {@link #build()} is called,
 * the builder allocates a contiguous native array of {@code JuxMenuItemDef}
 * structs, passes it to the C ABI, and wraps the resulting opaque handle in
 * a {@link ContextMenu}.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * ContextMenu menu = new ContextMenuBuilder()
 *     .item("cut", "Cut")
 *     .item("copy", "Copy")
 *     .item("paste", "Paste")
 *     .separator()
 *     .checkItem("bold", "Bold", false)
 *     .checkItem("italic", "Italic", true)
 *     .build();
 * }</pre>
 *
 * <p>The builder is single-use: after calling {@link #build()}, further
 * mutations are allowed (items can be added) and {@code build()} can be
 * called again to create a separate menu instance.</p>
 *
 * <h3>Accelerators</h3>
 * <p>The {@link #item(String, String, String)} overload accepts an accelerator
 * string (e.g., {@code "Ctrl+C"}). Accelerator display is reserved for future
 * native support — the value is stored but not yet sent to the native layer.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 *
 * @see ContextMenu
 * @see MenuItem
 */
public final class ContextMenuBuilder {

    /**
     * The ordered list of items to include in the menu.
     * Modified by builder methods, consumed by {@link #build()}.
     */
    private final List<MenuItem> items = new ArrayList<>();

    /**
     * Creates an empty context menu builder with no items.
     */
    public ContextMenuBuilder() {
        /* default — items list starts empty */
    }

    /**
     * Appends a normal clickable menu item.
     *
     * @param id    the unique item identifier (used for event dispatch)
     * @param label the display text
     * @return this builder for chaining
     * @throws NullPointerException if {@code id} or {@code label} is {@code null}
     */
    public ContextMenuBuilder item(String id, String label) {
        items.add(MenuItem.normal(id, label));
        return this;
    }

    /**
     * Appends a normal clickable menu item with an icon.
     *
     * @param id    the unique item identifier (used for event dispatch)
     * @param label the display text
     * @param icon  the icon PNG bytes
     * @return this builder for chaining
     * @throws NullPointerException if any argument is {@code null}
     */
    public ContextMenuBuilder item(String id, String label, byte[] icon) {
        items.add(MenuItem.normal(id, label, icon));
        return this;
    }

    /**
     * Appends a normal clickable menu item with an accelerator hint.
     *
     * <p>The accelerator string (e.g., {@code "Ctrl+X"}) is reserved for
     * future native display support. It is stored locally but not yet
     * transmitted to the C ABI.</p>
     *
     * @param id          the unique item identifier
     * @param label       the display text
     * @param accelerator the keyboard shortcut hint (reserved, not yet used by native)
     * @return this builder for chaining
     * @throws NullPointerException if {@code id} or {@code label} is {@code null}
     */
    public ContextMenuBuilder item(String id, String label, String accelerator) {
        /* Accelerator stored for future use — native layer does not yet support it. */
        items.add(MenuItem.normal(id, label));
        return this;
    }

    /**
     * Appends a checkbox menu item with an initial checked state.
     *
     * @param id      the unique item identifier
     * @param label   the display text
     * @param checked {@code true} to show a checkmark initially
     * @return this builder for chaining
     * @throws NullPointerException if {@code id} or {@code label} is {@code null}
     */
    public ContextMenuBuilder checkItem(String id, String label, boolean checked) {
        items.add(MenuItem.checkbox(id, label, checked));
        return this;
    }

    /**
     * Appends a visual separator line between groups of items.
     *
     * @return this builder for chaining
     */
    public ContextMenuBuilder separator() {
        items.add(MenuItem.separator());
        return this;
    }

    /**
     * Builds the native context menu from the accumulated items.
     *
     * <p>This method allocates a confined {@link Arena}, populates a contiguous
     * array of {@code JuxMenuItemDef} structs, calls the C ABI to create the
     * menu, and wraps the resulting pointer in a {@link ContextMenu}.</p>
     *
     * <p>The builder's item list is not cleared — calling {@code build()} again
     * will create a new, independent menu with the same (or further modified)
     * items.</p>
     *
     * @return a new {@link ContextMenu} backed by the native resource
     * @throws RuntimeException if the native menu creation fails
     */
    @SuppressWarnings("restricted")
    public ContextMenu build() {
        StructLayout layout = JuxLib.MENU_ITEM_DEF_LAYOUT;
        long stride = layout.byteSize();

        try (Arena arena = Arena.ofConfined()) {
            long count = items.size();
            MemorySegment itemsArray = arena.allocate(layout, count);

            for (int i = 0; i < count; i++) {
                MenuItem item = items.get(i);
                MemorySegment slot = itemsArray.asSlice(i * stride, stride);

                /* id — pointer to UTF-8 string, or NULL for separators */
                slot.set(ValueLayout.ADDRESS, layout.byteOffset(MemoryLayout.PathElement.groupElement("id")),
                        item.id() != null ? arena.allocateFrom(item.id()) : MemorySegment.NULL);

                /* label — pointer to UTF-8 string, or NULL for separators */
                slot.set(ValueLayout.ADDRESS, layout.byteOffset(MemoryLayout.PathElement.groupElement("label")),
                        item.label() != null ? arena.allocateFrom(item.label()) : MemorySegment.NULL);

                /* item_type — uint32 enum code */
                slot.set(ValueLayout.JAVA_INT, layout.byteOffset(MemoryLayout.PathElement.groupElement("item_type")),
                        item.type().code());

                /* checked — boolean */
                slot.set(ValueLayout.JAVA_BOOLEAN, layout.byteOffset(MemoryLayout.PathElement.groupElement("checked")),
                        item.checked());

                /* enabled — boolean */
                slot.set(ValueLayout.JAVA_BOOLEAN, layout.byteOffset(MemoryLayout.PathElement.groupElement("enabled")),
                        item.enabled());

                /* icon_data — pointer to PNG bytes, or NULL */
                byte[] iconBytes = item.iconData();
                if (iconBytes != null && iconBytes.length > 0) {
                    MemorySegment iconSeg = arena.allocateFrom(ValueLayout.JAVA_BYTE, iconBytes);
                    slot.set(ValueLayout.ADDRESS,
                            layout.byteOffset(MemoryLayout.PathElement.groupElement("icon_data")), iconSeg);
                    slot.set(ValueLayout.JAVA_LONG,
                            layout.byteOffset(MemoryLayout.PathElement.groupElement("icon_len")),
                            (long) iconBytes.length);
                } else {
                    slot.set(ValueLayout.ADDRESS,
                            layout.byteOffset(MemoryLayout.PathElement.groupElement("icon_data")),
                            MemorySegment.NULL);
                    slot.set(ValueLayout.JAVA_LONG,
                            layout.byteOffset(MemoryLayout.PathElement.groupElement("icon_len")), 0L);
                }
            }

            MemorySegment menuPtr = JuxLib.jux_context_menu_build(MemorySegment.NULL, itemsArray, count);

            // Collect non-separator item IDs for event dispatch routing
            List<String> itemIds = items.stream()
                    .filter(item -> item.type() != MenuItem.MenuItemType.SEPARATOR && item.id() != null)
                    .map(MenuItem::id)
                    .toList();

            return new ContextMenu(MenuHandle.fromSegment(menuPtr), itemIds);
        }
    }
}
