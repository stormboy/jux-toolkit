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
 * Comprehensive tests for {@link SimpleStringProperty}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class SimpleStringPropertyTest {

    @Test
    void getValue_initialValue_returnsInitial() {
        SimpleStringProperty prop = new SimpleStringProperty("Hello");
        assertEquals("Hello", prop.getValue());
    }

    @Test
    void getValue_noArgConstructor_returnsNull() {
        SimpleStringProperty prop = new SimpleStringProperty();
        assertNull(prop.getValue());
    }

    @Test
    void setValue_newValue_updatesValue() {
        SimpleStringProperty prop = new SimpleStringProperty("old");
        prop.setValue("new");
        assertEquals("new", prop.getValue());
    }

    @Test
    void setValue_sameValue_doesNotFireListener() {
        SimpleStringProperty prop = new SimpleStringProperty("same");
        AtomicBoolean fired = new AtomicBoolean(false);
        prop.addListener((ChangeListener<? super String>) (obs, oldVal, newVal) -> fired.set(true));

        prop.setValue("same");
        assertFalse(fired.get());
    }

    @Test
    void setValue_differentValue_firesChangeListener() {
        SimpleStringProperty prop = new SimpleStringProperty("old");
        AtomicReference<ObservableValue<?>> capturedObs = new AtomicReference<>();
        AtomicReference<String> capturedOld = new AtomicReference<>();
        AtomicReference<String> capturedNew = new AtomicReference<>();

        prop.addListener((ChangeListener<? super String>) (obs, oldVal, newVal) -> {
            capturedObs.set(obs);
            capturedOld.set(oldVal);
            capturedNew.set(newVal);
        });

        prop.setValue("new");

        assertSame(prop, capturedObs.get());
        assertEquals("old", capturedOld.get());
        assertEquals("new", capturedNew.get());
    }

    @Test
    void addListener_changeListener_receivesCorrectTriple() {
        SimpleStringProperty prop = new SimpleStringProperty("A");
        AtomicReference<ObservableValue<?>> capturedObs = new AtomicReference<>();
        AtomicReference<String> capturedOld = new AtomicReference<>();
        AtomicReference<String> capturedNew = new AtomicReference<>();

        prop.addListener((ChangeListener<? super String>) (obs, oldVal, newVal) -> {
            capturedObs.set(obs);
            capturedOld.set(oldVal);
            capturedNew.set(newVal);
        });

        prop.setValue("B");

        assertSame(prop, capturedObs.get());
        assertEquals("A", capturedOld.get());
        assertEquals("B", capturedNew.get());
    }

    @Test
    void addListener_multipleListeners_allNotified() {
        SimpleStringProperty prop = new SimpleStringProperty("x");
        AtomicInteger count = new AtomicInteger(0);

        ChangeListener<? super String> listener1 = (obs, o, n) -> count.incrementAndGet();
        ChangeListener<? super String> listener2 = (obs, o, n) -> count.incrementAndGet();
        ChangeListener<? super String> listener3 = (obs, o, n) -> count.incrementAndGet();

        prop.addListener(listener1);
        prop.addListener(listener2);
        prop.addListener(listener3);

        prop.setValue("y");
        assertEquals(3, count.get());
    }

    @Test
    void removeListener_afterRemoval_noNotification() {
        SimpleStringProperty prop = new SimpleStringProperty("a");
        AtomicBoolean fired = new AtomicBoolean(false);
        ChangeListener<? super String> listener = (obs, o, n) -> fired.set(true);

        prop.addListener(listener);
        prop.removeListener(listener);

        prop.setValue("b");
        assertFalse(fired.get());
    }

    @Test
    void addListener_invalidationListener_firesOnChange() {
        SimpleStringProperty prop = new SimpleStringProperty("start");
        AtomicBoolean fired = new AtomicBoolean(false);
        InvalidationListener listener = observable -> fired.set(true);

        prop.addListener(listener);
        prop.setValue("end");

        assertTrue(fired.get());
    }

    @Test
    void removeListener_invalidation_afterRemoval_noNotification() {
        SimpleStringProperty prop = new SimpleStringProperty("start");
        AtomicBoolean fired = new AtomicBoolean(false);
        InvalidationListener listener = observable -> fired.set(true);

        prop.addListener(listener);
        prop.removeListener(listener);

        prop.setValue("end");
        assertFalse(fired.get());
    }

    @Test
    void bind_toSource_mirrorsValue() {
        SimpleStringProperty source = new SimpleStringProperty("source");
        SimpleStringProperty target = new SimpleStringProperty();

        target.bind(source);
        assertEquals("source", target.getValue());
    }

    @Test
    void bind_sourceChanges_thisUpdates() {
        SimpleStringProperty source = new SimpleStringProperty("initial");
        SimpleStringProperty target = new SimpleStringProperty();

        target.bind(source);
        source.setValue("updated");

        assertEquals("updated", target.getValue());
    }

    @Test
    void setValue_whileBound_throwsIllegalState() {
        SimpleStringProperty source = new SimpleStringProperty("source");
        SimpleStringProperty target = new SimpleStringProperty();

        target.bind(source);

        assertThrows(IllegalStateException.class, () -> target.setValue("anything"));
    }

    @Test
    void unbind_afterBind_allowsManualSet() {
        SimpleStringProperty source = new SimpleStringProperty("source");
        SimpleStringProperty target = new SimpleStringProperty();

        target.bind(source);
        target.unbind();

        assertDoesNotThrow(() -> target.setValue("manual"));
        assertEquals("manual", target.getValue());
    }

    @Test
    void bindBidirectional_changesReflectBothWays() {
        SimpleStringProperty prop1 = new SimpleStringProperty("A");
        SimpleStringProperty prop2 = new SimpleStringProperty("B");

        prop1.bindBidirectional(prop2);

        // After binding, prop1 should take prop2's value
        assertEquals("B", prop1.getValue());
        assertEquals("B", prop2.getValue());

        prop1.setValue("C");
        assertEquals("C", prop1.getValue());
        assertEquals("C", prop2.getValue());

        prop2.setValue("D");
        assertEquals("D", prop1.getValue());
        assertEquals("D", prop2.getValue());
    }

    @Test
    void unbindBidirectional_stopsReflecting() {
        SimpleStringProperty prop1 = new SimpleStringProperty("A");
        SimpleStringProperty prop2 = new SimpleStringProperty("B");

        prop1.bindBidirectional(prop2);
        prop1.unbindBidirectional(prop2);

        prop1.setValue("X");
        assertEquals("X", prop1.getValue());
        assertEquals("B", prop2.getValue());

        prop2.setValue("Y");
        assertEquals("X", prop1.getValue());
        assertEquals("Y", prop2.getValue());
    }

    @Test
    void getName_withName_returnsName() {
        SimpleStringProperty prop = new SimpleStringProperty(this, "title", "val");
        assertEquals("title", prop.getName());
    }

    @Test
    void getBean_withBean_returnsBean() {
        SimpleStringProperty prop = new SimpleStringProperty(this, "title", "val");
        assertSame(this, prop.getBean());
    }

    @Test
    void toString_returnsFormattedString() {
        SimpleStringProperty prop = new SimpleStringProperty(null, "myProp", "hello");
        String result = prop.toString();
        assertEquals("StringProperty [bean: null, name: myProp, value: hello]", result);
    }
}
