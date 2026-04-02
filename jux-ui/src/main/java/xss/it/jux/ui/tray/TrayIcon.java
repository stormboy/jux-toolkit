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

package xss.it.jux.ui.tray;

import com.xss.it.jux.ui.ffi.JuxLib;
import com.xss.it.jux.ui.handle.TrayHandle;
import xss.it.jux.ui.gui.Image;
import xss.it.jux.ui.gui.MouseButton;
import xss.it.jux.ui.menu.ContextMenu;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * A system tray (notification area) icon with optional tooltip and context menu.
 *
 * <p>{@code TrayIcon} places an icon in the operating system's notification area
 * (the "system tray" on Windows, the menu bar status area on macOS, or the
 * notification area on Linux). An optional tooltip is shown when the user hovers
 * over the icon, and a {@link ContextMenu} can be attached for right-click actions.</p>
 *
 * <h3>Event handling</h3>
 * <p>Use {@link #setOnEvent(Consumer)} to receive all click and double-click
 * events with full {@link MouseButton} information. The context menu is shown
 * automatically on right-click by the native layer — no Java handling needed.</p>
 *
 * <h3>Usage example</h3>
 * <pre>{@code
 * TrayIcon tray = new TrayIcon(Image.of("/icons/tray.png"), "My App");
 * tray.setMenu(contextMenu);
 * tray.setOnEvent(event -> {
 *     if (event instanceof TrayEvent.DoubleClick dbl
 *             && dbl.button() == MouseButton.LEFT) {
 *         Platform.runLater(window::show);
 *     }
 * });
 * }</pre>
 *
 * <h3>Lifecycle</h3>
 * <p>A {@code TrayIcon} owns a native tray resource. When you are done with the
 * icon, call {@link #close()} to release it. If the icon is abandoned without
 * closing, the {@link com.xss.it.jux.core.mem.PointerRegistry} GC safety net
 * will clean it up — but explicit close is strongly preferred.</p>
 *
 * <h3>Thread safety</h3>
 * <p>The underlying handle uses atomic pointer management, so {@link #close()}
 * may be called safely from any thread. Property mutation methods delegate to
 * the native layer which serializes access internally.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 *
 * @see TrayEvent
 * @see MouseButton
 * @see ContextMenu
 */
@SuppressWarnings("restricted")
public final class TrayIcon implements AutoCloseable {

    /**
     * All active tray icons — used by the global native click callback
     * to dispatch events to each instance's handler.
     * Uses a copy-on-write list for thread safety.
     */
    private static final List<TrayIcon> ACTIVE_ICONS = new CopyOnWriteArrayList<>();

    /**
     * Dispatches a native tray click event to all active tray icons.
     *
     * <p><strong>Internal API</strong> — called by the framework's upcall
     * registry when the native layer fires a tray click event.</p>
     *
     * @param eventType 0 = click, 1 = double click
     * @param button    0 = left, 1 = right, 2 = middle
     */
    public static void dispatchNativeClick(int eventType, int button) {
        MouseButton mb = MouseButton.fromCode(button);
        TrayEvent event = eventType == 1
                ? new TrayEvent.DoubleClick(mb)
                : new TrayEvent.Click(mb);

        for (TrayIcon icon : ACTIVE_ICONS) {
            Consumer<TrayEvent> handler = icon.onEvent;
            if (handler != null) {
                Thread.startVirtualThread(() -> handler.accept(event));
            }
        }
    }

    /** The native tray handle — never exposed publicly. */
    private final TrayHandle handle;

    /** Event handler — volatile for thread-safe reads. */
    private volatile Consumer<TrayEvent> onEvent;

    /**
     * Creates a new system tray icon with the given image and tooltip.
     *
     * <p>The icon is immediately visible in the system tray after construction.
     * Use {@link #setMenu(ContextMenu)} to attach a right-click menu and
     * {@link #setOnEvent(Consumer)} to handle click events.</p>
     *
     * @param icon    the tray icon image (PNG recommended); must not be {@code null}
     * @param tooltip the hover tooltip text; must not be {@code null}
     * @throws NullPointerException if {@code icon} or {@code tooltip} is {@code null}
     */
    public TrayIcon(Image icon, String tooltip) {
        Objects.requireNonNull(icon, "icon must not be null");
        Objects.requireNonNull(tooltip, "tooltip must not be null");

        byte[] data = icon.getData();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment iconSeg = arena.allocateFrom(ValueLayout.JAVA_BYTE, data);
            MemorySegment trayPtr = JuxLib.jux_tray_create(
                    MemorySegment.NULL, iconSeg, data.length, tooltip);
            this.handle = TrayHandle.fromSegment(trayPtr);
        }
        ACTIVE_ICONS.add(this);
    }

    /**
     * Updates the tooltip text displayed when the user hovers over the tray icon.
     *
     * @param tooltip the new tooltip text; must not be {@code null}
     * @throws NullPointerException  if {@code tooltip} is {@code null}
     * @throws IllegalStateException if this tray icon has been closed
     */
    public void setTooltip(String tooltip) {
        Objects.requireNonNull(tooltip, "tooltip must not be null");
        JuxLib.jux_tray_set_tooltip(handle.segment(), tooltip);
    }

    /**
     * Replaces the tray icon image.
     *
     * @param icon the new icon image (PNG recommended); must not be {@code null}
     * @throws NullPointerException  if {@code icon} is {@code null}
     * @throws IllegalStateException if this tray icon has been closed
     */
    public void setIcon(Image icon) {
        Objects.requireNonNull(icon, "icon must not be null");
        byte[] data = icon.getData();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment iconSeg = arena.allocateFrom(ValueLayout.JAVA_BYTE, data);
            JuxLib.jux_tray_set_icon(handle.segment(), iconSeg, data.length);
        }
    }

    /**
     * Attaches a context menu to this tray icon.
     *
     * <p>The menu is displayed when the user right-clicks (or control-clicks on
     * macOS) the tray icon. Left-click does <em>not</em> show the menu.
     * The {@code ContextMenu} must remain open (not closed) for as long as it
     * is attached — closing the menu while attached leads to undefined behavior.</p>
     *
     * @param menu the context menu to attach; must not be {@code null}
     * @throws NullPointerException  if {@code menu} is {@code null}
     * @throws IllegalStateException if this tray icon has been closed
     */
    public void setMenu(ContextMenu menu) {
        Objects.requireNonNull(menu, "menu must not be null");
        JuxLib.jux_tray_set_menu(handle.segment(), menu.nativeSegment());
    }

    /**
     * Sets the event handler for tray icon interactions.
     *
     * <p>The handler receives {@link TrayEvent} instances carrying the
     * {@link MouseButton} that triggered the event. Use pattern matching
     * to distinguish click types:</p>
     *
     * <pre>{@code
     * tray.setOnEvent(event -> {
     *     switch (event) {
     *         case TrayEvent.DoubleClick dbl
     *             when dbl.button() == MouseButton.LEFT -> window.show();
     *         default -> { }
     *     }
     * });
     * }</pre>
     *
     * <p>Only one handler is active at a time — setting a new handler replaces
     * the previous one. Pass {@code null} to clear the handler. The handler
     * runs on a virtual thread, so blocking I/O is safe.</p>
     *
     * @param handler the event handler, or {@code null} to clear
     */
    public void setOnEvent(Consumer<TrayEvent> handler) {
        this.onEvent = handler;
    }

    /**
     * Returns the currently registered event handler.
     *
     * @return the current handler, or {@code null} if none is set
     */
    public Consumer<TrayEvent> getOnEvent() {
        return onEvent;
    }

    /**
     * Returns {@code true} if the underlying native tray resource is still alive.
     *
     * @return {@code true} if this tray icon has not been closed
     */
    public boolean isAlive() {
        return handle.isAlive();
    }

    /**
     * Releases the underlying native tray icon resource and removes the icon
     * from the system tray.
     *
     * <p>Safe to call multiple times — only the first invocation performs the
     * actual destruction. Subsequent calls are no-ops.</p>
     */
    @Override
    public void close() {
        ACTIVE_ICONS.remove(this);
        handle.close();
    }
}
