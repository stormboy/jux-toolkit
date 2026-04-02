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
import com.xss.it.jux.dom.html.HtmlSerializer;

import java.util.Arrays;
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
 * An {@link Element} proxy that queues write operations into a
 * {@link DomWriteQueue} instead of executing them immediately.
 *
 * <p>Read operations still go through the blocking read evaluator
 * directly, since they need an immediate result.</p>
 *
 * <p>Event listener management is also live (not batched), since
 * the JS-side event installation must happen immediately.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
final class TransactionalElement implements Element {

    /**
     * The CSS selector identifying the target element(s).
     */
    private final String selector;

    /**
     * Fire-and-forget JS evaluator for live (non-batched) operations.
     */
    private final Consumer<String> writeEval;

    /**
     * Blocking JS evaluator for read operations.
     */
    private final Function<String, String> readEval;

    /**
     * The write queue that batches mutations.
     */
    private final DomWriteQueue queue;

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
     * Constructs a new {@code TransactionalElement}.
     *
     * @param selector         the CSS selector; must not be {@code null}
     * @param writeEval        the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval         the blocking JS evaluator; must not be {@code null}
     * @param queue            the write queue for batching; must not be {@code null}
     * @param listenerRegistry the per-document listener registry; must not be {@code null}
     */
    TransactionalElement(String selector, Consumer<String> writeEval,
                         Function<String, String> readEval, DomWriteQueue queue,
                         ListenerRegistry listenerRegistry) {
        this.selector = Objects.requireNonNull(selector, "selector");
        this.writeEval = Objects.requireNonNull(writeEval, "writeEval");
        this.readEval = Objects.requireNonNull(readEval, "readEval");
        this.queue = Objects.requireNonNull(queue, "queue");
        this.listenerRegistry = Objects.requireNonNull(listenerRegistry, "listenerRegistry");
        this.juxId = "jux-" + UUID.randomUUID().toString().substring(0, 8);
    }

    /**
     * Enqueues a write JS expression into the batch queue.
     *
     * @param jsScript the complete JS script to enqueue
     * @return this element for chaining
     */
    private Element enqueue(String jsScript) {
        queue.enqueue(jsScript);
        return this;
    }

    /**
     * Builds a write-all script targeting querySelectorAll for the given statement.
     *
     * @param jsStatement the per-element JS statement using {@code el}
     * @return the complete write script
     */
    private String writeAllScript(String jsStatement) {
        return "document.querySelectorAll(%s).forEach(el=>{%s})"
                .formatted(JsString.quote(selector), jsStatement);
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
        return enqueue(JsExprBuilder.setId(selector, id));
    }

