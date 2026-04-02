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

import org.junit.jupiter.api.Test;
import xss.it.jux.dom.event.MouseEvent;
import xss.it.jux.dom.event.KeyEvent;
import xss.it.jux.dom.event.InputEvent;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link HtmlSerializer}.
 */
class HtmlSerializerTest {

    // ── Basic element serialization ─────────────────────────────────

    @Test
    void serialize_emptyDiv_producesOpenAndCloseTag() {
        var el = new HtmlElement("div");
        var result = HtmlSerializer.serialize(el);
        assertEquals("<div></div>", result.html());
    }

    @Test
    void serialize_divWithId_rendersIdAttribute() {
        var el = new HtmlElement("div");
        el.setId("hero");
        var result = HtmlSerializer.serialize(el);
        assertEquals("<div id=\"hero\"></div>", result.html());
    }

    @Test
    void serialize_divWithClasses_rendersClassAttribute() {
        var el = new HtmlElement("div");
        el.addClass("card");
        el.addClass("shadow");
        var result = HtmlSerializer.serialize(el);
        assertEquals("<div class=\"card shadow\"></div>", result.html());
    }

    @Test
    void serialize_divWithStyles_rendersStyleAttribute() {
        var el = new HtmlElement("div");
        el.setStyle("color", "red");
        el.setStyle("font-size", "14px");
        var result = HtmlSerializer.serialize(el);
        String html = result.html();
        assertTrue(html.contains("style=\""));
        assertTrue(html.contains("color:red"));
        assertTrue(html.contains("font-size:14px"));
    }

    @Test
    void serialize_divWithText_rendersEscapedText() {
        var el = new HtmlElement("p");
        el.setInnerText("Hello <world> & \"friends\"");
        var result = HtmlSerializer.serialize(el);
        assertEquals("<p>Hello &lt;world&gt; &amp; &quot;friends&quot;</p>", result.html());
    }

    @Test
    void serialize_divWithRawInnerHtml_rendersUnescaped() {
        var el = new HtmlElement("div");
        el.setInnerHtml("<b>bold</b>");
        var result = HtmlSerializer.serialize(el);
        assertEquals("<div><b>bold</b></div>", result.html());
    }

    @Test
    void serialize_divWithAttribute_rendersAttribute() {
        var el = new HtmlElement("input");
        el.setAttribute("type", "email");
        el.setAttribute("placeholder", "Enter email");
        var result = HtmlSerializer.serialize(el);
        String html = result.html();
        assertTrue(html.contains("type=\"email\""));
        assertTrue(html.contains("placeholder=\"Enter email\""));
    }

    @Test
    void serialize_booleanAttribute_rendersWithoutValue() {
        var el = new HtmlElement("input");
        el.boolAttr("disabled");
        el.boolAttr("required");
        var result = HtmlSerializer.serialize(el);
        String html = result.html();
        assertTrue(html.contains(" disabled"));
        assertTrue(html.contains(" required"));
        // Should NOT contain disabled="..."
        assertFalse(html.contains("disabled=\""));
    }

    @Test
    void serialize_dataAttribute_rendersWithPrefix() {
        var el = new HtmlElement("div");
        el.data("user-id", "42");
        var result = HtmlSerializer.serialize(el);
        assertTrue(result.html().contains("data-user-id=\"42\""));
    }

    // ── Void elements ───────────────────────────────────────────────

    @Test
    void serialize_brElement_noClosingTag() {
        var el = new HtmlElement("br");
        var result = HtmlSerializer.serialize(el);
        assertEquals("<br>", result.html());
    }

    @Test
    void serialize_hrElement_noClosingTag() {
        var el = new HtmlElement("hr");
        var result = HtmlSerializer.serialize(el);
        assertEquals("<hr>", result.html());
    }

    @Test
    void serialize_imgElement_selfClosing() {
        var el = new HtmlElement("img");
        el.setAttribute("src", "/avatar.png");
        el.setAttribute("alt", "Avatar");
        var result = HtmlSerializer.serialize(el);
        String html = result.html();
        assertTrue(html.startsWith("<img"));
        assertFalse(html.contains("</img>"));
        assertTrue(html.contains("src=\"/avatar.png\""));
        assertTrue(html.contains("alt=\"Avatar\""));
    }

