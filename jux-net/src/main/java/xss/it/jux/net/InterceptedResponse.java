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

import java.util.Map;

/**
 * Represents an intercepted HTTP response before it reaches the webview.
 * The response can be inspected and modified.
 *
 * <p>All setter methods return {@code this} for fluent chaining:</p>
 * <pre>{@code
 * response.setStatusCode(200)
 *         .setHeader("X-Custom", "value")
 *         .setBodyAsString("{\"status\": \"ok\"}");
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface InterceptedResponse {

    /**
     * Returns the HTTP status code (200, 404, 500, etc.).
     *
     * @return the HTTP status code
     */
    int getStatusCode();

    /**
     * Changes the HTTP status code.
     *
     * @param code the new HTTP status code
     * @return this response for fluent chaining
     */
    InterceptedResponse setStatusCode(int code);

    /**
     * Returns an unmodifiable view of the response headers.
     *
     * @return an unmodifiable map of header names to values
     */
    Map<String, String> getHeaders();

    /**
     * Sets or overwrites a response header.
     *
     * @param name  the header name
     * @param value the header value
     * @return this response for fluent chaining
     */
    InterceptedResponse setHeader(String name, String value);

    /**
     * Removes a response header by name.
     *
     * @param name the header name to remove
     * @return this response for fluent chaining
     */
    InterceptedResponse removeHeader(String name);

    /**
     * Returns the response body as raw bytes.
     *
     * @return the response body bytes
     */
    byte[] getBody();

    /**
     * Replaces the response body with the given raw bytes.
     *
     * @param body the new response body bytes
     * @return this response for fluent chaining
     */
    InterceptedResponse setBody(byte[] body);

    /**
     * Returns the response body as a UTF-8 string.
     *
     * @return the response body as a string
     */
    String getBodyAsString();

    /**
     * Replaces the response body with a UTF-8 encoded string.
     *
     * @param body the new response body as a string
     * @return this response for fluent chaining
     */
    InterceptedResponse setBodyAsString(String body);

    /**
     * Returns the MIME type of the response (derived from the Content-Type header).
     *
     * @return the MIME type string, or {@code null} if not set
     */
    String getMimeType();

    /**
     * Sets the MIME type of the response (updates the Content-Type header).
     *
     * @param mimeType the new MIME type
     * @return this response for fluent chaining
     */
    InterceptedResponse setMimeType(String mimeType);

    /**
     * Returns the original request that produced this response.
     *
     * @return the originating {@link InterceptedRequest}
     */
    InterceptedRequest getRequest();

    /**
     * Returns {@code true} if the response was served from cache.
     *
     * @return {@code true} if cached, {@code false} otherwise
     */
    boolean isFromCache();

    /**
     * Returns the total response time in milliseconds, measured from when the
     * request was sent to when the response was fully received.
     *
     * @return the response time in milliseconds
     */
    long getResponseTimeMs();
}
