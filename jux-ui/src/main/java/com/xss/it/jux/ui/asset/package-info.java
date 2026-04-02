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
 * Internal asset resolution and serving infrastructure.
 *
 * <p>This package contains the implementation classes for resolving webview
 * asset requests to binary data based on the configured
 * {@link xss.it.jux.ui.AssetSource}. It supports classpath resources,
 * filesystem directories, and development server proxying.</p>
 *
 * <p><strong>This is a private implementation package.</strong> It is not
 * exported by the {@code xss.it.jux.ui} module and must not be referenced
 * from application code.</p>
 *
 * @since 1.0
 */
package com.xss.it.jux.ui.asset;
