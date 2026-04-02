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

package com.xss.it.jux.net;

import xss.it.jux.net.InterceptedRequest;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Mutable implementation of {@link InterceptedRequest}. Stores all request
 * properties and supports fluent setter chaining.
 *
 * <p>This class is package-private and intended for internal use only.
 * External code should interact with the {@link InterceptedRequest} interface.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class InterceptedRequestImpl implements InterceptedRequest {

    /**
     * The request URI.
     */
    private URI uri;

    /**
     * The HTTP method (GET, POST, PUT, DELETE, etc.).
     */
    private String method;

    /**
     * The request headers stored in insertion order.
     */
    private final LinkedHashMap<String, String> headers;

    /**
     * The request body bytes, or {@code null} if no body.
     */
    private byte[] body;

    /**
     * Whether this is a navigation request (page load).
     */
    private final boolean navigationRequest;

    /**
     * Whether this request targets the main frame.
     */
    private final boolean mainFrame;

    /**
     * The resource type (e.g., document, script, image).
     */
    private final String resourceType;

    /**
     * Constructs a new {@link InterceptedRequestImpl} with all fields.
     *
     * @param uri               the request URI
     * @param method            the HTTP method
     * @param headers           the request headers
     * @param body              the request body bytes, or {@code null}
     * @param navigationRequest whether this is a navigation request
     * @param mainFrame         whether this request targets the main frame
     * @param resourceType      the resource type string
     */
    public InterceptedRequestImpl(URI uri, String method, LinkedHashMap<String, String> headers,
                                  byte[] body, boolean navigationRequest, boolean mainFrame,
                                  String resourceType) {
        this.uri = uri;
        this.method = method;
        this.headers = headers != null ? new LinkedHashMap<>(headers) : new LinkedHashMap<>();
        this.body = body;
        this.navigationRequest = navigationRequest;
        this.mainFrame = mainFrame;
        this.resourceType = resourceType;
    }

    /**
     * Creates a new {@link InterceptedRequestImpl} with default values for navigation,
     * main frame, and resource type fields.
     *
     * @param uri     the request URI
     * @param method  the HTTP method
     * @param headers the request headers
     * @param body    the request body bytes, or {@code null}
     * @return a new {@link InterceptedRequestImpl} instance
     */
    public static InterceptedRequestImpl of(URI uri, String method, Map<String, String> headers, byte[] body) {
        return new InterceptedRequestImpl(
                uri, method,
                headers != null ? new LinkedHashMap<>(headers) : new LinkedHashMap<>(),
                body, false, true, "document"
        );
    }

    /** {@inheritDoc} */
    @Override
    public URI getUri() {
        return uri;
    }

    /** {@inheritDoc} */
    @Override
    public InterceptedRequest setUri(URI uri) {
        this.uri = uri;
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String getMethod() {
        return method;
    }

    /** {@inheritDoc} */
    @Override
    public InterceptedRequest setMethod(String method) {
        this.method = method;
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Map<String, String> getHeaders() {
        return Collections.unmodifiableMap(headers);
    }

    /** {@inheritDoc} */
    @Override
    public InterceptedRequest setHeader(String name, String value) {
        headers.put(name, value);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public InterceptedRequest removeHeader(String name) {
        headers.remove(name);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public boolean hasHeader(String name) {
        return headers.containsKey(name);
    }

    /** {@inheritDoc} */
    @Override
    public String getHeader(String name) {
        return headers.get(name);
    }

    /** {@inheritDoc} */
    @Override
    public Optional<byte[]> getBody() {
        return Optional.ofNullable(body);
    }

    /** {@inheritDoc} */
    @Override
    public InterceptedRequest setBody(byte[] body) {
        this.body = body;
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public InterceptedRequest setBodyAsString(String body) {
        this.body = body != null ? body.getBytes(StandardCharsets.UTF_8) : null;
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Optional<String> getBodyAsString() {
        return body != null ? Optional.of(new String(body, StandardCharsets.UTF_8)) : Optional.empty();
    }

    /** {@inheritDoc} */
    @Override
    public String getContentType() {
        return headers.get("Content-Type");
    }

    /** {@inheritDoc} */
    @Override
    public boolean isNavigationRequest() {
        return navigationRequest;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isMainFrame() {
        return mainFrame;
    }

    /** {@inheritDoc} */
    @Override
    public String getResourceType() {
        return resourceType;
    }
}
