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
 * An {@link Element} proxy targeting the nth match of a selector via
 * {@code querySelectorAll(selector)[n]}.
 *
 * <p>Write and read operations are scoped to a single element by index.
 * This class is returned by {@link ElementImpl#nth(int)}.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
final class NthElement implements Element {

    /**
     * The base CSS selector before index application.
     */
    private final String baseSelector;

    /**
     * The zero-based index into the querySelectorAll result.
     */
    private final int index;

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
     * Constructs a new {@code NthElement} proxy.
     *
     * @param baseSelector     the CSS selector; must not be {@code null}
     * @param index            the zero-based index
     * @param writeEval        the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval         the blocking JS evaluator; must not be {@code null}
     * @param listenerRegistry the per-document listener registry; must not be {@code null}
     */
    NthElement(String baseSelector, int index, Consumer<String> writeEval,
               Function<String, String> readEval, ListenerRegistry listenerRegistry) {
        this.baseSelector = Objects.requireNonNull(baseSelector, "baseSelector");
        this.index = index;
        this.writeEval = Objects.requireNonNull(writeEval, "writeEval");
        this.readEval = Objects.requireNonNull(readEval, "readEval");
        this.listenerRegistry = Objects.requireNonNull(listenerRegistry, "listenerRegistry");
        this.juxId = "jux-" + UUID.randomUUID().toString().substring(0, 8);
    }

    /**
     * Wraps a per-element JS statement to target the nth element.
     *
     * @param jsStatement the JS statement referencing {@code el}
     * @return this element for chaining
     */
    private Element write(String jsStatement) {
        String script = "(()=>{const el=document.querySelectorAll(%s)[%d];if(el){%s}})()"
                .formatted(JsString.quote(baseSelector), index, jsStatement);
        writeEval.accept(script);
        return this;
    }

    /**
     * Builds a read expression scoped to the nth element.
     *
     * @param expr the JS expression referencing {@code el}
     * @return the complete JS expression
     */
    private String readExpr(String expr) {
        return "(()=>{const el=document.querySelectorAll(%s)[%d];if(!el)return null;return %s;})()"
                .formatted(JsString.quote(baseSelector), index, expr);
    }

    /**
     * Reads a value from the nth element.
     *
     * @param expr the JS expression referencing {@code el}
     * @return the result string, or {@code null}
     */
    private String read(String expr) {
        return readEval.apply(readExpr(expr));
    }

    /**
     * Reads a value, returning an empty string instead of {@code null}.
     *
     * @param expr the JS expression referencing {@code el}
     * @return the result string, never {@code null}
     */
    private String readNonNull(String expr) {
        String v = read(expr);
        return v != null ? v : "";
    }

    // ═══════════════════════════════════════════════════════════════
    // IDENTITY
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public String getTagName() {
        return readNonNull("el.tagName??''");
    }

    /** {@inheritDoc} */
    @Override
    public String getId() {
        return readNonNull("el.id??''");
    }

    /** {@inheritDoc} */
    @Override
    public Element setId(String id) {
        Objects.requireNonNull(id, "id");
        return write("el.id=%s".formatted(JsString.quote(id)));
    }

    // ═══════════════════════════════════════════════════════════════
    // ATTRIBUTES
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setAttribute(String name, String value) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");
        return write("el.setAttribute(%s,%s)".formatted(JsString.quote(name), JsString.quote(value)));
    }

    /** {@inheritDoc} */
    @Override
    public String getAttribute(String name) {
        Objects.requireNonNull(name, "name");
        return read("el.getAttribute(%s)".formatted(JsString.quote(name)));
    }

    /** {@inheritDoc} */
    @Override
    public Element removeAttribute(String name) {
        Objects.requireNonNull(name, "name");
        return write("el.removeAttribute(%s)".formatted(JsString.quote(name)));
    }

    /** {@inheritDoc} */
    @Override
    public boolean hasAttribute(String name) {
        Objects.requireNonNull(name, "name");
        return "true".equals(read("el.hasAttribute(%s)".formatted(JsString.quote(name))));
    }

    // ═══════════════════════════════════════════════════════════════
    // CSS CLASSES
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element addClass(String className) {
        Objects.requireNonNull(className, "className");
        return write("el.classList.add(%s)".formatted(JsString.quote(className)));
    }

    /** {@inheritDoc} */
    @Override
    public Element removeClass(String className) {
        Objects.requireNonNull(className, "className");
        return write("el.classList.remove(%s)".formatted(JsString.quote(className)));
    }

    /** {@inheritDoc} */
    @Override
    public Element toggleClass(String className) {
        Objects.requireNonNull(className, "className");
        return write("el.classList.toggle(%s)".formatted(JsString.quote(className)));
    }

    /** {@inheritDoc} */
    @Override
    public boolean hasClass(String className) {
        Objects.requireNonNull(className, "className");
        return "true".equals(read("el.classList.contains(%s)".formatted(JsString.quote(className))));
    }

    /** {@inheritDoc} */
    @Override
    public String getClassName() {
        return readNonNull("el.className??''");
    }

    // ═══════════════════════════════════════════════════════════════
    // INLINE STYLES
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setStyle(String property, String value) {
        Objects.requireNonNull(property, "property");
        Objects.requireNonNull(value, "value");
        return write("el.style.setProperty(%s,%s)".formatted(JsString.quote(property), JsString.quote(value)));
    }

    /** {@inheritDoc} */
    @Override
    public String getStyle(String property) {
        Objects.requireNonNull(property, "property");
        return readNonNull("el.style.getPropertyValue(%s)".formatted(JsString.quote(property)));
    }

    /** {@inheritDoc} */
    @Override
    public Element removeStyle(String property) {
        Objects.requireNonNull(property, "property");
        return write("el.style.removeProperty(%s)".formatted(JsString.quote(property)));
    }

    // ═══════════════════════════════════════════════════════════════
    // CONTENT
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setInnerHtml(String html) {
        Objects.requireNonNull(html, "html");
        return write("el.innerHTML=%s".formatted(JsString.quote(html)));
    }

    /** {@inheritDoc} */
    @Override
    public String getInnerHtml() {
        return readNonNull("el.innerHTML??''");
    }

    /** {@inheritDoc} */
    @Override
    public Element setInnerText(String text) {
        Objects.requireNonNull(text, "text");
        return write("el.innerText=%s".formatted(JsString.quote(text)));
    }

    /** {@inheritDoc} */
    @Override
    public String getInnerText() {
        return readNonNull("el.innerText??''");
    }

    /** {@inheritDoc} */
    @Override
    public Element setOuterHtml(String html) {
        Objects.requireNonNull(html, "html");
        return write("el.outerHTML=%s".formatted(JsString.quote(html)));
    }

    /** {@inheritDoc} */
    @Override
    public String getOuterHtml() {
        return readNonNull("el.outerHTML??''");
    }

    // ═══════════════════════════════════════════════════════════════
    // DOM MANIPULATION
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element appendHtml(String html) {
        Objects.requireNonNull(html, "html");
        return write("el.insertAdjacentHTML('beforeend',%s)".formatted(JsString.quote(html)));
    }

    /** {@inheritDoc} */
    @Override
    public Element prependHtml(String html) {
        Objects.requireNonNull(html, "html");
        return write("el.insertAdjacentHTML('afterbegin',%s)".formatted(JsString.quote(html)));
    }

    /** {@inheritDoc} */
    @Override
    public Element insertBefore(String html) {
        Objects.requireNonNull(html, "html");
        return write("el.insertAdjacentHTML('beforebegin',%s)".formatted(JsString.quote(html)));
    }

    /** {@inheritDoc} */
    @Override
    public Element insertAfter(String html) {
        Objects.requireNonNull(html, "html");
        return write("el.insertAdjacentHTML('afterend',%s)".formatted(JsString.quote(html)));
    }

    /** {@inheritDoc} */
    @Override
    public void remove() {
        writeEval.accept("(()=>{const el=document.querySelectorAll(%s)[%d];if(el){el.remove()}})()"
                .formatted(JsString.quote(baseSelector), index));
    }

    // ═══════════════════════════════════════════════════════════════
    // ELEMENT CONTENT OVERLOADS (HtmlElement support)
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element setInnerHtml(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        write("el.innerHTML=%s".formatted(JsString.quote(result.html())));
        applyDeferredBindings(result);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element appendHtml(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        write("el.insertAdjacentHTML('beforeend',%s)".formatted(JsString.quote(result.html())));
        applyDeferredBindings(result);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element prependHtml(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        write("el.insertAdjacentHTML('afterbegin',%s)".formatted(JsString.quote(result.html())));
        applyDeferredBindings(result);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element insertBefore(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        write("el.insertAdjacentHTML('beforebegin',%s)".formatted(JsString.quote(result.html())));
        applyDeferredBindings(result);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Element insertAfter(Element node) {
        Objects.requireNonNull(node, "node");
        HtmlContentResult result = HtmlSerializer.serialize(node);
        write("el.insertAdjacentHTML('afterend',%s)".formatted(JsString.quote(result.html())));
        applyDeferredBindings(result);
        return this;
    }

    /**
     * Applies deferred event bindings from a serialized HtmlElement tree.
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
        return visible
                ? write("el.style.removeProperty('display')")
                : write("el.style.setProperty('display','none')");
    }

    /** {@inheritDoc} */
    @Override
    public boolean isVisible() {
        return "true".equals(read("el.style.display!=='none'"));
    }

    /** {@inheritDoc} */
    @Override
    public Element setDisabled(boolean disabled) {
        return write("el.disabled=%s".formatted(disabled));
    }

    /** {@inheritDoc} */
    @Override
    public boolean isDisabled() {
        return "true".equals(read("!!el.disabled"));
    }

    // ═══════════════════════════════════════════════════════════════
    // FOCUS & ACTIONS
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element focus() {
        return write("el.focus()");
    }

    /** {@inheritDoc} */
    @Override
    public Element blur() {
        return write("el.blur()");
    }

    /** {@inheritDoc} */
    @Override
    public Element click() {
        return write("el.click()");
    }

    /** {@inheritDoc} */
    @Override
    public Element scrollIntoView() {
        return write("el.scrollIntoView({behavior:'smooth',block:'start'})");
    }

    // ═══════════════════════════════════════════════════════════════
    // GEOMETRY
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public DomRect getBoundingRect() {
        String json = read(
                "JSON.stringify((()=>{const r=el.getBoundingClientRect();" +
                "return {x:r.x,y:r.y,width:r.width,height:r.height," +
                "top:r.top,right:r.right,bottom:r.bottom,left:r.left};})())");
        if (json == null) return DomRect.ZERO;
        return DomRectParser.parse(json);
    }

    // ═══════════════════════════════════════════════════════════════
    // QUERY
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public boolean exists() {
        return "true".equals(readEval.apply(
                "document.querySelectorAll(%s).length>%d".formatted(
                        JsString.quote(baseSelector), index)));
    }

    /** {@inheritDoc} */
    @Override
    public int count() {
        return exists() ? 1 : 0;
    }

    // ═══════════════════════════════════════════════════════════════
    // SELECTION
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element find(String childSelector) {
        Objects.requireNonNull(childSelector, "selector");
        return new ElementImpl(
                baseSelector + ":nth-child(" + (index + 1) + ") " + childSelector,
                writeEval, readEval, listenerRegistry);
    }

    /** {@inheritDoc} */
    @Override
    public Element nth(int n) {
        if (n != 0) throw new IndexOutOfBoundsException(
                "nth() on an already-nth element only supports n=0");
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public void forEach(Consumer<Element> action) {
        Objects.requireNonNull(action, "action");
        if (exists()) action.accept(this);
    }

    /** {@inheritDoc} */
    @Override
    public String selector() {
        return baseSelector + "[" + index + "]";
    }

    // ═══════════════════════════════════════════════════════════════
    // RAW JAVASCRIPT
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public String evaluate(String js) {
        Objects.requireNonNull(js, "js");
        return read(js);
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
        String listenerId = listenerRegistry.register(baseSelector,
                (EventType<? extends DomEvent>) type,
                (EventHandler<? super DomEvent>) handler);

        writeEval.accept("__jux_dom_on('%s','%s','%s')".formatted(
                listenerId, JsString.escape(baseSelector), type.getName()));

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
        String listenerId = listenerRegistry.register(baseSelector,
                (EventType<? extends DomEvent>) type,
                (EventHandler<? super DomEvent>) handler);

        writeEval.accept("__jux_dom_on('%s','%s','%s',true)".formatted(
                listenerId, JsString.escape(baseSelector), type.getName()));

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
                            writeEval.accept(JsExprBuilder.removeChild(removed.getJuxId()));
                        }
                    }
                    if (change.wasAdded()) {
                        for (Element added : change.getAddedSubList()) {
                            writeEval.accept(JsExprBuilder.appendChild(selector(), added.getJuxId()));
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
        if (type == Element.class || type.isInstance(this)) {
            return type.cast(this);
        }
        throw new UnsupportedOperationException(
                "Typed element casting via as(" + type.getSimpleName() + ".class) is not supported " +
                "on nth-indexed elements. Use document.byId() or document.querySelector() instead.");
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "Element[%s[%d]]".formatted(baseSelector, index);
    }
}
