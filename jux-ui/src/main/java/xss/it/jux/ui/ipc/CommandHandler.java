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

package xss.it.jux.ui.ipc;

/**
 * Handler for an IPC command invoked from JavaScript.
 *
 * <p>Implementations are always called on a virtual thread — blocking
 * operations (JDBC, file I/O, HTTP) are safe and encouraged. The framework
 * guarantees that the handler will never be called on the UI thread.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * window.command("greet", msg -> {
 *     String name = msg.getString("name");
 *     return IpcResponse.ok("Hello, " + name + "!");
 * });
 * }</pre>
 *
 * @param <T> the command parameter type (unused in the signature but
 *            available for implementors to specify expected payload shape)
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@FunctionalInterface
public interface CommandHandler<T> {

    /**
     * Handles an IPC command.
     *
     * @param message the parsed invoke message from JavaScript
     * @return the response to send back to JavaScript
     * @throws Exception if handling fails — will be converted to an error response
     */
    IpcResponse handle(InvokeMessage message) throws Exception;
}
