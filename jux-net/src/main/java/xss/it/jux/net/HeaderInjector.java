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

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A builder for creating request interceptors that add or remove HTTP headers
 * on matching requests. Useful for injecting authentication tokens, custom
 * headers, or stripping unwanted headers.
 *
 * <p>Example — add auth header to API requests:</p>
 * <pre>{@code
 * chain.addRequestInterceptor("auth",
 *     HeaderInjector.builder()
 *         .add("Authorization", "Bearer " + token)
 *         .add("X-Request-ID", UUID.randomUUID().toString())
 *         .forDomains("api.example.com")
 *         .build()
 * );
 * }</pre>
 *
 * <p>Example — strip tracking headers:</p>
 * <pre>{@code
 * chain.addRequestInterceptor("strip-tracking",
 *     HeaderInjector.builder()
 *         .remove("X-Tracking-ID")
 *         .remove("X-Analytics-Tag")
 *         .build()
 * );
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
public final class HeaderInjector {

    /** Headers to add (name → value). */
    private final Map<String, String> headersToAdd = new LinkedHashMap<>();

    /** Header names to remove. */
    private final Set<String> headersToRemove = new LinkedHashSet<>();

    /** Optional domain filter. */
    private final Set<String> filterDomains = new LinkedHashSet<>();

    /** Optional URL pattern filter. */
    private String urlPattern;

    /**
     * Private constructor. Use {@link #builder()}.
     */
    private HeaderInjector() {}

    /**
     * Creates a new {@link HeaderInjector} builder.
     *
     * @return a new builder instance
     */
    public static HeaderInjector builder() {
        return new HeaderInjector();
    }

    /**
     * Adds a header to inject into matching requests. If the header already
     * exists on the request, it is overwritten.
     *
     * @param name  the header name (e.g., "Authorization")
     * @param value the header value
     * @return this builder for fluent chaining
     */
    public HeaderInjector add(String name, String value) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");
        headersToAdd.put(name, value);
        return this;
    }

    /**
     * Marks a header to be removed from matching requests.
     *
     * @param name the header name to remove
     * @return this builder for fluent chaining
     */
    public HeaderInjector remove(String name) {
        Objects.requireNonNull(name, "name");
        headersToRemove.add(name);
        return this;
    }

    /**
     * Restricts this injector to only apply to requests for the specified domains.
     * If not called, the injector applies to all requests.
     *
     * @param domains the domains to match (subdomains are included)
     * @return this builder for fluent chaining
     */
    public HeaderInjector forDomains(String... domains) {
        for (String d : domains) {
            filterDomains.add(Objects.requireNonNull(d, "domain").toLowerCase());
        }
        return this;
    }

    /**
     * Restricts this injector to only apply to requests matching the given
     * URL glob pattern (e.g., {@code "https://api.example.com/*"}).
     *
     * @param pattern the URL pattern with wildcard support (* and ?)
     * @return this builder for fluent chaining
     */
    public HeaderInjector forUrlPattern(String pattern) {
        this.urlPattern = Objects.requireNonNull(pattern, "pattern");
        return this;
    }

    /**
     * Builds a {@link RequestInterceptor} that adds/removes the configured
     * headers on matching requests. This interceptor always proceeds — it
     * never blocks or redirects.
     *
     * @return a request interceptor that modifies headers
     */
    public RequestInterceptor build() {
        Map<String, String> addMap = Map.copyOf(headersToAdd);
        Set<String> removeSet = Set.copyOf(headersToRemove);
        Set<String> domains = filterDomains.isEmpty() ? null : Set.copyOf(filterDomains);
        String pattern = this.urlPattern;

        return request -> {
            // Check domain filter
            if (domains != null) {
                String host = request.getUri().getHost();
                if (host == null || !matchesDomainSet(host.toLowerCase(), domains)) {
                    return RequestDecision.proceed(request);
                }
            }

            // Check URL pattern filter
            if (pattern != null) {
                String url = request.getUri().toString();
                if (!matchesGlob(url, pattern)) {
                    return RequestDecision.proceed(request);
                }
            }

            // Apply header modifications
            for (Map.Entry<String, String> entry : addMap.entrySet()) {
                request.setHeader(entry.getKey(), entry.getValue());
            }
            for (String name : removeSet) {
                request.removeHeader(name);
            }

            return RequestDecision.proceed(request);
        };
    }

    /**
     * Checks whether a host matches any domain in the set (including subdomains).
     */
    private static boolean matchesDomainSet(String host, Set<String> domains) {
        if (domains.contains(host)) return true;
        for (String d : domains) {
            if (host.endsWith("." + d)) return true;
        }
        return false;
    }

    /**
     * Safe glob matching for URL patterns (* matches any sequence, ? matches one char).
     * Delegates to {@link GlobMatcher#matches(String, String)} which properly escapes
     * all regex metacharacters, preventing ReDoS attacks.
     */
    private static boolean matchesGlob(String text, String pattern) {
        return GlobMatcher.matches(text, pattern);
    }
}
