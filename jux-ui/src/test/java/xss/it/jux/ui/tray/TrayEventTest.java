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

package xss.it.jux.ui.tray;

import org.junit.jupiter.api.Test;
import xss.it.jux.ui.gui.MouseButton;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link TrayEvent} and its sealed variants.
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class TrayEventTest {

    @Test
    void click_isTrayEvent() {
        TrayEvent event = new TrayEvent.Click(MouseButton.LEFT);
        assertInstanceOf(TrayEvent.class, event);
        assertInstanceOf(TrayEvent.Click.class, event);
    }

    @Test
    void doubleClick_isTrayEvent() {
        TrayEvent event = new TrayEvent.DoubleClick(MouseButton.LEFT);
        assertInstanceOf(TrayEvent.class, event);
        assertInstanceOf(TrayEvent.DoubleClick.class, event);
    }

    @Test
    void sealedPermits_onlyTwoVariants() {
        Class<?>[] permitted = TrayEvent.class.getPermittedSubclasses();
        assertNotNull(permitted, "TrayEvent should be a sealed interface");
        assertEquals(2, permitted.length,
                "TrayEvent should permit exactly 2 variants");
    }

    @Test
    void patternMatch_allVariantsCovered() {
        TrayEvent click = new TrayEvent.Click(MouseButton.LEFT);
        TrayEvent doubleClick = new TrayEvent.DoubleClick(MouseButton.LEFT);

        assertEquals("click", matchEvent(click));
        assertEquals("doubleclick", matchEvent(doubleClick));
    }

    @Test
    void click_equality_sameButton() {
        TrayEvent.Click a = new TrayEvent.Click(MouseButton.LEFT);
        TrayEvent.Click b = new TrayEvent.Click(MouseButton.LEFT);
        assertEquals(a, b, "Click records with same button should be equal");
    }

    @Test
    void click_inequality_differentButton() {
        TrayEvent.Click left = new TrayEvent.Click(MouseButton.LEFT);
        TrayEvent.Click right = new TrayEvent.Click(MouseButton.RIGHT);
        assertNotEquals(left, right, "Click records with different buttons should not be equal");
    }

    @Test
    void doubleClick_equality_sameButton() {
        TrayEvent.DoubleClick a = new TrayEvent.DoubleClick(MouseButton.LEFT);
        TrayEvent.DoubleClick b = new TrayEvent.DoubleClick(MouseButton.LEFT);
        assertEquals(a, b, "DoubleClick records with same button should be equal");
    }

    @Test
    void click_notEqualToDoubleClick() {
        TrayEvent click = new TrayEvent.Click(MouseButton.LEFT);
        TrayEvent doubleClick = new TrayEvent.DoubleClick(MouseButton.LEFT);
        assertNotEquals(click, doubleClick,
                "Click and DoubleClick should not be equal");
    }

    @Test
    void click_button_returnsCorrectButton() {
        TrayEvent.Click event = new TrayEvent.Click(MouseButton.RIGHT);
        assertEquals(MouseButton.RIGHT, event.button());
    }

    @Test
    void doubleClick_button_returnsCorrectButton() {
        TrayEvent.DoubleClick event = new TrayEvent.DoubleClick(MouseButton.MIDDLE);
        assertEquals(MouseButton.MIDDLE, event.button());
    }

    @Test
    void interfaceMethod_button_worksOnSealedType() {
        TrayEvent event = new TrayEvent.Click(MouseButton.LEFT);
        assertEquals(MouseButton.LEFT, event.button());
    }

    /**
     * Helper that pattern-matches a {@link TrayEvent} variant.
     */
    private String matchEvent(TrayEvent event) {
        return switch (event) {
            case TrayEvent.Click _ -> "click";
            case TrayEvent.DoubleClick _ -> "doubleclick";
        };
    }
}
