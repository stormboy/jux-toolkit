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

import xss.it.jux.base.property.Observable;

import java.util.Collection;
import java.util.List;

/**
 * A {@link List} that notifies listeners when its contents change.
 *
 * <p>In addition to the standard {@link java.util.List} operations, an
 * {@code ObservableList} supports registration of {@link ListChangeListener}s
 * that receive detailed change descriptions (additions, removals, replacements)
 * and {@link xss.it.jux.base.property.InvalidationListener}s inherited from
 * {@link Observable}.</p>
 *
 * <p>Example usage:</p>
 * <pre>{@code
 * ObservableList<String> names = JuxCollections.observableArrayList();
 * names.addListener((ListChangeListener<String>) change -> {
 *     while (change.next()) {
 *         System.out.println("Changed: " + change.getAddedSubList());
 *     }
 * });
 * names.add("Alice");
 * }</pre>
 *
 * @param <E> the element type
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface ObservableList<E> extends List<E>, Observable {

    /**
     * Adds a {@link ListChangeListener} that will be notified whenever
     * elements are added, removed, or replaced in this list.
     *
     * <p>If the same listener instance is added more than once, it will be
     * notified multiple times per change.</p>
     *
     * @param listener the listener to register, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @SuppressWarnings("overloads")
    void addListener(ListChangeListener<? super E> listener);

    /**
     * Removes a previously registered {@link ListChangeListener}.
     *
     * <p>If the listener was registered more than once, only one registration
     * is removed. If the listener was never registered, this method is a no-op.</p>
     *
     * @param listener the listener to remove, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @SuppressWarnings("overloads")
    void removeListener(ListChangeListener<? super E> listener);

    /**
     * Clears this list and adds all of the specified elements.
     *
     * <p>This is equivalent to calling {@link #clear()} followed by
     * {@link #addAll(Collection)}, but fires a single change notification
     * rather than two separate ones.</p>
     *
     * @param elements the elements to set as the new content
     * @return {@code true} if the list changed as a result of this call
     * @throws NullPointerException if {@code elements} is {@code null}
     */
    @SuppressWarnings("unchecked")
    boolean setAll(E... elements);

    /**
     * Clears this list and adds all elements from the specified collection.
     *
     * <p>This is equivalent to calling {@link #clear()} followed by
     * {@link #addAll(Collection)}, but fires a single change notification
     * rather than two separate ones.</p>
     *
     * @param col the collection whose elements become the new content
     * @return {@code true} if the list changed as a result of this call
     * @throws NullPointerException if {@code col} is {@code null}
     */
    boolean setAll(Collection<? extends E> col);
}
