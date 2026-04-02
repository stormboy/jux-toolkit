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
 * Typed interface for HTML {@code <a>} (anchor) elements, providing access
 * to link-specific properties such as the {@code href} URL and the
 * {@code target} browsing context.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface Anchor extends Element {

    /**
     * Returns the {@code href} attribute of this anchor element.
     *
     * @return the hyperlink URL
     */
    String getHref();

    /**
     * Sets the {@code href} attribute of this anchor element.
     *
     * @param href the hyperlink URL; must not be {@code null}
     * @return this element for fluent chaining
     */
    Anchor setHref(String href);

    /**
     * Returns the {@code target} attribute of this anchor element
     * (e.g. {@code "_blank"}, {@code "_self"}).
     *
     * @return the target browsing context name
     */
    String getTarget();

    /**
     * Sets the {@code target} attribute of this anchor element.
     *
     * @param target the target browsing context name; must not be {@code null}
     * @return this element for fluent chaining
     */
    Anchor setTarget(String target);
}
