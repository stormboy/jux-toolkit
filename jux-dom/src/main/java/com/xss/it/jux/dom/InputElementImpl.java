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

import xss.it.jux.dom.Input;

/**
 * Typed element implementation for HTML {@code <input>} and {@code <textarea>} elements.
 *
 * <p>Extends {@link ElementImpl} to inherit all base DOM operations and additionally
 * implements {@link Input} with JS property reads/writes for input-specific properties.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
final class InputElementImpl extends ElementImpl implements Input {

    /**
     * Constructs a new typed input element proxy.
     *
     * @param selector  the CSS selector; must not be {@code null} or blank
     * @param writeEval the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval  the blocking JS evaluator; must not be {@code null}
     * @param juxId     the unique jux ID; must not be {@code null}
     */
    InputElementImpl(String selector, Consumer<String> writeEval,
                     Function<String, String> readEval, String juxId,
                     ListenerRegistry listenerRegistry) {
        super(selector, writeEval, readEval, juxId, listenerRegistry);
    }

    /** {@inheritDoc} */
    @Override
    public String getValue() {
        return readEval().apply(JsExprBuilder.readProperty(selector(), "value"));
    }

    /** {@inheritDoc} */
    @Override
    public Input setValue(String value) {
        Objects.requireNonNull(value, "value");
        writeEval().accept(JsExprBuilder.setProperty(selector(), "value", value));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String getType() {
        return readEval().apply(JsExprBuilder.readProperty(selector(), "type"));
    }

    /** {@inheritDoc} */
    @Override
    public Input setType(String type) {
        Objects.requireNonNull(type, "type");
        writeEval().accept(JsExprBuilder.setProperty(selector(), "type", type));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String getPlaceholder() {
        return readEval().apply(JsExprBuilder.readProperty(selector(), "placeholder"));
    }

    /** {@inheritDoc} */
    @Override
    public Input setPlaceholder(String placeholder) {
        Objects.requireNonNull(placeholder, "placeholder");
        writeEval().accept(JsExprBuilder.setProperty(selector(), "placeholder", placeholder));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isChecked() {
        return "true".equals(readEval().apply(JsExprBuilder.readBoolProperty(selector(), "checked")));
    }

    /** {@inheritDoc} */
    @Override
    public Input setChecked(boolean checked) {
        writeEval().accept(JsExprBuilder.setBoolProperty(selector(), "checked", checked));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isReadOnly() {
        return "true".equals(readEval().apply(JsExprBuilder.readBoolProperty(selector(), "readOnly")));
    }

    /** {@inheritDoc} */
    @Override
    public Input setReadOnly(boolean readOnly) {
        writeEval().accept(JsExprBuilder.setBoolProperty(selector(), "readOnly", readOnly));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public int getMaxLength() {
        String v = readEval().apply(JsExprBuilder.readIntProperty(selector(), "maxLength"));
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException _) {
            return -1;
        }
    }

    /** {@inheritDoc} */
    @Override
    public Input setMaxLength(int maxLength) {
        writeEval().accept(JsExprBuilder.setIntProperty(selector(), "maxLength", maxLength));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Input select() {
        writeEval().accept(JsExprBuilder.callMethod(selector(), "select"));
        return this;
    }
}
