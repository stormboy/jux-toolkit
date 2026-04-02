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
 * Internal implementation of the HTML element builder API.
 *
 * <p>This package contains the private implementation classes that power the
 * {@link xss.it.jux.dom.Document#create(String)} API. The key classes are:</p>
 * <ul>
 *   <li>{@link com.xss.it.jux.dom.html.HtmlElement} — the in-memory
 *       {@link xss.it.jux.dom.Element} implementation that stores state locally</li>
 *   <li>{@link com.xss.it.jux.dom.html.HtmlText} — a text node element</li>
 *   <li>{@link com.xss.it.jux.dom.html.HtmlRaw} — a raw HTML passthrough node</li>
 *   <li>{@link com.xss.it.jux.dom.html.HtmlSerializer} — converts an element tree
 *       to an HTML string and collects deferred event bindings</li>
 *   <li>{@link com.xss.it.jux.dom.html.DeferredEventBinding} — holds an event
 *       handler that needs to be applied after HTML injection</li>
 *   <li>{@link com.xss.it.jux.dom.html.HtmlContentResult} — bundles the HTML
 *       string with deferred event bindings</li>
 * </ul>
 *
 * <p>This package is not part of the public API. All user-facing functionality
 * is exposed through the {@link xss.it.jux.dom.Element} and
 * {@link xss.it.jux.dom.Document} interfaces.</p>
 *
 * @author XDSSWAR
 * Created on 03/29/2026
 * Project: jux-toolkit
 */
package com.xss.it.jux.dom.html;
