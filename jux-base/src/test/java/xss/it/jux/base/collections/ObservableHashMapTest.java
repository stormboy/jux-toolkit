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
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for {@link ObservableMap} backed by
 * {@link com.xss.it.jux.base.collections.ObservableHashMap},
 * created via {@link JuxCollections} factory methods.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class ObservableHashMapTest {

    @Test
    void put_newKey_firesAddedChange() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        AtomicBoolean wasAdded = new AtomicBoolean(false);
        AtomicReference<String> keyRef = new AtomicReference<>();
        AtomicReference<Integer> valueAddedRef = new AtomicReference<>();

        map.addListener((MapChangeListener<String, Integer>) change -> {
            wasAdded.set(change.wasAdded());
            keyRef.set(change.getKey());
            valueAddedRef.set(change.getValueAdded());
        });

        map.put("score", 100);

        assertTrue(wasAdded.get(), "Putting a new key should fire wasAdded");
        assertEquals("score", keyRef.get());
        assertEquals(100, valueAddedRef.get());
    }

    @Test
    void put_existingKey_firesRemovedAndAdded() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        map.put("score", 100);

        AtomicBoolean wasAdded = new AtomicBoolean(false);
        AtomicBoolean wasRemoved = new AtomicBoolean(false);
        AtomicReference<Integer> valueAddedRef = new AtomicReference<>();
        AtomicReference<Integer> valueRemovedRef = new AtomicReference<>();

        map.addListener((MapChangeListener<String, Integer>) change -> {
            wasAdded.set(change.wasAdded());
            wasRemoved.set(change.wasRemoved());
            valueAddedRef.set(change.getValueAdded());
            valueRemovedRef.set(change.getValueRemoved());
        });

        map.put("score", 200);

        assertTrue(wasAdded.get(), "Replacing should report wasAdded");
        assertTrue(wasRemoved.get(), "Replacing should report wasRemoved");
        assertEquals(200, valueAddedRef.get());
        assertEquals(100, valueRemovedRef.get());
    }

    @Test
    void remove_existingKey_firesRemovedChange() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        map.put("key", 42);

        AtomicBoolean wasRemoved = new AtomicBoolean(false);
        AtomicReference<String> keyRef = new AtomicReference<>();
        AtomicReference<Integer> valueRemovedRef = new AtomicReference<>();

        map.addListener((MapChangeListener<String, Integer>) change -> {
            wasRemoved.set(change.wasRemoved());
            keyRef.set(change.getKey());
            valueRemovedRef.set(change.getValueRemoved());
        });

        map.remove("key");

        assertTrue(wasRemoved.get(), "Removing should fire wasRemoved");
        assertEquals("key", keyRef.get());
        assertEquals(42, valueRemovedRef.get());
    }

    @Test
    void clear_nonEmpty_firesMultipleChanges() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        map.put("a", 1);
        map.put("b", 2);
        map.put("c", 3);

        AtomicInteger changeCount = new AtomicInteger(0);
        List<String> removedKeys = new ArrayList<>();

        map.addListener((MapChangeListener<String, Integer>) change -> {
            changeCount.incrementAndGet();
            if (change.wasRemoved()) {
                removedKeys.add(change.getKey());
            }
        });

        map.clear();

        assertEquals(3, changeCount.get(),
                "clear() should fire one change per entry");
        assertTrue(removedKeys.containsAll(List.of("a", "b", "c")));
        assertTrue(map.isEmpty());
    }

    @Test
    void addListener_invalidation_firesOnMutation() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        AtomicInteger invalidationCount = new AtomicInteger(0);

        map.addListener((InvalidationListener) observable -> invalidationCount.incrementAndGet());

        map.put("x", 1);
        map.put("y", 2);
        map.remove("x");

        assertEquals(3, invalidationCount.get(),
                "Invalidation listener should fire on every mutation");
    }

    @Test
    void factory_observableHashMap_createsEmptyMap() {
        ObservableMap<String, String> map = JuxCollections.observableHashMap();

        assertNotNull(map);
        assertTrue(map.isEmpty());
        assertEquals(0, map.size());
    }

    @Test
    void putAll_multipleEntries_firesChangePerEntry() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        AtomicInteger changeCount = new AtomicInteger(0);
        List<String> addedKeys = new ArrayList<>();

        map.addListener((MapChangeListener<String, Integer>) change -> {
            changeCount.incrementAndGet();
            if (change.wasAdded()) {
                addedKeys.add(change.getKey());
            }
        });

        map.putAll(Map.of("a", 1, "b", 2, "c", 3));

        assertEquals(3, changeCount.get(), "putAll should fire one change per entry");
        assertTrue(addedKeys.containsAll(List.of("a", "b", "c")));
    }

    @Test
    void size_tracksInsertionsAndRemovals() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();

        assertEquals(0, map.size());

        map.put("a", 1);
        assertEquals(1, map.size());

        map.put("b", 2);
        assertEquals(2, map.size());

        map.put("a", 10);
        assertEquals(2, map.size(), "Replacing a key should not change size");

        map.remove("a");
        assertEquals(1, map.size());

        map.clear();
        assertEquals(0, map.size());
    }

    @Test
    void containsKey_afterPut_returnsTrue() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        map.put("key", 42);

        assertTrue(map.containsKey("key"));
        assertFalse(map.containsKey("other"));
    }

    @Test
    void containsValue_afterPut_returnsTrue() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        map.put("key", 42);

        assertTrue(map.containsValue(42));
        assertFalse(map.containsValue(99));
    }

    @Test
    void get_existingKey_returnsValue() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        map.put("key", 42);

        assertEquals(42, map.get("key"));
    }

    @Test
    void get_missingKey_returnsNull() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();

        assertNull(map.get("missing"));
    }

    @Test
    void remove_nonExistentKey_doesNotFireChange() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        AtomicBoolean fired = new AtomicBoolean(false);

        map.addListener((MapChangeListener<String, Integer>) change -> fired.set(true));

        map.remove("nonexistent");

        assertFalse(fired.get(), "Removing a nonexistent key should not fire a change");
    }

    @Test
    void removeListener_mapChange_afterRemoval_noNotification() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        AtomicBoolean fired = new AtomicBoolean(false);

        MapChangeListener<String, Integer> listener = change -> fired.set(true);
        map.addListener(listener);
        map.removeListener(listener);

        map.put("key", 1);
        assertFalse(fired.get());
    }

    @Test
    void removeListener_invalidation_afterRemoval_noNotification() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        AtomicBoolean fired = new AtomicBoolean(false);

        InvalidationListener listener = obs -> fired.set(true);
        map.addListener(listener);
        map.removeListener(listener);

        map.put("key", 1);
        assertFalse(fired.get());
    }

    @Test
    void keySet_returnsAllKeys() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        map.put("a", 1);
        map.put("b", 2);
        map.put("c", 3);

        assertEquals(3, map.keySet().size());
        assertTrue(map.keySet().containsAll(List.of("a", "b", "c")));
    }

    @Test
    void values_returnsAllValues() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        map.put("a", 1);
        map.put("b", 2);

        assertEquals(2, map.values().size());
        assertTrue(map.values().containsAll(List.of(1, 2)));
    }

    @Test
    void isEmpty_afterClear_returnsTrue() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        map.put("a", 1);

        assertFalse(map.isEmpty());

        map.clear();
        assertTrue(map.isEmpty());
    }
}
