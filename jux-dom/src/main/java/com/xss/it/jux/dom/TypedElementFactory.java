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

import xss.it.jux.dom.Anchor;
import xss.it.jux.dom.Canvas;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.Form;
import xss.it.jux.dom.Image;
import xss.it.jux.dom.Input;
import xss.it.jux.dom.Select;
import xss.it.jux.dom.Video;

/**
 * Factory for creating typed element implementations from a base selector and evaluators.
 *
 * <p>Maps typed element interfaces ({@link Input}, {@link Canvas}, etc.) to their
 * concrete implementations that extend {@link ElementImpl}.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
final class TypedElementFactory {

    /**
     * Private constructor to prevent instantiation.
     */
    private TypedElementFactory() {}

    /**
     * Creates a typed element implementation for the given interface type.
     *
     * @param type      the typed element interface class (e.g. {@code Input.class})
     * @param selector  the CSS selector
     * @param writeEval the fire-and-forget JS evaluator
     * @param readEval  the blocking JS evaluator
     * @param juxId     the unique jux ID
     * @return a new element implementing both {@link Element} and the requested type
     * @throws UnsupportedOperationException if the type is not a recognized typed element interface
     */
    static Element create(Class<? extends Element> type, String selector,
                          Consumer<String> writeEval, Function<String, String> readEval,
                          String juxId, ListenerRegistry listenerRegistry) {
        if (type == Input.class) {
            return new InputElementImpl(selector, writeEval, readEval, juxId, listenerRegistry);
        }
        if (type == Form.class) {
            return new FormElementImpl(selector, writeEval, readEval, juxId, listenerRegistry);
        }
        if (type == Image.class) {
            return new ImageElementImpl(selector, writeEval, readEval, juxId, listenerRegistry);
        }
        if (type == Canvas.class) {
            return new CanvasElementImpl(selector, writeEval, readEval, juxId, listenerRegistry);
        }
        if (type == Anchor.class) {
            return new AnchorElementImpl(selector, writeEval, readEval, juxId, listenerRegistry);
        }
        if (type == Select.class) {
            return new SelectElementImpl(selector, writeEval, readEval, juxId, listenerRegistry);
        }
        if (type == Video.class) {
            return new VideoElementImpl(selector, writeEval, readEval, juxId, listenerRegistry);
        }
        throw new UnsupportedOperationException(
                "Cannot cast Element to " + type.getName() + ". " +
                "Supported types: Input, Form, Image, Canvas, Anchor, Select, Video.");
    }
}
