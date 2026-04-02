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

package xss.it.jux.dom;

import xss.it.jux.base.collections.ObservableList;
import xss.it.jux.dom.event.DomEvent;
import xss.it.jux.dom.event.DragEvent;
import xss.it.jux.dom.event.Event;
import xss.it.jux.dom.event.EventHandler;
import xss.it.jux.dom.event.EventRegistration;
import xss.it.jux.dom.event.EventType;
import xss.it.jux.dom.event.FocusEvent;
import xss.it.jux.dom.event.InputEvent;
import xss.it.jux.dom.event.KeyEvent;
import xss.it.jux.dom.event.MouseEvent;
import xss.it.jux.dom.event.ScrollEvent;

import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * The base interface for all DOM elements in the Jux framework.
 *
 * <p>{@code Element} provides a comprehensive, fluent API for interacting with
 * HTML elements from Java code. It covers identity, attributes, CSS classes,
 * inline styles, content manipulation, DOM tree operations, visibility and
 * disabled state, focus management, geometry queries, element selection,
 * raw JavaScript evaluation, and event handling.</p>
 *
 * <p>All write methods return {@code Element} to support fluent chaining:</p>
 * <pre>{@code
 *   element.setId("hero")
 *          .addClass("active")
 *          .setStyle("color", "red")
 *          .setInnerText("Hello");
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface Element {

    // ── Identity ─────────────────────────────────────────────────────────

    /**
     * Returns the tag name of this element (e.g. {@code "DIV"}, {@code "SPAN"}).
     *
     * @return the uppercase tag name
     */
    String getTagName();

    /**
     * Returns the {@code id} attribute of this element, or an empty string
     * if no id has been set.
     *
     * @return the element id
     */
    String getId();

    /**
     * Sets the {@code id} attribute of this element.
     *
     * @param id the id value to assign; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element setId(String id);

    // ── Attributes ───────────────────────────────────────────────────────

    /**
     * Sets an attribute on this element, creating it if it does not already exist.
     *
     * @param name  the attribute name; must not be {@code null}
     * @param value the attribute value; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element setAttribute(String name, String value);

    /**
     * Returns the value of the specified attribute, or {@code null} if the
     * attribute is not present.
     *
     * @param name the attribute name; must not be {@code null}
     * @return the attribute value, or {@code null}
     */
    String getAttribute(String name);

    /**
     * Removes the specified attribute from this element.
     *
     * @param name the attribute name to remove; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element removeAttribute(String name);

    /**
     * Checks whether this element has the specified attribute.
     *
     * @param name the attribute name to check; must not be {@code null}
     * @return {@code true} if the attribute exists
     */
    boolean hasAttribute(String name);

    // ── CSS Classes ──────────────────────────────────────────────────────

    /**
     * Adds a CSS class to this element's class list. If the class is already
     * present, this method has no effect.
     *
     * @param className the CSS class name to add; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element addClass(String className);

    /**
     * Removes a CSS class from this element's class list. If the class is not
     * present, this method has no effect.
     *
     * @param className the CSS class name to remove; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element removeClass(String className);

    /**
     * Toggles a CSS class on this element. If the class is present it is removed;
     * if absent it is added.
     *
     * @param className the CSS class name to toggle; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element toggleClass(String className);

    /**
     * Checks whether this element has the specified CSS class.
     *
     * @param className the CSS class name to check; must not be {@code null}
     * @return {@code true} if the element has the class
     */
    boolean hasClass(String className);

    /**
     * Returns the full {@code className} string of this element, which is a
     * space-separated list of all CSS classes.
     *
     * @return the class name string, or an empty string if no classes are set
     */
    String getClassName();

    // ── Inline Styles ────────────────────────────────────────────────────

    /**
     * Sets an inline style property on this element.
     *
     * @param property the CSS property name (e.g. {@code "color"}, {@code "font-size"})
     * @param value    the CSS value to assign
     * @return this element for fluent chaining
     */
    Element setStyle(String property, String value);

    /**
     * Returns the value of the specified inline style property, or an empty
     * string if the property is not set.
     *
     * @param property the CSS property name
     * @return the property value, or an empty string
     */
    String getStyle(String property);

    /**
     * Removes an inline style property from this element.
     *
     * @param property the CSS property name to remove
     * @return this element for fluent chaining
     */
    Element removeStyle(String property);

    // ── Content ──────────────────────────────────────────────────────────

    /**
     * Sets the inner HTML content of this element, replacing any existing children.
     *
     * @param html the HTML string to set as this element's content
     * @return this element for fluent chaining
     */
    Element setInnerHtml(String html);

    /**
     * Returns the inner HTML content of this element.
     *
     * @return the inner HTML string
     */
    String getInnerHtml();

    /**
     * Sets the text content of this element, escaping any HTML.
     *
     * @param text the plain text to set as this element's content
     * @return this element for fluent chaining
     */
    Element setInnerText(String text);

    /**
     * Returns the text content of this element, with all HTML tags stripped.
     *
     * @return the inner text
     */
    String getInnerText();

    /**
     * Sets the outer HTML of this element, replacing the element itself in the DOM.
     *
     * @param html the HTML string that will replace this element
     * @return this element for fluent chaining
     */
    Element setOuterHtml(String html);

    /**
     * Returns the outer HTML of this element, including the element's own tag.
     *
     * @return the outer HTML string
     */
    String getOuterHtml();

    // ── DOM Manipulation ─────────────────────────────────────────────────

    /**
     * Appends an HTML fragment as the last child of this element.
     *
     * @param html the HTML to append
     * @return this element for fluent chaining
     */
    Element appendHtml(String html);

    /**
     * Prepends an HTML fragment as the first child of this element.
     *
     * @param html the HTML to prepend
     * @return this element for fluent chaining
     */
    Element prependHtml(String html);

    /**
     * Inserts an HTML fragment immediately before this element in the DOM.
     *
     * @param html the HTML to insert before this element
     * @return this element for fluent chaining
     */
    Element insertBefore(String html);

    /**
     * Inserts an HTML fragment immediately after this element in the DOM.
     *
     * @param html the HTML to insert after this element
     * @return this element for fluent chaining
     */
    Element insertAfter(String html);

    /**
     * Removes this element from the DOM tree.
     */
    void remove();

    // ── State ────────────────────────────────────────────────────────────

    /**
     * Sets the visibility of this element. When {@code false}, the element
     * is hidden (e.g. via {@code display: none}).
     *
     * @param visible {@code true} to show, {@code false} to hide
     * @return this element for fluent chaining
     */
    Element setVisible(boolean visible);

    /**
     * Returns whether this element is currently visible.
     *
     * @return {@code true} if the element is visible
     */
    boolean isVisible();

    /**
     * Sets the disabled state of this element.
     *
     * @param disabled {@code true} to disable, {@code false} to enable
     * @return this element for fluent chaining
     */
    Element setDisabled(boolean disabled);

    /**
     * Returns whether this element is currently disabled.
     *
     * @return {@code true} if the element is disabled
     */
    boolean isDisabled();

    // ── Focus & Actions ──────────────────────────────────────────────────

    /**
     * Gives keyboard focus to this element.
     *
     * @return this element for fluent chaining
     */
    Element focus();

    /**
     * Removes keyboard focus from this element.
     *
     * @return this element for fluent chaining
     */
    Element blur();

    /**
     * Simulates a click on this element.
     *
     * @return this element for fluent chaining
     */
    Element click();

    /**
     * Scrolls the viewport so that this element is visible.
     *
     * @return this element for fluent chaining
     */
    Element scrollIntoView();

    // ── Geometry ─────────────────────────────────────────────────────────

    /**
     * Returns the bounding rectangle of this element relative to the viewport.
     *
     * @return a {@link DomRect} describing this element's position and size
     */
    DomRect getBoundingRect();

    // ── Query ────────────────────────────────────────────────────────────

    /**
     * Checks whether this element currently exists in the DOM.
     *
     * @return {@code true} if the element is present in the document
     */
    boolean exists();

    /**
     * Returns the number of elements matched by this element's underlying selector.
     *
     * @return the match count, or {@code 1} if this element was obtained by id
     */
    int count();

    // ── Selection ────────────────────────────────────────────────────────

    /**
     * Finds descendant elements matching the given CSS selector, scoped to
     * this element.
     *
     * @param selector the CSS selector to match against
     * @return a new {@code Element} representing the matched set
     */
    Element find(String selector);

    /**
     * Selects the nth element (zero-based) from the matched set of this element.
     *
     * @param index the zero-based index
     * @return a new {@code Element} representing the selected element
     */
    Element nth(int index);

    /**
     * Iterates over each element in the matched set, invoking the given consumer.
     *
     * @param action the action to perform on each element
     */
    void forEach(Consumer<Element> action);

    /**
     * Returns the CSS selector string associated with this element.
     *
     * @return the selector, or a generated unique selector
     */
    String selector();

    // ── Raw JavaScript ───────────────────────────────────────────────────

    /**
     * Evaluates an arbitrary JavaScript expression in the context of this element.
     * Within the script, the token {@code $el} refers to this DOM element.
     *
     * @param js the JavaScript code to evaluate
     * @return the string result of the evaluation, or {@code null}
     */
    String evaluate(String js);

    // ── Events ───────────────────────────────────────────────────────────

    /**
     * Registers an event handler that is invoked during the bubbling phase.
     *
     * @param <T>     the event class
     * @param type    the event type to listen for
     * @param handler the handler to invoke when the event fires
     * @return an {@link EventRegistration} that can be used to remove the handler
     */
    <T extends Event> EventRegistration addEventHandler(EventType<T> type, EventHandler<? super T> handler);

    /**
     * Registers an event filter that is invoked during the capturing phase.
     *
     * @param <T>     the event class
     * @param type    the event type to listen for
     * @param handler the handler to invoke during the capture phase
     * @return an {@link EventRegistration} that can be used to remove the filter
     */
    <T extends Event> EventRegistration addEventFilter(EventType<T> type, EventHandler<? super T> handler);

    // ── Children ────────────────────────────────────────────────────────

    /**
     * Adds a child element to this element. The child appears immediately
     * in the webview as the last child of this element.
     *
     * @param child the element to append; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element addChild(Element child);

    /**
     * Removes a child element from this element. The child disappears
     * immediately from the webview.
     *
     * @param child the element to remove; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element removeChild(Element child);

    /**
     * Removes multiple child elements from this element.
     * All children disappear immediately from the webview.
     *
     * @param children the elements to remove; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element removeChildren(Element... children);

    /**
     * Removes all child elements from this element.
     * The webview is updated immediately.
     *
     * @return this element for fluent chaining
     */
    Element clearChildren();

    /**
     * Adds multiple child elements to this element. All children appear
     * immediately in the webview in order.
     *
     * @param children the elements to append; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element addChildren(Element... children);

    /**
     * Returns the observable list of children of this element.
     *
     * <p>Modifying this list (add, remove, clear, set) automatically
     * syncs the changes to the DOM in the webview. A {@link xss.it.jux.base.collections.ListChangeListener}
     * can be registered to react to child changes:</p>
     * <pre>{@code
     * element.getChildren().addListener(change -> {
     *     while (change.next()) {
     *         if (change.wasAdded()) System.out.println("Added children");
     *     }
     * });
     * element.getChildren().add(newChild);
     * }</pre>
     *
     * @return the ObservableList list of child elements
     */
    ObservableList<Element> getChildren();

    /**
     * Returns the parent element of this element, or {@code null} if this
     * element has no parent (e.g. it was just created and not yet added).
     *
     * @return the parent element, or {@code null}
     */
    Element getParent();

    /**
     * Returns the unique Jux ID assigned to this element for DOM tracking.
     * This is stored as a {@code data-jux-id} attribute on the DOM node.
     *
     * @return the unique jux ID string
     */
    String getJuxId();

    // ── Casting ──────────────────────────────────────────────────────────

    /**
     * Casts this element to a more specific element interface (e.g.
     * {@link Input}, {@link Image}).
     *
     * @param <T>  the target element type
     * @param type the class to cast to
     * @return this element viewed as the requested type
     * @throws ClassCastException if the element cannot be cast to the given type
     */
    <T extends Element> T as(Class<T> type);

    // ── Convenience Builders ────────────────────────────────────────

    /**
     * Shorthand for {@link #setId(String)}. Sets the {@code id} attribute and
     * returns this element for fluent chaining.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("div").id("hero-banner").text("Welcome!");
     * }</pre>
     *
     * @param id the id value to assign; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element id(String id) {
        return setId(id);
    }

    /**
     * Adds one or more CSS classes to this element at once.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("div").className("card", "shadow", "rounded");
     * }</pre>
     *
     * @param classNames one or more CSS class names to add; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element className(String... classNames) {
        Objects.requireNonNull(classNames, "classNames");
        for (String cls : classNames) {
            addClass(cls);
        }
        return this;
    }

    /**
     * Shorthand for {@link #setAttribute(String, String)}. Sets an attribute
     * on this element and returns it for fluent chaining.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("input").attr("type", "email").attr("placeholder", "Enter email");
     * }</pre>
     *
     * @param name  the attribute name; must not be {@code null}
     * @param value the attribute value; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element attr(String name, String value) {
        return setAttribute(name, value);
    }

    /**
     * Sets a boolean HTML attribute on this element. Boolean attributes are
     * rendered without a value (e.g. {@code <input disabled>}). Calling this
     * is equivalent to {@code setAttribute(name, "")}.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("input").attr("type", "email").boolAttr("required").boolAttr("autofocus");
     * }</pre>
     *
     * @param name the boolean attribute name (e.g. "disabled", "required", "checked",
     *             "autofocus", "readonly", "multiple", "selected", "hidden", "novalidate")
     * @return this element for fluent chaining
     */
    default Element boolAttr(String name) {
        return setAttribute(name, "");
    }

    /**
     * Conditionally sets or removes a boolean attribute on this element.
     * When {@code on} is {@code true}, the attribute is set; when {@code false},
     * it is removed.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("button").text("Submit").boolAttr("disabled", !isFormValid);
     * }</pre>
     *
     * @param name the boolean attribute name; must not be {@code null}
     * @param on   {@code true} to set, {@code false} to remove
     * @return this element for fluent chaining
     */
    default Element boolAttr(String name, boolean on) {
        return on ? setAttribute(name, "") : removeAttribute(name);
    }

    /**
     * Sets a {@code data-*} attribute on this element. The key is automatically
     * prefixed with {@code "data-"}.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("div").data("user-id", "42").data("role", "admin");
     * // Renders: <div data-user-id="42" data-role="admin">
     * }</pre>
     *
     * @param key   the data key (without the "data-" prefix); must not be {@code null}
     * @param value the data value; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element data(String key, String value) {
        Objects.requireNonNull(key, "key");
        return setAttribute("data-" + key, value);
    }

    /**
     * Shorthand for {@link #setInnerText(String)}. Sets the text content of
     * this element, automatically escaping any HTML characters.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("p").text("Hello, World!").className("intro");
     * document.create("span").text("<script> is escaped safely");
     * }</pre>
     *
     * @param text the plain text content; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element text(String text) {
        return setInnerText(text);
    }

    /**
     * Shorthand for {@link #setStyle(String, String)}. Sets an inline style
     * property on this element and returns it for fluent chaining.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("div")
     *     .style("color", "red")
     *     .style("font-size", "14px")
     *     .style("display", "flex");
     * }</pre>
     *
     * @param property the CSS property name; must not be {@code null}
     * @param value    the CSS value; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element style(String property, String value) {
        return setStyle(property, value);
    }

    /**
     * Appends multiple child elements to this element at once.
     *
     * <p>This is a convenience alias for {@link #addChildren(Element...)} that
     * enables a compact tree-building syntax:</p>
     * <pre>{@code
     * document.create("ul").children(
     *     document.create("li").text("Item 1"),
     *     document.create("li").text("Item 2"),
     *     document.create("li").text("Item 3")
     * );
     * }</pre>
     *
     * @param children the child elements to append; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element children(Element... children) {
        return addChildren(children);
    }

    /**
     * Sets the {@code title} attribute (tooltip text) of this element.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("button").text("Save").title("Save your changes");
     * }</pre>
     *
     * @param title the tooltip text; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element title(String title) {
        return setAttribute("title", title);
    }

    /**
     * Sets the {@code tabindex} attribute of this element, controlling
     * keyboard navigation order.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("div").tabIndex(0).on("keydown", e -> handleKey(e));
     * }</pre>
     *
     * @param index the tab index value ({@code -1} to remove from tab order,
     *              {@code 0} for natural order, positive for explicit order)
     * @return this element for fluent chaining
     */
    default Element tabIndex(int index) {
        return setAttribute("tabindex", String.valueOf(index));
    }

    /**
     * Sets the {@code role} ARIA attribute of this element for accessibility.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("div").role("button").tabIndex(0).text("Click me");
     * }</pre>
     *
     * @param role the ARIA role (e.g. "button", "navigation", "alert",
     *             "dialog", "progressbar")
     * @return this element for fluent chaining
     */
    default Element role(String role) {
        return setAttribute("role", role);
    }

    /**
     * Sets an {@code aria-*} attribute on this element for accessibility.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("div").role("progressbar")
     *     .aria("valuenow", "75")
     *     .aria("valuemin", "0")
     *     .aria("valuemax", "100");
     * }</pre>
     *
     * @param name  the ARIA attribute name without the "aria-" prefix
     *              (e.g. "label", "hidden", "expanded", "valuenow")
     * @param value the attribute value; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element aria(String name, String value) {
        Objects.requireNonNull(name, "name");
        return setAttribute("aria-" + name, value);
    }

    /**
     * Sets the {@code hidden} attribute on this element, hiding it from rendering.
     * Unlike {@link #setVisible(boolean)}, this uses the HTML {@code hidden}
     * attribute rather than CSS {@code display}.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("div").hidden(true); // hidden
     * document.create("div").hidden(false); // visible
     * }</pre>
     *
     * @param hidden {@code true} to hide, {@code false} to show
     * @return this element for fluent chaining
     */
    default Element hidden(boolean hidden) {
        return boolAttr("hidden", hidden);
    }

    /**
     * Sets the {@code draggable} attribute on this element.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("div").draggable(true).on("dragstart", e -> startDrag(e));
     * }</pre>
     *
     * @param draggable {@code true} to make draggable
     * @return this element for fluent chaining
     */
    default Element draggable(boolean draggable) {
        return setAttribute("draggable", String.valueOf(draggable));
    }

    /**
     * Sets the {@code contenteditable} attribute on this element.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("div").contentEditable(true).text("Edit me!");
     * }</pre>
     *
     * @param editable {@code true} to make content editable
     * @return this element for fluent chaining
     */
    default Element contentEditable(boolean editable) {
        return setAttribute("contenteditable", String.valueOf(editable));
    }

    /**
     * Sets the {@code spellcheck} attribute on this element.
     *
     * @param check {@code true} to enable spell checking
     * @return this element for fluent chaining
     */
    default Element spellcheck(boolean check) {
        return setAttribute("spellcheck", String.valueOf(check));
    }

    // ── String-based Event Registration ─────────────────────────────

    /**
     * Lookup table mapping DOM event name strings to their typed {@link EventType} constants.
     * Used internally by {@link #on(String, EventHandler)} to resolve string event names.
     */
    @SuppressWarnings("rawtypes")
    Map<String, EventType> EVENT_TYPE_MAP = Map.ofEntries(
            // Mouse events
            Map.entry("click",       MouseEvent.CLICK),
            Map.entry("dblclick",    MouseEvent.DBLCLICK),
            Map.entry("mousedown",   MouseEvent.MOUSEDOWN),
            Map.entry("mouseup",     MouseEvent.MOUSEUP),
            Map.entry("mousemove",   MouseEvent.MOUSEMOVE),
            Map.entry("mouseenter",  MouseEvent.MOUSEENTER),
            Map.entry("mouseleave",  MouseEvent.MOUSELEAVE),
            Map.entry("contextmenu", MouseEvent.CONTEXTMENU),
            // Keyboard events
            Map.entry("keydown",     KeyEvent.KEYDOWN),
            Map.entry("keyup",       KeyEvent.KEYUP),
            Map.entry("keypress",    KeyEvent.KEYPRESS),
            // Input events
            Map.entry("input",       InputEvent.INPUT),
            Map.entry("change",      InputEvent.CHANGE),
            // Focus events
            Map.entry("focus",       FocusEvent.FOCUS),
            Map.entry("blur",        FocusEvent.BLUR),
            Map.entry("focusin",     FocusEvent.FOCUSIN),
            Map.entry("focusout",    FocusEvent.FOCUSOUT),
            // Scroll events
            Map.entry("scroll",      ScrollEvent.SCROLL),
            // Drag events
            Map.entry("dragstart",   DragEvent.DRAGSTART),
            Map.entry("drag",        DragEvent.DRAG),
            Map.entry("dragend",     DragEvent.DRAGEND),
            Map.entry("dragenter",   DragEvent.DRAGENTER),
            Map.entry("dragover",    DragEvent.DRAGOVER),
            Map.entry("dragleave",   DragEvent.DRAGLEAVE),
            Map.entry("drop",        DragEvent.DROP)
    );

    /**
     * Registers an event handler using a string event name. This provides a concise,
     * jQuery-like syntax for attaching event listeners.
     *
     * <p>Supported event names (case-sensitive, lowercase):</p>
     * <ul>
     *   <li><b>Mouse:</b> {@code "click"}, {@code "dblclick"}, {@code "mousedown"},
     *       {@code "mouseup"}, {@code "mousemove"}, {@code "mouseenter"},
     *       {@code "mouseleave"}, {@code "contextmenu"}</li>
     *   <li><b>Keyboard:</b> {@code "keydown"}, {@code "keyup"}, {@code "keypress"}</li>
     *   <li><b>Input:</b> {@code "input"}, {@code "change"}</li>
     *   <li><b>Focus:</b> {@code "focus"}, {@code "blur"}, {@code "focusin"}, {@code "focusout"}</li>
     *   <li><b>Scroll:</b> {@code "scroll"}</li>
     *   <li><b>Drag:</b> {@code "dragstart"}, {@code "drag"}, {@code "dragend"},
     *       {@code "dragenter"}, {@code "dragover"}, {@code "dragleave"}, {@code "drop"}</li>
     * </ul>
     *
     * <p>Examples:</p>
     * <pre>{@code
     * // Click handler
     * document.create("button").text("Save").on("click", e -> save());
     *
     * // Keyboard shortcut
     * element.on("keydown", e -> {
     *     if (((KeyEvent) e).is(KeyCode.ENTER)) submit();
     * });
     *
     * // Hover effect
     * document.create("div").className("card")
     *     .on("mouseenter", e -> highlight())
     *     .on("mouseleave", e -> unhighlight());
     *
     * // Drag and drop
     * document.create("div").draggable(true)
     *     .on("dragstart", e -> startDrag(e))
     *     .on("dragend", e -> endDrag(e));
     * }</pre>
     *
     * @param event   the DOM event name (e.g. "click", "keydown", "input");
     *                must not be {@code null}
     * @param handler the handler to invoke when the event fires; must not be {@code null}
     * @return this element for fluent chaining
     * @throws IllegalArgumentException if the event name is not recognized
     * @see #addEventHandler(EventType, EventHandler) for type-safe event registration
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    default Element on(String event, EventHandler<? extends Event> handler) {
        Objects.requireNonNull(event, "event");
        Objects.requireNonNull(handler, "handler");
        EventType type = EVENT_TYPE_MAP.get(event.toLowerCase());
        if (type == null) {
            throw new IllegalArgumentException("Unknown event type: '%s'. Supported: %s"
                    .formatted(event, EVENT_TYPE_MAP.keySet()));
        }
        addEventHandler(type, handler);
        return this;
    }

    // ── Typed Event Convenience Methods ─────────────────────────────

    /**
     * Registers a click event handler.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("button").text("OK").onClick(e -> confirm());
     * }</pre>
     *
     * @param handler the mouse event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onClick(EventHandler<? super MouseEvent> handler) {
        addEventHandler(MouseEvent.CLICK, handler);
        return this;
    }

    /**
     * Registers a double-click event handler.
     *
     * @param handler the mouse event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onDblClick(EventHandler<? super MouseEvent> handler) {
        addEventHandler(MouseEvent.DBLCLICK, handler);
        return this;
    }

    /**
     * Registers a mouse-down event handler.
     *
     * @param handler the mouse event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onMouseDown(EventHandler<? super MouseEvent> handler) {
        addEventHandler(MouseEvent.MOUSEDOWN, handler);
        return this;
    }

    /**
     * Registers a mouse-up event handler.
     *
     * @param handler the mouse event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onMouseUp(EventHandler<? super MouseEvent> handler) {
        addEventHandler(MouseEvent.MOUSEUP, handler);
        return this;
    }

    /**
     * Registers a mouse-move event handler.
     *
     * @param handler the mouse event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onMouseMove(EventHandler<? super MouseEvent> handler) {
        addEventHandler(MouseEvent.MOUSEMOVE, handler);
        return this;
    }

    /**
     * Registers a mouse-enter event handler (fired when pointer enters element bounds).
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("div").className("tooltip-trigger")
     *     .onMouseEnter(e -> showTooltip())
     *     .onMouseLeave(e -> hideTooltip());
     * }</pre>
     *
     * @param handler the mouse event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onMouseEnter(EventHandler<? super MouseEvent> handler) {
        addEventHandler(MouseEvent.MOUSEENTER, handler);
        return this;
    }

    /**
     * Registers a mouse-leave event handler (fired when pointer exits element bounds).
     *
     * @param handler the mouse event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onMouseLeave(EventHandler<? super MouseEvent> handler) {
        addEventHandler(MouseEvent.MOUSELEAVE, handler);
        return this;
    }

    /**
     * Registers a context-menu (right-click) event handler.
     *
     * @param handler the mouse event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onContextMenu(EventHandler<? super MouseEvent> handler) {
        addEventHandler(MouseEvent.CONTEXTMENU, handler);
        return this;
    }

    /**
     * Registers a key-down event handler.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("input").attr("type", "text")
     *     .onKeyDown(e -> {
     *         if (e.is(KeyCode.ENTER)) submitForm();
     *         if (e.is(KeyCode.ESCAPE)) cancelEdit();
     *     });
     * }</pre>
     *
     * @param handler the key event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onKeyDown(EventHandler<? super KeyEvent> handler) {
        addEventHandler(KeyEvent.KEYDOWN, handler);
        return this;
    }

    /**
     * Registers a key-up event handler.
     *
     * @param handler the key event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onKeyUp(EventHandler<? super KeyEvent> handler) {
        addEventHandler(KeyEvent.KEYUP, handler);
        return this;
    }

    /**
     * Registers an input event handler, fired on every value change of
     * input, select, or textarea elements.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("input").attr("type", "text")
     *     .onInput(e -> updatePreview(e.getValue()));
     * }</pre>
     *
     * @param handler the input event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onInput(EventHandler<? super InputEvent> handler) {
        addEventHandler(InputEvent.INPUT, handler);
        return this;
    }

    /**
     * Registers a change event handler, fired when the value of an input
     * element is committed (e.g. on blur after modification).
     *
     * @param handler the input event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onChange(EventHandler<? super InputEvent> handler) {
        addEventHandler(InputEvent.CHANGE, handler);
        return this;
    }

    /**
     * Registers a focus event handler.
     *
     * @param handler the focus event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onFocus(EventHandler<? super FocusEvent> handler) {
        addEventHandler(FocusEvent.FOCUS, handler);
        return this;
    }

    /**
     * Registers a blur (focus-lost) event handler.
     *
     * @param handler the focus event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onBlur(EventHandler<? super FocusEvent> handler) {
        addEventHandler(FocusEvent.BLUR, handler);
        return this;
    }

    /**
     * Registers a scroll event handler.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("div").style("overflow", "auto")
     *     .onScroll(e -> updateScrollIndicator(e.getElementScrollTop()));
     * }</pre>
     *
     * @param handler the scroll event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onScroll(EventHandler<? super ScrollEvent> handler) {
        addEventHandler(ScrollEvent.SCROLL, handler);
        return this;
    }

    /**
     * Registers a drag-start event handler.
     *
     * @param handler the drag event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onDragStart(EventHandler<? super DragEvent> handler) {
        addEventHandler(DragEvent.DRAGSTART, handler);
        return this;
    }

    /**
     * Registers a drag event handler (fired continuously during drag).
     *
     * @param handler the drag event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onDrag(EventHandler<? super DragEvent> handler) {
        addEventHandler(DragEvent.DRAG, handler);
        return this;
    }

    /**
     * Registers a drag-end event handler.
     *
     * @param handler the drag event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onDragEnd(EventHandler<? super DragEvent> handler) {
        addEventHandler(DragEvent.DRAGEND, handler);
        return this;
    }

    /**
     * Registers a drag-enter event handler (fired when dragged item enters this element).
     *
     * @param handler the drag event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onDragEnter(EventHandler<? super DragEvent> handler) {
        addEventHandler(DragEvent.DRAGENTER, handler);
        return this;
    }

    /**
     * Registers a drag-over event handler (fired continuously while dragged item is over this element).
     *
     * @param handler the drag event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onDragOver(EventHandler<? super DragEvent> handler) {
        addEventHandler(DragEvent.DRAGOVER, handler);
        return this;
    }

    /**
     * Registers a drag-leave event handler (fired when dragged item leaves this element).
     *
     * @param handler the drag event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onDragLeave(EventHandler<? super DragEvent> handler) {
        addEventHandler(DragEvent.DRAGLEAVE, handler);
        return this;
    }

    /**
     * Registers a drop event handler.
     *
     * <p>Example:</p>
     * <pre>{@code
     * document.create("div").className("drop-zone")
     *     .onDragOver(e -> e.consume()) // must consume to allow drop
     *     .onDrop(e -> handleDrop(e.getDataTransferData()));
     * }</pre>
     *
     * @param handler the drag event handler; must not be {@code null}
     * @return this element for fluent chaining
     */
    default Element onDrop(EventHandler<? super DragEvent> handler) {
        addEventHandler(DragEvent.DROP, handler);
        return this;
    }

    // ── Element Content Overloads ───────────────────────────────────

    /**
     * Sets the inner HTML content of this element from another {@link Element}
     * that was created via {@link Document#create(String)}.
     *
     * <p>The element tree is serialized to HTML and injected. Any deferred event
     * bindings (registered via {@link #on(String, EventHandler)} or typed event methods)
     * are automatically applied after the HTML is injected.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * Element card = document.create("div").className("card").children(
     *     document.create("h1").text("Title"),
     *     document.create("p").text("Content")
     * );
     * container.setInnerHtml(card);
     * }</pre>
     *
     * @param node the element tree to serialize and inject; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element setInnerHtml(Element node);

    /**
     * Appends an element tree as the last child content of this element.
     * The element tree is serialized to HTML and injected.
     *
     * <p>Example:</p>
     * <pre>{@code
     * logArea.appendHtml(
     *     document.create("div").className("log-entry").children(
     *         document.create("span").className("log-time").text("[12:00]"),
     *         document.create("span").text(" Message logged")
     *     )
     * );
     * }</pre>
     *
     * @param node the element tree to serialize and append; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element appendHtml(Element node);

    /**
     * Prepends an element tree as the first child content of this element.
     * The element tree is serialized to HTML and injected.
     *
     * @param node the element tree to serialize and prepend; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element prependHtml(Element node);

    /**
     * Inserts a serialized element tree immediately before this element in the DOM.
     *
     * @param node the element tree to serialize and insert; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element insertBefore(Element node);

    /**
     * Inserts a serialized element tree immediately after this element in the DOM.
     *
     * @param node the element tree to serialize and insert; must not be {@code null}
     * @return this element for fluent chaining
     */
    Element insertAfter(Element node);
}
