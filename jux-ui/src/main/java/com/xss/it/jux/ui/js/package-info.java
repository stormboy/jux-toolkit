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
 * JavaScript string escaping, quoting, and Java-to-JSON conversion utilities
 * for the {@code jux-ui} module.
 *
 * <p>This package provides safe building blocks for constructing JavaScript
 * code that is evaluated in the webview via the native FFI bridge:</p>
 * <ul>
 *   <li>{@link com.xss.it.jux.ui.js.JsLiteral} — escape, quote, and build
 *       JS string literals and function calls</li>
 *   <li>{@link com.xss.it.jux.ui.js.JsonConverter} — convert Java objects
 *       ({@link java.util.Map}, {@link String}, numbers, etc.) to
 *       {@link xss.it.jux.base.json.JsonValue} instances</li>
 * </ul>
 *
 * <p><strong>This package is internal to {@code jux-ui} and is not exported.</strong></p>
 */
package com.xss.it.jux.ui.js;
