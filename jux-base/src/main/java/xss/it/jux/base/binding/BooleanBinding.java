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

/**
 * An abstract binding that computes a {@link Boolean} value.
 *
 * <p>{@code BooleanBinding} extends {@link ObjectBinding}{@code <Boolean>} and
 * adds a convenience {@link #get()} method that returns the primitive
 * {@code boolean} value, defaulting to {@code false} when the computed value
 * is {@code null}.</p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * BooleanBinding isAdult = new BooleanBinding() {
 *     { bind(age); }
 *
 *     @Override
 *     protected Boolean computeValue() {
 *         Integer ageVal = age.getValue();
 *         return ageVal != null && ageVal >= 18;
 *     }
 * };
 *
 * if (isAdult.get()) {
 *     System.out.println("User is an adult");
 * }
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class BooleanBinding extends ObjectBinding<Boolean> {

    /**
     * Creates a new {@code BooleanBinding} with no dependencies. Subclasses
     * should call {@link #bind(xss.it.jux.base.property.Observable...)} in an
     * instance initializer or constructor to register dependencies.
     */
    protected BooleanBinding() {
    }

    /**
     * Returns the current computed value as a primitive {@code boolean}.
     *
     * <p>If the computed value is {@code null}, this method returns
     * {@code false}.</p>
     *
     * @return the primitive boolean value, or {@code false} if {@code null}
     */
    public boolean get() {
        Boolean v = getValue();
        return v != null && v;
    }

    /**
     * Returns a string representation of this binding including its current
     * boolean value or its validity state.
     *
     * @return a descriptive string for debugging purposes
     */
    @Override
    public String toString() {
        return isValid()
                ? "BooleanBinding [value: " + getValue() + "]"
                : "BooleanBinding [invalid]";
    }
}
