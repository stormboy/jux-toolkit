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

import xss.it.jux.dom.event.DomEvent;
import xss.it.jux.dom.event.EventHandler;
import xss.it.jux.dom.event.EventType;

/**
 * Holds a deferred event binding from an {@link HtmlElement} that needs to be
 * applied after the HTML is serialized and injected into the live DOM.
 *
 * <p>When a user calls {@code element.on("click", handler)} on a detached element,
 * the handler cannot be attached to the DOM immediately (there is no DOM yet).
 * Instead, it is stored as a {@code DeferredEventBinding}. After the HTML is
 * injected, each binding is resolved by creating a live element proxy from the
 * {@link #selector()} and calling {@code addEventHandler()} on it.</p>
 *
 * @param selector  the CSS selector targeting the element (typically {@code [data-jux-id="..."]})
 * @param eventType the DOM event type (e.g. {@code MouseEvent.CLICK})
 * @param handler   the event handler to register
 *
 * @author XDSSWAR
 * Created on 03/29/2026
 * Project: jux-toolkit
 */
public record DeferredEventBinding(
        String selector,
        EventType<? extends DomEvent> eventType,
        EventHandler<? super DomEvent> handler
) {

    /**
     * Creates a new deferred event binding.
     *
     * @param selector  the CSS selector; must not be {@code null}
     * @param eventType the event type; must not be {@code null}
     * @param handler   the handler; must not be {@code null}
     */
    public DeferredEventBinding {
        java.util.Objects.requireNonNull(selector, "selector");
        java.util.Objects.requireNonNull(eventType, "eventType");
        java.util.Objects.requireNonNull(handler, "handler");
    }
}
