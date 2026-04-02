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
import xss.it.jux.net.NetworkEvent;
import xss.it.jux.net.NetworkInterceptorChain;
import xss.it.jux.net.RequestDecision;
import xss.it.jux.net.RequestInterceptor;
import xss.it.jux.net.ResponseInterceptor;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Thread-safe implementation of {@link NetworkInterceptorChain}. Uses
 * {@link CopyOnWriteArrayList} for all interceptor and listener storage to
 * ensure safe concurrent access.
 *
 * <p>Request interceptors are evaluated in registration order until one returns
 * a non-{@link RequestDecision.Proceed} decision. Response interceptors are
 * applied sequentially, each receiving the result of the previous one.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class NetworkInterceptorChainImpl implements NetworkInterceptorChain {

    /**
     * Counter for auto-generating interceptor names.
     */
    private final AtomicInteger nameCounter = new AtomicInteger(0);

    /**
     * Thread-safe list of named request interceptors.
     */
    private final CopyOnWriteArrayList<NamedInterceptor<RequestInterceptor>> requestInterceptors =
            new CopyOnWriteArrayList<>();

    /**
     * Thread-safe list of named response interceptors.
     */
    private final CopyOnWriteArrayList<NamedInterceptor<ResponseInterceptor>> responseInterceptors =
            new CopyOnWriteArrayList<>();

    /**
     * Thread-safe list of network event listeners.
     */
    private final CopyOnWriteArrayList<Consumer<NetworkEvent>> eventListeners =
            new CopyOnWriteArrayList<>();

    /**
     * Whether interception is enabled.
     */
    private volatile boolean enabled = true;

    /**
     * A named wrapper around an interceptor.
     *
     * @param name        the name of the interceptor
     * @param interceptor the interceptor instance
     * @param <T>         the interceptor type
     */
    record NamedInterceptor<T>(String name, T interceptor) {}

    /**
     * Constructs a new {@link NetworkInterceptorChainImpl} with interception enabled
     * and logging disabled.
     */
    public NetworkInterceptorChainImpl() {
        // defaults are set via field initializers
    }

    /** {@inheritDoc} */
    @Override
    public void addRequestInterceptor(RequestInterceptor interceptor) {
        addRequestInterceptor("interceptor-" + nameCounter.getAndIncrement(), interceptor);
    }

    /** {@inheritDoc} */
    @Override
    public void addRequestInterceptor(String name, RequestInterceptor interceptor) {
        requestInterceptors.add(new NamedInterceptor<>(name, interceptor));
    }

    /** {@inheritDoc} */
    @Override
    public void removeRequestInterceptor(RequestInterceptor interceptor) {
        requestInterceptors.removeIf(ni -> ni.interceptor() == interceptor);
    }

    /** {@inheritDoc} */
    @Override
    public void removeRequestInterceptor(String name) {
        requestInterceptors.removeIf(ni -> ni.name().equals(name));
    }

    /** {@inheritDoc} */
    @Override
    public void addResponseInterceptor(ResponseInterceptor interceptor) {
        addResponseInterceptor("interceptor-" + nameCounter.getAndIncrement(), interceptor);
    }

    /** {@inheritDoc} */
    @Override
    public void addResponseInterceptor(String name, ResponseInterceptor interceptor) {
        responseInterceptors.add(new NamedInterceptor<>(name, interceptor));
    }

    /** {@inheritDoc} */
    @Override
    public void removeResponseInterceptor(ResponseInterceptor interceptor) {
        responseInterceptors.removeIf(ni -> ni.interceptor() == interceptor);
    }

    /** {@inheritDoc} */
    @Override
    public void removeResponseInterceptor(String name) {
        responseInterceptors.removeIf(ni -> ni.name().equals(name));
    }

    /** {@inheritDoc} */
    @Override
    public void clearRequestInterceptors() {
        requestInterceptors.clear();
    }

    /** {@inheritDoc} */
    @Override
    public void clearResponseInterceptors() {
        responseInterceptors.clear();
    }

    /** {@inheritDoc} */
    @Override
    public void clearAll() {
        requestInterceptors.clear();
        responseInterceptors.clear();
    }

    /** {@inheritDoc} */
    @Override
    public int requestInterceptorCount() {
        return requestInterceptors.size();
    }

    /** {@inheritDoc} */
    @Override
    public int responseInterceptorCount() {
        return responseInterceptors.size();
    }

    /** {@inheritDoc} */
    @Override
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isEnabled() {
        return enabled;
    }

    /** {@inheritDoc} */
    @Override
    public void setLoggingEnabled(boolean enabled) {
    }

    /** {@inheritDoc} */
    @Override
    public boolean isLoggingEnabled() {
        return false;
    }

    /** {@inheritDoc} */
    @Override
    public void addNetworkEventListener(Consumer<NetworkEvent> listener) {
        eventListeners.add(listener);
    }

    /** {@inheritDoc} */
    @Override
    public void removeNetworkEventListener(Consumer<NetworkEvent> listener) {
        eventListeners.remove(listener);
    }

    /**
     * Processes an intercepted request through all registered request interceptors.
     * Interceptors are evaluated in registration order. The first interceptor that
     * returns a non-{@link RequestDecision.Proceed} decision wins and subsequent
     * interceptors are skipped.
     *
     * <p>Fires appropriate {@link NetworkEvent} instances to all registered listeners.</p>
     *
     * @param request the intercepted request to process
     * @return the {@link RequestDecision} indicating how to handle the request
     */
    public RequestDecision processRequest(InterceptedRequest request) {
        if (!enabled) {
            return RequestDecision.proceed(request);
        }

        long now = System.currentTimeMillis();
        fireEvent(new NetworkEvent.RequestStarted(request, now));

        RequestDecision decision = RequestDecision.proceed(request);

        for (NamedInterceptor<RequestInterceptor> ni : requestInterceptors) {
            decision = ni.interceptor().intercept(request);

            if (!(decision instanceof RequestDecision.Proceed)) {
                break;
            }
            // Update request reference from Proceed for next interceptor
            request = ((RequestDecision.Proceed) decision).request();
        }

        // Fire decision-specific events
        now = System.currentTimeMillis();
        switch (decision) {
            case RequestDecision.Block block ->
                    fireEvent(new NetworkEvent.RequestBlocked(request, block.reason(), now));
            case RequestDecision.Redirect redirect ->
                    fireEvent(new NetworkEvent.RequestRedirected(request, redirect.targetUri(), now));
            case RequestDecision.MockResponse mock ->
                    fireEvent(new NetworkEvent.ResponseMocked(request, mock.statusCode(), now));
            case RequestDecision.Proceed _ -> {
                // No additional event for proceed
            }
        }

        return decision;
    }

    /**
     * Processes an intercepted response through all registered response interceptors.
     * Each interceptor receives the response (possibly already modified by a previous
     * interceptor) and returns the response to pass to the next.
     *
     * <p>Fires a {@link NetworkEvent.ResponseReceived} event after processing.</p>
     *
     * @param response the intercepted response to process
     * @return the final (possibly modified) response
     */
    public InterceptedResponse processResponse(InterceptedResponse response) {
        if (!enabled) {
            return response;
        }

        InterceptedResponse current = response;
        for (NamedInterceptor<ResponseInterceptor> ni : responseInterceptors) {
            current = ni.interceptor().intercept(current);
        }

        long now = System.currentTimeMillis();
        fireEvent(new NetworkEvent.ResponseReceived(current, now));

        return current;
    }

    /**
     * Fires a network event to all registered listeners.
     *
     * @param event the event to fire
     */
    private void fireEvent(NetworkEvent event) {
        for (Consumer<NetworkEvent> listener : eventListeners) {
            try {
                listener.accept(event);
            } catch (Exception e) {
                System.getLogger("xss.it.jux.net").log(System.Logger.Level.WARNING, "Network event listener threw", e);
            }
        }
    }
}
