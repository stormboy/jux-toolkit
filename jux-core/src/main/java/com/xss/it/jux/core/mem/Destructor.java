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
 * A type-specific destructor responsible for releasing a single native resource
 * identified by its raw pointer address.
 *
 * <p>Each native resource type provides its own {@code Destructor} implementation
 * that knows how to properly tear down that specific kind of resource. For example,
 * a texture destructor would delete the GPU handle and free the pixel buffer, while
 * a socket destructor would shut down TLS, close the file descriptor, and free the struct.
 *
 * <p>Destructors are passed to {@link PointerRegistry#register(Pointer, long, Destructor)}
 * at registration time, typically as a method reference:
 * <pre>{@code
 *   // Each class passes its own native destroy function
 *   PointerRegistry.register(this, ptr, NativeTexture::nativeDestroy);
 *   PointerRegistry.register(this, ptr, NativeSocket::nativeClose);
 * }</pre>
 *
 * <h2>Contract</h2>
 * <ul>
 *   <li>Implementations <b>must be idempotent</b> — calling {@code free(0)} must be a no-op.</li>
 *   <li>Implementations must not throw exceptions. Errors during cleanup should be
 *       logged rather than propagated.</li>
 *   <li>The {@code ptr} parameter is a raw {@code long} (not a {@link Pointer}) because at
 *       GC cleanup time the owning Java object is already dead; only the raw address survives
 *       inside the {@link java.util.concurrent.atomic.AtomicLong}.</li>
 * </ul>
 *
 * @author XDSSWAR
 * Created on 02/06/2026
 * Project: nfx-memory
 */
@FunctionalInterface
public interface Destructor {

    /**
     * Releases the native resource at the given pointer address.
     *
     * <p>Called either from an explicit {@link Pointer#close()} or from the
     * {@link PointerRegistry} GC safety net. Guaranteed to be invoked at most
     * once with a non-zero value thanks to {@link java.util.concurrent.atomic.AtomicLong#getAndSet(long)}.
     *
     * @param ptr the native pointer address to free; {@code 0} means already freed (no-op)
     */
    void free(long ptr);
}
