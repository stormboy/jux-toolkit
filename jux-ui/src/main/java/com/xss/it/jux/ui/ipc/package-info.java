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
 * Internal IPC dispatch infrastructure for the Jux UI toolkit.
 *
 * <p>This package is private to the {@code jux-ui} module and contains
 * the command dispatcher, response token, and upcall registry that bridge
 * between the native C ABI and the public IPC API in
 * {@link xss.it.jux.ui.ipc}.</p>
 */
package com.xss.it.jux.ui.ipc;
