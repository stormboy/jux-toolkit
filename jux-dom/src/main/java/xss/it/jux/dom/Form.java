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
 * Typed interface for HTML {@code <form>} elements, providing access to
 * form-specific properties and actions such as the action URL, HTTP method,
 * submission, and reset.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface Form extends Element {

    /**
     * Returns the {@code action} attribute of this form element.
     *
     * @return the form action URL
     */
    String getAction();

    /**
     * Sets the {@code action} attribute of this form element.
     *
     * @param action the action URL; must not be {@code null}
     * @return this element for fluent chaining
     */
    Form setAction(String action);

    /**
     * Returns the {@code method} attribute of this form element
     * (e.g. {@code "GET"}, {@code "POST"}).
     *
     * @return the HTTP method
     */
    String getMethod();

    /**
     * Sets the {@code method} attribute of this form element.
     *
     * @param method the HTTP method; must not be {@code null}
     * @return this element for fluent chaining
     */
    Form setMethod(String method);

    /**
     * Submits this form, triggering the browser's form submission process.
     */
    void submit();

    /**
     * Resets all form controls within this form to their default values.
     */
    void reset();
}
