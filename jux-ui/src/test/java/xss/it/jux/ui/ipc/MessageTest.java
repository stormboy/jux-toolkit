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

package xss.it.jux.ui.ipc;

import org.junit.jupiter.api.Test;
import xss.it.jux.base.json.JsonArray;
import xss.it.jux.base.json.JsonValue;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link Message} — the fire-and-forget message payload class.
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
class MessageTest {

    // ── Factory ───────────────────────────────────────────────────

    @Test
    void of_validChannelAndJson_createsMessage() {
        Message msg = Message.of("test", "{\"key\":\"value\"}");
        assertNotNull(msg);
        assertEquals("test", msg.channel());
    }

    @Test
    void of_nullChannel_throwsNpe() {
        assertThrows(NullPointerException.class, () -> Message.of(null, "{}"));
    }

    @Test
    void of_nullJson_defaultsToEmptyObject() {
        Message msg = Message.of("ch", null);
        assertEquals("{}", msg.rawJson());
    }

    @Test
    void of_emptyJson_defaultsToEmptyObject() {
        Message msg = Message.of("ch", "");
        assertEquals("{}", msg.rawJson());
    }

    // ── channel() ─────────────────────────────────────────────────

    @Test
    void channel_returnsChannelName() {
        Message msg = Message.of("user:login", "{}");
        assertEquals("user:login", msg.channel());
    }

    // ── rawJson() ─────────────────────────────────────────────────

    @Test
    void rawJson_returnsOriginalPayload() {
        String json = "{\"name\":\"Jux\",\"version\":1}";
        Message msg = Message.of("ch", json);
        assertEquals(json, msg.rawJson());
    }

    // ── getString() ───────────────────────────────────────────────

    @Test
    void getString_existingKey_returnsValue() {
        Message msg = Message.of("ch", "{\"name\":\"Jux\"}");
        assertEquals("Jux", msg.getString("name"));
    }

    @Test
    void getString_missingKey_throwsIllegalArgument() {
        Message msg = Message.of("ch", "{\"name\":\"Jux\"}");
        assertThrows(IllegalArgumentException.class, () -> msg.getString("missing"));
    }

    @Test
    void getString_nullKey_throwsNpe() {
        Message msg = Message.of("ch", "{\"name\":\"Jux\"}");
        assertThrows(NullPointerException.class, () -> msg.getString(null));
    }

    @Test
    void getString_numberValue_returnsStringRepresentation() {
        Message msg = Message.of("ch", "{\"count\":42}");
        // Numbers are returned as their string representation
        assertEquals("42", msg.getString("count"));
    }

    // ── getInt() ──────────────────────────────────────────────────

    @Test
    void getInt_validIntKey_returnsInt() {
        Message msg = Message.of("ch", "{\"count\":42}");
        assertEquals(42, msg.getInt("count"));
    }

    @Test
    void getInt_missingKey_throwsIllegalArgument() {
        Message msg = Message.of("ch", "{}");
        assertThrows(IllegalArgumentException.class, () -> msg.getInt("count"));
    }

    // ── getLong() ─────────────────────────────────────────────────

    @Test
    void getLong_validLongKey_returnsLong() {
        Message msg = Message.of("ch", "{\"ts\":1234567890123}");
        assertEquals(1234567890123L, msg.getLong("ts"));
    }

    // ── getDouble() ───────────────────────────────────────────────

    @Test
    void getDouble_validDoubleKey_returnsDouble() {
        Message msg = Message.of("ch", "{\"pi\":3.14}");
        assertEquals(3.14, msg.getDouble("pi"), 0.001);
    }

    // ── getBoolean() ──────────────────────────────────────────────

    @Test
    void getBoolean_trueValue_returnsTrue() {
        Message msg = Message.of("ch", "{\"active\":true}");
        assertTrue(msg.getBoolean("active"));
    }

    @Test
    void getBoolean_falseValue_returnsFalse() {
        Message msg = Message.of("ch", "{\"active\":false}");
        assertFalse(msg.getBoolean("active"));
    }

    // ── get() typed ───────────────────────────────────────────────

    @Test
    void get_stringType_returnsString() {
        Message msg = Message.of("ch", "{\"name\":\"Jux\"}");
        assertEquals("Jux", msg.get("name", String.class));
    }

    @Test
    void get_integerType_returnsInteger() {
        Message msg = Message.of("ch", "{\"count\":42}");
        assertEquals(42, msg.get("count", Integer.class));
    }

    @Test
    void get_booleanType_returnsBoolean() {
        Message msg = Message.of("ch", "{\"ok\":true}");
        assertTrue(msg.get("ok", Boolean.class));
    }

    @Test
    void get_jsonValueType_returnsJsonValue() {
        Message msg = Message.of("ch", "{\"nested\":{\"a\":1}}");
        JsonValue val = msg.get("nested", JsonValue.class);
        assertNotNull(val);
        assertTrue(val.isObject());
    }

    @Test
    void get_jsonArrayType_returnsJsonArray() {
        Message msg = Message.of("ch", "{\"items\":[1,2,3]}");
        JsonArray arr = msg.get("items", JsonArray.class);
        assertNotNull(arr);
        assertEquals(3, arr.size());
    }

