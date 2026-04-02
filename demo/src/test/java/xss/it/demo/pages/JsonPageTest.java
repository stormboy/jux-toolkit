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

package xss.it.demo.pages;

import org.junit.jupiter.api.Test;
import xss.it.jux.base.json.Json;
import xss.it.jux.base.json.JsonArray;
import xss.it.jux.base.json.JsonObject;
import xss.it.jux.base.json.JsonValue;
import xss.it.jux.base.json.WriterConfig;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for JSON features demonstrated in {@link JsonPage}.
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
class JsonPageTest {

    // ── Json.parse() ──

    @Test
    void parse_validObject_returnsJsonObject() {
        JsonValue value = Json.parse("{\"name\":\"Jux\"}");
        assertTrue(value.isObject());
        assertEquals("Jux", value.asObject().getString("name", ""));
    }

    @Test
    void parse_validArray_returnsJsonArray() {
        JsonValue value = Json.parse("[1,2,3]");
        assertTrue(value.isArray());
        assertEquals(3, value.asArray().size());
    }

    @Test
    void parse_string_returnsJsonString() {
        JsonValue value = Json.parse("\"hello\"");
        assertTrue(value.isString());
        assertEquals("hello", value.asString());
    }

    @Test
    void parse_number_returnsJsonNumber() {
        JsonValue value = Json.parse("42");
        assertTrue(value.isNumber());
        assertEquals(42, value.asInt());
    }

    @Test
    void parse_boolean_returnsJsonBoolean() {
        JsonValue value = Json.parse("true");
        assertTrue(value.isBoolean());
        assertTrue(value.asBoolean());
    }

    @Test
    void parse_null_returnsJsonNull() {
        JsonValue value = Json.parse("null");
        assertTrue(value.isNull());
    }

    // ── Json.object() builder ──

    @Test
    void objectBuilder_addStringAndInt_createsCorrectObject() {
        JsonObject obj = Json.object()
                .add("name", "Jux Toolkit")
                .add("version", 1);

        assertEquals("Jux Toolkit", obj.getString("name", ""));
        assertEquals(1, obj.getInt("version", 0));
    }

    @Test
    void objectBuilder_addBoolean_createsCorrectObject() {
        JsonObject obj = Json.object()
                .add("active", true);

        assertTrue(obj.getBoolean("active", false));
    }

    @Test
    void objectBuilder_addNestedObject_createsCorrectStructure() {
        JsonObject obj = Json.object()
                .add("config", Json.object().add("theme", "dark"));

        assertEquals("dark", obj.get("config").asObject().getString("theme", ""));
    }

    // ── Json.array() builder ──

    @Test
    void arrayBuilder_addElements_createsCorrectArray() {
        JsonArray arr = Json.array()
                .add("properties")
                .add("events")
                .add("dom");

        assertEquals(3, arr.size());
        assertEquals("properties", arr.get(0).asString());
    }

    @Test
    void arrayBuilder_addMixedTypes_works() {
        JsonArray arr = Json.array()
                .add("text")
                .add(42)
                .add(true);

        assertEquals(3, arr.size());
        assertTrue(arr.get(0).isString());
        assertTrue(arr.get(1).isNumber());
        assertTrue(arr.get(2).isBoolean());
    }

    // ── toString / PrettyPrint ──

    @Test
    void object_toString_returnsMinimalJson() {
        JsonObject obj = Json.object().add("k", "v");
        String json = obj.toString();
        assertFalse(json.contains("\n"), "Minimal output should not contain newlines");
        assertTrue(json.contains("\"k\""));
        assertTrue(json.contains("\"v\""));
    }

    @Test
    void object_prettyPrint_containsNewlines() {
        JsonObject obj = Json.object().add("k", "v");
        String pretty = obj.toString(WriterConfig.PRETTY_PRINT);
        assertTrue(pretty.contains("\n"), "Pretty output should contain newlines");
    }

    // ── Round-trip ──

    @Test
    void parseAndSerialize_roundTrip_preservesData() {
        String original = "{\"name\":\"Jux\",\"version\":1,\"features\":[\"dom\",\"ipc\"]}";
        JsonValue parsed = Json.parse(original);
        String serialized = parsed.toString();
        JsonValue reparsed = Json.parse(serialized);

        assertEquals("Jux", reparsed.asObject().getString("name", ""));
        assertEquals(1, reparsed.asObject().getInt("version", 0));
        assertEquals(2, reparsed.asObject().get("features").asArray().size());
    }
}
