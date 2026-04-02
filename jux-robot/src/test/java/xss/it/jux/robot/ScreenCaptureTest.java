/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 */

package xss.it.jux.robot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link ScreenCapture} class using synthetic pixel data.
 */
class ScreenCaptureTest {

    /**
     * Creates a 4x3 test image with known pixel values.
     * Each pixel has RGBA = (x*10, y*10, x+y, 255).
     */
    private ScreenCapture createTestCapture() {
        int w = 4, h = 3;
        byte[] pixels = new byte[w * h * 4];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int offset = (y * w + x) * 4;
                pixels[offset]     = (byte) (x * 10);          // R
                pixels[offset + 1] = (byte) (y * 10);          // G
                pixels[offset + 2] = (byte) (x + y);           // B
                pixels[offset + 3] = (byte) 255;               // A
            }
        }
        return new ScreenCapture(w, h, pixels);
    }

    // ── Construction ────────────────────────────────────────────

    @Test
    void constructor_validData_storesDimensions() {
        var capture = createTestCapture();
        assertEquals(4, capture.width());
        assertEquals(3, capture.height());
    }

    @Test
    void constructor_zeroDimension_throwsIAE() {
        assertThrows(IllegalArgumentException.class,
                () -> new ScreenCapture(0, 10, new byte[0]));
    }

    @Test
    void constructor_negativeDimension_throwsIAE() {
        assertThrows(IllegalArgumentException.class,
                () -> new ScreenCapture(-1, 10, new byte[0]));
    }

    @Test
    void constructor_dataMismatch_throwsIAE() {
        assertThrows(IllegalArgumentException.class,
                () -> new ScreenCapture(2, 2, new byte[10])); // expected 16
    }

    // ── Pixel Access ────────────────────────────────────────────

    @Test
    void pixelAt_origin_returnsCorrectColor() {
        var capture = createTestCapture();
        Color c = capture.pixelAt(0, 0);
        assertEquals(new Color(0, 0, 0, 255), c);
    }

    @Test
    void pixelAt_validCoords_returnsCorrectColor() {
        var capture = createTestCapture();
        // pixel at (2, 1): R=20, G=10, B=3, A=255
        Color c = capture.pixelAt(2, 1);
        assertEquals(new Color(20, 10, 3, 255), c);
    }

    @Test
    void pixelAt_lastPixel_returnsCorrectColor() {
        var capture = createTestCapture();
        // pixel at (3, 2): R=30, G=20, B=5, A=255
        Color c = capture.pixelAt(3, 2);
        assertEquals(new Color(30, 20, 5, 255), c);
    }

    @Test
    void pixelAt_negativeX_throwsIOOBE() {
        var capture = createTestCapture();
        assertThrows(IndexOutOfBoundsException.class, () -> capture.pixelAt(-1, 0));
    }

    @Test
    void pixelAt_negativeY_throwsIOOBE() {
        var capture = createTestCapture();
        assertThrows(IndexOutOfBoundsException.class, () -> capture.pixelAt(0, -1));
    }

    @Test
    void pixelAt_xOutOfBounds_throwsIOOBE() {
        var capture = createTestCapture();
        assertThrows(IndexOutOfBoundsException.class, () -> capture.pixelAt(4, 0));
    }

    @Test
    void pixelAt_yOutOfBounds_throwsIOOBE() {
        var capture = createTestCapture();
        assertThrows(IndexOutOfBoundsException.class, () -> capture.pixelAt(0, 3));
    }

    // ── Pixels Defensive Copy ───────────────────────────────────

    @Test
    void pixels_returnsCopy_modifyDoesNotAffectOriginal() {
        var capture = createTestCapture();
        byte[] copy = capture.pixels();
        copy[0] = (byte) 99;
        // Original should be unchanged
        Color c = capture.pixelAt(0, 0);
        assertEquals(0, c.red());
    }

    @Test
    void pixels_correctLength() {
        var capture = createTestCapture();
        assertEquals(4 * 3 * 4, capture.pixels().length);
    }

    // ── Sub-region ──────────────────────────────────────────────

    @Test
    void subRegion_validRegion_returnsSubCapture() {
        var capture = createTestCapture();
        var sub = capture.subRegion(1, 1, 2, 2);
        assertEquals(2, sub.width());
        assertEquals(2, sub.height());
        // pixel at sub(0,0) = original(1,1): R=10, G=10, B=2, A=255
        assertEquals(new Color(10, 10, 2, 255), sub.pixelAt(0, 0));
    }

    @Test
    void subRegion_fullImage_returnsIdenticalContent() {
        var capture = createTestCapture();
        var sub = capture.subRegion(0, 0, 4, 3);
        assertEquals(capture.width(), sub.width());
        assertEquals(capture.height(), sub.height());
        // Check a few pixels
        assertEquals(capture.pixelAt(0, 0), sub.pixelAt(0, 0));
        assertEquals(capture.pixelAt(3, 2), sub.pixelAt(3, 2));
    }

    @Test
    void subRegion_singlePixel_returnsOnePixel() {
        var capture = createTestCapture();
        var sub = capture.subRegion(2, 1, 1, 1);
        assertEquals(1, sub.width());
        assertEquals(1, sub.height());
        assertEquals(capture.pixelAt(2, 1), sub.pixelAt(0, 0));
    }

    @Test
    void subRegion_zeroDimension_throwsIAE() {
        var capture = createTestCapture();
        assertThrows(IllegalArgumentException.class,
                () -> capture.subRegion(0, 0, 0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> capture.subRegion(0, 0, 1, 0));
    }

    @Test
    void subRegion_negativeDimension_throwsIAE() {
        var capture = createTestCapture();
        assertThrows(IllegalArgumentException.class,
                () -> capture.subRegion(0, 0, -1, 1));
    }

    @Test
    void subRegion_exceedsBounds_throwsIAE() {
        var capture = createTestCapture();
        assertThrows(IllegalArgumentException.class,
                () -> capture.subRegion(3, 2, 2, 2)); // exceeds right/bottom
    }

    @Test
    void subRegion_negativeOrigin_throwsIAE() {
        var capture = createTestCapture();
        assertThrows(IllegalArgumentException.class,
                () -> capture.subRegion(-1, 0, 2, 2));
    }

    // ── toString ────────────────────────────────────────────────

    @Test
    void toString_containsDimensions() {
        var capture = createTestCapture();
        String str = capture.toString();
        assertTrue(str.contains("4"));
        assertTrue(str.contains("3"));
    }
}
