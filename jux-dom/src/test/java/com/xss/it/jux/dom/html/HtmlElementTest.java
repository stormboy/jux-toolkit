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
import xss.it.jux.dom.Element;
import xss.it.jux.dom.event.MouseEvent;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link HtmlElement} — the in-memory Element builder.
 */
class HtmlElementTest {

    // ── Identity ────────────────────────────────────────────────────

    @Test
    void getTagName_returnsUppercaseTagName() {
        var el = new HtmlElement("div");
        assertEquals("DIV", el.getTagName());
    }

    @Test
    void getTagName_inputTagMixedCase_returnsUppercase() {
        var el = new HtmlElement("DiV");
        assertEquals("DIV", el.getTagName());
    }

    @Test
    void constructor_nullTagName_throwsNPE() {
        assertThrows(NullPointerException.class, () -> new HtmlElement(null));
    }

    @Test
    void constructor_blankTagName_throwsIAE() {
        assertThrows(IllegalArgumentException.class, () -> new HtmlElement("  "));
    }

    @Test
    void setId_setsIdAndReturns() {
        var el = new HtmlElement("div");
        Element result = el.setId("hero");
        assertSame(el, result);
        assertEquals("hero", el.getId());
    }

    @Test
    void getId_noIdSet_returnsEmptyString() {
        var el = new HtmlElement("div");
        assertEquals("", el.getId());
    }

    @Test
    void id_shorthand_setsId() {
        var el = new HtmlElement("div");
        el.id("main");
        assertEquals("main", el.getId());
    }

    @Test
    void getJuxId_returnsNonEmptyUniqueId() {
        var el1 = new HtmlElement("div");
        var el2 = new HtmlElement("div");
        assertFalse(el1.getJuxId().isEmpty());
        assertNotEquals(el1.getJuxId(), el2.getJuxId());
        assertTrue(el1.getJuxId().startsWith("jux-h-"));
    }

    // ── Attributes ──────────────────────────────────────────────────

    @Test
    void setAttribute_storesAttribute() {
        var el = new HtmlElement("input");
        el.setAttribute("type", "email");
        assertEquals("email", el.getAttribute("type"));
    }

    @Test
    void setAttribute_emptyValue_treatedAsBoolean() {
        var el = new HtmlElement("input");
        el.setAttribute("disabled", "");
        assertTrue(el.booleanAttributes().contains("disabled"));
        assertEquals("", el.getAttribute("disabled"));
    }

    @Test
    void hasAttribute_existingAttribute_returnsTrue() {
        var el = new HtmlElement("div");
        el.setAttribute("data-id", "42");
        assertTrue(el.hasAttribute("data-id"));
    }

    @Test
    void hasAttribute_missingAttribute_returnsFalse() {
        var el = new HtmlElement("div");
        assertFalse(el.hasAttribute("data-id"));
    }

    @Test
    void hasAttribute_idSet_returnsTrue() {
        var el = new HtmlElement("div");
        el.setId("test");
        assertTrue(el.hasAttribute("id"));
    }

    @Test
    void removeAttribute_removesAttribute() {
        var el = new HtmlElement("div");
        el.setAttribute("data-id", "42");
        el.removeAttribute("data-id");
        assertFalse(el.hasAttribute("data-id"));
        assertNull(el.getAttribute("data-id"));
    }

    @Test
    void removeAttribute_removesId() {
        var el = new HtmlElement("div");
        el.setId("test");
        el.removeAttribute("id");
        assertEquals("", el.getId());
    }

    @Test
    void attr_shorthand_setsAttribute() {
        var el = new HtmlElement("input");
        el.attr("type", "text");
        assertEquals("text", el.getAttribute("type"));
    }

    @Test
    void boolAttr_setsBoolean() {
        var el = new HtmlElement("input");
        el.boolAttr("required");
        assertTrue(el.booleanAttributes().contains("required"));
    }

    @Test
    void boolAttr_conditional_true_setsAttribute() {
        var el = new HtmlElement("input");
        el.boolAttr("disabled", true);
        assertTrue(el.hasAttribute("disabled"));
    }

    @Test
    void boolAttr_conditional_false_removesAttribute() {
        var el = new HtmlElement("input");
        el.boolAttr("disabled", true);
        el.boolAttr("disabled", false);
        assertFalse(el.booleanAttributes().contains("disabled"));
    }

    @Test
    void data_setsDataAttribute() {
        var el = new HtmlElement("div");
        el.data("user-id", "42");
        assertEquals("42", el.getAttribute("data-user-id"));
    }

    // ── CSS Classes ─────────────────────────────────────────────────

    @Test
    void addClass_addsClass() {
        var el = new HtmlElement("div");
        el.addClass("card");
        assertTrue(el.hasClass("card"));
    }

