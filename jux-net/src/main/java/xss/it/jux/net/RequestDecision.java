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

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Represents the decision made by a {@link RequestInterceptor} about how to handle
 * an intercepted request. This is a sealed interface with four possible outcomes:
 *
 * <ul>
 *   <li>{@link Proceed} — continue with the (possibly modified) request</li>
 *   <li>{@link Block} — block the request entirely, return empty response</li>
 *   <li>{@link Redirect} — redirect to a different URL</li>
 *   <li>{@link MockResponse} — short-circuit with a custom response (no network call)</li>
 * </ul>
 *
 * <p>Example:</p>
 * <pre>{@code
 * chain.addRequestInterceptor(request -> {
 *     if (request.getUri().getHost().contains("ads.")) {
 *         return RequestDecision.block("Ad blocked");
 *     }
 *     if (request.getUri().getHost().equals("old-api.example.com")) {
 *         return RequestDecision.redirect(URI.create("https://new-api.example.com" + request.getUri().getPath()));
 *     }
 *     request.setHeader("Authorization", "Bearer " + token);
 *     return RequestDecision.proceed(request);
 * });
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public sealed interface RequestDecision {

    /**
     * Continue with the (possibly modified) request.
     *
     * @param request the intercepted request to proceed with
     */
    record Proceed(InterceptedRequest request) implements RequestDecision {}

    /**
     * Block the request. The webview receives an empty/error response.
     *
     * @param reason a human-readable reason for blocking the request
     */
    record Block(String reason) implements RequestDecision {}

    /**
     * Redirect to a different URL transparently.
     *
     * @param targetUri the URI to redirect the request to
     */
    record Redirect(URI targetUri) implements RequestDecision {}

    /**
     * Return a custom mock response without making a network call.
     *
     * @param statusCode the HTTP status code for the mock response
     * @param mimeType   the MIME type of the mock response body
     * @param body       the raw bytes of the mock response body
     * @param headers    additional headers to include in the mock response
     */
    record MockResponse(int statusCode, String mimeType, byte[] body, Map<String, String> headers)
            implements RequestDecision {}

    /**
     * Creates a {@link Proceed} decision to continue with the given request.
     *
     * @param request the intercepted request to proceed with
     * @return a new {@link Proceed} decision
     */
    static Proceed proceed(InterceptedRequest request) {
        return new Proceed(request);
    }

    /**
     * Creates a {@link Block} decision to block the request.
     *
     * @param reason a human-readable reason for blocking
     * @return a new {@link Block} decision
     */
    static Block block(String reason) {
        return new Block(reason);
    }

    /**
     * Creates a {@link Redirect} decision to redirect to a different URI.
     *
     * @param uri the target URI to redirect to
     * @return a new {@link Redirect} decision
     */
    static Redirect redirect(URI uri) {
        return new Redirect(uri);
    }

    /**
     * Creates a {@link MockResponse} decision with the given status, MIME type, and binary body.
     *
     * @param status the HTTP status code
     * @param mime   the MIME type of the response body
     * @param body   the raw bytes of the response body
     * @return a new {@link MockResponse} decision with no additional headers
     */
    static MockResponse mock(int status, String mime, byte[] body) {
        return new MockResponse(status, mime, body, Map.of());
    }

    /**
     * Creates a {@link MockResponse} decision with the given status, MIME type, and string body.
     * The body is encoded as UTF-8.
     *
     * @param status the HTTP status code
     * @param mime   the MIME type of the response body
     * @param body   the response body as a string
     * @return a new {@link MockResponse} decision with no additional headers
     */
    static MockResponse mock(int status, String mime, String body) {
        return new MockResponse(status, mime, body.getBytes(StandardCharsets.UTF_8), Map.of());
    }

    /**
     * Creates a {@link MockResponse} decision with a JSON body ({@code application/json}).
     * The body is encoded as UTF-8.
     *
     * @param status the HTTP status code
     * @param json   the JSON response body
     * @return a new {@link MockResponse} decision with JSON content type
     */
    static MockResponse mockJson(int status, String json) {
        return new MockResponse(status, "application/json", json.getBytes(StandardCharsets.UTF_8), Map.of());
    }

    /**
     * Creates a {@link MockResponse} decision with an HTML body ({@code text/html}).
     * The body is encoded as UTF-8.
     *
     * @param status the HTTP status code
     * @param html   the HTML response body
     * @return a new {@link MockResponse} decision with HTML content type
     */
    static MockResponse mockHtml(int status, String html) {
        return new MockResponse(status, "text/html", html.getBytes(StandardCharsets.UTF_8), Map.of());
    }
}
