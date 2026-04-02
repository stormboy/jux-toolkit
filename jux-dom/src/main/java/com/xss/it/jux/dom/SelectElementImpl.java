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

import java.util.function.Consumer;
import java.util.function.Function;

import xss.it.jux.dom.Select;

/**
 * Typed element implementation for HTML {@code <select>} elements.
 *
 * <p>Extends {@link ElementImpl} to inherit all base DOM operations and additionally
 * implements {@link Select} with JS property reads/writes for select-specific properties.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
final class SelectElementImpl extends ElementImpl implements Select {

    /**
     * Constructs a new typed select element proxy.
     *
     * @param selector  the CSS selector; must not be {@code null} or blank
     * @param writeEval the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval  the blocking JS evaluator; must not be {@code null}
     * @param juxId     the unique jux ID; must not be {@code null}
     */
    SelectElementImpl(String selector, Consumer<String> writeEval,
                      Function<String, String> readEval, String juxId,
                     ListenerRegistry listenerRegistry) {
        super(selector, writeEval, readEval, juxId, listenerRegistry);
    }

    /** {@inheritDoc} */
    @Override
    public int getSelectedIndex() {
        String v = readEval().apply(JsExprBuilder.readIntProperty(selector(), "selectedIndex"));
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException _) {
            return -1;
        }
    }

    /** {@inheritDoc} */
    @Override
    public Select setSelectedIndex(int index) {
        writeEval().accept(JsExprBuilder.setIntProperty(selector(), "selectedIndex", index));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String getSelectedValue() {
        return readEval().apply(JsExprBuilder.readProperty(selector(), "value"));
    }

    /** {@inheritDoc} */
    @Override
    public boolean isMultiple() {
        return "true".equals(readEval().apply(JsExprBuilder.readBoolProperty(selector(), "multiple")));
    }

    /** {@inheritDoc} */
    @Override
    public Select setMultiple(boolean multiple) {
        writeEval().accept(JsExprBuilder.setBoolProperty(selector(), "multiple", multiple));
        return this;
    }
}
