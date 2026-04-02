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
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link RequestDecision} sealed interface and its factory methods.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class RequestDecisionTest {

    /**
     * Verifies that {@link RequestDecision#proceed(InterceptedRequest)} wraps the request
     * in a {@link RequestDecision.Proceed} instance.
     */
    @Test
    @DisplayName("proceed wraps request in Proceed decision")
    void proceed_wrapsRequest() {
        InterceptedRequest request = InterceptedRequestImpl.of(
                URI.create("https://example.com"), "GET", Map.of(), null);

        RequestDecision decision = RequestDecision.proceed(request);

        assertInstanceOf(RequestDecision.Proceed.class, decision);
        assertSame(request, ((RequestDecision.Proceed) decision).request());
    }

    /**
     * Verifies that {@link RequestDecision#block(String)} stores the reason string
     * in a {@link RequestDecision.Block} instance.
     */
    @Test
    @DisplayName("block stores reason string")
    void block_storesReason() {
        RequestDecision decision = RequestDecision.block("Ad blocked");

        assertInstanceOf(RequestDecision.Block.class, decision);
        assertEquals("Ad blocked", ((RequestDecision.Block) decision).reason());
    }

    /**
     * Verifies that {@link RequestDecision#redirect(URI)} stores the target URI
     * in a {@link RequestDecision.Redirect} instance.
     */
    @Test
    @DisplayName("redirect stores target URI")
    void redirect_storesUri() {
        URI target = URI.create("https://new.example.com/path");

        RequestDecision decision = RequestDecision.redirect(target);

        assertInstanceOf(RequestDecision.Redirect.class, decision);
        assertEquals(target, ((RequestDecision.Redirect) decision).targetUri());
    }

    /**
     * Verifies that {@link RequestDecision#mock(int, String, byte[])} stores status code
     * and body in a {@link RequestDecision.MockResponse} instance.
     */
    @Test
    @DisplayName("mock stores status code and body")
    void mock_storesStatusAndBody() {
        byte[] body = "hello".getBytes(StandardCharsets.UTF_8);

        RequestDecision decision = RequestDecision.mock(200, "text/plain", body);

        assertInstanceOf(RequestDecision.MockResponse.class, decision);
        RequestDecision.MockResponse mock = (RequestDecision.MockResponse) decision;
        assertEquals(200, mock.statusCode());
        assertEquals("text/plain", mock.mimeType());
        assertArrayEquals(body, mock.body());
        assertTrue(mock.headers().isEmpty());
    }

    /**
     * Verifies that {@link RequestDecision#mockJson(int, String)} sets the MIME type
     * to {@code application/json}.
     */
    @Test
    @DisplayName("mockJson sets JSON MIME type")
    void mockJson_setsJsonMimeType() {
        RequestDecision decision = RequestDecision.mockJson(200, "{\"key\":\"value\"}");

        assertInstanceOf(RequestDecision.MockResponse.class, decision);
        RequestDecision.MockResponse mock = (RequestDecision.MockResponse) decision;
        assertEquals("application/json", mock.mimeType());
        assertEquals("{\"key\":\"value\"}", new String(mock.body(), StandardCharsets.UTF_8));
    }

    /**
     * Verifies that {@link RequestDecision#mockHtml(int, String)} sets the MIME type
     * to {@code text/html}.
     */
    @Test
    @DisplayName("mockHtml sets HTML MIME type")
    void mockHtml_setsHtmlMimeType() {
        RequestDecision decision = RequestDecision.mockHtml(200, "<html></html>");

        assertInstanceOf(RequestDecision.MockResponse.class, decision);
        RequestDecision.MockResponse mock = (RequestDecision.MockResponse) decision;
        assertEquals("text/html", mock.mimeType());
        assertEquals("<html></html>", new String(mock.body(), StandardCharsets.UTF_8));
    }
}
