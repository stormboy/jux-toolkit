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

package xss.it.jux.net;

import com.xss.it.jux.net.InterceptedRequestImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link HeaderInjector}.
 */
@DisplayName("HeaderInjector")
class HeaderInjectorTest {

    private InterceptedRequest request(String url) {
        return InterceptedRequestImpl.of(URI.create(url), "GET", new LinkedHashMap<>(), null);
    }

    private InterceptedRequest requestWithHeaders(String url, Map<String, String> headers) {
        return InterceptedRequestImpl.of(URI.create(url), "GET", new LinkedHashMap<>(headers), null);
    }

    @Test
    @DisplayName("adds header to request")
    void add_header_setsOnRequest() {
        RequestInterceptor injector = HeaderInjector.builder()
                .add("Authorization", "Bearer token123")
                .build();

        InterceptedRequest req = request("https://api.example.com/data");
        RequestDecision decision = injector.intercept(req);

        assertInstanceOf(RequestDecision.Proceed.class, decision);
        assertEquals("Bearer token123", req.getHeader("Authorization"));
    }

    @Test
    @DisplayName("removes header from request")
    void remove_header_removesFromRequest() {
        RequestInterceptor injector = HeaderInjector.builder()
                .remove("X-Tracking")
                .build();

        InterceptedRequest req = requestWithHeaders("https://example.com",
                Map.of("X-Tracking", "abc123", "Accept", "text/html"));
        injector.intercept(req);

        assertFalse(req.hasHeader("X-Tracking"));
        assertTrue(req.hasHeader("Accept"));
    }

    @Test
    @DisplayName("only applies to matching domains")
    void forDomains_matchingDomain_appliesHeaders() {
        RequestInterceptor injector = HeaderInjector.builder()
                .add("X-Custom", "value")
                .forDomains("api.example.com")
                .build();

        InterceptedRequest matching = request("https://api.example.com/data");
        InterceptedRequest nonMatching = request("https://other.com/data");

        injector.intercept(matching);
        injector.intercept(nonMatching);

        assertEquals("value", matching.getHeader("X-Custom"));
        assertNull(nonMatching.getHeader("X-Custom"));
    }

    @Test
    @DisplayName("always proceeds, never blocks")
    void build_anyRequest_alwaysProceeds() {
        RequestInterceptor injector = HeaderInjector.builder()
                .add("X-Test", "1")
                .forDomains("no-match.com")
                .build();

        RequestDecision decision = injector.intercept(request("https://other.com"));
        assertInstanceOf(RequestDecision.Proceed.class, decision);
    }

    @Test
    @DisplayName("multiple headers added at once")
    void add_multipleHeaders_allSet() {
        RequestInterceptor injector = HeaderInjector.builder()
                .add("X-A", "1")
                .add("X-B", "2")
                .add("X-C", "3")
                .build();

        InterceptedRequest req = request("https://example.com");
        injector.intercept(req);

        assertEquals("1", req.getHeader("X-A"));
        assertEquals("2", req.getHeader("X-B"));
        assertEquals("3", req.getHeader("X-C"));
    }
}
