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

package com.xss.it.jux.ui.js;

import com.xss.it.jux.ui.databind.Databind;
import xss.it.jux.base.json.Json;
import xss.it.jux.base.json.JsonObject;
import xss.it.jux.base.json.JsonValue;

import java.util.Map;

/**
 * Converts Java objects to {@link JsonValue} instances for safe embedding
 * in JavaScript code evaluated by the webview.
 *
 * <p>Uses the jux-base {@link Json} API for all serialization, ensuring
 * proper escaping and formatting. This centralizes the Java-to-JSON
 * conversion logic used by {@code Window.send()}, {@code Window.emit()},
 * and other UI-layer code that needs to pass data to JavaScript.</p>
 *
 * <p>This class is internal to the {@code jux-ui} module and must not be
 * exposed in the public API.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
public final class JsonConverter {

    /** Private constructor to prevent instantiation. */
    private JsonConverter() {}

    /**
     * Converts a Java object to a {@link JsonValue}.
     *
     * <p>Supported types:</p>
     * <ul>
     *   <li>{@code null} → {@link Json#NULL}</li>
     *   <li>{@link JsonValue} → returned as-is</li>
     *   <li>{@link String} → JSON string (properly escaped)</li>
     *   <li>{@link Integer} → JSON number</li>
     *   <li>{@link Long} → JSON number</li>
     *   <li>{@link Float} → JSON number</li>
     *   <li>{@link Double} → JSON number</li>
     *   <li>{@link Boolean} → JSON boolean</li>
     *   <li>{@link Map} → JSON object (keys converted to strings, values converted recursively)</li>
     *   <li>{@link Iterable} → JSON array (elements converted recursively)</li>
     *   <li>Other → serialized via Jackson Databind (POJOs, records, enums, etc.)</li>
     * </ul>
     *
     * @param data the Java object to convert; may be {@code null}
     * @return the JSON value representation
     */
    public static JsonValue toJsonValue(Object data) {
        if (data == null) return Json.NULL;
        if (data instanceof JsonValue jv) return jv;
        if (data instanceof String s) return Json.value(s);
        if (data instanceof Integer i) return Json.value(i);
        if (data instanceof Long l) return Json.value(l);
        if (data instanceof Float f) return Json.value(f);
        if (data instanceof Double d) return Json.value(d);
        if (data instanceof Boolean b) return Json.value(b);
        if (data instanceof Map<?, ?> map) {
            JsonObject obj = Json.object();
            for (var entry : map.entrySet()) {
                obj.add(String.valueOf(entry.getKey()), toJsonValue(entry.getValue()));
            }
            return obj;
        }
        if (data instanceof Iterable<?> iter) {
            var arr = Json.array();
            for (Object item : iter) {
                arr.add(toJsonValue(item));
            }
            return arr;
        }
        // Fallback: serialize via Jackson Databind (POJOs, records, enums, etc.)
        return Databind.toJsonValue(data);
    }

    /**
     * Converts a Java object to its JSON string representation.
     *
     * <p>Shorthand for {@code toJsonValue(data).toString()}.</p>
     *
     * @param data the Java object to convert; may be {@code null}
     * @return the JSON string (e.g. {@code {"count":42}}, {@code "hello"}, {@code null})
     */
    public static String toJsonString(Object data) {
        return toJsonValue(data).toString();
    }
}
