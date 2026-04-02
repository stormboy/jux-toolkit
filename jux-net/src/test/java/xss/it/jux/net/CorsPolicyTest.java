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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link CorsPolicy} builder and the response interceptors it produces.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class CorsPolicyTest {

    /**
     * Creates a simple response for testing CORS header injection.
     *
     * @return a new {@link InterceptedResponse} with status 200 and empty body
     */
    private InterceptedResponse createResponse() {
        InterceptedRequest request = InterceptedRequestImpl.of(
                URI.create("https://example.com"), "GET", Map.of(), null);
        return InterceptedResponseImpl.of(200, Map.of(), "".getBytes(StandardCharsets.UTF_8), request);
    }

    /**
     * Verifies that {@link CorsPolicy#allowAll()} adds all standard CORS headers
     * with wildcard values.
     */
    @Test
    @DisplayName("allowAll adds all CORS headers with wildcard values")
    void allowAll_addsAllCorsHeaders() {
        ResponseInterceptor interceptor = CorsPolicy.allowAll().build();
        InterceptedResponse response = interceptor.intercept(createResponse());

        assertEquals("*", response.getHeaders().get("Access-Control-Allow-Origin"));
        assertEquals("*", response.getHeaders().get("Access-Control-Allow-Methods"));
        assertEquals("*", response.getHeaders().get("Access-Control-Allow-Headers"));
    }

    /**
     * Verifies that a restrictive origin sets the correct
     * {@code Access-Control-Allow-Origin} header.
     */
    @Test
    @DisplayName("builder with restrictive origin sets correct header")
    void builder_restrictiveOrigin_setsCorrectHeader() {
        ResponseInterceptor interceptor = CorsPolicy.builder()
                .allowOrigin("https://api.example.com")
                .build();

        InterceptedResponse response = interceptor.intercept(createResponse());

        assertEquals("https://api.example.com",
                response.getHeaders().get("Access-Control-Allow-Origin"));
    }

    /**
     * Verifies that {@link CorsPolicy#allowMethods(String...)} sets the
     * {@code Access-Control-Allow-Methods} header with comma-separated values.
     */
    @Test
    @DisplayName("builder allowMethods sets methods header")
    void builder_allowMethods_setsMethodsHeader() {
        ResponseInterceptor interceptor = CorsPolicy.builder()
                .allowOrigin("*")
                .allowMethods("GET", "POST")
                .build();

        InterceptedResponse response = interceptor.intercept(createResponse());

        assertEquals("GET, POST",
                response.getHeaders().get("Access-Control-Allow-Methods"));
    }

    /**
     * Verifies that {@link CorsPolicy#allowCredentials(boolean)} sets the
     * {@code Access-Control-Allow-Credentials} header to {@code "true"}.
     */
    @Test
    @DisplayName("builder allowCredentials sets credentials header")
    void builder_allowCredentials_setsCredentialsHeader() {
        ResponseInterceptor interceptor = CorsPolicy.builder()
                .allowOrigin("https://api.example.com")
                .allowCredentials(true)
                .build();

        InterceptedResponse response = interceptor.intercept(createResponse());

        assertEquals("true",
                response.getHeaders().get("Access-Control-Allow-Credentials"));
    }
}
