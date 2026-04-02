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
import java.util.Map;
import java.util.Optional;

/**
 * Represents an intercepted HTTP request from the webview. The request can be
 * inspected and modified before it is sent to the network.
 *
 * <p>All setter methods return {@code this} for fluent chaining:</p>
 * <pre>{@code
 * request.setHeader("Authorization", "Bearer token")
 *        .setHeader("X-Custom", "value")
 *        .removeHeader("Cookie");
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface InterceptedRequest {

    /**
     * Returns the request URI.
     *
     * @return the URI of this request
     */
    URI getUri();

    /**
     * Changes the request URI.
     *
     * @param uri the new URI for this request
     * @return this request for fluent chaining
     */
    InterceptedRequest setUri(URI uri);

    /**
     * Returns the HTTP method (GET, POST, PUT, DELETE, etc.).
     *
     * @return the HTTP method string
     */
    String getMethod();

    /**
     * Changes the HTTP method.
     *
     * @param method the new HTTP method (e.g., "GET", "POST")
     * @return this request for fluent chaining
     */
    InterceptedRequest setMethod(String method);

    /**
     * Returns an unmodifiable view of the request headers.
     *
     * @return an unmodifiable map of header names to values
     */
    Map<String, String> getHeaders();

    /**
     * Sets or overwrites a header value.
     *
     * @param name  the header name
     * @param value the header value
     * @return this request for fluent chaining
     */
    InterceptedRequest setHeader(String name, String value);

    /**
     * Removes a header by name.
     *
     * @param name the header name to remove
     * @return this request for fluent chaining
     */
    InterceptedRequest removeHeader(String name);

    /**
     * Returns {@code true} if the specified header exists.
     *
     * @param name the header name to check
     * @return {@code true} if the header is present, {@code false} otherwise
     */
    boolean hasHeader(String name);

    /**
     * Returns the value of the specified header, or {@code null} if not present.
     *
     * @param name the header name
     * @return the header value, or {@code null}
     */
    String getHeader(String name);

    /**
     * Returns the request body bytes, or empty if no body (e.g., GET requests).
     *
     * @return an {@link Optional} containing the body bytes, or empty
     */
    Optional<byte[]> getBody();

    /**
     * Sets the request body.
     *
     * @param body the raw bytes of the request body
     * @return this request for fluent chaining
     */
    InterceptedRequest setBody(byte[] body);

    /**
     * Sets the request body as a UTF-8 encoded string.
     *
     * @param body the request body as a string
     * @return this request for fluent chaining
     */
    InterceptedRequest setBodyAsString(String body);

    /**
     * Returns the body as a UTF-8 string, or empty if no body is present.
     *
     * @return an {@link Optional} containing the body string, or empty
     */
    Optional<String> getBodyAsString();

    /**
     * Returns the content type from the headers, or {@code null} if not set.
     *
     * @return the Content-Type header value, or {@code null}
     */
    String getContentType();

    /**
     * Returns {@code true} if this is a navigation request (page load),
     * {@code false} for XHR/fetch requests.
     *
     * @return {@code true} for navigation requests
     */
    boolean isNavigationRequest();

    /**
     * Returns {@code true} if this request is for the main frame,
     * {@code false} for iframes and subresources.
     *
     * @return {@code true} for main frame requests
     */
    boolean isMainFrame();

    /**
     * Returns the resource type of this request (e.g., document, script,
     * stylesheet, image, font, xhr, etc.).
     *
     * @return the resource type string
     */
    String getResourceType();
}
