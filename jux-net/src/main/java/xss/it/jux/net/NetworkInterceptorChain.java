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

import java.util.function.Consumer;

/**
 * Manages request and response interceptors for a webview's network traffic.
 * Interceptors are called in registration order.
 *
 * <p>Obtained from a Window via {@code window.getNetworkInterceptorChain()}.</p>
 *
 * <p>Request interceptors are evaluated until one returns a non-{@link RequestDecision.Proceed}
 * decision. Response interceptors are applied sequentially, each receiving the result
 * of the previous interceptor.</p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * NetworkInterceptorChain chain = window.getNetworkInterceptorChain();
 *
 * chain.addRequestInterceptor("auth", request -> {
 *     request.setHeader("Authorization", "Bearer " + getToken());
 *     return RequestDecision.proceed(request);
 * });
 *
 * chain.addResponseInterceptor("logging", response -> {
 *     System.out.println(response.getStatusCode() + " " + response.getRequest().getUri());
 *     return response;
 * });
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface NetworkInterceptorChain {

    // ── Request interceptors ──

    /**
     * Adds a request interceptor to the end of the chain.
     *
     * @param interceptor the request interceptor to add
     */
    void addRequestInterceptor(RequestInterceptor interceptor);

    /**
     * Adds a named request interceptor to the end of the chain.
     * The name can be used later to remove the interceptor.
     *
     * @param name        a unique name for this interceptor
     * @param interceptor the request interceptor to add
     */
    void addRequestInterceptor(String name, RequestInterceptor interceptor);

    /**
     * Removes a request interceptor by reference.
     *
     * @param interceptor the request interceptor to remove
     */
    void removeRequestInterceptor(RequestInterceptor interceptor);

    /**
     * Removes a named request interceptor.
     *
     * @param name the name of the request interceptor to remove
     */
    void removeRequestInterceptor(String name);

    // ── Response interceptors ──

    /**
     * Adds a response interceptor to the end of the chain.
     *
     * @param interceptor the response interceptor to add
     */
    void addResponseInterceptor(ResponseInterceptor interceptor);

    /**
     * Adds a named response interceptor to the end of the chain.
     * The name can be used later to remove the interceptor.
     *
     * @param name        a unique name for this interceptor
     * @param interceptor the response interceptor to add
     */
    void addResponseInterceptor(String name, ResponseInterceptor interceptor);

    /**
     * Removes a response interceptor by reference.
     *
     * @param interceptor the response interceptor to remove
     */
    void removeResponseInterceptor(ResponseInterceptor interceptor);

    /**
     * Removes a named response interceptor.
     *
     * @param name the name of the response interceptor to remove
     */
    void removeResponseInterceptor(String name);

    // ── Management ──

    /**
     * Removes all registered request interceptors.
     */
    void clearRequestInterceptors();

    /**
     * Removes all registered response interceptors.
     */
    void clearResponseInterceptors();

    /**
     * Removes all registered request and response interceptors.
     */
    void clearAll();

    /**
     * Returns the number of registered request interceptors.
     *
     * @return the request interceptor count
     */
    int requestInterceptorCount();

    /**
     * Returns the number of registered response interceptors.
     *
     * @return the response interceptor count
     */
    int responseInterceptorCount();

    /**
     * Enables or disables all interception. When disabled, requests and responses
     * pass through unmodified without invoking any interceptors.
     *
     * @param enabled {@code true} to enable interception, {@code false} to disable
     */
    void setEnabled(boolean enabled);

    /**
     * Returns whether interception is currently enabled.
     *
     * @return {@code true} if interception is enabled
     */
    boolean isEnabled();

    /**
     * Enables or disables request logging. When enabled, all intercepted requests
     * are logged to the console for debugging purposes.
     *
     * @param enabled {@code true} to enable logging, {@code false} to disable
     */
    void setLoggingEnabled(boolean enabled);

    /**
     * Returns whether request logging is currently enabled.
     *
     * @return {@code true} if logging is enabled
     */
    boolean isLoggingEnabled();

    // ── Event listeners ──

    /**
     * Registers a listener for {@link NetworkEvent network events}.
     * Listeners are called on the thread where the event occurs.
     *
     * @param listener the event listener to register
     */
    void addNetworkEventListener(Consumer<NetworkEvent> listener);

    /**
     * Removes a previously registered network event listener.
     *
     * @param listener the event listener to remove
     */
    void removeNetworkEventListener(Consumer<NetworkEvent> listener);
}
