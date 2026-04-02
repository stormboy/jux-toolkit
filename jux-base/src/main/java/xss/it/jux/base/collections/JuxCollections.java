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

import com.xss.it.jux.base.collections.ObservableArrayList;
import com.xss.it.jux.base.collections.ObservableHashMap;
import com.xss.it.jux.base.collections.ObservableHashSet;
import xss.it.jux.base.property.InvalidationListener;

import java.util.*;

/**
 * Factory and utility methods for creating observable collections.
 *
 * <p>{@code JuxCollections} provides static factory methods to create instances
 * of {@link ObservableList}, {@link ObservableMap}, and {@link ObservableSet}.
 * It also provides methods to wrap existing standard collections as observable
 * and to create unmodifiable observable views.</p>
 *
 * <p>This class cannot be instantiated.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class JuxCollections {

    /**
     * Private constructor to prevent instantiation.
     */
    private JuxCollections() {
        // utility class — no instances
    }

    /**
     * Creates an empty {@link ObservableList} backed by an {@link ArrayList}.
     *
     * <p>Example:</p>
     * <pre>{@code
     * ObservableList<String> names = JuxCollections.observableArrayList();
     * names.addListener((ListChangeListener<String>) change -> {
     *     while (change.next()) {
     *         System.out.println("Names changed: " + change.getAddedSubList());
     *     }
     * });
     * names.add("Alice");
     * names.add("Bob");
     * }</pre>
     *
     * @param <E> the element type
     * @return a new empty observable list
     */
    public static <E> ObservableList<E> observableArrayList() {
        return new ObservableArrayList<>();
    }

    /**
     * Creates an {@link ObservableList} backed by an {@link ArrayList},
     * pre-populated with the specified elements.
     *
     * <p>Example:</p>
     * <pre>{@code
     * ObservableList<String> colors = JuxCollections.observableArrayList("red", "green", "blue");
     * System.out.println(colors); // [red, green, blue]
     * }</pre>
     *
     * @param <E>      the element type
     * @param elements the initial elements
     * @return a new observable list containing the specified elements
     * @throws NullPointerException if {@code elements} is {@code null}
     */
    @SafeVarargs
    @SuppressWarnings("varargs")
    public static <E> ObservableList<E> observableArrayList(E... elements) {
        ObservableArrayList<E> list = new ObservableArrayList<>();
        Collections.addAll(list, elements);
        return list;
    }

    /**
     * Creates an {@link ObservableList} that wraps the given backing list.
     *
     * <p>All mutations performed through the returned observable list are
     * delegated to the backing list, and listeners are notified accordingly.
     * Direct modifications to the backing list will <em>not</em> trigger
     * notifications.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * List<Integer> backing = new LinkedList<>(List.of(1, 2, 3));
     * ObservableList<Integer> observable = JuxCollections.observableList(backing);
     * observable.addListener((ListChangeListener<Integer>) change -> {
     *     while (change.next()) {
     *         System.out.println("Changed from index " + change.getFrom());
     *     }
     * });
     * observable.add(4); // listeners are notified
     * }</pre>
     *
     * @param <E>  the element type
     * @param list the backing list to wrap
     * @return an observable list backed by the given list
     * @throws NullPointerException if {@code list} is {@code null}
     */
    public static <E> ObservableList<E> observableList(List<E> list) {
        Objects.requireNonNull(list, "list must not be null");
        ObservableArrayList<E> observable = new ObservableArrayList<>();
        observable.addAll(list);
        return observable;
    }

    /**
     * Creates an unmodifiable view of the given {@link ObservableList}.
     *
     * <p>The returned list throws {@link UnsupportedOperationException} for all
     * mutating operations. It forwards invalidation and change listeners to the
     * underlying list, so observers of the unmodifiable view are notified when
     * the source list changes.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * ObservableList<String> source = JuxCollections.observableArrayList("a", "b");
     * ObservableList<String> readOnly = JuxCollections.unmodifiableObservableList(source);
     * readOnly.addListener((ListChangeListener<String>) change -> {
     *     System.out.println("Source changed!");
     * });
     * source.add("c"); // prints "Source changed!"
     * readOnly.add("d"); // throws UnsupportedOperationException
     * }</pre>
     *
     * @param <E>  the element type
     * @param list the source observable list
     * @return an unmodifiable observable view of the given list
     * @throws NullPointerException if {@code list} is {@code null}
     */
    public static <E> ObservableList<E> unmodifiableObservableList(ObservableList<E> list) {
        Objects.requireNonNull(list, "list must not be null");
        return new UnmodifiableObservableList<>(list);
    }

    /**
     * Creates an empty {@link ObservableMap} backed by a {@link HashMap}.
     *
     * <p>Example:</p>
     * <pre>{@code
     * ObservableMap<String, Integer> scores = JuxCollections.observableHashMap();
     * scores.addListener((MapChangeListener<String, Integer>) change -> {
     *     System.out.println(change.getKey() + " -> " + change.getValueAdded());
     * });
     * scores.put("Alice", 95);
     * }</pre>
     *
     * @param <K> the key type
     * @param <V> the value type
     * @return a new empty observable map
     */
    public static <K, V> ObservableMap<K, V> observableHashMap() {
        return new ObservableHashMap<>();
    }

    /**
     * Creates an {@link ObservableMap} that wraps the given backing map.
     *
     * <p>The contents of the backing map are copied into a new
     * {@link ObservableHashMap}. Direct modifications to the original backing
     * map after this call will <em>not</em> trigger notifications.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * Map<String, String> config = Map.of("host", "localhost", "port", "8080");
     * ObservableMap<String, String> observable = JuxCollections.observableMap(config);
     * observable.addListener((MapChangeListener<String, String>) change -> {
     *     System.out.println("Config changed: " + change.getKey());
     * });
     * observable.put("host", "0.0.0.0"); // listeners notified
     * }</pre>
     *
     * @param <K> the key type
     * @param <V> the value type
     * @param map the backing map whose entries are copied
     * @return an observable map containing the entries of the given map
     * @throws NullPointerException if {@code map} is {@code null}
     */
    public static <K, V> ObservableMap<K, V> observableMap(Map<K, V> map) {
        Objects.requireNonNull(map, "map must not be null");
        ObservableHashMap<K, V> observable = new ObservableHashMap<>();
        observable.putAll(map);
        return observable;
    }

    /**
     * Creates an empty {@link ObservableSet} backed by a {@link HashSet}.
     *
     * <p>Example:</p>
     * <pre>{@code
     * ObservableSet<String> tags = JuxCollections.observableHashSet();
     * tags.addListener((SetChangeListener<String>) change -> {
     *     if (change.wasAdded()) {
     *         System.out.println("New tag: " + change.getElementAdded());
     *     }
     * });
     * tags.add("urgent");
     * }</pre>
     *
     * @param <E> the element type
     * @return a new empty observable set
     */
    public static <E> ObservableSet<E> observableHashSet() {
        return new ObservableHashSet<>();
    }

    /**
     * Creates an {@link ObservableSet} that wraps the given backing set.
     *
     * <p>The contents of the backing set are copied into a new
     * {@link ObservableHashSet}. Direct modifications to the original backing
     * set after this call will <em>not</em> trigger notifications.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * Set<Integer> ids = Set.of(1, 2, 3);
     * ObservableSet<Integer> observable = JuxCollections.observableSet(ids);
     * observable.addListener((SetChangeListener<Integer>) change -> {
     *     System.out.println("IDs changed");
     * });
     * observable.add(4); // listeners notified
     * }</pre>
     *
     * @param <E> the element type
     * @param set the backing set whose elements are copied
     * @return an observable set containing the elements of the given set
     * @throws NullPointerException if {@code set} is {@code null}
     */
    public static <E> ObservableSet<E> observableSet(Set<E> set) {
        Objects.requireNonNull(set, "set must not be null");
        ObservableHashSet<E> observable = new ObservableHashSet<>();
        observable.addAll(set);
        return observable;
    }

    // -------------------------------------------------------------------------
    // Unmodifiable observable list implementation (package-private inner class)
    // -------------------------------------------------------------------------

    /**
     * An unmodifiable view of an {@link ObservableList} that delegates all
     * read operations and listener registrations to the source list while
     * blocking all mutating operations.
     *
     * @param <E> the element type
     */
    private static final class UnmodifiableObservableList<E>
            extends AbstractList<E> implements ObservableList<E> {

        /**
         * The source observable list that this view delegates to.
         */
        private final ObservableList<E> source;

        /**
         * Constructs an unmodifiable view over the given source list.
         *
         * @param source the source list to wrap
         */
        UnmodifiableObservableList(ObservableList<E> source) {
            this.source = source;
        }

        // -- Read operations delegated to source --

        /** {@inheritDoc} */
        @Override
        public E get(int index) {
            return source.get(index);
        }

        /** {@inheritDoc} */
        @Override
        public int size() {
            return source.size();
        }

        // -- Listener registration delegated to source --

        /** {@inheritDoc} */
        @Override
        public void addListener(InvalidationListener listener) {
            source.addListener(listener);
        }

        /** {@inheritDoc} */
        @Override
        public void removeListener(InvalidationListener listener) {
            source.removeListener(listener);
        }

        /** {@inheritDoc} */
        @Override
        public void addListener(ListChangeListener<? super E> listener) {
            source.addListener(listener);
        }

        /** {@inheritDoc} */
        @Override
        public void removeListener(ListChangeListener<? super E> listener) {
            source.removeListener(listener);
        }

        // -- Mutating operations throw UnsupportedOperationException --

        /**
         * Always throws {@link UnsupportedOperationException}.
         *
         * @throws UnsupportedOperationException always
         */
        @Override
        @SuppressWarnings("unchecked")
        public boolean setAll(E... elements) {
            throw new UnsupportedOperationException("List is unmodifiable");
        }

        /**
         * Always throws {@link UnsupportedOperationException}.
         *
         * @throws UnsupportedOperationException always
         */
        @Override
        public boolean setAll(Collection<? extends E> col) {
            throw new UnsupportedOperationException("List is unmodifiable");
        }
    }
}
