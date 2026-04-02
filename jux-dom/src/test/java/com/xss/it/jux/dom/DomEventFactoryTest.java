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

import xss.it.jux.base.json.Json;
import xss.it.jux.base.json.JsonObject;
import xss.it.jux.dom.event.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link DomEventFactory} — verifies JSON-to-typed-event conversion
 * for all event types supported by the Java-JS bridge.
 */
class DomEventFactoryTest {

    // ── Mouse Events ──

    @Test
    void fromJson_click_returnsMouseEvent() {
        JsonObject json = Json.object()
                .add("type", "CLICK")
                .add("selector", "#btn")
                .add("timestamp", 1000L)
                .add("clientX", 100.0)
                .add("clientY", 200.0)
                .add("offsetX", 10.0)
                .add("offsetY", 20.0)
                .add("pageX", 100.0)
                .add("pageY", 200.0)
                .add("button", 0)
                .add("buttons", 1)
                .add("ctrlKey", true)
                .add("shiftKey", false)
                .add("altKey", false)
                .add("metaKey", false);

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(MouseEvent.class, event);
        MouseEvent me = (MouseEvent) event;
        assertEquals(MouseEvent.CLICK, me.getEventType());
        assertEquals("#btn", me.getTargetSelector());
        assertEquals(100.0, me.getClientX());
        assertEquals(200.0, me.getClientY());
        assertEquals(10.0, me.getOffsetX());
        assertEquals(20.0, me.getOffsetY());
        assertEquals(0, me.getButton());
        assertEquals(1, me.getButtons());
        assertTrue(me.isCtrlKey());
        assertFalse(me.isShiftKey());
    }

    @Test
    void fromJson_dblclick_returnsMouseEventWithCorrectType() {
        JsonObject json = Json.object()
                .add("type", "DBLCLICK")
                .add("selector", "#area")
                .add("timestamp", 0L);

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(MouseEvent.class, event);
        assertEquals(MouseEvent.DBLCLICK, event.getEventType());
    }

    @Test
    void fromJson_contextmenu_returnsMouseEvent() {
        JsonObject json = Json.object()
                .add("type", "CONTEXTMENU")
                .add("selector", "#panel")
                .add("timestamp", 0L);

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(MouseEvent.class, event);
        assertEquals(MouseEvent.CONTEXTMENU, event.getEventType());
    }

    @Test
    void fromJson_lowercaseType_stillMatches() {
        // The JS bridge might send lowercase; DomEventFactory uppercases it
        JsonObject json = Json.object()
                .add("type", "click")
                .add("selector", "#btn")
                .add("timestamp", 0L);

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(MouseEvent.class, event);
        assertEquals(MouseEvent.CLICK, event.getEventType());
    }

    @Test
    void fromJson_mixedCaseType_stillMatches() {
        JsonObject json = Json.object()
                .add("type", "KeyDown")
                .add("selector", "#input")
                .add("timestamp", 0L);

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(KeyEvent.class, event);
        assertEquals(KeyEvent.KEYDOWN, event.getEventType());
    }

    // ── Keyboard Events ──

    @Test
    void fromJson_keydown_returnsKeyEvent() {
        JsonObject json = Json.object()
                .add("type", "KEYDOWN")
                .add("selector", "#input")
                .add("timestamp", 2000L)
                .add("key", "Enter")
                .add("code", "Enter")
                .add("keyCode", 13)
                .add("repeat", false)
                .add("ctrlKey", false)
                .add("shiftKey", true)
                .add("altKey", false)
                .add("metaKey", false);

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(KeyEvent.class, event);
        KeyEvent ke = (KeyEvent) event;
        assertEquals(KeyEvent.KEYDOWN, ke.getEventType());
        assertEquals("Enter", ke.getKey());
        assertEquals("Enter", ke.getCode());
        assertEquals(13, ke.getKeyCode());
        assertFalse(ke.isRepeat());
        assertTrue(ke.isShiftKey());
    }

    @Test
    void fromJson_keyup_returnsCorrectType() {
        JsonObject json = Json.object()
                .add("type", "KEYUP")
                .add("selector", "#x")
                .add("timestamp", 0L)
                .add("key", "a")
                .add("code", "KeyA");

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(KeyEvent.class, event);
        assertEquals(KeyEvent.KEYUP, event.getEventType());
    }

    // ── Input Events ──

    @Test
    void fromJson_input_returnsInputEvent() {
        JsonObject json = Json.object()
                .add("type", "INPUT")
                .add("selector", "#field")
                .add("timestamp", 0L)
                .add("value", "hello world");

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(InputEvent.class, event);
        InputEvent ie = (InputEvent) event;
        assertEquals(InputEvent.INPUT, ie.getEventType());
        assertEquals("hello world", ie.getValue());
    }

