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

import java.util.Set;

/**
 * Intercepts outgoing HTTP requests from the webview before they hit the network.
 * Returns a {@link RequestDecision} indicating what to do with the request.
 *
 * <p>Interceptors are called in registration order. The first interceptor that
 * returns something other than {@link RequestDecision.Proceed} wins — subsequent
 * interceptors are skipped.</p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * chain.addRequestInterceptor(request -> {
 *     if (request.getUri().getHost().contains("tracking")) {
 *         return RequestDecision.block("Tracking blocked");
 *     }
 *     return RequestDecision.proceed(request);
 * });
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@FunctionalInterface
public interface RequestInterceptor {

    /**
     * Intercepts an outgoing request.
     *
     * @param request the intercepted request (mutable — can be modified)
     * @return the decision: proceed, block, redirect, or mock
     */
    RequestDecision intercept(InterceptedRequest request);

    /**
     * Returns an interceptor that only fires for requests matching the given URL pattern.
     * Pattern supports wildcards: {@code "*"} matches any sequence of characters,
     * {@code "?"} matches exactly one character.
     *
     * <p>Example patterns:</p>
     * <ul>
     *   <li>{@code "*.example.com/*"} — matches any subdomain of example.com</li>
     *   <li>{@code "*&#47;api&#47;*"} — matches any URL containing "/api/"</li>
     *   <li>{@code "https://api.example.com/v?/*"} — matches v1, v2, etc.</li>
     * </ul>
     *
     * @param urlPattern the URL pattern to match against
     * @return a filtered interceptor that only processes matching requests
     */
    default RequestInterceptor forUrl(String urlPattern) {
        return request -> {
            if (matchesPattern(request.getUri().toString(), urlPattern)) {
                return this.intercept(request);
            }
            return RequestDecision.proceed(request);
        };
    }

    /**
     * Returns an interceptor that only fires for the given HTTP method.
     *
     * @param method the HTTP method to match (case-insensitive), e.g., "GET", "POST"
     * @return a filtered interceptor that only processes requests with the matching method
     */
    default RequestInterceptor forMethod(String method) {
        return request -> {
            if (method.equalsIgnoreCase(request.getMethod())) {
                return this.intercept(request);
            }
            return RequestDecision.proceed(request);
        };
    }

    /**
     * Returns an interceptor that only fires for the given resource types.
     *
     * @param types the resource types to match (e.g., "document", "script", "xhr", "image")
     * @return a filtered interceptor that only processes requests with a matching resource type
     */
    default RequestInterceptor forResourceTypes(String... types) {
        var typeSet = Set.of(types);
        return request -> {
            if (typeSet.contains(request.getResourceType())) {
                return this.intercept(request);
            }
            return RequestDecision.proceed(request);
        };
    }

    /**
     * Tests whether a URL matches a glob-style pattern.
     * The pattern supports {@code "*"} (any sequence) and {@code "?"} (single character).
     * Delegates to {@link GlobMatcher#matches(String, String)} which properly escapes
     * all regex metacharacters, preventing ReDoS attacks.
     *
     * @param url     the URL to test
     * @param pattern the glob pattern to match against
     * @return {@code true} if the URL matches the pattern
     */
    private static boolean matchesPattern(String url, String pattern) {
        return GlobMatcher.matches(url, pattern);
    }
}
