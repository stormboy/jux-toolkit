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

package xss.it.demo.pages;

import org.junit.jupiter.api.Test;
import xss.it.jux.base.property.*;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for property features demonstrated in {@link PropertiesPage}.
 *
 * <p>Tests the core property behavior that the demo page showcases:
 * creation, listeners, read-only wrappers. Does not test DOM rendering.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
class PropertiesPageTest {

    // ── StringProperty ──

    @Test
    void stringProperty_setValue_firesChangeListener() {
        var prop = new SimpleStringProperty("initial");
        var captured = new AtomicReference<String[]>();

        prop.addListener((obs, oldVal, newVal) ->
                captured.set(new String[]{oldVal, newVal}));

        prop.setValue("updated");
        assertNotNull(captured.get());
        assertEquals("initial", captured.get()[0]);
        assertEquals("updated", captured.get()[1]);
    }

    @Test
    void stringProperty_sameValue_doesNotFireListener() {
        var prop = new SimpleStringProperty("same");
        var fired = new java.util.concurrent.atomic.AtomicBoolean(false);

        prop.addListener((obs, oldVal, newVal) -> fired.set(true));

        prop.setValue("same");
        assertFalse(fired.get());
    }

    // ── IntegerProperty ──

    @Test
    void integerProperty_setValue_firesChangeListener() {
        var prop = new SimpleIntegerProperty(10);
        var captured = new AtomicReference<int[]>();

        prop.addListener((obs, oldVal, newVal) ->
                captured.set(new int[]{oldVal.intValue(), newVal.intValue()}));

        prop.setValue(42);
        assertNotNull(captured.get());
        assertEquals(10, captured.get()[0]);
        assertEquals(42, captured.get()[1]);
    }

    // ── DoubleProperty ──

    @Test
    void doubleProperty_setValue_firesChangeListener() {
        var prop = new SimpleDoubleProperty(1.0);
        var captured = new AtomicReference<double[]>();

        prop.addListener((obs, oldVal, newVal) ->
                captured.set(new double[]{oldVal.doubleValue(), newVal.doubleValue()}));

        prop.setValue(3.14);
        assertNotNull(captured.get());
        assertEquals(1.0, captured.get()[0], 0.001);
        assertEquals(3.14, captured.get()[1], 0.001);
    }

    // ── BooleanProperty ──

    @Test
    void booleanProperty_setValue_firesChangeListener() {
        var prop = new SimpleBooleanProperty(false);
        var captured = new AtomicReference<boolean[]>();

        prop.addListener((obs, oldVal, newVal) ->
                captured.set(new boolean[]{oldVal, newVal}));

        prop.setValue(true);
        assertNotNull(captured.get());
        assertFalse(captured.get()[0]);
        assertTrue(captured.get()[1]);
    }

    // ── LongProperty ──

    @Test
    void longProperty_setValue_firesChangeListener() {
        var prop = new SimpleLongProperty(100L);
        var captured = new AtomicReference<long[]>();

        prop.addListener((obs, oldVal, newVal) ->
                captured.set(new long[]{oldVal.longValue(), newVal.longValue()}));

        prop.setValue(999L);
        assertNotNull(captured.get());
        assertEquals(100L, captured.get()[0]);
        assertEquals(999L, captured.get()[1]);
    }

    // ── FloatProperty ──

    @Test
    void floatProperty_setValue_firesChangeListener() {
        var prop = new SimpleFloatProperty(1.5f);
        var captured = new AtomicReference<float[]>();

        prop.addListener((obs, oldVal, newVal) ->
                captured.set(new float[]{oldVal.floatValue(), newVal.floatValue()}));

        prop.setValue(2.5f);
        assertNotNull(captured.get());
        assertEquals(1.5f, captured.get()[0], 0.001f);
        assertEquals(2.5f, captured.get()[1], 0.001f);
    }

    // ── ObjectProperty ──

    @Test
    void objectProperty_setValue_firesChangeListener() {
        var prop = new SimpleObjectProperty<>("hello");
        var captured = new AtomicReference<String[]>();

        prop.addListener((obs, oldVal, newVal) ->
                captured.set(new String[]{oldVal, newVal}));

        prop.setValue("world");
        assertNotNull(captured.get());
        assertEquals("hello", captured.get()[0]);
        assertEquals("world", captured.get()[1]);
    }

    // ── ReadOnly wrapper ──

    @Test
    void readOnlyWrapper_internalSet_updatesReadOnlyView() {
        var wrapper = new ReadOnlyStringWrapper("start");
        ReadOnlyStringProperty readOnly = wrapper.getReadOnlyProperty();

        assertEquals("start", readOnly.getValue());

        wrapper.setValue("changed");
        assertEquals("changed", readOnly.getValue());
    }

    @Test
    void readOnlyWrapper_readOnlyView_firesListener() {
        var wrapper = new ReadOnlyStringWrapper("a");
        ReadOnlyStringProperty readOnly = wrapper.getReadOnlyProperty();
        var captured = new AtomicReference<String>();

        readOnly.addListener((obs, oldVal, newVal) -> captured.set(newVal));

        wrapper.setValue("b");
        assertEquals("b", captured.get());
    }

    // ── InvalidationListener ──

    @Test
    void stringProperty_invalidationListener_firesOnChange() {
        var prop = new SimpleStringProperty("x");
        var fired = new java.util.concurrent.atomic.AtomicBoolean(false);

        prop.addListener(observable -> fired.set(true));

        prop.setValue("y");
        assertTrue(fired.get());
    }

    // ── Multiple listeners ──

    @Test
    void stringProperty_multipleListeners_allNotified() {
        var prop = new SimpleStringProperty("start");
        var count = new java.util.concurrent.atomic.AtomicInteger(0);

        prop.addListener((obs, o, n) -> count.incrementAndGet());
        prop.addListener((obs, o, n) -> count.incrementAndGet());
        prop.addListener((obs, o, n) -> count.incrementAndGet());

        prop.setValue("end");
        assertEquals(3, count.get());
    }

    // ── Remove listener ──

    @Test
    void stringProperty_removeListener_noNotification() {
        var prop = new SimpleStringProperty("a");
        var fired = new java.util.concurrent.atomic.AtomicBoolean(false);

        ChangeListener<String> listener = (obs, o, n) -> fired.set(true);
        prop.addListener(listener);
        prop.removeListener(listener);

        prop.setValue("b");
        assertFalse(fired.get());
    }
}
