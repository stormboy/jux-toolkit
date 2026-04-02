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

package com.xss.it.jux.ui.arena;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongConsumer;

/**
 * Confined arena helpers for short-lived FFI allocations.
 *
 * <p>Used for transient C string arguments within a single FFI call.
 * The arena is automatically closed when the block completes, freeing
 * all native memory allocated within it.</p>
 *
 * <p>This class is internal to the {@code jux-ui} module and should not
 * be used by application code.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class NativeArena {

    /**
     * Private constructor to prevent instantiation.
     */
    private NativeArena() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Executes a block with a confined arena, returning a result.
     * The arena is automatically closed when the block completes.
     *
     * @param block the function to execute with the arena
     * @param <T>   the return type
     * @return the result of the block
     */
    public static <T> T withArena(Function<Arena, T> block) {
        try (Arena arena = Arena.ofConfined()) {
            return block.apply(arena);
        }
    }

    /**
     * Executes a block with a confined arena (no return value).
     * The arena is automatically closed when the block completes.
     *
     * @param block the consumer to execute with the arena
     */
    public static void useArena(Consumer<Arena> block) {
        try (Arena arena = Arena.ofConfined()) {
            block.accept(arena);
        }
    }

    /**
     * Allocates a C string from a Java string, passes its address to an FFI
     * function, then automatically frees the native memory.
     *
     * @param value the Java string to convert to a null-terminated C string
     * @param fn    the FFI function that receives the C string address as a {@code long}
     */
    @SuppressWarnings("restricted")
    public static void callWithString(String value, LongConsumer fn) {
        try (Arena arena = Arena.ofConfined()) {
            fn.accept(arena.allocateFrom(value).address());
        }
    }

    /** Maximum length for native string copies (16 MB). Prevents unbounded reads from corrupted pointers. */
    private static final long MAX_STRING_LENGTH = 16L * 1024 * 1024;

    /**
     * Copies a null-terminated C string from a native pointer to a Java {@link String},
     * with a default safety limit of 16 MB.
     *
     * <p>The caller is responsible for freeing the native pointer if needed.</p>
     *
     * @param ptr the native C string pointer
     * @return the Java string, or {@code null} if the pointer is {@code null} or {@code NULL}
     */
    @SuppressWarnings("restricted")
    public static String copyString(MemorySegment ptr) {
        return copyString(ptr, MAX_STRING_LENGTH);
    }

    /**
     * Copies a null-terminated C string from a native pointer to a Java {@link String},
     * reading at most {@code maxLength} bytes.
     *
     * <p>The caller is responsible for freeing the native pointer if needed.</p>
     *
     * @param ptr       the native C string pointer
     * @param maxLength the maximum number of bytes to scan for the null terminator
     * @return the Java string, or {@code null} if the pointer is {@code null} or {@code NULL}
     */
    @SuppressWarnings("restricted")
    public static String copyString(MemorySegment ptr, long maxLength) {
        if (ptr == null || ptr.equals(MemorySegment.NULL)) {
            return null;
        }
        return ptr.reinterpret(maxLength).getString(0);
    }
}
