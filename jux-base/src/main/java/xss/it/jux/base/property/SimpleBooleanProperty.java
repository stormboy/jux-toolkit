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

import java.util.Objects;

/**
 * A fully observable, read-write property that wraps a {@code boolean} value.
 *
 * <p>{@code SimpleBooleanProperty} is the standard concrete implementation of
 * {@link BooleanProperty}. It stores the value in a primitive {@code boolean} field,
 * supports both unidirectional and bidirectional binding, and fires change and
 * invalidation notifications through {@link ExpressionHelper}.</p>
 *
 * <h3>Binding behaviour</h3>
 *
 * <ul>
 *   <li><b>Unidirectional:</b> When bound via {@link #bind(ObservableValue)},
 *       this property mirrors the source value. Calling {@link #setValue(Boolean)}
 *       while bound throws {@link IllegalStateException}.</li>
 *   <li><b>Bidirectional:</b> When bound via {@link #bindBidirectional(Property)},
 *       changes to either property are reflected in both, using a
 *       {@link BidirectionalBinding} helper.</li>
 * </ul>
 *
 * <h3>Change detection</h3>
 *
 * <p>Listeners are only notified when the value actually changes. Setting the
 * same value again is a no-op with respect to listener notification.</p>
 *
 * <h3>Null handling</h3>
 *
 * <p>Although this property implements {@code Property<Boolean>}, internally the
 * value is stored as a primitive {@code boolean}. If {@code null} is passed to
 * {@link #setValue(Boolean)}, it is treated as {@code false}.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * SimpleBooleanProperty visible = new SimpleBooleanProperty(true);
 * visible.addListener((obs, oldVal, newVal) ->
 *     System.out.println(oldVal + " -> " + newVal));
 *
 * visible.setValue(false); // prints "true -> false"
 * visible.setValue(false); // no output — value unchanged
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class SimpleBooleanProperty extends BooleanProperty {

    /**
     * The current value of this property, stored as a primitive {@code boolean}.
     */
    private boolean value;

    /**
     * The optional bean (owner object) associated with this property.
     * Used for debugging and identification purposes.
     */
    private final Object bean;

    /**
     * The optional name of this property.
     * Used for debugging and identification purposes.
     */
    private final String name;

    /**
     * The expression helper that manages invalidation and change listeners.
     * May be {@code null} if no listeners have been registered.
     */
    private ExpressionHelper<Boolean> helper;

    /**
     * The observable value this property is unidirectionally bound to,
     * or {@code null} if not bound.
     */
    private ObservableValue<? extends Boolean> boundValue;

    /**
     * The listener attached to the bound observable that keeps this
     * property's value in sync with the source. {@code null} when not bound.
     */
    private ChangeListener<? super Boolean> boundValueListener;

    /**
     * Creates a new {@code SimpleBooleanProperty} with an initial value of
     * {@code false}, no bean, and no name.
     */
    public SimpleBooleanProperty() {
        this(null, "", false);
    }

    /**
     * Creates a new {@code SimpleBooleanProperty} with the specified initial value,
     * no bean, and no name.
     *
     * @param initialValue the initial value of this property
     */
    public SimpleBooleanProperty(boolean initialValue) {
        this(null, "", initialValue);
    }

    /**
     * Creates a new {@code SimpleBooleanProperty} with the specified bean, name,
     * and initial value.
     *
     * @param bean         the owner object of this property, may be {@code null}
     * @param name         the name of this property, may be {@code null} or empty
     * @param initialValue the initial value of this property
     */
    public SimpleBooleanProperty(Object bean, String name, boolean initialValue) {
        this.bean = bean;
        this.name = (name != null) ? name : "";
        this.value = initialValue;
    }

    /**
     * {@inheritDoc}
     *
     * @return the owner object of this property, or {@code null} if standalone
     */
    @Override
    public Object getBean() {
        return bean;
    }

    /**
     * {@inheritDoc}
     *
     * @return the name of this property, or an empty string if unnamed
     */
    @Override
    public String getName() {
        return name;
    }

    /**
     * Returns the current value of this property as a boxed {@link Boolean}.
     *
     * <p>If this property is bound, the returned value reflects the source
     * observable's current value.</p>
     *
     * @return the current value, never {@code null}
     */
    @Override
    public Boolean getValue() {
        return value;
    }

    /**
     * Sets the value of this property.
     *
     * <p>If the new value differs from the current value, all registered
     * invalidation and change listeners are notified. A {@code null} value
     * is treated as {@code false}.</p>
     *
     * @param newValue the new value, may be {@code null} (treated as {@code false})
     * @throws IllegalStateException if this property is currently bound
     *                               via {@link #bind(ObservableValue)}
     */
    @Override
    public void setValue(Boolean newValue) {
        if (isBound()) {
            throw new IllegalStateException(
                    "Cannot set the value of a bound property. " +
                    "Unbind it first by calling unbind()."
            );
        }
        setValueInternal(newValue != null ? newValue : false);
    }

    /**
     * Sets the value internally without checking the binding state.
     *
     * <p>This method is used both by {@link #setValue(Boolean)} (after the bound
     * check) and by the unidirectional binding listener to update the value
     * when the source changes.</p>
     *
     * @param newValue the new primitive boolean value to set
     */
    private void setValueInternal(boolean newValue) {
        boolean oldValue = this.value;
        if (oldValue != newValue) {
            this.value = newValue;
            fireValueChangedEvent();
        }
    }

    /**
     * Fires all registered invalidation and change listeners via the
     * {@link ExpressionHelper}.
     *
     * <p>This is a no-op if no listeners have been registered (i.e., the
     * helper is {@code null}).</p>
     */
    protected void fireValueChangedEvent() {
        ExpressionHelper.fireValueChangedEvent(helper);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Registers an invalidation listener with this property. The listener
     * is notified whenever the property value changes.</p>
     *
     * @param listener the invalidation listener to add, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @Override
    public void addListener(InvalidationListener listener) {
        helper = ExpressionHelper.addListener(helper, this, listener);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Removes a previously registered invalidation listener.</p>
     *
     * @param listener the invalidation listener to remove, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @Override
    public void removeListener(InvalidationListener listener) {
        helper = ExpressionHelper.removeListener(helper, listener);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Registers a change listener with this property. The listener is
     * notified with the old and new values whenever the property value changes.</p>
     *
     * @param listener the change listener to add, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @Override
    public void addListener(ChangeListener<? super Boolean> listener) {
        helper = ExpressionHelper.addListener(helper, this, listener);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Removes a previously registered change listener.</p>
     *
     * @param listener the change listener to remove, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    @Override
    public void removeListener(ChangeListener<? super Boolean> listener) {
        helper = ExpressionHelper.removeListener(helper, listener);
    }

    /**
     * Binds this property unidirectionally to the given observable value.
     *
     * <p>While bound, this property's value automatically mirrors the source.
     * Any attempt to call {@link #setValue(Boolean)} while bound throws
     * {@link IllegalStateException}.</p>
     *
     * <p>If this property is already bound, the previous binding is replaced
     * with the new one.</p>
     *
     * @param observable the source observable to bind to, must not be {@code null}
     * @throws NullPointerException if {@code observable} is {@code null}
     */
    @Override
    public void bind(ObservableValue<? extends Boolean> observable) {
        Objects.requireNonNull(observable, "Cannot bind to null observable.");

        if (this.boundValue != null) {
            unbind();
        }

        this.boundValue = observable;
        this.boundValueListener = (obs, oldVal, newVal) ->
                setValueInternal(newVal != null ? newVal : false);
        this.boundValue.addListener(boundValueListener);

        // Sync the initial value from the source
        Boolean initial = observable.getValue();
        setValueInternal(initial != null ? initial : false);
    }

    /**
     * Removes the current unidirectional binding, if any.
     *
     * <p>After unbinding, the property retains its current value and can be
     * set manually again. If not bound, this method is a no-op.</p>
     */
    @Override
    public void unbind() {
        if (boundValue != null) {
            boundValue.removeListener(boundValueListener);
            boundValue = null;
            boundValueListener = null;
        }
    }

    /**
     * Returns {@code true} if this property is currently unidirectionally
     * bound to another observable via {@link #bind(ObservableValue)}.
     *
     * @return {@code true} if bound, {@code false} otherwise
     */
    @Override
    public boolean isBound() {
        return boundValue != null;
    }

    /**
     * Creates a bidirectional binding between this property and the specified
     * other property.
     *
     * <p>Changes to either property are immediately reflected in the other.
     * The initial value of {@code other} is copied to this property upon
     * binding.</p>
     *
     * @param other the other property to bind with, must not be {@code null}
     * @throws NullPointerException     if {@code other} is {@code null}
     * @throws IllegalArgumentException if {@code other} is the same instance
     *                                  as {@code this}
     */
    @Override
    public void bindBidirectional(Property<Boolean> other) {
        BidirectionalBinding.bind(this, other);
    }

    /**
     * Removes a bidirectional binding between this property and the specified
     * other property.
     *
     * <p>If no bidirectional binding exists with the given property, this
     * method is a no-op.</p>
     *
     * @param other the other property to unbind from, must not be {@code null}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    @Override
    public void unbindBidirectional(Property<Boolean> other) {
        BidirectionalBinding.unbind(this, other);
    }
}
