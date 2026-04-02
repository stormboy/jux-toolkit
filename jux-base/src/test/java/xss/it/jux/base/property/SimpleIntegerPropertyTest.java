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
 * Comprehensive tests for {@link SimpleIntegerProperty}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class SimpleIntegerPropertyTest {

    @Test
    void get_defaultConstructor_returnsZero() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty();
        assertEquals(0, prop.get());
    }

    @Test
    void set_newValue_updatesValue() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty();
        prop.set(42);
        assertEquals(42, prop.get());
    }

    @Test
    void set_sameValue_doesNotFire() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty(10);
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> fired.set(true));

        prop.set(10);
        assertFalse(fired.get());
    }

    @Test
    void addListener_changeListener_receivesNumberTriple() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty(5);
        AtomicReference<ObservableValue<?>> capturedObs = new AtomicReference<>();
        AtomicReference<Number> capturedOld = new AtomicReference<>();
        AtomicReference<Number> capturedNew = new AtomicReference<>();

        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> {
            capturedObs.set(obs);
            capturedOld.set(oldVal);
            capturedNew.set(newVal);
        });

        prop.set(15);

        assertSame(prop, capturedObs.get());
        assertEquals(5, capturedOld.get().intValue());
        assertEquals(15, capturedNew.get().intValue());
    }

    @Test
    void setValue_withNumber_callsSetIntValue() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty(0);
        prop.setValue(99);
        assertEquals(99, prop.get());

        // Also verify that setValue works with a Number obtained from doubleValue
        prop.setValue(Integer.valueOf(77));
        assertEquals(77, prop.get());
    }

    @Test
    void bind_toSource_mirrorsValue() {
        SimpleIntegerProperty source = new SimpleIntegerProperty(100);
        SimpleIntegerProperty target = new SimpleIntegerProperty();

        target.bind(source);
        assertEquals(100, target.get());

        source.set(200);
        assertEquals(200, target.get());
    }

    @Test
    void set_whileBound_throwsIllegalState() {
        SimpleIntegerProperty source = new SimpleIntegerProperty(1);
        SimpleIntegerProperty target = new SimpleIntegerProperty();

        target.bind(source);

        assertThrows(IllegalStateException.class, () -> target.set(99));
    }

    @Test
    void unbind_afterBind_allowsManualSet() {
        SimpleIntegerProperty source = new SimpleIntegerProperty(1);
        SimpleIntegerProperty target = new SimpleIntegerProperty();

        target.bind(source);
        target.unbind();

        assertDoesNotThrow(() -> target.set(77));
        assertEquals(77, target.get());
    }

    @Test
    void bindBidirectional_changesReflectBothWays() {
        SimpleIntegerProperty prop1 = new SimpleIntegerProperty(10);
        SimpleIntegerProperty prop2 = new SimpleIntegerProperty(20);

        prop1.bindBidirectional(prop2);

        // After binding, prop1 should take prop2's value
        assertEquals(20, prop1.get());
        assertEquals(20, prop2.get());

        prop1.set(30);
        assertEquals(30, prop1.get());
        assertEquals(30, prop2.get());

        prop2.set(40);
        assertEquals(40, prop1.get());
        assertEquals(40, prop2.get());
    }

    @Test
    void unbindBidirectional_stopsReflecting() {
        SimpleIntegerProperty prop1 = new SimpleIntegerProperty(10);
        SimpleIntegerProperty prop2 = new SimpleIntegerProperty(20);

        prop1.bindBidirectional(prop2);
        prop1.unbindBidirectional(prop2);

        prop1.set(100);
        assertEquals(100, prop1.get());
        assertEquals(20, prop2.get());

        prop2.set(200);
        assertEquals(100, prop1.get());
        assertEquals(200, prop2.get());
    }

    @Test
    void addListener_multipleListeners_allNotified() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty(0);
        AtomicInteger count = new AtomicInteger(0);

        ChangeListener<? super Number> listener1 = (obs, o, n) -> count.incrementAndGet();
        ChangeListener<? super Number> listener2 = (obs, o, n) -> count.incrementAndGet();
        ChangeListener<? super Number> listener3 = (obs, o, n) -> count.incrementAndGet();

        prop.addListener(listener1);
        prop.addListener(listener2);
        prop.addListener(listener3);

        prop.set(1);
        assertEquals(3, count.get());
    }

    @Test
    void removeListener_afterRemoval_noNotification() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty(0);
        AtomicBoolean fired = new AtomicBoolean(false);
        ChangeListener<? super Number> listener = (obs, o, n) -> fired.set(true);

        prop.addListener(listener);
        prop.removeListener(listener);

        prop.set(1);
        assertFalse(fired.get());
    }

    @Test
    void addListener_invalidationListener_firesOnChange() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty(0);
        AtomicBoolean fired = new AtomicBoolean(false);
        InvalidationListener listener = observable -> fired.set(true);

        prop.addListener(listener);
        prop.set(5);

        assertTrue(fired.get());
    }

    @Test
    void removeListener_invalidation_afterRemoval_noNotification() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty(0);
        AtomicBoolean fired = new AtomicBoolean(false);
        InvalidationListener listener = observable -> fired.set(true);

        prop.addListener(listener);
        prop.removeListener(listener);

        prop.set(5);
        assertFalse(fired.get());
    }

    @Test
    void set_maxValue_handledCorrectly() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty(0);
        prop.set(Integer.MAX_VALUE);
        assertEquals(Integer.MAX_VALUE, prop.get());
    }

    @Test
    void set_minValue_handledCorrectly() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty(0);
        prop.set(Integer.MIN_VALUE);
        assertEquals(Integer.MIN_VALUE, prop.get());
    }

    @Test
    void getName_withName_returnsName() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty(this, "count", 0);
        assertEquals("count", prop.getName());
    }

    @Test
    void getBean_withBean_returnsBean() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty(this, "count", 0);
        assertSame(this, prop.getBean());
    }

    @Test
    void toString_returnsFormattedString() {
        SimpleIntegerProperty prop = new SimpleIntegerProperty(null, "myProp", 42);
        String result = prop.toString();
        assertEquals("IntegerProperty [bean: null, name: myProp, value: 42]", result);
    }
}
