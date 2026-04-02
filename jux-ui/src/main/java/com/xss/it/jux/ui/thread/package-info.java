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
 * Internal threading utilities for the Jux UI module.
 *
 * <p>This package provides abstractions for interacting with the native
 * event loop thread:</p>
 * <ul>
 *   <li>{@link com.xss.it.jux.ui.thread.MainThreadEnforcer} — asserts that
 *       an operation is running on the platform UI thread</li>
 *   <li>{@link com.xss.it.jux.ui.thread.PlatformRunLoop} — posts tasks
 *       to the native event loop for asynchronous execution</li>
 * </ul>
 *
 * <p><strong>This is a private implementation package.</strong> It is not
 * exported by the {@code xss.it.jux.ui} module and must not be referenced
 * from application code.</p>
 *
 * @since 1.0
 */
package com.xss.it.jux.ui.thread;
