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
 * Comprehensive tests for {@link SimpleDoubleProperty}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class SimpleDoublePropertyTest {

    @Test
    void get_defaultConstructor_returnsZero() {
        SimpleDoubleProperty prop = new SimpleDoubleProperty();
        assertEquals(0.0, prop.get(), 0.0);
    }

    @Test
    void set_newValue_updatesValue() {
        SimpleDoubleProperty prop = new SimpleDoubleProperty();
        prop.set(3.14);
        assertEquals(3.14, prop.get(), 0.0);
    }

    @Test
    void set_nanValues_handledCorrectly() {
        SimpleDoubleProperty prop = new SimpleDoubleProperty(Double.NaN);
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> fired.set(true));

        // Setting NaN again should not fire because Double.compare(NaN, NaN) == 0
        prop.set(Double.NaN);
        assertFalse(fired.get());

        // Setting a real value from NaN should fire
        prop.set(1.0);
        assertTrue(fired.get());
    }

    @Test
    void addListener_changeListener_firesOnChange() {
        SimpleDoubleProperty prop = new SimpleDoubleProperty(1.0);
        AtomicReference<ObservableValue<?>> capturedObs = new AtomicReference<>();
        AtomicReference<Number> capturedOld = new AtomicReference<>();
        AtomicReference<Number> capturedNew = new AtomicReference<>();

        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> {
            capturedObs.set(obs);
            capturedOld.set(oldVal);
            capturedNew.set(newVal);
        });

        prop.set(2.5);

        assertSame(prop, capturedObs.get());
        assertEquals(1.0, capturedOld.get().doubleValue(), 0.0);
        assertEquals(2.5, capturedNew.get().doubleValue(), 0.0);
    }

    @Test
    void set_sameValue_doesNotFireListener() {
        SimpleDoubleProperty prop = new SimpleDoubleProperty(3.14);
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> fired.set(true));

        prop.set(3.14);
        assertFalse(fired.get());
    }

    @Test
    void addListener_multipleListeners_allNotified() {
        SimpleDoubleProperty prop = new SimpleDoubleProperty(0.0);
        AtomicInteger count = new AtomicInteger(0);

        ChangeListener<? super Number> listener1 = (obs, o, n) -> count.incrementAndGet();
        ChangeListener<? super Number> listener2 = (obs, o, n) -> count.incrementAndGet();
        ChangeListener<? super Number> listener3 = (obs, o, n) -> count.incrementAndGet();

        prop.addListener(listener1);
        prop.addListener(listener2);
        prop.addListener(listener3);

        prop.set(1.0);
        assertEquals(3, count.get());
    }

    @Test
    void removeListener_afterRemoval_noNotification() {
        SimpleDoubleProperty prop = new SimpleDoubleProperty(0.0);
        AtomicBoolean fired = new AtomicBoolean(false);
        ChangeListener<? super Number> listener = (obs, o, n) -> fired.set(true);

        prop.addListener(listener);
        prop.removeListener(listener);

        prop.set(1.0);
        assertFalse(fired.get());
    }

    @Test
    void addListener_invalidationListener_firesOnChange() {
        SimpleDoubleProperty prop = new SimpleDoubleProperty(0.0);
        AtomicBoolean fired = new AtomicBoolean(false);
        InvalidationListener listener = observable -> fired.set(true);

        prop.addListener(listener);
        prop.set(5.0);

        assertTrue(fired.get());
    }

    @Test
    void removeListener_invalidation_afterRemoval_noNotification() {
        SimpleDoubleProperty prop = new SimpleDoubleProperty(0.0);
        AtomicBoolean fired = new AtomicBoolean(false);
        InvalidationListener listener = observable -> fired.set(true);

        prop.addListener(listener);
        prop.removeListener(listener);

        prop.set(5.0);
        assertFalse(fired.get());
    }

    @Test
    void bind_toSource_mirrorsValue() {
        SimpleDoubleProperty source = new SimpleDoubleProperty(3.14);
        SimpleDoubleProperty target = new SimpleDoubleProperty();

        target.bind(source);
        assertEquals(3.14, target.get(), 0.0);
    }

    @Test
    void bind_sourceChanges_thisUpdates() {
        SimpleDoubleProperty source = new SimpleDoubleProperty(1.0);
        SimpleDoubleProperty target = new SimpleDoubleProperty();

        target.bind(source);
        source.set(2.0);

        assertEquals(2.0, target.get(), 0.0);
    }

    @Test
    void set_whileBound_throwsIllegalState() {
        SimpleDoubleProperty source = new SimpleDoubleProperty(1.0);
        SimpleDoubleProperty target = new SimpleDoubleProperty();

        target.bind(source);

        assertThrows(IllegalStateException.class, () -> target.set(99.0));
    }

    @Test
    void unbind_afterBind_allowsManualSet() {
        SimpleDoubleProperty source = new SimpleDoubleProperty(1.0);
        SimpleDoubleProperty target = new SimpleDoubleProperty();

        target.bind(source);
        target.unbind();

        assertDoesNotThrow(() -> target.set(77.0));
        assertEquals(77.0, target.get(), 0.0);
    }

    @Test
    void bindBidirectional_changesReflectBothWays() {
        SimpleDoubleProperty prop1 = new SimpleDoubleProperty(1.0);
        SimpleDoubleProperty prop2 = new SimpleDoubleProperty(2.0);

        prop1.bindBidirectional(prop2);

        assertEquals(2.0, prop1.get(), 0.0);
        assertEquals(2.0, prop2.get(), 0.0);

        prop1.set(3.0);
        assertEquals(3.0, prop1.get(), 0.0);
        assertEquals(3.0, prop2.get(), 0.0);

        prop2.set(4.0);
        assertEquals(4.0, prop1.get(), 0.0);
        assertEquals(4.0, prop2.get(), 0.0);
    }

    @Test
    void unbindBidirectional_stopsReflecting() {
        SimpleDoubleProperty prop1 = new SimpleDoubleProperty(1.0);
        SimpleDoubleProperty prop2 = new SimpleDoubleProperty(2.0);

        prop1.bindBidirectional(prop2);
        prop1.unbindBidirectional(prop2);

        prop1.set(10.0);
        assertEquals(10.0, prop1.get(), 0.0);
        assertEquals(2.0, prop2.get(), 0.0);

        prop2.set(20.0);
        assertEquals(10.0, prop1.get(), 0.0);
        assertEquals(20.0, prop2.get(), 0.0);
    }

    @Test
    void getName_withName_returnsName() {
        SimpleDoubleProperty prop = new SimpleDoubleProperty(this, "price", 9.99);
        assertEquals("price", prop.getName());
    }

    @Test
    void getBean_withBean_returnsBean() {
        SimpleDoubleProperty prop = new SimpleDoubleProperty(this, "price", 9.99);
        assertSame(this, prop.getBean());
    }

    @Test
    void toString_returnsFormattedString() {
        SimpleDoubleProperty prop = new SimpleDoubleProperty(null, "myProp", 3.14);
        String result = prop.toString();
        assertEquals("DoubleProperty [bean: null, name: myProp, value: 3.14]", result);
    }

    @Test
    void set_positiveZeroToNegativeZero_firesListener() {
        SimpleDoubleProperty prop = new SimpleDoubleProperty(0.0);
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> fired.set(true));

        prop.set(-0.0);
        assertTrue(fired.get(), "Changing from +0.0 to -0.0 should fire listener");
    }
}
