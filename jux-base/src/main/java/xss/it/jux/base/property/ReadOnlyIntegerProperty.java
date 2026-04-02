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
 * An abstract base class for read-only properties wrapping an {@code int} value.
 *
 * <p>This class implements {@link ReadOnlyProperty} for {@link Number} and provides
 * a standard {@link #toString()} representation for debugging. Concrete behavior
 * such as value storage, listener management, and change notification is provided
 * by subclasses (typically the inner class of {@link ReadOnlyIntegerWrapper}).</p>
 *
 * <p>Instances of this class are usually obtained via
 * {@link ReadOnlyIntegerWrapper#getReadOnlyProperty()}, which returns a view
 * that exposes only the read-only portion of the wrapper's API.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class ReadOnlyIntegerProperty implements ReadOnlyProperty<Number> {

    /**
     * Creates a new {@code ReadOnlyIntegerProperty}.
     */
    public ReadOnlyIntegerProperty() {
    }

    /**
     * Returns the current value of this property as a primitive {@code int}.
     *
     * @return the current integer value
     */
    public abstract int get();

    /**
     * Returns the current value of this property as a boxed {@link Number}.
     *
     * <p>This method delegates to {@link #get()} and boxes the result.</p>
     *
     * @return the current value as a {@link Number}, never {@code null}
     */
    @Override
    public Number getValue() {
        return get();
    }

    /**
     * Returns a string representation of this read-only property.
     *
     * <p>The format is:
     * {@code ReadOnlyIntegerProperty [bean: <bean>, name: <name>, value: <value>]}</p>
     *
     * @return a string describing this property's bean, name, and current value
     */
    @Override
    public String toString() {
        return "ReadOnlyIntegerProperty [bean: " + getBean()
                + ", name: " + getName()
                + ", value: " + get() + "]";
    }
}
