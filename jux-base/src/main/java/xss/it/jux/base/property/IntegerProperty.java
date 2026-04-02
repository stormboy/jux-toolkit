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
 * Abstract base class for all integer-typed properties in the Jux property system.
 *
 * <p>{@code IntegerProperty} provides the foundation that all concrete integer
 * property implementations build upon. It implements the {@link Property} interface
 * for {@link Number}, leaving the storage, binding, and listener management to
 * subclasses such as {@link SimpleIntegerProperty}.</p>
 *
 * <p>Like JavaFX, integer properties use {@code Property<Number>} as their generic
 * type so they can interoperate with other numeric property types.</p>
 *
 * <p>This class supplies a standard {@link #toString()} format that includes the
 * bean, name, and current value — useful for debugging and logging.</p>
 *
 * <h3>Subclassing</h3>
 *
 * <p>Concrete subclasses must implement the primitive accessors {@link #get()}
 * and {@link #set(int)}, as well as every method declared by {@link Property},
 * {@link ReadOnlyProperty}, {@link ObservableValue}, {@link Observable}, and
 * {@link WritableValue}. The simplest concrete implementation is
 * {@link SimpleIntegerProperty}.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class IntegerProperty implements Property<Number> {

    /**
     * Creates a new {@code IntegerProperty}.
     */
    public IntegerProperty() {
    }

    /**
     * Returns the current value of this property as a primitive {@code int}.
     *
     * @return the current integer value
     */
    public abstract int get();

    /**
     * Sets the value of this property as a primitive {@code int}.
     *
     * @param value the new integer value
     * @throws IllegalStateException if this property is currently bound
     */
    public abstract void set(int value);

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
     * Sets the value of this property from a {@link Number}.
     *
     * <p>The given number is converted to {@code int} via
     * {@link Number#intValue()} before being stored.</p>
     *
     * @param value the new value as a {@link Number}, must not be {@code null}
     * @throws NullPointerException  if {@code value} is {@code null}
     * @throws IllegalStateException if this property is currently bound
     */
    @Override
    public void setValue(Number value) {
        set(value.intValue());
    }

    /**
     * Returns a string representation of this property in the format:
     * <pre>
     * IntegerProperty [bean: <i>bean</i>, name: <i>name</i>, value: <i>value</i>]
     * </pre>
     *
     * <p>If the bean is {@code null}, it is printed as {@code null}. Likewise
     * for name. This format is intended for debugging and should not be parsed
     * programmatically.</p>
     *
     * @return a human-readable representation of this property
     */
    @Override
    public String toString() {
        return "IntegerProperty [bean: " + getBean()
                + ", name: " + getName()
                + ", value: " + get() + "]";
    }
}
