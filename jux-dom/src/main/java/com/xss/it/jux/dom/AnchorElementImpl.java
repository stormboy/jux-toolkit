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

package com.xss.it.jux.dom;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

import xss.it.jux.dom.Anchor;

/**
 * Typed element implementation for HTML {@code <a>} (anchor) elements.
 *
 * <p>Extends {@link ElementImpl} to inherit all base DOM operations and additionally
 * implements {@link Anchor} with JS property reads/writes for anchor-specific properties.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
final class AnchorElementImpl extends ElementImpl implements Anchor {

    /**
     * Constructs a new typed anchor element proxy.
     *
     * @param selector  the CSS selector; must not be {@code null} or blank
     * @param writeEval the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval  the blocking JS evaluator; must not be {@code null}
     * @param juxId     the unique jux ID; must not be {@code null}
     */
    AnchorElementImpl(String selector, Consumer<String> writeEval,
                      Function<String, String> readEval, String juxId,
                     ListenerRegistry listenerRegistry) {
        super(selector, writeEval, readEval, juxId, listenerRegistry);
    }

    /** {@inheritDoc} */
    @Override
    public String getHref() {
        return readEval().apply(JsExprBuilder.readProperty(selector(), "href"));
    }

    /** {@inheritDoc} */
    @Override
    public Anchor setHref(String href) {
        Objects.requireNonNull(href, "href");
        writeEval().accept(JsExprBuilder.setProperty(selector(), "href", href));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String getTarget() {
        return readEval().apply(JsExprBuilder.readProperty(selector(), "target"));
    }

    /** {@inheritDoc} */
    @Override
    public Anchor setTarget(String target) {
        Objects.requireNonNull(target, "target");
        writeEval().accept(JsExprBuilder.setProperty(selector(), "target", target));
        return this;
    }
}