    @Test
    void serialize_inputElement_selfClosing() {
        var el = new HtmlElement("input");
        el.setAttribute("type", "text");
        var result = HtmlSerializer.serialize(el);
        assertFalse(result.html().contains("</input>"));
    }

    // ── Nested elements ─────────────────────────────────────────────

    @Test
    void serialize_nestedElements_rendersCorrectHierarchy() {
        var div = new HtmlElement("div");
        div.addClass("card");
        var h1 = new HtmlElement("h1");
        h1.setInnerText("Title");
        var p = new HtmlElement("p");
        p.setInnerText("Content");
        div.addChild(h1);
        div.addChild(p);

        var result = HtmlSerializer.serialize(div);
        assertEquals("<div class=\"card\"><h1>Title</h1><p>Content</p></div>", result.html());
    }

    @Test
    void serialize_deepNesting_serializesCorrectly() {
        var outer = new HtmlElement("div");
        var middle = new HtmlElement("div");
        var inner = new HtmlElement("span");
        inner.setInnerText("deep");
        middle.addChild(inner);
        outer.addChild(middle);

        var result = HtmlSerializer.serialize(outer);
        assertEquals("<div><div><span>deep</span></div></div>", result.html());
    }

    @Test
    void serialize_multipleChildren_rendersInOrder() {
        var ul = new HtmlElement("ul");
        for (int i = 1; i <= 3; i++) {
            var li = new HtmlElement("li");
            li.setInnerText("Item " + i);
            ul.addChild(li);
        }

        var result = HtmlSerializer.serialize(ul);
        assertEquals("<ul><li>Item 1</li><li>Item 2</li><li>Item 3</li></ul>", result.html());
    }

    // ── Text and Raw nodes ──────────────────────────────────────────

    @Test
    void serialize_textNode_escapesHtml() {
        var text = new HtmlText("<script>alert('xss')</script>");
        var result = HtmlSerializer.serialize(text);
        assertEquals("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt;", result.html());
    }

    @Test
    void serialize_rawNode_passesThrough() {
        var raw = new HtmlRaw("<b>bold</b>");
        var result = HtmlSerializer.serialize(raw);
        assertEquals("<b>bold</b>", result.html());
    }

    @Test
    void serialize_mixedTextAndElements_rendersCorrectly() {
        var span = new HtmlElement("span");
        span.addChild(new HtmlText("Hello, "));
        var strong = new HtmlElement("strong");
        strong.setInnerText("World");
        span.addChild(strong);
        span.addChild(new HtmlText("!"));

        var result = HtmlSerializer.serialize(span);
        assertEquals("<span>Hello, <strong>World</strong>!</span>", result.html());
    }

    // ── Event binding collection ────────────────────────────────────

    @Test
    void serialize_elementWithEvents_collectsBindings() {
        var btn = new HtmlElement("button");
        btn.addEventHandler(MouseEvent.CLICK, e -> {});
        var result = HtmlSerializer.serialize(btn);
        assertEquals(1, result.eventBindings().size());
        // Element should have data-jux-id for event targeting
        assertTrue(result.html().contains("data-jux-id="));
    }

    @Test
    void serialize_elementWithoutEvents_noDataJuxId() {
        var div = new HtmlElement("div");
        var result = HtmlSerializer.serialize(div);
        assertFalse(result.html().contains("data-jux-id"));
    }

    @Test
    void serialize_deepNesting_collectsAllBindings() {
        var outer = new HtmlElement("div");
        outer.addEventHandler(MouseEvent.CLICK, e -> {});

        var inner = new HtmlElement("button");
        inner.addEventHandler(MouseEvent.CLICK, e -> {});
        inner.addEventHandler(KeyEvent.KEYDOWN, e -> {});
        outer.addChild(inner);

        var result = HtmlSerializer.serialize(outer);
        assertEquals(3, result.eventBindings().size());
    }

    @Test
    void serialize_voidElementWithEvent_collectsBindings() {
        var input = new HtmlElement("input");
        input.setAttribute("type", "text");
        input.addEventHandler(InputEvent.INPUT, e -> {});

        var result = HtmlSerializer.serialize(input);
        assertEquals(1, result.eventBindings().size());
        assertTrue(result.html().contains("data-jux-id="));
    }

