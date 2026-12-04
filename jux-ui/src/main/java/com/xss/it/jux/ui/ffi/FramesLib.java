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
package com.xss.it.jux.ui.ffi;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

/**
 * Downcalls for raw video frames served over {@code jux://} (c-abi/src/frames.rs).
 *
 * <p>{@code jux_frames_publish} has two handles: one for native memory, and a critical one that may also read
 * a heap segment (a {@code byte[]}) in place, so Java pixels are never copied to native memory first. The
 * native side copies the pixels once, quickly, without calling back into Java, as a critical call requires.</p>
 */
@SuppressWarnings("restricted")
public final class FramesLib {

    private static final Linker LINKER = Linker.nativeLinker();

    private static final MethodHandle OPEN;
    private static final MethodHandle CLOSE;
    private static final MethodHandle PUBLISH;
    private static final MethodHandle PUBLISH_HEAP;

    static {
        JuxLib.jux_abi_version(); // loads the native library
        SymbolLookup lookup = SymbolLookup.loaderLookup();
        FunctionDescriptor nameOnly = FunctionDescriptor.of(JuxLib.RESULT_LAYOUT, ValueLayout.ADDRESS);
        FunctionDescriptor publish = FunctionDescriptor.of(JuxLib.RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_BYTE);
        OPEN = LINKER.downcallHandle(find(lookup, "jux_frames_open"), nameOnly);
        CLOSE = LINKER.downcallHandle(find(lookup, "jux_frames_close"), nameOnly);
        PUBLISH = LINKER.downcallHandle(find(lookup, "jux_frames_publish"), publish);
        PUBLISH_HEAP = LINKER.downcallHandle(find(lookup, "jux_frames_publish"), publish, Linker.Option.critical(true));
    }

    private FramesLib() {
    }

    private static MemorySegment find(SymbolLookup lookup, String name) {
        return lookup.find(name).orElseThrow(() -> new UnsatisfiedLinkError("Symbol not found: " + name));
    }

    public static void open(String name) {
        callWithName(OPEN, "jux_frames_open", name);
    }

    public static void close(String name) {
        callWithName(CLOSE, "jux_frames_close", name);
    }

    /**
     * Publishes a frame. {@code pixels} may be native or heap memory.
     */
    public static void publish(String name, MemorySegment pixels, int width, int height, int stride, byte format) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment nameSeg = arena.allocateFrom(name);
            MethodHandle handle = pixels.isNative() ? PUBLISH : PUBLISH_HEAP;
            MemorySegment result = (MemorySegment) handle.invokeExact((SegmentAllocator) arena, nameSeg, pixels,
                    width, height, stride, format);
            JuxLib.checkResult(result, "jux_frames_publish");
        } catch (RuntimeException e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }

    private static void callWithName(MethodHandle handle, String context, String name) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) handle.invokeExact((SegmentAllocator) arena, arena.allocateFrom(name));
            JuxLib.checkResult(result, context);
        } catch (RuntimeException e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }
}
