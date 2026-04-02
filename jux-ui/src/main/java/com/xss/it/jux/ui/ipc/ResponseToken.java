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

package com.xss.it.jux.ui.ipc;

import com.xss.it.jux.core.mem.Pointer;
import com.xss.it.jux.core.mem.PointerRegistry;
import com.xss.it.jux.ui.ffi.JuxLib;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * IPC response token — Pattern C (Shared Handle).
 *
 * <p>Held by both the command dispatcher and the callback. Reference-counted
 * to ensure the native response slot is freed exactly once, even under
 * concurrent access from multiple threads.</p>
 *
 * <p>Thread-safe: all operations use atomic primitives.</p>
 *
 * <p>This class is internal to the {@code jux-ui} module and must not be
 * exposed in the public API.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class ResponseToken implements Pointer {

    /** The native pointer, managed atomically. */
    private final AtomicLong nativePtr;

    /** Reference count for shared ownership. */
    private final AtomicInteger refCount = new AtomicInteger(1);

    /**
     * Creates a new response token wrapping a raw native pointer.
     *
     * @param rawPtr the native response token pointer
     * @throws IllegalArgumentException if {@code rawPtr} is 0
     */
    public ResponseToken(long rawPtr) {
        this.nativePtr = PointerRegistry.register(
            this, rawPtr, JuxLib::jux_response_token_drop
        );
    }

    /**
     * Increments the reference count and returns this token for chaining.
     *
     * @return this token
     * @throws IllegalStateException if the token has already been fully released
     */
    public ResponseToken retain() {
        int prev = refCount.getAndIncrement();
        if (prev <= 0) {
            refCount.decrementAndGet();
            throw new IllegalStateException("ResponseToken already released");
        }
        return this;
    }

    /**
     * Decrements the reference count. When it reaches zero, the native token is freed.
     * Uses {@code getAndDecrement()} so only the thread that transitions 1 to 0 performs
     * cleanup, eliminating the race window between refCount check and pointer swap.
     */
    public void release() {
        int prev = refCount.getAndDecrement();
        if (prev == 1) {
            // We are the one who brought it from 1 to 0 — clean up
            long p = nativePtr.getAndSet(0L);
            if (p != 0L) {
                JuxLib.jux_response_token_drop(p);
            }
        } else if (prev <= 0) {
            // Already fully released — restore count and signal error
            refCount.getAndIncrement();
            throw new IllegalStateException("ResponseToken already fully released");
        }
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
     *
     * <p>Equivalent to {@link #release()}.</p>
     */
    @Override
    public void close() {
        release();
    }
}
