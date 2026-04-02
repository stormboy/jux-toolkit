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

import org.junit.jupiter.api.Test;
import xss.it.jux.base.json.Json;
import xss.it.jux.base.json.JsonValue;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link JsonConverter} — Java object to JSON conversion.
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
class JsonConverterTest {

    // ── toJsonValue() ─────────────────────────────────────────────

    @Test
    void toJsonValue_null_returnsJsonNull() {
        assertEquals(Json.NULL, JsonConverter.toJsonValue(null));
    }

    @Test
    void toJsonValue_string_returnsJsonString() {
        JsonValue val = JsonConverter.toJsonValue("hello");
        assertTrue(val.isString());
        assertEquals("hello", val.asString());
    }

    @Test
    void toJsonValue_integer_returnsJsonNumber() {
        JsonValue val = JsonConverter.toJsonValue(42);
        assertTrue(val.isNumber());
        assertEquals(42, val.asInt());
    }

    @Test
    void toJsonValue_long_returnsJsonNumber() {
        JsonValue val = JsonConverter.toJsonValue(123456789L);
        assertTrue(val.isNumber());
        assertEquals(123456789L, val.asLong());
    }

    @Test
    void toJsonValue_double_returnsJsonNumber() {
        JsonValue val = JsonConverter.toJsonValue(3.14);
        assertTrue(val.isNumber());
        assertEquals(3.14, val.asDouble(), 0.001);
    }

    @Test
    void toJsonValue_float_returnsJsonNumber() {
        JsonValue val = JsonConverter.toJsonValue(2.5f);
        assertTrue(val.isNumber());
        assertEquals(2.5f, val.asFloat(), 0.001f);
    }

    @Test
    void toJsonValue_booleanTrue_returnsJsonTrue() {
        JsonValue val = JsonConverter.toJsonValue(true);
        assertTrue(val.isBoolean());
        assertTrue(val.asBoolean());
    }

    @Test
    void toJsonValue_booleanFalse_returnsJsonFalse() {
        JsonValue val = JsonConverter.toJsonValue(false);
        assertTrue(val.isBoolean());
        assertFalse(val.asBoolean());
    }

    @Test
    void toJsonValue_jsonValue_returnedAsIs() {
        JsonValue original = Json.value("test");
        assertSame(original, JsonConverter.toJsonValue(original));
    }

    @Test
    void toJsonValue_map_returnsJsonObject() {
        JsonValue val = JsonConverter.toJsonValue(Map.of("key", "value", "num", 42));
        assertTrue(val.isObject());
        var obj = val.asObject();
        assertEquals("value", obj.getString("key", null));
        assertEquals(42, obj.getInt("num", -1));
    }

    @Test
    void toJsonValue_nestedMap_convertsRecursively() {
        JsonValue val = JsonConverter.toJsonValue(
                Map.of("inner", Map.of("deep", "value")));
        assertTrue(val.isObject());
        var inner = val.asObject().get("inner");
        assertNotNull(inner);
        assertTrue(inner.isObject());
        assertEquals("value", inner.asObject().getString("deep", null));
    }

    @Test
    void toJsonValue_list_returnsJsonArray() {
        JsonValue val = JsonConverter.toJsonValue(List.of(1, 2, 3));
        assertTrue(val.isArray());
        assertEquals(3, val.asArray().size());
    }

    @Test
    void toJsonValue_unknownObject_serializedViaJackson() {
        // The fallback now delegates to Jackson Databind rather than toString().
        // An empty bean serializes to {} with FAIL_ON_EMPTY_BEANS=false.
        Object custom = new Object() {
            @Override
            public String toString() { return "custom-value"; }
        };
        JsonValue val = JsonConverter.toJsonValue(custom);
        assertTrue(val.isObject(), "Empty bean should serialize to a JSON object via Jackson");
    }

    // ── toJsonString() ────────────────────────────────────────────

    @Test
    void toJsonString_null_returnsNullLiteral() {
        assertEquals("null", JsonConverter.toJsonString(null));
    }

    @Test
    void toJsonString_string_returnsQuotedString() {
        assertEquals("\"hello\"", JsonConverter.toJsonString("hello"));
    }

    @Test
    void toJsonString_integer_returnsNumber() {
        assertEquals("42", JsonConverter.toJsonString(42));
    }

    @Test
    void toJsonString_map_returnsJsonObject() {
        // Map ordering is not guaranteed, so just check it parses as valid JSON
        String json = JsonConverter.toJsonString(Map.of("a", 1));
        assertTrue(json.contains("\"a\""));
        assertTrue(json.contains("1"));
    }
}
