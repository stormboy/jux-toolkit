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

package com.xss.it.jux.net;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import xss.it.jux.net.InterceptedRequest;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link InterceptedResponseImpl}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class InterceptedResponseImplTest {

    /**
     * The request that originated the response under test.
     */
    private InterceptedRequest originRequest;

    /**
     * The response instance under test.
     */
    private InterceptedResponseImpl response;

    /**
     * Creates a fresh response before each test.
     */
    @BeforeEach
    void setUp() {
        originRequest = InterceptedRequestImpl.of(
                URI.create("https://example.com"), "GET", Map.of(), null);
        response = InterceptedResponseImpl.of(
                200, Map.of("Content-Type", "text/html"), "OK".getBytes(StandardCharsets.UTF_8), originRequest);
    }

    /**
     * Verifies that {@link InterceptedResponseImpl#getStatusCode()} returns the status code
     * set at construction.
     */
    @Test
    @DisplayName("getStatusCode returns the HTTP status code")
    void getStatusCode_returnsCode() {
        assertEquals(200, response.getStatusCode());
    }

    /**
     * Verifies that {@link InterceptedResponseImpl#setStatusCode(int)} updates the status code.
     */
    @Test
    @DisplayName("setStatusCode updates the HTTP status code")
    void setStatusCode_updatesCode() {
        response.setStatusCode(404);
        assertEquals(404, response.getStatusCode());
    }

    /**
     * Verifies that {@link InterceptedResponseImpl#setHeader(String, String)} adds a header.
     */
    @Test
    @DisplayName("setHeader adds a response header")
    void setHeader_addsHeader() {
        response.setHeader("X-Custom", "value");
        assertEquals("value", response.getHeaders().get("X-Custom"));
    }

    /**
     * Verifies that {@link InterceptedResponseImpl#setMimeType(String)} updates the
     * Content-Type header.
     */
    @Test
    @DisplayName("setMimeType updates the Content-Type header")
    void setMimeType_updatesContentType() {
        response.setMimeType("application/json");
        assertEquals("application/json", response.getHeaders().get("Content-Type"));
    }

    /**
     * Verifies that {@link InterceptedResponseImpl#getMimeType()} reads from the
     * Content-Type header.
     */
    @Test
    @DisplayName("getMimeType reads the Content-Type header")
    void getMimeType_readsContentType() {
        assertEquals("text/html", response.getMimeType());
    }

    /**
     * Verifies that {@link InterceptedResponseImpl#setBody(byte[])} updates the body bytes.
     */
    @Test
    @DisplayName("setBody updates the response body")
    void setBody_updatesBody() {
        byte[] newBody = "new body".getBytes(StandardCharsets.UTF_8);
        response.setBody(newBody);
        assertArrayEquals(newBody, response.getBody());
    }

    /**
     * Verifies that {@link InterceptedResponseImpl#setBodyAsString(String)} converts the
     * string to UTF-8 bytes.
     */
    @Test
    @DisplayName("setBodyAsString converts string to UTF-8 bytes")
    void setBodyAsString_convertsToBytes() {
        response.setBodyAsString("hello");
        assertEquals("hello", response.getBodyAsString());
        assertArrayEquals("hello".getBytes(StandardCharsets.UTF_8), response.getBody());
    }

    /**
     * Verifies that {@link InterceptedResponseImpl#getRequest()} returns the original
     * request that produced this response.
     */
    @Test
    @DisplayName("getRequest returns the original request")
    void getRequest_returnsOriginalRequest() {
        assertSame(originRequest, response.getRequest());
    }
}
