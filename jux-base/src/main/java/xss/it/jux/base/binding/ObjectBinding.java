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

import xss.it.jux.base.property.ChangeListener;
import xss.it.jux.base.property.InvalidationListener;
import xss.it.jux.base.property.Observable;
import xss.it.jux.base.property.ObservableValue;

import java.util.Arrays;
import java.util.Objects;

/**
 * An abstract base class for bindings that compute a value of type {@code T}.
 *
 * <p>{@code ObjectBinding} provides the full infrastructure for lazy evaluation,
 * dependency tracking, and listener notification. Subclasses need only implement
 * the {@link #computeValue()} method and call {@link #bind(Observable...)} to
 * register the dependency observables.</p>
 *
 * <h3>Lazy evaluation</h3>
 *
 * <p>The value is computed lazily: {@link #computeValue()} is called only when
 * {@link #getValue()} is invoked and the binding is currently invalid. After
 * computation the binding becomes valid and the cached value is returned on
 * subsequent calls until any dependency changes or {@link #invalidate()} is
 * called explicitly.</p>
 *
 * <h3>Dependency tracking</h3>
 *
 * <p>Call {@link #bind(Observable...)} (typically in an instance initializer
 * block) to register the observables that this binding depends on. When any
 * dependency fires an invalidation event, this binding automatically marks
 * itself as invalid and notifies its own listeners.</p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * ObjectBinding<String> fullName = new ObjectBinding<>() {
 *     { bind(firstName, lastName); }
 *
 *     @Override
 *     protected String computeValue() {
 *         return firstName.getValue() + " " + lastName.getValue();
 *     }
 * };
 * }</pre>
 *
 * @param <T> the type of the computed value
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class ObjectBinding<T> implements Binding<T> {

    /**
     * The cached computed value. Updated lazily when the binding is read after
     * being invalidated.
     */
    private T value;

    /**
     * Indicates whether the cached {@link #value} is up to date with respect
     * to all dependencies. When {@code false}, the next call to
     * {@link #getValue()} will trigger {@link #computeValue()}.
     */
    private boolean valid = false;

    /**
     * The dependency observables that this binding listens to. Set by
     * {@link #bind(Observable...)} and cleared by {@link #dispose()}.
     */
    private Observable[] dependencies;

    /**
     * A single listener instance that is registered on every dependency. When
     * any dependency fires, this listener calls {@link #invalidate()} on the
     * binding.
     */
    private InvalidationListener dependencyListener;

    /**
     * The registered invalidation listeners for this binding. Managed as a
     * simple resizable array to avoid external helper dependencies.
     */
    private InvalidationListener[] invalidationListeners;

    /**
     * The number of active invalidation listeners in
     * {@link #invalidationListeners}.
     */
    private int invalidationSize;

    /**
     * The registered change listeners for this binding. Managed as a simple
     * resizable array to avoid external helper dependencies.
     */
    @SuppressWarnings("rawtypes")
    private ChangeListener[] changeListeners;

    /**
     * The number of active change listeners in {@link #changeListeners}.
     */
    private int changeSize;

    /**
     * Creates a new {@code ObjectBinding} with no dependencies. Subclasses
     * should call {@link #bind(Observable...)} in an instance initializer or
     * constructor to register dependencies.
     */
    protected ObjectBinding() {
    }

    // -----------------------------------------------------------------------
    //  Dependency management
    // -----------------------------------------------------------------------

    /**
     * Registers the given observables as dependencies of this binding.
     *
     * <p>An {@link InvalidationListener} is added to each dependency so that
     * when any dependency changes, this binding is automatically invalidated.
     * Calling this method more than once replaces the previous set of
     * dependencies.</p>
     *
     * @param deps the dependency observables, must not be {@code null}
     * @throws NullPointerException if {@code deps} is {@code null}
     */
    protected void bind(Observable... deps) {
        Objects.requireNonNull(deps, "dependencies must not be null");
        unbindDependencies();
        dependencies = deps.clone();
        dependencyListener = observable -> invalidate();
        for (Observable dep : dependencies) {
            if (dep != null) {
                dep.addListener(dependencyListener);
            }
        }
    }

    /**
     * Removes the dependency listener from all currently registered
     * dependencies.
     */
    private void unbindDependencies() {
        if (dependencies != null && dependencyListener != null) {
            for (Observable dep : dependencies) {
                if (dep != null) {
                    dep.removeListener(dependencyListener);
                }
            }
        }
        dependencies = null;
        dependencyListener = null;
    }

    // -----------------------------------------------------------------------
    //  Abstract computation
    // -----------------------------------------------------------------------

    /**
     * Computes and returns the current value of this binding.
     *
     * <p>This method is called lazily by {@link #getValue()} when the binding
     * is invalid. Implementations should derive the result from the current
     * values of the dependency observables.</p>
     *
     * @return the computed value, may be {@code null}
     */
    protected abstract T computeValue();

    // -----------------------------------------------------------------------
    //  Binding interface
    // -----------------------------------------------------------------------

    /**
     * {@inheritDoc}
     *
     * <p>Returns the cached value if the binding is valid, otherwise calls
     * {@link #computeValue()}, caches the result, marks the binding as valid,
     * and returns the new value.</p>
     */
    @Override
    public T getValue() {
        if (!valid) {
            value = computeValue();
            valid = true;
        }
        return value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isValid() {
        return valid;
    }

    /**
     * {@inheritDoc}
     *
     * <p>If the binding is currently valid, it is marked as invalid and all
     * registered invalidation and change listeners are notified. If the
     * binding is already invalid, this method does nothing.</p>
     */
    @Override
    public void invalidate() {
        if (valid) {
            valid = false;
            fireListeners();
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>Removes all dependency listeners and clears the dependency array. The
     * binding can still be read after disposal, but it will no longer update
     * automatically when dependencies change.</p>
     */
    @Override
    public void dispose() {
        unbindDependencies();
    }

    // -----------------------------------------------------------------------
    //  Listener management
    // -----------------------------------------------------------------------

    /**
     * {@inheritDoc}
     *
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @Override
    public void addListener(InvalidationListener listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        if (invalidationListeners == null) {
            invalidationListeners = new InvalidationListener[2];
        } else if (invalidationSize == invalidationListeners.length) {
            invalidationListeners = Arrays.copyOf(
                    invalidationListeners, invalidationSize + (invalidationSize >> 1) + 1);
        }
        invalidationListeners[invalidationSize++] = listener;
    }

    /**
     * {@inheritDoc}
     *
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @Override
    public void removeListener(InvalidationListener listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        if (invalidationListeners == null) {
            return;
        }
        for (int i = 0; i < invalidationSize; i++) {
            if (invalidationListeners[i].equals(listener)) {
                int numMoved = invalidationSize - i - 1;
                if (numMoved > 0) {
                    System.arraycopy(invalidationListeners, i + 1,
                            invalidationListeners, i, numMoved);
                }
                invalidationListeners[--invalidationSize] = null;
                return;
            }
        }
    }

    /**
     * {@inheritDoc}
     *
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Override
    public void addListener(ChangeListener<? super T> listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        if (changeListeners == null) {
            changeListeners = new ChangeListener[2];
        } else if (changeSize == changeListeners.length) {
            changeListeners = Arrays.copyOf(
                    changeListeners, changeSize + (changeSize >> 1) + 1);
        }
        changeListeners[changeSize++] = listener;
    }

    /**
     * {@inheritDoc}
     *
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @Override
    public void removeListener(ChangeListener<? super T> listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        if (changeListeners == null) {
            return;
        }
        for (int i = 0; i < changeSize; i++) {
            if (changeListeners[i].equals(listener)) {
                int numMoved = changeSize - i - 1;
                if (numMoved > 0) {
                    System.arraycopy(changeListeners, i + 1,
                            changeListeners, i, numMoved);
                }
                changeListeners[--changeSize] = null;
                return;
            }
        }
    }

    /**
     * Fires all registered invalidation listeners and, if the value has
     * actually changed, all registered change listeners.
     *
     * <p>Each listener is invoked in its own try-catch block so that an
     * exception thrown by one listener does not prevent subsequent listeners
     * from being notified.</p>
     */
    @SuppressWarnings("unchecked")
    private void fireListeners() {
        // Fire invalidation listeners
        for (int i = 0; i < invalidationSize; i++) {
            try {
                invalidationListeners[i].invalidated(this);
            } catch (Exception _) {
            }
        }

        // Fire change listeners — need to compute new value to detect change
        if (changeSize > 0) {
            T oldValue = value;
            T newValue = getValue();
            if (!areEqual(oldValue, newValue)) {
                for (int i = 0; i < changeSize; i++) {
                    try {
                        ((ChangeListener<? super T>) changeListeners[i])
                                .changed(this, oldValue, newValue);
                    } catch (Exception _) {
                    }
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    //  Object overrides
    // -----------------------------------------------------------------------

    /**
     * Returns a string representation of this binding including its current
     * value and validity state.
     *
     * @return a descriptive string for debugging purposes
     */
    @Override
    public String toString() {
        return valid
                ? "ObjectBinding [value: " + getValue() + "]"
                : "ObjectBinding [invalid]";
    }

    /**
     * Null-safe equality check.
     *
     * @param a the first value, may be {@code null}
     * @param b the second value, may be {@code null}
     * @return {@code true} if both are {@code null} or {@code a.equals(b)}
     */
    private static boolean areEqual(Object a, Object b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return a.equals(b);
    }
}
