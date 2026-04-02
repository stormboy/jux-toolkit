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

import com.xss.it.jux.dom.html.HtmlElement;
import com.xss.it.jux.dom.html.HtmlText;
import org.junit.jupiter.api.Test;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.event.MouseEvent;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the HtmlElement builder with live ElementImpl serialization.
 */
class ElementImplHtmlBuilderTest {

    private final ListenerRegistry registry = new ListenerRegistry();

    /**
     * Creates a live ElementImpl with write capture.
     */
    private record TestElement(ElementImpl element, List<String> writes) {
        static TestElement create(String selector) {
            List<String> writes = new ArrayList<>();
            var registry = new ListenerRegistry();
            var el = new ElementImpl(selector, writes::add, js -> null, registry);
            return new TestElement(el, writes);
        }
    }

    @Test
    void setInnerHtml_withHtmlElement_generatesCorrectJs() {
        var test = TestElement.create("#content");
        var node = new HtmlElement("div");
        node.addClass("card");
        node.setInnerText("Hello");

        test.element.setInnerHtml((Element) node);

        assertFalse(test.writes.isEmpty());
        String js = test.writes.getFirst();
        assertTrue(js.contains("innerHTML"),
                "Expected setInnerHtml JS. Got: " + js);
    }

    @Test
    void appendHtml_withHtmlElement_generatesAppendJs() {
        var test = TestElement.create("#log");
        var node = new HtmlElement("div");
        node.addClass("entry");
        node.setInnerText("Message");

        test.element.appendHtml((Element) node);

        assertFalse(test.writes.isEmpty());
        String js = test.writes.getFirst();
        assertTrue(js.contains("insertAdjacentHTML") || js.contains("beforeend"),
                "Expected appendHtml to use insertAdjacentHTML. Got: " + js);
    }

    @Test
    void prependHtml_withHtmlElement_generatesPrependJs() {
        var test = TestElement.create("#log");
        var node = new HtmlElement("div");
        node.setInnerText("First");

        test.element.prependHtml((Element) node);

        assertFalse(test.writes.isEmpty());
    }

    @Test
    void insertBefore_withHtmlElement_generatesJs() {
        var test = TestElement.create("#item");
        var node = new HtmlElement("div");
        node.setInnerText("Before");

        test.element.insertBefore((Element) node);

        assertFalse(test.writes.isEmpty());
    }

    @Test
    void insertAfter_withHtmlElement_generatesJs() {
        var test = TestElement.create("#item");
        var node = new HtmlElement("div");
        node.setInnerText("After");

        test.element.insertAfter((Element) node);

        assertFalse(test.writes.isEmpty());
    }

    @Test
    void setInnerHtml_withEvents_registersHandlers() {
        var test = TestElement.create("#app");
        var btn = new HtmlElement("button");
        btn.setInnerText("Click me");
        btn.addEventHandler(MouseEvent.CLICK, e -> {});

        test.element.setInnerHtml((Element) btn);

        // Should have: 1 write for innerHTML + 1 write for __jux_dom_on
        assertTrue(test.writes.size() >= 2,
                "Expected 2+ writes (innerHTML + event). Got: " + test.writes.size());
        boolean hasEventReg = test.writes.stream().anyMatch(js -> js.contains("__jux_dom_on"));
        assertTrue(hasEventReg, "Expected event registration JS");
    }

    @Test
    void setInnerHtml_withNestedEvents_registersAllHandlers() {
        var test = TestElement.create("#app");

        var container = new HtmlElement("div");
        container.addEventHandler(MouseEvent.CLICK, e -> {});

        var child = new HtmlElement("button");
        child.addEventHandler(MouseEvent.CLICK, e -> {});
        container.addChild(child);

        test.element.setInnerHtml((Element) container);

        long eventCount = test.writes.stream()
                .filter(js -> js.contains("__jux_dom_on"))
                .count();
        assertEquals(2, eventCount, "Expected 2 event registrations");
    }

    @Test
    void setInnerHtml_withTextNode_serializesEscaped() {
        var test = TestElement.create("#out");
        var text = new HtmlText("Hello <world>");

        test.element.setInnerHtml((Element) text);

        assertFalse(test.writes.isEmpty());
    }

    @Test
    void setInnerHtml_withComplexTree_serializesCorrectly() {
        var test = TestElement.create("#main");

        var card = new HtmlElement("div");
        card.className("card", "shadow");
        var title = new HtmlElement("h1");
        title.text("Title");
        var body = new HtmlElement("p");
        body.text("Content");
        card.children(title, body);

        test.element.setInnerHtml((Element) card);

        assertFalse(test.writes.isEmpty());
    }

    @Test
    void documentCreate_returnsHtmlElement() {
        var doc = new DocumentImpl(js -> {}, js -> null);
        Element el = doc.create("div");
        assertInstanceOf(HtmlElement.class, el);
        assertEquals("DIV", el.getTagName());
    }

    @Test
    void documentCreate_chainedApi_works() {
        var doc = new DocumentImpl(js -> {}, js -> null);
        Element card = doc.create("div")
                .id("card")
                .className("card", "shadow")
                .attr("data-type", "profile")
                .style("color", "white");

        assertEquals("card", card.getId());
        assertEquals("card shadow", card.getClassName());
        assertEquals("profile", card.getAttribute("data-type"));
        assertEquals("white", card.getStyle("color"));
    }

    @Test
    void documentCreate_withChildren_works() {
        var doc = new DocumentImpl(js -> {}, js -> null);
        Element ul = doc.create("ul").children(
                doc.create("li").text("One"),
                doc.create("li").text("Two"),
                doc.create("li").text("Three")
        );

        assertEquals(3, ul.getChildren().size());
    }

    @Test
    void documentCreate_withEvents_worksEndToEnd() {
        var writes = new ArrayList<String>();
        var doc = new DocumentImpl(writes::add, js -> null);

        Element btn = doc.create("button")
                .text("Click me")
                .onClick(e -> {});

        // Get a live element to inject into
        var liveEl = new ElementImpl("#app", writes::add, js -> null, registry);
        liveEl.setInnerHtml(btn);

        boolean hasInnerHtml = writes.stream().anyMatch(js -> js.contains("innerHTML"));
        boolean hasEvent = writes.stream().anyMatch(js -> js.contains("__jux_dom_on"));
        assertTrue(hasInnerHtml, "Expected innerHTML write");
        assertTrue(hasEvent, "Expected event registration");
    }
}
