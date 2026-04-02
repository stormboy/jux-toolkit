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

import xss.it.jux.dom.Form;

/**
 * Typed element implementation for HTML {@code <form>} elements.
 *
 * <p>Extends {@link ElementImpl} to inherit all base DOM operations and additionally
 * implements {@link Form} with JS property reads/writes for form-specific properties.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
final class FormElementImpl extends ElementImpl implements Form {

    /**
     * Constructs a new typed form element proxy.
     *
     * @param selector  the CSS selector; must not be {@code null} or blank
     * @param writeEval the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval  the blocking JS evaluator; must not be {@code null}
     * @param juxId     the unique jux ID; must not be {@code null}
     */
    FormElementImpl(String selector, Consumer<String> writeEval,
                    Function<String, String> readEval, String juxId,
                     ListenerRegistry listenerRegistry) {
        super(selector, writeEval, readEval, juxId, listenerRegistry);
    }

    /** {@inheritDoc} */
    @Override
    public String getAction() {
        return readEval().apply(JsExprBuilder.readProperty(selector(), "action"));
    }

    /** {@inheritDoc} */
    @Override
    public Form setAction(String action) {
        Objects.requireNonNull(action, "action");
        writeEval().accept(JsExprBuilder.setProperty(selector(), "action", action));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String getMethod() {
        return readEval().apply(JsExprBuilder.readProperty(selector(), "method"));
    }

    /** {@inheritDoc} */
    @Override
    public Form setMethod(String method) {
        Objects.requireNonNull(method, "method");
        writeEval().accept(JsExprBuilder.setProperty(selector(), "method", method));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public void submit() {
        writeEval().accept(JsExprBuilder.callMethod(selector(), "submit"));
    }

    /** {@inheritDoc} */
    @Override
    public void reset() {
        writeEval().accept(JsExprBuilder.callMethod(selector(), "reset"));
    }
}
