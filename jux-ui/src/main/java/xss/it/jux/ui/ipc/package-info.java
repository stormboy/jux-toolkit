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
 * Public IPC (inter-process communication) API for the Jux UI toolkit.
 *
 * <p>This package provides the types needed to handle commands invoked from
 * JavaScript running in a {@link xss.it.jux.ui.gui.Window}'s webview:</p>
 * <ul>
 *   <li>{@link xss.it.jux.ui.ipc.CommandHandler} — functional interface for handlers</li>
 *   <li>{@link xss.it.jux.ui.ipc.InvokeMessage} — parsed command payload</li>
 *   <li>{@link xss.it.jux.ui.ipc.IpcResponse} — sealed response type (Ok/Err)</li>
 * </ul>
 */
package xss.it.jux.ui.ipc;
