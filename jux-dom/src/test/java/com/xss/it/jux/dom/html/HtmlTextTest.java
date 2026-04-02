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

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link HtmlText} — the text node Element implementation.
 */
class HtmlTextTest {

    @Test
    void content_returnsText() {
        var text = new HtmlText("Hello");
        assertEquals("Hello", text.content());
    }

    @Test
    void constructor_nullText_throwsNPE() {
        assertThrows(NullPointerException.class, () -> new HtmlText(null));
    }

    @Test
    void getTagName_returnsTextHash() {
        var text = new HtmlText("Hello");
        assertEquals("#text", text.getTagName());
    }

    @Test
    void getId_returnsEmpty() {
        var text = new HtmlText("Hello");
        assertEquals("", text.getId());
    }

    @Test
    void getInnerText_returnsContent() {
        var text = new HtmlText("Hello");
        assertEquals("Hello", text.getInnerText());
    }

    @Test
    void getInnerHtml_returnsContent() {
        var text = new HtmlText("Hello");
        assertEquals("Hello", text.getInnerHtml());
    }

    @Test
    void getOuterHtml_returnsEscapedContent() {
        var text = new HtmlText("<b>bold</b>");
        assertEquals("&lt;b&gt;bold&lt;/b&gt;", text.getOuterHtml());
    }

    @Test
    void getJuxId_returnsNonEmpty() {
        var text = new HtmlText("Hello");
        assertFalse(text.getJuxId().isEmpty());
        assertTrue(text.getJuxId().startsWith("jux-t-"));
    }

    @Test
    void exists_returnsFalse() {
        var text = new HtmlText("Hello");
        assertFalse(text.exists());
    }

    @Test
    void setAttribute_throwsUnsupported() {
        var text = new HtmlText("Hello");
        assertThrows(UnsupportedOperationException.class,
                () -> text.setAttribute("x", "y"));
    }

    @Test
    void addClass_throwsUnsupported() {
        var text = new HtmlText("Hello");
        assertThrows(UnsupportedOperationException.class,
                () -> text.addClass("cls"));
    }

    @Test
    void addChild_throwsUnsupported() {
        var text = new HtmlText("Hello");
        assertThrows(UnsupportedOperationException.class,
                () -> text.addChild(new HtmlElement("div")));
    }

    @Test
    void addEventHandler_throwsUnsupported() {
        var text = new HtmlText("Hello");
        assertThrows(UnsupportedOperationException.class,
                () -> text.addEventHandler(MouseEvent.CLICK, e -> {}));
    }

    @Test
    void toString_shortText_includesContent() {
        var text = new HtmlText("Hello");
        assertTrue(text.toString().contains("Hello"));
    }

    @Test
    void toString_longText_truncates() {
        var text = new HtmlText("A".repeat(50));
        assertTrue(text.toString().contains("..."));
    }
}
