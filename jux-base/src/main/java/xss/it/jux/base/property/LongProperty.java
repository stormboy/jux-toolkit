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
 * Abstract base class for all long-typed properties in the Jux property system.
 *
 * <p>{@code LongProperty} provides the foundation that all concrete long
 * property implementations build upon. It implements the {@link Property} interface
 * for {@link Number}, leaving the storage, binding, and listener management to
 * subclasses such as {@link SimpleLongProperty}.</p>
 *
 * <p>Like JavaFX, long properties use {@code Property<Number>} as their generic
 * type so they can interoperate with other numeric property types.</p>
 *
 * <p>This class supplies a standard {@link #toString()} format that includes the
 * bean, name, and current value — useful for debugging and logging.</p>
 *
 * <h3>Subclassing</h3>
 *
 * <p>Concrete subclasses must implement the primitive accessors {@link #get()}
 * and {@link #set(long)}, as well as every method declared by {@link Property},
 * {@link ReadOnlyProperty}, {@link ObservableValue}, {@link Observable}, and
 * {@link WritableValue}. The simplest concrete implementation is
 * {@link SimpleLongProperty}.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class LongProperty implements Property<Number> {

    /**
     * Creates a new {@code LongProperty}.
     */
    public LongProperty() {
    }

    /**
     * Returns the current value of this property as a primitive {@code long}.
     *
     * @return the current long value
     */
    public abstract long get();

    /**
     * Sets the value of this property as a primitive {@code long}.
     *
     * @param value the new long value
     * @throws IllegalStateException if this property is currently bound
     */
    public abstract void set(long value);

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
     * <p>The given number is converted to {@code long} via
     * {@link Number#longValue()} before being stored.</p>
     *
     * @param value the new value as a {@link Number}, must not be {@code null}
     * @throws NullPointerException  if {@code value} is {@code null}
     * @throws IllegalStateException if this property is currently bound
     */
    @Override
    public void setValue(Number value) {
        set(value.longValue());
    }

    /**
     * Returns a string representation of this property in the format:
     * <pre>
     * LongProperty [bean: <i>bean</i>, name: <i>name</i>, value: <i>value</i>]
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
        return "LongProperty [bean: " + getBean()
                + ", name: " + getName()
                + ", value: " + get() + "]";
    }
}
