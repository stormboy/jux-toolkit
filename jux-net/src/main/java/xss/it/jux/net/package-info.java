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

/**
 * Network interception and proxying for the Jux toolkit.
 *
 * <p>Provides a powerful request/response interception pipeline for webview network
 * traffic, giving full control over the request lifecycle with a decision-based model.</p>
 *
 * <h2>Core types</h2>
 * <ul>
 *   <li>{@link xss.it.jux.net.InterceptedRequest} — mutable wrapper around an outgoing HTTP request</li>
 *   <li>{@link xss.it.jux.net.InterceptedResponse} — mutable wrapper around an incoming HTTP response</li>
 *   <li>{@link xss.it.jux.net.RequestDecision} — sealed decision model (proceed, block, redirect, or mock)</li>
 * </ul>
 *
 * <h2>Interceptors</h2>
 * <ul>
 *   <li>{@link xss.it.jux.net.RequestInterceptor} — intercepts outgoing requests before they hit the network</li>
 *   <li>{@link xss.it.jux.net.ResponseInterceptor} — intercepts incoming responses before they reach the webview</li>
 *   <li>{@link xss.it.jux.net.NetworkInterceptorChain} — manages interceptors on a window</li>
 * </ul>
 *
 * <h2>Monitoring and utilities</h2>
 * <ul>
 *   <li>{@link xss.it.jux.net.NetworkEvent} — sealed event hierarchy for network monitoring/debugging</li>
 *   <li>{@link xss.it.jux.net.CorsPolicy} — convenience builder for CORS response interceptors</li>
 * </ul>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
package xss.it.jux.net;
