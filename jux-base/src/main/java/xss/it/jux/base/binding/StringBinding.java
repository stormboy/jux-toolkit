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
 * An abstract binding that computes a {@link String} value.
 *
 * <p>{@code StringBinding} extends {@link ObjectBinding}{@code <String>} and
 * provides a type-specific {@link #toString()} representation. Subclasses
 * implement {@link #computeValue()} to return the computed string.</p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * StringBinding greeting = new StringBinding() {
 *     { bind(name); }
 *
 *     @Override
 *     protected String computeValue() {
 *         return "Hello, " + name.getValue() + "!";
 *     }
 * };
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class StringBinding extends ObjectBinding<String> {

    /**
     * Creates a new {@code StringBinding} with no dependencies. Subclasses
     * should call {@link #bind(xss.it.jux.base.property.Observable...)} in an
     * instance initializer or constructor to register dependencies.
     */
    protected StringBinding() {
    }

    /**
     * Returns a string representation of this binding including its current
     * string value or its validity state.
     *
     * @return a descriptive string for debugging purposes
     */
    @Override
    public String toString() {
        return isValid()
                ? "StringBinding [value: " + getValue() + "]"
                : "StringBinding [invalid]";
    }
}
