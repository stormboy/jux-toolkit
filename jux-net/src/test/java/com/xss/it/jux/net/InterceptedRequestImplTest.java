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
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link InterceptedRequestImpl}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class InterceptedRequestImplTest {

    /**
     * The default URI used in tests.
     */
    private static final URI TEST_URI = URI.create("https://example.com/path");

    /**
     * The request instance under test.
     */
    private InterceptedRequestImpl request;

    /**
     * Creates a fresh request before each test.
     */
    @BeforeEach
    void setUp() {
        request = InterceptedRequestImpl.of(TEST_URI, "GET", Map.of("Accept", "text/html"), null);
    }

    /**
     * Verifies that {@link InterceptedRequestImpl#getUri()} returns the URI set at construction.
     */
    @Test
    @DisplayName("getUri returns the request URI")
    void getUri_returnsUri() {
        assertEquals(TEST_URI, request.getUri());
    }

    /**
     * Verifies that {@link InterceptedRequestImpl#setUri(URI)} updates the request URI.
     */
    @Test
    @DisplayName("setUri updates the request URI")
    void setUri_updatesUri() {
        URI newUri = URI.create("https://other.com");
        request.setUri(newUri);
        assertEquals(newUri, request.getUri());
    }

    /**
     * Verifies that {@link InterceptedRequestImpl#setHeader(String, String)} adds a new header.
     */
    @Test
    @DisplayName("setHeader adds a header to the request")
    void setHeader_addsHeader() {
        request.setHeader("X-Custom", "value");
        assertEquals("value", request.getHeader("X-Custom"));
    }

    /**
     * Verifies that {@link InterceptedRequestImpl#removeHeader(String)} removes an existing header.
     */
    @Test
    @DisplayName("removeHeader removes a header from the request")
    void removeHeader_removesHeader() {
        request.setHeader("X-Remove", "value");
        request.removeHeader("X-Remove");
        assertNull(request.getHeader("X-Remove"));
    }

    /**
     * Verifies that {@link InterceptedRequestImpl#hasHeader(String)} returns {@code true}
     * for an existing header.
     */
    @Test
    @DisplayName("hasHeader returns true for existing header")
    void hasHeader_existingHeader_returnsTrue() {
        assertTrue(request.hasHeader("Accept"));
    }

    /**
     * Verifies that {@link InterceptedRequestImpl#hasHeader(String)} returns {@code false}
     * for a missing header.
     */
    @Test
    @DisplayName("hasHeader returns false for missing header")
    void hasHeader_missingHeader_returnsFalse() {
        assertFalse(request.hasHeader("X-Missing"));
    }

    /**
     * Verifies that {@link InterceptedRequestImpl#getHeaders()} returns an unmodifiable map.
     */
    @Test
    @DisplayName("getHeaders returns an unmodifiable map")
    void getHeaders_returnsUnmodifiable() {
        Map<String, String> headers = request.getHeaders();
        assertThrows(UnsupportedOperationException.class, () -> headers.put("X-New", "value"));
    }

    /**
     * Verifies that {@link InterceptedRequestImpl#setBody(byte[])} updates the body.
     */
    @Test
    @DisplayName("setBody updates the request body")
    void setBody_updatesBody() {
        byte[] body = "test body".getBytes(StandardCharsets.UTF_8);
        request.setBody(body);
        assertTrue(request.getBody().isPresent());
        assertArrayEquals(body, request.getBody().get());
    }

    /**
     * Verifies that {@link InterceptedRequestImpl#setBodyAsString(String)} converts
     * the string to UTF-8 bytes.
     */
    @Test
    @DisplayName("setBodyAsString converts string to UTF-8 bytes")
    void setBodyAsString_convertsToBytes() {
        request.setBodyAsString("hello world");
        assertTrue(request.getBody().isPresent());
        assertArrayEquals("hello world".getBytes(StandardCharsets.UTF_8), request.getBody().get());
    }

    /**
     * Verifies that {@link InterceptedRequestImpl#getBodyAsString()} converts
     * the body bytes back to a UTF-8 string.
     */
    @Test
    @DisplayName("getBodyAsString converts bytes to UTF-8 string")
    void getBodyAsString_convertsFromBytes() {
        request.setBody("test string".getBytes(StandardCharsets.UTF_8));
        assertTrue(request.getBodyAsString().isPresent());
        assertEquals("test string", request.getBodyAsString().get());
    }

    /**
     * Verifies that setter methods return {@code this} for fluent chaining.
     */
    @Test
    @DisplayName("fluent chaining works across multiple setters")
    void fluent_chaining_works() {
        InterceptedRequest result = request
                .setUri(URI.create("https://chained.com"))
                .setMethod("POST")
                .setHeader("Content-Type", "application/json")
                .setBodyAsString("{\"key\":\"value\"}");

        assertSame(request, result);
        assertEquals("POST", request.getMethod());
        assertEquals(URI.create("https://chained.com"), request.getUri());
        assertEquals("application/json", request.getContentType());
    }
}
