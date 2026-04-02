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
 * Internal application lifecycle management for Jux.
 *
 * <p>This package provides the lifecycle state machine
 * ({@link com.xss.it.jux.ui.lifecycle.AppLifecycle}) and the JVM shutdown
 * hook manager ({@link com.xss.it.jux.ui.lifecycle.ShutdownHook}) used
 * by the {@link xss.it.jux.ui.Application} class to enforce lifecycle
 * ordering and ensure clean resource release.</p>
 *
 * <p><strong>This is a private implementation package.</strong> It is not
 * exported by the {@code xss.it.jux.ui} module and must not be referenced
 * from application code.</p>
 *
 * @since 1.0
 */
package com.xss.it.jux.ui.lifecycle;
