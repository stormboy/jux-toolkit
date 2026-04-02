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
import com.xss.it.jux.ui.arena.NativeArena;
import com.xss.it.jux.ui.handle.WindowAccessor;
import xss.it.jux.ui.ipc.InvokeMessage;
import xss.it.jux.ui.menu.Menu;
import xss.it.jux.ui.tray.TrayIcon;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Registry for Panama upcall stubs.
 *
 * <p>Upcall stubs are function pointers from Java into the native layer.
 * They <b>must</b> outlive their native registration — a GC'd stub while
 * registered in the C layer is a guaranteed crash.</p>
 *
 * <p>All stubs are allocated with {@link Arena#global()} and stored in
 * static collections for the process lifetime.</p>
 *
 * <p>This class is internal to the {@code jux-ui} module and must not be
 * exposed in the public API.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@SuppressWarnings("restricted")
public final class UpcallRegistry {

    /** Map of IPC command stubs keyed by command name. */
    private static final Map<String, MemorySegment> ipcStubs = new ConcurrentHashMap<>();

    /** List of miscellaneous upcall stubs (event handlers, etc.). */
    private static final List<MemorySegment> miscStubs = new CopyOnWriteArrayList<>();

    /**
     * Map of window references for hit-test callbacks, keyed by a unique
     * identifier. Prevents the Window from being GC'd while the native
     * hit-test callback is installed.
     */
    private static final Map<Long, BaseWindow> hitTestWindows = new ConcurrentHashMap<>();

    /** Counter for generating unique hit-test window IDs. */
    private static final AtomicLong hitTestIdCounter = new AtomicLong(0);

    /**
     * Private constructor to prevent instantiation.
     */
    private UpcallRegistry() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Registers an IPC command upcall stub.
     *
     * @param cmd the command name
     * @param mh  the method handle for the Java callback
     * @param fd  the function descriptor matching the C callback signature
     * @return the upcall stub memory segment
     */
    public static MemorySegment registerIpc(String cmd, MethodHandle mh, FunctionDescriptor fd) {
        MemorySegment stub = Linker.nativeLinker().upcallStub(mh, fd, Arena.global());
        ipcStubs.put(cmd, stub);
        return stub;
    }

    /**
     * Registers a miscellaneous upcall stub (event handlers, asset resolvers, etc.).
     *
     * @param mh the method handle for the Java callback
     * @param fd the function descriptor matching the C callback signature
     * @return the upcall stub memory segment
     */
    public static MemorySegment registerMisc(MethodHandle mh, FunctionDescriptor fd) {
        MemorySegment stub = Linker.nativeLinker().upcallStub(mh, fd, Arena.global());
        miscStubs.add(stub);
        return stub;
    }

    /**
     * Returns the total number of registered upcall stubs.
     *
     * @return the count of all registered stubs
     */
    public static int count() {
        return ipcStubs.size() + miscStubs.size();
    }

    // ── IPC Upcall Entry Point ──────────────────────────────────

    /**
     * The IPC upcall function called by the native layer when a JavaScript
     * invoke message arrives. Reads the command and payload from native
     * memory, creates an {@link InvokeMessage}, and dispatches it.
     *
     * <p>This method must match the C callback signature:
     * {@code void(long requestId, const char* command, const char* payload)}</p>
     *
     * @param requestId  the native request ID for response correlation
     * @param commandSeg the native string pointer for the command name
     * @param payloadSeg the native string pointer for the JSON payload
     */
    @SuppressWarnings("restricted")
    public static void ipcUpcall(MemorySegment webviewPtr, long requestId,
                                  MemorySegment commandSeg, MemorySegment payloadSeg,
                                  MemorySegment ctx) {
        String command = NativeArena.copyString(commandSeg);
        String payload = NativeArena.copyString(payloadSeg);
        if (command == null) {
            return;
        }
        // Resolve the window ID from the webview pointer for per-window dispatch
        long wvAddr = (webviewPtr != null && !webviewPtr.equals(MemorySegment.NULL))
                ? webviewPtr.address() : 0L;
        long windowId = com.xss.it.jux.ui.WebViewRegistry.getWindowId(wvAddr);

        InvokeMessage msg = InvokeMessage.parse(command, payload);
        ResponseToken token = new ResponseToken(requestId);
        CommandDispatcher.dispatch(windowId, command, msg, token);
    }

    /**
     * Creates and registers the global IPC upcall stub.
     *
     * <p>The stub signature matches:
     * {@code void(long requestId, MemorySegment command, MemorySegment payload)}</p>
     *
     * @return the upcall stub memory segment
     */
    public static MemorySegment createIpcUpcallStub() {
        try {
            // Must match: void(webview_ptr, request_id: i64, command, payload, ctx)
            MethodHandle mh = MethodHandles.lookup().findStatic(
                UpcallRegistry.class, "ipcUpcall",
                MethodType.methodType(void.class,
                    MemorySegment.class, long.class,
                    MemorySegment.class, MemorySegment.class,
                    MemorySegment.class)
            );
            FunctionDescriptor fd = FunctionDescriptor.ofVoid(
                ValueLayout.ADDRESS,
                ValueLayout.JAVA_LONG,
                ValueLayout.ADDRESS,
                ValueLayout.ADDRESS,
                ValueLayout.ADDRESS
            );
            return registerMisc(mh, fd);
        } catch (NoSuchMethodException | IllegalAccessException e) {
            throw new RuntimeException("Failed to create IPC upcall stub", e);
        }
    }

    // ── Hit-Test Upcall ──────────────────────────────────────────

    /**
     * The hit-test upcall function called by the native WndProc on every
     * {@code WM_NCHITTEST} message when custom chrome is enabled.
     *
     * <p>This method is invoked on the native message thread and must
     * return as quickly as possible. It delegates to
     * {@link BaseWindow#hitTest(double, double, boolean)}.</p>
     *
     * <p>Signature matches the C callback:
     * {@code int(long windowId, double x, double y, int isOnResizeBorder)}</p>
     *
     * @param windowId         the unique ID assigned when the stub was created
     * @param x                the x-coordinate in logical pixels (client-relative)
     * @param y                the y-coordinate in logical pixels (client-relative)
     * @param isOnResizeBorder 1 if the point is on a resize border, 0 otherwise
     * @return the hit-test code, or {@code 0} to delegate to the native default
     */
    public static int hitTestUpcall(long windowId, int x, int y, boolean isOnResizeBorder, MemorySegment ctx) {
        BaseWindow window = hitTestWindows.get(windowId);
        if (window == null) {
            return 0; // no window — let native handle it
        }
        return WindowAccessor.hitTest(window, (double) x, (double) y, isOnResizeBorder);
    }

    /**
     * Registration result for a hit-test upcall stub.
     *
     * @param id   the unique identifier used to route callbacks to the correct window
     * @param stub the native upcall stub memory segment
     */
    public record HitTestRegistration(long id, MemorySegment stub) {}

    /**
     * Creates and registers a hit-test upcall stub for the given window.
     *
     * <p>The stub is bound to a unique window ID so that the static
     * {@link #hitTestUpcall(long, int, int, boolean, MemorySegment)} method can route
     * the callback to the correct {@link BaseWindow} instance.</p>
     *
     * <p>The C callback signature is:
     * {@code int(int x, int y, bool is_on_resize_border, void* ctx)}</p>
     *
     * @param window the window to bind the hit-test callback to
     * @return the registration containing the unique ID and the upcall stub
     */
    public static HitTestRegistration createHitTestUpcallStub(BaseWindow window) {
        long id = hitTestIdCounter.incrementAndGet();
        hitTestWindows.put(id, window);

        try {
            // Bind the windowId as the first argument.
            // Rust signature: fn(x: i32, y: i32, is_on_resize_border: bool, ctx: *mut c_void) -> i32
            MethodHandle mh = MethodHandles.lookup().findStatic(
                UpcallRegistry.class, "hitTestUpcall",
                MethodType.methodType(int.class, long.class, int.class, int.class, boolean.class, MemorySegment.class)
            );
            mh = MethodHandles.insertArguments(mh, 0, id);

            FunctionDescriptor fd = FunctionDescriptor.of(
                ValueLayout.JAVA_INT,
                ValueLayout.JAVA_INT,
                ValueLayout.JAVA_INT,
                ValueLayout.JAVA_BOOLEAN,
                ValueLayout.ADDRESS
            );
            return new HitTestRegistration(id, registerMisc(mh, fd));
        } catch (NoSuchMethodException | IllegalAccessException e) {
            throw new RuntimeException("Failed to create hit-test upcall stub", e);
        }
    }

    /**
     * Removes the window reference for the given hit-test ID.
     *
     * <p>Called during window disposal to prevent memory leaks and
     * callbacks firing on disposed windows.</p>
     *
     * @param id the hit-test ID returned by {@link #createHitTestUpcallStub}
     */
    public static void unregisterHitTestWindow(long id) {
        if (id != 0) {
            hitTestWindows.remove(id);
        }
    }

    // ── Menu Event Upcall ───────────────────────────────────────────

    /**
     * The menu event upcall function called by the native layer when a
     * native menu item is clicked. Translates the native string ID and
     * dispatches to the Java-side menu handler registry.
     *
     * <p>This method must match the C callback signature:
     * {@code void(uint32_t event_type, const char* item_id, bool checked, void* ctx)}</p>
     *
     * @param eventType  the event type (0 = click)
     * @param itemIdSeg  the native string pointer for the item ID
     * @param checked    the checked state after the click
     * @param ctx        the context pointer (unused)
     */
    public static void menuEventUpcall(int eventType, MemorySegment itemIdSeg,
                                        boolean checked, MemorySegment ctx) {
        String itemId = NativeArena.copyString(itemIdSeg);
        if (itemId != null) {
            Menu.dispatchNativeEvent(itemId, checked);
        }
    }

    /**
     * Creates and registers the global menu event upcall stub.
     *
     * <p>The stub signature matches:
     * {@code void(uint32_t event_type, const char* item_id, bool checked, void* ctx)}</p>
     *
     * @return the upcall stub memory segment
     */
    public static MemorySegment createMenuEventUpcallStub() {
        try {
            MethodHandle mh = MethodHandles.lookup().findStatic(
                UpcallRegistry.class, "menuEventUpcall",
                MethodType.methodType(void.class,
                    int.class, MemorySegment.class,
                    boolean.class, MemorySegment.class)
            );
            FunctionDescriptor fd = FunctionDescriptor.ofVoid(
                ValueLayout.JAVA_INT,
                ValueLayout.ADDRESS,
                ValueLayout.JAVA_BOOLEAN,
                ValueLayout.ADDRESS
            );
            return registerMisc(mh, fd);
        } catch (NoSuchMethodException | IllegalAccessException e) {
            throw new RuntimeException("Failed to create menu event upcall stub", e);
        }
    }

    // ── Tray Click Upcall ───────────────────────────────────────────

    /**
     * The tray click upcall function called by the native layer when the
     * user clicks or double-clicks a system tray icon.
     *
     * <p>This method must match the C callback signature:
     * {@code void(uint32_t event_type, uint32_t button, void* ctx)}</p>
     *
     * @param eventType the event type (0 = click, 1 = double click)
     * @param button    the mouse button (0 = left, 1 = right, 2 = middle)
     * @param ctx       the context pointer (unused)
     */
    public static void trayClickUpcall(int eventType, int button, MemorySegment ctx) {
        TrayIcon.dispatchNativeClick(eventType, button);
    }

    /**
     * Creates and registers the global tray click upcall stub.
     *
     * <p>The stub signature matches:
     * {@code void(uint32_t event_type, uint32_t button, void* ctx)}</p>
     *
     * @return the upcall stub memory segment
     */
    public static MemorySegment createTrayClickUpcallStub() {
        try {
            MethodHandle mh = MethodHandles.lookup().findStatic(
                UpcallRegistry.class, "trayClickUpcall",
                MethodType.methodType(void.class, int.class, int.class, MemorySegment.class)
            );
            FunctionDescriptor fd = FunctionDescriptor.ofVoid(
                ValueLayout.JAVA_INT,
                ValueLayout.JAVA_INT,
                ValueLayout.ADDRESS
            );
            return registerMisc(mh, fd);
        } catch (NoSuchMethodException | IllegalAccessException e) {
            throw new RuntimeException("Failed to create tray click upcall stub", e);
        }
    }
}
