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

import xss.it.jux.dom.component.JuxComponent;

import java.util.function.Consumer;

/**
 * Root proxy for the browser's {@code document} object.
 *
 * <p>{@code Document} provides methods for selecting elements, executing
 * JavaScript, reading and writing the page title and HTML, accessing
 * {@link LocalStorage} and the browser {@link Console}, batching DOM
 * writes via {@link DomTransaction}, and mounting {@link JuxComponent}
 * instances into the live DOM.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface Document {

    // ── Selection ────────────────────────────────────────────────────────

    /**
     * Selects elements matching the given CSS selector.
     *
     * @param selector the CSS selector
     * @return an {@link Element} representing the matched set
     */
    Element select(String selector);

    /**
     * Returns the element with the specified {@code id} attribute.
     *
     * @param id the element id
     * @return the matched {@link Element}
     */
    Element getElementById(String id);

    /**
     * Convenience alias for {@link #getElementById(String)}.
     *
     * @param id the element id
     * @return the matched {@link Element}
     */
    default Element byId(String id) {
        return getElementById(id);
    }

    /**
     * Returns the first element that matches the given CSS selector.
     *
     * @param selector the CSS selector
     * @return the first matching {@link Element}
     */
    Element querySelector(String selector);

    // ── JavaScript ───────────────────────────────────────────────────────

    /**
     * Executes a JavaScript snippet in the browser without waiting for a result.
     *
     * @param js the JavaScript code to execute
     */
    void executeScript(String js);

    /**
     * Evaluates a JavaScript expression and blocks until the result is available.
     *
     * @param js the JavaScript expression to evaluate
     * @return the string result of the evaluation
     */
    String evaluateScript(String js);

    /**
     * Evaluates a JavaScript expression asynchronously and delivers the result
     * to the given callback.
     *
     * @param js       the JavaScript expression to evaluate
     * @param callback the consumer that receives the string result
     */
    void evaluateScript(String js, Consumer<String> callback);

    // ── Page Properties ──────────────────────────────────────────────────

    /**
     * Returns the full HTML source of the document.
     *
     * @return the document HTML
     */
    String getHtml();

    /**
     * Returns the document's title.
     *
     * @return the page title
     */
    String getTitle();

    /**
     * Sets the document's title.
     *
     * @param title the new page title; must not be {@code null}
     */
    void setTitle(String title);

    // ── Subsystems ───────────────────────────────────────────────────────

    /**
     * Returns the {@link LocalStorage} proxy for this document's origin.
     *
     * @return the local storage instance
     */
    LocalStorage localStorage();

    /**
     * Returns the {@link Console} proxy for the browser's developer console.
     *
     * @return the console instance
     */
    Console console();

    /**
     * Creates a new {@link DomTransaction} for batching multiple DOM writes
     * into a single flush.
     *
     * @return a new transaction instance
     */
    DomTransaction transaction();

    // ── Element Creation ─────────────────────────────────────────────────

    /**
     * Creates a new detached DOM element with the given tag name.
     * The element is not yet part of the DOM — call {@link Element#addChild(Element)}
     * on a parent to insert it.
     *
     * <p>Each created element is assigned a unique {@code data-jux-id} attribute
     * for tracking.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * Element div = document.createElement("div");
     * div.addClass("container").setInnerText("Hello!");
     * document.getElementById("app").addChild(div);
     * }</pre>
     *
     * @param tagName the HTML tag name (e.g. "div", "span", "button")
     * @return the new detached element
     */
    Element createElement(String tagName);

    // ── Detached Element Creation ───────────────────────────────────────

    /**
     * Creates a new detached HTML element builder with the given tag name.
     *
     * <p>Unlike {@link #createElement(String)}, which creates a live DOM element
     * immediately in the webview, this method creates a lightweight, in-memory
     * element that is <b>not</b> attached to the DOM. It can be built up with
     * fluent chaining and then injected into the live DOM via
     * {@link Element#setInnerHtml(Element)}, {@link Element#appendHtml(Element)},
     * or {@link Element#addChild(Element)}.</p>
     *
     * <p>The returned element supports the full {@link Element} fluent API for
     * setting attributes, classes, styles, text, children, and events. Events
     * registered via {@link Element#on(String, xss.it.jux.dom.event.EventHandler)}
     * are deferred and applied automatically after the HTML is injected into
     * the live DOM.</p>
     *
     * <p>Examples:</p>
     * <pre>{@code
     * // Simple element
     * Element greeting = document.create("h1").text("Hello!").className("title");
     *
     * // Card with nested structure
     * Element card = document.create("div").className("card", "shadow").children(
     *     document.create("h2").text("User Profile"),
     *     document.create("p").text("Welcome back!"),
     *     document.create("button").text("Edit").onClick(e -> editProfile())
     * );
     *
     * // Inject into live DOM
     * document.byId("content").setInnerHtml(card);
     *
     * // Form with events
     * Element form = document.create("form").children(
     *     document.create("input").attr("type", "email")
     *         .attr("placeholder", "Email")
     *         .onInput(e -> validate()),
     *     document.create("button").attr("type", "submit")
     *         .text("Submit")
     *         .onClick(e -> save())
     * );
     *
     * // Table from data
     * Element table = document.create("table").children(
     *     document.create("thead").children(
     *         document.create("tr").children(
     *             document.create("th").text("Name"),
     *             document.create("th").text("Value")
     *         )
     *     ),
     *     document.create("tbody").children(
     *         items.stream().map(item ->
     *             document.create("tr").children(
     *                 document.create("td").text(item.name()),
     *                 document.create("td").text(item.value())
     *             )
     *         ).toArray(Element[]::new)
     *     )
     * );
     * }</pre>
     *
     * @param tagName the HTML tag name (e.g. "div", "span", "button", "input",
     *                "table", "a", "img", "form", "select", "textarea", "ul",
     *                "li", "h1"–"h6", or any valid HTML/custom element tag)
     * @return a new detached element builder
     * @see #createElement(String) for creating live DOM elements
     */
    Element create(String tagName);

    // ── Components ───────────────────────────────────────────────────────

    /**
     * Mounts a component into the container element with the given ID.
     *
     * <p>If another component is currently mounted in this container, it is
     * automatically unmounted first. The container's content is cleared, the
     * component's HTML template (from {@code @Component.path()}) is loaded
     * from disk and injected, and {@code onMount()} is called.</p>
     *
     * <pre>{@code
     * doc.setContent("main-area", new DashboardPage());
     * doc.setContent("sidebar", new NavSidebar());
     *
     * // Swap content
     * doc.setContent("main-area", new SettingsPage());
     * }</pre>
     *
     * @param containerId the ID of the container element (without #)
     * @param component   the component to mount; must not be {@code null}
     */
    void setContent(String containerId, JuxComponent component);

    /**
     * Removes any component mounted in the container with the given ID
     * and clears the container's content.
     *
     * @param containerId the ID of the container element (without #)
     */
    void clearContent(String containerId);
}
