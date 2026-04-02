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

import java.util.Arrays;
import java.util.Objects;


/**
 * An abstract binding that computes a {@code double} value and exposes it as
 * a {@link Number}.
 *
 * <p>{@code DoubleBinding} implements {@link Binding}{@code <Number>} and
 * provides the same lazy evaluation and dependency tracking pattern as
 * {@link ObjectBinding}, but the internal computation uses the primitive
 * {@code double} type to avoid unnecessary boxing during computation.</p>
 *
 * <p>The {@link #get()} method returns the primitive {@code double} value,
 * while {@link #getValue()} returns the boxed {@link Double}.</p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * DoubleBinding area = new DoubleBinding() {
 *     { bind(width, height); }
 *
 *     @Override
 *     protected double computeValue() {
 *         return width.getValue().doubleValue() * height.getValue().doubleValue();
 *     }
 * };
 *
 * double result = area.get();
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class DoubleBinding implements Binding<Number> {

    /**
     * The cached computed value.
     */
    private double value;

    /**
     * Indicates whether the cached {@link #value} is up to date.
     */
    private boolean valid = false;

    /**
     * The dependency observables that this binding listens to.
     */
    private Observable[] dependencies;

    /**
     * A single listener instance registered on every dependency.
     */
    private InvalidationListener dependencyListener;

    /**
     * The registered invalidation listeners for this binding.
     */
    private InvalidationListener[] invalidationListeners;

    /**
     * The number of active invalidation listeners.
     */
    private int invalidationSize;

    /**
     * The registered change listeners for this binding.
     */
    @SuppressWarnings("rawtypes")
    private ChangeListener[] changeListeners;

    /**
     * The number of active change listeners.
     */
    private int changeSize;

    /**
     * Creates a new {@code DoubleBinding} with no dependencies. Subclasses
     * should call {@link #bind(Observable...)} in an instance initializer or
     * constructor to register dependencies.
     */
    protected DoubleBinding() {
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
     * Computes and returns the current value of this binding as a primitive
     * {@code double}.
     *
     * <p>This method is called lazily by {@link #getValue()} and {@link #get()}
     * when the binding is invalid.</p>
     *
     * @return the computed double value
     */
    protected abstract double computeValue();

    // -----------------------------------------------------------------------
    //  Binding interface
    // -----------------------------------------------------------------------

    /**
     * Returns the current computed value as a primitive {@code double}.
     *
     * <p>If the binding is invalid, {@link #computeValue()} is called first
     * and the result is cached.</p>
     *
     * @return the primitive double value
     */
    public double get() {
        if (!valid) {
            value = computeValue();
            valid = true;
        }
        return value;
    }

    /**
     * Returns the current computed value as a boxed {@link Double}.
     *
     * @return the boxed double value
     */
    @Override
    public Number getValue() {
        return get();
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
     * registered listeners are notified.</p>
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
     * <p>Removes all dependency listeners and clears the dependency array.</p>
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
    public void addListener(ChangeListener<? super Number> listener) {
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
    public void removeListener(ChangeListener<? super Number> listener) {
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
     */
    @SuppressWarnings("unchecked")
    private void fireListeners() {
        for (int i = 0; i < invalidationSize; i++) {
            try {
                invalidationListeners[i].invalidated(this);
            } catch (Exception _) {
            }
        }

        if (changeSize > 0) {
            double oldValue = value;
            double newValue = get();
            if (Double.compare(oldValue, newValue) != 0) {
                for (int i = 0; i < changeSize; i++) {
                    try {
                        ((ChangeListener<? super Number>) changeListeners[i])
                                .changed(this, oldValue, newValue);
                    } catch (Exception _) {
                    }
                }
            }
        }
    }

    /**
     * Returns a string representation of this binding including its current
     * value or validity state.
     *
     * @return a descriptive string for debugging purposes
     */
    @Override
    public String toString() {
        return valid
                ? "DoubleBinding [value: " + value + "]"
                : "DoubleBinding [invalid]";
    }
}
