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

package com.xss.it.jux.base.collections;

import xss.it.jux.base.collections.MapChangeListener;
import xss.it.jux.base.collections.ObservableMap;
import xss.it.jux.base.property.InvalidationListener;

import java.util.*;

/**
 * A fully observable {@link Map} implementation backed by a {@link HashMap}.
 *
 * <p>This class wraps a {@link HashMap} and delegates all standard map
 * operations to it. Every mutating method fires a per-key
 * {@link MapChangeListener.Change} notification followed by invalidation
 * notifications.</p>
 *
 * <p>This is the default implementation backing
 * {@link xss.it.jux.base.collections.JuxCollections#observableHashMap()}.</p>
 *
 * @param <K> the key type
 * @param <V> the value type
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class ObservableHashMap<K, V> implements ObservableMap<K, V> {

    /**
     * The backing map that stores all key-value pairs.
     */
    private final HashMap<K, V> backing = new HashMap<>();

    /**
     * Registered invalidation listeners.
     */
    private final List<InvalidationListener> invalidationListeners = new ArrayList<>();

    /**
     * Registered map change listeners.
     */
    private final List<MapChangeListener<? super K, ? super V>> changeListeners = new ArrayList<>();

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    /**
     * Creates an empty observable hash map.
     */
    public ObservableHashMap() {
    }

    // -------------------------------------------------------------------------
    // Listener management
    // -------------------------------------------------------------------------

    /** {@inheritDoc} */
    @Override
    public void addListener(InvalidationListener listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        invalidationListeners.add(listener);
    }

    /** {@inheritDoc} */
    @Override
    public void removeListener(InvalidationListener listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        invalidationListeners.remove(listener);
    }

    /** {@inheritDoc} */
    @Override
    public void addListener(MapChangeListener<? super K, ? super V> listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        changeListeners.add(listener);
    }

    /** {@inheritDoc} */
    @Override
    public void removeListener(MapChangeListener<? super K, ? super V> listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        changeListeners.remove(listener);
    }

    // -------------------------------------------------------------------------
    // Notification helpers
    // -------------------------------------------------------------------------

    /**
     * Fires a {@link SimpleChange} to all registered change listeners and
     * then notifies all invalidation listeners.
     *
     * @param key          the key that was affected
     * @param valueAdded   the new value (or {@code null} for pure removal)
     * @param valueRemoved the old value (or {@code null} for pure addition)
     * @param added        whether a value was added
     * @param removed      whether a value was removed
     */
    private void fireChange(K key, V valueAdded, V valueRemoved,
                            boolean added, boolean removed) {
        SimpleChange<K, V> change = new SimpleChange<>(this, key, valueAdded, valueRemoved,
                added, removed);

        // Notify all map change listeners
        for (MapChangeListener<? super K, ? super V> listener : changeListeners) {
            listener.onChanged(change);
        }

        // Notify all invalidation listeners
        for (InvalidationListener listener : invalidationListeners) {
            listener.invalidated(this);
        }
    }

    // -------------------------------------------------------------------------
    // Mutating operations — each fires change notifications
    // -------------------------------------------------------------------------

    /**
     * Associates the specified value with the specified key. If the key was
     * previously mapped, fires a replacement change; otherwise fires an
     * addition change.
     *
     * @param key   the key
     * @param value the value
     * @return the previous value associated with the key, or {@code null}
     */
    @Override
    public V put(K key, V value) {
        boolean hadKey = backing.containsKey(key);
        V old = backing.put(key, value);
        if (hadKey) {
            // Replacement: old value removed, new value added
            fireChange(key, value, old, true, true);
        } else {
            // Pure addition
            fireChange(key, value, null, true, false);
        }
        return old;
    }

    /**
     * Copies all entries from the specified map into this map. A separate
     * change notification is fired for each key affected.
     *
     * @param m the map whose entries are to be added
     * @throws NullPointerException if the specified map is {@code null}
     */
    @Override
    public void putAll(Map<? extends K, ? extends V> m) {
        // Fire individual change events for each entry
        for (Entry<? extends K, ? extends V> entry : m.entrySet()) {
            put(entry.getKey(), entry.getValue());
        }
    }

    /**
     * Removes the mapping for the specified key, if present, and fires a
     * removal change notification.
     *
     * @param key the key whose mapping is to be removed
     * @return the previous value associated with the key, or {@code null}
     */
    @SuppressWarnings("unchecked")
    @Override
    public V remove(Object key) {
        if (backing.containsKey(key)) {
            V old = backing.remove(key);
            // Pure removal
            fireChange((K) key, null, old, false, true);
            return old;
        }
        return null;
    }

    /**
     * Removes all entries from this map. A separate removal notification is
     * fired for each key that was present.
     */
    @Override
    public void clear() {
        // Capture all entries before clearing, then fire a removal for each
        Map<K, V> snapshot = new HashMap<>(backing);
        backing.clear();
        for (Entry<K, V> entry : snapshot.entrySet()) {
            fireChange(entry.getKey(), null, entry.getValue(), false, true);
        }
    }

    // -------------------------------------------------------------------------
    // Read-only Map operations — delegated to backing map
    // -------------------------------------------------------------------------

    /** {@inheritDoc} */
    @Override
    public int size() {
        return backing.size();
    }

    /** {@inheritDoc} */
    @Override
    public boolean isEmpty() {
        return backing.isEmpty();
    }

    /** {@inheritDoc} */
    @Override
    public boolean containsKey(Object key) {
        return backing.containsKey(key);
    }

    /** {@inheritDoc} */
    @Override
    public boolean containsValue(Object value) {
        return backing.containsValue(value);
    }

    /** {@inheritDoc} */
    @Override
    public V get(Object key) {
        return backing.get(key);
    }

    /**
     * Returns a {@link Set} view of the keys contained in this map.
     *
     * <p><strong>Note:</strong> modifications through the returned set's
     * iterator (e.g., {@code remove}) will modify the backing map but will
     * <em>not</em> fire change notifications. Use {@link #remove(Object)}
     * on this map directly to ensure notifications are fired.</p>
     *
     * @return a set view of the keys
     */
    @Override
    public Set<K> keySet() {
        return backing.keySet();
    }

    /**
     * Returns a {@link Collection} view of the values contained in this map.
     *
     * <p><strong>Note:</strong> modifications through the returned collection's
     * iterator will modify the backing map but will <em>not</em> fire change
     * notifications.</p>
     *
     * @return a collection view of the values
     */
    @Override
    public Collection<V> values() {
        return backing.values();
    }

    /**
     * Returns a {@link Set} view of the entries contained in this map.
     *
     * <p><strong>Note:</strong> modifications through the returned set's
     * iterator or through {@link Entry#setValue} will modify the backing map
     * but will <em>not</em> fire change notifications.</p>
     *
     * @return a set view of the entries
     */
    @Override
    public Set<Entry<K, V>> entrySet() {
        return backing.entrySet();
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return backing.toString();
    }

    /** {@inheritDoc} */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o instanceof Map) {
            return backing.equals(o);
        }
        return false;
    }

    /** {@inheritDoc} */
    @Override
    public int hashCode() {
        return backing.hashCode();
    }

    // -------------------------------------------------------------------------
    // SimpleChange — single key-level change descriptor
    // -------------------------------------------------------------------------

    /**
     * A concrete {@link MapChangeListener.Change} representing a single
     * key-level modification to the map (addition, removal, or replacement).
     *
     * @param <K> the key type
     * @param <V> the value type
     */
    private static final class SimpleChange<K, V> extends MapChangeListener.Change<K, V> {

        /**
         * The key that was affected by this change.
         */
        private final K key;

        /**
         * The value that was added, or {@code null} for pure removals.
         */
        private final V valueAdded;

        /**
         * The value that was removed, or {@code null} for pure additions.
         */
        private final V valueRemoved;

        /**
         * Whether a value was added (associated with the key).
         */
        private final boolean added;

        /**
         * Whether a value was removed (disassociated from the key).
         */
        private final boolean removed;

        /**
         * Constructs a new simple change descriptor.
         *
         * @param map          the source observable map
         * @param key          the affected key
         * @param valueAdded   the new value (or {@code null})
         * @param valueRemoved the old value (or {@code null})
         * @param added        whether a value was added
         * @param removed      whether a value was removed
         */
        SimpleChange(ObservableMap<K, V> map, K key, V valueAdded, V valueRemoved,
                     boolean added, boolean removed) {
            super(map);
            this.key = key;
            this.valueAdded = valueAdded;
            this.valueRemoved = valueRemoved;
            this.added = added;
            this.removed = removed;
        }

        /** {@inheritDoc} */
        @Override
        public boolean wasAdded() {
            return added;
        }

        /** {@inheritDoc} */
        @Override
        public boolean wasRemoved() {
            return removed;
        }

        /** {@inheritDoc} */
        @Override
        public K getKey() {
            return key;
        }

        /** {@inheritDoc} */
        @Override
        public V getValueAdded() {
            return valueAdded;
        }

        /** {@inheritDoc} */
        @Override
        public V getValueRemoved() {
            return valueRemoved;
        }
    }
}
