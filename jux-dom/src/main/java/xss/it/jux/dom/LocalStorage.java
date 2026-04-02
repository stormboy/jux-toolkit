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

package xss.it.jux.dom;

/**
 * Proxy interface for the browser's {@code window.localStorage} API,
 * providing persistent key-value storage scoped to the document's origin.
 *
 * <p>All keys and values are strings. Changes are immediately persisted
 * by the browser and survive page reloads and browser restarts.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface LocalStorage {

    /**
     * Returns the value associated with the given key, or {@code null}
     * if the key does not exist.
     *
     * @param key the storage key; must not be {@code null}
     * @return the stored value, or {@code null}
     */
    String getItem(String key);

    /**
     * Stores a value under the given key. If the key already exists, its
     * previous value is overwritten.
     *
     * @param key   the storage key; must not be {@code null}
     * @param value the value to store; must not be {@code null}
     */
    void setItem(String key, String value);

    /**
     * Removes the value associated with the given key. If the key does not
     * exist, this method has no effect.
     *
     * @param key the storage key to remove; must not be {@code null}
     */
    void removeItem(String key);

    /**
     * Removes all key-value pairs from local storage for the current origin.
     */
    void clear();

    /**
     * Returns the number of key-value pairs currently stored.
     *
     * @return the number of stored items
     */
    int length();

    /**
     * Returns the key at the given index in the storage, or {@code null}
     * if the index is out of range. The order of keys is
     * implementation-defined.
     *
     * @param index the zero-based index
     * @return the key at the given index, or {@code null}
     */
    String key(int index);
}