    @Test
    void addClass_duplicate_noEffect() {
        var el = new HtmlElement("div");
        el.addClass("card");
        el.addClass("card");
        assertEquals("card", el.getClassName());
    }

    @Test
    void removeClass_removesClass() {
        var el = new HtmlElement("div");
        el.addClass("card");
        el.removeClass("card");
        assertFalse(el.hasClass("card"));
    }

    @Test
    void toggleClass_addsWhenMissing() {
        var el = new HtmlElement("div");
        el.toggleClass("active");
        assertTrue(el.hasClass("active"));
    }

    @Test
    void toggleClass_removesWhenPresent() {
        var el = new HtmlElement("div");
        el.addClass("active");
        el.toggleClass("active");
        assertFalse(el.hasClass("active"));
    }

    @Test
    void getClassName_multipleClasses_joinedBySpace() {
        var el = new HtmlElement("div");
        el.addClass("card");
        el.addClass("shadow");
        el.addClass("rounded");
        assertEquals("card shadow rounded", el.getClassName());
    }

    @Test
    void className_varargs_addsMultiple() {
        var el = new HtmlElement("div");
        el.className("card", "shadow", "rounded");
        assertEquals("card shadow rounded", el.getClassName());
    }

    // ── Inline Styles ───────────────────────────────────────────────

    @Test
    void setStyle_storesStyle() {
        var el = new HtmlElement("div");
        el.setStyle("color", "red");
        assertEquals("red", el.getStyle("color"));
    }

    @Test
    void getStyle_missing_returnsEmptyString() {
        var el = new HtmlElement("div");
        assertEquals("", el.getStyle("color"));
    }

    @Test
    void removeStyle_removesStyle() {
        var el = new HtmlElement("div");
        el.setStyle("color", "red");
        el.removeStyle("color");
        assertEquals("", el.getStyle("color"));
    }

    @Test
    void style_shorthand_setsStyle() {
        var el = new HtmlElement("div");
        el.style("font-size", "14px");
        assertEquals("14px", el.getStyle("font-size"));
    }

    // ── Content ─────────────────────────────────────────────────────

    @Test
    void text_setsTextContent() {
        var el = new HtmlElement("p");
        el.text("Hello!");
        assertEquals("Hello!", el.getInnerText());
    }

    @Test
    void setInnerText_setsTextClearsHtml() {
        var el = new HtmlElement("div");
        el.setInnerHtml("<b>bold</b>");
        el.setInnerText("plain");
        assertEquals("plain", el.getInnerText());
        assertNull(el.rawInnerHtml());
    }

    @Test
    void setInnerHtml_setsHtmlClearsText() {
        var el = new HtmlElement("div");
        el.setInnerText("plain");
        el.setInnerHtml("<b>bold</b>");
        assertEquals("<b>bold</b>", el.rawInnerHtml());
        assertNull(el.textContent());
    }

    @Test
    void getInnerHtml_withTextContent_returnsText() {
        var el = new HtmlElement("p");
        el.setInnerText("Hello");
        assertEquals("Hello", el.getInnerHtml());
    }

    @Test
    void getInnerHtml_noContent_returnsEmpty() {
        var el = new HtmlElement("div");
        assertEquals("", el.getInnerHtml());
    }

    // ── Children ────────────────────────────────────────────────────

    @Test
    void addChild_addsToChildren() {
        var parent = new HtmlElement("div");
        var child = new HtmlElement("span");
        parent.addChild(child);
        assertEquals(1, parent.getChildren().size());
        assertSame(child, parent.getChildren().get(0));
    }

    @Test
    void addChild_setsParent() {
        var parent = new HtmlElement("div");
        var child = new HtmlElement("span");
        parent.addChild(child);
        assertSame(parent, child.getParent());
    }

    @Test
    void removeChild_removesFromChildren() {
        var parent = new HtmlElement("div");
        var child = new HtmlElement("span");
        parent.addChild(child);
        parent.removeChild(child);
        assertEquals(0, parent.getChildren().size());
        assertNull(child.getParent());
    }

    @Test
    void clearChildren_removesAll() {
        var parent = new HtmlElement("div");
        parent.addChild(new HtmlElement("span"));
        parent.addChild(new HtmlElement("p"));
        parent.clearChildren();
        assertEquals(0, parent.getChildren().size());
    }

    @Test
    void children_varargs_addsMultiple() {
        var parent = new HtmlElement("ul");
        var li1 = new HtmlElement("li");
        var li2 = new HtmlElement("li");
        parent.children(li1, li2);
        assertEquals(2, parent.getChildren().size());
    }

    @Test
    void addChildren_addsMultiple() {
        var parent = new HtmlElement("div");
        parent.addChildren(new HtmlElement("span"), new HtmlElement("p"));
        assertEquals(2, parent.getChildren().size());
    }

