/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 */

package xss.it.jux.robot;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link Robot} class.
 *
 * <p>These tests verify input validation (null safety, argument bounds) without
 * requiring the native library. Native-dependent behavior is validated at the
 * integration level.</p>
 */
class RobotTest {

    // ── Factory ─────────────────────────────────────────────────

    @Test
    void create_returnsNonNullInstance() {
        var robot = Robot.create();
        assertNotNull(robot);
    }

    @Test
    void create_multipleInstances_areIndependent() {
        var a = Robot.create();
        var b = Robot.create();
        assertNotSame(a, b);
    }

    // ── Mouse Null Safety ───────────────────────────────────────

    @Test
    void mouseClick_nullButton_throwsNPE() {
        var robot = Robot.create();
        assertThrows(NullPointerException.class, () -> robot.mouseClick(null));
    }

    @Test
    void mouseDoubleClick_nullButton_throwsNPE() {
        var robot = Robot.create();
        assertThrows(NullPointerException.class, () -> robot.mouseDoubleClick(null));
    }

    @Test
    void mousePress_nullButton_throwsNPE() {
        var robot = Robot.create();
        assertThrows(NullPointerException.class, () -> robot.mousePress(null));
    }

    @Test
    void mouseRelease_nullButton_throwsNPE() {
        var robot = Robot.create();
        assertThrows(NullPointerException.class, () -> robot.mouseRelease(null));
    }

    @Test
    void mouseDrag_nullButton_throwsNPE() {
        var robot = Robot.create();
        assertThrows(NullPointerException.class,
                () -> robot.mouseDrag(0, 0, 100, 100, null));
    }

    @Test
    void mouseMoveSmoothly_nullDuration_throwsNPE() {
        var robot = Robot.create();
        assertThrows(NullPointerException.class,
                () -> robot.mouseMoveSmoothly(0, 0, null));
    }

    // ── Keyboard Null Safety ────────────────────────────────────

    @Test
    void keyPress_nullKey_throwsNPE() {
        var robot = Robot.create();
        assertThrows(NullPointerException.class, () -> robot.keyPress(null));
    }

    @Test
    void keyRelease_nullKey_throwsNPE() {
        var robot = Robot.create();
        assertThrows(NullPointerException.class, () -> robot.keyRelease(null));
    }

    @Test
    void keyType_nullKey_throwsNPE() {
        var robot = Robot.create();
        assertThrows(NullPointerException.class, () -> robot.keyType(null));
    }

    @Test
    void typeText_nullText_throwsNPE() {
        var robot = Robot.create();
        assertThrows(NullPointerException.class, () -> robot.typeText(null));
    }

    // ── Screen Argument Validation ──────────────────────────────

    @Test
    void captureRegion_zeroDimension_throwsIAE() {
        var robot = Robot.create();
        assertThrows(IllegalArgumentException.class,
                () -> robot.captureRegion(0, 0, 0, 10));
    }

    @Test
    void captureRegion_negativeDimension_throwsIAE() {
        var robot = Robot.create();
        assertThrows(IllegalArgumentException.class,
                () -> robot.captureRegion(0, 0, -5, 10));
    }

    @Test
    void captureRegion_negativeHeight_throwsIAE() {
        var robot = Robot.create();
        assertThrows(IllegalArgumentException.class,
                () -> robot.captureRegion(0, 0, 10, -1));
    }

    // ── Utility Null Safety ─────────────────────────────────────

    @Test
    void delay_nullDuration_throwsNPE() {
        var robot = Robot.create();
        assertThrows(NullPointerException.class, () -> robot.delay(null));
    }

    // ── Class Properties ────────────────────────────────────────

    @Test
    void class_isFinal() {
        assertTrue(java.lang.reflect.Modifier.isFinal(Robot.class.getModifiers()));
    }

    @Test
    void class_isPublic() {
        assertTrue(java.lang.reflect.Modifier.isPublic(Robot.class.getModifiers()));
    }
}
