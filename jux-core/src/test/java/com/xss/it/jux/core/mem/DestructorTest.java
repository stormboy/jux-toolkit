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

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link Destructor}.
 *
 * <p>Verifies the functional interface contract: a destructor receives
 * a raw pointer address and executes cleanup logic.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class DestructorTest {

    @Test
    void free_calledWithPointer_executesCleanup() {
        AtomicLong freed = new AtomicLong(0);
        Destructor destructor = freed::set;

        destructor.free(0xCAFEBABE);

        assertEquals(0xCAFEBABE, freed.get(),
                "Destructor should receive the exact pointer value");
    }

    @Test
    void free_calledMultipleTimes_executesEachTime() {
        AtomicLong callCount = new AtomicLong(0);
        Destructor destructor = _ -> callCount.incrementAndGet();

        destructor.free(100);
        destructor.free(200);
        destructor.free(300);

        assertEquals(3, callCount.get(),
                "Destructor is a plain function and should execute on every call");
    }

    @Test
    void free_withZero_executesNormally() {
        AtomicLong freed = new AtomicLong(-1);
        Destructor destructor = freed::set;

        destructor.free(0);

        assertEquals(0, freed.get(),
                "Destructor should accept 0 as a valid argument (caller decides no-op)");
    }

    @Test
    void free_asMethodReference_works() {
        // Verify that Destructor can be used as a method reference
        AtomicLong target = new AtomicLong(0);
        Destructor destructor = target::set;

        destructor.free(42);

        assertEquals(42, target.get());
    }

    @Test
    void free_asLambda_works() {
        long[] captured = {0};
        Destructor destructor = ptr -> captured[0] = ptr;

        destructor.free(0xDEADBEEF);

        assertEquals(0xDEADBEEF, captured[0]);
    }
}
