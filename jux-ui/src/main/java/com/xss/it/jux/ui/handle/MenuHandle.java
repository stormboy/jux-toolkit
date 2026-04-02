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

package com.xss.it.jux.ui.handle;

import com.xss.it.jux.core.mem.Pointer;
import com.xss.it.jux.core.mem.PointerRegistry;
import com.xss.it.jux.ui.ffi.JuxLib;

import java.lang.foreign.MemorySegment;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Native menu handle — Pattern A (Single Handle).
 *
 * <p>Wraps a single native pointer to a menu resource. Registered with
 * {@link PointerRegistry} for GC-safe automatic cleanup.</p>
 *
 * <p>Thread-safe: concurrent {@link #close()} calls are safe —
 * {@code AtomicLong.getAndSet(0)} ensures the destructor runs exactly once.</p>
 *
 * <p>This class is internal to the {@code jux-ui} module and must not be
 * exposed in the public API.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
public final class MenuHandle implements Pointer {

    /** The native pointer, managed atomically for thread-safe close. */
    private final AtomicLong nativePtr;

    /**
     * Creates a {@code MenuHandle} from a raw native pointer address.
     *
     * @param rawPtr the native pointer from {@code jux_menu_create}
     * @return a new MenuHandle
     * @throws IllegalArgumentException if {@code rawPtr} is 0
     */
    public static MenuHandle fromRaw(long rawPtr) {
        return new MenuHandle(rawPtr);
    }

    /**
     * Creates a {@code MenuHandle} from a {@link MemorySegment} pointer.
     *
     * @param segment the pointer segment from Panama FFI
     * @return a new MenuHandle
     */
    @SuppressWarnings("restricted")
    public static MenuHandle fromSegment(MemorySegment segment) {
        return new MenuHandle(segment.address());
    }

    /**
     * Constructs and registers with {@link PointerRegistry}.
     *
     * @param rawPtr the native pointer address
     */
    private MenuHandle(long rawPtr) {
        this.nativePtr = PointerRegistry.register(this, rawPtr, JuxLib::jux_menu_destroy);
    }

    /**
     * Returns the raw native pointer value, or {@code 0} if this handle has been closed.
     *
     * @return the native pointer address, or {@code 0}
     */
    @Override
    public long ptr() {
        return nativePtr.get();
    }

    /**
     * Releases the native resource. Safe to call multiple times — only the first
     * call performs the actual destruction via atomic compare-and-set.
     */
    @Override
    public void close() {
        long p = nativePtr.getAndSet(0L);
        if (p != 0L) {
            JuxLib.jux_menu_destroy(p);
        }
    }

    /**
     * Returns the pointer as a {@link MemorySegment} for Panama FFI calls.
     *
     * @return the pointer segment
     * @throws IllegalStateException if the handle is closed
     */
    @SuppressWarnings("restricted")
    public MemorySegment segment() {
        return MemorySegment.ofAddress(ptrOrThrow());
    }
}
