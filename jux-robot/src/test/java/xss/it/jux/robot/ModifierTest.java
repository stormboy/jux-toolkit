/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 */

package xss.it.jux.robot;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link Modifier} enum.
 */
class ModifierTest {

    @Test
    void nativeBit_shift_returns1() {
        assertEquals(1, Modifier.SHIFT.nativeBit());
    }

    @Test
    void nativeBit_control_returns2() {
        assertEquals(2, Modifier.CONTROL.nativeBit());
    }

    @Test
    void nativeBit_alt_returns4() {
        assertEquals(4, Modifier.ALT.nativeBit());
    }

    @Test
    void nativeBit_meta_returns8() {
        assertEquals(8, Modifier.META.nativeBit());
    }

    @Test
    void values_fourModifiers() {
        Modifier[] values = Modifier.values();
        assertEquals(4, values.length);
        assertArrayEquals(
                new Modifier[]{Modifier.SHIFT, Modifier.CONTROL, Modifier.ALT, Modifier.META},
                values
        );
    }

    @Test
    void nativeBits_areUniquePowersOfTwo() {
        Modifier[] values = Modifier.values();
        long distinctBits = Arrays.stream(values)
                .mapToInt(Modifier::nativeBit)
                .distinct()
                .count();
        assertEquals(values.length, distinctBits);

        // Each must be a power of two
        for (Modifier m : values) {
            int bit = m.nativeBit();
            assertTrue(bit > 0 && (bit & (bit - 1)) == 0,
                    m.name() + " nativeBit " + bit + " is not a power of two");
        }
    }

    @Test
    void toBitmask_empty_returnsZero() {
        assertEquals(0, Modifier.toBitmask());
    }

    @Test
    void toBitmask_single_returnsBit() {
        assertEquals(1, Modifier.toBitmask(Modifier.SHIFT));
        assertEquals(2, Modifier.toBitmask(Modifier.CONTROL));
        assertEquals(4, Modifier.toBitmask(Modifier.ALT));
        assertEquals(8, Modifier.toBitmask(Modifier.META));
    }

    @Test
    void toBitmask_ctrlShift_returns3() {
        assertEquals(3, Modifier.toBitmask(Modifier.CONTROL, Modifier.SHIFT));
    }

    @Test
    void toBitmask_ctrlAlt_returns6() {
        assertEquals(6, Modifier.toBitmask(Modifier.CONTROL, Modifier.ALT));
    }

    @Test
    void toBitmask_all_returns15() {
        assertEquals(15, Modifier.toBitmask(
                Modifier.SHIFT, Modifier.CONTROL, Modifier.ALT, Modifier.META));
    }

    @Test
    void toBitmask_duplicates_sameResult() {
        assertEquals(1, Modifier.toBitmask(Modifier.SHIFT, Modifier.SHIFT));
    }

    @Test
    void toBitmask_nullArray_throwsNPE() {
        assertThrows(NullPointerException.class, () -> Modifier.toBitmask((Modifier[]) null));
    }

    @Test
    void valueOf_validName_returnsModifier() {
        assertEquals(Modifier.SHIFT, Modifier.valueOf("SHIFT"));
        assertEquals(Modifier.CONTROL, Modifier.valueOf("CONTROL"));
        assertEquals(Modifier.ALT, Modifier.valueOf("ALT"));
        assertEquals(Modifier.META, Modifier.valueOf("META"));
    }

    @Test
    void valueOf_invalidName_throwsIAE() {
        assertThrows(IllegalArgumentException.class, () -> Modifier.valueOf("INVALID"));
    }
}
