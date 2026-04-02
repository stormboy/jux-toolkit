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

import java.lang.ref.PhantomReference;
import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Type-agnostic singleton registry that guarantees native memory is freed exactly once,
 * either via explicit {@link Pointer#close()} or as a GC safety net.
 *
 * <h2>How it works</h2>
 * <p>When a {@link Pointer} is registered, the registry creates a {@link PhantomReference}
 * pointing to it and stores a strong reference to that phantom in a {@link ConcurrentHashMap}
 * (preventing the phantom itself from being collected prematurely). A cleanup action
 * ({@link Runnable}) is associated with each phantom reference.
 *
 * <p>A single daemon thread blocks on the {@link ReferenceQueue}. When the GC determines
 * that a registered {@link Pointer} is unreachable, its phantom reference is enqueued.
 * The daemon thread picks it up and runs the associated cleanup action, which atomically
 * claims the native pointer via {@link AtomicLong#getAndSet(long)} and calls the
 * {@link Destructor}. If {@code close()} already freed the pointer, the {@code getAndSet(0)}
 * returns {@code 0} and the cleanup is a no-op — preventing double-free.
 *
 * <h2>Registration modes</h2>
 * <ul>
 *   <li><b>Single pointer</b> — {@link #register(Pointer, long, Destructor)}:
 *       for objects that own exactly one native handle. Returns the shared
 *       {@link AtomicLong} that both {@code close()} and the GC path use.</li>
 *   <li><b>Composite / multi-handle</b> — {@link #register(Pointer, Runnable)}:
 *       for objects that own multiple native handles and need to control teardown
 *       order. The caller provides a {@link Runnable} (typically {@code handles::freeAll})
 *       that frees everything in the correct dependency order.</li>
 * </ul>
 *
 * <h2>Thread safety</h2>
 * <p>All operations are thread-safe. The {@link ConcurrentHashMap} guards the reference map,
 * and {@link AtomicLong#getAndSet(long)} ensures only one thread (either {@code close()} or
 * the GC daemon) ever sees a non-zero pointer value.
 *
 * <h2>Important</h2>
 * <ul>
 *   <li>Never capture {@code this} (the {@link Pointer} owner) in cleanup lambdas — doing so
 *       creates a strong reference that prevents the GC from ever enqueuing the phantom.</li>
 *   <li>The daemon thread catches {@link Throwable} (not just {@link Exception}) to ensure
 *       it never dies, even if a destructor throws an {@link Error}.</li>
 * </ul>
 *
 * @author XDSSWAR
 * Created on 02/06/2026
 * Project: nfx-memory
 */
public final class PointerRegistry {

    /**
     * Queue where the GC enqueues phantom references to dead {@link Pointer} objects.
     * The cleanup daemon thread blocks on {@link ReferenceQueue#remove()} waiting for entries.
     */
    private static final ReferenceQueue<? super Pointer> QUEUE = new ReferenceQueue<>();

    /**
     * Strong-reference map from each {@link PhantomReference} to its cleanup action.
     * <p>This serves two purposes:
     * <ol>
     *   <li>Prevents the phantom reference from being GC'd before its referent dies.</li>
     *   <li>Associates each phantom with the correct destructor logic.</li>
     * </ol>
     */
    private static final ConcurrentHashMap<Reference<?>, Runnable> REFS = new ConcurrentHashMap<>();

    /**
     * Single-thread executor running the cleanup daemon. Uses a daemon thread so it
     * won't prevent JVM shutdown. Priority is set to {@code MAX_PRIORITY - 1} to ensure
     * cleanup runs promptly when references are enqueued.
     */
    private static final ExecutorService MEM_HANDLER = Executors.newFixedThreadPool(1, r->{
        Thread t = new Thread(r);
        t.setDaemon(true);
        t.setPriority(Thread.MAX_PRIORITY - 1);
        t.setName("JUX Cleanup Thread");
        return t;
    });

    /* Start the cleanup loop as soon as this class is loaded. */
    static {
        MEM_HANDLER.submit(PointerRegistry::loop);
    }

    /** Non-instantiable utility class. */
    private PointerRegistry() {}

    /**
     * Registers a composite (multi-handle) {@link Pointer} with a custom cleanup action.
     *
     * <p>Use this mode when the owner holds multiple native handles that must be freed
     * in a specific dependency order. The provided {@code cleanupAction} should atomically
     * claim and free each handle (via {@link AtomicLong#getAndSet(long)}) in the correct
     * order.
     *
     * <p><b>Warning:</b> the {@code cleanupAction} must NOT capture a reference to {@code owner}.
     * Capturing {@code owner} would prevent the GC from ever collecting it, and the cleanup
     * would never fire. Capture only the handles holder or raw longs.
     *
     * <h3>Example usage (composite pattern)</h3>
     * <pre>{@code
     *   // In constructor:
     *   PointerRegistry.register(this, (Runnable) handles::freeAll);
     *
     *   // In close():
     *   handles.freeAll();  // same method, same order, always safe
     * }</pre>
     *
     * @param <T>           the concrete {@link Pointer} type
     * @param owner         the Java object that owns the native resources
     * @param cleanupAction a {@link Runnable} that frees all native resources;
     *                      called at most once by the GC path (or never, if {@code close()} already ran it)
     */
    public static <T extends Pointer> void register(T owner, Runnable cleanupAction) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(cleanupAction, "cleanupAction");
        PhantomReference<T> ref = new PhantomReference<>(owner, QUEUE);
        REFS.put(ref, cleanupAction);
    }

    /**
     * Registers a single-handle {@link Pointer} with a type-specific {@link Destructor}.
     *
     * <p>Returns a shared {@link AtomicLong} containing the native pointer address.
     * Both the explicit {@code close()} path and the GC safety net use this same
     * {@link AtomicLong} — the first to call {@code getAndSet(0)} wins and frees the
     * pointer; the other sees {@code 0} and does nothing.
     *
     * <h3>Example usage (single-handle pattern)</h3>
     * <pre>{@code
     *   // In constructor:
     *   this.nativePtr = PointerRegistry.register(this, ptr, MyClass::nativeDestroy);
     *
     *   // In close():
     *   long p = nativePtr.getAndSet(0);
     *   if (p != 0) nativeDestroy(p);
     *
     *   // In every native-calling method:
     *   long p = nativePtr.get();
     *   if (p == 0) throw new IllegalStateException("closed");
     *   nativeDoSomething(p);
     * }</pre>
     *
     * @param <T>        the concrete {@link Pointer} type
     * @param owner      the Java object that owns the native pointer
     * @param ptr        the native pointer address (must not be {@code 0})
     * @param destructor the type-specific destructor that knows how to free this resource
     * @return a shared {@link AtomicLong} holding the pointer; use in both {@code close()} and native calls
     * @throws IllegalArgumentException if {@code ptr} is {@code 0}
     */
    public static <T extends Pointer> AtomicLong register(T owner, long ptr, Destructor destructor) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(destructor, "destructor");
        if (ptr == 0) throw new IllegalArgumentException("null native pointer");
        AtomicLong handle = new AtomicLong(ptr);
        PhantomReference<T> ref = new PhantomReference<>(owner, QUEUE);
        REFS.put(ref, () -> {
            long p = handle.getAndSet(0);
            if (p != 0) {
                destructor.free(p);
            }
        });
        return handle;
    }

    /**
     * Returns the number of registrations still alive (not yet cleaned up).
     *
     * <p>Useful for tests and leak detection — assert {@code activeCount() == 0}
     * at the end of a test suite to verify all native resources were freed.
     *
     * @return the number of active registrations
     */
    public static int activeCount() {
        return REFS.size();
    }

    /**
     * Cleanup daemon loop. Blocks on {@link ReferenceQueue#remove()} until a phantom
     * reference is enqueued (meaning the owning {@link Pointer} has been garbage collected).
     *
     * <p>For each enqueued reference:
     * <ol>
     *   <li>Removes it from {@link #REFS} (reclaiming the strong reference).</li>
     *   <li>Runs the associated cleanup action.</li>
     * </ol>
     *
     * <p>Catches {@link Throwable} (not just {@link Exception}) so the loop survives
     * even if a destructor throws an {@link Error}. Only {@link InterruptedException}
     * causes the loop to exit.
     */
    private static void loop() {
        while (true) {
            try {
                Reference<?> ref = QUEUE.remove(); // blocks until a ref is enqueued
                Runnable cleanup = REFS.remove(ref);
                if (cleanup != null) {
                    cleanup.run();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Throwable t) {
                System.err.println("[JUX Cleanup] Destructor threw: " + t);
            }
        }
    }
}
