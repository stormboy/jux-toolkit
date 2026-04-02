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
 * Native tray icon handle — Pattern A (Single Handle).
 *
 * <p>Wraps a single native pointer to a system tray icon resource. Registered
 * with {@link PointerRegistry} for GC-safe automatic cleanup.</p>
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
public final class TrayHandle implements Pointer {

    /** The native pointer, managed atomically for thread-safe close. */
    private final AtomicLong nativePtr;

    /**
     * Creates a {@code TrayHandle} from a raw native pointer address.
     *
     * @param rawPtr the native pointer from {@code jux_tray_create}
     * @return a new TrayHandle
     * @throws IllegalArgumentException if {@code rawPtr} is 0
     */
    public static TrayHandle fromRaw(long rawPtr) {
        return new TrayHandle(rawPtr);
    }

    /**
     * Creates a {@code TrayHandle} from a {@link MemorySegment} pointer.
     *
     * @param segment the pointer segment from Panama FFI
     * @return a new TrayHandle
     */
    @SuppressWarnings("restricted")
    public static TrayHandle fromSegment(MemorySegment segment) {
        return new TrayHandle(segment.address());
    }

    /**
     * Constructs and registers with {@link PointerRegistry}.
     *
     * @param rawPtr the native pointer address
     */
    private TrayHandle(long rawPtr) {
        this.nativePtr = PointerRegistry.register(this, rawPtr, JuxLib::jux_tray_destroy);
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
            JuxLib.jux_tray_destroy(p);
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
