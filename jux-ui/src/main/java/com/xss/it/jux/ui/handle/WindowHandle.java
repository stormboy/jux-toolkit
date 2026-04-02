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
 * Native window handle — Pattern A (Single Handle).
 *
 * <p>Wraps a single native pointer to a window. Registered with
 * {@link PointerRegistry} for GC-safe automatic cleanup.</p>
 *
 * <p>Thread-safe: concurrent {@link #close()} calls are safe —
 * {@code AtomicLong.getAndSet(0)} ensures the destructor runs exactly once.</p>
 *
 * <p>This class is internal to the {@code jux-ui} module and must not be
 * exposed in the public API.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class WindowHandle implements Pointer {

    /** The native pointer, managed atomically for thread-safe close. */
    private final AtomicLong nativePtr;

    /**
     * Creates a {@code WindowHandle} from a raw native pointer address.
     *
     * @param rawPtr the native pointer from {@code jux_window_create}
     * @return a new WindowHandle
     * @throws IllegalArgumentException if {@code rawPtr} is 0
     */
    public static WindowHandle fromRaw(long rawPtr) {
        return new WindowHandle(rawPtr);
    }

    /**
     * Creates a {@code WindowHandle} from a {@link MemorySegment} pointer.
     *
     * @param segment the pointer segment from Panama FFI
     * @return a new WindowHandle
     */
    @SuppressWarnings("restricted")
    public static WindowHandle fromSegment(MemorySegment segment) {
        return new WindowHandle(segment.address());
    }

    /**
     * Constructs and registers with {@link PointerRegistry}.
     *
     * @param rawPtr the native pointer address
     */
    private WindowHandle(long rawPtr) {
        this.nativePtr = PointerRegistry.register(this, rawPtr, JuxLib::jux_window_destroy);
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
            JuxLib.jux_window_destroy(p);
        }
    }

    /**
     * Relinquishes ownership of the native pointer without calling the destructor.
     *
     * <p>Used when native-side code takes responsibility for freeing the resource
     * (e.g., a secondary window's event loop thread reclaims the {@code JuxWindow}
     * on {@code CloseWindow}). After this call, both {@link #close()} and the
     * {@link PointerRegistry} GC safety net become no-ops for this handle.</p>
     */
    public void release() {
        nativePtr.set(0L);
    }

    /**
     * Returns the pointer as a {@link MemorySegment} if still live, or {@code null} if closed.
     *
     * <p>Atomically reads the pointer in a single operation, eliminating the
     * TOCTOU race between {@link #isAlive()} and {@link #segment()}. Preferred
     * in property listeners and other contexts where the handle may close
     * concurrently.</p>
     *
     * @return the pointer segment, or {@code null} if the handle is closed
     */
    @SuppressWarnings("restricted")
    public MemorySegment trySegment() {
        long p = nativePtr.get();
        return p != 0 ? MemorySegment.ofAddress(p) : null;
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
