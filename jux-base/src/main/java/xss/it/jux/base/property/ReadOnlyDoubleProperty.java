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
 * An abstract base class for read-only properties wrapping a {@code double} value.
 *
 * <p>This class implements {@link ReadOnlyProperty} for {@link Number} and provides
 * a primitive {@link #get()} accessor as well as a standard {@link #toString()}
 * representation for debugging. Concrete behavior such as value storage, listener
 * management, and change notification is provided by subclasses (typically the
 * inner class of {@link ReadOnlyDoubleWrapper}).</p>
 *
 * <p>Instances of this class are usually obtained via
 * {@link ReadOnlyDoubleWrapper#getReadOnlyProperty()}, which returns a view
 * that exposes only the read-only portion of the wrapper's API.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class ReadOnlyDoubleProperty implements ReadOnlyProperty<Number> {

    /**
     * Creates a new {@code ReadOnlyDoubleProperty}.
     */
    public ReadOnlyDoubleProperty() {
    }

    /**
     * Returns the current value of this property as a primitive {@code double}.
     *
     * @return the current double value
     */
    public abstract double get();

    /**
     * Returns the current value of this property as a boxed {@link Double}.
     *
     * <p>This method delegates to {@link #get()} and boxes the result.</p>
     *
     * @return the current value as a {@code Double}
     */
    @Override
    public Double getValue() {
        return get();
    }

    /**
     * Returns a string representation of this read-only property.
     *
     * <p>The format is:
     * {@code ReadOnlyDoubleProperty [bean: <bean>, name: <name>, value: <value>]}</p>
     *
     * @return a string describing this property's bean, name, and current value
     */
    @Override
    public String toString() {
        return "ReadOnlyDoubleProperty [bean: " + getBean()
                + ", name: " + getName()
                + ", value: " + get() + "]";
    }
}
