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
 * Unit tests for {@link UrlRewriter}.
 */
@DisplayName("UrlRewriter")
class UrlRewriterTest {

    private InterceptedRequest request(String url) {
        return InterceptedRequestImpl.of(URI.create(url), "GET", Map.of(), null);
    }

    @Test
    @DisplayName("rewrites matching URL with path placeholder")
    void rewrite_matchingUrl_replacesPath() {
        RequestInterceptor rewriter = UrlRewriter.builder()
                .rewrite("https://old.com/*", "https://new.com/{path}")
                .build();

        InterceptedRequest req = request("https://old.com/api/v1/users");
        rewriter.intercept(req);

        assertEquals("https://new.com/api/v1/users", req.getUri().toString());
    }

    @Test
    @DisplayName("does not rewrite non-matching URL")
    void rewrite_nonMatchingUrl_unchanged() {
        RequestInterceptor rewriter = UrlRewriter.builder()
                .rewrite("https://old.com/*", "https://new.com/{path}")
                .build();

        InterceptedRequest req = request("https://other.com/page");
        rewriter.intercept(req);

        assertEquals("https://other.com/page", req.getUri().toString());
    }

    @Test
    @DisplayName("first matching rule wins")
    void rewrite_multipleRules_firstMatchWins() {
        RequestInterceptor rewriter = UrlRewriter.builder()
                .rewrite("https://a.com/*", "https://a-new.com/{path}")
                .rewrite("https://b.com/*", "https://b-new.com/{path}")
                .build();

        InterceptedRequest req = request("https://b.com/data");
        rewriter.intercept(req);

        assertEquals("https://b-new.com/data", req.getUri().toString());
    }

    @Test
    @DisplayName("host placeholder is replaced")
    void rewrite_hostPlaceholder_replacesHost() {
        RequestInterceptor rewriter = UrlRewriter.builder()
                .rewrite("https://proxy.com/*", "https://{host}/{path}")
                .build();

        InterceptedRequest req = request("https://proxy.com/api/test");
        rewriter.intercept(req);

        assertEquals("https://proxy.com/api/test", req.getUri().toString());
    }

    @Test
    @DisplayName("always proceeds, never blocks")
    void rewrite_anyRequest_alwaysProceeds() {
        RequestInterceptor rewriter = UrlRewriter.builder()
                .rewrite("https://x.com/*", "https://y.com/{path}")
                .build();

        RequestDecision decision = rewriter.intercept(request("https://z.com/other"));
        assertInstanceOf(RequestDecision.Proceed.class, decision);
    }
}
