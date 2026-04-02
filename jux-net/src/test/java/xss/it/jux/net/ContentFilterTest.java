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
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link ContentFilter}.
 */
@DisplayName("ContentFilter")
class ContentFilterTest {

    private InterceptedResponse response(String mimeType, String body) {
        InterceptedRequest req = InterceptedRequestImpl.of(
                URI.create("https://example.com"), "GET", Map.of(), null);
        LinkedHashMap<String, String> headers = new LinkedHashMap<>();
        headers.put("Content-Type", mimeType);
        return InterceptedResponseImpl.of(200, headers,
                body.getBytes(StandardCharsets.UTF_8), req);
    }

    @Test
    @DisplayName("blockMimeTypes blocks matching type")
    void blockMimeTypes_matchingType_blocksResponse() {
        ResponseInterceptor filter = ContentFilter.blockMimeTypes("application/javascript").build();
        InterceptedResponse resp = response("application/javascript", "alert('hi')");

        InterceptedResponse result = filter.intercept(resp);
        assertEquals(204, result.getStatusCode());
        assertEquals(0, result.getBody().length);
    }

    @Test
    @DisplayName("blockMimeTypes allows non-matching type")
    void blockMimeTypes_nonMatchingType_passesThrough() {
        ResponseInterceptor filter = ContentFilter.blockMimeTypes("application/javascript").build();
        InterceptedResponse resp = response("text/html", "<h1>Hello</h1>");

        InterceptedResponse result = filter.intercept(resp);
        assertEquals(200, result.getStatusCode());
        assertTrue(result.getBody().length > 0);
    }

    @Test
    @DisplayName("allowOnlyMimeTypes allows matching type")
    void allowOnly_matchingType_passesThrough() {
        ResponseInterceptor filter = ContentFilter.allowOnlyMimeTypes("text/html").build();
        InterceptedResponse resp = response("text/html", "<h1>OK</h1>");

        InterceptedResponse result = filter.intercept(resp);
        assertEquals(200, result.getStatusCode());
    }

    @Test
    @DisplayName("allowOnlyMimeTypes blocks non-matching type")
    void allowOnly_nonMatchingType_blocksResponse() {
        ResponseInterceptor filter = ContentFilter.allowOnlyMimeTypes("text/html").build();
        InterceptedResponse resp = response("application/javascript", "code");

        InterceptedResponse result = filter.intercept(resp);
        assertEquals(204, result.getStatusCode());
    }

    @Test
    @DisplayName("wildcard pattern matches subtypes")
    void wildcard_imageWildcard_matchesSubtypes() {
        ResponseInterceptor filter = ContentFilter.allowOnlyMimeTypes("image/*").build();

        InterceptedResponse png = response("image/png", "data");
        InterceptedResponse jpg = response("image/jpeg", "data");
        InterceptedResponse html = response("text/html", "data");

        assertEquals(200, filter.intercept(png).getStatusCode());
        assertEquals(200, filter.intercept(jpg).getStatusCode());
        assertEquals(204, filter.intercept(html).getStatusCode());
    }

    @Test
    @DisplayName("handles MIME type with parameters")
    void mimeWithParams_stripsParams_matches() {
        ResponseInterceptor filter = ContentFilter.allowOnlyMimeTypes("text/html").build();
        InterceptedResponse resp = response("text/html; charset=utf-8", "<h1>OK</h1>");

        InterceptedResponse result = filter.intercept(resp);
        assertEquals(200, result.getStatusCode());
    }
}
