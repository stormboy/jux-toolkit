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
import xss.it.jux.dom.event.DomEvent;
import xss.it.jux.dom.event.Event;
import xss.it.jux.dom.event.EventHandler;
import xss.it.jux.dom.event.EventRegistration;
import xss.it.jux.dom.event.EventType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * A detached, in-memory implementation of {@link Element} that acts as an HTML builder.
 *
 * <p>{@code HtmlElement} stores all state locally (tag name, attributes, CSS classes,
 * inline styles, children, text content, and event bindings) without any connection
 * to a live DOM. It is created via {@link xss.it.jux.dom.Document#create(String)} and
 * supports the full fluent {@link Element} API for building HTML trees in Java.</p>
 *
 * <p>When an {@code HtmlElement} tree is passed to a live element's content methods
 * (e.g. {@link Element#setInnerHtml(Element)}, {@link Element#appendHtml(Element)},
 * or {@link Element#addChild(Element)}), it is serialized to an HTML string by
 * {@link HtmlSerializer} and injected into the webview. Any deferred event bindings
 * are automatically applied after injection.</p>
 *
 * <h2>How it differs from {@code ElementImpl}</h2>
 * <ul>
 *   <li>{@code ElementImpl} is a live proxy — reads/writes go to the webview via IPC</li>
 *   <li>{@code HtmlElement} is a static builder — all state is in-memory, no IPC</li>
 *   <li>IPC-only methods ({@code getBoundingRect}, {@code evaluate}, {@code find}, etc.)
 *       throw {@link UnsupportedOperationException}</li>
 * </ul>
 *
 * <h2>Thread Safety</h2>
 * <p>{@code HtmlElement} is <b>not</b> thread-safe. It is designed to be built on a
 * single thread and then handed to a live element for injection.</p>
 *
 * @author XDSSWAR
 * Created on 03/29/2026
 * Project: jux-toolkit
 */
public class HtmlElement implements Element {

    /** The HTML tag name (e.g. "div", "span", "input"). */
    private final String tagName;

    /** The unique jux ID for this element, used for event targeting after serialization. */
    private final String juxId;

    /** The element's id attribute, or {@code null} if not set. */
    private String id;

    /** Key-value attributes (excludes boolean attributes, id, class, and style). */
    private final Map<String, String> attributes = new LinkedHashMap<>();

    /** Boolean attributes (e.g. "disabled", "checked") — rendered without a value. */
    private final Set<String> booleanAttributes = new LinkedHashSet<>();

    /** CSS class names in insertion order. */
    private final List<String> cssClasses = new ArrayList<>();

    /** Inline style properties. */
    private final Map<String, String> styles = new LinkedHashMap<>();

    /** The text content of this element, or {@code null} if not set. */
    private String textContent;

    /** The raw inner HTML string, or {@code null} if content is set via children/text. */
    private String innerHtml;

    /** Child elements in insertion order. */
    private final ObservableList<Element> children = JuxCollections.observableArrayList();

    /** Parent element reference, set when this element is added as a child. */
    private Element parent;

    /** Visibility state — defaults to true. */
    private boolean visible = true;

    /** Disabled state — defaults to false. */
    private boolean disabled;

    /** Deferred event bindings collected during building, applied after serialization. */
    private final List<DeferredEventBinding> eventBindings = new ArrayList<>();

    /**
     * Creates a new {@code HtmlElement} with the given tag name.
     *
     * @param tagName the HTML tag name; must not be {@code null} or blank
     * @throws IllegalArgumentException if tagName is blank
     */
    public HtmlElement(String tagName) {
        Objects.requireNonNull(tagName, "tagName");
        if (tagName.isBlank()) {
            throw new IllegalArgumentException("tagName must not be blank");
        }
        this.tagName = tagName.toLowerCase();
        this.juxId = "jux-h-" + UUID.randomUUID().toString().substring(0, 8);
    }

    // ═══════════════════════════════════════════════════════════════
    // ACCESSORS FOR SERIALIZER (package-private)
    // ═══════════════════════════════════════════════════════════════

    /**
     * Returns the unmodifiable map of key-value attributes.
     *
     * @return the attributes map
     */
    Map<String, String> attributes() {
        return Collections.unmodifiableMap(attributes);
    }

    /**
     * Returns the unmodifiable set of boolean attributes.
     *
     * @return the boolean attributes set
     */
    Set<String> booleanAttributes() {
        return Collections.unmodifiableSet(booleanAttributes);
    }

    /**
     * Returns the unmodifiable list of CSS classes.
     *
     * @return the CSS classes list
     */
    List<String> cssClasses() {
        return Collections.unmodifiableList(cssClasses);
    }

    /**
     * Returns the unmodifiable map of inline styles.
     *
     * @return the styles map
     */
    Map<String, String> styles() {
        return Collections.unmodifiableMap(styles);
    }

    /**
     * Returns the text content, or {@code null} if not set.
     *
     * @return the text content
     */
    String textContent() {
        return textContent;
    }

    /**
     * Returns the raw inner HTML string, or {@code null} if not set.
     *
     * @return the raw inner HTML
     */
    String rawInnerHtml() {
        return innerHtml;
    }

    /**
     * Returns the list of deferred event bindings for this element.
     * Does not include child element bindings — the serializer walks the tree.
     *
     * @return the event bindings list
     */
    List<DeferredEventBinding> eventBindings() {
        return Collections.unmodifiableList(eventBindings);
    }

    /**
     * Returns whether this element has any deferred event bindings.
     *
     * @return {@code true} if events are registered
     */
    boolean hasEventBindings() {
        return !eventBindings.isEmpty();
    }

    // ═══════════════════════════════════════════════════════════════
    // IDENTITY
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public String getTagName() {
        return tagName.toUpperCase();
    }

    /** {@inheritDoc} */
    @Override
    public String getId() {
        return id != null ? id : "";
    }

    /** {@inheritDoc} */
    @Override
    public Element setId(String id) {
        Objects.requireNonNull(id, "id");
        this.id = id;
        return this;
    }

    // ═══════════════════════════════════════════════════════════════
    // ATTRIBUTES
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setAttribute(String name, String value) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");
        // Empty-value attributes are treated as boolean attributes
        if (value.isEmpty()) {
            booleanAttributes.add(name);
        } else {
            attributes.put(name, value);
        }
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String getAttribute(String name) {
        Objects.requireNonNull(name, "name");
        if ("id".equals(name)) return id;
        if ("class".equals(name)) return getClassName();
        if (booleanAttributes.contains(name)) return "";
        return attributes.get(name);
    }

    /** {@inheritDoc} */
    @Override
    public Element removeAttribute(String name) {
        Objects.requireNonNull(name, "name");
        attributes.remove(name);
        booleanAttributes.remove(name);
        if ("id".equals(name)) id = null;
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public boolean hasAttribute(String name) {
        Objects.requireNonNull(name, "name");
        if ("id".equals(name)) return id != null;
        if ("class".equals(name)) return !cssClasses.isEmpty();
        return attributes.containsKey(name) || booleanAttributes.contains(name);
    }

    // ═══════════════════════════════════════════════════════════════
    // CSS CLASSES
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element addClass(String className) {
        Objects.requireNonNull(className, "className");
        if (!cssClasses.contains(className)) {
            cssClasses.add(className);
        }
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element removeClass(String className) {
        Objects.requireNonNull(className, "className");
        cssClasses.remove(className);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element toggleClass(String className) {
        Objects.requireNonNull(className, "className");
        if (cssClasses.contains(className)) {
            cssClasses.remove(className);
        } else {
            cssClasses.add(className);
        }
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public boolean hasClass(String className) {
        Objects.requireNonNull(className, "className");
        return cssClasses.contains(className);
    }

    /** {@inheritDoc} */
    @Override
    public String getClassName() {
        return String.join(" ", cssClasses);
    }

    // ═══════════════════════════════════════════════════════════════
    // INLINE STYLES
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setStyle(String property, String value) {
        Objects.requireNonNull(property, "property");
        Objects.requireNonNull(value, "value");
        styles.put(property, value);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String getStyle(String property) {
        Objects.requireNonNull(property, "property");
        String v = styles.get(property);
        return v != null ? v : "";
    }

    /** {@inheritDoc} */
    @Override
    public Element removeStyle(String property) {
        Objects.requireNonNull(property, "property");
        styles.remove(property);
        return this;
    }

    // ═══════════════════════════════════════════════════════════════
    // CONTENT
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setInnerHtml(String html) {
        Objects.requireNonNull(html, "html");
        this.innerHtml = html;
        this.textContent = null;
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String getInnerHtml() {
        // If raw HTML was set directly, return it
        if (innerHtml != null) return innerHtml;
        // If text content is set, return it (it will be escaped during serialization)
        if (textContent != null) return textContent;
        // Otherwise serialize children
        if (!children.isEmpty()) {
            return HtmlSerializer.serializeChildren(children);
        }
        return "";
    }

    /** {@inheritDoc} */
    @Override
    public Element setInnerText(String text) {
        Objects.requireNonNull(text, "text");
        this.textContent = text;
        this.innerHtml = null;
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String getInnerText() {
        return textContent != null ? textContent : "";
    }

    /** {@inheritDoc} */
    @Override
    public Element setOuterHtml(String html) {
        throw new UnsupportedOperationException(
                "setOuterHtml() is not supported on detached elements — use setInnerHtml() instead");
    }

    /** {@inheritDoc} */
    @Override
    public String getOuterHtml() {
        return HtmlSerializer.serialize(this).html();
    }

    // ═══════════════════════════════════════════════════════════════
    // DOM MANIPULATION
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element appendHtml(String html) {
        Objects.requireNonNull(html, "html");
        // Add raw HTML as a child text node
        children.add(new HtmlRaw(html));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element prependHtml(String html) {
        Objects.requireNonNull(html, "html");
        children.add(0, new HtmlRaw(html));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element insertBefore(String html) {
        throw new UnsupportedOperationException(
                "insertBefore(String) is not supported on detached elements");
    }

    /** {@inheritDoc} */
    @Override
    public Element insertAfter(String html) {
        throw new UnsupportedOperationException(
                "insertAfter(String) is not supported on detached elements");
    }

    /** {@inheritDoc} */
    @Override
    public void remove() {
        if (parent instanceof HtmlElement htmlParent) {
            htmlParent.children.remove(this);
        }
    }

    // ── Element Content Overloads ───────────────────────────────────

    /** {@inheritDoc} */
    @Override
    public Element setInnerHtml(Element node) {
        Objects.requireNonNull(node, "node");
        children.clear();
        textContent = null;
        innerHtml = null;
        children.add(node);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element appendHtml(Element node) {
        Objects.requireNonNull(node, "node");
        children.add(node);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element prependHtml(Element node) {
        Objects.requireNonNull(node, "node");
        children.add(0, node);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element insertBefore(Element node) {
        throw new UnsupportedOperationException(
                "insertBefore(Element) is not supported on detached elements");
    }

    /** {@inheritDoc} */
    @Override
    public Element insertAfter(Element node) {
        throw new UnsupportedOperationException(
                "insertAfter(Element) is not supported on detached elements");
    }

    // ═══════════════════════════════════════════════════════════════
    // STATE
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setVisible(boolean visible) {
        this.visible = visible;
        if (!visible) {
            styles.put("display", "none");
        } else {
            styles.remove("display");
        }
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isVisible() {
        return visible;
    }

    /** {@inheritDoc} */
    @Override
    public Element setDisabled(boolean disabled) {
        this.disabled = disabled;
        if (disabled) {
            booleanAttributes.add("disabled");
        } else {
            booleanAttributes.remove("disabled");
        }
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isDisabled() {
        return disabled;
    }

    // ═══════════════════════════════════════════════════════════════
    // FOCUS & ACTIONS (no-op on detached elements)
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} — No-op on detached elements. */
    @Override
    public Element focus() {
        return this;
    }

    /** {@inheritDoc} — No-op on detached elements. */
    @Override
    public Element blur() {
        return this;
    }

    /** {@inheritDoc} — No-op on detached elements. */
    @Override
    public Element click() {
        return this;
    }

    /** {@inheritDoc} — No-op on detached elements. */
    @Override
    public Element scrollIntoView() {
        return this;
    }

    // ═══════════════════════════════════════════════════════════════
    // IPC-ONLY METHODS (unsupported on detached elements)
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public DomRect getBoundingRect() {
        throw new UnsupportedOperationException("getBoundingRect() requires a live DOM element");
    }

    /** {@inheritDoc} */
    @Override
    public boolean exists() {
        // Detached elements don't exist in the DOM
        return false;
    }

    /** {@inheritDoc} */
    @Override
    public int count() {
        return 0;
    }

    /** {@inheritDoc} */
    @Override
    public Element find(String selector) {
        throw new UnsupportedOperationException("find() requires a live DOM element");
    }

    /** {@inheritDoc} */
    @Override
    public Element nth(int index) {
        throw new UnsupportedOperationException("nth() requires a live DOM element");
    }

    /** {@inheritDoc} */
    @Override
    public void forEach(Consumer<Element> action) {
        throw new UnsupportedOperationException("forEach() requires a live DOM element");
    }

    /** {@inheritDoc} */
    @Override
    public String selector() {
        // Return the data-jux-id selector that will be used after serialization
        return "[data-jux-id=\"" + juxId + "\"]";
    }

    /** {@inheritDoc} */
    @Override
    public String evaluate(String js) {
        throw new UnsupportedOperationException("evaluate() requires a live DOM element");
    }

    // ═══════════════════════════════════════════════════════════════
    // EVENTS (deferred binding)
    // ═══════════════════════════════════════════════════════════════

    /**
     * {@inheritDoc}
     *
     * <p>On detached elements, event handlers are stored as deferred bindings.
     * They are applied after the HTML is serialized and injected into the live
     * DOM. The element is identified by its auto-generated {@code data-jux-id}
     * attribute.</p>
     */
    @Override
    @SuppressWarnings("unchecked")
    public <T extends Event> EventRegistration addEventHandler(EventType<T> type,
                                                               EventHandler<? super T> handler) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(handler, "handler");
        var binding = new DeferredEventBinding(
                selector(),
                (EventType<? extends DomEvent>) type,
                (EventHandler<? super DomEvent>) handler
        );
        eventBindings.add(binding);
        // Return a registration that can remove the binding before serialization
        return () -> eventBindings.remove(binding);
    }

    /**
     * {@inheritDoc}
     *
     * <p>On detached elements, event filters behave identically to event handlers
     * since there is no capturing phase in the builder. The handler is stored as
     * a deferred binding.</p>
     */
    @Override
    @SuppressWarnings("unchecked")
    public <T extends Event> EventRegistration addEventFilter(EventType<T> type,
                                                              EventHandler<? super T> handler) {
        // In the builder, filters and handlers are equivalent — both deferred
        return addEventHandler(type, handler);
    }

    // ═══════════════════════════════════════════════════════════════
    // CHILDREN
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public String getJuxId() {
        return juxId;
    }

    /** {@inheritDoc} */
    @Override
    public Element getParent() {
        return parent;
    }

    /** {@inheritDoc} */
    @Override
    public ObservableList<Element> getChildren() {
        return children;
    }

    /** {@inheritDoc} */
    @Override
    public Element addChild(Element child) {
        Objects.requireNonNull(child, "child");
        if (child instanceof HtmlElement htmlChild) {
            htmlChild.parent = this;
        }
        children.add(child);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element removeChild(Element child) {
        Objects.requireNonNull(child, "child");
        if (child instanceof HtmlElement htmlChild) {
            htmlChild.parent = null;
        }
        children.remove(child);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element removeChildren(Element... children) {
        Objects.requireNonNull(children, "children");
        for (Element child : children) {
            removeChild(child);
        }
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element clearChildren() {
        for (Element child : new ArrayList<>(children)) {
            if (child instanceof HtmlElement htmlChild) {
                htmlChild.parent = null;
            }
        }
        children.clear();
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element addChildren(Element... children) {
        Objects.requireNonNull(children, "children");
        for (Element child : children) {
            addChild(child);
        }
        return this;
    }

    // ═══════════════════════════════════════════════════════════════
    // CASTING
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    @SuppressWarnings("unchecked")
    public <T extends Element> T as(Class<T> type) {
        Objects.requireNonNull(type, "type");
        if (type.isInstance(this)) {
            return type.cast(this);
        }
        throw new UnsupportedOperationException(
                "Detached elements do not support casting to " + type.getSimpleName());
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "HtmlElement[<%s>%s]".formatted(
                tagName, id != null ? "#" + id : "");
    }
}
