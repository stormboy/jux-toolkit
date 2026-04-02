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

package xss.it.jux.ui.plugin;

import xss.it.jux.ui.ipc.InvokeMessage;
import xss.it.jux.ui.ipc.IpcResponse;

/**
 * Plugin interface for extending Jux applications.
 *
 * <p>Plugins are registered with the {@link xss.it.jux.ui.Application} and receive
 * lifecycle callbacks when the application loads and unloads them. They can also
 * handle IPC commands routed to them by name.</p>
 *
 * <h3>Lifecycle</h3>
 * <ol>
 *   <li>{@link #onLoad()} — called when the plugin is registered with the application</li>
 *   <li>{@link #onCommand(InvokeMessage)} — called for IPC commands routed to this plugin</li>
 *   <li>{@link #onUnload()} — called when the plugin is removed or the application shuts down</li>
 * </ol>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * public class LoggingPlugin implements Plugin {
 *
 *     @Override
 *     public String name() {
 *         return "logging";
 *     }
 *
 *     @Override
 *     public void onLoad() {
 *         System.out.println("Logging plugin loaded");
 *     }
 *
 *     @Override
 *     public IpcResponse onCommand(InvokeMessage msg) {
 *         String level = msg.get("level", String.class);
 *         String text = msg.get("text", String.class);
 *         System.out.println("[" + level + "] " + text);
 *         return IpcResponse.ok("logged");
 *     }
 *
 *     @Override
 *     public void onUnload() {
 *         System.out.println("Logging plugin unloaded");
 *     }
 * }
 * }</pre>
 *
 * @author XDSSWAR
 * @since 1.0
 */
public interface Plugin {

    /**
     * Returns the unique name of this plugin.
     *
     * <p>The name is used to route IPC commands and to identify the plugin
     * in log messages and diagnostics. It must be unique across all plugins
     * registered with a single application instance.</p>
     *
     * @return the unique plugin name, never {@code null} or empty
     */
    String name();

    /**
     * Called when the plugin is loaded into the application.
     *
     * <p>This is the plugin's initialization point. Acquire resources, register
     * listeners, or perform any one-time setup here. This method is called on
     * the thread that registers the plugin (typically the application startup
     * thread).</p>
     */
    void onLoad();

    /**
     * Called when an IPC command is routed to this plugin.
     *
     * <p>The default implementation returns an error response indicating the
     * command was not handled. Override this method to process IPC messages
     * directed at this plugin.</p>
     *
     * <p>This method is called on a virtual thread, so blocking I/O
     * (database queries, HTTP calls, file reads) is safe.</p>
     *
     * @param msg the incoming IPC message containing the command and payload
     * @return the response to send back to JavaScript
     */
    default IpcResponse onCommand(InvokeMessage msg) {
        return IpcResponse.error("not handled");
    }

    /**
     * Called when the plugin is unloaded from the application.
     *
     * <p>Release resources, close connections, and perform any cleanup here.
     * The default implementation does nothing. This method is called during
     * application shutdown or when the plugin is explicitly removed.</p>
     */
    default void onUnload() {}
}
