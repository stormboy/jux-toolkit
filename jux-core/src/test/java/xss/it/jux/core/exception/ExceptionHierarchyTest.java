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

package xss.it.jux.core.exception;

import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the Jux exception hierarchy.
 *
 * @author XDSSWAR
 */
class ExceptionHierarchyTest {

    // ── JuxException ────────────────────────────────────────────────────

    @Test
    void juxException_isCheckedException() {
        JuxException ex = new JuxException("test");
        assertInstanceOf(Exception.class, ex);
        assertFalse(RuntimeException.class.isAssignableFrom(JuxException.class),
                "JuxException must be a checked exception (not a RuntimeException)");
    }

    @Test
    void juxException_withCause_preservesCause() {
        Throwable cause = new IllegalStateException("root cause");
        JuxException ex = new JuxException("wrapped", cause);
        assertEquals("wrapped", ex.getMessage());
        assertSame(cause, ex.getCause());
    }

    // ── JuxRuntimeException ─────────────────────────────────────────────

    @Test
    void juxRuntimeException_isUncheckedException() {
        JuxRuntimeException ex = new JuxRuntimeException("test");
        assertInstanceOf(RuntimeException.class, ex);
    }

    @Test
    void juxRuntimeException_withCause_preservesCause() {
        Throwable cause = new NullPointerException("npe");
        JuxRuntimeException ex = new JuxRuntimeException("wrapped", cause);
        assertEquals("wrapped", ex.getMessage());
        assertSame(cause, ex.getCause());
    }

    // ── JuxNativeException ──────────────────────────────────────────────

    @Test
    void juxNativeException_of_setsFieldsCorrectly() {
        JuxNativeException ex = JuxNativeException.of(42, "access violation");
        assertEquals(42, ex.getErrorCode());
        assertEquals("access violation", ex.getNativeMessage());
    }

    @Test
    void juxNativeException_getMessage_includesCodeAndMessage() {
        JuxNativeException ex = JuxNativeException.of(7, "segfault");
        String msg = ex.getMessage();
        assertTrue(msg.contains("7"), "Message should contain the error code");
        assertTrue(msg.contains("segfault"), "Message should contain the native message");
    }

    @Test
    void juxNativeException_extendsJuxException() {
        JuxNativeException ex = JuxNativeException.of(1, "err");
        assertInstanceOf(JuxException.class, ex);
        assertFalse(RuntimeException.class.isAssignableFrom(JuxNativeException.class),
                "JuxNativeException should be checked (extends JuxException)");
    }

    // ── JuxIpcException ─────────────────────────────────────────────────

    @Test
    void juxIpcException_forCommand_setsFields() {
        JuxIpcException ex = JuxIpcException.forCommand("NAVIGATE", "timeout");
        assertEquals("NAVIGATE", ex.getCommand());
        assertNull(ex.getPayload(), "forCommand factory should set payload to null");
    }

    @Test
    void juxIpcException_getMessage_includesCommand() {
        JuxIpcException ex = JuxIpcException.forCommand("EVAL", "parse error");
        String msg = ex.getMessage();
        assertTrue(msg.contains("EVAL"), "Message should contain the command name");
        assertTrue(msg.contains("parse error"), "Message should contain the reason");
    }

    // ── JuxAssetException ───────────────────────────────────────────────

    @Test
    void juxAssetException_forPath_setsFields() {
        JuxAssetException ex = JuxAssetException.forPath("/images/logo.png", "not found");
        assertEquals("/images/logo.png", ex.getAssetPath());
        assertTrue(ex.getMessage().contains("/images/logo.png"),
                "Message should contain the asset path");
        assertTrue(ex.getMessage().contains("not found"),
                "Message should contain the reason");
        assertInstanceOf(JuxException.class, ex);
    }

    // ── JuxLifecycleException ───────────────────────────────────────────

    @Test
    void juxLifecycleException_of_setsStates() {
        JuxLifecycleException ex = JuxLifecycleException.of("INITIALIZED", "DESTROYED");
        assertEquals("INITIALIZED", ex.getExpectedState());
        assertEquals("DESTROYED", ex.getActualState());
        assertTrue(ex.getMessage().contains("INITIALIZED"),
                "Message should contain the expected state");
        assertTrue(ex.getMessage().contains("DESTROYED"),
                "Message should contain the actual state");
        assertInstanceOf(JuxException.class, ex);
    }

    // ── JuxNetworkException ─────────────────────────────────────────────

