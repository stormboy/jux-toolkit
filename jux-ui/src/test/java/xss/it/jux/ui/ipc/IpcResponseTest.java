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

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link IpcResponse}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class IpcResponseTest {

    @Test
    void ok_withString_createsOkVariant() {
        IpcResponse response = IpcResponse.ok("hello");
        assertInstanceOf(IpcResponse.Ok.class, response);
    }

    @Test
    void ok_patternMatch_matchesOk() {
        IpcResponse response = IpcResponse.ok("test");
        switch (response) {
            case IpcResponse.Ok ok -> assertNotNull(ok.json());
            case IpcResponse.Err err -> fail("Expected Ok, got Err: " + err.message());
        }
    }

    @Test
    void error_withMessage_createsErrVariant() {
        IpcResponse response = IpcResponse.error("something failed");
        assertInstanceOf(IpcResponse.Err.class, response);
        IpcResponse.Err err = (IpcResponse.Err) response;
        assertEquals("something failed", err.message());
    }

    @Test
    void error_patternMatch_matchesErr() {
        IpcResponse response = IpcResponse.error("bad request");
        switch (response) {
            case IpcResponse.Ok ok -> fail("Expected Err, got Ok: " + ok.json());
            case IpcResponse.Err err -> assertEquals("bad request", err.message());
        }
    }

    @Test
    void ok_of_serializesValue() {
        IpcResponse response = IpcResponse.ok("world");
        IpcResponse.Ok ok = (IpcResponse.Ok) response;
        assertTrue(ok.json().contains("world"),
                "JSON should contain the value; got: " + ok.json());
        assertTrue(ok.json().contains("result"),
                "JSON should contain 'result' key; got: " + ok.json());
    }

    // ── POJO serialization via Databind ──────────────────────────

    @Test
    void ok_withPojo_serializesViaJackson() {
        TestPojos.User user = new TestPojos.User("Alice", 30);
        IpcResponse response = IpcResponse.ok(user);
        assertInstanceOf(IpcResponse.Ok.class, response);
        IpcResponse.Ok ok = (IpcResponse.Ok) response;
        assertTrue(ok.json().contains("\"result\""), "Should wrap in result key; got: " + ok.json());
        assertTrue(ok.json().contains("\"name\""), "Should contain name field; got: " + ok.json());
        assertTrue(ok.json().contains("\"Alice\""), "Should contain name value; got: " + ok.json());
        assertTrue(ok.json().contains("\"age\""), "Should contain age field; got: " + ok.json());
        assertTrue(ok.json().contains("30"), "Should contain age value; got: " + ok.json());
    }

    @Test
    void ok_withRecord_serializesViaJackson() {
        TestPojos.Point point = new TestPojos.Point(1.5, 2.5);
        IpcResponse response = IpcResponse.ok(point);
        IpcResponse.Ok ok = (IpcResponse.Ok) response;
        assertTrue(ok.json().contains("1.5"), "Should contain x; got: " + ok.json());
        assertTrue(ok.json().contains("2.5"), "Should contain y; got: " + ok.json());
    }

    @Test
    void ok_withEnum_serializesViaJackson() {
        IpcResponse response = IpcResponse.ok(TestPojos.Color.BLUE);
        IpcResponse.Ok ok = (IpcResponse.Ok) response;
        assertTrue(ok.json().contains("BLUE"), "Should contain enum name; got: " + ok.json());
    }
}
