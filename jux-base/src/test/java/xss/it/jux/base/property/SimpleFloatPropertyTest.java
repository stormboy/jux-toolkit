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

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for {@link SimpleFloatProperty}.
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class SimpleFloatPropertyTest {

    @Test
    void get_defaultConstructor_returnsZero() {
        SimpleFloatProperty prop = new SimpleFloatProperty();
        assertEquals(0.0f, prop.get(), 0.0f);
    }

    @Test
    void get_initialValue_returnsInitial() {
        SimpleFloatProperty prop = new SimpleFloatProperty(3.14f);
        assertEquals(3.14f, prop.get(), 0.0f);
    }

    @Test
    void getValue_returnsBoxedValue() {
        SimpleFloatProperty prop = new SimpleFloatProperty(1.5f);
        assertEquals(1.5f, prop.getValue().floatValue(), 0.0f);
    }

    @Test
    void set_newValue_updatesValue() {
        SimpleFloatProperty prop = new SimpleFloatProperty();
        prop.set(2.5f);
        assertEquals(2.5f, prop.get(), 0.0f);
    }

    @Test
    void set_sameValue_doesNotFireListener() {
        SimpleFloatProperty prop = new SimpleFloatProperty(1.0f);
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> fired.set(true));

        prop.set(1.0f);
        assertFalse(fired.get());
    }

    @Test
    void set_differentValue_firesChangeListener() {
        SimpleFloatProperty prop = new SimpleFloatProperty(1.0f);
        AtomicReference<ObservableValue<?>> capturedObs = new AtomicReference<>();
        AtomicReference<Number> capturedOld = new AtomicReference<>();
        AtomicReference<Number> capturedNew = new AtomicReference<>();

        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> {
            capturedObs.set(obs);
            capturedOld.set(oldVal);
            capturedNew.set(newVal);
        });

        prop.set(2.0f);

        assertSame(prop, capturedObs.get());
        assertEquals(1.0f, capturedOld.get().floatValue(), 0.0f);
        assertEquals(2.0f, capturedNew.get().floatValue(), 0.0f);
    }

    @Test
    void addListener_changeListener_receivesCorrectTriple() {
        SimpleFloatProperty prop = new SimpleFloatProperty(10.0f);
        AtomicReference<ObservableValue<?>> capturedObs = new AtomicReference<>();
        AtomicReference<Number> capturedOld = new AtomicReference<>();
        AtomicReference<Number> capturedNew = new AtomicReference<>();

        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> {
            capturedObs.set(obs);
            capturedOld.set(oldVal);
            capturedNew.set(newVal);
        });

        prop.set(20.0f);

        assertSame(prop, capturedObs.get());
        assertEquals(10.0f, capturedOld.get().floatValue(), 0.0f);
        assertEquals(20.0f, capturedNew.get().floatValue(), 0.0f);
    }

    @Test
    void addListener_multipleListeners_allNotified() {
        SimpleFloatProperty prop = new SimpleFloatProperty(0.0f);
        AtomicInteger count = new AtomicInteger(0);

        ChangeListener<? super Number> listener1 = (obs, o, n) -> count.incrementAndGet();
        ChangeListener<? super Number> listener2 = (obs, o, n) -> count.incrementAndGet();
        ChangeListener<? super Number> listener3 = (obs, o, n) -> count.incrementAndGet();

        prop.addListener(listener1);
        prop.addListener(listener2);
        prop.addListener(listener3);

        prop.set(1.0f);
        assertEquals(3, count.get());
    }

    @Test
    void removeListener_afterRemoval_noNotification() {
        SimpleFloatProperty prop = new SimpleFloatProperty(0.0f);
        AtomicBoolean fired = new AtomicBoolean(false);
        ChangeListener<? super Number> listener = (obs, o, n) -> fired.set(true);

        prop.addListener(listener);
        prop.removeListener(listener);

        prop.set(1.0f);
        assertFalse(fired.get());
    }

    @Test
    void addListener_invalidationListener_firesOnChange() {
        SimpleFloatProperty prop = new SimpleFloatProperty(0.0f);
        AtomicBoolean fired = new AtomicBoolean(false);
        InvalidationListener listener = observable -> fired.set(true);

        prop.addListener(listener);
        prop.set(5.0f);

        assertTrue(fired.get());
    }

    @Test
    void removeListener_invalidation_afterRemoval_noNotification() {
        SimpleFloatProperty prop = new SimpleFloatProperty(0.0f);
        AtomicBoolean fired = new AtomicBoolean(false);
        InvalidationListener listener = observable -> fired.set(true);

        prop.addListener(listener);
        prop.removeListener(listener);

        prop.set(5.0f);
        assertFalse(fired.get());
    }

    @Test
    void bind_toSource_mirrorsValue() {
        SimpleFloatProperty source = new SimpleFloatProperty(3.14f);
        SimpleFloatProperty target = new SimpleFloatProperty();

        target.bind(source);
        assertEquals(3.14f, target.get(), 0.0f);
    }

    @Test
    void bind_sourceChanges_thisUpdates() {
        SimpleFloatProperty source = new SimpleFloatProperty(1.0f);
        SimpleFloatProperty target = new SimpleFloatProperty();

        target.bind(source);
        source.set(2.0f);

        assertEquals(2.0f, target.get(), 0.0f);
    }

    @Test
    void set_whileBound_throwsIllegalState() {
        SimpleFloatProperty source = new SimpleFloatProperty(1.0f);
        SimpleFloatProperty target = new SimpleFloatProperty();

        target.bind(source);

        assertThrows(IllegalStateException.class, () -> target.set(99.0f));
    }

    @Test
    void unbind_afterBind_allowsManualSet() {
        SimpleFloatProperty source = new SimpleFloatProperty(1.0f);
        SimpleFloatProperty target = new SimpleFloatProperty();

        target.bind(source);
        target.unbind();

        assertDoesNotThrow(() -> target.set(77.0f));
        assertEquals(77.0f, target.get(), 0.0f);
    }

    @Test
    void bindBidirectional_changesReflectBothWays() {
        SimpleFloatProperty prop1 = new SimpleFloatProperty(1.0f);
        SimpleFloatProperty prop2 = new SimpleFloatProperty(2.0f);

        prop1.bindBidirectional(prop2);

        // After binding, prop1 should take prop2's value
        assertEquals(2.0f, prop1.get(), 0.0f);
        assertEquals(2.0f, prop2.get(), 0.0f);

        prop1.set(3.0f);
        assertEquals(3.0f, prop1.get(), 0.0f);
        assertEquals(3.0f, prop2.get(), 0.0f);

        prop2.set(4.0f);
        assertEquals(4.0f, prop1.get(), 0.0f);
        assertEquals(4.0f, prop2.get(), 0.0f);
    }

    @Test
    void unbindBidirectional_stopsReflecting() {
        SimpleFloatProperty prop1 = new SimpleFloatProperty(1.0f);
        SimpleFloatProperty prop2 = new SimpleFloatProperty(2.0f);

        prop1.bindBidirectional(prop2);
        prop1.unbindBidirectional(prop2);

        prop1.set(10.0f);
        assertEquals(10.0f, prop1.get(), 0.0f);
        assertEquals(2.0f, prop2.get(), 0.0f);

        prop2.set(20.0f);
        assertEquals(10.0f, prop1.get(), 0.0f);
        assertEquals(20.0f, prop2.get(), 0.0f);
    }

    @Test
    void setValue_NaN_handledCorrectly() {
        SimpleFloatProperty prop = new SimpleFloatProperty(Float.NaN);
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> fired.set(true));

        // Setting NaN again should not fire because Float.compare(NaN, NaN) == 0
        prop.set(Float.NaN);
        assertFalse(fired.get());

        // Setting a real value from NaN should fire
        prop.set(1.0f);
        assertTrue(fired.get());
    }

    @Test
    void setValue_positiveZeroToNegativeZero_firesListener() {
        // Float.compare(0.0f, -0.0f) != 0, so this should fire
        SimpleFloatProperty prop = new SimpleFloatProperty(0.0f);
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> fired.set(true));

        prop.set(-0.0f);
        assertTrue(fired.get(), "Changing from +0.0f to -0.0f should fire listener");
    }

    @Test
    void setValue_negativeZeroToPositiveZero_firesListener() {
        SimpleFloatProperty prop = new SimpleFloatProperty(-0.0f);
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> fired.set(true));

        prop.set(0.0f);
        assertTrue(fired.get(), "Changing from -0.0f to +0.0f should fire listener");
    }

    @Test
    void getName_withName_returnsName() {
        SimpleFloatProperty prop = new SimpleFloatProperty(this, "opacity", 1.0f);
        assertEquals("opacity", prop.getName());
    }

    @Test
    void getBean_withBean_returnsBean() {
        SimpleFloatProperty prop = new SimpleFloatProperty(this, "opacity", 1.0f);
        assertSame(this, prop.getBean());
    }

    @Test
    void toString_returnsFormattedString() {
        SimpleFloatProperty prop = new SimpleFloatProperty(null, "myProp", 0.5f);
        String result = prop.toString();
        assertEquals("FloatProperty [bean: null, name: myProp, value: 0.5]", result);
    }
}
