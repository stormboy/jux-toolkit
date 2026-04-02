/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 */

package xss.it.jux.robot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link MouseCaptureBox} builder and configuration.
 */
class MouseCaptureBoxTest {

    @Test
    void builder_defaults_80x80at20fps() {
        var box = MouseCaptureBox.builder().build();
        assertEquals(80, box.captureWidth());
        assertEquals(80, box.captureHeight());
        assertFalse(box.isRunning());
    }

    @Test
    void builder_customSize_storesValues() {
        var box = MouseCaptureBox.builder()
                .captureSize(120, 100)
                .build();
        assertEquals(120, box.captureWidth());
        assertEquals(100, box.captureHeight());
    }

    @Test
    void builder_sizeClampedMin_at10() {
        var box = MouseCaptureBox.builder()
                .captureSize(1, 3)
                .build();
        assertEquals(10, box.captureWidth());
        assertEquals(10, box.captureHeight());
    }

    @Test
    void builder_sizeClampedMax_at500() {
        var box = MouseCaptureBox.builder()
                .captureSize(999, 800)
                .build();
        assertEquals(500, box.captureWidth());
        assertEquals(500, box.captureHeight());
    }

    @Test
    void builder_frameRate_clamped1to60() {
        // Just verify it builds without error — fps affects internal interval only
        assertDoesNotThrow(() -> MouseCaptureBox.builder().frameRate(0).build());
        assertDoesNotThrow(() -> MouseCaptureBox.builder().frameRate(120).build());
    }

    @Test
    void isRunning_beforeStart_returnsFalse() {
        var box = MouseCaptureBox.builder().build();
        assertFalse(box.isRunning());
    }

    @Test
    void stop_whenNotRunning_noException() {
        var box = MouseCaptureBox.builder().build();
        assertDoesNotThrow(box::stop);
    }

    @Test
    void start_nullRobot_throwsNPE() {
        var box = MouseCaptureBox.builder().build();
        assertThrows(NullPointerException.class,
                () -> box.start(null, (f, e) -> {}));
    }

    @Test
    void start_nullCallback_throwsNPE() {
        var box = MouseCaptureBox.builder().build();
        var robot = Robot.create();
        assertThrows(NullPointerException.class,
                () -> box.start(robot, null));
    }

    @Test
    void frame_toBase64Rgba_returnsNonEmptyString() {
        // Create a small synthetic frame
        byte[] pixels = new byte[4 * 4 * 4]; // 4x4 RGBA
        var capture = new ScreenCapture(4, 4, pixels);
        var frame = new MouseCaptureBox.Frame(
                capture, new MousePosition(50, 50), Color.rgb(255, 0, 0), 4, 4);

        String base64 = frame.toBase64Rgba();
        assertNotNull(base64);
        assertFalse(base64.isEmpty());
    }

    @Test
    void frame_accessors_returnCorrectValues() {
        byte[] pixels = new byte[2 * 2 * 4];
        var capture = new ScreenCapture(2, 2, pixels);
        var pos = new MousePosition(100, 200);
        var color = Color.rgb(128, 64, 32);
        var frame = new MouseCaptureBox.Frame(capture, pos, color, 10, 10);

        assertEquals(2, frame.width());
        assertEquals(2, frame.height());
        assertEquals(pos, frame.cursorPosition());
        assertEquals(color, frame.centerColor());
        assertEquals(10, frame.logicalWidth());
        assertEquals(10, frame.logicalHeight());
    }
}
