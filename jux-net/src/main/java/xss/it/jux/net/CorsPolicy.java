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

import java.util.ArrayList;
import java.util.List;

/**
 * A convenience builder for creating CORS (Cross-Origin Resource Sharing) response
 * interceptors. Useful when your webview loads from a local file or custom protocol
 * and needs to call external APIs.
 *
 * <p>Example — allow all origins:</p>
 * <pre>{@code
 * chain.addResponseInterceptor(
 *     CorsPolicy.allowAll().build()
 * );
 * }</pre>
 *
 * <p>Example — restrictive policy:</p>
 * <pre>{@code
 * chain.addResponseInterceptor(
 *     CorsPolicy.builder()
 *         .allowOrigin("https://api.example.com")
 *         .allowMethods("GET", "POST")
 *         .allowHeaders("Authorization", "Content-Type")
 *         .allowCredentials(true)
 *         .maxAge(3600)
 *         .build()
 * );
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class CorsPolicy {

    /**
     * The allowed origin value for the {@code Access-Control-Allow-Origin} header.
     */
    private String allowOrigin;

    /**
     * The list of allowed HTTP methods.
     */
    private final List<String> allowMethods;

    /**
     * The list of allowed request headers.
     */
    private final List<String> allowHeaders;

    /**
     * The list of response headers exposed to the client.
     */
    private final List<String> exposeHeaders;

    /**
     * Whether credentials (cookies, authorization headers) are allowed.
     */
    private boolean allowCredentials;

    /**
     * The maximum time (in seconds) that preflight results can be cached.
     */
    private long maxAge;

    /**
     * Private constructor. Use {@link #builder()} or {@link #allowAll()} to create instances.
     */
    private CorsPolicy() {
        this.allowOrigin = null;
        this.allowMethods = new ArrayList<>();
        this.allowHeaders = new ArrayList<>();
        this.exposeHeaders = new ArrayList<>();
        this.allowCredentials = false;
        this.maxAge = -1;
    }

    /**
     * Creates a new {@link CorsPolicy} builder with no defaults.
     *
     * @return a new builder instance
     */
    public static CorsPolicy builder() {
        return new CorsPolicy();
    }

    /**
     * Creates a permissive {@link CorsPolicy} builder that allows all origins, methods,
     * and headers. Equivalent to:
     * <pre>{@code
     * CorsPolicy.builder()
     *     .allowOrigin("*")
     *     .allowMethods("*")
     *     .allowHeaders("*");
     * }</pre>
     *
     * @return a builder preconfigured to allow everything
     */
    public static CorsPolicy allowAll() {
        return new CorsPolicy()
                .allowOrigin("*")
                .allowMethods("*")
                .allowHeaders("*");
    }

    /**
     * Sets the allowed origin for the {@code Access-Control-Allow-Origin} header.
     * Use {@code "*"} to allow all origins.
     *
     * @param origin the allowed origin (e.g., {@code "https://api.example.com"} or {@code "*"})
     * @return this builder for fluent chaining
     */
    public CorsPolicy allowOrigin(String origin) {
        this.allowOrigin = origin;
        return this;
    }

    /**
     * Adds one or more allowed HTTP methods for the
     * {@code Access-Control-Allow-Methods} header.
     *
     * @param methods the HTTP methods to allow (e.g., {@code "GET"}, {@code "POST"})
     * @return this builder for fluent chaining
     */
    public CorsPolicy allowMethods(String... methods) {
        this.allowMethods.addAll(List.of(methods));
        return this;
    }

    /**
     * Adds one or more allowed request headers for the
     * {@code Access-Control-Allow-Headers} header.
     *
     * @param headers the header names to allow (e.g., {@code "Authorization"}, {@code "Content-Type"})
     * @return this builder for fluent chaining
     */
    public CorsPolicy allowHeaders(String... headers) {
        this.allowHeaders.addAll(List.of(headers));
        return this;
    }

    /**
     * Adds one or more response headers to expose to the client via the
     * {@code Access-Control-Expose-Headers} header.
     *
     * @param headers the header names to expose
     * @return this builder for fluent chaining
     */
    public CorsPolicy exposeHeaders(String... headers) {
        this.exposeHeaders.addAll(List.of(headers));
        return this;
    }

    /**
     * Sets whether credentials (cookies, authorization headers, TLS client certificates)
     * are allowed. Maps to the {@code Access-Control-Allow-Credentials} header.
     *
     * @param allow {@code true} to allow credentials
     * @return this builder for fluent chaining
     */
    public CorsPolicy allowCredentials(boolean allow) {
        this.allowCredentials = allow;
        return this;
    }

    /**
     * Sets the maximum time (in seconds) that the results of a preflight request
     * can be cached. Maps to the {@code Access-Control-Max-Age} header.
     *
     * @param seconds the max age in seconds
     * @return this builder for fluent chaining
     */
    public CorsPolicy maxAge(long seconds) {
        this.maxAge = seconds;
        return this;
    }

    /**
     * Builds a {@link ResponseInterceptor} that adds the configured CORS headers
     * to every response passing through it.
     *
     * @return a response interceptor that applies this CORS policy
     */
    public ResponseInterceptor build() {
        String origin = this.allowOrigin;
        String methods = this.allowMethods.isEmpty() ? null : String.join(", ", this.allowMethods);
        String headers = this.allowHeaders.isEmpty() ? null : String.join(", ", this.allowHeaders);
        String expose = this.exposeHeaders.isEmpty() ? null : String.join(", ", this.exposeHeaders);
        boolean credentials = this.allowCredentials;
        long age = this.maxAge;

        return response -> {
            if (origin != null) {
                response.setHeader("Access-Control-Allow-Origin", origin);
            }
            if (methods != null) {
                response.setHeader("Access-Control-Allow-Methods", methods);
            }
            if (headers != null) {
                response.setHeader("Access-Control-Allow-Headers", headers);
            }
            if (expose != null) {
                response.setHeader("Access-Control-Expose-Headers", expose);
            }
            if (credentials) {
                response.setHeader("Access-Control-Allow-Credentials", "true");
            }
            if (age >= 0) {
                response.setHeader("Access-Control-Max-Age", String.valueOf(age));
            }
            return response;
        };
    }
}
