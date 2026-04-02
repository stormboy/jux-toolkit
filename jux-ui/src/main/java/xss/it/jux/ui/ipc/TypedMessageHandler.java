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
 * Handler for fire-and-forget messages with automatic POJO deserialization.
 *
 * <p>Unlike {@link MessageHandler}, which receives a raw {@link Message},
 * this handler receives a fully deserialized Java object. The framework
 * handles JSON parsing and type conversion internally using Jackson Databind.</p>
 *
 * <p>Implementations are always called on a virtual thread — blocking operations
 * (JDBC, file I/O, HTTP) are safe and encouraged.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * // Simple POJO
 * window.on("user:created", User.class, (User user) -> {
 *     System.out.println("New user: " + user.getName());
 * });
 *
 * // Generic type
 * window.on("data:loaded", new TypeReference<Res<List<Item>>>() {}, (Res<List<Item>> res) -> {
 *     for (Item item : res.getData()) {
 *         processItem(item);
 *     }
 * });
 * }</pre>
 *
 * @param <T> the deserialized payload type
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 *
 * @see MessageHandler
 * @see TypeReference
 */
@FunctionalInterface
public interface TypedMessageHandler<T> {

    /**
     * Handles a fire-and-forget message with a deserialized payload.
     *
     * <p>This method is called on a virtual thread. Any exception thrown is
     * logged but does not propagate back to JavaScript — there is no response
     * channel for fire-and-forget messages.</p>
     *
     * @param payload the deserialized payload object
     * @throws Exception if handling fails — logged internally, does not affect other handlers
     */
    void handle(T payload) throws Exception;
}