    // ═══════════════════════════════════════════════════════════════
    // ATTRIBUTES
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setAttribute(String name, String value) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");
        return enqueue(JsExprBuilder.setAttribute(selector, name, value));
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
        return enqueue(JsExprBuilder.removeAttribute(selector, name));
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
        return enqueue(JsExprBuilder.addClass(selector, className));
    }

    /** {@inheritDoc} */
    @Override
    public Element removeClass(String className) {
        Objects.requireNonNull(className, "className");
        return enqueue(JsExprBuilder.removeClass(selector, className));
    }

    /** {@inheritDoc} */
    @Override
    public Element toggleClass(String className) {
        Objects.requireNonNull(className, "className");
        return enqueue(JsExprBuilder.toggleClass(selector, className));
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
        return enqueue(JsExprBuilder.setStyle(selector, property, value));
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
        return enqueue(JsExprBuilder.removeStyle(selector, property));
    }

    // ═══════════════════════════════════════════════════════════════
    // CONTENT
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setInnerHtml(String html) {
        Objects.requireNonNull(html, "html");
        return enqueue(JsExprBuilder.setInnerHtml(selector, html));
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
        return enqueue(JsExprBuilder.setInnerText(selector, text));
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
        return enqueue(JsExprBuilder.setOuterHtml(selector, html));
    }

    /** {@inheritDoc} */
    @Override
    public String getOuterHtml() {
        return readNonNull(JsExprBuilder.readOuterHtml(selector));
    }

    // ═══════════════════════════════════════════════════════════════
    // DOM MANIPULATION
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element appendHtml(String html) {
        Objects.requireNonNull(html, "html");
        return enqueue(JsExprBuilder.appendHtml(selector, html));
    }

    /** {@inheritDoc} */
    @Override
    public Element prependHtml(String html) {
        Objects.requireNonNull(html, "html");
        return enqueue(JsExprBuilder.prependHtml(selector, html));
    }

    /** {@inheritDoc} */
    @Override
    public Element insertBefore(String html) {
        Objects.requireNonNull(html, "html");
        return enqueue(JsExprBuilder.insertBefore(selector, html));
    }

    /** {@inheritDoc} */
    @Override
    public Element insertAfter(String html) {
        Objects.requireNonNull(html, "html");
        return enqueue(JsExprBuilder.insertAfter(selector, html));
    }

    /** {@inheritDoc} */
    @Override
    public void remove() {
        queue.enqueue(JsExprBuilder.remove(selector));
    }

    // ═══════════════════════════════════════════════════════════════
    // ELEMENT CONTENT OVERLOADS (HtmlElement support)
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setInnerHtml(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        enqueue(JsExprBuilder.setInnerHtml(selector, result.html()));
        applyDeferredBindings(result);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element appendHtml(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        enqueue(JsExprBuilder.appendHtml(selector, result.html()));
        applyDeferredBindings(result);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element prependHtml(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        enqueue(JsExprBuilder.prependHtml(selector, result.html()));
        applyDeferredBindings(result);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element insertBefore(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        enqueue(JsExprBuilder.insertBefore(selector, result.html()));
        applyDeferredBindings(result);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element insertAfter(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        enqueue(JsExprBuilder.insertAfter(selector, result.html()));
        applyDeferredBindings(result);
        return this;
    }

    /**
     * Applies deferred event bindings immediately (events are not batched).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void applyDeferredBindings(HtmlContentResult result) {
        for (DeferredEventBinding binding : result.eventBindings()) {
            ElementImpl proxy = new ElementImpl(
                    binding.selector(), writeEval, readEval, listenerRegistry);
            proxy.addEventHandler(
                    (EventType) binding.eventType(),
                    (EventHandler) binding.handler()
            );
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // STATE
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setVisible(boolean visible) {
        return enqueue(JsExprBuilder.setVisible(selector, visible));
    }

    /** {@inheritDoc} */
    @Override
    public boolean isVisible() {
        return "true".equals(read(JsExprBuilder.readVisible(selector)));
    }

    /** {@inheritDoc} */
    @Override
    public Element setDisabled(boolean disabled) {
        return enqueue(JsExprBuilder.setDisabled(selector, disabled));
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
        return enqueue(JsExprBuilder.focus(selector));
    }

    /** {@inheritDoc} */
    @Override
    public Element blur() {
        return enqueue(JsExprBuilder.blur(selector));
    }

    /** {@inheritDoc} */
    @Override
    public Element click() {
        return enqueue(JsExprBuilder.click(selector));
    }

    /** {@inheritDoc} */
    @Override
    public Element scrollIntoView() {
        return enqueue(JsExprBuilder.scrollIntoView(selector));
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
        return new TransactionalElement(selector + " " + childSelector, writeEval, readEval, queue, listenerRegistry);
    }

    /** {@inheritDoc} */
    @Override
    public Element nth(int index) {
        if (index < 0) throw new IndexOutOfBoundsException("index must be >= 0");
        return new TransactionalElement(
                selector + ":nth-child(" + (index + 1) + ")", writeEval, readEval, queue, listenerRegistry);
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
    // EVENTS (live, not batched)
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

    /** {@inheritDoc} */
    @Override
    public ObservableList<Element> getChildren() {
        if (children == null) {
            children = JuxCollections.observableArrayList();
            children.addListener((ListChangeListener<Element>) change -> {
                while (change.next()) {
                    if (change.wasRemoved()) {
                        for (Element removed : change.getRemoved()) {
                            queue.enqueue(JsExprBuilder.removeChild(removed.getJuxId()));
                        }
                    }
                    if (change.wasAdded()) {
                        for (Element added : change.getAddedSubList()) {
                            queue.enqueue(JsExprBuilder.appendChild(selector, added.getJuxId()));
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

    /**
     * Returns this transactional element cast to the requested type. Typed element
     * interfaces (e.g. {@code InputElement}, {@code SelectElement}) are not fully
     * supported within transactions — the returned object is still a
     * {@code TransactionalElement}. For typed access, use the element obtained
     * directly from {@code document.getElementById()} instead.
     *
     * @param type the target type class
     * @param <T>  the target type
     * @return this element, cast to {@code T}
     */
    @Override
    @SuppressWarnings("unchecked")
    public <T extends Element> T as(Class<T> type) {
        Objects.requireNonNull(type, "type");
        return (T) this;
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "TransactionalElement[%s]".formatted(selector);
    }
}
