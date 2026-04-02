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
 * Abstract base class for all boolean-typed properties in the Jux property system.
 *
 * <p>{@code BooleanProperty} provides the foundation that all concrete boolean property
 * implementations build upon. It implements the {@link Property} interface for
 * {@link Boolean}, leaving the storage, binding, and listener management to
 * subclasses such as {@link SimpleBooleanProperty}.</p>
 *
 * <p>This class supplies a standard {@link #toString()} format that includes the
 * bean, name, and current value — useful for debugging and logging.</p>
 *
 * <h3>Subclassing</h3>
 *
 * <p>Concrete subclasses must implement every method declared by
 * {@link Property}, {@link ReadOnlyProperty}, {@link ObservableValue},
 * {@link Observable}, and {@link WritableValue}. The simplest concrete
 * implementation is {@link SimpleBooleanProperty}.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class BooleanProperty implements Property<Boolean> {

    /**
     * Creates a new {@code BooleanProperty}.
     */
    public BooleanProperty() {
    }

    /**
     * Returns a string representation of this property in the format:
     * <pre>
     * BooleanProperty [bean: <i>bean</i>, name: <i>name</i>, value: <i>value</i>]
     * </pre>
     *
     * <p>If the bean is {@code null}, it is printed as {@code null}. Likewise
     * for name. This format is intended for debugging and should not
     * be parsed programmatically.</p>
     *
     * @return a human-readable representation of this property
     */
    @Override
    public String toString() {
        return "BooleanProperty [bean: " + getBean()
                + ", name: " + getName()
                + ", value: " + getValue() + "]";
    }
}
