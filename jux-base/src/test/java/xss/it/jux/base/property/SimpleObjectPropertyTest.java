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

package xss.it.jux.base.property;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for {@link SimpleObjectProperty}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class SimpleObjectPropertyTest {

    @Test
    void getValue_initialValue_returnsInitial() {
        List<String> list = new ArrayList<>();
        SimpleObjectProperty<List<String>> prop = new SimpleObjectProperty<>(list);
        assertSame(list, prop.getValue());
    }

    @Test
    void setValue_nullToNonNull_firesChange() {
        SimpleObjectProperty<String> prop = new SimpleObjectProperty<>(null);
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super String>) (obs, oldVal, newVal) -> fired.set(true));

        prop.setValue("notNull");
        assertTrue(fired.get());
    }

    @Test
    void setValue_nonNullToNull_firesChange() {
        SimpleObjectProperty<String> prop = new SimpleObjectProperty<>("notNull");
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super String>) (obs, oldVal, newVal) -> fired.set(true));

        prop.setValue(null);
        assertTrue(fired.get());
    }

    @Test
    void setValue_sameReference_doesNotFire() {
        Object obj = new Object();
        SimpleObjectProperty<Object> prop = new SimpleObjectProperty<>(obj);
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super Object>) (obs, oldVal, newVal) -> fired.set(true));

        prop.setValue(obj);
        assertFalse(fired.get());
    }

    @Test
    void setValue_equalObjects_doesNotFire() {
        // Two distinct String objects that are equal via Objects.equals
        String s1 = new String("test");
        String s2 = new String("test");
        assertNotSame(s1, s2); // confirm they are distinct references

        SimpleObjectProperty<String> prop = new SimpleObjectProperty<>(s1);
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super String>) (obs, oldVal, newVal) -> fired.set(true));

        prop.setValue(s2);
        assertFalse(fired.get());
    }

    @Test
    void bind_toSource_mirrorsValue() {
        SimpleObjectProperty<Integer> source = new SimpleObjectProperty<>(42);
        SimpleObjectProperty<Integer> target = new SimpleObjectProperty<>();

        target.bind(source);
        assertEquals(42, target.getValue());

        source.setValue(99);
        assertEquals(99, target.getValue());
    }

    @Test
    void bindBidirectional_changesReflectBothWays() {
        SimpleObjectProperty<String> prop1 = new SimpleObjectProperty<>("A");
        SimpleObjectProperty<String> prop2 = new SimpleObjectProperty<>("B");

        prop1.bindBidirectional(prop2);

        // After binding, prop1 adopts prop2's value
        assertEquals("B", prop1.getValue());
        assertEquals("B", prop2.getValue());

        prop1.setValue("C");
        assertEquals("C", prop1.getValue());
        assertEquals("C", prop2.getValue());

        prop2.setValue("D");
        assertEquals("D", prop1.getValue());
        assertEquals("D", prop2.getValue());
    }
}
