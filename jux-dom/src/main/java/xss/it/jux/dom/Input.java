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

package xss.it.jux.dom;

/**
 * Typed interface for HTML {@code <input>} and {@code <textarea>} elements,
 * exposing properties and actions common to text fields, checkboxes, radio
 * buttons, and other input controls.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface Input extends Element {

    /**
     * Returns the current value of this input element.
     *
     * @return the input value
     */
    String getValue();

    /**
     * Sets the value of this input element.
     *
     * @param value the value to set; must not be {@code null}
     * @return this element for fluent chaining
     */
    Input setValue(String value);

    /**
     * Returns the {@code type} attribute of this input element
     * (e.g. {@code "text"}, {@code "checkbox"}, {@code "password"}).
     *
     * @return the input type
     */
    String getType();

    /**
     * Sets the {@code type} attribute of this input element.
     *
     * @param type the type to set; must not be {@code null}
     * @return this element for fluent chaining
     */
    Input setType(String type);

    /**
     * Returns the {@code placeholder} attribute of this input element.
     *
     * @return the placeholder text
     */
    String getPlaceholder();

    /**
     * Sets the {@code placeholder} attribute of this input element.
     *
     * @param placeholder the placeholder text; must not be {@code null}
     * @return this element for fluent chaining
     */
    Input setPlaceholder(String placeholder);

    /**
     * Returns whether this input element is checked. Applicable to
     * {@code checkbox} and {@code radio} input types.
     *
     * @return {@code true} if checked
     */
    boolean isChecked();

    /**
     * Sets the checked state of this input element.
     *
     * @param checked {@code true} to check, {@code false} to uncheck
     * @return this element for fluent chaining
     */
    Input setChecked(boolean checked);

    /**
     * Returns whether this input element is read-only.
     *
     * @return {@code true} if the element is read-only
     */
    boolean isReadOnly();

    /**
     * Sets the read-only state of this input element.
     *
     * @param readOnly {@code true} to make read-only, {@code false} to make editable
     * @return this element for fluent chaining
     */
    Input setReadOnly(boolean readOnly);

    /**
     * Returns the maximum number of characters allowed in this input element.
     *
     * @return the max length, or {@code -1} if not set
     */
    int getMaxLength();

    /**
     * Sets the maximum number of characters allowed in this input element.
     *
     * @param maxLength the maximum length; use {@code -1} to remove the limit
     * @return this element for fluent chaining
     */
    Input setMaxLength(int maxLength);

    /**
     * Selects all the text content of this input element.
     *
     * @return this element for fluent chaining
     */
    Input select();
}
