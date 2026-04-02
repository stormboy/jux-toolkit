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
 * A lightweight {@link Element} implementation representing raw HTML content.
 *
 * <p>{@code HtmlRaw} holds an HTML string that is injected <b>without escaping</b>
 * during serialization. This is the escape hatch for embedding pre-built HTML
 * fragments within an element tree.</p>
 *
 * <p><b>Warning:</b> The content is not sanitized. Only use this with trusted
 * HTML — never with user input.</p>
 *
 * @author XDSSWAR
 * Created on 03/29/2026
 * Project: jux-toolkit
 */
final class HtmlRaw implements Element {

    /** The raw HTML content (not escaped). */
    private final String html;

    /** Unique jux ID for this node. */
    private final String juxId;

    /**
     * Creates a new raw HTML node.
     *
     * @param html the raw HTML content; must not be {@code null}
     */
    HtmlRaw(String html) {
        this.html = Objects.requireNonNull(html, "html");
        this.juxId = "jux-r-" + UUID.randomUUID().toString().substring(0, 8);
    }

    /**
     * Returns the raw HTML content of this node.
     *
     * @return the raw HTML, never {@code null}
     */
    String content() {
        return html;
    }

    // ── Element implementation (minimal) ────────────────────────────

    @Override public String getTagName() { return "#raw"; }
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
    @Override public String getInnerHtml() { return html; }
    @Override public Element setInnerText(String t) { return unsupported("setInnerText"); }
    @Override public String getInnerText() { return html; }
    @Override public Element setOuterHtml(String h) { return unsupported("setOuterHtml"); }
    @Override public String getOuterHtml() { return html; }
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
    @Override public DomRect getBoundingRect() { throw new UnsupportedOperationException("Raw nodes have no bounding rect"); }
    @Override public boolean exists() { return false; }
    @Override public int count() { return 0; }
    @Override public Element find(String s) { throw new UnsupportedOperationException("Raw nodes do not support find"); }
    @Override public Element nth(int i) { throw new UnsupportedOperationException("Raw nodes do not support nth"); }
    @Override public void forEach(Consumer<Element> a) { /* no-op */ }
    @Override public String selector() { return ""; }
    @Override public String evaluate(String js) { throw new UnsupportedOperationException("Raw nodes do not support evaluate"); }

    @Override
    public <T extends Event> EventRegistration addEventHandler(EventType<T> t, EventHandler<? super T> h) {
        throw new UnsupportedOperationException("Raw nodes do not support events");
    }

    @Override
    public <T extends Event> EventRegistration addEventFilter(EventType<T> t, EventHandler<? super T> h) {
        throw new UnsupportedOperationException("Raw nodes do not support events");
    }

    @Override public Element addChild(Element c) { return unsupported("addChild"); }
    @Override public Element removeChild(Element c) { return unsupported("removeChild"); }
    @Override public Element removeChildren(Element... c) { return unsupported("removeChildren"); }
    @Override public Element clearChildren() { return unsupported("clearChildren"); }
    @Override public Element addChildren(Element... c) { return unsupported("addChildren"); }
    @Override public ObservableList<Element> getChildren() { return JuxCollections.observableArrayList(); }
    @Override public Element getParent() { return null; }
    @Override public String getJuxId() { return juxId; }
    @Override public <T extends Element> T as(Class<T> type) { throw new UnsupportedOperationException("Raw nodes do not support casting"); }

    // ── Element content overloads ───────────────────────────────────

    @Override public Element setInnerHtml(Element node) { return unsupported("setInnerHtml"); }
    @Override public Element appendHtml(Element node) { return unsupported("appendHtml"); }
    @Override public Element prependHtml(Element node) { return unsupported("prependHtml"); }
    @Override public Element insertBefore(Element node) { return unsupported("insertBefore"); }
    @Override public Element insertAfter(Element node) { return unsupported("insertAfter"); }

    private Element unsupported(String method) {
        throw new UnsupportedOperationException(
                "%s() is not supported on raw HTML nodes".formatted(method));
    }

    @Override
    public String toString() {
        return "HtmlRaw[%d chars]".formatted(html.length());
    }
}
