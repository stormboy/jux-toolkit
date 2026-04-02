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

import xss.it.jux.dom.Element;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Serializes an {@link HtmlElement} tree into an HTML string and collects
 * deferred event bindings.
 *
 * <p>This class is the bridge between the in-memory element builder API and
 * the live DOM. It walks the element tree, produces valid HTML markup, and
 * gathers all {@link DeferredEventBinding} records from elements that have
 * event handlers registered.</p>
 *
 * <h2>Serialization Rules</h2>
 * <ul>
 *   <li>Void elements ({@code br}, {@code hr}, {@code img}, {@code input}, etc.)
 *       are self-closing — no closing tag is emitted</li>
 *   <li>Boolean attributes render without a value: {@code <input disabled>}</li>
 *   <li>Text content is HTML-escaped (prevents XSS)</li>
 *   <li>Attribute values are HTML-escaped for safe embedding in double quotes</li>
 *   <li>CSS classes are joined with spaces: {@code class="a b c"}</li>
 *   <li>Inline styles are joined with semicolons: {@code style="color:red;font-size:14px"}</li>
 *   <li>Elements with event handlers get a {@code data-jux-id} attribute for targeting</li>
 * </ul>
 *
 * @author XDSSWAR
 * Created on 03/29/2026
 * Project: jux-toolkit
 */
public final class HtmlSerializer {

    /**
     * HTML void elements — these must not have a closing tag.
     * Per the HTML specification, these elements cannot have content.
     */
    private static final Set<String> VOID_ELEMENTS = Set.of(
            "area", "base", "br", "col", "embed", "hr", "img", "input",
            "link", "meta", "param", "source", "track", "wbr"
    );

    /** Private constructor — utility class. */
    private HtmlSerializer() {
        throw new AssertionError("No instances");
    }

    /**
     * Serializes an {@link Element} tree to HTML and collects deferred event bindings.
     *
     * <p>If the element is not an {@link HtmlElement}, {@link HtmlText}, or
     * {@link HtmlRaw}, it is treated as a live element and its
     * {@link Element#getOuterHtml()} is used as a fallback.</p>
     *
     * @param element the root element to serialize; must not be {@code null}
     * @return the serialization result containing HTML and event bindings
     */
    public static HtmlContentResult serialize(Element element) {
        var sb = new StringBuilder(256);
        var bindings = new ArrayList<DeferredEventBinding>();
        render(element, sb, bindings);
        return new HtmlContentResult(sb.toString(), bindings);
    }

    /**
     * Serializes only the children of the given elements list to HTML.
     * Used by {@link HtmlElement#getInnerHtml()} to produce the inner content.
     *
     * @param children the children list to serialize
     * @return the serialized HTML string
     */
    static String serializeChildren(List<? extends Element> children) {
        var sb = new StringBuilder(128);
        var bindings = new ArrayList<DeferredEventBinding>();
        for (Element child : children) {
            render(child, sb, bindings);
        }
        return sb.toString();
    }

    /**
     * Recursively renders an element node to the string builder and collects
     * event bindings.
     *
     * @param element  the element to render
     * @param sb       the output buffer
     * @param bindings the collected event bindings
     */
    private static void render(Element element, StringBuilder sb,
                               List<DeferredEventBinding> bindings) {
        switch (element) {
            case HtmlText text -> sb.append(escapeHtml(text.content()));
            case HtmlRaw raw -> sb.append(raw.content());
            case HtmlElement el -> renderElement(el, sb, bindings);
            // Fallback for live elements passed into builder trees (unlikely but safe)
            default -> sb.append(element.getOuterHtml());
        }
    }

    /**
     * Renders an {@link HtmlElement} to HTML markup.
     *
     * @param el       the element to render
     * @param sb       the output buffer
     * @param bindings the collected event bindings
     */
    private static void renderElement(HtmlElement el, StringBuilder sb,
                                      List<DeferredEventBinding> bindings) {
        String tag = el.getTagName().toLowerCase();
        sb.append('<').append(tag);

        // ── Render id attribute ─────────────────────────────────────
        String id = el.getId();
        if (!id.isEmpty()) {
            sb.append(" id=\"").append(escapeAttr(id)).append('"');
        }

        // ── Render data-jux-id for event targeting ──────────────────
        // Only add data-jux-id if this element has event bindings,
        // keeping the output clean when no events are registered
        if (el.hasEventBindings()) {
            sb.append(" data-jux-id=\"").append(escapeAttr(el.getJuxId())).append('"');
        }

        // ── Render CSS classes ──────────────────────────────────────
        List<String> classes = el.cssClasses();
        if (!classes.isEmpty()) {
            sb.append(" class=\"").append(escapeAttr(String.join(" ", classes))).append('"');
        }

        // ── Render inline styles ────────────────────────────────────
        Map<String, String> styles = el.styles();
        if (!styles.isEmpty()) {
            sb.append(" style=\"");
            boolean first = true;
            for (var entry : styles.entrySet()) {
                if (!first) sb.append(';');
                sb.append(escapeAttr(entry.getKey()))
                  .append(':')
                  .append(escapeAttr(entry.getValue()));
                first = false;
            }
            sb.append('"');
        }

        // ── Render key-value attributes ─────────────────────────────
        for (var entry : el.attributes().entrySet()) {
            sb.append(' ').append(entry.getKey())
              .append("=\"").append(escapeAttr(entry.getValue())).append('"');
        }

        // ── Render boolean attributes (no value) ────────────────────
        for (String boolAttr : el.booleanAttributes()) {
            sb.append(' ').append(boolAttr);
        }

        sb.append('>');

        // ── Void elements have no closing tag ───────────────────────
        if (VOID_ELEMENTS.contains(tag)) {
            // Collect event bindings even for void elements (e.g. input with events)
            bindings.addAll(el.eventBindings());
            return;
        }

        // ── Render content ──────────────────────────────────────────
        // Priority: raw innerHTML > text content > children
        String rawHtml = el.rawInnerHtml();
        if (rawHtml != null) {
            sb.append(rawHtml);
        } else {
            String text = el.textContent();
            if (text != null) {
                sb.append(escapeHtml(text));
            }
            // Render children (even if text was set, children come after)
            for (Element child : el.getChildren()) {
                render(child, sb, bindings);
            }
        }

        // ── Closing tag ─────────────────────────────────────────────
        sb.append("</").append(tag).append('>');

        // ── Collect this element's event bindings ───────────────────
        bindings.addAll(el.eventBindings());
    }

    // ═══════════════════════════════════════════════════════════════
    // HTML ESCAPING
    // ═══════════════════════════════════════════════════════════════

    /**
     * Escapes HTML special characters in text content to prevent XSS.
     * Handles: {@code &}, {@code <}, {@code >}, {@code "}, {@code '}.
     *
     * @param text the raw text to escape
     * @return the HTML-safe text
     */
    static String escapeHtml(String text) {
        if (text == null || text.isEmpty()) return "";
        var sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Escapes HTML attribute values for safe embedding in double-quoted attributes.
     * Handles: {@code &}, {@code <}, {@code >}, {@code "}.
     *
     * @param value the raw attribute value to escape
     * @return the escaped attribute value
     */
    private static String escapeAttr(String value) {
        if (value == null || value.isEmpty()) return "";
        var sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}
