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
 * Handler for fire-and-forget messages received from JavaScript.
 *
 * <p>Unlike {@link CommandHandler}, message handlers do not return a response.
 * They are part of the bidirectional messaging channel — the counterpart to
 * {@code window.send()} on the Java side and {@code __jux.send()} on the JS side.</p>
 *
 * <p>Implementations are always called on a virtual thread — blocking operations
 * (JDBC, file I/O, HTTP) are safe and encouraged. The framework guarantees that
 * the handler will never be called on the UI thread.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * window.on("user:login", message -> {
 *     String username = message.getString("username");
 *     authenticateUser(username);
 * });
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 *
 * @see Message
 * @see MessageRegistration
 */
@FunctionalInterface
public interface MessageHandler {

    /**
     * Handles a fire-and-forget message from JavaScript.
     *
     * <p>This method is called on a virtual thread. Any exception thrown is
     * logged but does not propagate back to JavaScript — there is no response
     * channel for fire-and-forget messages.</p>
     *
     * @param message the parsed message containing the channel name and payload
     * @throws Exception if handling fails — logged internally, does not affect other handlers
     */
    void handle(Message message) throws Exception;
}