    @Test
    void serialize_noEvents_emptyBindingsList() {
        var div = new HtmlElement("div");
        div.setInnerText("hello");
        var result = HtmlSerializer.serialize(div);
        assertTrue(result.eventBindings().isEmpty());
        assertFalse(result.hasEventBindings());
    }

    // ── HTML escaping ───────────────────────────────────────────────

    @Test
    void escapeHtml_specialChars_allEscaped() {
        String result = HtmlSerializer.escapeHtml("a & b < c > d \" e ' f");
        assertEquals("a &amp; b &lt; c &gt; d &quot; e &#39; f", result);
    }

    @Test
    void escapeHtml_null_returnsEmpty() {
        assertEquals("", HtmlSerializer.escapeHtml(null));
    }

    @Test
    void escapeHtml_empty_returnsEmpty() {
        assertEquals("", HtmlSerializer.escapeHtml(""));
    }

    @Test
    void escapeHtml_normalText_unchanged() {
        assertEquals("Hello World", HtmlSerializer.escapeHtml("Hello World"));
    }

    @Test
    void serialize_attributeWithSpecialChars_escapesCorrectly() {
        var el = new HtmlElement("div");
        el.setAttribute("title", "He said \"hello\" & left");
        var result = HtmlSerializer.serialize(el);
        assertTrue(result.html().contains("title=\"He said &quot;hello&quot; &amp; left\""));
    }

    // ── Complex tree ────────────────────────────────────────────────

    @Test
    void serialize_complexTree_producesValidHtml() {
        var form = new HtmlElement("form");
        form.addClass("login-form");
        form.setAttribute("action", "/submit");

        var label = new HtmlElement("label");
        label.setAttribute("for", "email");
        label.setInnerText("Email:");
        form.addChild(label);

        var input = new HtmlElement("input");
        input.setAttribute("type", "email");
        input.setId("email");
        input.setAttribute("placeholder", "Enter email");
        input.boolAttr("required");
        form.addChild(input);

        var btn = new HtmlElement("button");
        btn.setAttribute("type", "submit");
        btn.setInnerText("Submit");
        btn.setDisabled(true);
        form.addChild(btn);

        var result = HtmlSerializer.serialize(form);
        String html = result.html();

        assertTrue(html.startsWith("<form"));
        assertTrue(html.contains("class=\"login-form\""));
        assertTrue(html.contains("action=\"/submit\""));
        assertTrue(html.contains("<label for=\"email\">Email:</label>"));
        assertTrue(html.contains("<input"));
        assertTrue(html.contains("id=\"email\""));
        assertTrue(html.contains("type=\"email\""));
        assertTrue(html.contains(" required"));
        assertTrue(html.contains("<button"));
        assertTrue(html.contains(" disabled"));
        assertTrue(html.contains("Submit</button>"));
        assertTrue(html.endsWith("</form>"));
    }

    // ── Table serialization ─────────────────────────────────────────

    @Test
    void serialize_table_producesCorrectStructure() {
        var table = new HtmlElement("table");
        table.addClass("data-table");

        var thead = new HtmlElement("thead");
        var headerRow = new HtmlElement("tr");
        var th1 = new HtmlElement("th");
        th1.setInnerText("Name");
        var th2 = new HtmlElement("th");
        th2.setInnerText("Value");
        headerRow.addChild(th1);
        headerRow.addChild(th2);
        thead.addChild(headerRow);
        table.addChild(thead);

        var tbody = new HtmlElement("tbody");
        var dataRow = new HtmlElement("tr");
        var td1 = new HtmlElement("td");
        td1.setInnerText("key");
        var td2 = new HtmlElement("td");
        td2.setInnerText("val");
        dataRow.addChild(td1);
        dataRow.addChild(td2);
        tbody.addChild(dataRow);
        table.addChild(tbody);

        var result = HtmlSerializer.serialize(table);
        assertEquals(
                "<table class=\"data-table\">" +
                "<thead><tr><th>Name</th><th>Value</th></tr></thead>" +
                "<tbody><tr><td>key</td><td>val</td></tr></tbody>" +
                "</table>",
                result.html()
        );
    }
}
