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

/**
 * Intercepts incoming HTTP responses before they reach the webview.
 * Can modify the response status, headers, and body.
 *
 * <p>Interceptors are called in registration order. Each interceptor receives the
 * response (possibly already modified by a previous interceptor) and returns the
 * response to pass to the next interceptor or deliver to the webview.</p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * chain.addResponseInterceptor(response -> {
 *     if (response.getMimeType().contains("json")) {
 *         String body = response.getBodyAsString();
 *         // Transform the JSON body
 *         response.setBodyAsString(transformJson(body));
 *     }
 *     return response;
 * });
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@FunctionalInterface
public interface ResponseInterceptor {

    /**
     * Intercepts an incoming response.
     *
     * @param response the intercepted response (mutable — can be modified)
     * @return the (possibly modified) response to deliver to the webview
     */
    InterceptedResponse intercept(InterceptedResponse response);

    /**
     * Returns an interceptor that only fires for responses with the given status codes.
     *
     * @param statusCodes the HTTP status codes to match (e.g., 404, 500)
     * @return a filtered interceptor that only processes responses with a matching status code
     */
    default ResponseInterceptor forStatus(int... statusCodes) {
        return response -> {
            for (int code : statusCodes) {
                if (response.getStatusCode() == code) {
                    return this.intercept(response);
                }
            }
            return response;
        };
    }

    /**
     * Returns an interceptor that only fires for responses whose MIME type contains
     * the given pattern string.
     *
     * <p>For example, {@code forMimeType("json")} matches both {@code "application/json"}
     * and {@code "application/vnd.api+json"}.</p>
     *
     * @param mimePattern the substring to match within the response MIME type
     * @return a filtered interceptor that only processes responses with a matching MIME type
     */
    default ResponseInterceptor forMimeType(String mimePattern) {
        return response -> {
            if (response.getMimeType() != null && response.getMimeType().contains(mimePattern)) {
                return this.intercept(response);
            }
            return response;
        };
    }
}
