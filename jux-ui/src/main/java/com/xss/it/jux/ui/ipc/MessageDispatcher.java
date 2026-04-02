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

import com.xss.it.jux.ui.BaseWindow;
import com.xss.it.jux.ui.WindowRegistry;
import com.xss.it.jux.ui.handle.WindowAccessor;
import xss.it.jux.ui.ipc.IpcResponse;
import xss.it.jux.ui.ipc.Message;
import xss.it.jux.ui.ipc.MessageHandler;
import xss.it.jux.ui.ipc.MessageRegistration;
import xss.it.jux.ui.ipc.TypeReference;
import xss.it.jux.ui.ipc.TypedMessageHandler;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Per-window dispatcher for fire-and-forget messages from JavaScript.
 *
 * <p>Manages a registry of channel-to-handler mappings and dispatches
 * incoming messages to registered handlers on virtual threads. Each
 * {@link xss.it.jux.ui.gui.Window} owns its own {@code MessageDispatcher}
 * instance, ensuring message isolation between windows.</p>
 *
 * <p>Thread-safe: the registry uses {@link ConcurrentHashMap} with
 * {@link CopyOnWriteArrayList} entries, and all handler invocations are
 * submitted to a shared virtual thread executor.</p>
 *
 * <p>This class is internal to the {@code jux-ui} module and must not be
 * exposed in the public API.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
public final class MessageDispatcher {

    private static final Logger LOG = Logger.getLogger(MessageDispatcher.class.getName());

    /** Unique ID generator for handler entries. */
    private static final AtomicLong NEXT_ID = new AtomicLong(1);

    /** Shared virtual thread executor for all dispatchers. */
    private static final ExecutorService WORKERS = Executors.newVirtualThreadPerTaskExecutor();

    /** Whether the reserved {@code __jux_message} command has been installed. */
    private static final AtomicBoolean INSTALLED = new AtomicBoolean(false);

    /** Registry mapping channel names to lists of handler entries. */
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<HandlerEntry>> listeners =
            new ConcurrentHashMap<>();

    /**
     * Installs the reserved {@code __jux_message} command in the global
     * {@link CommandDispatcher}. This command routes incoming fire-and-forget
     * messages from JavaScript to the active window's {@code MessageDispatcher}.
     *
     * <p>Safe to call multiple times — only the first call has any effect.</p>
     *
     * @param windowSupplier supplies the active window's {@code MessageDispatcher};
     *                       returns {@code null} if no window is active
     */
    public static void installReservedCommand(Supplier<MessageDispatcher> windowSupplier) {
        if (INSTALLED.compareAndSet(false, true)) {
            CommandDispatcher.register("__jux_message", msg -> {
                try {
                    String channel = msg.getString("channel");
                    String data = msg.getOptional("data", String.class).orElse("{}");
                    LOG.fine(() -> "__jux_message: channel=" + channel + " data=" + data);

                    // Multi-window: resolve the dispatcher for the window that sent the IPC.
                    // Use the window ID from the IPC dispatch context to find the right window,
                    // then get its dispatcher via the accessor.
                    long windowId = CommandDispatcher.currentWindowId();
                    BaseWindow window = WindowRegistry.get(windowId);
                    MessageDispatcher dispatcher = (window != null)
                            ? WindowAccessor.getMessageDispatcher(window)
                            : windowSupplier.get();

                    if (dispatcher != null) {
                        dispatcher.dispatch(channel, data);
                    } else {
                        LOG.warning("__jux_message: no active dispatcher for channel '" + channel + "'");
                    }
                } catch (Throwable t) {
                    LOG.log(Level.WARNING, "__jux_message handler failed", t);
                }
                return IpcResponse.ok("true");
            });
        }
    }

    /**
     * Registers a handler for the given channel. The handler will be called on
     * a virtual thread every time a message arrives on this channel.
     *
     * @param channel the channel name; must not be {@code null}
     * @param handler the handler to invoke; must not be {@code null}
     * @return a registration that can be used to remove the handler
     * @throws NullPointerException if {@code channel} or {@code handler} is {@code null}
     */
    public MessageRegistration on(String channel, MessageHandler handler) {
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(handler, "handler");
        HandlerEntry entry = new HandlerEntry(NEXT_ID.getAndIncrement(), handler, false);
        listeners.computeIfAbsent(channel, _ -> new CopyOnWriteArrayList<>()).add(entry);
        return () -> removeEntry(channel, entry.id);
    }

    /**
     * Registers a one-time handler for the given channel. The handler will be
     * called on a virtual thread the first time a message arrives on this channel,
     * then automatically removed.
     *
     * @param channel the channel name; must not be {@code null}
     * @param handler the handler to invoke; must not be {@code null}
     * @return a registration that can be used to remove the handler before it fires
     * @throws NullPointerException if {@code channel} or {@code handler} is {@code null}
     */
    public MessageRegistration once(String channel, MessageHandler handler) {
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(handler, "handler");
        HandlerEntry entry = new HandlerEntry(NEXT_ID.getAndIncrement(), handler, true);
        listeners.computeIfAbsent(channel, _ -> new CopyOnWriteArrayList<>()).add(entry);
        return () -> removeEntry(channel, entry.id);
    }

