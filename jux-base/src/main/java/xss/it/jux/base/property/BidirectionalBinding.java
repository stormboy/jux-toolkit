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

import java.lang.ref.WeakReference;
import java.util.Objects;

/**
 * A private helper that manages bidirectional bindings between two
 * {@link Property} instances.
 *
 * <p>When two properties are bidirectionally bound, a change to either one
 * is automatically propagated to the other. This class implements
 * {@link ChangeListener} to listen for changes on both properties, using
 * {@link WeakReference}s so that properties can still be garbage collected
 * if no other strong references exist.</p>
 *
 * <p>An internal {@code updating} flag prevents infinite recursion when a
 * change on one property triggers a change on the other.</p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * Property<String> p1 = new SimpleObjectProperty<>("Hello");
 * Property<String> p2 = new SimpleObjectProperty<>("World");
 *
 * BidirectionalBinding.bind(p1, p2);
 * // p1 now has value "World" (synced from p2)
 *
 * p1.setValue("Jux");
 * // p2 now has value "Jux"
 *
 * BidirectionalBinding.unbind(p1, p2);
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class BidirectionalBinding implements ChangeListener<Object> {

    /**
     * A weak reference to the first property in the binding pair.
     */
    private final WeakReference<Property<Object>> propertyRef1;

    /**
     * A weak reference to the second property in the binding pair.
     */
    private final WeakReference<Property<Object>> propertyRef2;

    /**
     * A flag that prevents infinite recursion during bidirectional updates.
     * When {@code true}, the listener ignores incoming change notifications
     * to avoid a feedback loop.
     */
    private boolean updating;

    /**
     * Creates a new bidirectional binding between the two given properties.
     *
     * <p>This constructor is private; use the static {@link #bind(Property, Property)}
     * method to create and install a binding.</p>
     *
     * @param property1 the first property, must not be {@code null}
     * @param property2 the second property, must not be {@code null}
     */
    @SuppressWarnings("unchecked")
    private BidirectionalBinding(Property<?> property1, Property<?> property2) {
        this.propertyRef1 = new WeakReference<>((Property<Object>) property1);
        this.propertyRef2 = new WeakReference<>((Property<Object>) property2);
    }

    /**
     * Creates a bidirectional binding between the two specified properties.
     *
     * <p>After this call, the value of {@code property1} is set to the current
     * value of {@code property2}, and any future change to either property is
     * automatically propagated to the other.</p>
     *
     * <p>The binding listener is registered on both properties. To remove it,
     * call {@link #unbind(Property, Property)}.</p>
     *
     * @param <T>       the type of the property values
     * @param property1 the first property, must not be {@code null}
     * @param property2 the second property, must not be {@code null}
     * @throws NullPointerException     if either property is {@code null}
     * @throws IllegalArgumentException if both properties are the same instance
     */
    @SuppressWarnings("unchecked")
    public static <T> void bind(Property<T> property1, Property<T> property2) {
        Objects.requireNonNull(property1, "Property 1 must not be null.");
        Objects.requireNonNull(property2, "Property 2 must not be null.");
        if (property1 == property2) {
            throw new IllegalArgumentException(
                    "Cannot bidirectionally bind a property to itself."
            );
        }
        if (property1.isBound()) {
            throw new IllegalStateException(
                    "Cannot create bidirectional binding: property1 is already unidirectionally bound."
            );
        }
        if (property2.isBound()) {
            throw new IllegalStateException(
                    "Cannot create bidirectional binding: property2 is already unidirectionally bound."
            );
        }

        BidirectionalBinding binding = new BidirectionalBinding(property1, property2);

        // Sync property1 to property2's current value
        property1.setValue(property2.getValue());

        // Register the binding listener on both properties
        property1.addListener((ChangeListener<? super T>) (ChangeListener<?>) binding);
        property2.addListener((ChangeListener<? super T>) (ChangeListener<?>) binding);
    }

    /**
     * Removes a bidirectional binding between the two specified properties.
     *
     * <p>This method removes any {@link BidirectionalBinding} listener that
     * was previously registered on both properties via {@link #bind(Property, Property)}.
     * If no such binding exists, this method is a no-op.</p>
     *
     * @param <T>       the type of the property values
     * @param property1 the first property, must not be {@code null}
     * @param property2 the second property, must not be {@code null}
     * @throws NullPointerException if either property is {@code null}
     */
    @SuppressWarnings("unchecked")
    public static <T> void unbind(Property<T> property1, Property<T> property2) {
        Objects.requireNonNull(property1, "Property 1 must not be null.");
        Objects.requireNonNull(property2, "Property 2 must not be null.");

        // Create a sentinel binding with the same property references for equality matching
        BidirectionalBinding sentinel = new BidirectionalBinding(property1, property2);

        property1.removeListener((ChangeListener<? super T>) (ChangeListener<?>) sentinel);
        property2.removeListener((ChangeListener<? super T>) (ChangeListener<?>) sentinel);
    }

    /**
     * Called when the value of either bound property changes.
     *
     * <p>If the {@code updating} flag is set, the notification is ignored to
     * prevent infinite recursion. Otherwise, the other property in the pair
     * is updated to match the new value.</p>
     *
     * <p>If either weak reference has been cleared (the property was garbage
     * collected), the listener removes itself from the surviving property.</p>
     *
     * @param observable the observable whose value changed
     * @param oldValue   the previous value
     * @param newValue   the new value
     */
    @Override
    @SuppressWarnings("unchecked")
    public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
        if (updating) {
            return;
        }

        Property<Object> p1 = propertyRef1.get();
        Property<Object> p2 = propertyRef2.get();

        if (p1 == null || p2 == null) {
            // One property has been garbage collected — clean up
            if (p1 != null) {
                p1.removeListener(this);
            }
            if (p2 != null) {
                p2.removeListener(this);
            }
            return;
        }

        try {
            updating = true;
            if (observable == p1) {
                p2.setValue(newValue);
            } else {
                p1.setValue(newValue);
            }
        } finally {
            updating = false;
        }
    }

    /**
     * Returns a hash code based on both property references.
     *
     * <p>The hash code is symmetric — {@code bind(a, b)} and {@code bind(b, a)}
     * produce the same hash code — to support proper equality matching during
     * {@link #unbind(Property, Property)}.</p>
     *
     * @return the hash code for this binding
     */
    @Override
    public int hashCode() {
        Property<Object> p1 = propertyRef1.get();
        Property<Object> p2 = propertyRef2.get();
        int h1 = (p1 != null) ? System.identityHashCode(p1) : 0;
        int h2 = (p2 != null) ? System.identityHashCode(p2) : 0;
        return h1 ^ h2;
    }

    /**
     * Determines whether this binding is equal to another object.
     *
     * <p>Two {@code BidirectionalBinding} instances are equal if they reference
     * the same pair of properties (in either order). This is used by
     * {@link #unbind(Property, Property)} to locate and remove the correct
     * listener.</p>
     *
     * @param obj the object to compare with
     * @return {@code true} if {@code obj} is a {@code BidirectionalBinding}
     *         referencing the same property pair
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof BidirectionalBinding other)) {
            return false;
        }

        Property<Object> a1 = propertyRef1.get();
        Property<Object> a2 = propertyRef2.get();
        Property<Object> b1 = other.propertyRef1.get();
        Property<Object> b2 = other.propertyRef2.get();

        if (a1 == null || a2 == null || b1 == null || b2 == null) {
            // If our own WeakRefs are cleared, clean up the surviving property
            if (a1 == null && a2 != null) {
                a2.removeListener(this);
            }
            if (a2 == null && a1 != null) {
                a1.removeListener(this);
            }
            return false;
        }

        // Match in either order
        return (a1 == b1 && a2 == b2) || (a1 == b2 && a2 == b1);
    }
}
