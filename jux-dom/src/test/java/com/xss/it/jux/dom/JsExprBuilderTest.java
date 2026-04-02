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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link JsExprBuilder}.
 */
class JsExprBuilderTest {

    @Test
    void setAttribute_generatesCorrectJs() {
        String js = JsExprBuilder.setAttribute("#btn", "data-id", "42");

        assertTrue(js.contains("querySelectorAll"));
        assertTrue(js.contains(".setAttribute"));
        assertTrue(js.contains("'data-id'"));
        assertTrue(js.contains("'42'"));
    }

    @Test
    void addClass_generatesCorrectJs() {
        String js = JsExprBuilder.addClass(".item", "active");

        assertTrue(js.contains("querySelectorAll"));
        assertTrue(js.contains("classList.add"));
        assertTrue(js.contains("'active'"));
    }

    @Test
    void removeClass_generatesCorrectJs() {
        String js = JsExprBuilder.removeClass(".item", "hidden");

        assertTrue(js.contains("querySelectorAll"));
        assertTrue(js.contains("classList.remove"));
        assertTrue(js.contains("'hidden'"));
    }

    @Test
    void setStyle_generatesCorrectJs() {
        String js = JsExprBuilder.setStyle("#box", "color", "red");

        assertTrue(js.contains("querySelectorAll"));
        assertTrue(js.contains("style.setProperty"));
        assertTrue(js.contains("'color'"));
        assertTrue(js.contains("'red'"));
    }

    @Test
    void setInnerHtml_generatesCorrectJs() {
        String js = JsExprBuilder.setInnerHtml("#content", "<p>hello</p>");

        assertTrue(js.contains("querySelectorAll"));
        assertTrue(js.contains("innerHTML="));
        assertTrue(js.contains("hello"));
    }

    @Test
    void setInnerHtml_escapesQuotes() {
        String js = JsExprBuilder.setInnerHtml("#content", "it's <b>bold</b>");

        assertTrue(js.contains("\\'"));
    }

    @Test
    void focus_generatesCorrectJs() {
        String js = JsExprBuilder.focus("#input");

        assertTrue(js.contains("querySelectorAll"));
        assertTrue(js.contains("el.focus()"));
    }

    @Test
    void remove_generatesCorrectJs() {
        String js = JsExprBuilder.remove("#old");

        assertTrue(js.contains("querySelectorAll"));
        assertTrue(js.contains("el.remove()"));
    }

    @Test
    void appendHtml_generatesCorrectJs() {
        String js = JsExprBuilder.appendHtml("#list", "<li>item</li>");

        assertTrue(js.contains("querySelectorAll"));
        assertTrue(js.contains("insertAdjacentHTML"));
        assertTrue(js.contains("beforeend"));
        assertTrue(js.contains("item"));
    }

    // ── Typed property methods ──────────────────────────────────────

    @Test
    void readProperty_generatesCorrectJs() {
        String js = JsExprBuilder.readProperty("#inp", "value");

        assertTrue(js.contains("querySelector"));
        assertTrue(js.contains("'value'"));
        assertTrue(js.contains("String("));
    }

    @Test
    void readBoolProperty_generatesCorrectJs() {
        String js = JsExprBuilder.readBoolProperty("#cb", "checked");

        assertTrue(js.contains("querySelector"));
        assertTrue(js.contains("'checked'"));
        assertTrue(js.contains("!!"));
    }

    @Test
    void readIntProperty_generatesCorrectJs() {
        String js = JsExprBuilder.readIntProperty("#inp", "maxLength");

        assertTrue(js.contains("querySelector"));
        assertTrue(js.contains("'maxLength'"));
    }

    @Test
    void readDoubleProperty_generatesCorrectJs() {
        String js = JsExprBuilder.readDoubleProperty("#vid", "currentTime");

        assertTrue(js.contains("querySelector"));
        assertTrue(js.contains("'currentTime'"));
    }

    @Test
    void setIntProperty_generatesCorrectJs() {
        String js = JsExprBuilder.setIntProperty("#sel", "selectedIndex", 3);

        assertTrue(js.contains("querySelectorAll"));
        assertTrue(js.contains("'selectedIndex'"));
        assertTrue(js.contains("3"));
    }

    @Test
    void setDoubleProperty_generatesCorrectJs() {
        String js = JsExprBuilder.setDoubleProperty("#vid", "currentTime", 42.5);

        assertTrue(js.contains("querySelectorAll"));
        assertTrue(js.contains("'currentTime'"));
        assertTrue(js.contains("42.5"));
    }

    @Test
    void callMethod_generatesCorrectJs() {
        String js = JsExprBuilder.callMethod("#form", "submit");

        assertTrue(js.contains("querySelectorAll"));
        assertTrue(js.contains("el.submit()"));
    }

    @Test
    void readToDataURL_generatesCorrectJs() {
        String js = JsExprBuilder.readToDataURL("#cvs", "image/png");

        assertTrue(js.contains("querySelector"));
        assertTrue(js.contains("toDataURL"));
        assertTrue(js.contains("'image/png'"));
    }
}
