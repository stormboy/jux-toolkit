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
 * Abstract base class for all float-typed properties in the Jux property system.
 *
 * <p>{@code FloatProperty} provides the foundation that all concrete float
 * property implementations build upon. It implements the {@link Property}
 * interface for {@link Number}, while exposing primitive {@code float}
 * accessors ({@link #get()} and {@link #set(float)}) to avoid unnecessary
 * boxing.</p>
 *
 * <p>This class supplies a standard {@link #toString()} format that includes the
 * bean, name, and current value — useful for debugging and logging.</p>
 *
 * <h3>Subclassing</h3>
 *
 * <p>Concrete subclasses must implement every method declared by
 * {@link Property}, {@link ReadOnlyProperty}, {@link ObservableValue},
 * {@link Observable}, and {@link WritableValue}. The simplest concrete
 * implementation is {@link SimpleFloatProperty}.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class FloatProperty implements Property<Number> {

    /**
     * Creates a new {@code FloatProperty}.
     */
    public FloatProperty() {
    }

    /**
     * Returns the current value of this property as a primitive {@code float}.
     *
     * @return the current float value
     */
    public abstract float get();

    /**
     * Sets the value of this property as a primitive {@code float}.
     *
     * @param value the new float value
     * @throws IllegalStateException if this property is currently bound
     */
    public abstract void set(float value);

    /**
     * Returns the current value of this property as a boxed {@link Float}.
     *
     * <p>This method delegates to {@link #get()} and boxes the result.</p>
     *
     * @return the current value as a {@code Float}
     */
    @Override
    public Float getValue() {
        return get();
    }

    /**
     * Sets the value of this property from a {@link Number}.
     *
     * <p>The given number is converted to a {@code float} via
     * {@link Number#floatValue()} before being stored.</p>
     *
     * @param value the new value as a {@link Number}, must not be {@code null}
     * @throws NullPointerException  if {@code value} is {@code null}
     * @throws IllegalStateException if this property is currently bound
     */
    @Override
    public void setValue(Number value) {
        set(value.floatValue());
    }

    /**
     * Returns a string representation of this property in the format:
     * <pre>
     * FloatProperty [bean: <i>bean</i>, name: <i>name</i>, value: <i>value</i>]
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
        return "FloatProperty [bean: " + getBean()
                + ", name: " + getName()
                + ", value: " + get() + "]";
    }
}
