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

/**
 * Memory management primitives for native pointer lifecycle.
 *
 * <p>This package provides the core abstractions for safely managing native
 * memory pointers obtained through Panama FFI. Every native resource in Jux
 * (windows, webviews, menus, tray icons) is tracked through these types.</p>
 *
 * <h2>Key types</h2>
 * <ul>
 *   <li>{@link com.xss.it.jux.core.mem.Pointer} — base contract for all Java
 *       objects that own a native memory pointer. Extends {@link AutoCloseable}
 *       for deterministic cleanup via try-with-resources.</li>
 *   <li>{@link com.xss.it.jux.core.mem.PointerRegistry} — GC safety net that
 *       ensures native memory is freed even if {@code close()} is never called.
 *       Uses {@link java.lang.ref.PhantomReference} and a daemon cleanup thread
 *       to detect unreachable pointers and invoke their destructors.</li>
 *   <li>{@link com.xss.it.jux.core.mem.Destructor} — functional interface for
 *       the native free function (e.g., {@code jux_window_destroy(long)}).</li>
 * </ul>
 *
 * <h2>Thread safety</h2>
 * <p>All types in this package are thread-safe. {@code Pointer} implementations
 * use {@link java.util.concurrent.atomic.AtomicLong} for the native address,
 * and {@code AtomicLong.getAndSet(0)} guarantees that the destructor runs
 * exactly once — whether from an explicit {@code close()} call or from the
 * GC cleanup daemon.</p>
 *
 * <h2>Design patterns</h2>
 * <ul>
 *   <li><b>Pattern A (Single Handle)</b> — one {@code AtomicLong} per pointer,
 *       returned by {@code PointerRegistry.register(owner, ptr, destructor)}.</li>
 *   <li><b>Pattern B (Composite Handle)</b> — inner {@code Resources} class
 *       holds multiple pointers, registered via
 *       {@code PointerRegistry.register(owner, cleanupRunnable)}.</li>
 * </ul>
 *
 * @see com.xss.it.jux.core.mem.Pointer
 * @see com.xss.it.jux.core.mem.PointerRegistry
 * @see com.xss.it.jux.core.mem.Destructor
 */
package com.xss.it.jux.core.mem;
