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

package com.xss.it.jux.ui.ipc;

import com.xss.it.jux.ui.arena.NativeArena;
import com.xss.it.jux.ui.ffi.JuxLib;
import xss.it.jux.ui.ipc.CommandHandler;
import xss.it.jux.ui.ipc.InvokeMessage;
import xss.it.jux.ui.ipc.IpcResponse;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Dispatches IPC commands from the native layer to Java handlers.
 *
 * <p>Commands are always dispatched on virtual threads — never on the
 * event loop thread. This means handlers can freely perform blocking
 * operations (JDBC, file I/O, HTTP, etc.).</p>
 *
 * <p>Thread-safe: the registry is a {@link ConcurrentHashMap} and all
 * dispatch work is submitted to a virtual thread executor.</p>
 *
 * <p>This class is internal to the {@code jux-ui} module and must not be
 * exposed in the public API.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class CommandDispatcher {

    /** Error message prefix for unknown commands. */
    private static final String ERR_UNKNOWN_COMMAND = "Unknown command: ";

    /** Global registry mapping command names to handlers (framework signals). */
    private static final Map<String, CommandHandler<?>> registry = new ConcurrentHashMap<>();

    /** Per-window registry: windowId → (commandName → handler). */
    private static final Map<Long, Map<String, CommandHandler<?>>> windowRegistry = new ConcurrentHashMap<>();

    /** Virtual thread executor for handler dispatch. */
    private static final ExecutorService workers = Executors.newVirtualThreadPerTaskExecutor();

    /**
     * Thread-local storing the current IPC dispatch's window ID.
     * Allows handlers (like __jux_message) to know which window the
     * IPC came from without changing the CommandHandler interface.
     */
    private static final ThreadLocal<Long> CURRENT_WINDOW_ID = new ThreadLocal<>();

    /**
     * Returns the window ID for the current IPC dispatch.
     * Only valid inside a CommandHandler callback.
     *
     * @return the native window pointer address, or {@code 0} if unavailable
     */
    public static long currentWindowId() {
        Long id = CURRENT_WINDOW_ID.get();
        return id != null ? id : 0L;
    }

    /**
     * Private constructor to prevent instantiation.
     */
    private CommandDispatcher() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Registers a global command handler (framework signals, shared across all windows).
     *
     * @param name    the command name (must match the JavaScript invoke call)
     * @param handler the handler to invoke
     * @throws NullPointerException if {@code name} or {@code handler} is {@code null}
     */
    public static void register(String name, CommandHandler<?> handler) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(handler, "handler");
        registry.put(name, handler);
    }

    /**
     * Registers a command handler scoped to a specific window.
     *
     * @param windowId the native window pointer address
     * @param name     the command name
     * @param handler  the handler to invoke
     */
    public static void register(long windowId, String name, CommandHandler<?> handler) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(handler, "handler");
        windowRegistry.computeIfAbsent(windowId, _ -> new ConcurrentHashMap<>())
                .put(name, handler);
    }

    /**
     * Removes all commands registered for a specific window.
     *
     * @param windowId the native window pointer address
     */
    public static void unregisterWindow(long windowId) {
        windowRegistry.remove(windowId);
    }

    /**
     * Returns a registered handler by command name.
     *
     * @param name the command name
     * @return the handler, or {@code null} if not registered
     */
    public static CommandHandler<?> getHandler(String name) {
        return registry.get(name);
    }

    /**
     * Dispatches a command to its handler on a virtual thread.
     * Checks the per-window registry first, then falls back to the global registry.
     *
     * <p>If no handler is registered for the command, an error response is
     * sent immediately and the token is released.</p>
     *
     * @param windowId the native window pointer address (for per-window lookup)
     * @param command  the command name
     * @param msg      the parsed invoke message
     * @param token    the response token (Pattern C — shared, ref-counted)
     */
    public static void dispatch(long windowId, String command, InvokeMessage msg, ResponseToken token) {
        // Per-window handlers take priority
        CommandHandler<?> handler = null;
        if (windowId != 0) {
            var windowCmds = windowRegistry.get(windowId);
            if (windowCmds != null) {
                handler = windowCmds.get(command);
            }
        }
        // Fall back to global registry
        if (handler == null) {
            handler = registry.get(command);
        }
        if (handler == null) {
            try (token) {
                NativeArena.callWithString(ERR_UNKNOWN_COMMAND + command, err ->
                    JuxLib.jux_ipc_respond_error(token.ptrOrThrow(), err));
            }
            return;
        }
        final long wid = windowId;
        final CommandHandler<?> h = handler;
        workers.submit(() -> {
            CURRENT_WINDOW_ID.set(wid);
            try (token) {
                IpcResponse resp = h.handle(msg);
                switch (resp) {
                    case IpcResponse.Ok(var json) ->
                        NativeArena.callWithString(json, j ->
                            JuxLib.jux_ipc_respond(token.ptrOrThrow(), j));
                    case IpcResponse.Err(var err) ->
                        NativeArena.callWithString(err, e ->
                            JuxLib.jux_ipc_respond_error(token.ptrOrThrow(), e));
                }
            } catch (Throwable t) {
                System.getLogger("xss.it.jux.ui.ipc").log(System.Logger.Level.WARNING,
                        "IPC handler error for command: " + command, t);
            } finally {
                CURRENT_WINDOW_ID.remove();
            }
        });
    }
}
