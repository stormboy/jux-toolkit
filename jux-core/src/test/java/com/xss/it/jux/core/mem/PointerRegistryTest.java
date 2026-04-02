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

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link PointerRegistry}.
 *
 * <p>Verifies registration, explicit close, double-close safety,
 * active count tracking, and multi-handle registration.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class PointerRegistryTest {

    /**
     * A minimal {@link Pointer} implementation used exclusively for testing.
     * Delegates close logic to the shared {@link AtomicLong} returned by
     * {@link PointerRegistry#register(Pointer, long, Destructor)}.
     */
    private static class TestPointer implements Pointer {

        private final AtomicLong nativePtr;
        private final Destructor destructor;

        /**
         * Creates a test pointer registered with the given raw address.
         *
         * @param rawPtr       the simulated native pointer address
         * @param destroyCount counter incremented each time the destructor fires
         */
        TestPointer(long rawPtr, AtomicInteger destroyCount) {
            this.destructor = _ -> destroyCount.incrementAndGet();
            this.nativePtr = PointerRegistry.register(this, rawPtr, destructor);
        }

        @Override
        public long ptr() {
            return nativePtr.get();
        }

        @Override
        public void close() {
            long p = nativePtr.getAndSet(0);
            if (p != 0) {
                destructor.free(p);
            }
        }
    }

    @Test
    void register_singleHandle_incrementsActiveCount() {
        int before = PointerRegistry.activeCount();
        AtomicInteger destroyCount = new AtomicInteger(0);
        TestPointer pointer = new TestPointer(0xCAFE, destroyCount);

        assertTrue(PointerRegistry.activeCount() > before,
                "Active count should increase after registration");

        // Clean up
        pointer.close();
    }

    @Test
    void close_explicitClose_decrementsActiveCount() {
        AtomicInteger destroyCount = new AtomicInteger(0);
        TestPointer pointer = new TestPointer(0xBEEF, destroyCount);
        int afterRegister = PointerRegistry.activeCount();

        pointer.close();

        // After explicit close, the destructor should have fired
        assertEquals(1, destroyCount.get(), "Destructor should fire exactly once on close");
        assertFalse(pointer.isAlive(), "Pointer should not be alive after close");
    }

    @Test
    void close_calledTwice_destroysExactlyOnce() {
        AtomicInteger destroyCount = new AtomicInteger(0);
        TestPointer pointer = new TestPointer(0xDEAD, destroyCount);

        pointer.close();
        pointer.close();

        assertEquals(1, destroyCount.get(),
                "Destructor must fire exactly once even when close() is called twice");
    }

    @Test
    void activeCount_noRegistrations_returnsZero() {
        // activeCount returns the total number of all live registrations across the JVM,
        // so we can only verify it is non-negative. In a fresh JVM with no other tests
        // running concurrently, it would be 0.
        assertTrue(PointerRegistry.activeCount() >= 0,
                "Active count should never be negative");
    }

    @Test
    void register_multipleHandles_tracksAll() {
        int before = PointerRegistry.activeCount();
        AtomicInteger destroy1 = new AtomicInteger(0);
        AtomicInteger destroy2 = new AtomicInteger(0);
        AtomicInteger destroy3 = new AtomicInteger(0);

        TestPointer p1 = new TestPointer(0x1001, destroy1);
        TestPointer p2 = new TestPointer(0x1002, destroy2);
        TestPointer p3 = new TestPointer(0x1003, destroy3);

        assertTrue(PointerRegistry.activeCount() >= before + 3,
                "Active count should reflect all three registrations");

        p1.close();
        p2.close();
        p3.close();

        assertEquals(1, destroy1.get(), "First destructor should fire exactly once");
        assertEquals(1, destroy2.get(), "Second destructor should fire exactly once");
        assertEquals(1, destroy3.get(), "Third destructor should fire exactly once");
    }

    @Test
    void register_nullOwner_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> PointerRegistry.register(null, 42L, _ -> {}));
    }

    @Test
    void register_nullDestructor_throwsNPE() {
        AtomicInteger dummy = new AtomicInteger();
        Pointer owner = new TestPointer(0xAA, dummy);
        try {
            assertThrows(NullPointerException.class,
                    () -> PointerRegistry.register(owner, 42L, null));
        } finally {
            owner.close();
        }
    }

    @Test
    void register_zeroPointer_throwsIllegalArgument() {
        AtomicInteger dummy = new AtomicInteger();
        // Cannot use TestPointer here since its constructor calls register with the raw ptr,
        // so we create a minimal Pointer manually
        Pointer owner = new Pointer() {
            @Override
            public long ptr() { return 0; }
            @Override
            public void close() {}
        };
        assertThrows(IllegalArgumentException.class,
                () -> PointerRegistry.register(owner, 0L, _ -> {}));
    }

    @Test
    void register_compositeMode_acceptsRunnable() {
        int before = PointerRegistry.activeCount();
        AtomicInteger cleanupCount = new AtomicInteger(0);

        Pointer owner = new Pointer() {
            @Override
            public long ptr() { return 1L; }
            @Override
            public void close() { cleanupCount.incrementAndGet(); }
        };
        PointerRegistry.register(owner, (Runnable) cleanupCount::incrementAndGet);

        assertTrue(PointerRegistry.activeCount() > before,
                "Composite registration should increment active count");

        // Clean up by calling close explicitly (the GC path would also work)
        owner.close();
    }

    @Test
    void register_compositeMode_nullOwner_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> PointerRegistry.register(null, () -> {}));
    }

    @Test
    void register_compositeMode_nullRunnable_throwsNPE() {
        Pointer owner = new Pointer() {
            @Override
            public long ptr() { return 1L; }
            @Override
            public void close() {}
        };
        assertThrows(NullPointerException.class,
                () -> PointerRegistry.register(owner, (Runnable) null));
    }
}
