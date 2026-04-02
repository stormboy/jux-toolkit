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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for the {@link JuxCollections} factory class.
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class JuxCollectionsTest {

    // ── observableArrayList() ──

    @Test
    void observableArrayList_noArgs_createsEmptyList() {
        ObservableList<String> list = JuxCollections.observableArrayList();

        assertNotNull(list);
        assertTrue(list.isEmpty());
        assertEquals(0, list.size());
    }

    @Test
    void observableArrayList_noArgs_supportsMutation() {
        ObservableList<String> list = JuxCollections.observableArrayList();

        list.add("alpha");
        assertEquals(1, list.size());
        assertEquals("alpha", list.get(0));
    }

    // ── observableArrayList(E...) ──

    @Test
    void observableArrayList_varargs_containsElements() {
        ObservableList<String> list = JuxCollections.observableArrayList("a", "b", "c");

        assertEquals(3, list.size());
        assertEquals("a", list.get(0));
        assertEquals("b", list.get(1));
        assertEquals("c", list.get(2));
    }

    @Test
    void observableArrayList_varargs_emptyArray_createsEmptyList() {
        ObservableList<String> list = JuxCollections.observableArrayList();

        assertTrue(list.isEmpty());
    }

    @Test
    void observableArrayList_varargs_firesListenerOnSubsequentAdd() {
        ObservableList<String> list = JuxCollections.observableArrayList("x");
        AtomicBoolean fired = new AtomicBoolean(false);

        list.addListener((ListChangeListener<String>) change -> fired.set(true));

        list.add("y");
        assertTrue(fired.get());
    }

    // ── observableList(List) ──

    @Test
    void observableList_fromExistingList_copiesElements() {
        List<Integer> backing = new ArrayList<>(List.of(1, 2, 3));
        ObservableList<Integer> list = JuxCollections.observableList(backing);

        assertEquals(3, list.size());
        assertEquals(1, list.get(0));
        assertEquals(2, list.get(1));
        assertEquals(3, list.get(2));
    }

    @Test
    void observableList_fromExistingList_independentOfBacking() {
        List<Integer> backing = new ArrayList<>(List.of(1, 2));
        ObservableList<Integer> list = JuxCollections.observableList(backing);

        // Mutating the original backing list should not affect the observable list
        backing.add(3);
        assertEquals(2, list.size());
    }

    @Test
    void observableList_nullList_throwsNPE() {
        assertThrows(NullPointerException.class, () -> JuxCollections.observableList(null));
    }

    // ── unmodifiableObservableList ──

    @Test
    void unmodifiableObservableList_add_throwsUnsupported() {
        ObservableList<String> source = JuxCollections.observableArrayList("a");
        ObservableList<String> readOnly = JuxCollections.unmodifiableObservableList(source);

        assertThrows(UnsupportedOperationException.class, () -> readOnly.add("b"));
    }

    @Test
    void unmodifiableObservableList_remove_throwsUnsupported() {
        ObservableList<String> source = JuxCollections.observableArrayList("a");
        ObservableList<String> readOnly = JuxCollections.unmodifiableObservableList(source);

        assertThrows(UnsupportedOperationException.class, () -> readOnly.remove(0));
    }

    @Test
    void unmodifiableObservableList_set_throwsUnsupported() {
        ObservableList<String> source = JuxCollections.observableArrayList("a");
        ObservableList<String> readOnly = JuxCollections.unmodifiableObservableList(source);

        assertThrows(UnsupportedOperationException.class, () -> readOnly.set(0, "b"));
    }

    @Test
    void unmodifiableObservableList_setAll_throwsUnsupported() {
        ObservableList<String> source = JuxCollections.observableArrayList("a");
        ObservableList<String> readOnly = JuxCollections.unmodifiableObservableList(source);

        assertThrows(UnsupportedOperationException.class, () -> readOnly.setAll("x", "y"));
    }

    @Test
    void unmodifiableObservableList_readDelegatesToSource() {
        ObservableList<String> source = JuxCollections.observableArrayList("a", "b");
        ObservableList<String> readOnly = JuxCollections.unmodifiableObservableList(source);

        assertEquals(2, readOnly.size());
        assertEquals("a", readOnly.get(0));
        assertEquals("b", readOnly.get(1));
    }

    @Test
    void unmodifiableObservableList_reflectsSourceChanges() {
        ObservableList<String> source = JuxCollections.observableArrayList("a");
        ObservableList<String> readOnly = JuxCollections.unmodifiableObservableList(source);

        source.add("b");
        assertEquals(2, readOnly.size());
        assertEquals("b", readOnly.get(1));
    }

    @Test
    void unmodifiableObservableList_listenerFiresOnSourceChange() {
        ObservableList<String> source = JuxCollections.observableArrayList("a");
        ObservableList<String> readOnly = JuxCollections.unmodifiableObservableList(source);

        AtomicBoolean fired = new AtomicBoolean(false);
        readOnly.addListener((ListChangeListener<String>) change -> fired.set(true));

        source.add("b");
        assertTrue(fired.get());
    }

    @Test
    void unmodifiableObservableList_nullSource_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> JuxCollections.unmodifiableObservableList(null));
    }

    // ── observableHashMap() ──

    @Test
    void observableHashMap_createsEmptyMap() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();

        assertNotNull(map);
        assertTrue(map.isEmpty());
        assertEquals(0, map.size());
    }

    @Test
    void observableHashMap_supportsMutation() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();

        map.put("key", 42);
        assertEquals(42, map.get("key"));
        assertEquals(1, map.size());
    }

    // ── observableMap(Map) ──

    @Test
    void observableMap_fromExistingMap_copiesEntries() {
        Map<String, String> backing = new HashMap<>();
        backing.put("host", "localhost");
        backing.put("port", "8080");

        ObservableMap<String, String> map = JuxCollections.observableMap(backing);

        assertEquals(2, map.size());
        assertEquals("localhost", map.get("host"));
        assertEquals("8080", map.get("port"));
    }

    @Test
    void observableMap_fromExistingMap_independentOfBacking() {
        Map<String, String> backing = new HashMap<>();
        backing.put("a", "1");

        ObservableMap<String, String> map = JuxCollections.observableMap(backing);

        backing.put("b", "2");
        assertEquals(1, map.size());
    }

    @Test
    void observableMap_nullMap_throwsNPE() {
        assertThrows(NullPointerException.class, () -> JuxCollections.observableMap(null));
    }

    @Test
    void observableMap_firesListenerOnMutation() {
        Map<String, Integer> backing = Map.of("x", 1);
        ObservableMap<String, Integer> map = JuxCollections.observableMap(backing);

        AtomicBoolean fired = new AtomicBoolean(false);
        map.addListener((MapChangeListener<String, Integer>) change -> fired.set(true));

        map.put("y", 2);
        assertTrue(fired.get());
    }

    // ── observableHashSet() ──

    @Test
    void observableHashSet_createsEmptySet() {
        ObservableSet<String> set = JuxCollections.observableHashSet();

        assertNotNull(set);
        assertTrue(set.isEmpty());
        assertEquals(0, set.size());
    }

    @Test
    void observableHashSet_supportsMutation() {
        ObservableSet<String> set = JuxCollections.observableHashSet();

        set.add("hello");
        assertTrue(set.contains("hello"));
        assertEquals(1, set.size());
    }

    // ── observableSet(Set) ──

    @Test
    void observableSet_fromExistingSet_copiesElements() {
        Set<Integer> backing = new HashSet<>(Set.of(1, 2, 3));
        ObservableSet<Integer> set = JuxCollections.observableSet(backing);

        assertEquals(3, set.size());
        assertTrue(set.contains(1));
        assertTrue(set.contains(2));
        assertTrue(set.contains(3));
    }

    @Test
    void observableSet_fromExistingSet_independentOfBacking() {
        Set<Integer> backing = new HashSet<>(Set.of(1));
        ObservableSet<Integer> set = JuxCollections.observableSet(backing);

        backing.add(2);
        assertEquals(1, set.size());
    }

    @Test
    void observableSet_nullSet_throwsNPE() {
        assertThrows(NullPointerException.class, () -> JuxCollections.observableSet(null));
    }

    @Test
    void observableSet_firesListenerOnMutation() {
        ObservableSet<String> set = JuxCollections.observableSet(Set.of("a"));

        AtomicBoolean fired = new AtomicBoolean(false);
        set.addListener((SetChangeListener<String>) change -> fired.set(true));

        set.add("b");
        assertTrue(fired.get());
    }

    // ── invalidation listener forwarding ──

    @Test
    void observableArrayList_invalidationListener_firesOnMutation() {
        ObservableList<String> list = JuxCollections.observableArrayList();
        AtomicInteger count = new AtomicInteger(0);

        list.addListener((InvalidationListener) obs -> count.incrementAndGet());

        list.add("a");
        list.add("b");
        list.remove("a");

        assertEquals(3, count.get());
    }

    @Test
    void observableHashMap_invalidationListener_firesOnMutation() {
        ObservableMap<String, Integer> map = JuxCollections.observableHashMap();
        AtomicInteger count = new AtomicInteger(0);

        map.addListener((InvalidationListener) obs -> count.incrementAndGet());

        map.put("a", 1);
        map.put("b", 2);
        map.remove("a");

        assertEquals(3, count.get());
    }

    @Test
    void observableHashSet_invalidationListener_firesOnMutation() {
        ObservableSet<String> set = JuxCollections.observableHashSet();
        AtomicInteger count = new AtomicInteger(0);

        set.addListener((InvalidationListener) obs -> count.incrementAndGet());

        set.add("x");
        set.add("y");
        set.remove("x");

        assertEquals(3, count.get());
    }
}
