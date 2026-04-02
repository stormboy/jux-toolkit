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

import xss.it.jux.dom.Image;

/**
 * Typed element implementation for HTML {@code <img>} elements.
 *
 * <p>Extends {@link ElementImpl} to inherit all base DOM operations and additionally
 * implements {@link Image} with JS property reads/writes for image-specific properties.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
final class ImageElementImpl extends ElementImpl implements Image {

    /**
     * Constructs a new typed image element proxy.
     *
     * @param selector  the CSS selector; must not be {@code null} or blank
     * @param writeEval the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval  the blocking JS evaluator; must not be {@code null}
     * @param juxId     the unique jux ID; must not be {@code null}
     */
    ImageElementImpl(String selector, Consumer<String> writeEval,
                     Function<String, String> readEval, String juxId,
                     ListenerRegistry listenerRegistry) {
        super(selector, writeEval, readEval, juxId, listenerRegistry);
    }

    /** {@inheritDoc} */
    @Override
    public String getSrc() {
        return readEval().apply(JsExprBuilder.readProperty(selector(), "src"));
    }

    /** {@inheritDoc} */
    @Override
    public Image setSrc(String src) {
        Objects.requireNonNull(src, "src");
        writeEval().accept(JsExprBuilder.setProperty(selector(), "src", src));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String getAlt() {
        return readEval().apply(JsExprBuilder.readProperty(selector(), "alt"));
    }

    /** {@inheritDoc} */
    @Override
    public Image setAlt(String alt) {
        Objects.requireNonNull(alt, "alt");
        writeEval().accept(JsExprBuilder.setProperty(selector(), "alt", alt));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public int getNaturalWidth() {
        String v = readEval().apply(JsExprBuilder.readIntProperty(selector(), "naturalWidth"));
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException _) {
            return 0;
        }
    }

    /** {@inheritDoc} */
    @Override
    public int getNaturalHeight() {
        String v = readEval().apply(JsExprBuilder.readIntProperty(selector(), "naturalHeight"));
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException _) {
            return 0;
        }
    }

    /** {@inheritDoc} */
    @Override
    public boolean isComplete() {
        return "true".equals(readEval().apply(JsExprBuilder.readBoolProperty(selector(), "complete")));
    }
}
