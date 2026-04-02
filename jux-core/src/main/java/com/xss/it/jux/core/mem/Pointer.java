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

package com.xss.it.jux.core.mem;

/**
 * Base contract for all Java objects that own a native memory pointer.
 *
 * <p>Every JNI resource class should implement this interface. It extends
 * {@link AutoCloseable} so callers can use try-with-resources for deterministic
 * cleanup. If {@link #close()} is never called, the {@link PointerRegistry}
 * GC safety net will free the native memory when this object becomes unreachable.
 *
 * <h2>Implementation requirements</h2>
 * <ul>
 *   <li>Store the native pointer in an {@link java.util.concurrent.atomic.AtomicLong}
 *       (returned by {@link PointerRegistry#register(Pointer, long, Destructor)}).</li>
 *   <li>Implement {@link #close()} using {@code AtomicLong.getAndSet(0)} to atomically
 *       claim the pointer and prevent double-free.</li>
 *   <li>In {@link #ptr()}, return the current pointer value. Callers should check
 *       for {@code 0} (closed) before passing it to native methods.</li>
 * </ul>
 *
 * @author XDSSWAR
 * Created on 02/06/2026
 * Project: nfx-memory
 */
public interface Pointer extends AutoCloseable {

    /**
     * Returns the raw native pointer address, or {@code 0} if this resource
     * has already been closed / freed.
     *
     * <p>Implementations should never throw from this method. A return value
     * of {@code 0} indicates the native side has been released and no further
     * native calls should be made through this pointer.
     *
     * @return the native pointer as a {@code long}, or {@code 0} if closed
     */
    long ptr();

    /**
     * Returns {@code true} if the native pointer is still live (non-zero).
     *
     * <p>Convenience method that avoids raw {@code ptr() != 0} checks at every call site.
     *
     * @return {@code true} if the native resource has not been freed
     */
    default boolean isAlive() {
        return ptr() != 0;
    }

    /**
     * Returns the native pointer if still live, or throws if already closed.
     *
     * <p>Use this as the first line in every native-calling method to enforce
     * the "no use after close" invariant in a single expression:
     * <pre>{@code
     *   public void bind() {
     *       long p = ptrOrThrow();
     *       nativeBind(p);
     *   }
     * }</pre>
     *
     * @return the native pointer (guaranteed non-zero)
     * @throws IllegalStateException if the resource has been closed
     */
    default long ptrOrThrow() {
        long p = ptr();
        if (p == 0) throw new IllegalStateException("closed");
        return p;
    }

    /**
     * Releases the native resource held by this pointer.
     *
     * <p>Redeclared from {@link AutoCloseable#close()} to remove the checked
     * {@link Exception}, so implementors and callers don't need {@code throws} clauses.
     */
    @Override
    void close();
}
