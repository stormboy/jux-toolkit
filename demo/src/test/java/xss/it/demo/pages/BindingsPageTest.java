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
import xss.it.jux.base.binding.Bindings;
import xss.it.jux.base.binding.BooleanBinding;
import xss.it.jux.base.binding.IntegerBinding;
import xss.it.jux.base.binding.StringBinding;
import xss.it.jux.base.collections.JuxCollections;
import xss.it.jux.base.collections.ObservableList;
import xss.it.jux.base.property.SimpleBooleanProperty;
import xss.it.jux.base.property.SimpleStringProperty;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for binding features demonstrated in {@link BindingsPage}.
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
class BindingsPageTest {

    // ── Unidirectional bind ──

    @Test
    void bind_toSource_mirrorsValue() {
        var source = new SimpleStringProperty("hello");
        var mirror = new SimpleStringProperty();

        mirror.bind(source);
        assertEquals("hello", mirror.getValue());

        source.setValue("world");
        assertEquals("world", mirror.getValue());
    }

    @Test
    void bind_thenUnbind_allowsManualSet() {
        var source = new SimpleStringProperty("a");
        var mirror = new SimpleStringProperty();

        mirror.bind(source);
        mirror.unbind();
        mirror.setValue("manual");
        assertEquals("manual", mirror.getValue());
    }

    // ── Bidirectional bind ──

    @Test
    void bindBidirectional_changesReflectBothWays() {
        var propA = new SimpleStringProperty("alpha");
        var propB = new SimpleStringProperty("beta");

        propA.bindBidirectional(propB);
        // After binding, propA should take propB's value
        assertEquals(propB.getValue(), propA.getValue());

        propA.setValue("fromA");
        assertEquals("fromA", propB.getValue());

        propB.setValue("fromB");
        assertEquals("fromB", propA.getValue());
    }

    @Test
    void unbindBidirectional_stopsReflecting() {
        var propA = new SimpleStringProperty("x");
        var propB = new SimpleStringProperty("y");

        propA.bindBidirectional(propB);
        propA.unbindBidirectional(propB);

        propA.setValue("changed");
        assertNotEquals("changed", propB.getValue());
    }

    // ── createStringBinding ──

    @Test
    void createStringBinding_dependencyChanges_bindingUpdates() {
        var first = new SimpleStringProperty("John");
        var last = new SimpleStringProperty("Doe");

        StringBinding fullName = Bindings.createStringBinding(
                () -> first.getValue() + " " + last.getValue(),
                first, last
        );

        assertEquals("John Doe", fullName.getValue());

        first.setValue("Jane");
        assertEquals("Jane Doe", fullName.getValue());

        last.setValue("Smith");
        assertEquals("Jane Smith", fullName.getValue());
    }

    // ── Boolean bindings ──

    @Test
    void not_trueValue_returnsFalse() {
        var prop = new SimpleBooleanProperty(true);
        BooleanBinding notBinding = Bindings.not(prop);
        assertFalse(notBinding.getValue());
    }

    @Test
    void not_falseValue_returnsTrue() {
        var prop = new SimpleBooleanProperty(false);
        BooleanBinding notBinding = Bindings.not(prop);
        assertTrue(notBinding.getValue());
    }

    @Test
    void and_bothTrue_returnsTrue() {
        var a = new SimpleBooleanProperty(true);
        var b = new SimpleBooleanProperty(true);
        BooleanBinding andBinding = Bindings.and(a, b);
        assertTrue(andBinding.getValue());
    }

    @Test
    void and_oneFalse_returnsFalse() {
        var a = new SimpleBooleanProperty(true);
        var b = new SimpleBooleanProperty(false);
        BooleanBinding andBinding = Bindings.and(a, b);
        assertFalse(andBinding.getValue());
    }

    @Test
    void or_oneTrue_returnsTrue() {
        var a = new SimpleBooleanProperty(false);
        var b = new SimpleBooleanProperty(true);
        BooleanBinding orBinding = Bindings.or(a, b);
        assertTrue(orBinding.getValue());
    }

    @Test
    void or_bothFalse_returnsFalse() {
        var a = new SimpleBooleanProperty(false);
        var b = new SimpleBooleanProperty(false);
        BooleanBinding orBinding = Bindings.or(a, b);
        assertFalse(orBinding.getValue());
    }

    // ── List bindings ──

    @Test
    void size_emptyList_returnsZero() {
        ObservableList<String> list = JuxCollections.observableArrayList();
        IntegerBinding sizeBinding = Bindings.size(list);
        assertEquals(0, sizeBinding.getValue());
    }

    @Test
    void size_afterAdd_returnsCorrectCount() {
        ObservableList<String> list = JuxCollections.observableArrayList();
        IntegerBinding sizeBinding = Bindings.size(list);

        list.add("one");
        list.add("two");
        assertEquals(2, sizeBinding.getValue());
    }

    @Test
    void isEmpty_emptyList_returnsTrue() {
        ObservableList<String> list = JuxCollections.observableArrayList();
        BooleanBinding emptyBinding = Bindings.isEmpty(list);
        assertTrue(emptyBinding.getValue());
    }

    @Test
    void isEmpty_nonEmptyList_returnsFalse() {
        ObservableList<String> list = JuxCollections.observableArrayList("item");
        BooleanBinding emptyBinding = Bindings.isEmpty(list);
        assertFalse(emptyBinding.getValue());
    }

    // ── asString ──

    @Test
    void asString_intProperty_returnsStringRepresentation() {
        var prop = new SimpleStringProperty("test");
        StringBinding asStr = Bindings.asString(prop);
        assertEquals("test", asStr.getValue());
    }
}
