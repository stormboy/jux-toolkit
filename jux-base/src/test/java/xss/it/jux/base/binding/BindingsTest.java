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

package xss.it.jux.base.binding;

import org.junit.jupiter.api.Test;
import xss.it.jux.base.collections.JuxCollections;
import xss.it.jux.base.collections.ObservableList;
import xss.it.jux.base.property.SimpleBooleanProperty;
import xss.it.jux.base.property.SimpleIntegerProperty;
import xss.it.jux.base.property.SimpleStringProperty;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for {@link Bindings} factory and utility methods.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class BindingsTest {

    @Test
    void createStringBinding_dependencyChanges_bindingUpdates() {
        SimpleStringProperty first = new SimpleStringProperty("John");
        SimpleStringProperty last = new SimpleStringProperty("Doe");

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

    @Test
    void createBooleanBinding_dependencyChanges_bindingUpdates() {
        SimpleIntegerProperty age = new SimpleIntegerProperty(25);

        BooleanBinding isAdult = Bindings.createBooleanBinding(
                () -> age.getValue().intValue() >= 18,
                age
        );

        assertTrue(isAdult.get());

        age.set(10);
        assertFalse(isAdult.get());
    }

    @Test
    void createIntegerBinding_dependencyChanges_bindingUpdates() {
        SimpleIntegerProperty a = new SimpleIntegerProperty(3);
        SimpleIntegerProperty b = new SimpleIntegerProperty(7);

        IntegerBinding sum = Bindings.createIntegerBinding(
                () -> a.getValue().intValue() + b.getValue().intValue(),
                a, b
        );

        assertEquals(10, sum.get());

        a.set(5);
        assertEquals(12, sum.get());
    }

    @Test
    void not_trueValue_returnsFalse() {
        SimpleBooleanProperty prop = new SimpleBooleanProperty(true);
        BooleanBinding negated = Bindings.not(prop);

        assertFalse(negated.get());
    }

    @Test
    void not_falseValue_returnsTrue() {
        SimpleBooleanProperty prop = new SimpleBooleanProperty(false);
        BooleanBinding negated = Bindings.not(prop);

        assertTrue(negated.get());
    }

    @Test
    void and_bothTrue_returnsTrue() {
        SimpleBooleanProperty a = new SimpleBooleanProperty(true);
        SimpleBooleanProperty b = new SimpleBooleanProperty(true);

        BooleanBinding result = Bindings.and(a, b);

        assertTrue(result.get());
    }

    @Test
    void and_oneFalse_returnsFalse() {
        SimpleBooleanProperty a = new SimpleBooleanProperty(true);
        SimpleBooleanProperty b = new SimpleBooleanProperty(false);

        BooleanBinding result = Bindings.and(a, b);

        assertFalse(result.get());
    }

    @Test
    void or_oneTrue_returnsTrue() {
        SimpleBooleanProperty a = new SimpleBooleanProperty(false);
        SimpleBooleanProperty b = new SimpleBooleanProperty(true);

        BooleanBinding result = Bindings.or(a, b);

        assertTrue(result.get());
    }

    @Test
    void or_bothFalse_returnsFalse() {
        SimpleBooleanProperty a = new SimpleBooleanProperty(false);
        SimpleBooleanProperty b = new SimpleBooleanProperty(false);

        BooleanBinding result = Bindings.or(a, b);

        assertFalse(result.get());
    }

    @Test
    void equal_sameValues_returnsTrue() {
        SimpleStringProperty a = new SimpleStringProperty("hello");
        SimpleStringProperty b = new SimpleStringProperty("hello");

        BooleanBinding result = Bindings.equal(a, b);

        assertTrue(result.get());
    }

    @Test
    void equal_differentValues_returnsFalse() {
        SimpleStringProperty a = new SimpleStringProperty("hello");
        SimpleStringProperty b = new SimpleStringProperty("world");

        BooleanBinding result = Bindings.equal(a, b);

        assertFalse(result.get());
    }

    @Test
    void notEqual_differentValues_returnsTrue() {
        SimpleStringProperty a = new SimpleStringProperty("hello");
        SimpleStringProperty b = new SimpleStringProperty("world");

        BooleanBinding result = Bindings.notEqual(a, b);

        assertTrue(result.get());
    }

    @Test
    void asString_intProperty_returnsStringRepresentation() {
        SimpleIntegerProperty count = new SimpleIntegerProperty(42);

        StringBinding text = Bindings.asString(count);

        assertEquals("42", text.getValue());

        count.set(99);
        assertEquals("99", text.getValue());
    }

    @Test
    void size_listWithItems_returnsCorrectSize() {
        ObservableList<String> list = JuxCollections.observableArrayList("A", "B", "C");

        IntegerBinding sizeBinding = Bindings.size(list);

        assertEquals(3, sizeBinding.get());
    }

    @Test
    void size_listChanges_sizeUpdates() {
        ObservableList<String> list = JuxCollections.observableArrayList();

        IntegerBinding sizeBinding = Bindings.size(list);
        assertEquals(0, sizeBinding.get());

        list.add("item1");
        assertEquals(1, sizeBinding.get());

        list.addAll(java.util.List.of("item2", "item3"));
        assertEquals(3, sizeBinding.get());

        list.remove("item1");
        assertEquals(2, sizeBinding.get());
    }

    @Test
    void isEmpty_emptyList_returnsTrue() {
        ObservableList<String> list = JuxCollections.observableArrayList();

        BooleanBinding emptyBinding = Bindings.isEmpty(list);

        assertTrue(emptyBinding.get());
    }

    @Test
    void isEmpty_nonEmptyList_returnsFalse() {
        ObservableList<String> list = JuxCollections.observableArrayList("item");

        BooleanBinding emptyBinding = Bindings.isEmpty(list);

        assertFalse(emptyBinding.get());
    }

    @Test
    void isNotEmpty_nonEmptyList_returnsTrue() {
        ObservableList<String> list = JuxCollections.observableArrayList("item");

        BooleanBinding notEmptyBinding = Bindings.isNotEmpty(list);

        assertTrue(notEmptyBinding.get());
    }

    @Test
    void binding_dispose_stopsUpdating() {
        SimpleIntegerProperty a = new SimpleIntegerProperty(1);
        SimpleIntegerProperty b = new SimpleIntegerProperty(2);

        IntegerBinding sum = Bindings.createIntegerBinding(
                () -> a.getValue().intValue() + b.getValue().intValue(),
                a, b
        );

        assertEquals(3, sum.get());

        sum.dispose();

        a.set(10);
        // After dispose, the binding no longer tracks dependencies.
        // getValue() will return the stale cached value since it is not invalidated.
        assertTrue(sum.isValid(),
                "After dispose, the binding should remain valid (no invalidation from deps)");
        assertEquals(3, sum.get(),
                "After dispose, binding should return stale cached value");
    }
}
