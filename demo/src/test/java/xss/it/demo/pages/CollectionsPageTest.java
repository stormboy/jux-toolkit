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
import xss.it.jux.base.collections.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for collection features demonstrated in {@link CollectionsPage}.
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
class CollectionsPageTest {

    // ── ObservableList ──

    @Test
    void observableList_add_firesAddedChange() {
        ObservableList<String> list = JuxCollections.observableArrayList();
        var added = new AtomicReference<List<? extends String>>();

        list.addListener((ListChangeListener.Change<? extends String> c) -> {
            while (c.next()) {
                if (c.wasAdded()) {
                    added.set(new ArrayList<>(c.getAddedSubList()));
                }
            }
        });

        list.add("alpha");
        assertNotNull(added.get());
        assertEquals(List.of("alpha"), added.get());
    }

    @Test
    void observableList_remove_firesRemovedChange() {
        ObservableList<String> list = JuxCollections.observableArrayList("alpha", "beta");
        var removed = new AtomicReference<List<? extends String>>();

        list.addListener((ListChangeListener.Change<? extends String> c) -> {
            while (c.next()) {
                if (c.wasRemoved()) {
                    removed.set(new ArrayList<>(c.getRemoved()));
                }
            }
        });

        list.remove("alpha");
        assertNotNull(removed.get());
        assertEquals(List.of("alpha"), removed.get());
    }

    @Test
    void observableList_clear_firesRemovedChangeWithAllItems() {
        ObservableList<String> list = JuxCollections.observableArrayList("a", "b", "c");
        var removed = new AtomicReference<List<? extends String>>();

        list.addListener((ListChangeListener.Change<? extends String> c) -> {
            while (c.next()) {
                if (c.wasRemoved()) {
                    removed.set(new ArrayList<>(c.getRemoved()));
                }
            }
        });

        list.clear();
        assertNotNull(removed.get());
        assertEquals(3, removed.get().size());
    }

    @Test
    void observableList_addAll_firesSingleChange() {
        ObservableList<String> list = JuxCollections.observableArrayList();
        var changeCount = new java.util.concurrent.atomic.AtomicInteger(0);

        list.addListener((ListChangeListener.Change<? extends String> c) -> {
            while (c.next()) {
                changeCount.incrementAndGet();
            }
        });

        list.addAll(List.of("x", "y", "z"));
        assertEquals(1, changeCount.get());
        assertEquals(3, list.size());
    }

    @Test
    void observableList_changeGetFrom_returnsCorrectIndex() {
        ObservableList<String> list = JuxCollections.observableArrayList("existing");
        var fromIndex = new java.util.concurrent.atomic.AtomicInteger(-1);

        list.addListener((ListChangeListener.Change<? extends String> c) -> {
            while (c.next()) {
                if (c.wasAdded()) {
                    fromIndex.set(c.getFrom());
                }
            }
        });

        list.add("new");
        assertEquals(1, fromIndex.get());
    }

    // ── ObservableMap ──

    @Test
    void observableMap_put_firesAddedChange() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        var addedKey = new AtomicReference<String>();
        var addedValue = new AtomicReference<Integer>();

        map.addListener((MapChangeListener.Change<? extends String, ? extends Integer> c) -> {
            if (c.wasAdded()) {
                addedKey.set(c.getKey());
                addedValue.set(c.getValueAdded());
            }
        });

        map.put("score", 100);
        assertEquals("score", addedKey.get());
        assertEquals(100, addedValue.get());
    }

    @Test
    void observableMap_remove_firesRemovedChange() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        map.put("key", 42);

        var removedKey = new AtomicReference<String>();
        var removedValue = new AtomicReference<Integer>();

        map.addListener((MapChangeListener.Change<? extends String, ? extends Integer> c) -> {
            if (c.wasRemoved()) {
                removedKey.set(c.getKey());
                removedValue.set(c.getValueRemoved());
            }
        });

        map.remove("key");
        assertEquals("key", removedKey.get());
        assertEquals(42, removedValue.get());
    }

    @Test
    void observableMap_putExisting_firesRemovedThenAdded() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        map.put("k", 1);

        var wasAdded = new AtomicBoolean(false);
        var wasRemoved = new AtomicBoolean(false);

        map.addListener((MapChangeListener.Change<? extends String, ? extends Integer> c) -> {
            if (c.wasAdded()) wasAdded.set(true);
            if (c.wasRemoved()) wasRemoved.set(true);
        });

        map.put("k", 2);
        assertTrue(wasAdded.get());
        assertTrue(wasRemoved.get());
    }

    // ── ObservableSet ──

    @Test
    void observableSet_add_firesAddedChange() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        var addedElement = new AtomicReference<String>();

        set.addListener((SetChangeListener.Change<? extends String> c) -> {
            if (c.wasAdded()) {
                addedElement.set(c.getElementAdded());
            }
        });

        set.add("item");
        assertEquals("item", addedElement.get());
    }

    @Test
    void observableSet_addDuplicate_doesNotFireChange() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        set.add("existing");

        var fired = new AtomicBoolean(false);
        set.addListener((SetChangeListener.Change<? extends String> c) -> fired.set(true));

        set.add("existing");
        assertFalse(fired.get());
    }

    @Test
    void observableSet_remove_firesRemovedChange() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        set.add("item");

        var removedElement = new AtomicReference<String>();
        set.addListener((SetChangeListener.Change<? extends String> c) -> {
            if (c.wasRemoved()) {
                removedElement.set(c.getElementRemoved());
            }
        });

        set.remove("item");
        assertEquals("item", removedElement.get());
    }

    // ── JuxCollections factory ──

    @Test
    void observableArrayList_withInitialElements_containsAll() {
        ObservableList<String> list = JuxCollections.observableArrayList("a", "b", "c");
        assertEquals(3, list.size());
        assertEquals("a", list.get(0));
        assertEquals("b", list.get(1));
        assertEquals("c", list.get(2));
    }

    @Test
    void observableHashMap_isEmpty_initially() {
        ObservableMap<String, String> map = JuxCollections.observableHashMap();
        assertTrue(map.isEmpty());
    }

    @Test
    void observableHashSet_isEmpty_initially() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        assertTrue(set.isEmpty());
    }
}