    @Test
    void juxNetworkException_forRequest_setsFields() {
        URI uri = URI.create("https://example.com/api");
        JuxNetworkException ex = JuxNetworkException.forRequest(uri, 404, "not found");
        assertEquals(uri, ex.getRequestUri());
        assertEquals(404, ex.getStatusCode());
        assertTrue(ex.getMessage().contains("404"),
                "Message should contain the status code");
        assertTrue(ex.getMessage().contains("example.com"),
                "Message should contain the URI");
        assertInstanceOf(JuxException.class, ex);
    }

    // ── JuxComponentException ───────────────────────────────────────────

    @Test
    void juxComponentException_forComponent_setsFields() {
        JuxComponentException ex = JuxComponentException.forComponent(
                "com.example.Sidebar", "#sidebar", "template missing");
        assertEquals("com.example.Sidebar", ex.getComponentClass());
        assertEquals("#sidebar", ex.getSelector());
        assertTrue(ex.getMessage().contains("com.example.Sidebar"),
                "Message should contain the component class");
        assertTrue(ex.getMessage().contains("#sidebar"),
                "Message should contain the selector");
        assertTrue(ex.getMessage().contains("template missing"),
                "Message should contain the reason");
        assertInstanceOf(JuxException.class, ex);
    }

    // ── JuxThreadException ──────────────────────────────────────────────

    @Test
    void juxThreadException_wrongThread_setsFields() {
        JuxThreadException ex = JuxThreadException.wrongThread("JUX-Main", "worker-3");
        assertEquals("JUX-Main", ex.getExpectedThread());
        assertEquals("worker-3", ex.getActualThread());
        assertTrue(ex.getMessage().contains("JUX-Main"),
                "Message should contain the expected thread");
        assertTrue(ex.getMessage().contains("worker-3"),
                "Message should contain the actual thread");
    }

    @Test
    void juxThreadException_extendsJuxRuntimeException() {
        JuxThreadException ex = JuxThreadException.wrongThread("main", "other");
        assertInstanceOf(JuxRuntimeException.class, ex);
        assertInstanceOf(RuntimeException.class, ex);
    }

    // ── JuxHandleException ──────────────────────────────────────────────

    @Test
    void juxHandleException_closed_setsHandleType() {
        JuxHandleException ex = JuxHandleException.closed("WebView");
        assertEquals("WebView", ex.getHandleType());
        assertTrue(ex.getMessage().contains("WebView"),
                "Message should contain the handle type");
        assertTrue(ex.getMessage().toLowerCase().contains("closed") ||
                        ex.getMessage().toLowerCase().contains("null"),
                "Message should indicate the handle is closed or null");
        assertInstanceOf(JuxRuntimeException.class, ex);
    }

    // ── JuxDomException ─────────────────────────────────────────────────

    @Test
    void juxDomException_forSelector_setsFields() {
        JuxDomException ex = JuxDomException.forSelector("#app > .main", "element not found");
        assertEquals("#app > .main", ex.getSelector());
        assertNull(ex.getJsExpression(),
                "forSelector should set jsExpression to null");
        assertTrue(ex.getMessage().contains("#app > .main"),
                "Message should contain the selector");
        assertTrue(ex.getMessage().contains("element not found"),
                "Message should contain the reason");
        assertInstanceOf(JuxRuntimeException.class, ex);
    }

    @Test
    void juxDomException_forScript_setsFields() {
        JuxDomException ex = JuxDomException.forScript("document.body", "not available");
        assertEquals("document.body", ex.getJsExpression());
        assertNull(ex.getSelector(),
                "forScript should set selector to null");
        assertTrue(ex.getMessage().contains("document.body"),
                "Message should contain the script");
    }

    // ── JuxScriptException ──────────────────────────────────────────────

    @Test
    void juxScriptException_forScript_setsFields() {
        JuxScriptException ex = JuxScriptException.forScript(
                "console.log('hi')", "ReferenceError: x is not defined");
        assertEquals("console.log('hi')", ex.getScript());
        assertEquals("ReferenceError: x is not defined", ex.getJsError());
        assertTrue(ex.getMessage().contains("ReferenceError"),
                "Message should contain the JS error");
        assertTrue(ex.getMessage().contains("console.log"),
                "Message should contain the script");
        assertInstanceOf(JuxRuntimeException.class, ex);
    }

    // ── JuxStateException ───────────────────────────────────────────────

    @Test
    void juxStateException_forProperty_setsFields() {
        JuxStateException ex = JuxStateException.forProperty("visible", "cannot set while disposed");
        assertEquals("visible", ex.getPropertyName());
        assertEquals("cannot set while disposed", ex.getReason());
        assertTrue(ex.getMessage().contains("visible"),
                "Message should contain the property name");
        assertTrue(ex.getMessage().contains("cannot set while disposed"),
                "Message should contain the reason");
        assertInstanceOf(JuxRuntimeException.class, ex);
    }
}
