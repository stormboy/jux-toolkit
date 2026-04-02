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

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A builder for creating response interceptors that set HTTP cache control
 * headers. Provides convenience methods for common caching strategies.
 *
 * <p>Example — disable caching:</p>
 * <pre>{@code
 * chain.addResponseInterceptor("no-cache",
 *     CacheControl.noCache().build()
 * );
 * }</pre>
 *
 * <p>Example — cache for one hour:</p>
 * <pre>{@code
 * chain.addResponseInterceptor("cache-1h",
 *     CacheControl.maxAge(Duration.ofHours(1)).build()
 * );
 * }</pre>
 *
 * <p>Example — custom policy:</p>
 * <pre>{@code
 * chain.addResponseInterceptor("cache-policy",
 *     CacheControl.builder()
 *         .maxAge(Duration.ofMinutes(30))
 *         .isPublic(true)
 *         .mustRevalidate(true)
 *         .build()
 * );
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
public final class CacheControl {

    /** The max-age duration, or null if not set. */
    private Duration maxAgeDuration;

    /** Whether to include no-cache directive. */
    private boolean noCacheDirective;

    /** Whether to include no-store directive. */
    private boolean noStoreDirective;

    /** Whether to include must-revalidate directive. */
    private boolean mustRevalidateDirective;

    /** Whether to include public directive. */
    private boolean publicDirective;

    /** Whether to include private directive. */
    private boolean privateDirective;

    /**
     * Private constructor. Use {@link #builder()}, {@link #noCache()}, or {@link #maxAge(Duration)}.
     */
    private CacheControl() {}

    /**
     * Creates a new empty {@link CacheControl} builder.
     *
     * @return a new builder instance
     */
    public static CacheControl builder() {
        return new CacheControl();
    }

    /**
     * Creates a builder preconfigured to disable all caching.
     * Equivalent to {@code Cache-Control: no-cache, no-store, must-revalidate}
     * with {@code Pragma: no-cache} and {@code Expires: 0} for HTTP/1.0 compatibility.
     *
     * @return a builder configured for no caching
     */
    public static CacheControl noCache() {
        CacheControl cc = new CacheControl();
        cc.noCacheDirective = true;
        cc.noStoreDirective = true;
        cc.mustRevalidateDirective = true;
        return cc;
    }

    /**
     * Creates a builder preconfigured with a max-age value.
     *
     * @param duration the cache duration
     * @return a builder configured with max-age
     */
    public static CacheControl maxAge(Duration duration) {
        Objects.requireNonNull(duration, "duration");
        CacheControl cc = new CacheControl();
        cc.maxAgeDuration = duration;
        return cc;
    }

    /**
     * Sets the max-age directive.
     *
     * @param seconds the maximum cache time in seconds
     * @return this builder for fluent chaining
     */
    public CacheControl maxAge(long seconds) {
        this.maxAgeDuration = Duration.ofSeconds(seconds);
        return this;
    }

    /**
     * Sets the no-store directive. When true, responses must not be stored
     * in any cache.
     *
     * @param noStore true to disable storage
     * @return this builder for fluent chaining
     */
    public CacheControl noStore(boolean noStore) {
        this.noStoreDirective = noStore;
        return this;
    }

    /**
     * Sets the must-revalidate directive. When true, stale responses must
     * be revalidated with the server before use.
     *
     * @param mustRevalidate true to require revalidation
     * @return this builder for fluent chaining
     */
    public CacheControl mustRevalidate(boolean mustRevalidate) {
        this.mustRevalidateDirective = mustRevalidate;
        return this;
    }

    /**
     * Sets the public directive. Indicates the response may be cached by
     * any cache (shared proxies, CDNs).
     *
     * @param isPublic true for public caching
     * @return this builder for fluent chaining
     */
    public CacheControl isPublic(boolean isPublic) {
        this.publicDirective = isPublic;
        return this;
    }

    /**
     * Sets the private directive. Indicates the response is for a single user
     * and must not be stored by shared caches.
     *
     * @param isPrivate true for private caching
     * @return this builder for fluent chaining
     */
    public CacheControl isPrivate(boolean isPrivate) {
        this.privateDirective = isPrivate;
        return this;
    }

    /**
     * Builds a {@link ResponseInterceptor} that sets the configured cache
     * control headers on every response.
     *
     * @return a response interceptor implementing the cache control policy
     */
    public ResponseInterceptor build() {
        // Build the Cache-Control header value
        List<String> directives = new ArrayList<>();
        if (publicDirective) directives.add("public");
        if (privateDirective) directives.add("private");
        if (noCacheDirective) directives.add("no-cache");
        if (noStoreDirective) directives.add("no-store");
        if (mustRevalidateDirective) directives.add("must-revalidate");
        if (maxAgeDuration != null) directives.add("max-age=" + maxAgeDuration.toSeconds());

        String cacheControlValue = String.join(", ", directives);
        boolean addPragma = noCacheDirective;

        return response -> {
            if (!cacheControlValue.isEmpty()) {
                response.setHeader("Cache-Control", cacheControlValue);
            }
            if (addPragma) {
                response.setHeader("Pragma", "no-cache");
                response.setHeader("Expires", "0");
            }
            return response;
        };
    }
}
