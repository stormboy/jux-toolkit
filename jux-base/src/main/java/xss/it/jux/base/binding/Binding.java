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

package xss.it.jux.base.binding;

import xss.it.jux.base.property.ObservableValue;

/**
 * A {@code Binding} is a computed {@link ObservableValue} whose value is derived
 * from one or more dependency observables.
 *
 * <p>Bindings support lazy evaluation: the value is only recomputed when it is
 * actually read (via {@link #getValue()}) after the binding has been invalidated.
 * Invalidation occurs automatically when any dependency changes, or it can be
 * triggered manually via {@link #invalidate()}.</p>
 *
 * <p>When a binding is no longer needed, call {@link #dispose()} to release all
 * dependency listeners and allow the binding to be garbage collected.</p>
 *
 * <p>Example usage with a concrete subclass:</p>
 * <pre>{@code
 * Binding<String> greeting = new ObjectBinding<>() {
 *     { bind(firstName, lastName); }
 *
 *     @Override
 *     protected String computeValue() {
 *         return "Hello, " + firstName.getValue() + " " + lastName.getValue();
 *     }
 * };
 * }</pre>
 *
 * @param <T> the type of the computed value
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface Binding<T> extends ObservableValue<T> {

    /**
     * Returns whether this binding's cached value is still valid.
     *
     * <p>A binding is valid when its cached value reflects the current state of
     * all dependencies. It becomes invalid when any dependency changes or when
     * {@link #invalidate()} is called explicitly.</p>
     *
     * @return {@code true} if the cached value is up to date, {@code false} if
     *         it needs to be recomputed on the next {@link #getValue()} call
     */
    boolean isValid();

    /**
     * Marks this binding as invalid, causing the value to be recomputed on the
     * next call to {@link #getValue()}.
     *
     * <p>Calling this method when the binding is already invalid is a no-op.</p>
     */
    void invalidate();

    /**
     * Releases all resources held by this binding, including dependency listeners.
     *
     * <p>After calling this method the binding will no longer track its
     * dependencies. The binding can still be read, but its value will not
     * update automatically when dependencies change.</p>
     */
    void dispose();
}