    /**
     * Registers a typed handler that automatically deserializes the message
     * payload to the given POJO type using Jackson Databind.
     *
     * @param channel the channel name; must not be {@code null}
     * @param type    the POJO class to deserialize to; must not be {@code null}
     * @param handler the typed handler; must not be {@code null}
     * @param <T>     the payload type
     * @return a registration that can be used to remove the handler
     */
    public <T> MessageRegistration on(String channel, Class<T> type, TypedMessageHandler<T> handler) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(handler, "handler");
        return on(channel, msg -> handler.handle(msg.as(type)));
    }

    /**
     * Registers a typed handler with generic type support.
     *
     * @param channel the channel name; must not be {@code null}
     * @param typeRef the type reference for generic types; must not be {@code null}
     * @param handler the typed handler; must not be {@code null}
     * @param <T>     the payload type
     * @return a registration that can be used to remove the handler
     */
    public <T> MessageRegistration on(String channel, TypeReference<T> typeRef, TypedMessageHandler<T> handler) {
        Objects.requireNonNull(typeRef, "typeRef");
        Objects.requireNonNull(handler, "handler");
        return on(channel, msg -> handler.handle(msg.as(typeRef)));
    }

    /**
     * Registers a one-time typed handler that automatically deserializes
     * the payload. Removed after first invocation.
     *
     * @param channel the channel name; must not be {@code null}
     * @param type    the POJO class to deserialize to; must not be {@code null}
     * @param handler the typed handler; must not be {@code null}
     * @param <T>     the payload type
     * @return a registration that can be used to remove the handler before it fires
     */
    public <T> MessageRegistration once(String channel, Class<T> type, TypedMessageHandler<T> handler) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(handler, "handler");
        return once(channel, msg -> handler.handle(msg.as(type)));
    }

    /**
     * Registers a one-time typed handler with generic type support.
     * Removed after first invocation.
     *
     * @param channel the channel name; must not be {@code null}
     * @param typeRef the type reference for generic types; must not be {@code null}
     * @param handler the typed handler; must not be {@code null}
     * @param <T>     the payload type
     * @return a registration that can be used to remove the handler before it fires
     */
    public <T> MessageRegistration once(String channel, TypeReference<T> typeRef, TypedMessageHandler<T> handler) {
        Objects.requireNonNull(typeRef, "typeRef");
        Objects.requireNonNull(handler, "handler");
        return once(channel, msg -> handler.handle(msg.as(typeRef)));
    }

    /**
     * Dispatches a message to all handlers registered for the given channel.
     * Each handler is invoked on its own virtual thread. Handlers that throw
     * are logged but do not affect other handlers.
     *
     * <p>One-time handlers ({@code once}) are automatically removed after
     * their first invocation.</p>
     *
     * @param channel the channel name
     * @param rawJson the raw JSON payload
     */
    public void dispatch(String channel, String rawJson) {
        CopyOnWriteArrayList<HandlerEntry> entries = listeners.get(channel);
        if (entries == null || entries.isEmpty()) {
            return;
        }
        Message message = Message.of(channel, rawJson);
        for (HandlerEntry entry : entries) {
            WORKERS.submit(() -> {
                try {
                    entry.handler.handle(message);
                } catch (Throwable t) {
                    LOG.log(Level.WARNING, "Message handler failed on channel '" + channel + "'", t);
                }
                // Auto-remove once handlers after invocation
                if (entry.once) {
                    removeEntry(channel, entry.id);
                }
            });
        }
    }

    /**
     * Returns the number of handlers currently registered across all channels.
     * Useful for testing.
     *
     * @return total handler count
     */
    public int handlerCount() {
        return listeners.values().stream().mapToInt(CopyOnWriteArrayList::size).sum();
    }

    /**
     * Removes a handler entry by ID from the given channel's list.
     *
     * @param channel the channel name
     * @param id      the handler entry ID
     */
    private void removeEntry(String channel, long id) {
        CopyOnWriteArrayList<HandlerEntry> entries = listeners.get(channel);
        if (entries != null) {
            entries.removeIf(e -> e.id == id);
            // Clean up empty lists to prevent unbounded growth
            if (entries.isEmpty()) {
                listeners.remove(channel, entries);
            }
        }
    }

    /**
     * Internal entry holding a handler, its unique ID, and whether it's a one-time handler.
     *
     * @param id      unique identifier for removal
     * @param handler the message handler
     * @param once    if true, auto-removed after first invocation
     */
    private record HandlerEntry(long id, MessageHandler handler, boolean once) {}
}