    @Test
    void get_pojoType_deserializesViaDatabind() {
        Message msg = Message.of("ch", "{\"user\":{\"name\":\"Alice\",\"age\":30}}");
        var user = msg.get("user", TestPojos.User.class);
        assertEquals("Alice", user.getName());
        assertEquals(30, user.getAge());
    }

    // ── getOptional() ─────────────────────────────────────────────

    @Test
    void getOptional_presentKey_returnsValue() {
        Message msg = Message.of("ch", "{\"name\":\"Jux\"}");
        Optional<String> opt = msg.getOptional("name", String.class);
        assertTrue(opt.isPresent());
        assertEquals("Jux", opt.get());
    }

    @Test
    void getOptional_missingKey_returnsEmpty() {
        Message msg = Message.of("ch", "{}");
        Optional<String> opt = msg.getOptional("missing", String.class);
        assertTrue(opt.isEmpty());
    }

    @Test
    void getOptional_nullValue_returnsEmpty() {
        Message msg = Message.of("ch", "{\"key\":null}");
        Optional<String> opt = msg.getOptional("key", String.class);
        assertTrue(opt.isEmpty());
    }

    // ── payload() ─────────────────────────────────────────────────

    @Test
    void payload_returnsJsonObject() {
        Message msg = Message.of("ch", "{\"a\":1,\"b\":\"two\"}");
        var obj = msg.payload();
        assertNotNull(obj);
        assertEquals(1, obj.getInt("a", -1));
        assertEquals("two", obj.getString("b", null));
    }

    // ── as() — POJO deserialization ─────────────────────────────

    @Test
    void as_pojoClass_deserializesEntirePayload() {
        Message msg = Message.of("ch", "{\"name\":\"Bob\",\"age\":25}");
        var user = msg.as(TestPojos.User.class);
        assertEquals("Bob", user.getName());
        assertEquals(25, user.getAge());
    }

    @Test
    void as_recordClass_deserializesEntirePayload() {
        Message msg = Message.of("ch", "{\"x\":1.0,\"y\":2.0}");
        var point = msg.as(TestPojos.Point.class);
        assertEquals(1.0, point.x());
        assertEquals(2.0, point.y());
    }

    @Test
    void as_typeReference_deserializesGenericType() {
        Message msg = Message.of("ch", "{\"data\":{\"name\":\"Eve\",\"age\":22},\"status\":\"ok\"}");
        var ref = new TypeReference<TestPojos.Res<TestPojos.User>>() {};
        var res = msg.as(ref);
        assertEquals("ok", res.getStatus());
        assertEquals("Eve", res.getData().getName());
    }

    @Test
    void as_nullClass_throwsNpe() {
        Message msg = Message.of("ch", "{}");
        assertThrows(NullPointerException.class, () -> msg.as((Class<?>) null));
    }

    @Test
    void as_nullTypeRef_throwsNpe() {
        Message msg = Message.of("ch", "{}");
        assertThrows(NullPointerException.class, () -> msg.as((TypeReference<?>) null));
    }

    // ── get() with TypeReference ──────────────────────────────────

    @Test
    void get_typeReference_deserializesGenericField() {
        Message msg = Message.of("ch", "{\"items\":[{\"name\":\"A\",\"age\":1},{\"name\":\"B\",\"age\":2}]}");
        var ref = new TypeReference<java.util.List<TestPojos.User>>() {};
        var users = msg.get("items", ref);
        assertEquals(2, users.size());
        assertEquals("A", users.get(0).getName());
    }

    @Test
    void getOptional_typeReference_presentKey_returnsValue() {
        Message msg = Message.of("ch", "{\"user\":{\"name\":\"Test\",\"age\":10}}");
        var ref = new TypeReference<TestPojos.User>() {};
        var opt = msg.getOptional("user", ref);
        assertTrue(opt.isPresent());
        assertEquals("Test", opt.get().getName());
    }

    @Test
    void getOptional_typeReference_missingKey_returnsEmpty() {
        Message msg = Message.of("ch", "{}");
        var ref = new TypeReference<TestPojos.User>() {};
        assertTrue(msg.getOptional("missing", ref).isEmpty());
    }

    // ── Edge cases ────────────────────────────────────────────────

    @Test
    void getString_escapedChars_unescapesCorrectly() {
        Message msg = Message.of("ch", "{\"text\":\"hello\\nworld\"}");
        assertEquals("hello\nworld", msg.getString("text"));
    }

    @Test
    void of_malformedJson_returnsEmptyPayload() {
        Message msg = Message.of("ch", "not json at all");
        // Should not throw, but return empty object
        assertThrows(IllegalArgumentException.class, () -> msg.getString("key"));
    }

    // ── toString() ────────────────────────────────────────────────

    @Test
    void toString_containsChannelAndJson() {
        Message msg = Message.of("test", "{\"a\":1}");
        String str = msg.toString();
        assertTrue(str.contains("test"));
        assertTrue(str.contains("{\"a\":1}"));
    }
}
