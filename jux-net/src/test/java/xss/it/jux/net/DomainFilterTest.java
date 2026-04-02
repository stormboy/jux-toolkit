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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link DomainFilter}.
 */
@DisplayName("DomainFilter")
class DomainFilterTest {

    private InterceptedRequest request(String url) {
        return InterceptedRequestImpl.of(URI.create(url), "GET", Map.of(), null);
    }

    @Test
    @DisplayName("whitelist allows listed domain")
    void whitelist_listedDomain_proceeds() {
        RequestInterceptor filter = DomainFilter.whitelist("example.com").build();
        RequestDecision decision = filter.intercept(request("https://example.com/page"));
        assertInstanceOf(RequestDecision.Proceed.class, decision);
    }

    @Test
    @DisplayName("whitelist blocks unlisted domain")
    void whitelist_unlistedDomain_blocks() {
        RequestInterceptor filter = DomainFilter.whitelist("example.com").build();
        RequestDecision decision = filter.intercept(request("https://evil.com/hack"));
        assertInstanceOf(RequestDecision.Block.class, decision);
    }

    @Test
    @DisplayName("whitelist allows subdomains by default")
    void whitelist_subdomain_proceedsByDefault() {
        RequestInterceptor filter = DomainFilter.whitelist("example.com").build();
        RequestDecision decision = filter.intercept(request("https://api.example.com/v1"));
        assertInstanceOf(RequestDecision.Proceed.class, decision);
    }

    @Test
    @DisplayName("whitelist blocks subdomain when disabled")
    void whitelist_subdomainDisabled_blocks() {
        RequestInterceptor filter = DomainFilter.whitelist("example.com")
                .includeSubdomains(false).build();
        RequestDecision decision = filter.intercept(request("https://api.example.com/v1"));
        assertInstanceOf(RequestDecision.Block.class, decision);
    }

    @Test
    @DisplayName("blacklist blocks listed domain")
    void blacklist_listedDomain_blocks() {
        RequestInterceptor filter = DomainFilter.blacklist("ads.com").build();
        RequestDecision decision = filter.intercept(request("https://ads.com/banner"));
        assertInstanceOf(RequestDecision.Block.class, decision);
    }

    @Test
    @DisplayName("blacklist allows unlisted domain")
    void blacklist_unlistedDomain_proceeds() {
        RequestInterceptor filter = DomainFilter.blacklist("ads.com").build();
        RequestDecision decision = filter.intercept(request("https://example.com/page"));
        assertInstanceOf(RequestDecision.Proceed.class, decision);
    }

    @Test
    @DisplayName("blacklist blocks subdomains by default")
    void blacklist_subdomain_blocksByDefault() {
        RequestInterceptor filter = DomainFilter.blacklist("tracker.io").build();
        RequestDecision decision = filter.intercept(request("https://pixel.tracker.io/img"));
        assertInstanceOf(RequestDecision.Block.class, decision);
    }

    @Test
    @DisplayName("custom reason is used in block decision")
    void reason_customMessage_usedInBlock() {
        RequestInterceptor filter = DomainFilter.blacklist("ads.com")
                .reason("Ad blocked").build();
        RequestDecision decision = filter.intercept(request("https://ads.com/x"));
        assertInstanceOf(RequestDecision.Block.class, decision);
        assertEquals("Ad blocked", ((RequestDecision.Block) decision).reason());
    }

    @Test
    @DisplayName("null host (data URI) always proceeds")
    void whitelist_noHost_proceeds() {
        RequestInterceptor filter = DomainFilter.whitelist("example.com").build();
        // URIs without a host component (like data: or about:) should pass through
        RequestDecision decision = filter.intercept(request("data:text/html,hello"));
        assertInstanceOf(RequestDecision.Proceed.class, decision);
    }

    @Test
    @DisplayName("multiple domains in whitelist")
    void whitelist_multipleDomains_matchesAny() {
        RequestInterceptor filter = DomainFilter.whitelist("a.com", "b.com", "c.com").build();
        assertInstanceOf(RequestDecision.Proceed.class, filter.intercept(request("https://b.com/x")));
        assertInstanceOf(RequestDecision.Block.class, filter.intercept(request("https://d.com/x")));
    }

    @Test
    @DisplayName("domain matching is case-insensitive")
    void whitelist_caseInsensitive_matches() {
        RequestInterceptor filter = DomainFilter.whitelist("Example.COM").build();
        RequestDecision decision = filter.intercept(request("https://example.com/page"));
        assertInstanceOf(RequestDecision.Proceed.class, decision);
    }
}
