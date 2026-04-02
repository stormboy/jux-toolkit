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

import xss.it.jux.dom.Canvas;

/**
 * Typed element implementation for HTML {@code <canvas>} elements.
 *
 * <p>Extends {@link ElementImpl} to inherit all base DOM operations and additionally
 * implements {@link Canvas} with JS property reads/writes for canvas-specific properties.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
final class CanvasElementImpl extends ElementImpl implements Canvas {

    /**
     * Constructs a new typed canvas element proxy.
     *
     * @param selector  the CSS selector; must not be {@code null} or blank
     * @param writeEval the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval  the blocking JS evaluator; must not be {@code null}
     * @param juxId     the unique jux ID; must not be {@code null}
     */
    CanvasElementImpl(String selector, Consumer<String> writeEval,
                      Function<String, String> readEval, String juxId,
                     ListenerRegistry listenerRegistry) {
        super(selector, writeEval, readEval, juxId, listenerRegistry);
    }

    /** {@inheritDoc} */
    @Override
    public int getCanvasWidth() {
        String v = readEval().apply(JsExprBuilder.readIntProperty(selector(), "width"));
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException _) {
            return 0;
        }
    }

    /** {@inheritDoc} */
    @Override
    public Canvas setCanvasWidth(int width) {
        writeEval().accept(JsExprBuilder.setIntProperty(selector(), "width", width));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public int getCanvasHeight() {
        String v = readEval().apply(JsExprBuilder.readIntProperty(selector(), "height"));
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException _) {
            return 0;
        }
    }

    /** {@inheritDoc} */
    @Override
    public Canvas setCanvasHeight(int height) {
        writeEval().accept(JsExprBuilder.setIntProperty(selector(), "height", height));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String toDataURL(String type) {
        Objects.requireNonNull(type, "type");
        return readEval().apply(JsExprBuilder.readToDataURL(selector(), type));
    }
}
