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

import java.util.Set;

/**
 * A {@link Set} that notifies listeners when its elements change.
 *
 * <p>In addition to the standard {@link java.util.Set} operations, an
 * {@code ObservableSet} supports registration of {@link SetChangeListener}s
 * that receive per-element change descriptions and
 * {@link xss.it.jux.base.property.InvalidationListener}s inherited from
 * {@link Observable}.</p>
 *
 * <p>Example usage:</p>
 * <pre>{@code
 * ObservableSet<String> tags = JuxCollections.observableHashSet();
 * tags.addListener((SetChangeListener<String>) change -> {
 *     if (change.wasAdded()) {
 *         System.out.println("Tag added: " + change.getElementAdded());
 *     }
 * });
 * tags.add("important");
 * }</pre>
 *
 * @param <E> the element type
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface ObservableSet<E> extends Set<E>, Observable {

    /**
     * Adds a {@link SetChangeListener} that will be notified whenever
     * elements are added or removed from this set.
     *
     * <p>If the same listener instance is added more than once, it will be
     * notified multiple times per change.</p>
     *
     * @param listener the listener to register, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @SuppressWarnings("overloads")
    void addListener(SetChangeListener<? super E> listener);

    /**
     * Removes a previously registered {@link SetChangeListener}.
     *
     * <p>If the listener was registered more than once, only one registration
     * is removed. If the listener was never registered, this method is a no-op.</p>
     *
     * @param listener the listener to remove, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @SuppressWarnings("overloads")
    void removeListener(SetChangeListener<? super E> listener);
}
