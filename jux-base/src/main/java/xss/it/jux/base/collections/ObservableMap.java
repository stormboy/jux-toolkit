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

import java.util.Map;

/**
 * A {@link Map} that notifies listeners when its entries change.
 *
 * <p>In addition to the standard {@link java.util.Map} operations, an
 * {@code ObservableMap} supports registration of {@link MapChangeListener}s
 * that receive per-key change descriptions and
 * {@link xss.it.jux.base.property.InvalidationListener}s inherited from
 * {@link Observable}.</p>
 *
 * <p>Example usage:</p>
 * <pre>{@code
 * ObservableMap<String, Integer> scores = JuxCollections.observableHashMap();
 * scores.addListener((MapChangeListener<String, Integer>) change -> {
 *     System.out.println(change.getKey() + " changed");
 * });
 * scores.put("Alice", 100);
 * }</pre>
 *
 * @param <K> the key type
 * @param <V> the value type
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface ObservableMap<K, V> extends Map<K, V>, Observable {

    /**
     * Adds a {@link MapChangeListener} that will be notified whenever
     * entries are added, removed, or replaced in this map.
     *
     * <p>If the same listener instance is added more than once, it will be
     * notified multiple times per change.</p>
     *
     * @param listener the listener to register, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @SuppressWarnings("overloads")
    void addListener(MapChangeListener<? super K, ? super V> listener);

    /**
     * Removes a previously registered {@link MapChangeListener}.
     *
     * <p>If the listener was registered more than once, only one registration
     * is removed. If the listener was never registered, this method is a no-op.</p>
     *
     * @param listener the listener to remove, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @SuppressWarnings("overloads")
    void removeListener(MapChangeListener<? super K, ? super V> listener);
}
