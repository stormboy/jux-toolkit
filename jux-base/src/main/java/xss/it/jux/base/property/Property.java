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
 * A fully observable, read-write property that can be bound to other observables.
 *
 * <p>Extends both {@link ReadOnlyProperty} (observable + bean/name) and
 * {@link WritableValue} (settable). This is the primary interface for
 * JavaFX-style reactive properties in Jux.</p>
 *
 * <h3>Binding</h3>
 *
 * <p>A property can be <em>unidirectionally bound</em> to another observable via
 * {@link #bind(ObservableValue)}. While bound, the property mirrors the source
 * value, and calling {@link #setValue} throws {@link IllegalStateException}.</p>
 *
 * <p>Two properties can be <em>bidirectionally bound</em> via
 * {@link #bindBidirectional(Property)}, so changes to either one are reflected
 * in both.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * SimpleStringProperty first = new SimpleStringProperty("Hello");
 * SimpleStringProperty second = new SimpleStringProperty();
 *
 * // Unidirectional: second mirrors first
 * second.bind(first);
 * assert "Hello".equals(second.getValue());
 *
 * first.setValue("World");
 * assert "World".equals(second.getValue());
 *
 * second.unbind();
 *
 * // Bidirectional: changes in either reflect in both
 * first.bindBidirectional(second);
 * second.setValue("Jux");
 * assert "Jux".equals(first.getValue());
 * }</pre>
 *
 * @param <T> the type of the wrapped value
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface Property<T> extends ReadOnlyProperty<T>, WritableValue<T> {

    /**
     * Binds this property to the given observable value (unidirectional).
     *
     * <p>While bound, this property's value mirrors the source. Any call
     * to {@link #setValue} while bound throws {@link IllegalStateException}.</p>
     *
     * <p>If this property is already bound, the previous binding is replaced.</p>
     *
     * @param observable the source observable to bind to, must not be {@code null}
     * @throws NullPointerException if {@code observable} is {@code null}
     */
    void bind(ObservableValue<? extends T> observable);

    /**
     * Removes the current unidirectional binding, if any.
     *
     * <p>After unbinding, the property retains its current value and can
     * be set manually again. If not bound, this method is a no-op.</p>
     */
    void unbind();

    /**
     * Returns {@code true} if this property is currently bound to another
     * observable via {@link #bind(ObservableValue)}.
     *
     * @return {@code true} if bound, {@code false} otherwise
     */
    boolean isBound();

    /**
     * Creates a bidirectional binding between this property and another.
     *
     * <p>Changes to either property are immediately reflected in the other.
     * The initial value of {@code other} is copied to this property.</p>
     *
     * <p>A property cannot be both unidirectionally and bidirectionally
     * bound at the same time.</p>
     *
     * @param other the other property to bind with, must not be {@code null}
     * @throws NullPointerException if {@code other} is {@code null}
     * @throws IllegalArgumentException if {@code other} is the same instance as {@code this}
     */
    void bindBidirectional(Property<T> other);

    /**
     * Removes a bidirectional binding between this property and another.
     *
     * <p>If no bidirectional binding exists with the given property,
     * this method is a no-op.</p>
     *
     * @param other the other property to unbind from, must not be {@code null}
     * @throws NullPointerException if {@code other} is {@code null}
     */
    void unbindBidirectional(Property<T> other);
}
