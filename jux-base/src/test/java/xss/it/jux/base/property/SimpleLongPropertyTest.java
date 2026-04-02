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
 * Comprehensive tests for {@link SimpleLongProperty}.
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class SimpleLongPropertyTest {

    @Test
    void get_defaultConstructor_returnsZero() {
        SimpleLongProperty prop = new SimpleLongProperty();
        assertEquals(0L, prop.get());
    }

    @Test
    void get_initialValue_returnsInitial() {
        SimpleLongProperty prop = new SimpleLongProperty(42L);
        assertEquals(42L, prop.get());
    }

    @Test
    void getValue_returnsBoxedValue() {
        SimpleLongProperty prop = new SimpleLongProperty(99L);
        assertEquals(99L, prop.getValue().longValue());
    }

    @Test
    void set_newValue_updatesValue() {
        SimpleLongProperty prop = new SimpleLongProperty(0L);
        prop.set(42L);
        assertEquals(42L, prop.get());
    }

    @Test
    void set_sameValue_doesNotFireListener() {
        SimpleLongProperty prop = new SimpleLongProperty(10L);
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> fired.set(true));

        prop.set(10L);
        assertFalse(fired.get());
    }

    @Test
    void set_differentValue_firesChangeListener() {
        SimpleLongProperty prop = new SimpleLongProperty(1L);
        AtomicReference<ObservableValue<?>> capturedObs = new AtomicReference<>();
        AtomicReference<Number> capturedOld = new AtomicReference<>();
        AtomicReference<Number> capturedNew = new AtomicReference<>();

        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> {
            capturedObs.set(obs);
            capturedOld.set(oldVal);
            capturedNew.set(newVal);
        });

        prop.set(2L);

        assertSame(prop, capturedObs.get());
        assertEquals(1L, capturedOld.get().longValue());
        assertEquals(2L, capturedNew.get().longValue());
    }

    @Test
    void addListener_changeListener_receivesCorrectTriple() {
        SimpleLongProperty prop = new SimpleLongProperty(100L);
        AtomicReference<ObservableValue<?>> capturedObs = new AtomicReference<>();
        AtomicReference<Number> capturedOld = new AtomicReference<>();
        AtomicReference<Number> capturedNew = new AtomicReference<>();

        prop.addListener((ChangeListener<? super Number>) (obs, oldVal, newVal) -> {
            capturedObs.set(obs);
            capturedOld.set(oldVal);
            capturedNew.set(newVal);
        });

        prop.set(200L);

        assertSame(prop, capturedObs.get());
        assertEquals(100L, capturedOld.get().longValue());
        assertEquals(200L, capturedNew.get().longValue());
    }

    @Test
    void addListener_multipleListeners_allNotified() {
        SimpleLongProperty prop = new SimpleLongProperty(0L);
        AtomicInteger count = new AtomicInteger(0);

        ChangeListener<? super Number> listener1 = (obs, o, n) -> count.incrementAndGet();
        ChangeListener<? super Number> listener2 = (obs, o, n) -> count.incrementAndGet();
        ChangeListener<? super Number> listener3 = (obs, o, n) -> count.incrementAndGet();

        prop.addListener(listener1);
        prop.addListener(listener2);
        prop.addListener(listener3);

        prop.set(1L);
        assertEquals(3, count.get());
    }

    @Test
    void removeListener_afterRemoval_noNotification() {
        SimpleLongProperty prop = new SimpleLongProperty(0L);
        AtomicBoolean fired = new AtomicBoolean(false);
        ChangeListener<? super Number> listener = (obs, o, n) -> fired.set(true);

        prop.addListener(listener);
        prop.removeListener(listener);

        prop.set(1L);
        assertFalse(fired.get());
    }

    @Test
    void addListener_invalidationListener_firesOnChange() {
        SimpleLongProperty prop = new SimpleLongProperty(0L);
        AtomicBoolean fired = new AtomicBoolean(false);
        InvalidationListener listener = observable -> fired.set(true);

        prop.addListener(listener);
        prop.set(5L);

        assertTrue(fired.get());
    }

    @Test
    void removeListener_invalidation_afterRemoval_noNotification() {
        SimpleLongProperty prop = new SimpleLongProperty(0L);
        AtomicBoolean fired = new AtomicBoolean(false);
        InvalidationListener listener = observable -> fired.set(true);

        prop.addListener(listener);
        prop.removeListener(listener);

        prop.set(5L);
        assertFalse(fired.get());
    }

    @Test
    void bind_toSource_mirrorsValue() {
        SimpleLongProperty source = new SimpleLongProperty(42L);
        SimpleLongProperty target = new SimpleLongProperty();

        target.bind(source);
        assertEquals(42L, target.get());
    }

    @Test
    void bind_sourceChanges_thisUpdates() {
        SimpleLongProperty source = new SimpleLongProperty(10L);
        SimpleLongProperty target = new SimpleLongProperty();

        target.bind(source);
        source.set(20L);

        assertEquals(20L, target.get());
    }

    @Test
    void set_whileBound_throwsIllegalState() {
        SimpleLongProperty source = new SimpleLongProperty(1L);
        SimpleLongProperty target = new SimpleLongProperty();

        target.bind(source);

        assertThrows(IllegalStateException.class, () -> target.set(99L));
    }

    @Test
    void unbind_afterBind_allowsManualSet() {
        SimpleLongProperty source = new SimpleLongProperty(1L);
        SimpleLongProperty target = new SimpleLongProperty();

        target.bind(source);
        target.unbind();

        assertDoesNotThrow(() -> target.set(77L));
        assertEquals(77L, target.get());
    }

    @Test
    void bindBidirectional_changesReflectBothWays() {
        SimpleLongProperty prop1 = new SimpleLongProperty(10L);
        SimpleLongProperty prop2 = new SimpleLongProperty(20L);

        prop1.bindBidirectional(prop2);

        // After binding, prop1 should take prop2's value
        assertEquals(20L, prop1.get());
        assertEquals(20L, prop2.get());

        prop1.set(30L);
        assertEquals(30L, prop1.get());
        assertEquals(30L, prop2.get());

        prop2.set(40L);
        assertEquals(40L, prop1.get());
        assertEquals(40L, prop2.get());
    }

    @Test
    void unbindBidirectional_stopsReflecting() {
        SimpleLongProperty prop1 = new SimpleLongProperty(10L);
        SimpleLongProperty prop2 = new SimpleLongProperty(20L);

        prop1.bindBidirectional(prop2);
        prop1.unbindBidirectional(prop2);

        prop1.set(100L);
        assertEquals(100L, prop1.get());
        assertEquals(20L, prop2.get());

        prop2.set(200L);
        assertEquals(100L, prop1.get());
        assertEquals(200L, prop2.get());
    }

    @Test
    void set_maxValue_handledCorrectly() {
        SimpleLongProperty prop = new SimpleLongProperty(0L);
        prop.set(Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, prop.get());
    }

    @Test
    void set_minValue_handledCorrectly() {
        SimpleLongProperty prop = new SimpleLongProperty(0L);
        prop.set(Long.MIN_VALUE);
        assertEquals(Long.MIN_VALUE, prop.get());
    }

    @Test
    void getName_withName_returnsName() {
        SimpleLongProperty prop = new SimpleLongProperty(this, "timestamp", 0L);
        assertEquals("timestamp", prop.getName());
    }

    @Test
    void getBean_withBean_returnsBean() {
        SimpleLongProperty prop = new SimpleLongProperty(this, "timestamp", 0L);
        assertSame(this, prop.getBean());
    }

    @Test
    void toString_returnsFormattedString() {
        SimpleLongProperty prop = new SimpleLongProperty(null, "myProp", 42L);
        String result = prop.toString();
        assertEquals("LongProperty [bean: null, name: myProp, value: 42]", result);
    }
}
