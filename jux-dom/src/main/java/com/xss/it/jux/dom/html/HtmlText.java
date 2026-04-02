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

import xss.it.jux.base.collections.JuxCollections;
import xss.it.jux.base.collections.ObservableList;
import xss.it.jux.dom.DomRect;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.event.Event;
import xss.it.jux.dom.event.EventHandler;
import xss.it.jux.dom.event.EventRegistration;
import xss.it.jux.dom.event.EventType;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * A lightweight {@link Element} implementation representing a text node.
 *
 * <p>{@code HtmlText} holds plain text content that is HTML-escaped during
 * serialization. It is used internally when mixing text content with child
 * elements — for example:</p>
 * <pre>{@code
 * // "Module: " is an HtmlText, the span is an HtmlElement
 * container.setInnerHtml(
 *     document.create("span").children(
 *         new HtmlText("Module: "),
 *         document.create("span").className("text-gray-400").text(moduleName)
 *     )
 * );
 * }</pre>
 *
 * <p>Most {@link Element} methods throw {@link UnsupportedOperationException}
 * since text nodes have no attributes, classes, styles, or children.</p>
 *
 * @author XDSSWAR
 * Created on 03/29/2026
 * Project: jux-toolkit
 */
public final class HtmlText implements Element {

    /** The plain text content. */
    private final String text;

    /** Unique jux ID for this text node. */
    private final String juxId;

    /**
     * Creates a new text node with the given content.
     *
     * @param text the plain text content; must not be {@code null}
     */
    public HtmlText(String text) {
        this.text = Objects.requireNonNull(text, "text");
        this.juxId = "jux-t-" + UUID.randomUUID().toString().substring(0, 8);
    }

    /**
     * Returns the plain text content of this text node.
     *
     * @return the text content, never {@code null}
     */
    public String content() {
        return text;
    }

    // ── Element implementation (minimal) ────────────────────────────

    @Override public String getTagName() { return "#text"; }
    @Override public String getId() { return ""; }
    @Override public Element setId(String id) { return unsupported("setId"); }
    @Override public Element setAttribute(String n, String v) { return unsupported("setAttribute"); }
    @Override public String getAttribute(String n) { return null; }
    @Override public Element removeAttribute(String n) { return unsupported("removeAttribute"); }
    @Override public boolean hasAttribute(String n) { return false; }
    @Override public Element addClass(String c) { return unsupported("addClass"); }
    @Override public Element removeClass(String c) { return unsupported("removeClass"); }
    @Override public Element toggleClass(String c) { return unsupported("toggleClass"); }
    @Override public boolean hasClass(String c) { return false; }
    @Override public String getClassName() { return ""; }
    @Override public Element setStyle(String p, String v) { return unsupported("setStyle"); }
    @Override public String getStyle(String p) { return ""; }
    @Override public Element removeStyle(String p) { return unsupported("removeStyle"); }
    @Override public Element setInnerHtml(String h) { return unsupported("setInnerHtml"); }
    @Override public String getInnerHtml() { return text; }
    @Override public Element setInnerText(String t) { return unsupported("setInnerText"); }
    @Override public String getInnerText() { return text; }
    @Override public Element setOuterHtml(String h) { return unsupported("setOuterHtml"); }
    @Override public String getOuterHtml() { return HtmlSerializer.escapeHtml(text); }
    @Override public Element appendHtml(String h) { return unsupported("appendHtml"); }
    @Override public Element prependHtml(String h) { return unsupported("prependHtml"); }
    @Override public Element insertBefore(String h) { return unsupported("insertBefore"); }
    @Override public Element insertAfter(String h) { return unsupported("insertAfter"); }
    @Override public void remove() { /* no-op */ }
    @Override public Element setVisible(boolean v) { return this; }
    @Override public boolean isVisible() { return true; }
    @Override public Element setDisabled(boolean d) { return this; }
    @Override public boolean isDisabled() { return false; }
    @Override public Element focus() { return this; }
    @Override public Element blur() { return this; }
    @Override public Element click() { return this; }
    @Override public Element scrollIntoView() { return this; }
    @Override public DomRect getBoundingRect() { throw new UnsupportedOperationException("Text nodes have no bounding rect"); }
    @Override public boolean exists() { return false; }
    @Override public int count() { return 0; }
    @Override public Element find(String s) { throw new UnsupportedOperationException("Text nodes do not support find"); }
    @Override public Element nth(int i) { throw new UnsupportedOperationException("Text nodes do not support nth"); }
    @Override public void forEach(Consumer<Element> a) { /* no-op */ }
    @Override public String selector() { return ""; }
    @Override public String evaluate(String js) { throw new UnsupportedOperationException("Text nodes do not support evaluate"); }

    @Override
    public <T extends Event> EventRegistration addEventHandler(EventType<T> t, EventHandler<? super T> h) {
        throw new UnsupportedOperationException("Text nodes do not support events");
    }

    @Override
    public <T extends Event> EventRegistration addEventFilter(EventType<T> t, EventHandler<? super T> h) {
        throw new UnsupportedOperationException("Text nodes do not support events");
    }

    @Override public Element addChild(Element c) { return unsupported("addChild"); }
    @Override public Element removeChild(Element c) { return unsupported("removeChild"); }
    @Override public Element removeChildren(Element... c) { return unsupported("removeChildren"); }
    @Override public Element clearChildren() { return unsupported("clearChildren"); }
    @Override public Element addChildren(Element... c) { return unsupported("addChildren"); }
    @Override public ObservableList<Element> getChildren() { return JuxCollections.observableArrayList(); }
    @Override public Element getParent() { return null; }
    @Override public String getJuxId() { return juxId; }
    @Override public <T extends Element> T as(Class<T> type) { throw new UnsupportedOperationException("Text nodes do not support casting"); }

    // ── Element content overloads ───────────────────────────────────

    @Override public Element setInnerHtml(Element node) { return unsupported("setInnerHtml"); }
    @Override public Element appendHtml(Element node) { return unsupported("appendHtml"); }
    @Override public Element prependHtml(Element node) { return unsupported("prependHtml"); }
    @Override public Element insertBefore(Element node) { return unsupported("insertBefore"); }
    @Override public Element insertAfter(Element node) { return unsupported("insertAfter"); }

    /**
     * Throws UnsupportedOperationException for text node operations.
     *
     * @param method the method name for the error message
     * @return never returns
     */
    private Element unsupported(String method) {
        throw new UnsupportedOperationException(
                "%s() is not supported on text nodes".formatted(method));
    }

    @Override
    public String toString() {
        return "HtmlText[\"%s\"]".formatted(
                text.length() > 30 ? text.substring(0, 30) + "..." : text);
    }
}
