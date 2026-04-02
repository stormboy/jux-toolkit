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
 * Native application handle — Pattern B (Composite Handle).
 *
 * <p>Holds multiple native pointers (app + event loop proxy) that must be freed
 * in a specific dependency order. The inner {@link Resources} class avoids
 * capturing {@code this}, which would prevent GC collection.</p>
 *
 * <p>Thread-safe: concurrent {@link #close()} calls are safe.</p>
 *
 * <p>This class is internal to the {@code jux-ui} module and must not be
 * exposed in the public API.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class AppHandle implements Pointer {

    /**
     * Inner class holds ALL native pointers — never references AppHandle.
     * Capturing {@code this} would prevent the PhantomReference from firing.
     */
    private static final class Resources {

        /** The native app pointer. */
        final AtomicLong appPtr = new AtomicLong();

        /** The native event loop proxy pointer. */
        final AtomicLong loopProxyPtr = new AtomicLong();

        /**
         * Initializes with raw pointer values.
         *
         * @param app       the app pointer
         * @param loopProxy the loop proxy pointer
         */
        Resources(long app, long loopProxy) {
            appPtr.set(app);
            loopProxyPtr.set(loopProxy);
        }

        /**
         * Frees all resources in the correct dependency order.
         * Loop proxy must be freed before the app handle.
         */
        void freeAll() {
            long lp = loopProxyPtr.getAndSet(0L);
            if (lp != 0L) {
                JuxLib.jux_event_loop_proxy_destroy(lp);
            }
            long ap = appPtr.getAndSet(0L);
            if (ap != 0L) {
                JuxLib.jux_app_destroy(ap);
            }
        }
    }

    /** The inner resource holder (not captured by {@code this}). */
    private final Resources res;

    /**
     * Creates an {@code AppHandle} from raw native pointer addresses.
     *
     * @param appPtr       the native app pointer from {@code jux_app_create}
     * @param loopProxyPtr the native event loop proxy pointer
     * @throws IllegalArgumentException if {@code appPtr} is 0
     */
    public AppHandle(long appPtr, long loopProxyPtr) {
        if (appPtr == 0L) {
            throw new IllegalArgumentException("null appPtr");
        }
        this.res = new Resources(appPtr, loopProxyPtr);
        PointerRegistry.register(this, (Runnable) res::freeAll);
    }

    /**
     * Returns the raw native pointer value, or {@code 0} if this handle has been closed.
     *
     * @return the native pointer address, or {@code 0}
     */
    @Override
    public long ptr() {
        return res.appPtr.get();
    }

    /**
     * Releases the native resource. Safe to call multiple times — only the first
     * call performs the actual destruction via atomic compare-and-set.
     */
    @Override
    public void close() {
        res.freeAll();
    }

    /**
     * Returns the app pointer as a {@link MemorySegment} for Panama FFI calls.
     *
     * @return the app pointer segment
     * @throws IllegalStateException if the handle is closed
     */
    @SuppressWarnings("restricted")
    public MemorySegment segment() {
        return MemorySegment.ofAddress(ptrOrThrow());
    }

    /**
     * Returns the event loop proxy pointer value.
     *
     * @return the loop proxy pointer, or 0 if closed
     */
    public long loopProxyPtr() {
        return res.loopProxyPtr.get();
    }

    /**
     * Returns the event loop proxy pointer as a {@link MemorySegment}.
     *
     * @return the proxy pointer segment
     * @throws IllegalStateException if the proxy pointer is 0
     */
    @SuppressWarnings("restricted")
    public MemorySegment loopProxySegment() {
        long lp = res.loopProxyPtr.get();
        if (lp == 0L) {
            throw new IllegalStateException("Event loop proxy is closed");
        }
        return MemorySegment.ofAddress(lp);
    }
}
