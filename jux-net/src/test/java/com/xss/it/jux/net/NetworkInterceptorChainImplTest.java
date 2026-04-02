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
import xss.it.jux.net.*;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link NetworkInterceptorChainImpl}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class NetworkInterceptorChainImplTest {

    /**
     * The chain instance under test.
     */
    private NetworkInterceptorChainImpl chain;

    /**
     * A default request used across tests.
     */
    private InterceptedRequest defaultRequest;

    /**
     * Creates a fresh chain and request before each test.
     */
    @BeforeEach
    void setUp() {
        chain = new NetworkInterceptorChainImpl();
        defaultRequest = InterceptedRequestImpl.of(
                URI.create("https://example.com/api/data"), "GET", Map.of(), null);
    }

    /**
     * Verifies that adding a request interceptor increments the count.
     */
    @Test
    @DisplayName("addRequestInterceptor increments request interceptor count")
    void addRequestInterceptor_incrementsCount() {
        assertEquals(0, chain.requestInterceptorCount());
        chain.addRequestInterceptor(request -> RequestDecision.proceed(request));
        assertEquals(1, chain.requestInterceptorCount());
    }

    /**
     * Verifies that removing a request interceptor decrements the count.
     */
    @Test
    @DisplayName("removeRequestInterceptor decrements request interceptor count")
    void removeRequestInterceptor_decrementsCount() {
        RequestInterceptor interceptor = request -> RequestDecision.proceed(request);
        chain.addRequestInterceptor(interceptor);
        assertEquals(1, chain.requestInterceptorCount());
        chain.removeRequestInterceptor(interceptor);
        assertEquals(0, chain.requestInterceptorCount());
    }

    /**
     * Verifies that processing a request with no interceptors returns a Proceed decision.
     */
    @Test
    @DisplayName("processRequest with no interceptors returns Proceed")
    void processRequest_noInterceptors_proceedsUnmodified() {
        RequestDecision decision = chain.processRequest(defaultRequest);
        assertInstanceOf(RequestDecision.Proceed.class, decision);
    }

    /**
     * Verifies that a modifying interceptor can alter the request and still proceed.
     */
    @Test
    @DisplayName("processRequest with modifying interceptor modifies request")
    void processRequest_modifyingInterceptor_modifiesRequest() {
        chain.addRequestInterceptor(request -> {
            request.setHeader("Authorization", "Bearer token123");
            return RequestDecision.proceed(request);
        });

        RequestDecision decision = chain.processRequest(defaultRequest);

        assertInstanceOf(RequestDecision.Proceed.class, decision);
        assertEquals("Bearer token123", defaultRequest.getHeader("Authorization"));
    }

    /**
     * Verifies that a blocking interceptor returns a Block decision.
     */
    @Test
    @DisplayName("processRequest with blocking interceptor returns Block")
    void processRequest_blockingInterceptor_returnsBlock() {
        chain.addRequestInterceptor(request -> RequestDecision.block("Blocked for testing"));

        RequestDecision decision = chain.processRequest(defaultRequest);

        assertInstanceOf(RequestDecision.Block.class, decision);
        assertEquals("Blocked for testing", ((RequestDecision.Block) decision).reason());
    }

    /**
     * Verifies that the first blocking interceptor wins and subsequent interceptors are skipped.
     */
    @Test
    @DisplayName("processRequest first block wins and skips subsequent interceptors")
    void processRequest_firstBlockWins_skipsSubsequent() {
        chain.addRequestInterceptor(request -> RequestDecision.block("First block"));
        chain.addRequestInterceptor(request -> {
            fail("Second interceptor should not be called");
            return RequestDecision.proceed(request);
        });

        RequestDecision decision = chain.processRequest(defaultRequest);

        assertInstanceOf(RequestDecision.Block.class, decision);
        assertEquals("First block", ((RequestDecision.Block) decision).reason());
    }

    /**
     * Verifies that a redirect interceptor returns a Redirect decision.
     */
    @Test
    @DisplayName("processRequest with redirect interceptor returns Redirect")
    void processRequest_redirectInterceptor_returnsRedirect() {
        URI target = URI.create("https://new.example.com/api/data");
        chain.addRequestInterceptor(request -> RequestDecision.redirect(target));

        RequestDecision decision = chain.processRequest(defaultRequest);

        assertInstanceOf(RequestDecision.Redirect.class, decision);
        assertEquals(target, ((RequestDecision.Redirect) decision).targetUri());
    }

    /**
     * Verifies that a mock interceptor returns a MockResponse decision.
     */
    @Test
    @DisplayName("processRequest with mock interceptor returns MockResponse")
    void processRequest_mockInterceptor_returnsMockResponse() {
        chain.addRequestInterceptor(request ->
                RequestDecision.mockJson(200, "{\"mocked\":true}"));

        RequestDecision decision = chain.processRequest(defaultRequest);

        assertInstanceOf(RequestDecision.MockResponse.class, decision);
        RequestDecision.MockResponse mock = (RequestDecision.MockResponse) decision;
        assertEquals(200, mock.statusCode());
        assertEquals("application/json", mock.mimeType());
    }

    /**
     * Verifies that adding a response interceptor increments the count.
     */
    @Test
    @DisplayName("addResponseInterceptor increments response interceptor count")
    void addResponseInterceptor_incrementsCount() {
        assertEquals(0, chain.responseInterceptorCount());
        chain.addResponseInterceptor(response -> response);
        assertEquals(1, chain.responseInterceptorCount());
    }

    /**
     * Verifies that a response interceptor can modify response headers.
     */
    @Test
    @DisplayName("processResponse with modifying interceptor modifies headers")
    void processResponse_modifyingInterceptor_modifiesHeaders() {
        chain.addResponseInterceptor(response -> {
            response.setHeader("X-Processed", "true");
            return response;
        });

        InterceptedResponse response = InterceptedResponseImpl.of(
                200, Map.of(), "body".getBytes(StandardCharsets.UTF_8), defaultRequest);

        InterceptedResponse result = chain.processResponse(response);

        assertEquals("true", result.getHeaders().get("X-Processed"));
    }

    /**
     * Verifies that chaining multiple response interceptors applies all of them in order.
     */
    @Test
    @DisplayName("processResponse with multiple interceptors applies all")
    void processResponse_chainMultiple_allApplied() {
        chain.addResponseInterceptor(response -> {
            response.setHeader("X-First", "1");
            return response;
        });
        chain.addResponseInterceptor(response -> {
            response.setHeader("X-Second", "2");
            return response;
        });

        InterceptedResponse response = InterceptedResponseImpl.of(
                200, Map.of(), "body".getBytes(StandardCharsets.UTF_8), defaultRequest);

        InterceptedResponse result = chain.processResponse(response);

        assertEquals("1", result.getHeaders().get("X-First"));
        assertEquals("2", result.getHeaders().get("X-Second"));
    }

    /**
     * Verifies that disabling the chain bypasses all interceptors.
     */
    @Test
    @DisplayName("setEnabled false bypasses all interceptors")
    void setEnabled_false_bypassesAll() {
        chain.addRequestInterceptor(request -> RequestDecision.block("Should not run"));

        chain.setEnabled(false);

        RequestDecision decision = chain.processRequest(defaultRequest);
        assertInstanceOf(RequestDecision.Proceed.class, decision);
    }

    /**
     * Verifies that {@link NetworkInterceptorChainImpl#clearAll()} removes all interceptors.
     */
    @Test
    @DisplayName("clearAll removes all request and response interceptors")
    void clearAll_removesEverything() {
        chain.addRequestInterceptor(request -> RequestDecision.proceed(request));
        chain.addRequestInterceptor(request -> RequestDecision.proceed(request));
        chain.addResponseInterceptor(response -> response);

        chain.clearAll();

        assertEquals(0, chain.requestInterceptorCount());
        assertEquals(0, chain.responseInterceptorCount());
    }

    /**
     * Verifies that registered event listeners are notified during request processing.
     */
    @Test
    @DisplayName("addNetworkEventListener fires events on processRequest")
    void addNetworkEventListener_firesOnProcess() {
        List<NetworkEvent> events = new ArrayList<>();
        chain.addNetworkEventListener(events::add);

        chain.processRequest(defaultRequest);

        assertFalse(events.isEmpty());
        assertInstanceOf(NetworkEvent.RequestStarted.class, events.getFirst());
    }

    /**
     * Verifies that removing a named interceptor removes the correct one.
     */
    @Test
    @DisplayName("removeByName removes the correct interceptor")
    void removeByName_removesCorrectInterceptor() {
        chain.addRequestInterceptor("auth", request -> {
            request.setHeader("Authorization", "Bearer token");
            return RequestDecision.proceed(request);
        });
        chain.addRequestInterceptor("logger", request -> RequestDecision.proceed(request));

        assertEquals(2, chain.requestInterceptorCount());

        chain.removeRequestInterceptor("auth");

        assertEquals(1, chain.requestInterceptorCount());

        // The remaining interceptor should not add auth header
        InterceptedRequest freshRequest = InterceptedRequestImpl.of(
                URI.create("https://example.com"), "GET", Map.of(), null);
        chain.processRequest(freshRequest);
        assertFalse(freshRequest.hasHeader("Authorization"));
    }

    /**
     * Verifies that enabling logging does not throw any exceptions during request processing.
     */
    @Test
    @DisplayName("processRequest with logging enabled does not throw")
    void processRequest_loggingEnabled_noException() {
        chain.setLoggingEnabled(true);
        chain.addRequestInterceptor(request -> RequestDecision.proceed(request));

        assertDoesNotThrow(() -> chain.processRequest(defaultRequest));
    }
}
