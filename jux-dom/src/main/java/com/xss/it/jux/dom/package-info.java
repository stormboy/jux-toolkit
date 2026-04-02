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
 * Internal DOM implementation classes for the jux-dom module.
 *
 * <p>This package contains the concrete implementations of the public DOM
 * interfaces defined in {@link xss.it.jux.dom}. These classes are not
 * exported to application code — all interaction goes through the public
 * interfaces ({@link xss.it.jux.dom.Document}, {@link xss.it.jux.dom.Element}).</p>
 *
 * <h2>Key implementation classes</h2>
 * <ul>
 *   <li><b>DocumentImpl</b> — implements {@link xss.it.jux.dom.Document},
 *       delegates JavaScript execution to the webview via a write consumer
 *       and read function provided at construction time.</li>
 *   <li><b>ElementImpl</b> — implements {@link xss.it.jux.dom.Element},
 *       generates JavaScript expressions for DOM manipulation and queues
 *       them for batch execution via the document's write queue.</li>
 *   <li><b>DomReadBroker</b> — coordinates synchronous DOM reads from
 *       virtual threads. Each read generates a unique ID, parks the calling
 *       thread on a {@link java.util.concurrent.SynchronousQueue}, and waits
 *       for the JavaScript side to deliver the result via IPC.</li>
 *   <li><b>DomWriteQueue</b> — batches DOM write operations (setAttribute,
 *       addClass, setInnerHtml, etc.) into a single JavaScript string for
 *       efficient evaluation.</li>
 *   <li><b>DomFactory</b> — factory for creating {@link xss.it.jux.dom.Document}
 *       instances with the correct write consumer and read function wiring.</li>
 * </ul>
 *
 * <h2>Threading model</h2>
 * <p>DOM writes are fire-and-forget — they are queued and flushed to the
 * webview's main thread. DOM reads block the calling virtual thread (with
 * a 5-second timeout) until JavaScript delivers the result.</p>
 *
 * @see xss.it.jux.dom.Document
 * @see xss.it.jux.dom.Element
 */
package com.xss.it.jux.dom;
