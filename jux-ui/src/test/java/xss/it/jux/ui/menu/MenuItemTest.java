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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link MenuItem} and {@link MenuItem.MenuItemType}.
 *
 * <p>Verifies the static factory methods, record accessors, validation,
 * and native type codes for each menu item variant.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class MenuItemTest {

    @Test
    void normal_createsNormalItem() {
        MenuItem item = MenuItem.normal("cut", "Cut");

        assertEquals("cut", item.id());
        assertEquals("Cut", item.label());
        assertEquals(MenuItem.MenuItemType.NORMAL, item.type());
        assertFalse(item.checked(), "Normal items should not be checked");
        assertTrue(item.enabled(), "Normal items should be enabled by default");
    }

    @Test
    void separator_createsSeparatorItem() {
        MenuItem item = MenuItem.separator();

        assertNull(item.id(), "Separator id should be null");
        assertNull(item.label(), "Separator label should be null");
        assertEquals(MenuItem.MenuItemType.SEPARATOR, item.type());
        assertFalse(item.checked());
        assertFalse(item.enabled(), "Separators should not be enabled");
    }

    @Test
    void checkbox_createsCheckboxItem() {
        MenuItem item = MenuItem.checkbox("bold", "Bold", true);

        assertEquals("bold", item.id());
        assertEquals("Bold", item.label());
        assertEquals(MenuItem.MenuItemType.CHECKBOX, item.type());
        assertTrue(item.checked(), "Checkbox created with checked=true should be checked");
        assertTrue(item.enabled(), "Checkbox items should be enabled by default");
    }

    @Test
    void checkbox_unchecked_createsUncheckedItem() {
        MenuItem item = MenuItem.checkbox("italic", "Italic", false);

        assertFalse(item.checked(), "Checkbox created with checked=false should not be checked");
    }

    @Test
    void radio_createsRadioItem() {
        MenuItem item = MenuItem.radio("size-small", "Small", true);

        assertEquals("size-small", item.id());
        assertEquals("Small", item.label());
        assertEquals(MenuItem.MenuItemType.RADIO, item.type());
        assertTrue(item.checked(), "Radio created with checked=true should be checked");
        assertTrue(item.enabled(), "Radio items should be enabled by default");
    }

    @Test
    void radio_unchecked_createsUncheckedItem() {
        MenuItem item = MenuItem.radio("size-large", "Large", false);

        assertFalse(item.checked());
    }

    @Test
    void menuItemType_codes_correct() {
        assertEquals(0, MenuItem.MenuItemType.NORMAL.code(), "NORMAL code should be 0");
        assertEquals(1, MenuItem.MenuItemType.SEPARATOR.code(), "SEPARATOR code should be 1");
        assertEquals(2, MenuItem.MenuItemType.CHECKBOX.code(), "CHECKBOX code should be 2");
        assertEquals(3, MenuItem.MenuItemType.RADIO.code(), "RADIO code should be 3");
    }

    @Test
    void normal_nullId_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> MenuItem.normal(null, "Cut"),
                "Normal item with null id should throw NullPointerException");
    }

    @Test
    void normal_nullLabel_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> MenuItem.normal("cut", null),
                "Normal item with null label should throw NullPointerException");
    }

    @Test
    void checkbox_nullId_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> MenuItem.checkbox(null, "Bold", true),
                "Checkbox with null id should throw NullPointerException");
    }

    @Test
    void checkbox_nullLabel_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> MenuItem.checkbox("bold", null, true),
                "Checkbox with null label should throw NullPointerException");
    }

    @Test
    void radio_nullId_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> MenuItem.radio(null, "Small", false),
                "Radio with null id should throw NullPointerException");
    }

    @Test
    void radio_nullLabel_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> MenuItem.radio("size", null, false),
                "Radio with null label should throw NullPointerException");
    }

    @Test
    void separator_idIsNull() {
        MenuItem sep = MenuItem.separator();
        assertNull(sep.id(), "Separator should have null id");
    }

    @Test
    void constructor_nullType_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> new MenuItem("id", "label", null, false, true, null),
                "Constructor with null type should throw NullPointerException");
    }

    @Test
    void constructor_nonSeparatorNullId_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> new MenuItem(null, "label", MenuItem.MenuItemType.NORMAL, false, true, null),
                "Non-separator item with null id should throw NullPointerException");
    }

    @Test
    void menuItemType_valuesCount_isFour() {
        assertEquals(4, MenuItem.MenuItemType.values().length,
                "MenuItemType should have exactly 4 values");
    }
}
