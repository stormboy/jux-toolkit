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

/**
 * Events emitted by the network layer for monitoring and debugging.
 * Can be observed via {@link NetworkInterceptorChain#addNetworkEventListener(java.util.function.Consumer)}.
 *
 * <p>This is a sealed interface with the following event types:</p>
 * <ul>
 *   <li>{@link RequestStarted} — a request is about to be sent</li>
 *   <li>{@link ResponseReceived} — a response has been received</li>
 *   <li>{@link RequestBlocked} — a request was blocked by an interceptor</li>
 *   <li>{@link RequestRedirected} — a request was redirected to a different URI</li>
 *   <li>{@link ResponseMocked} — a mock response was served without a network call</li>
 *   <li>{@link RequestFailed} — a request failed due to a network error or timeout</li>
 * </ul>
 *
 * <p>Example:</p>
 * <pre>{@code
 * chain.addNetworkEventListener(event -> {
 *     switch (event) {
 *         case NetworkEvent.RequestBlocked blocked ->
 *             System.out.println("Blocked: " + blocked.reason());
 *         case NetworkEvent.RequestFailed failed ->
 *             System.err.println("Failed: " + failed.error());
 *         default -> {}
 *     }
 * });
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public sealed interface NetworkEvent {

    /**
     * Fired when a request is about to be sent to the network.
     *
     * @param request     the intercepted request
     * @param timestampMs the event timestamp in milliseconds since epoch
     */
    record RequestStarted(InterceptedRequest request, long timestampMs) implements NetworkEvent {}

    /**
     * Fired when a response is received from the network.
     *
     * @param response    the intercepted response
     * @param timestampMs the event timestamp in milliseconds since epoch
     */
    record ResponseReceived(InterceptedResponse response, long timestampMs) implements NetworkEvent {}

    /**
     * Fired when a request was blocked by an interceptor.
     *
     * @param request     the blocked request
     * @param reason      the human-readable reason for blocking
     * @param timestampMs the event timestamp in milliseconds since epoch
     */
    record RequestBlocked(InterceptedRequest request, String reason, long timestampMs) implements NetworkEvent {}

    /**
     * Fired when a request was redirected to a different URI by an interceptor.
     *
     * @param original    the original intercepted request before redirection
     * @param newUri      the URI the request was redirected to
     * @param timestampMs the event timestamp in milliseconds since epoch
     */
    record RequestRedirected(InterceptedRequest original, URI newUri, long timestampMs) implements NetworkEvent {}

    /**
     * Fired when a mock response was served without making a network call.
     *
     * @param request     the request that was mocked
     * @param statusCode  the HTTP status code of the mock response
     * @param timestampMs the event timestamp in milliseconds since epoch
     */
    record ResponseMocked(InterceptedRequest request, int statusCode, long timestampMs) implements NetworkEvent {}

    /**
     * Fired when a request failed due to a network error, timeout, or other failure.
     *
     * @param request     the failed request
     * @param error       the error message describing the failure
     * @param timestampMs the event timestamp in milliseconds since epoch
     */
    record RequestFailed(InterceptedRequest request, String error, long timestampMs) implements NetworkEvent {}
}
