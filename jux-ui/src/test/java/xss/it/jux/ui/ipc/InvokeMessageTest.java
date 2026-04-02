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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link InvokeMessage}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class InvokeMessageTest {

    @Test
    void command_returnsCommandName() {
        InvokeMessage msg = InvokeMessage.parse("greet", "{\"name\":\"Alice\"}");
        assertEquals("greet", msg.command());
    }

    @Test
    void rawJson_returnsOriginalPayload() {
        String json = "{\"name\":\"Alice\"}";
        InvokeMessage msg = InvokeMessage.parse("greet", json);
        assertEquals(json, msg.rawJson());
    }

    @Test
    void get_existingKey_returnsValue() {
        InvokeMessage msg = InvokeMessage.parse("cmd", "{\"name\":\"Bob\"}");
        String value = msg.get("name", String.class);
        assertEquals("Bob", value);
    }

    @Test
    void getOptional_missingKey_returnsEmpty() {
        InvokeMessage msg = InvokeMessage.parse("cmd", "{\"name\":\"Bob\"}");
        Optional<String> result = msg.getOptional("age", String.class);
        assertTrue(result.isEmpty());
    }

    // ── as() — POJO deserialization ──────────────────────────────

    @Test
    void as_pojoClass_deserializesEntirePayload() {
        InvokeMessage msg = InvokeMessage.parse("cmd", "{\"name\":\"Carol\",\"age\":28}");
        TestPojos.User user = msg.as(TestPojos.User.class);
        assertEquals("Carol", user.getName());
        assertEquals(28, user.getAge());
    }

    @Test
    void as_recordClass_deserializesEntirePayload() {
        InvokeMessage msg = InvokeMessage.parse("cmd", "{\"x\":3.0,\"y\":4.0}");
        TestPojos.Point point = msg.as(TestPojos.Point.class);
        assertEquals(3.0, point.x());
        assertEquals(4.0, point.y());
    }

    @Test
    void as_typeReference_deserializesGenericType() {
        InvokeMessage msg = InvokeMessage.parse("cmd",
                "[{\"name\":\"A\",\"age\":1},{\"name\":\"B\",\"age\":2}]");
        var ref = new TypeReference<List<TestPojos.User>>() {};
        List<TestPojos.User> users = msg.as(ref);
        assertEquals(2, users.size());
        assertEquals("A", users.get(0).getName());
        assertEquals("B", users.get(1).getName());
    }

    @Test
    void as_nullClass_throwsNpe() {
        InvokeMessage msg = InvokeMessage.parse("cmd", "{}");
        assertThrows(NullPointerException.class, () -> msg.as((Class<?>) null));
    }

    @Test
    void as_nullTypeRef_throwsNpe() {
        InvokeMessage msg = InvokeMessage.parse("cmd", "{}");
        assertThrows(NullPointerException.class, () -> msg.as((TypeReference<?>) null));
    }

    // ── get() with POJO type ─────────────────────────────────────

    @Test
    void get_nestedPojoType_deserializesViaDatabind() {
        InvokeMessage msg = InvokeMessage.parse("cmd",
                "{\"user\":{\"name\":\"Dave\",\"age\":35}}");
        TestPojos.User user = msg.get("user", TestPojos.User.class);
        assertEquals("Dave", user.getName());
        assertEquals(35, user.getAge());
    }

    // ── get() with TypeReference ─────────────────────────────────

    @Test
    void get_typeReference_deserializesGenericField() {
        InvokeMessage msg = InvokeMessage.parse("cmd",
                "{\"items\":[{\"name\":\"X\",\"age\":1}]}");
        var ref = new TypeReference<List<TestPojos.User>>() {};
        List<TestPojos.User> users = msg.get("items", ref);
        assertEquals(1, users.size());
        assertEquals("X", users.get(0).getName());
    }

    @Test
    void getOptional_typeReference_presentKey_returnsValue() {
        InvokeMessage msg = InvokeMessage.parse("cmd",
                "{\"data\":{\"name\":\"Test\",\"age\":10}}");
        var ref = new TypeReference<TestPojos.User>() {};
        Optional<TestPojos.User> opt = msg.getOptional("data", ref);
        assertTrue(opt.isPresent());
        assertEquals("Test", opt.get().getName());
    }

    @Test
    void getOptional_typeReference_missingKey_returnsEmpty() {
        InvokeMessage msg = InvokeMessage.parse("cmd", "{}");
        var ref = new TypeReference<TestPojos.User>() {};
        assertTrue(msg.getOptional("missing", ref).isEmpty());
    }
}
