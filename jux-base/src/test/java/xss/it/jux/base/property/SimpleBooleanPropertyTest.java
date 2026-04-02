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
 * Comprehensive tests for {@link SimpleBooleanProperty}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class SimpleBooleanPropertyTest {

    @Test
    void getValue_defaultConstructor_returnsFalse() {
        SimpleBooleanProperty prop = new SimpleBooleanProperty();
        assertFalse(prop.getValue());
    }

    @Test
    void setValue_trueToFalse_firesChange() {
        SimpleBooleanProperty prop = new SimpleBooleanProperty(true);
        AtomicBoolean fired = new AtomicBoolean(false);
        AtomicReference<Boolean> capturedOld = new AtomicReference<>();
        AtomicReference<Boolean> capturedNew = new AtomicReference<>();

        prop.addListener((ChangeListener<? super Boolean>) (obs, oldVal, newVal) -> {
            fired.set(true);
            capturedOld.set(oldVal);
            capturedNew.set(newVal);
        });

        prop.setValue(false);

        assertTrue(fired.get());
        assertTrue(capturedOld.get());
        assertFalse(capturedNew.get());
    }

    @Test
    void setValue_sameValue_doesNotFire() {
        SimpleBooleanProperty prop = new SimpleBooleanProperty(true);
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super Boolean>) (obs, oldVal, newVal) -> fired.set(true));

        prop.setValue(true);
        assertFalse(fired.get());
    }

    @Test
    void addListener_changeListener_receivesCorrectTriple() {
        SimpleBooleanProperty prop = new SimpleBooleanProperty(false);
        AtomicReference<ObservableValue<?>> capturedObs = new AtomicReference<>();
        AtomicReference<Boolean> capturedOld = new AtomicReference<>();
        AtomicReference<Boolean> capturedNew = new AtomicReference<>();

        prop.addListener((ChangeListener<? super Boolean>) (obs, oldVal, newVal) -> {
            capturedObs.set(obs);
            capturedOld.set(oldVal);
            capturedNew.set(newVal);
        });

        prop.setValue(true);

        assertSame(prop, capturedObs.get());
        assertFalse(capturedOld.get());
        assertTrue(capturedNew.get());
    }

    @Test
    void bind_toSource_mirrorsValue() {
        SimpleBooleanProperty source = new SimpleBooleanProperty(true);
        SimpleBooleanProperty target = new SimpleBooleanProperty(false);

        target.bind(source);
        assertTrue(target.getValue());

        source.setValue(false);
        assertFalse(target.getValue());
    }

    @Test
    void setValue_whileBound_throwsIllegalState() {
        SimpleBooleanProperty source = new SimpleBooleanProperty(true);
        SimpleBooleanProperty target = new SimpleBooleanProperty(false);

        target.bind(source);

        assertThrows(IllegalStateException.class, () -> target.setValue(false));
    }

    @Test
    void unbind_afterBind_allowsManualSet() {
        SimpleBooleanProperty source = new SimpleBooleanProperty(true);
        SimpleBooleanProperty target = new SimpleBooleanProperty(false);

        target.bind(source);
        target.unbind();

        assertDoesNotThrow(() -> target.setValue(false));
        assertFalse(target.getValue());
    }

    @Test
    void bindBidirectional_changesReflectBothWays() {
        SimpleBooleanProperty prop1 = new SimpleBooleanProperty(true);
        SimpleBooleanProperty prop2 = new SimpleBooleanProperty(false);

        prop1.bindBidirectional(prop2);

        // After binding, prop1 should take prop2's value
        assertFalse(prop1.getValue());
        assertFalse(prop2.getValue());

        prop1.setValue(true);
        assertTrue(prop1.getValue());
        assertTrue(prop2.getValue());

        prop2.setValue(false);
        assertFalse(prop1.getValue());
        assertFalse(prop2.getValue());
    }

    @Test
    void unbindBidirectional_stopsReflecting() {
        SimpleBooleanProperty prop1 = new SimpleBooleanProperty(true);
        SimpleBooleanProperty prop2 = new SimpleBooleanProperty(false);

        prop1.bindBidirectional(prop2);
        prop1.unbindBidirectional(prop2);

        prop1.setValue(true);
        assertTrue(prop1.getValue());
        assertFalse(prop2.getValue());

        prop2.setValue(true);
        assertTrue(prop1.getValue());
        assertTrue(prop2.getValue());
    }

    @Test
    void addListener_multipleListeners_allNotified() {
        SimpleBooleanProperty prop = new SimpleBooleanProperty(false);
        AtomicInteger count = new AtomicInteger(0);

        ChangeListener<? super Boolean> listener1 = (obs, o, n) -> count.incrementAndGet();
        ChangeListener<? super Boolean> listener2 = (obs, o, n) -> count.incrementAndGet();
        ChangeListener<? super Boolean> listener3 = (obs, o, n) -> count.incrementAndGet();

        prop.addListener(listener1);
        prop.addListener(listener2);
        prop.addListener(listener3);

        prop.setValue(true);
        assertEquals(3, count.get());
    }

    @Test
    void removeListener_afterRemoval_noNotification() {
        SimpleBooleanProperty prop = new SimpleBooleanProperty(false);
        AtomicBoolean fired = new AtomicBoolean(false);
        ChangeListener<? super Boolean> listener = (obs, o, n) -> fired.set(true);

        prop.addListener(listener);
        prop.removeListener(listener);

        prop.setValue(true);
        assertFalse(fired.get());
    }

    @Test
    void addListener_invalidationListener_firesOnChange() {
        SimpleBooleanProperty prop = new SimpleBooleanProperty(false);
        AtomicBoolean fired = new AtomicBoolean(false);
        InvalidationListener listener = observable -> fired.set(true);

        prop.addListener(listener);
        prop.setValue(true);

        assertTrue(fired.get());
    }

    @Test
    void removeListener_invalidation_afterRemoval_noNotification() {
        SimpleBooleanProperty prop = new SimpleBooleanProperty(false);
        AtomicBoolean fired = new AtomicBoolean(false);
        InvalidationListener listener = observable -> fired.set(true);

        prop.addListener(listener);
        prop.removeListener(listener);

        prop.setValue(true);
        assertFalse(fired.get());
    }

    @Test
    void getName_withName_returnsName() {
        SimpleBooleanProperty prop = new SimpleBooleanProperty(this, "active", true);
        assertEquals("active", prop.getName());
    }

    @Test
    void getBean_withBean_returnsBean() {
        SimpleBooleanProperty prop = new SimpleBooleanProperty(this, "active", true);
        assertSame(this, prop.getBean());
    }

    @Test
    void toString_returnsFormattedString() {
        SimpleBooleanProperty prop = new SimpleBooleanProperty(null, "myProp", true);
        String result = prop.toString();
        assertEquals("BooleanProperty [bean: null, name: myProp, value: true]", result);
    }
}