    @Test
    void fromJson_change_returnsInputEventWithChangeType() {
        JsonObject json = Json.object()
                .add("type", "CHANGE")
                .add("selector", "#select")
                .add("timestamp", 0L)
                .add("value", "option2");

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(InputEvent.class, event);
        assertEquals(InputEvent.CHANGE, event.getEventType());
        assertEquals("option2", ((InputEvent) event).getValue());
    }

    // ── Focus Events ──

    @Test
    void fromJson_focus_returnsFocusEvent() {
        JsonObject json = Json.object()
                .add("type", "FOCUS")
                .add("selector", "#input")
                .add("timestamp", 0L)
                .add("relatedTarget", "#other-input");

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(FocusEvent.class, event);
        FocusEvent fe = (FocusEvent) event;
        assertEquals(FocusEvent.FOCUS, fe.getEventType());
        assertEquals("#other-input", fe.getRelatedTargetSelector());
    }

    @Test
    void fromJson_blur_returnsFocusEvent() {
        JsonObject json = Json.object()
                .add("type", "BLUR")
                .add("selector", "#input")
                .add("timestamp", 0L);

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(FocusEvent.class, event);
        assertEquals(FocusEvent.BLUR, event.getEventType());
    }

    // ── Scroll Events ──

    @Test
    void fromJson_scroll_returnsScrollEvent() {
        JsonObject json = Json.object()
                .add("type", "SCROLL")
                .add("selector", "#container")
                .add("timestamp", 0L)
                .add("scrollX", 0.0)
                .add("scrollY", 150.0)
                .add("scrollTop", 150.0)
                .add("scrollLeft", 0.0);

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(ScrollEvent.class, event);
        ScrollEvent se = (ScrollEvent) event;
        assertEquals(ScrollEvent.SCROLL, se.getEventType());
        assertEquals(150.0, se.getScrollY());
        assertEquals(150.0, se.getElementScrollTop());
    }

    // ── Drag Events ──

    @Test
    void fromJson_drop_returnsDragEvent() {
        JsonObject json = Json.object()
                .add("type", "DROP")
                .add("selector", "#dropzone")
                .add("timestamp", 0L)
                .add("clientX", 50.0)
                .add("clientY", 60.0);

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(DragEvent.class, event);
        assertEquals(DragEvent.DROP, event.getEventType());
    }

    @Test
    void fromJson_dragstart_returnsDragEvent() {
        JsonObject json = Json.object()
                .add("type", "DRAGSTART")
                .add("selector", "#draggable")
                .add("timestamp", 0L);

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(DragEvent.class, event);
        assertEquals(DragEvent.DRAGSTART, event.getEventType());
    }

    // ── Fallback ──

    @Test
    void fromJson_unknownType_returnsDomEventAny() {
        JsonObject json = Json.object()
                .add("type", "CUSTOM_UNKNOWN_EVENT")
                .add("selector", "#x")
                .add("timestamp", 0L);

        DomEvent event = DomEventFactory.fromJson(json);

        assertEquals(DomEvent.ANY, event.getEventType());
    }

    @Test
    void fromJson_emptyType_returnsDomEventAny() {
        JsonObject json = Json.object()
                .add("type", "")
                .add("selector", "#x")
                .add("timestamp", 0L);

        DomEvent event = DomEventFactory.fromJson(json);

        assertEquals(DomEvent.ANY, event.getEventType());
    }

    @Test
    void fromJson_missingType_returnsDomEventAny() {
        JsonObject json = Json.object()
                .add("selector", "#x")
                .add("timestamp", 0L);

        DomEvent event = DomEventFactory.fromJson(json);

        assertEquals(DomEvent.ANY, event.getEventType());
    }

    // ── Default values for missing fields ──

    @Test
    void fromJson_mouseEvent_missingFields_defaultsToZero() {
        JsonObject json = Json.object()
                .add("type", "CLICK")
                .add("selector", "#btn")
                .add("timestamp", 0L);
        // No clientX, clientY, etc.

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(MouseEvent.class, event);
        MouseEvent me = (MouseEvent) event;
        assertEquals(0.0, me.getClientX());
        assertEquals(0.0, me.getClientY());
        assertEquals(0, me.getButton());
        assertFalse(me.isCtrlKey());
    }

    @Test
    void fromJson_keyEvent_missingFields_defaultsToEmpty() {
        JsonObject json = Json.object()
                .add("type", "KEYDOWN")
                .add("selector", "#x")
                .add("timestamp", 0L);
        // No key, code, etc.

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(KeyEvent.class, event);
        KeyEvent ke = (KeyEvent) event;
        assertEquals("", ke.getKey());
        assertEquals("", ke.getCode());
        assertEquals(0, ke.getKeyCode());
        assertFalse(ke.isRepeat());
    }

