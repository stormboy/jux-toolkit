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

import xss.it.jux.base.json.JsonObject;
import xss.it.jux.base.json.JsonValue;
import xss.it.jux.dom.event.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Creates typed {@link DomEvent} instances from JSON payloads received
 * via the {@code __jux_dom_event} IPC channel.
 *
 * <p>The JS bridge serializes DOM events into a flat JSON object with a
 * {@code type} field and event-specific properties. This factory maps the
 * type string to the correct Java event class and extracts all fields.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
public final class DomEventFactory {

    private DomEventFactory() {}

    /** Placeholder source object for events created from IPC. */
    private static final Object IPC_SOURCE = "ipc";

    /**
     * Creates a typed {@link DomEvent} from the given JSON payload.
     *
     * @param json the JSON object from the JS bridge containing event data
     * @return a typed DomEvent, or a generic DomEvent if the type is unknown
     */
    public static DomEvent fromJson(JsonObject json) {
        String type = json.getString("type", "").toUpperCase();
        String selector = json.getString("selector", "");
        long timestamp = json.getLong("timestamp", System.currentTimeMillis());

        return switch (type) {
            // Mouse events
            case "CLICK", "DBLCLICK", "MOUSEDOWN", "MOUSEUP",
                 "MOUSEMOVE", "MOUSEENTER", "MOUSELEAVE", "CONTEXTMENU" ->
                createMouseEvent(type, selector, timestamp, json);

            // Keyboard events
            case "KEYDOWN", "KEYUP", "KEYPRESS" ->
                createKeyEvent(type, selector, timestamp, json);

            // Input events
            case "INPUT", "CHANGE" ->
                createInputEvent(type, selector, timestamp, json);

            // Focus events
            case "FOCUS", "BLUR", "FOCUSIN", "FOCUSOUT" ->
                createFocusEvent(type, selector, timestamp, json);

            // Scroll events
            case "SCROLL" ->
                createScrollEvent(selector, timestamp, json);

            // Drag events
            case "DRAGSTART", "DRAG", "DRAGEND", "DRAGOVER", "DRAGENTER", "DRAGLEAVE", "DROP" ->
                createDragEvent(type, selector, timestamp, json);

            // Fallback — generic DomEvent
            default -> new DomEvent(DomEvent.ANY, IPC_SOURCE, selector, timestamp);
        };
    }

    private static MouseEvent createMouseEvent(String type, String selector,
                                                long timestamp, JsonObject json) {
        EventType<MouseEvent> eventType = switch (type) {
            case "CLICK" -> MouseEvent.CLICK;
            case "DBLCLICK" -> MouseEvent.DBLCLICK;
            case "MOUSEDOWN" -> MouseEvent.MOUSEDOWN;
            case "MOUSEUP" -> MouseEvent.MOUSEUP;
            case "MOUSEMOVE" -> MouseEvent.MOUSEMOVE;
            case "MOUSEENTER" -> MouseEvent.MOUSEENTER;
            case "MOUSELEAVE" -> MouseEvent.MOUSELEAVE;
            case "CONTEXTMENU" -> MouseEvent.CONTEXTMENU;
            default -> MouseEvent.ANY;
        };
        return new MouseEvent(eventType, IPC_SOURCE, selector, timestamp,
            json.getDouble("clientX", 0), json.getDouble("clientY", 0),
            json.getDouble("offsetX", 0), json.getDouble("offsetY", 0),
            json.getDouble("pageX", 0), json.getDouble("pageY", 0),
            json.getInt("button", 0), json.getInt("buttons", 0),
            json.getBoolean("ctrlKey", false), json.getBoolean("shiftKey", false),
            json.getBoolean("altKey", false), json.getBoolean("metaKey", false));
    }

    private static KeyEvent createKeyEvent(String type, String selector,
                                            long timestamp, JsonObject json) {
        EventType<KeyEvent> eventType = switch (type) {
            case "KEYDOWN" -> KeyEvent.KEYDOWN;
            case "KEYUP" -> KeyEvent.KEYUP;
            case "KEYPRESS" -> KeyEvent.KEYPRESS;
            default -> KeyEvent.ANY;
        };
        return new KeyEvent(eventType, IPC_SOURCE, selector, timestamp,
            json.getString("key", ""),
            json.getString("code", ""),
            json.getInt("keyCode", 0),
            json.getBoolean("repeat", false),
            json.getBoolean("ctrlKey", false), json.getBoolean("shiftKey", false),
            json.getBoolean("altKey", false), json.getBoolean("metaKey", false));
    }

    private static InputEvent createInputEvent(String type, String selector,
                                                long timestamp, JsonObject json) {
        EventType<InputEvent> eventType = switch (type) {
            case "INPUT" -> InputEvent.INPUT;
            case "CHANGE" -> InputEvent.CHANGE;
            default -> InputEvent.ANY;
        };
        return new InputEvent(eventType, IPC_SOURCE, selector, timestamp,
            json.getString("value", ""));
    }

    private static FocusEvent createFocusEvent(String type, String selector,
                                                long timestamp, JsonObject json) {
        EventType<FocusEvent> eventType = switch (type) {
            case "FOCUS" -> FocusEvent.FOCUS;
            case "BLUR" -> FocusEvent.BLUR;
            case "FOCUSIN" -> FocusEvent.FOCUSIN;
            case "FOCUSOUT" -> FocusEvent.FOCUSOUT;
            default -> FocusEvent.ANY;
        };
        return new FocusEvent(eventType, IPC_SOURCE, selector, timestamp,
            json.getString("relatedTarget", ""));
    }

    private static ScrollEvent createScrollEvent(String selector,
                                                  long timestamp, JsonObject json) {
        return new ScrollEvent(ScrollEvent.SCROLL, IPC_SOURCE, selector, timestamp,
            json.getDouble("scrollX", 0), json.getDouble("scrollY", 0),
            json.getDouble("scrollTop", 0), json.getDouble("scrollLeft", 0));
    }

    private static DragEvent createDragEvent(String type, String selector,
                                              long timestamp, JsonObject json) {
        EventType<DragEvent> eventType = switch (type) {
            case "DRAGSTART" -> DragEvent.DRAGSTART;
            case "DRAG" -> DragEvent.DRAG;
            case "DRAGEND" -> DragEvent.DRAGEND;
            case "DRAGOVER" -> DragEvent.DRAGOVER;
            case "DRAGENTER" -> DragEvent.DRAGENTER;
            case "DRAGLEAVE" -> DragEvent.DRAGLEAVE;
            case "DROP" -> DragEvent.DROP;
            default -> DragEvent.ANY;
        };
        // Parse dataTransfer types array if present
        List<String> types = Collections.emptyList();
        Map<String, String> data = Collections.emptyMap();

        JsonValue typesVal = json.get("dataTransferTypes");
        if (typesVal != null && typesVal.isArray()) {
            var arr = typesVal.asArray();
            types = new ArrayList<>(arr.size());
            for (int i = 0; i < arr.size(); i++) {
                types.add(arr.get(i).asString());
            }
        }

        JsonValue dataVal = json.get("dataTransferData");
        if (dataVal != null && dataVal.isObject()) {
            var obj = dataVal.asObject();
            data = new HashMap<>();
            for (var member : obj) {
                data.put(member.getName(), member.getValue().asString());
            }
        }

        return new DragEvent(eventType, IPC_SOURCE, selector, timestamp,
            json.getDouble("clientX", 0), json.getDouble("clientY", 0),
            types, data);
    }
}
