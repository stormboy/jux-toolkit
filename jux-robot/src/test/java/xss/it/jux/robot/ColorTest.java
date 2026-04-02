/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 */

package xss.it.jux.robot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link Color} record.
 */
class ColorTest {

    // ── Construction ────────────────────────────────────────────

    @Test
    void constructor_validRange_storesComponents() {
        var c = new Color(10, 20, 30, 40);
        assertEquals(10, c.red());
        assertEquals(20, c.green());
        assertEquals(30, c.blue());
        assertEquals(40, c.alpha());
    }

    @Test
    void constructor_minValues_allowed() {
        assertDoesNotThrow(() -> new Color(0, 0, 0, 0));
    }

    @Test
    void constructor_maxValues_allowed() {
        assertDoesNotThrow(() -> new Color(255, 255, 255, 255));
    }

    @Test
    void constructor_redOutOfRange_throwsIAE() {
        assertThrows(IllegalArgumentException.class, () -> new Color(256, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Color(-1, 0, 0, 0));
    }

    @Test
    void constructor_greenOutOfRange_throwsIAE() {
        assertThrows(IllegalArgumentException.class, () -> new Color(0, 256, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Color(0, -1, 0, 0));
    }

    @Test
    void constructor_blueOutOfRange_throwsIAE() {
        assertThrows(IllegalArgumentException.class, () -> new Color(0, 0, 256, 0));
        assertThrows(IllegalArgumentException.class, () -> new Color(0, 0, -1, 0));
    }

    @Test
    void constructor_alphaOutOfRange_throwsIAE() {
        assertThrows(IllegalArgumentException.class, () -> new Color(0, 0, 0, 256));
        assertThrows(IllegalArgumentException.class, () -> new Color(0, 0, 0, -1));
    }

    @Test
    void rgb_createsOpaqueColor() {
        var c = Color.rgb(128, 64, 32);
        assertEquals(128, c.red());
        assertEquals(64, c.green());
        assertEquals(32, c.blue());
        assertEquals(255, c.alpha());
    }

    // ── Hex Conversion ──────────────────────────────────────────

    @Test
    void toHex_opaqueRed_returnsFF0000FF() {
        assertEquals("#FF0000FF", new Color(255, 0, 0, 255).toHex());
    }

    @Test
    void toHex_transparentBlue_returns0000FF80() {
        assertEquals("#0000FF80", new Color(0, 0, 255, 128).toHex());
    }

    @Test
    void toHexRgb_opaqueGreen_returns00FF00() {
        assertEquals("#00FF00", new Color(0, 255, 0, 255).toHexRgb());
    }

    @Test
    void fromHex_sixDigit_parsesCorrectly() {
        var c = Color.fromHex("#FF8000");
        assertEquals(255, c.red());
        assertEquals(128, c.green());
        assertEquals(0, c.blue());
        assertEquals(255, c.alpha()); // default opaque
    }

    @Test
    void fromHex_eightDigit_parsesCorrectly() {
        var c = Color.fromHex("#FF800080");
        assertEquals(255, c.red());
        assertEquals(128, c.green());
        assertEquals(0, c.blue());
        assertEquals(128, c.alpha());
    }

    @Test
    void fromHex_withoutHash_parsesCorrectly() {
        var c = Color.fromHex("00FF00");
        assertEquals(0, c.red());
        assertEquals(255, c.green());
        assertEquals(0, c.blue());
    }

    @Test
    void fromHex_null_throwsNPE() {
        assertThrows(NullPointerException.class, () -> Color.fromHex(null));
    }

    @Test
    void fromHex_invalidLength_throwsIAE() {
        assertThrows(IllegalArgumentException.class, () -> Color.fromHex("#FFF"));
        assertThrows(IllegalArgumentException.class, () -> Color.fromHex("#FFFFFFFFF"));
    }

    @Test
    void toHex_roundTrip_preservesColor() {
        var original = new Color(42, 128, 200, 180);
        var parsed = Color.fromHex(original.toHex());
        assertEquals(original, parsed);
    }

    // ── Integer Conversion ──────────────────────────────────────

    @Test
    void toArgb_opaqueRed_returnsExpected() {
        int argb = new Color(255, 0, 0, 255).toArgb();
        assertEquals(0xFFFF0000, argb);
    }

    @Test
    void toRgba_opaqueRed_returnsExpected() {
        int rgba = new Color(255, 0, 0, 255).toRgba();
        assertEquals(0xFF0000FF, rgba);
    }

    @Test
    void fromArgb_validValue_parsesCorrectly() {
        var c = Color.fromArgb(0x80FF8040);
        assertEquals(255, c.red());
        assertEquals(128, c.green());
        assertEquals(64, c.blue());
        assertEquals(128, c.alpha());
    }

    @Test
    void fromRgba_validValue_parsesCorrectly() {
        var c = Color.fromRgba(0xFF804080);
        assertEquals(255, c.red());
        assertEquals(128, c.green());
        assertEquals(64, c.blue());
        assertEquals(128, c.alpha());
    }

    @Test
    void toArgb_roundTrip_preservesColor() {
        var original = new Color(42, 128, 200, 180);
        var parsed = Color.fromArgb(original.toArgb());
        assertEquals(original, parsed);
    }

    @Test
    void toRgba_roundTrip_preservesColor() {
        var original = new Color(42, 128, 200, 180);
        var parsed = Color.fromRgba(original.toRgba());
        assertEquals(original, parsed);
    }

    // ── Equality ────────────────────────────────────────────────

    @Test
    void equals_sameComponents_returnsTrue() {
        var a = new Color(10, 20, 30, 40);
        var b = new Color(10, 20, 30, 40);
        assertEquals(a, b);
    }

    @Test
    void equals_differentComponents_returnsFalse() {
        var a = new Color(10, 20, 30, 40);
        var b = new Color(10, 20, 30, 41);
        assertNotEquals(a, b);
    }

    @Test
    void toString_containsComponents() {
        var c = new Color(10, 20, 30, 40);
        String str = c.toString();
        assertTrue(str.contains("10"));
        assertTrue(str.contains("20"));
        assertTrue(str.contains("30"));
        assertTrue(str.contains("40"));
    }
}
