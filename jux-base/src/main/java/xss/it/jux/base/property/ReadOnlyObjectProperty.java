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
 * An abstract base class for read-only properties wrapping an object of type {@code T}.
 *
 * <p>This class implements {@link ReadOnlyProperty} and provides a standard
 * {@link #toString()} representation for debugging. Concrete behavior such as
 * value storage, listener management, and change notification is provided by
 * subclasses (typically the inner class of {@link ReadOnlyObjectWrapper}).</p>
 *
 * <p>Instances of this class are usually obtained via
 * {@link ReadOnlyObjectWrapper#getReadOnlyProperty()}, which returns a view
 * that exposes only the read-only portion of the wrapper's API.</p>
 *
 * @param <T> the type of the wrapped value
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class ReadOnlyObjectProperty<T> implements ReadOnlyProperty<T> {

    /**
     * Creates a new {@code ReadOnlyObjectProperty}.
     */
    public ReadOnlyObjectProperty() {
    }

    /**
     * Returns a string representation of this read-only property.
     *
     * <p>The format is:
     * {@code ReadOnlyObjectProperty [bean: <bean>, name: <name>, value: <value>]}</p>
     *
     * @return a string describing this property's bean, name, and current value
     */
    @Override
    public String toString() {
        return "ReadOnlyObjectProperty [bean: " + getBean()
                + ", name: " + getName()
                + ", value: " + getValue() + "]";
    }
}
