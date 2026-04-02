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
import xss.it.jux.base.property.InvalidationListener;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for {@link ObservableList} backed by
 * {@link com.xss.it.jux.base.collections.ObservableArrayList},
 * created via {@link JuxCollections} factory methods.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class ObservableArrayListTest {

    @Test
    void add_singleItem_firesAddedChange() {
        ObservableList<String> list = JuxCollections.observableArrayList();
        AtomicBoolean fired = new AtomicBoolean(false);
        AtomicReference<List<? extends String>> addedRef = new AtomicReference<>();

        list.addListener((ListChangeListener<String>) change -> {
            while (change.next()) {
                if (change.wasAdded()) {
                    fired.set(true);
                    addedRef.set(change.getAddedSubList());
                }
            }
        });

        list.add("Alice");

        assertTrue(fired.get(), "Listener should have been notified of addition");
        assertEquals(List.of("Alice"), addedRef.get());
        assertFalse(addedRef.get().isEmpty());
    }

    @Test
    void add_atIndex_firesAddedChangeWithCorrectRange() {
        ObservableList<String> list = JuxCollections.observableArrayList("A", "C");
        AtomicInteger fromRef = new AtomicInteger(-1);
        AtomicInteger toRef = new AtomicInteger(-1);
        AtomicReference<List<? extends String>> addedRef = new AtomicReference<>();

        list.addListener((ListChangeListener<String>) change -> {
            while (change.next()) {
                fromRef.set(change.getFrom());
                toRef.set(change.getTo());
                addedRef.set(change.getAddedSubList());
            }
        });

        list.add(1, "B");

        assertEquals(1, fromRef.get(), "from index should be 1");
        assertEquals(2, toRef.get(), "to index should be 2");
        assertEquals(List.of("B"), addedRef.get());
        assertEquals(List.of("A", "B", "C"), list);
    }

    @Test
    void addAll_multipleItems_firesSingleChange() {
        ObservableList<String> list = JuxCollections.observableArrayList();
        AtomicInteger changeCount = new AtomicInteger(0);
        AtomicReference<List<? extends String>> addedRef = new AtomicReference<>();
        AtomicInteger fromRef = new AtomicInteger(-1);
        AtomicInteger toRef = new AtomicInteger(-1);

        list.addListener((ListChangeListener<String>) change -> {
            while (change.next()) {
                changeCount.incrementAndGet();
                addedRef.set(new ArrayList<>(change.getAddedSubList()));
                fromRef.set(change.getFrom());
                toRef.set(change.getTo());
            }
        });

        list.addAll(Arrays.asList("X", "Y", "Z"));

        assertEquals(1, changeCount.get(), "addAll should fire a single change");
        assertTrue(addedRef.get().containsAll(List.of("X", "Y", "Z")));
        assertEquals(0, fromRef.get());
        assertEquals(3, toRef.get());
    }

    @Test
    void remove_existingItem_firesRemovedChange() {
        ObservableList<String> list = JuxCollections.observableArrayList("A", "B", "C");
        AtomicBoolean removedFlag = new AtomicBoolean(false);
        AtomicReference<List<? extends String>> removedRef = new AtomicReference<>();

        list.addListener((ListChangeListener<String>) change -> {
            while (change.next()) {
                if (change.wasRemoved()) {
                    removedFlag.set(true);
                    removedRef.set(change.getRemoved());
                }
            }
        });

        list.remove("B");

        assertTrue(removedFlag.get(), "Listener should have been notified of removal");
        assertEquals(List.of("B"), removedRef.get());
        assertEquals(List.of("A", "C"), list);
    }

    @Test
    void remove_atIndex_firesRemovedChangeWithCorrectItem() {
        ObservableList<String> list = JuxCollections.observableArrayList("X", "Y", "Z");
        AtomicReference<List<? extends String>> removedRef = new AtomicReference<>();
        AtomicInteger fromRef = new AtomicInteger(-1);

        list.addListener((ListChangeListener<String>) change -> {
            while (change.next()) {
                removedRef.set(change.getRemoved());
                fromRef.set(change.getFrom());
            }
        });

        String removed = list.remove(1);

        assertEquals("Y", removed);
        assertEquals(List.of("Y"), removedRef.get());
        assertEquals(1, fromRef.get());
    }

    @Test
    void set_atIndex_firesReplacedChange() {
        ObservableList<String> list = JuxCollections.observableArrayList("old");
        AtomicBoolean wasReplaced = new AtomicBoolean(false);
        AtomicBoolean wasAdded = new AtomicBoolean(false);
        AtomicBoolean wasRemoved = new AtomicBoolean(false);
        AtomicReference<List<? extends String>> addedRef = new AtomicReference<>();
        AtomicReference<List<? extends String>> removedRef = new AtomicReference<>();

        list.addListener((ListChangeListener<String>) change -> {
            while (change.next()) {
                wasReplaced.set(change.wasReplaced());
                wasAdded.set(change.wasAdded());
                wasRemoved.set(change.wasRemoved());
                addedRef.set(change.getAddedSubList());
                removedRef.set(change.getRemoved());
            }
        });

        list.set(0, "new");

        assertTrue(wasReplaced.get(), "set() should fire a replaced change");
        assertTrue(wasAdded.get(), "replaced change should report wasAdded");
        assertTrue(wasRemoved.get(), "replaced change should report wasRemoved");
        assertEquals(List.of("new"), addedRef.get());
        assertEquals(List.of("old"), removedRef.get());
    }

    @Test
    void clear_nonEmpty_firesRemovedChangeWithAllItems() {
        ObservableList<String> list = JuxCollections.observableArrayList("A", "B", "C");
        AtomicReference<List<? extends String>> removedRef = new AtomicReference<>();

        list.addListener((ListChangeListener<String>) change -> {
            while (change.next()) {
                removedRef.set(new ArrayList<>(change.getRemoved()));
            }
        });

        list.clear();

        assertTrue(list.isEmpty());
        assertNotNull(removedRef.get());
        assertEquals(List.of("A", "B", "C"), removedRef.get());
    }

    @Test
    void setAll_replacesContent_firesSingleChange() {
        ObservableList<String> list = JuxCollections.observableArrayList("old1", "old2");
        AtomicInteger changeCount = new AtomicInteger(0);
        AtomicReference<List<? extends String>> addedRef = new AtomicReference<>();
        AtomicReference<List<? extends String>> removedRef = new AtomicReference<>();

        list.addListener((ListChangeListener<String>) change -> {
            while (change.next()) {
                changeCount.incrementAndGet();
                addedRef.set(new ArrayList<>(change.getAddedSubList()));
                removedRef.set(new ArrayList<>(change.getRemoved()));
            }
        });

        list.setAll("new1", "new2", "new3");

        assertEquals(1, changeCount.get(), "setAll should fire exactly one change");
        assertEquals(List.of("new1", "new2", "new3"), addedRef.get());
        assertEquals(List.of("old1", "old2"), removedRef.get());
        assertEquals(List.of("new1", "new2", "new3"), list);
    }

    @Test
    void addListener_invalidation_firesOnAnyMutation() {
        ObservableList<String> list = JuxCollections.observableArrayList();
        AtomicInteger invalidationCount = new AtomicInteger(0);

        list.addListener((InvalidationListener) observable -> invalidationCount.incrementAndGet());

        list.add("A");
        list.add("B");
        list.remove("A");

        assertEquals(3, invalidationCount.get(),
                "Invalidation listener should fire on every mutation");
    }

    @Test
    void removeListener_afterRemoval_noNotification() {
        ObservableList<String> list = JuxCollections.observableArrayList();
        AtomicInteger count = new AtomicInteger(0);

        ListChangeListener<String> listener = change -> {
            while (change.next()) {
                count.incrementAndGet();
            }
        };

        list.addListener(listener);
        list.add("first");
        assertEquals(1, count.get());

        list.removeListener(listener);
        list.add("second");
        assertEquals(1, count.get(), "Listener should not fire after removal");
    }

    @Test
    void size_afterOperations_correct() {
        ObservableList<String> list = JuxCollections.observableArrayList();
        assertEquals(0, list.size());

        list.add("A");
        assertEquals(1, list.size());

        list.addAll(Arrays.asList("B", "C"));
        assertEquals(3, list.size());

        list.remove("B");
        assertEquals(2, list.size());

        list.clear();
        assertEquals(0, list.size());
    }

    @Test
    void get_afterAdd_returnsCorrectElement() {
        ObservableList<String> list = JuxCollections.observableArrayList();
        list.add("first");
        list.add("second");
        list.add("third");

        assertEquals("first", list.get(0));
        assertEquals("second", list.get(1));
        assertEquals("third", list.get(2));
    }

    @Test
    void changeNext_singleOperation_returnsTrueThenFalse() {
        ObservableList<String> list = JuxCollections.observableArrayList();
        AtomicInteger nextTrueCount = new AtomicInteger(0);
        AtomicBoolean secondNextResult = new AtomicBoolean(true);

        list.addListener((ListChangeListener<String>) change -> {
            if (change.next()) {
                nextTrueCount.incrementAndGet();
                secondNextResult.set(change.next());
            }
        });

        list.add("item");

        assertEquals(1, nextTrueCount.get(), "First next() should return true");
        assertFalse(secondNextResult.get(), "Second next() should return false");
    }

    @Test
    void factory_observableArrayList_createsEmptyList() {
        ObservableList<String> list = JuxCollections.observableArrayList();

        assertNotNull(list);
        assertTrue(list.isEmpty());
        assertEquals(0, list.size());
    }

    @Test
    void factory_observableArrayListVarargs_createsWithElements() {
        ObservableList<String> list = JuxCollections.observableArrayList("A", "B", "C");

        assertNotNull(list);
        assertEquals(3, list.size());
        assertEquals("A", list.get(0));
        assertEquals("B", list.get(1));
        assertEquals("C", list.get(2));
    }
}
