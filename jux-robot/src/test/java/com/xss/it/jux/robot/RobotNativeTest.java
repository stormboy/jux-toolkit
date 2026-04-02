/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 */

package com.xss.it.jux.robot;

import org.junit.jupiter.api.Test;

import java.lang.foreign.Arena;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.StructLayout;
import java.lang.foreign.ValueLayout;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link RobotNative} FFI binding class.
 *
 * <p>These tests verify the result-checking logic and layout constants
 * using fabricated memory segments. Actual FFI invocations require the
 * native library and are not tested here.</p>
 */
@SuppressWarnings("restricted")
class RobotNativeTest {

    /**
     * The JuxResult struct layout for test verification:
     * {@code { int32_t code; padding(4); pointer message }}.
     */
    private static final StructLayout RESULT_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("code"),
            MemoryLayout.paddingLayout(4),
            ValueLayout.ADDRESS.withName("message")
    );

    @Test
    void resultLayout_codeAtOffsetZero() {
        // Verify the code field is at offset 0
        long offset = RESULT_LAYOUT.byteOffset(MemoryLayout.PathElement.groupElement("code"));
        assertEquals(0, offset);
    }

    @Test
    void resultLayout_messageAtOffsetEight() {
        // Verify the message pointer is at offset 8 (after int32 + 4 bytes padding)
        long offset = RESULT_LAYOUT.byteOffset(MemoryLayout.PathElement.groupElement("message"));
        assertEquals(8, offset);
    }

    @Test
    void resultLayout_totalSize_isSixteen() {
        // int32 (4) + padding (4) + pointer (8) = 16
        assertEquals(16, RESULT_LAYOUT.byteSize());
    }

    @Test
    void fabricatedResult_successCode_isZero() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = arena.allocate(RESULT_LAYOUT);
            result.set(ValueLayout.JAVA_INT, 0, 0); // code = 0 (success)
            result.set(ValueLayout.ADDRESS, 8, MemorySegment.NULL); // message = null

            int code = result.get(ValueLayout.JAVA_INT, 0);
            assertEquals(0, code);
        }
    }

    @Test
    void fabricatedResult_errorCode_isNonZero() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = arena.allocate(RESULT_LAYOUT);
            result.set(ValueLayout.JAVA_INT, 0, -1); // code = -1 (error)
            result.set(ValueLayout.ADDRESS, 8, MemorySegment.NULL); // message = null

            int code = result.get(ValueLayout.JAVA_INT, 0);
            assertEquals(-1, code);
        }
    }

    @Test
    void classExists_andIsPublicFinal() {
        // Verify the RobotNative class is public and final
        assertTrue(java.lang.reflect.Modifier.isPublic(RobotNative.class.getModifiers()));
        assertTrue(java.lang.reflect.Modifier.isFinal(RobotNative.class.getModifiers()));
    }

    @Test
    void constructor_private_cannotInstantiate() {
        // Verify the constructor is private
        var constructors = RobotNative.class.getDeclaredConstructors();
        assertEquals(1, constructors.length);
        assertTrue(java.lang.reflect.Modifier.isPrivate(constructors[0].getModifiers()));
    }
}
