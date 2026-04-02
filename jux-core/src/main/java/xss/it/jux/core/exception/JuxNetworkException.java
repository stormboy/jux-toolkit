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

package xss.it.jux.core.exception;

import java.net.URI;
import java.util.Objects;

/**
 * Exception thrown when a network request fails.
 *
 * <p>Captures the request URI and HTTP status code to aid in diagnosing
 * network-related failures within the Jux framework.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class JuxNetworkException extends JuxException {

    private static final long serialVersionUID = 1L;

    /**
     * The URI of the request that failed.
     */
    private final URI requestUri;

    /**
     * The HTTP status code returned by the server, or {@code -1} if no response was received.
     */
    private final int statusCode;

    /**
     * Constructs a new {@code JuxNetworkException} with the specified message, request URI,
     * and status code.
     *
     * @param message    the detail message describing the error
     * @param requestUri the URI of the failed request
     * @param statusCode the HTTP status code
     */
    public JuxNetworkException(String message, URI requestUri, int statusCode) {
        super(message);
        this.requestUri = Objects.requireNonNull(requestUri, "requestUri");
        this.statusCode = statusCode;
    }

    /**
     * Constructs a new {@code JuxNetworkException} with the specified message, request URI,
     * status code, and underlying cause.
     *
     * @param message    the detail message describing the error
     * @param requestUri the URI of the failed request
     * @param statusCode the HTTP status code
     * @param cause      the underlying cause of this exception
     */
    public JuxNetworkException(String message, URI requestUri, int statusCode, Throwable cause) {
        super(message, cause);
        this.requestUri = Objects.requireNonNull(requestUri, "requestUri");
        this.statusCode = statusCode;
    }

    /**
     * Returns the URI of the request that failed.
     *
     * @return the request URI
     */
    public URI getRequestUri() {
        return requestUri;
    }

    /**
     * Returns the HTTP status code returned by the server.
     *
     * @return the HTTP status code, or {@code -1} if no response was received
     */
    public int getStatusCode() {
        return statusCode;
    }

    /**
     * Creates a new {@code JuxNetworkException} for a failed network request.
     *
     * @param uri    the URI of the failed request
     * @param status the HTTP status code
     * @param reason a human-readable description of the failure reason
     * @return a new {@code JuxNetworkException} instance
     */
    public static JuxNetworkException forRequest(URI uri, int status, String reason) {
        String message = String.format("Network error [%d] for %s: %s", status, uri, reason);
        return new JuxNetworkException(message, uri, status);
    }
}
