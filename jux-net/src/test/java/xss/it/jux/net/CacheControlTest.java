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
import com.xss.it.jux.net.InterceptedResponseImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link CacheControl}.
 */
@DisplayName("CacheControl")
class CacheControlTest {

    private InterceptedResponse response() {
        InterceptedRequest req = InterceptedRequestImpl.of(
                URI.create("https://example.com"), "GET", Map.of(), null);
        return InterceptedResponseImpl.of(200, new LinkedHashMap<>(),
                "ok".getBytes(StandardCharsets.UTF_8), req);
    }

    @Test
    @DisplayName("noCache sets no-cache, no-store, must-revalidate")
    void noCache_setsAllDirectives() {
        ResponseInterceptor interceptor = CacheControl.noCache().build();
        InterceptedResponse resp = response();
        interceptor.intercept(resp);

        String cc = resp.getHeaders().get("Cache-Control");
        assertNotNull(cc);
        assertTrue(cc.contains("no-cache"));
        assertTrue(cc.contains("no-store"));
        assertTrue(cc.contains("must-revalidate"));
        assertEquals("no-cache", resp.getHeaders().get("Pragma"));
        assertEquals("0", resp.getHeaders().get("Expires"));
    }

    @Test
    @DisplayName("maxAge sets correct max-age value")
    void maxAge_duration_setsSeconds() {
        ResponseInterceptor interceptor = CacheControl.maxAge(Duration.ofHours(1)).build();
        InterceptedResponse resp = response();
        interceptor.intercept(resp);

        String cc = resp.getHeaders().get("Cache-Control");
        assertNotNull(cc);
        assertTrue(cc.contains("max-age=3600"));
    }

    @Test
    @DisplayName("builder combines directives")
    void builder_multipleDirectives_combinedCorrectly() {
        ResponseInterceptor interceptor = CacheControl.builder()
                .isPublic(true)
                .mustRevalidate(true)
                .maxAge(600)
                .build();
        InterceptedResponse resp = response();
        interceptor.intercept(resp);

        String cc = resp.getHeaders().get("Cache-Control");
        assertNotNull(cc);
        assertTrue(cc.contains("public"));
        assertTrue(cc.contains("must-revalidate"));
        assertTrue(cc.contains("max-age=600"));
    }

    @Test
    @DisplayName("private directive is set")
    void isPrivate_setsPrivateDirective() {
        ResponseInterceptor interceptor = CacheControl.builder()
                .isPrivate(true)
                .maxAge(300)
                .build();
        InterceptedResponse resp = response();
        interceptor.intercept(resp);

        String cc = resp.getHeaders().get("Cache-Control");
        assertTrue(cc.contains("private"));
    }
}
