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

package com.xss.it.jux.dom.html;

import java.util.List;

/**
 * The result of serializing an {@link HtmlElement} tree to HTML.
 *
 * <p>Contains the generated HTML string and a list of {@link DeferredEventBinding}
 * records that need to be applied after the HTML is injected into the live DOM.</p>
 *
 * @param html           the serialized HTML string
 * @param eventBindings  deferred event bindings to apply after injection
 *
 * @author XDSSWAR
 * Created on 03/29/2026
 * Project: jux-toolkit
 */
public record HtmlContentResult(
        String html,
        List<DeferredEventBinding> eventBindings
) {

    /**
     * Creates a new HTML content result.
     *
     * @param html          the HTML string; must not be {@code null}
     * @param eventBindings the event bindings; must not be {@code null}
     */
    public HtmlContentResult {
        java.util.Objects.requireNonNull(html, "html");
        java.util.Objects.requireNonNull(eventBindings, "eventBindings");
        eventBindings = List.copyOf(eventBindings);
    }

    /**
     * Returns whether there are any deferred event bindings.
     *
     * @return {@code true} if at least one event binding exists
     */
    public boolean hasEventBindings() {
        return !eventBindings.isEmpty();
    }
}
