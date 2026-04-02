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

package xss.it.jux.base.property;

/**
 * A writable value holder that can be read and written.
 *
 * <p>This is the write counterpart to {@link ObservableValue}. The
 * {@link Property} interface combines both to provide a fully observable,
 * read-write value.</p>
 *
 * @param <T> the type of the wrapped value
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface WritableValue<T> {

    /**
     * Returns the current value.
     *
     * @return the current value, may be {@code null} for object-typed values
     */
    T getValue();

    /**
     * Sets a new value. If the value differs from the current value,
     * all registered listeners on the corresponding {@link ObservableValue}
     * will be notified.
     *
     * @param value the new value, may be {@code null} for object-typed values
     */
    void setValue(T value);
}
