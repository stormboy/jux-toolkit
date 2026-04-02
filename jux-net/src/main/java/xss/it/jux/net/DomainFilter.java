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

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * A builder for creating domain-based request interceptors that whitelist
 * or blacklist requests by hostname.
 *
 * <p>Whitelist mode blocks all requests except those to the listed domains.
 * Blacklist mode allows all requests except those to the listed domains.
 * Subdomain matching is enabled by default.</p>
 *
 * <p>Example — whitelist only specific domains:</p>
 * <pre>{@code
 * chain.addRequestInterceptor("domain-filter",
 *     DomainFilter.whitelist("gutenberg.org", "archive.org").build()
 * );
 * }</pre>
 *
 * <p>Example — block ad/tracking domains:</p>
 * <pre>{@code
 * chain.addRequestInterceptor("ad-blocker",
 *     DomainFilter.blacklist("ads.example.com", "tracker.io")
 *         .reason("Blocked by ad filter")
 *         .build()
 * );
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
public final class DomainFilter {

    /**
     * Whether the filter operates in whitelist mode (true) or blacklist mode (false).
     */
    private final boolean whitelistMode;

    /**
     * The set of domains to match against.
     */
    private final Set<String> domains;

    /**
     * Whether to match subdomains (e.g., "sub.example.com" matches "example.com").
     */
    private boolean includeSubdomains = true;

    /**
     * The reason string used when a request is blocked.
     */
    private String reason = "Domain blocked by filter";

    /**
     * Private constructor. Use {@link #whitelist(String...)} or {@link #blacklist(String...)}.
     *
     * @param whitelistMode true for whitelist, false for blacklist
     * @param domains       the domains to filter
     */
    private DomainFilter(boolean whitelistMode, String... domains) {
        this.whitelistMode = whitelistMode;
        this.domains = new LinkedHashSet<>();
        for (String domain : domains) {
            Objects.requireNonNull(domain, "domain");
            this.domains.add(domain.toLowerCase());
        }
    }

    /**
     * Creates a whitelist filter — only requests to the listed domains are allowed,
     * all others are blocked. Requests with no host (e.g., local protocol) are allowed.
     *
     * @param domains the domains to allow (e.g., "example.com", "api.example.com")
     * @return a new builder instance
     */
    public static DomainFilter whitelist(String... domains) {
        return new DomainFilter(true, domains);
    }

    /**
     * Creates a blacklist filter — requests to the listed domains are blocked,
     * all others are allowed.
     *
     * @param domains the domains to block (e.g., "ads.example.com", "tracker.io")
     * @return a new builder instance
     */
    public static DomainFilter blacklist(String... domains) {
        return new DomainFilter(false, domains);
    }

    /**
     * Sets whether subdomains should be matched. When enabled (the default),
     * a filter for {@code "example.com"} also matches {@code "sub.example.com"}.
     *
     * @param include true to include subdomains (default), false for exact match only
     * @return this builder for fluent chaining
     */
    public DomainFilter includeSubdomains(boolean include) {
        this.includeSubdomains = include;
        return this;
    }

    /**
     * Sets the reason message used when a request is blocked.
     *
     * @param reason the block reason (default: "Domain blocked by filter")
     * @return this builder for fluent chaining
     */
    public DomainFilter reason(String reason) {
        this.reason = Objects.requireNonNull(reason, "reason");
        return this;
    }

    /**
     * Builds a {@link RequestInterceptor} that filters requests based on the
     * configured domain list and mode.
     *
     * @return a request interceptor implementing the domain filter
     */
    public RequestInterceptor build() {
        Set<String> filterDomains = Set.copyOf(this.domains);
        boolean whitelist = this.whitelistMode;
        boolean subdomains = this.includeSubdomains;
        String blockReason = this.reason;

        return request -> {
            String host = request.getUri().getHost();
            // No host (local/custom protocol) — always allow
            if (host == null || host.isEmpty()) {
                return RequestDecision.proceed(request);
            }

            host = host.toLowerCase();
            boolean matches = matchesDomain(host, filterDomains, subdomains);

            if (whitelist) {
                // Whitelist: allow if matches, block if not
                return matches
                        ? RequestDecision.proceed(request)
                        : RequestDecision.block(blockReason);
            } else {
                // Blacklist: block if matches, allow if not
                return matches
                        ? RequestDecision.block(blockReason)
                        : RequestDecision.proceed(request);
            }
        };
    }

    /**
     * Checks whether a hostname matches any domain in the set,
     * optionally including subdomains.
     *
     * @param host       the hostname to check (lowercase)
     * @param domains    the set of domains to match against (lowercase)
     * @param subdomains whether to match subdomains
     * @return true if the host matches
     */
    private static boolean matchesDomain(String host, Set<String> domains, boolean subdomains) {
        if (domains.contains(host)) {
            return true;
        }
        if (subdomains) {
            for (String domain : domains) {
                if (host.endsWith("." + domain)) {
                    return true;
                }
            }
        }
        return false;
    }
}
