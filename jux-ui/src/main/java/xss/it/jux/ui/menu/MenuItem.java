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

import java.util.Objects;

/**
 * An immutable descriptor for a single item in a native menu.
 *
 * <p>Menu items have a type ({@link MenuItemType}) that determines their appearance
 * and behavior: normal clickable items, visual separators, checkboxes, or radio
 * buttons. Every non-separator item must have a non-null {@code id} that uniquely
 * identifies it for event dispatch and programmatic state changes.</p>
 *
 * <p>Instances are created via the static factory methods rather than the
 * canonical constructor:</p>
 * <pre>{@code
 * MenuItem cut   = MenuItem.normal("cut", "Cut");
 * MenuItem sep   = MenuItem.separator();
 * MenuItem bold  = MenuItem.checkbox("bold", "Bold", true);
 * MenuItem small = MenuItem.radio("size-small", "Small", false);
 * }</pre>
 *
 * @param id       the unique identifier for this item, or {@code null} for separators
 * @param label    the display text, or {@code null} for separators
 * @param type     the item type (normal, separator, checkbox, or radio)
 * @param checked  whether the item is checked (relevant for checkbox and radio types)
 * @param enabled  whether the item is interactable
 * @param iconData raw PNG bytes for the item icon, or {@code null} for no icon
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
public record MenuItem(String id, String label, MenuItemType type, boolean checked, boolean enabled,
                       byte[] iconData) {

    /**
     * The visual and behavioral type of a menu item.
     *
     * <p>Each type maps to a native integer code used by the C ABI layer
     * when building the menu struct array.</p>
     */
    public enum MenuItemType {

        /** A standard clickable menu item. */
        NORMAL(0),

        /** A non-interactive visual divider between groups of items. */
        SEPARATOR(1),

        /** A toggleable item with a checkmark indicator. */
        CHECKBOX(2),

        /** A toggleable item within a mutually exclusive group. */
        RADIO(3);

        /** The native integer code sent to the C ABI. */
        private final int code;

        MenuItemType(int code) {
            this.code = code;
        }

        /**
         * Returns the native integer code for this item type.
         *
         * @return the C ABI type code (0 = normal, 1 = separator, 2 = checkbox, 3 = radio)
         */
        public int code() {
            return code;
        }
    }

    /**
     * Compact constructor — validates that non-separator items have a non-null id.
     *
     * @throws NullPointerException if {@code type} is {@code null}
     * @throws NullPointerException if {@code id} is {@code null} and type is not {@code SEPARATOR}
     */
    public MenuItem {
        Objects.requireNonNull(type, "type must not be null");
        if (type != MenuItemType.SEPARATOR) {
            Objects.requireNonNull(id, "id must not be null for non-separator items");
        }
    }

    /**
     * Creates a normal clickable menu item.
     *
     * @param id    the unique identifier for this item
     * @param label the display text
     * @return a new normal menu item, enabled and unchecked
     * @throws NullPointerException if {@code id} or {@code label} is {@code null}
     */
    public static MenuItem normal(String id, String label) {
        Objects.requireNonNull(label, "label must not be null");
        return new MenuItem(id, label, MenuItemType.NORMAL, false, true, null);
    }

    /**
     * Creates a normal clickable menu item with an icon.
     *
     * @param id    the unique identifier for this item
     * @param label the display text
     * @param icon  the icon image (PNG bytes); must not be {@code null}
     * @return a new normal menu item with icon, enabled and unchecked
     * @throws NullPointerException if {@code id}, {@code label}, or {@code icon} is {@code null}
     */
    public static MenuItem normal(String id, String label, byte[] icon) {
        Objects.requireNonNull(label, "label must not be null");
        Objects.requireNonNull(icon, "icon must not be null");
        return new MenuItem(id, label, MenuItemType.NORMAL, false, true, icon.clone());
    }

    /**
     * Creates a non-interactive separator line.
     *
     * @return a new separator item
     */
    public static MenuItem separator() {
        return new MenuItem(null, null, MenuItemType.SEPARATOR, false, false, null);
    }

    /**
     * Creates a checkbox menu item with an initial checked state.
     *
     * @param id      the unique identifier for this item
     * @param label   the display text
     * @param checked {@code true} to show a checkmark initially
     * @return a new checkbox menu item, enabled
     * @throws NullPointerException if {@code id} or {@code label} is {@code null}
     */
    public static MenuItem checkbox(String id, String label, boolean checked) {
        Objects.requireNonNull(label, "label must not be null");
        return new MenuItem(id, label, MenuItemType.CHECKBOX, checked, true, null);
    }

    /**
     * Creates a radio button menu item with an initial checked state.
     *
     * @param id      the unique identifier for this item
     * @param label   the display text
     * @param checked {@code true} to show this item as selected initially
     * @return a new radio menu item, enabled
     * @throws NullPointerException if {@code id} or {@code label} is {@code null}
     */
    public static MenuItem radio(String id, String label, boolean checked) {
        Objects.requireNonNull(label, "label must not be null");
        return new MenuItem(id, label, MenuItemType.RADIO, checked, true, null);
    }
}
