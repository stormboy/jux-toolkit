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
 * Unit tests for {@link RequestInterceptor} default methods: {@code forUrl},
 * {@code forMethod}, and {@code forResourceTypes}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class RequestInterceptorTest {

    /**
     * Verifies that {@link RequestInterceptor#forUrl(String)} intercepts a request
     * whose URL matches the given pattern.
     */
    @Test
    @DisplayName("forUrl with matching pattern intercepts the request")
    void forUrl_matchingPattern_interceptsRequest() {
        RequestInterceptor base = request -> RequestDecision.block("Blocked");
        RequestInterceptor filtered = base.forUrl("*example.com*");

        InterceptedRequest request = InterceptedRequestImpl.of(
                URI.create("https://example.com/page"), "GET", Map.of(), null);

        RequestDecision decision = filtered.intercept(request);

        assertInstanceOf(RequestDecision.Block.class, decision);
    }

    /**
     * Verifies that {@link RequestInterceptor#forUrl(String)} does not intercept a request
     * whose URL does not match the pattern.
     */
    @Test
    @DisplayName("forUrl with non-matching pattern proceeds")
    void forUrl_nonMatchingPattern_proceeds() {
        RequestInterceptor base = request -> RequestDecision.block("Blocked");
        RequestInterceptor filtered = base.forUrl("*other.com*");

        InterceptedRequest request = InterceptedRequestImpl.of(
                URI.create("https://example.com/page"), "GET", Map.of(), null);

        RequestDecision decision = filtered.intercept(request);

        assertInstanceOf(RequestDecision.Proceed.class, decision);
    }

    /**
     * Verifies that {@link RequestInterceptor#forMethod(String)} intercepts a request
     * whose HTTP method matches (case-insensitive).
     */
    @Test
    @DisplayName("forMethod with matching method intercepts the request")
    void forMethod_matchingMethod_interceptsRequest() {
        RequestInterceptor base = request -> RequestDecision.block("POST blocked");
        RequestInterceptor filtered = base.forMethod("POST");

        InterceptedRequest request = InterceptedRequestImpl.of(
                URI.create("https://example.com/api"), "POST", Map.of(), null);

        RequestDecision decision = filtered.intercept(request);

        assertInstanceOf(RequestDecision.Block.class, decision);
    }

    /**
     * Verifies that {@link RequestInterceptor#forMethod(String)} does not intercept a request
     * whose HTTP method does not match.
     */
    @Test
    @DisplayName("forMethod with non-matching method proceeds")
    void forMethod_nonMatchingMethod_proceeds() {
        RequestInterceptor base = request -> RequestDecision.block("POST blocked");
        RequestInterceptor filtered = base.forMethod("POST");

        InterceptedRequest request = InterceptedRequestImpl.of(
                URI.create("https://example.com/api"), "GET", Map.of(), null);

        RequestDecision decision = filtered.intercept(request);

        assertInstanceOf(RequestDecision.Proceed.class, decision);
    }

    /**
     * Verifies that {@link RequestInterceptor#forResourceTypes(String...)} intercepts
     * a request whose resource type matches one of the given types.
     */
    @Test
    @DisplayName("forResourceTypes with matching type intercepts the request")
    void forResourceTypes_matchingType_interceptsRequest() {
        RequestInterceptor base = request -> RequestDecision.block("Script blocked");
        RequestInterceptor filtered = base.forResourceTypes("script", "stylesheet");

        InterceptedRequest request = new InterceptedRequestImpl(
                URI.create("https://cdn.example.com/app.js"), "GET",
                new LinkedHashMap<>(), null, false, false, "script");

        RequestDecision decision = filtered.intercept(request);

        assertInstanceOf(RequestDecision.Block.class, decision);
    }
}
