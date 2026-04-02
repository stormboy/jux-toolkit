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
 * A property that can be observed but not directly written to by external code.
 *
 * <p>Read-only properties are typically exposed as the public face of an
 * internal writable property. The owning class holds the writable version
 * (e.g., {@code ReadOnlyStringWrapper}) and exposes only the read-only
 * view (e.g., {@code ReadOnlyStringProperty}) to consumers.</p>
 *
 * <p>Like {@link Property}, a read-only property has an optional {@link #getBean() bean}
 * and {@link #getName() name} for identification and debugging.</p>
 *
 * @param <T> the type of the wrapped value
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface ReadOnlyProperty<T> extends ObservableValue<T> {

    /**
     * Returns the owner object of this property, if any.
     *
     * <p>The bean is the object that "owns" this property — for example,
     * a {@code Window} object might own a {@code titleProperty}.</p>
     *
     * @return the owner object, or {@code null} if this is a standalone property
     */
    Object getBean();

    /**
     * Returns the name of this property.
     *
     * <p>The name is used for debugging and reflection — for example,
     * {@code "title"} for a window's title property.</p>
     *
     * @return the property name, or an empty string if unnamed
     */
    String getName();
}
