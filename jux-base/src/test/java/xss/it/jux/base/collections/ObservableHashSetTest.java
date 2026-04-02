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

package xss.it.jux.base.collections;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import xss.it.jux.base.property.InvalidationListener;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for {@link ObservableSet} backed by
 * {@link com.xss.it.jux.base.collections.ObservableHashSet},
 * created via {@link JuxCollections} factory methods.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class ObservableHashSetTest {

    @Test
    void add_newElement_firesAddedChange() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        AtomicBoolean wasAdded = new AtomicBoolean(false);
        AtomicReference<String> elementAddedRef = new AtomicReference<>();

        set.addListener((SetChangeListener<String>) change -> {
            wasAdded.set(change.wasAdded());
            elementAddedRef.set(change.getElementAdded());
        });

        set.add("hello");

        assertTrue(wasAdded.get(), "Adding a new element should fire wasAdded");
        assertEquals("hello", elementAddedRef.get());
        assertTrue(set.contains("hello"));
    }

    @Test
    void add_existingElement_doesNotFireChange() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        set.add("existing");

        AtomicBoolean fired = new AtomicBoolean(false);

        set.addListener((SetChangeListener<String>) change -> fired.set(true));

        boolean result = set.add("existing");

        assertFalse(result, "add() should return false for existing element");
        assertFalse(fired.get(), "No change should fire for duplicate add");
    }

    @Test
    void remove_existingElement_firesRemovedChange() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        set.add("target");

        AtomicBoolean wasRemoved = new AtomicBoolean(false);
        AtomicReference<String> elementRemovedRef = new AtomicReference<>();

        set.addListener((SetChangeListener<String>) change -> {
            wasRemoved.set(change.wasRemoved());
            elementRemovedRef.set(change.getElementRemoved());
        });

        set.remove("target");

        assertTrue(wasRemoved.get(), "Removing should fire wasRemoved");
        assertEquals("target", elementRemovedRef.get());
        assertFalse(set.contains("target"));
    }

    @Test
    void clear_nonEmpty_firesRemovedForEachElement() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        set.add("A");
        set.add("B");
        set.add("C");

        AtomicInteger changeCount = new AtomicInteger(0);
        Set<String> removedElements = new HashSet<>();

        set.addListener((SetChangeListener<String>) change -> {
            changeCount.incrementAndGet();
            if (change.wasRemoved()) {
                removedElements.add(change.getElementRemoved());
            }
        });

        set.clear();

        assertEquals(3, changeCount.get(),
                "clear() should fire one change per element");
        assertEquals(Set.of("A", "B", "C"), removedElements);
        assertTrue(set.isEmpty());
    }

    @Test
    void factory_observableHashSet_createsEmptySet() {
        ObservableSet<String> set = JuxCollections.observableHashSet();

        assertNotNull(set);
        assertTrue(set.isEmpty());
        assertEquals(0, set.size());
    }

    @Test
    void addAll_multipleElements_firesChangePerElement() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        AtomicInteger changeCount = new AtomicInteger(0);
        Set<String> addedElements = new HashSet<>();

        set.addListener((SetChangeListener<String>) change -> {
            changeCount.incrementAndGet();
            if (change.wasAdded()) {
                addedElements.add(change.getElementAdded());
            }
        });

        set.addAll(List.of("x", "y", "z"));

        assertEquals(3, changeCount.get(), "addAll should fire one change per element");
        assertEquals(Set.of("x", "y", "z"), addedElements);
    }

    @Test
    void size_tracksInsertionsAndRemovals() {
        ObservableSet<String> set = JuxCollections.observableHashSet();

        assertEquals(0, set.size());

        set.add("a");
        assertEquals(1, set.size());

        set.add("b");
        assertEquals(2, set.size());

        set.add("a");
        assertEquals(2, set.size(), "Adding duplicate should not change size");

        set.remove("a");
        assertEquals(1, set.size());

        set.clear();
        assertEquals(0, set.size());
    }

    @Test
    void contains_afterAdd_returnsTrue() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        set.add("item");

        assertTrue(set.contains("item"));
        assertFalse(set.contains("other"));
    }

    @Test
    void remove_nonExistentElement_doesNotFireChange() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        AtomicBoolean fired = new AtomicBoolean(false);

        set.addListener((SetChangeListener<String>) change -> fired.set(true));

        boolean result = set.remove("nonexistent");

        assertFalse(result);
        assertFalse(fired.get(), "Removing a nonexistent element should not fire a change");
    }

    @Test
    void addListener_invalidation_firesOnMutation() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        AtomicInteger count = new AtomicInteger(0);

        set.addListener((InvalidationListener) obs -> count.incrementAndGet());

        set.add("a");
        set.add("b");
        set.remove("a");

        assertEquals(3, count.get());
    }

    @Test
    void removeListener_setChange_afterRemoval_noNotification() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        AtomicBoolean fired = new AtomicBoolean(false);

        SetChangeListener<String> listener = change -> fired.set(true);
        set.addListener(listener);
        set.removeListener(listener);

        set.add("test");
        assertFalse(fired.get());
    }

    @Test
    void removeListener_invalidation_afterRemoval_noNotification() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        AtomicBoolean fired = new AtomicBoolean(false);

        InvalidationListener listener = obs -> fired.set(true);
        set.addListener(listener);
        set.removeListener(listener);

        set.add("test");
        assertFalse(fired.get());
    }

    @Test
    void iterator_returnsAllElements() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        set.add("a");
        set.add("b");
        set.add("c");

        Set<String> collected = new HashSet<>();
        for (String s : set) {
            collected.add(s);
        }

        assertEquals(Set.of("a", "b", "c"), collected);
    }

    @Test
    void isEmpty_afterClear_returnsTrue() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        set.add("a");

        assertFalse(set.isEmpty());

        set.clear();
        assertTrue(set.isEmpty());
    }

    @Test
    void toArray_returnsAllElements() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        set.add("x");
        set.add("y");

        Object[] array = set.toArray();
        assertEquals(2, array.length);
        Set<Object> asSet = Set.of(array);
        assertTrue(asSet.contains("x"));
        assertTrue(asSet.contains("y"));
    }
}
