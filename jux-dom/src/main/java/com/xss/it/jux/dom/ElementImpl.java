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

import com.xss.it.jux.dom.html.DeferredEventBinding;
import com.xss.it.jux.dom.html.HtmlContentResult;
import com.xss.it.jux.dom.html.HtmlElement;
import com.xss.it.jux.dom.html.HtmlSerializer;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

import xss.it.jux.base.collections.JuxCollections;
import xss.it.jux.base.collections.ListChangeListener;
import xss.it.jux.base.collections.ObservableList;

import xss.it.jux.dom.DomRect;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.event.DomEvent;
import xss.it.jux.dom.event.Event;
import xss.it.jux.dom.event.EventHandler;
import xss.it.jux.dom.event.EventRegistration;
import xss.it.jux.dom.event.EventType;

/**
 * Primary implementation of {@link Element} -- a CSS-selector-based DOM proxy.
 *
 * <p>Write operations are fire-and-forget: the JS expression is passed to the
 * write evaluator ({@link Consumer Consumer&lt;String&gt;}) without blocking.
 * Read operations use the read evaluator ({@link Function Function&lt;String, String&gt;})
 * which blocks the calling virtual thread until the JS runtime responds.</p>
 *
 * <p>All write methods return {@code this} to support method chaining.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class ElementImpl implements Element {

    /**
     * The CSS selector identifying the target element(s) in the DOM.
     */
    private final String selector;

    /**
     * Fire-and-forget JS evaluator for write operations.
     */
    private final Consumer<String> writeEval;

    /**
     * Blocking JS evaluator for read operations.
     */
    private final Function<String, String> readEval;

    /**
     * Unique ID for this element in the Jux tracking system.
     */
    private final String juxId;

    /**
     * The per-document listener registry for event handler management.
     */
    private final ListenerRegistry listenerRegistry;

    /**
     * Observable children list — syncs to DOM on changes.
     */
    private ObservableList<Element> children;

    /**
     * Parent element reference, or null if no parent.
     */
    private Element parent;

    /**
     * Constructs a new {@code ElementImpl} for the given selector.
     *
     * @param selector         the CSS selector; must not be {@code null} or blank
     * @param writeEval        the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval         the blocking JS evaluator; must not be {@code null}
     * @param listenerRegistry the per-document listener registry; must not be {@code null}
     */
    ElementImpl(String selector, Consumer<String> writeEval, Function<String, String> readEval,
                ListenerRegistry listenerRegistry) {
        this.selector = Objects.requireNonNull(selector, "selector");
        this.writeEval = Objects.requireNonNull(writeEval, "writeEval");
        this.readEval = Objects.requireNonNull(readEval, "readEval");
        this.listenerRegistry = Objects.requireNonNull(listenerRegistry, "listenerRegistry");
        this.juxId = "jux-" + UUID.randomUUID().toString().substring(0, 8);
        if (selector.isBlank()) {
            throw new IllegalArgumentException("selector must not be blank");
        }
    }

    /**
     * Constructs a new {@code ElementImpl} for the given selector and jux ID.
     * Used by {@code DocumentImpl.createElement} to assign a specific jux ID.
     *
     * @param selector         the CSS selector; must not be {@code null} or blank
     * @param writeEval        the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval         the blocking JS evaluator; must not be {@code null}
     * @param juxId            the unique jux ID; must not be {@code null}
     * @param listenerRegistry the per-document listener registry; must not be {@code null}
     */
    ElementImpl(String selector, Consumer<String> writeEval, Function<String, String> readEval,
                String juxId, ListenerRegistry listenerRegistry) {
        this.selector = Objects.requireNonNull(selector, "selector");
        this.writeEval = Objects.requireNonNull(writeEval, "writeEval");
        this.readEval = Objects.requireNonNull(readEval, "readEval");
        this.juxId = Objects.requireNonNull(juxId, "juxId");
        this.listenerRegistry = Objects.requireNonNull(listenerRegistry, "listenerRegistry");
        if (selector.isBlank()) {
            throw new IllegalArgumentException("selector must not be blank");
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // INTERNAL HELPERS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Executes a write JS expression via fire-and-forget evaluator.
     *
     * @param jsScript the complete JS script to execute
     * @return this element for chaining
     */
    private Element write(String jsScript) {
        writeEval.accept(jsScript);
        return this;
    }

    /**
     * Reads a value using the blocking evaluator.
     *
     * @param jsExpr the JS expression to evaluate
     * @return the result string, or {@code null}
     */
    private String read(String jsExpr) {
        return readEval.apply(jsExpr);
    }

    /**
     * Reads a value, returning an empty string instead of {@code null}.
     *
     * @param jsExpr the JS expression to evaluate
     * @return the result string, never {@code null}
     */
    private String readNonNull(String jsExpr) {
        String v = read(jsExpr);
        return v != null ? v : "";
    }

    // ═══════════════════════════════════════════════════════════════
    // IDENTITY
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public String getTagName() {
        return readNonNull(JsExprBuilder.readTagName(selector));
    }

    /** {@inheritDoc} */
    @Override
    public String getId() {
        return readNonNull(JsExprBuilder.readId(selector));
    }

    /** {@inheritDoc} */
    @Override
    public Element setId(String id) {
        Objects.requireNonNull(id, "id");
        return write(JsExprBuilder.setId(selector, id));
    }

    // ═══════════════════════════════════════════════════════════════
    // ATTRIBUTES
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setAttribute(String name, String value) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");
        return write(JsExprBuilder.setAttribute(selector, name, value));
    }

    /** {@inheritDoc} */
    @Override
    public String getAttribute(String name) {
        Objects.requireNonNull(name, "name");
        return read(JsExprBuilder.readAttribute(selector, name));
    }

    /** {@inheritDoc} */
    @Override
    public Element removeAttribute(String name) {
        Objects.requireNonNull(name, "name");
        return write(JsExprBuilder.removeAttribute(selector, name));
    }

    /** {@inheritDoc} */
    @Override
    public boolean hasAttribute(String name) {
        Objects.requireNonNull(name, "name");
        return "true".equals(read(JsExprBuilder.readHasAttribute(selector, name)));
    }

    // ═══════════════════════════════════════════════════════════════
    // CSS CLASSES
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element addClass(String className) {
        Objects.requireNonNull(className, "className");
        return write(JsExprBuilder.addClass(selector, className));
    }

    /** {@inheritDoc} */
    @Override
    public Element removeClass(String className) {
        Objects.requireNonNull(className, "className");
        return write(JsExprBuilder.removeClass(selector, className));
    }

    /** {@inheritDoc} */
    @Override
    public Element toggleClass(String className) {
        Objects.requireNonNull(className, "className");
        return write(JsExprBuilder.toggleClass(selector, className));
    }

    /** {@inheritDoc} */
    @Override
    public boolean hasClass(String className) {
        Objects.requireNonNull(className, "className");
        return "true".equals(read(JsExprBuilder.readHasClass(selector, className)));
    }

    /** {@inheritDoc} */
    @Override
    public String getClassName() {
        return readNonNull(JsExprBuilder.readClassName(selector));
    }

    // ═══════════════════════════════════════════════════════════════
    // INLINE STYLES
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setStyle(String property, String value) {
        Objects.requireNonNull(property, "property");
        Objects.requireNonNull(value, "value");
        return write(JsExprBuilder.setStyle(selector, property, value));
    }

    /** {@inheritDoc} */
    @Override
    public String getStyle(String property) {
        Objects.requireNonNull(property, "property");
        return readNonNull(JsExprBuilder.readStyle(selector, property));
    }

    /** {@inheritDoc} */
    @Override
    public Element removeStyle(String property) {
        Objects.requireNonNull(property, "property");
        return write(JsExprBuilder.removeStyle(selector, property));
    }

    // ═══════════════════════════════════════════════════════════════
    // CONTENT
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setInnerHtml(String html) {
        Objects.requireNonNull(html, "html");
        return write(JsExprBuilder.setInnerHtml(selector, html));
    }

    /** {@inheritDoc} */
    @Override
    public String getInnerHtml() {
        return readNonNull(JsExprBuilder.readInnerHtml(selector));
    }

    /** {@inheritDoc} */
    @Override
    public Element setInnerText(String text) {
        Objects.requireNonNull(text, "text");
        return write(JsExprBuilder.setInnerText(selector, text));
    }

    /** {@inheritDoc} */
    @Override
    public String getInnerText() {
        return readNonNull(JsExprBuilder.readInnerText(selector));
    }

    /** {@inheritDoc} */
    @Override
    public Element setOuterHtml(String html) {
        Objects.requireNonNull(html, "html");
        return write(JsExprBuilder.setOuterHtml(selector, html));
    }

    /** {@inheritDoc} */
    @Override
    public String getOuterHtml() {
        return readNonNull(JsExprBuilder.readOuterHtml(selector));
    }

    // ═══════════════════════════════════════════════════════════════
    // ELEMENT CONTENT OVERLOADS (HtmlElement detection)
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setInnerHtml(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        write(JsExprBuilder.setInnerHtml(selector, result.html()));
        applyDeferredBindings(result.eventBindings());
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element appendHtml(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        write(JsExprBuilder.appendHtml(selector, result.html()));
        applyDeferredBindings(result.eventBindings());
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element prependHtml(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        write(JsExprBuilder.prependHtml(selector, result.html()));
        applyDeferredBindings(result.eventBindings());
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element insertBefore(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        write(JsExprBuilder.insertBefore(selector, result.html()));
        applyDeferredBindings(result.eventBindings());
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element insertAfter(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        write(JsExprBuilder.insertAfter(selector, result.html()));
        applyDeferredBindings(result.eventBindings());
        return this;
    }

    /**
     * Applies deferred event bindings from a serialized {@link HtmlElement} tree.
     * Each binding creates a live element proxy from the generated selector and
     * registers the event handler on it.
     *
     * @param bindings the deferred event bindings to apply
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void applyDeferredBindings(List<DeferredEventBinding> bindings) {
        for (DeferredEventBinding binding : bindings) {
            ElementImpl proxy = new ElementImpl(
                    binding.selector(), writeEval, readEval, listenerRegistry);
            proxy.addEventHandler(
                    (EventType) binding.eventType(),
                    (EventHandler) binding.handler()
            );
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // DOM MANIPULATION
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element appendHtml(String html) {
        Objects.requireNonNull(html, "html");
        return write(JsExprBuilder.appendHtml(selector, html));
    }

    /** {@inheritDoc} */
    @Override
    public Element prependHtml(String html) {
        Objects.requireNonNull(html, "html");
        return write(JsExprBuilder.prependHtml(selector, html));
    }

    /** {@inheritDoc} */
    @Override
    public Element insertBefore(String html) {
        Objects.requireNonNull(html, "html");
        return write(JsExprBuilder.insertBefore(selector, html));
    }

    /** {@inheritDoc} */
    @Override
    public Element insertAfter(String html) {
        Objects.requireNonNull(html, "html");
        return write(JsExprBuilder.insertAfter(selector, html));
    }

    /** {@inheritDoc} */
    @Override
    public void remove() {
        writeEval.accept(JsExprBuilder.remove(selector));
    }

    // ═══════════════════════════════════════════════════════════════
    // STATE
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setVisible(boolean visible) {
        return write(JsExprBuilder.setVisible(selector, visible));
    }

    /** {@inheritDoc} */
    @Override
    public boolean isVisible() {
        return "true".equals(read(JsExprBuilder.readVisible(selector)));
    }

    /** {@inheritDoc} */
    @Override
    public Element setDisabled(boolean disabled) {
        return write(JsExprBuilder.setDisabled(selector, disabled));
    }

    /** {@inheritDoc} */
    @Override
    public boolean isDisabled() {
        return "true".equals(read(JsExprBuilder.readDisabled(selector)));
    }

    // ═══════════════════════════════════════════════════════════════
    // FOCUS & ACTIONS
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element focus() {
        return write(JsExprBuilder.focus(selector));
    }

    /** {@inheritDoc} */
    @Override
    public Element blur() {
        return write(JsExprBuilder.blur(selector));
    }

    /** {@inheritDoc} */
    @Override
    public Element click() {
        return write(JsExprBuilder.click(selector));
    }

    /** {@inheritDoc} */
    @Override
    public Element scrollIntoView() {
        return write(JsExprBuilder.scrollIntoView(selector));
    }

    // ═══════════════════════════════════════════════════════════════
    // GEOMETRY
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public DomRect getBoundingRect() {
        String json = read(JsExprBuilder.readBoundingRect(selector));
        if (json == null) return DomRect.ZERO;
        return DomRectParser.parse(json);
    }

    // ═══════════════════════════════════════════════════════════════
    // QUERY
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public boolean exists() {
        return "true".equals(read(JsExprBuilder.readExists(selector)));
    }

    /** {@inheritDoc} */
    @Override
    public int count() {
        String v = read(JsExprBuilder.readCount(selector));
        if (v == null) return 0;
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // SELECTION
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element find(String childSelector) {
        Objects.requireNonNull(childSelector, "selector");
        return new ElementImpl(selector + " " + childSelector, writeEval, readEval, listenerRegistry);
    }

    /** {@inheritDoc} */
    @Override
    public Element nth(int index) {
        if (index < 0) throw new IndexOutOfBoundsException("index must be >= 0, got: " + index);
        return new NthElement(selector, index, writeEval, readEval, listenerRegistry);
    }

    /** {@inheritDoc} */
    @Override
    public void forEach(Consumer<Element> action) {
        Objects.requireNonNull(action, "action");
        int total = count();
        for (int i = 0; i < total; i++) {
            action.accept(nth(i));
        }
    }

    /** {@inheritDoc} */
    @Override
    public String selector() {
        return selector;
    }

    // ═══════════════════════════════════════════════════════════════
    // RAW JAVASCRIPT
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public String evaluate(String js) {
        Objects.requireNonNull(js, "js");
        return read(JsExprBuilder.readEvaluate(selector, js));
    }

    // ═══════════════════════════════════════════════════════════════
    // EVENTS
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    @SuppressWarnings("unchecked")
    public <T extends Event> EventRegistration addEventHandler(EventType<T> type,
                                                               EventHandler<? super T> handler) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(handler, "handler");
        String listenerId = listenerRegistry.register(selector,
                (EventType<? extends DomEvent>) type,
                (EventHandler<? super DomEvent>) handler);

        // Install in JS
        writeEval.accept("__jux_dom_on('%s','%s','%s')".formatted(
                listenerId, JsString.escape(selector), type.getName()));

        return () -> {
            listenerRegistry.unregister(listenerId);
            writeEval.accept("__jux_dom_off('%s')".formatted(listenerId));
        };
    }

    /** {@inheritDoc} */
    @Override
    @SuppressWarnings("unchecked")
    public <T extends Event> EventRegistration addEventFilter(EventType<T> type,
                                                              EventHandler<? super T> handler) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(handler, "handler");
        String listenerId = listenerRegistry.register(selector,
                (EventType<? extends DomEvent>) type,
                (EventHandler<? super DomEvent>) handler);

        // Install in JS with capture: true
        writeEval.accept("__jux_dom_on('%s','%s','%s',true)".formatted(
                listenerId, JsString.escape(selector), type.getName()));

        return () -> {
            listenerRegistry.unregister(listenerId);
            writeEval.accept("__jux_dom_off('%s')".formatted(listenerId));
        };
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

    /**
     * Sets the parent element reference. Package-private.
     *
     * @param p the parent element, or {@code null}
     */
    void setParent(Element p) {
        this.parent = p;
    }

    /**
     * Returns the selector to use when this element is a parent in appendChild JS.
     * If the element was created via createElement (selector starts with {@code [data-jux-id=}),
     * use the jux-id selector. Otherwise use the CSS selector.
     *
     * @return the selector string suitable for querySelector
     */
    private String selectorOrJuxId() {
        return selector.startsWith("[data-jux-id=")
                ? selector
                : selector;
    }

    /** {@inheritDoc} */
    @Override
    public ObservableList<Element> getChildren() {
        if (children == null) {
            children = JuxCollections.observableArrayList();
            children.addListener((ListChangeListener<Element>) change -> {
                while (change.next()) {
                    if (change.wasRemoved()) {
                        for (Element removed : change.getRemoved()) {
                            writeEval.accept(JsExprBuilder.removeChild(removed.getJuxId()));
                            if (removed instanceof ElementImpl impl) {
                                impl.setParent(null);
                            }
                        }
                    }
                    if (change.wasAdded()) {
                        for (Element added : change.getAddedSubList()) {
                            writeEval.accept(JsExprBuilder.appendChild(selectorOrJuxId(), added.getJuxId()));
                            if (added instanceof ElementImpl impl) {
                                impl.setParent(this);
                            }
                        }
                    }
                }
            });
        }
        return children;
    }

    /** {@inheritDoc} */
    @Override
    public Element addChild(Element child) {
        Objects.requireNonNull(child, "child");
        getChildren().add(child);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element removeChild(Element child) {
        Objects.requireNonNull(child, "child");
        getChildren().remove(child);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element removeChildren(Element... children) {
        Objects.requireNonNull(children, "children");
        for (Element child : children) {
            getChildren().remove(child);
        }
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element clearChildren() {
        getChildren().clear();
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element addChildren(Element... children) {
        Objects.requireNonNull(children, "children");
        getChildren().addAll(Arrays.asList(children));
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
        return (T) TypedElementFactory.create(type, selector, writeEval, readEval, juxId, listenerRegistry);
    }

    /**
     * Returns the fire-and-forget write evaluator.
     *
     * @return the write evaluator
     */
    Consumer<String> writeEval() {
        return writeEval;
    }

    /**
     * Returns the blocking read evaluator.
     *
     * @return the read evaluator
     */
    Function<String, String> readEval() {
        return readEval;
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "Element[%s]".formatted(selector);
    }
}
