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
import xss.it.jux.net.InterceptedResponse;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mutable implementation of {@link InterceptedResponse}. Stores all response
 * properties and supports fluent setter chaining.
 *
 * <p>This class is package-private and intended for internal use only.
 * External code should interact with the {@link InterceptedResponse} interface.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class InterceptedResponseImpl implements InterceptedResponse {

    /**
     * The HTTP status code.
     */
    private int statusCode;

    /**
     * The response headers stored in insertion order.
     */
    private final LinkedHashMap<String, String> headers;

    /**
     * The response body bytes.
     */
    private byte[] body;

    /**
     * The original request that produced this response.
     */
    private final InterceptedRequest request;

    /**
     * Whether this response was served from cache.
     */
    private final boolean fromCache;

    /**
     * The total response time in milliseconds.
     */
    private final long responseTimeMs;

    /**
     * Constructs a new {@link InterceptedResponseImpl} with all fields.
     *
     * @param statusCode     the HTTP status code
     * @param headers        the response headers
     * @param body           the response body bytes
     * @param request        the original request
     * @param fromCache      whether the response is from cache
     * @param responseTimeMs the response time in milliseconds
     */
    public InterceptedResponseImpl(int statusCode, LinkedHashMap<String, String> headers,
                                   byte[] body, InterceptedRequest request,
                                   boolean fromCache, long responseTimeMs) {
        this.statusCode = statusCode;
        this.headers = headers != null ? new LinkedHashMap<>(headers) : new LinkedHashMap<>();
        this.body = body != null ? body : new byte[0];
        this.request = request;
        this.fromCache = fromCache;
        this.responseTimeMs = responseTimeMs;
    }

    /**
     * Creates a new {@link InterceptedResponseImpl} with default values for cache
     * and response time fields.
     *
     * @param status  the HTTP status code
     * @param headers the response headers
     * @param body    the response body bytes
     * @param request the original request
     * @return a new {@link InterceptedResponseImpl} instance
     */
    public static InterceptedResponseImpl of(int status, Map<String, String> headers,
                                             byte[] body, InterceptedRequest request) {
        return new InterceptedResponseImpl(
                status,
                headers != null ? new LinkedHashMap<>(headers) : new LinkedHashMap<>(),
                body, request, false, 0L
        );
    }

    /** {@inheritDoc} */
    @Override
    public int getStatusCode() {
        return statusCode;
    }

    /** {@inheritDoc} */
    @Override
    public InterceptedResponse setStatusCode(int code) {
        this.statusCode = code;
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Map<String, String> getHeaders() {
        return Collections.unmodifiableMap(headers);
    }

    /** {@inheritDoc} */
    @Override
    public InterceptedResponse setHeader(String name, String value) {
        headers.put(name, value);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public InterceptedResponse removeHeader(String name) {
        headers.remove(name);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public byte[] getBody() {
        return body;
    }

    /** {@inheritDoc} */
    @Override
    public InterceptedResponse setBody(byte[] body) {
        this.body = body != null ? body : new byte[0];
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String getBodyAsString() {
        return new String(body, StandardCharsets.UTF_8);
    }

    /** {@inheritDoc} */
    @Override
    public InterceptedResponse setBodyAsString(String body) {
        this.body = body != null ? body.getBytes(StandardCharsets.UTF_8) : new byte[0];
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public String getMimeType() {
        return headers.get("Content-Type");
    }

    /** {@inheritDoc} */
    @Override
    public InterceptedResponse setMimeType(String mimeType) {
        headers.put("Content-Type", mimeType);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public InterceptedRequest getRequest() {
        return request;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isFromCache() {
        return fromCache;
    }

    /** {@inheritDoc} */
    @Override
    public long getResponseTimeMs() {
        return responseTimeMs;
    }
}
