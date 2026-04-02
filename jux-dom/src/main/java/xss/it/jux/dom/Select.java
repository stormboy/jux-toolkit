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
 * Typed interface for HTML {@code <select>} elements, providing access to
 * drop-down and list-box specific properties such as the selected index,
 * selected value, and multi-select mode.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface Select extends Element {

    /**
     * Returns the zero-based index of the currently selected option, or
     * {@code -1} if no option is selected.
     *
     * @return the selected index
     */
    int getSelectedIndex();

    /**
     * Sets the selected option by its zero-based index.
     *
     * @param index the index of the option to select
     * @return this element for fluent chaining
     */
    Select setSelectedIndex(int index);

    /**
     * Returns the {@code value} of the currently selected option, or an
     * empty string if no option is selected.
     *
     * @return the selected option's value
     */
    String getSelectedValue();

    /**
     * Returns whether this select element allows multiple selections.
     *
     * @return {@code true} if multiple selection is enabled
     */
    boolean isMultiple();

    /**
     * Sets whether this select element allows multiple selections.
     *
     * @param multiple {@code true} to enable multiple selection
     * @return this element for fluent chaining
     */
    Select setMultiple(boolean multiple);
}
