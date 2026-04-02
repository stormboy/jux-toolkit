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
 * A writable float property that can expose a {@link ReadOnlyFloatProperty} view.
 *
 * <p>This class extends {@link SimpleFloatProperty} with the ability to provide a
 * read-only facade via {@link #getReadOnlyProperty()}. The owning class uses the
 * wrapper directly (which supports {@code set}, {@code bind}, etc.), while
 * external consumers receive only the read-only view.</p>
 *
 * <h3>Usage pattern</h3>
 * <pre>{@code
 * public class Gauge {
 *     private final ReadOnlyFloatWrapper temperature =
 *             new ReadOnlyFloatWrapper(this, "temperature", 0.0f);
 *
 *     public ReadOnlyFloatProperty temperatureProperty() {
 *         return temperature.getReadOnlyProperty();
 *     }
 *
 *     public float getTemperature() {
 *         return temperature.get();
 *     }
 *
 *     // Only internal code can set the temperature
 *     void setTemperature(float value) {
 *         temperature.set(value);
 *     }
 * }
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class ReadOnlyFloatWrapper extends SimpleFloatProperty {

    /**
     * The lazily-created read-only view of this wrapper.
     */
    private ReadOnlyPropertyImpl readOnlyProperty;

    /**
     * Creates a new {@code ReadOnlyFloatWrapper} with an initial value of
     * {@code 0.0f} and no bean or name.
     */
    public ReadOnlyFloatWrapper() {
        super();
    }

    /**
     * Creates a new {@code ReadOnlyFloatWrapper} with the given initial value
     * and no bean or name.
     *
     * @param initialValue the initial value of the property
     */
    public ReadOnlyFloatWrapper(float initialValue) {
        super(initialValue);
    }

    /**
     * Creates a new {@code ReadOnlyFloatWrapper} with the given bean, name,
     * and initial value.
     *
     * @param bean         the owner of this property, or {@code null}
     * @param name         the name of this property, or an empty string
     * @param initialValue the initial value of the property
     */
    public ReadOnlyFloatWrapper(Object bean, String name, float initialValue) {
        super(bean, name, initialValue);
    }

    /**
     * Returns a read-only view of this property.
     *
     * <p>The returned {@link ReadOnlyFloatProperty} delegates its
     * {@code get()}, {@code getValue()}, {@code addListener()},
     * {@code removeListener()}, {@code getBean()}, and {@code getName()}
     * methods to this wrapper, but does not expose {@code set()},
     * {@code setValue()}, {@code bind()}, {@code unbind()},
     * {@code bindBidirectional()}, or {@code unbindBidirectional()}.</p>
     *
     * <p>The same instance is returned on every call.</p>
     *
     * @return a read-only view of this property
     */
    public ReadOnlyFloatProperty getReadOnlyProperty() {
        if (readOnlyProperty == null) {
            readOnlyProperty = new ReadOnlyPropertyImpl();
        }
        return readOnlyProperty;
    }

    /**
     * {@inheritDoc}
     *
     * <p>This override also fires invalidation and change notifications on the
     * read-only view, if it has been created.</p>
     */
    @Override
    protected void fireValueChangedEvent() {
        super.fireValueChangedEvent();
        if (readOnlyProperty != null) {
            readOnlyProperty.fireValueChangedEvent();
        }
    }

    /**
     * A private, read-only projection of the enclosing {@link ReadOnlyFloatWrapper}.
     *
     * <p>All observable operations ({@code get}, {@code getValue},
     * {@code addListener}, {@code removeListener}, {@code getBean},
     * {@code getName}) are delegated to the wrapper. Mutating operations are
     * intentionally absent so that holders of this view cannot modify the
     * property.</p>
     */
    private class ReadOnlyPropertyImpl extends ReadOnlyFloatProperty {

        /**
         * The expression helper used to manage listeners registered directly
         * on this read-only view.
         */
        private ExpressionHelper<Number> helper;

        /**
         * Creates a new {@code ReadOnlyPropertyImpl} bound to the enclosing wrapper.
         */
        ReadOnlyPropertyImpl() {
        }

        /**
         * Returns the current value by delegating to the enclosing wrapper.
         *
         * @return the current float value of the wrapper
         */
        @Override
        public float get() {
            return ReadOnlyFloatWrapper.this.get();
        }

        /**
         * Adds an {@link InvalidationListener} to this read-only view.
         *
         * <p>The listener will be notified whenever the wrapper's value is
         * invalidated.</p>
         *
         * @param listener the listener to register, must not be {@code null}
         * @throws NullPointerException if {@code listener} is {@code null}
         */
        @Override
        public void addListener(InvalidationListener listener) {
            helper = ExpressionHelper.addListener(helper, this, listener);
        }

        /**
         * Removes a previously registered {@link InvalidationListener} from
         * this read-only view.
         *
         * @param listener the listener to remove, must not be {@code null}
         * @throws NullPointerException if {@code listener} is {@code null}
         */
        @Override
        public void removeListener(InvalidationListener listener) {
            helper = ExpressionHelper.removeListener(helper, listener);
        }

        /**
         * Adds a {@link ChangeListener} to this read-only view.
         *
         * <p>The listener will be notified with the old and new values whenever
         * the wrapper's value changes.</p>
         *
         * @param listener the listener to register, must not be {@code null}
         * @throws NullPointerException if {@code listener} is {@code null}
         */
        @Override
        public void addListener(ChangeListener<? super Number> listener) {
            helper = ExpressionHelper.addListener(helper, this, listener);
        }

        /**
         * Removes a previously registered {@link ChangeListener} from this
         * read-only view.
         *
         * @param listener the listener to remove, must not be {@code null}
         * @throws NullPointerException if {@code listener} is {@code null}
         */
        @Override
        public void removeListener(ChangeListener<? super Number> listener) {
            helper = ExpressionHelper.removeListener(helper, listener);
        }

        /**
         * Returns the bean of the enclosing wrapper.
         *
         * @return the bean object, or {@code null} if the wrapper has no bean
         */
        @Override
        public Object getBean() {
            return ReadOnlyFloatWrapper.this.getBean();
        }

        /**
         * Returns the name of the enclosing wrapper.
         *
         * @return the property name, or an empty string if unnamed
         */
        @Override
        public String getName() {
            return ReadOnlyFloatWrapper.this.getName();
        }

        /**
         * Fires invalidation and change notifications to all listeners
         * registered on this read-only view.
         */
        void fireValueChangedEvent() {
            ExpressionHelper.fireValueChangedEvent(helper);
        }
    }
}
