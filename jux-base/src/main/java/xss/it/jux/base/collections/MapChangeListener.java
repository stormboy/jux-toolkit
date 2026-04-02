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

/**
 * A listener that receives notifications of changes to an {@link ObservableMap}.
 *
 * <p>Each notification is delivered as a {@link Change} object that describes
 * a single key-level modification (put, remove, or replace) applied to the map.</p>
 *
 * <p>This is a {@link FunctionalInterface} and can be used as a lambda:</p>
 * <pre>{@code
 * map.addListener((MapChangeListener<String, Integer>) change -> {
 *     if (change.wasAdded()) {
 *         System.out.println("Put: " + change.getKey() + " = " + change.getValueAdded());
 *     }
 *     if (change.wasRemoved()) {
 *         System.out.println("Removed: " + change.getKey() + " was " + change.getValueRemoved());
 *     }
 * });
 * }</pre>
 *
 * @param <K> the key type of the observed map
 * @param <V> the value type of the observed map
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@FunctionalInterface
public interface MapChangeListener<K, V> {

    /**
     * Called after a change has been made to an {@link ObservableMap}.
     *
     * <p>The {@code change} object is only valid for the duration of this
     * callback. Callers must not retain a reference to it after returning.</p>
     *
     * @param change the change descriptor, never {@code null}
     */
    void onChanged(Change<? extends K, ? extends V> change);

    /**
     * Represents a single key-level change applied to an {@link ObservableMap}.
     *
     * <p>A change is either an addition ({@link #wasAdded()} is {@code true}),
     * a removal ({@link #wasRemoved()} is {@code true}), or a replacement
     * (both are {@code true}).</p>
     *
     * @param <K> the key type of the map
     * @param <V> the value type of the map
     */
    abstract class Change<K, V> {

        /**
         * The observable map that was changed.
         */
        private final ObservableMap<K, V> map;

        /**
         * Constructs a new {@code Change} associated with the given map.
         *
         * @param map the observable map that was modified, must not be {@code null}
         */
        protected Change(ObservableMap<K, V> map) {
            this.map = map;
        }

        /**
         * Returns the observable map that was changed.
         *
         * @return the source map, never {@code null}
         */
        public ObservableMap<K, V> getMap() {
            return map;
        }

        /**
         * Indicates whether a value was associated with the key as part of
         * this change (either a new entry or a replacement).
         *
         * @return {@code true} if a new value was added for the key
         */
        public abstract boolean wasAdded();

        /**
         * Indicates whether a previously associated value was removed from
         * the key as part of this change (either a removal or a replacement).
         *
         * @return {@code true} if an old value was removed for the key
         */
        public abstract boolean wasRemoved();

        /**
         * Returns the key that was affected by this change.
         *
         * @return the affected key
         */
        public abstract K getKey();

        /**
         * Returns the value that was added (associated) with the key, or
         * {@code null} if this change was a pure removal.
         *
         * @return the added value, or {@code null}
         */
        public abstract V getValueAdded();

        /**
         * Returns the value that was removed (disassociated) from the key, or
         * {@code null} if this change was a pure addition.
         *
         * @return the removed value, or {@code null}
         */
        public abstract V getValueRemoved();
    }
}