    // ── State ───────────────────────────────────────────────────────

    @Test
    void setVisible_false_addsDisplayNone() {
        var el = new HtmlElement("div");
        el.setVisible(false);
        assertFalse(el.isVisible());
        assertEquals("none", el.getStyle("display"));
    }

    @Test
    void setVisible_true_removesDisplayNone() {
        var el = new HtmlElement("div");
        el.setVisible(false);
        el.setVisible(true);
        assertTrue(el.isVisible());
        assertEquals("", el.getStyle("display"));
    }

    @Test
    void setDisabled_true_addsBooleanAttribute() {
        var el = new HtmlElement("button");
        el.setDisabled(true);
        assertTrue(el.isDisabled());
        assertTrue(el.booleanAttributes().contains("disabled"));
    }

    @Test
    void setDisabled_false_removesBooleanAttribute() {
        var el = new HtmlElement("button");
        el.setDisabled(true);
        el.setDisabled(false);
        assertFalse(el.isDisabled());
        assertFalse(el.booleanAttributes().contains("disabled"));
    }

    // ── Events (deferred binding) ───────────────────────────────────

    @Test
    void addEventHandler_storesDeferredBinding() {
        var el = new HtmlElement("button");
        el.addEventHandler(MouseEvent.CLICK, e -> {});
        assertEquals(1, el.eventBindings().size());
        assertTrue(el.hasEventBindings());
    }

    @Test
    void addEventHandler_returnRegistration_canRemove() {
        var el = new HtmlElement("button");
        var reg = el.addEventHandler(MouseEvent.CLICK, e -> {});
        assertEquals(1, el.eventBindings().size());
        reg.remove();
        assertEquals(0, el.eventBindings().size());
    }

    @Test
    void on_stringEvent_storesDeferredBinding() {
        var el = new HtmlElement("button");
        el.on("click", e -> {});
        assertEquals(1, el.eventBindings().size());
    }

    @Test
    void on_unknownEvent_throwsIAE() {
        var el = new HtmlElement("button");
        assertThrows(IllegalArgumentException.class, () -> el.on("hover", e -> {}));
    }

    @Test
    void onClick_convenience_storesBinding() {
        var el = new HtmlElement("button");
        el.onClick(e -> {});
        assertEquals(1, el.eventBindings().size());
        assertEquals(MouseEvent.CLICK, el.eventBindings().get(0).eventType());
    }

    @Test
    void selector_containsJuxId() {
        var el = new HtmlElement("div");
        assertTrue(el.selector().startsWith("[data-jux-id=\"jux-h-"));
        assertTrue(el.selector().endsWith("\"]"));
    }

    // ── Unsupported operations ──────────────────────────────────────

    @Test
    void getBoundingRect_throwsUnsupported() {
        var el = new HtmlElement("div");
        assertThrows(UnsupportedOperationException.class, el::getBoundingRect);
    }

    @Test
    void evaluate_throwsUnsupported() {
        var el = new HtmlElement("div");
        assertThrows(UnsupportedOperationException.class, () -> el.evaluate("1+1"));
    }

    @Test
    void find_throwsUnsupported() {
        var el = new HtmlElement("div");
        assertThrows(UnsupportedOperationException.class, () -> el.find(".child"));
    }

    @Test
    void nth_throwsUnsupported() {
        var el = new HtmlElement("div");
        assertThrows(UnsupportedOperationException.class, () -> el.nth(0));
    }

    @Test
    void exists_returnsFalse() {
        var el = new HtmlElement("div");
        assertFalse(el.exists());
    }

    @Test
    void count_returnsZero() {
        var el = new HtmlElement("div");
        assertEquals(0, el.count());
    }

    // ── Fluent chaining ─────────────────────────────────────────────

    @Test
    void fluentChaining_allMethodsReturnThis() {
        var el = new HtmlElement("div");
        Element result = el.id("test")
                .className("a", "b")
                .attr("data-x", "1")
                .boolAttr("hidden")
                .data("key", "val")
                .text("hello")
                .style("color", "red")
                .title("tooltip")
                .tabIndex(0)
                .role("button")
                .aria("label", "close")
                .hidden(false)
                .draggable(true)
                .contentEditable(false)
                .spellcheck(false);
        assertSame(el, result);
    }

    // ── toString ────────────────────────────────────────────────────

    @Test
    void toString_withId_includesTagAndId() {
        var el = new HtmlElement("div");
        el.setId("hero");
        assertTrue(el.toString().contains("div"));
        assertTrue(el.toString().contains("#hero"));
    }

    @Test
    void toString_withoutId_includesTag() {
        var el = new HtmlElement("span");
        assertTrue(el.toString().contains("span"));
    }
}
