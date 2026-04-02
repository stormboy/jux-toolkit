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
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A builder for creating request interceptors that rewrite URLs based on
 * pattern-matching rules. Useful for proxying API calls through a different
 * server or migrating between endpoints.
 *
 * <p>Templates support {@code {host}}, {@code {path}}, and {@code {query}}
 * placeholders that are replaced with values from the original request URI.</p>
 *
 * <p>Example — proxy API calls:</p>
 * <pre>{@code
 * chain.addRequestInterceptor("api-proxy",
 *     UrlRewriter.builder()
 *         .rewrite("https://api.old.com/*", "https://api.new.com/{path}")
 *         .rewrite("https://cdn.old.com/*", "https://cdn.new.com/{path}")
 *         .build()
 * );
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
public final class UrlRewriter {

    /** A single rewrite rule mapping a URL pattern to a template. */
    private record RewriteRule(String pattern, String template) {}

    /** The ordered list of rewrite rules. First match wins. */
    private final List<RewriteRule> rules = new ArrayList<>();

    /**
     * Private constructor. Use {@link #builder()}.
     */
    private UrlRewriter() {}

    /**
     * Creates a new {@link UrlRewriter} builder.
     *
     * @return a new builder instance
     */
    public static UrlRewriter builder() {
        return new UrlRewriter();
    }

    /**
     * Adds a rewrite rule. When a request URL matches the {@code fromPattern},
     * it is rewritten to the {@code toTemplate}. Rules are evaluated in order;
     * the first match wins.
     *
     * <p>The {@code fromPattern} supports glob wildcards ({@code *} and {@code ?}).
     * The {@code toTemplate} supports these placeholders:</p>
     * <ul>
     *     <li>{@code {host}} — the original request's hostname</li>
     *     <li>{@code {path}} — the original request's path (without leading slash)</li>
     *     <li>{@code {query}} — the original request's query string</li>
     * </ul>
     *
     * @param fromPattern the URL pattern to match (glob syntax)
     * @param toTemplate  the URL template to rewrite to
     * @return this builder for fluent chaining
     */
    public UrlRewriter rewrite(String fromPattern, String toTemplate) {
        Objects.requireNonNull(fromPattern, "fromPattern");
        Objects.requireNonNull(toTemplate, "toTemplate");
        rules.add(new RewriteRule(fromPattern, toTemplate));
        return this;
    }

    /**
     * Builds a {@link RequestInterceptor} that applies the configured rewrite
     * rules. The URL is modified transparently — no redirect is issued.
     *
     * @return a request interceptor implementing the URL rewriter
     */
    public RequestInterceptor build() {
        List<RewriteRule> rulesCopy = List.copyOf(rules);

        return request -> {
            String url = request.getUri().toString();

            for (RewriteRule rule : rulesCopy) {
                if (matchesGlob(url, rule.pattern())) {
                    URI original = request.getUri();
                    String path = original.getPath();
                    if (path != null && path.startsWith("/")) {
                        path = path.substring(1);
                    }
                    String query = original.getQuery();
                    String host = original.getHost();

                    String newUrl = rule.template()
                            .replace("{host}", host != null ? host : "")
                            .replace("{path}", path != null ? path : "")
                            .replace("{query}", query != null ? query : "");

                    // Validate the rewritten URL scheme to prevent SSRF via
                    // javascript:, file:, or other dangerous schemes
                    URI result = URI.create(newUrl);
                    String scheme = result.getScheme();
                    if (scheme != null
                            && !scheme.equalsIgnoreCase("http")
                            && !scheme.equalsIgnoreCase("https")) {
                        continue; // skip rule — unsafe scheme
                    }
                    request.setUri(result);
                    return RequestDecision.proceed(request);
                }
            }

            return RequestDecision.proceed(request);
        };
    }

    /**
     * Safe glob matching (* matches any sequence, ? matches one char).
     * Delegates to {@link GlobMatcher#matches(String, String)} which properly escapes
     * all regex metacharacters, preventing ReDoS attacks.
     */
    private static boolean matchesGlob(String text, String pattern) {
        return GlobMatcher.matches(text, pattern);
    }
}