    @Test
    void fromJson_inputEvent_missingValue_defaultsToEmpty() {
        JsonObject json = Json.object()
                .add("type", "INPUT")
                .add("selector", "#x")
                .add("timestamp", 0L);

        DomEvent event = DomEventFactory.fromJson(json);

        assertInstanceOf(InputEvent.class, event);
        assertEquals("", ((InputEvent) event).getValue());
    }

    // ── All mouse event types ──

    @Test
    void fromJson_allMouseTypes_correctEventType() {
        String[] types = {"CLICK", "DBLCLICK", "MOUSEDOWN", "MOUSEUP",
                "MOUSEMOVE", "MOUSEENTER", "MOUSELEAVE", "CONTEXTMENU"};
        EventType<?>[] expected = {MouseEvent.CLICK, MouseEvent.DBLCLICK,
                MouseEvent.MOUSEDOWN, MouseEvent.MOUSEUP, MouseEvent.MOUSEMOVE,
                MouseEvent.MOUSEENTER, MouseEvent.MOUSELEAVE, MouseEvent.CONTEXTMENU};

        for (int i = 0; i < types.length; i++) {
            JsonObject json = Json.object()
                    .add("type", types[i])
                    .add("selector", "#x")
                    .add("timestamp", 0L);

            DomEvent event = DomEventFactory.fromJson(json);

            assertInstanceOf(MouseEvent.class, event, "Type " + types[i] + " should be MouseEvent");
            assertEquals(expected[i], event.getEventType(),
                    "Type " + types[i] + " should map to correct EventType");
        }
    }

    // ── All keyboard event types ──

    @Test
    void fromJson_allKeyTypes_correctEventType() {
        String[] types = {"KEYDOWN", "KEYUP", "KEYPRESS"};
        EventType<?>[] expected = {KeyEvent.KEYDOWN, KeyEvent.KEYUP, KeyEvent.KEYPRESS};

        for (int i = 0; i < types.length; i++) {
            JsonObject json = Json.object()
                    .add("type", types[i])
                    .add("selector", "#x")
                    .add("timestamp", 0L);

            DomEvent event = DomEventFactory.fromJson(json);

            assertInstanceOf(KeyEvent.class, event);
            assertEquals(expected[i], event.getEventType());
        }
    }

    // ── All focus event types ──

    @Test
    void fromJson_allFocusTypes_correctEventType() {
        String[] types = {"FOCUS", "BLUR", "FOCUSIN", "FOCUSOUT"};
        EventType<?>[] expected = {FocusEvent.FOCUS, FocusEvent.BLUR,
                FocusEvent.FOCUSIN, FocusEvent.FOCUSOUT};

        for (int i = 0; i < types.length; i++) {
            JsonObject json = Json.object()
                    .add("type", types[i])
                    .add("selector", "#x")
                    .add("timestamp", 0L);

            DomEvent event = DomEventFactory.fromJson(json);

            assertInstanceOf(FocusEvent.class, event);
            assertEquals(expected[i], event.getEventType());
        }
    }

    // ── All drag event types ──

    @Test
    void fromJson_allDragTypes_correctEventType() {
        String[] types = {"DRAGSTART", "DRAG", "DRAGEND", "DRAGOVER", "DROP"};
        EventType<?>[] expected = {DragEvent.DRAGSTART, DragEvent.DRAG,
                DragEvent.DRAGEND, DragEvent.DRAGOVER, DragEvent.DROP};

        for (int i = 0; i < types.length; i++) {
            JsonObject json = Json.object()
                    .add("type", types[i])
                    .add("selector", "#x")
                    .add("timestamp", 0L);

            DomEvent event = DomEventFactory.fromJson(json);

            assertInstanceOf(DragEvent.class, event);
            assertEquals(expected[i], event.getEventType());
        }
    }

    // ── Timestamp handling ──

    @Test
    void fromJson_missingTimestamp_usesCurrentTime() {
        JsonObject json = Json.object()
                .add("type", "CLICK")
                .add("selector", "#x");

        long before = System.currentTimeMillis();
        DomEvent event = DomEventFactory.fromJson(json);
        long after = System.currentTimeMillis();

        assertTrue(event.getTimestamp() >= before && event.getTimestamp() <= after,
                "Missing timestamp should default to current time");
    }

    @Test
    void fromJson_selectorPreserved() {
        JsonObject json = Json.object()
                .add("type", "CLICK")
                .add("selector", "div.container > button.primary:nth-child(2)")
                .add("timestamp", 0L);

        DomEvent event = DomEventFactory.fromJson(json);

        assertEquals("div.container > button.primary:nth-child(2)", event.getTargetSelector());
    }
}
