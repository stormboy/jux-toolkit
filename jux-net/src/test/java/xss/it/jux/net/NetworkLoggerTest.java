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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link NetworkLogger}.
 */
@DisplayName("NetworkLogger")
class NetworkLoggerTest {

    private InterceptedRequest request(String url) {
        return InterceptedRequestImpl.of(URI.create(url), "GET", Map.of(), null);
    }

    @Test
    @DisplayName("logs RequestStarted event")
    void requestStarted_logsMethodAndUri() {
        List<String> lines = new ArrayList<>();
        Consumer<NetworkEvent> logger = NetworkLogger.to(lines::add);

        logger.accept(new NetworkEvent.RequestStarted(request("https://example.com/api"), System.currentTimeMillis()));

        assertEquals(1, lines.size());
        assertTrue(lines.getFirst().contains("GET"));
        assertTrue(lines.getFirst().contains("example.com/api"));
    }

    @Test
    @DisplayName("logs RequestBlocked event with reason")
    void requestBlocked_logsReason() {
        List<String> lines = new ArrayList<>();
        Consumer<NetworkEvent> logger = NetworkLogger.to(lines::add);

        logger.accept(new NetworkEvent.RequestBlocked(request("https://ads.com"), "Ad blocked", System.currentTimeMillis()));

        assertEquals(1, lines.size());
        assertTrue(lines.getFirst().contains("BLOCKED"));
        assertTrue(lines.getFirst().contains("Ad blocked"));
    }

    @Test
    @DisplayName("logs ResponseReceived event with status")
    void responseReceived_logsStatusAndTiming() {
        List<String> lines = new ArrayList<>();
        Consumer<NetworkEvent> logger = NetworkLogger.to(lines::add);

        InterceptedRequest req = request("https://example.com");
        InterceptedResponse resp = InterceptedResponseImpl.of(200, Map.of(),
                "ok".getBytes(StandardCharsets.UTF_8), req);

        logger.accept(new NetworkEvent.ResponseReceived(resp, System.currentTimeMillis()));

        assertEquals(1, lines.size());
        assertTrue(lines.getFirst().contains("200"));
    }

    @Test
    @DisplayName("toConsole returns non-null consumer")
    void toConsole_returnsConsumer() {
        Consumer<NetworkEvent> logger = NetworkLogger.toConsole();
        assertNotNull(logger);
    }

    @Test
    @DisplayName("logs RequestRedirected event")
    void requestRedirected_logsNewUri() {
        List<String> lines = new ArrayList<>();
        Consumer<NetworkEvent> logger = NetworkLogger.to(lines::add);

        logger.accept(new NetworkEvent.RequestRedirected(
                request("https://old.com"), URI.create("https://new.com"), System.currentTimeMillis()));

        assertTrue(lines.getFirst().contains("REDIRECT"));
        assertTrue(lines.getFirst().contains("new.com"));
    }

    @Test
    @DisplayName("logs ResponseMocked event")
    void responseMocked_logsStatusCode() {
        List<String> lines = new ArrayList<>();
        Consumer<NetworkEvent> logger = NetworkLogger.to(lines::add);

        logger.accept(new NetworkEvent.ResponseMocked(request("https://x.com"), 200, System.currentTimeMillis()));

        assertTrue(lines.getFirst().contains("MOCK"));
        assertTrue(lines.getFirst().contains("200"));
    }
}
