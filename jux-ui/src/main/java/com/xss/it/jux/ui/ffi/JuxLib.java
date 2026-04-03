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

package com.xss.it.jux.ui.ffi;

import com.xss.it.jux.core.NativeLibraryLoader;
import com.xss.it.jux.ui.arena.NativeArena;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.lang.foreign.StructLayout;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

/**
 * Panama FFI bindings to the JUX native C ABI library.
 *
 * <p>All functions are resolved via {@link SymbolLookup} and invoked through
 * {@link MethodHandle} downcall stubs. No JNI is used — this is pure Panama.</p>
 *
 * <p>Each C ABI function maps to a static method with the {@code jux_} prefix.
 * Pointer arguments are passed as {@code long} (address) or {@link MemorySegment}.</p>
 *
 * <p>This class is internal to the {@code jux-ui} module and must not be used
 * directly by application code.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@SuppressWarnings("restricted")
public final class JuxLib {

    /** The system native linker. */
    private static final Linker LINKER = Linker.nativeLinker();

    /**
     * The JuxResult struct layout: {@code { int32_t code; padding(4); pointer message }}.
     */
    static final StructLayout RESULT_LAYOUT = MemoryLayout.structLayout(
        ValueLayout.JAVA_INT.withName("code"),
        MemoryLayout.paddingLayout(4),
        ValueLayout.ADDRESS.withName("message")
    );

    /** The native symbol lookup, initialized in the static block. */
    private static final SymbolLookup LOOKUP;

    /**
     * Private constructor to prevent instantiation.
     */
    private JuxLib() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // ── Library Loading ─────────────────────────────────────────

    static {
        NativeLibraryLoader.ensureLoaded();
        LOOKUP = SymbolLookup.loaderLookup();
        initHandles();
    }

    /**
     * Resolves a symbol and creates a downcall method handle.
     *
     * @param name the native function name
     * @param fd   the function descriptor
     * @return the downcall method handle
     */
    private static MethodHandle downcall(String name, FunctionDescriptor fd) {
        MemorySegment symbol = LOOKUP.find(name)
            .orElseThrow(() -> new UnsatisfiedLinkError("Symbol not found: " + name));
        return LINKER.downcallHandle(symbol, fd);
    }

    // ── Method Handles ──────────────────────────────────────────

    private static MethodHandle h_abi_version;
    private static MethodHandle h_app_create;
    private static MethodHandle h_app_destroy;
    private static MethodHandle h_app_get_proxy;
    private static MethodHandle h_event_loop_proxy_destroy;
    private static MethodHandle h_run_loop;
    private static MethodHandle h_run_on_main_thread;
    private static MethodHandle h_window_create;
    private static MethodHandle h_window_create_on_thread;
    private static MethodHandle h_window_destroy;
    private static MethodHandle h_window_set_title;
    private static MethodHandle h_window_get_title;
    private static MethodHandle h_window_set_inner_size;
    private static MethodHandle h_window_set_min_inner_size;
    private static MethodHandle h_window_set_position;
    private static MethodHandle h_window_set_resizable;
    private static MethodHandle h_window_set_minimizable;
    private static MethodHandle h_window_set_maximizable;
    private static MethodHandle h_window_set_decorations;
    private static MethodHandle h_window_set_always_on_top;
    private static MethodHandle h_window_set_visible;
    private static MethodHandle h_window_set_fullscreen;
    private static MethodHandle h_window_minimize;
    private static MethodHandle h_window_maximize;
    private static MethodHandle h_window_center;
    private static MethodHandle h_window_set_icon;
    private static MethodHandle h_webview_create;
    private static MethodHandle h_webview_create_with_assets;
    private static MethodHandle h_webview_destroy;
    private static MethodHandle h_webview_load_url;
    private static MethodHandle h_webview_load_html;
    private static MethodHandle h_webview_eval;
    private static MethodHandle h_webview_eval_main_thread;
    private static MethodHandle h_webview_open_devtools;
    private static MethodHandle h_webview_close_devtools;
    private static MethodHandle h_webview_is_devtools_open;
    private static MethodHandle h_webview_set_zoom;
    private static MethodHandle h_webview_set_bg_color;
    private static MethodHandle h_webview_clear_data;
    private static MethodHandle h_webview_print;
    private static MethodHandle h_webview_set_status_bar;
    private static MethodHandle h_window_is_maximized;
    private static MethodHandle h_ipc_respond;
    private static MethodHandle h_ipc_respond_error;
    private static MethodHandle h_response_token_drop;
    private static MethodHandle h_ipc_clear_pending;
    private static MethodHandle h_free_string;
    private static MethodHandle h_ipc_set_handler;
    private static MethodHandle h_set_run_event_callback;
    private static MethodHandle h_window_set_visible_async;
    private static MethodHandle h_window_minimize_async;
    private static MethodHandle h_window_maximize_async;
    private static MethodHandle h_window_close_async;
    private static MethodHandle h_window_drag_async;
    private static MethodHandle h_window_install_custom_chrome;
    private static MethodHandle h_chrome_create_overlay;
    private static MethodHandle h_chrome_update_max_btn;
    private static MethodHandle h_chrome_set_snap_cursor;
    private static MethodHandle h_window_request_focus;
    private static MethodHandle h_window_release_focus;
    private static MethodHandle h_window_set_owner;
    private static MethodHandle h_window_set_enabled;
    private static MethodHandle h_window_center_on_owner;

    // ── Dialog ──────────────────────────────────────────────────
    private static MethodHandle h_dialog_open_file;
    private static MethodHandle h_dialog_save_file;
    private static MethodHandle h_dialog_message;

    // ── Context Menu ────────────────────────────────────────────
    private static MethodHandle h_context_menu_build;
    private static MethodHandle h_context_menu_popup;
    private static MethodHandle h_menu_destroy;
    private static MethodHandle h_menu_set_event_handler;
    private static MethodHandle h_menu_item_set_enabled;
    private static MethodHandle h_menu_item_set_checked;
    private static MethodHandle h_menu_item_set_label;

    // ── Tray ────────────────────────────────────────────────────
    private static MethodHandle h_tray_create;
    private static MethodHandle h_tray_destroy;
    private static MethodHandle h_tray_set_tooltip;
    private static MethodHandle h_tray_set_icon;
    private static MethodHandle h_tray_set_menu;
    private static MethodHandle h_tray_set_click_handler;

    // ── Notification ───────────────────────────────────────────
    private static MethodHandle h_notification_show;

    // ── Plugin ──────────────────────────────────────────────────
    private static MethodHandle h_plugin_register;
    private static MethodHandle h_plugin_unregister;
    private static MethodHandle h_plugin_is_registered;

    // ── Asset ───────────────────────────────────────────────────
    private static MethodHandle h_asset_set_resolver;

    /**
     * The JuxMenuItemDef struct layout:
     * {@code { pointer id; pointer label; uint32 item_type; bool checked; bool enabled; padding(2) }}.
     */
    public static final StructLayout MENU_ITEM_DEF_LAYOUT = MemoryLayout.structLayout(
        ValueLayout.ADDRESS.withName("id"),
        ValueLayout.ADDRESS.withName("label"),
        ValueLayout.JAVA_INT.withName("item_type"),
        ValueLayout.JAVA_BOOLEAN.withName("checked"),
        ValueLayout.JAVA_BOOLEAN.withName("enabled"),
        MemoryLayout.paddingLayout(2),
        ValueLayout.ADDRESS.withName("icon_data"),
        ValueLayout.JAVA_LONG.withName("icon_len")
    );

    /**
     * The JuxAsset struct layout:
     * {@code { pointer data; long len; pointer mime_type }}.
     */
    static final StructLayout JUX_ASSET_LAYOUT = MemoryLayout.structLayout(
        ValueLayout.ADDRESS.withName("data"),
        ValueLayout.JAVA_LONG.withName("len"),
        ValueLayout.ADDRESS.withName("mime_type")
    );

    /**
     * Initializes all downcall method handles after the native library is loaded.
     */
    private static void initHandles() {
        // ── ABI Version ─────────────────────────────────────────
        h_abi_version = downcall("jux_abi_version",
            FunctionDescriptor.of(ValueLayout.JAVA_INT));

        // ── App Lifecycle ───────────────────────────────────────
        h_app_create = downcall("jux_app_create",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));
        h_app_destroy = downcall("jux_app_destroy",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        h_app_get_proxy = downcall("jux_app_get_proxy",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_event_loop_proxy_destroy = downcall("jux_event_loop_proxy_destroy",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        h_run_loop = downcall("jux_run_loop",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_run_on_main_thread = downcall("jux_run_on_main_thread",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

        // ── Window ──────────────────────────────────────────────
        h_window_create = downcall("jux_window_create",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_window_create_on_thread = downcall("jux_window_create_on_thread",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_window_destroy = downcall("jux_window_destroy",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        h_window_set_title = downcall("jux_window_set_title",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_window_get_title = downcall("jux_window_get_title",
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_window_set_inner_size = downcall("jux_window_set_inner_size",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE));
        h_window_set_min_inner_size = downcall("jux_window_set_min_inner_size",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE));
        h_window_set_position = downcall("jux_window_set_position",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE));
        h_window_set_resizable = downcall("jux_window_set_resizable",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN));
        h_window_set_minimizable = downcall("jux_window_set_minimizable",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN));
        h_window_set_maximizable = downcall("jux_window_set_maximizable",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN));
        h_window_set_decorations = downcall("jux_window_set_decorations",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN));
        h_window_set_always_on_top = downcall("jux_window_set_always_on_top",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN));
        h_window_set_visible = downcall("jux_window_set_visible",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN));
        h_window_set_fullscreen = downcall("jux_window_set_fullscreen",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN));
        h_window_minimize = downcall("jux_window_minimize",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));
        h_window_maximize = downcall("jux_window_maximize",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));
        h_window_center = downcall("jux_window_center",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));
        h_window_set_icon = downcall("jux_window_set_icon",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));

        // ── Async window controls (thread-safe) ─────────────────
        h_window_set_visible_async = downcall("jux_window_set_visible_async",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN));
        h_window_minimize_async = downcall("jux_window_minimize_async",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));
        h_window_maximize_async = downcall("jux_window_maximize_async",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));
        h_window_close_async = downcall("jux_window_close_async",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));
        h_window_drag_async = downcall("jux_window_drag_async",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));

        h_window_is_maximized = downcall("jux_window_is_maximized",
            FunctionDescriptor.of(ValueLayout.JAVA_BOOLEAN, ValueLayout.ADDRESS));

        // ── Custom Chrome ────────────────────────────────────────
        h_window_install_custom_chrome = downcall("jux_window_install_custom_chrome",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_chrome_create_overlay = downcall("jux_chrome_create_overlay",
            FunctionDescriptor.ofVoid());
        h_chrome_update_max_btn = downcall("jux_chrome_update_max_btn",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        h_chrome_set_snap_cursor = downcall("jux_chrome_set_snap_cursor",
            FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT));
        h_window_request_focus = downcall("jux_window_request_focus",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));
        h_window_release_focus = downcall("jux_window_release_focus",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));
        h_window_set_owner = downcall("jux_window_set_owner",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_window_set_enabled = downcall("jux_window_set_enabled",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN));
        h_window_center_on_owner = downcall("jux_window_center_on_owner",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

        // ── WebView ─────────────────────────────────────────────
        h_webview_create = downcall("jux_webview_create",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN, ValueLayout.ADDRESS));
        h_webview_create_with_assets = downcall("jux_webview_create_with_assets",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_webview_destroy = downcall("jux_webview_destroy",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        h_webview_load_url = downcall("jux_webview_load_url",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_webview_load_html = downcall("jux_webview_load_html",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_webview_eval = downcall("jux_webview_evaluate_script",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_webview_eval_main_thread = downcall("jux_webview_evaluate_script_main_thread",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_webview_open_devtools = downcall("jux_webview_open_devtools",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        h_webview_close_devtools = downcall("jux_webview_close_devtools",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        h_webview_is_devtools_open = downcall("jux_webview_is_devtools_open",
            FunctionDescriptor.of(ValueLayout.JAVA_BOOLEAN, ValueLayout.ADDRESS));
        h_webview_set_zoom = downcall("jux_webview_set_zoom",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_DOUBLE));
        h_webview_set_bg_color = downcall("jux_webview_set_background_color",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS,
                ValueLayout.JAVA_BYTE, ValueLayout.JAVA_BYTE, ValueLayout.JAVA_BYTE, ValueLayout.JAVA_BYTE));
        h_webview_clear_data = downcall("jux_webview_clear_all_browsing_data",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));
        h_webview_print = downcall("jux_webview_print",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));
        h_webview_set_status_bar = downcall("jux_webview_set_status_bar_enabled",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN));

        // ── IPC ─────────────────────────────────────────────────
        h_ipc_respond = downcall("jux_ipc_respond",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
        h_ipc_respond_error = downcall("jux_ipc_respond_error",
            FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
        h_response_token_drop = downcall("jux_response_token_drop",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        h_ipc_clear_pending = downcall("jux_ipc_clear_pending",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        h_ipc_set_handler = downcall("jux_ipc_set_handler",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_set_run_event_callback = downcall("jux_set_run_event_callback",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS));

        // ── String ──────────────────────────────────────────────
        h_free_string = downcall("jux_free_string",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));

        // ── Dialog ──────────────────────────────────────────────
        h_dialog_open_file = downcall("jux_dialog_open_file",
            FunctionDescriptor.of(ValueLayout.ADDRESS,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_dialog_save_file = downcall("jux_dialog_save_file",
            FunctionDescriptor.of(ValueLayout.ADDRESS,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_dialog_message = downcall("jux_dialog_message",
            FunctionDescriptor.of(ValueLayout.JAVA_INT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

        // ── Context Menu ────────────────────────────────────────
        h_context_menu_build = downcall("jux_context_menu_build",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
        h_context_menu_popup = downcall("jux_context_menu_popup",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        h_menu_destroy = downcall("jux_menu_destroy",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        h_menu_set_event_handler = downcall("jux_menu_set_event_handler",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_menu_item_set_enabled = downcall("jux_menu_item_set_enabled",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN));
        h_menu_item_set_checked = downcall("jux_menu_item_set_checked",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN));
        h_menu_item_set_label = downcall("jux_menu_item_set_label",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

        // ── Tray ────────────────────────────────────────────────
        h_tray_create = downcall("jux_tray_create",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_tray_destroy = downcall("jux_tray_destroy",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        h_tray_set_tooltip = downcall("jux_tray_set_tooltip",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_tray_set_icon = downcall("jux_tray_set_icon",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        h_tray_set_menu = downcall("jux_tray_set_menu",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_tray_set_click_handler = downcall("jux_tray_set_click_handler",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS));

        // ── Notification ───────────────────────────────────────
        h_notification_show = downcall("jux_notification_show",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                ValueLayout.ADDRESS, ValueLayout.JAVA_LONG,
                ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));

        // ── Plugin ──────────────────────────────────────────────
        h_plugin_register = downcall("jux_plugin_register",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_plugin_unregister = downcall("jux_plugin_unregister",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        h_plugin_is_registered = downcall("jux_plugin_is_registered",
            FunctionDescriptor.of(ValueLayout.JAVA_BOOLEAN,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS));

        // ── Asset ───────────────────────────────────────────────
        h_asset_set_resolver = downcall("jux_asset_set_resolver",
            FunctionDescriptor.of(RESULT_LAYOUT,
                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    }

    // ── Result Helpers ──────────────────────────────────────────

    /**
     * Extracts the error code from a JuxResult memory segment.
     *
     * @param result the result struct segment
     * @return 0 on success, non-zero on error
     */
    private static int resultCode(MemorySegment result) {
        return result.get(ValueLayout.JAVA_INT, 0);
    }

    /**
     * Extracts the error message from a JuxResult and frees the native string.
     *
     * @param result the result struct segment
     * @return the error message, or {@code null} on success
     */
    private static String resultMessage(MemorySegment result) {
        MemorySegment msgPtr = result.get(ValueLayout.ADDRESS, 8);
        if (msgPtr.equals(MemorySegment.NULL)) {
            return null;
        }
        String msg = NativeArena.copyString(msgPtr);
        jux_free_string(msgPtr);
        return msg;
    }

    /**
     * Checks a JuxResult and throws if it indicates failure.
     *
     * @param result  the result struct segment
     * @param context description of the operation for error messages
     * @throws RuntimeException if the result code is non-zero
     */
    static void checkResult(MemorySegment result, String context) {
        int code = resultCode(result);
        if (code != 0) {
            String msg = resultMessage(result);
            throw new RuntimeException(context + ": " + (msg != null ? msg : "error code " + code));
        }
    }

    // ── Public API Methods ──────────────────────────────────────

    /**
     * Returns the ABI version encoded as {@code 0xMMmmpp}.
     *
     * @return the ABI version number
     */
    public static int jux_abi_version() {
        try {
            return (int) h_abi_version.invokeExact();
        } catch (Throwable t) {
            throw new RuntimeException("jux_abi_version failed", t);
        }
    }

    // ── App Lifecycle ───────────────────────────────────────────

    /**
     * Creates a new application. Returns the app handle as a {@link MemorySegment} pointer.
     *
     * @return the native app handle
     */
    public static MemorySegment jux_app_create() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outPtr = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment result = (MemorySegment) h_app_create.invokeExact(
                (SegmentAllocator) arena, outPtr);
            checkResult(result, "jux_app_create");
            return outPtr.get(ValueLayout.ADDRESS, 0);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_app_create failed", t); }
    }

    /**
     * Destroys an application handle.
     *
     * @param ptr the app handle segment
     */
    public static void jux_app_destroy(MemorySegment ptr) {
        try {
            h_app_destroy.invokeExact(ptr);
        } catch (Throwable t) { throw new RuntimeException("jux_app_destroy failed", t); }
    }

    /**
     * Destroys an application handle (long overload for {@link com.xss.it.jux.core.mem.Destructor}).
     *
     * @param ptr the app handle address
     */
    public static void jux_app_destroy(long ptr) {
        jux_app_destroy(MemorySegment.ofAddress(ptr));
    }

    /**
     * Gets the event loop proxy from an app handle.
     *
     * @param app the app handle
     * @return the proxy handle segment
     */
    public static MemorySegment jux_app_get_proxy(MemorySegment app) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outPtr = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment result = (MemorySegment) h_app_get_proxy.invokeExact(
                (SegmentAllocator) arena, app, outPtr);
            checkResult(result, "jux_app_get_proxy");
            return outPtr.get(ValueLayout.ADDRESS, 0);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_app_get_proxy failed", t); }
    }

    /**
     * Destroys an event loop proxy handle.
     *
     * @param ptr the proxy handle segment
     */
    public static void jux_event_loop_proxy_destroy(MemorySegment ptr) {
        try {
            h_event_loop_proxy_destroy.invokeExact(ptr);
        } catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Destroys an event loop proxy handle (long overload).
     *
     * @param ptr the proxy handle address
     */
    public static void jux_event_loop_proxy_destroy(long ptr) {
        jux_event_loop_proxy_destroy(MemorySegment.ofAddress(ptr));
    }

    /**
     * Runs the native event loop. This call never returns on macOS/Windows.
     *
     * @param app the app handle
     */
    public static void jux_run_loop(MemorySegment app) {
        try {
            h_run_loop.invokeExact(app, MemorySegment.NULL, MemorySegment.NULL);
        } catch (Throwable t) { throw new RuntimeException("jux_run_loop failed", t); }
    }

    /**
     * Runs the native event loop with a run-event callback.
     *
     * @param app      the app handle
     * @param callback the run-event callback function pointer
     * @param ctx      the context pointer passed to the callback
     */
    public static void jux_run_loop(MemorySegment app, MemorySegment callback, MemorySegment ctx) {
        try {
            h_run_loop.invokeExact(app, callback, ctx);
        } catch (Throwable t) { throw new RuntimeException("jux_run_loop failed", t); }
    }

    /**
     * Schedules a callback to run on the main thread via the event loop proxy.
     *
     * @param proxy    the event loop proxy handle
     * @param callback the callback function pointer
     * @param ctx      the context pointer passed to the callback
     */
    public static void jux_run_on_main_thread(MemorySegment proxy, MemorySegment callback, MemorySegment ctx) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_run_on_main_thread.invokeExact(
                (SegmentAllocator) arena, proxy, callback, ctx);
            checkResult(result, "jux_run_on_main_thread");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_run_on_main_thread failed", t); }
    }

    // ── Window ──────────────────────────────────────────────────

    /**
     * Creates a window attached to the given app.
     *
     * @param app the app handle
     * @return the window handle segment
     */
    public static MemorySegment jux_window_create(MemorySegment app) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outPtr = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment result = (MemorySegment) h_window_create.invokeExact(
                (SegmentAllocator) arena, app, outPtr);
            checkResult(result, "jux_window_create");
            return outPtr.get(ValueLayout.ADDRESS, 0);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_window_create failed", t); }
    }

    /**
     * Creates a new window on a dedicated OS thread with its own event loop.
     * Used for secondary windows (Dialog, etc.) created at runtime after
     * the main event loop has started. Blocks until the window is ready.
     *
     * @param app the app handle segment
     * @return the window handle segment
     */
    @SuppressWarnings("restricted")
    public static MemorySegment jux_window_create_on_thread(MemorySegment app) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outPtr = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment result = (MemorySegment) h_window_create_on_thread.invokeExact(
                (SegmentAllocator) arena, app, outPtr);
            checkResult(result, "jux_window_create_on_thread");
            return outPtr.get(ValueLayout.ADDRESS, 0);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_window_create_on_thread failed", t); }
    }

    /**
     * Destroys a window handle.
     *
     * @param ptr the window handle segment
     */
    public static void jux_window_destroy(MemorySegment ptr) {
        try {
            h_window_destroy.invokeExact(ptr);
        } catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Destroys a window handle (long overload for {@link com.xss.it.jux.core.mem.Destructor}).
     *
     * @param ptr the window handle address
     */
    public static void jux_window_destroy(long ptr) {
        jux_window_destroy(MemorySegment.ofAddress(ptr));
    }

    /**
     * Sets the window title.
     *
     * @param win   the window handle
     * @param title the new title string
     */
    public static void jux_window_set_title(MemorySegment win, String title) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment titleSeg = arena.allocateFrom(title);
            MemorySegment result = (MemorySegment) h_window_set_title.invokeExact(
                (SegmentAllocator) arena, win, titleSeg);
            checkResult(result, "jux_window_set_title");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Gets the window title. The returned native string is copied and freed.
     *
     * @param win the window handle
     * @return the window title string
     */
    public static String jux_window_get_title(MemorySegment win) {
        try {
            MemorySegment ptr = (MemorySegment) h_window_get_title.invokeExact(win);
            String title = NativeArena.copyString(ptr);
            if (ptr != null && !ptr.equals(MemorySegment.NULL)) {
                jux_free_string(ptr);
            }
            return title;
        } catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets the inner size of the window in logical pixels.
     *
     * @param win the window handle
     * @param w   the width
     * @param h   the height
     */
    public static void jux_window_set_inner_size(MemorySegment win, double w, double h) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_set_inner_size.invokeExact(
                (SegmentAllocator) arena, win, w, h);
            checkResult(result, "jux_window_set_inner_size");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets the minimum inner size of the window in logical pixels.
     *
     * @param win the window handle
     * @param w   the minimum width
     * @param h   the minimum height
     */
    public static void jux_window_set_min_inner_size(MemorySegment win, double w, double h) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_set_min_inner_size.invokeExact(
                (SegmentAllocator) arena, win, w, h);
            checkResult(result, "jux_window_set_min_inner_size");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets the window position in logical pixels.
     *
     * @param win the window handle
     * @param x   the x position
     * @param y   the y position
     */
    public static void jux_window_set_position(MemorySegment win, double x, double y) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_set_position.invokeExact(
                (SegmentAllocator) arena, win, x, y);
            checkResult(result, "jux_window_set_position");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets whether the window is resizable.
     *
     * @param win       the window handle
     * @param resizable {@code true} if the window should be resizable
     */
    public static void jux_window_set_resizable(MemorySegment win, boolean resizable) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_set_resizable.invokeExact(
                (SegmentAllocator) arena, win, resizable);
            checkResult(result, "jux_window_set_resizable");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets whether the window can be minimized.
     *
     * @param win         the window handle
     * @param minimizable {@code true} if the window should be minimizable
     */
    public static void jux_window_set_minimizable(MemorySegment win, boolean minimizable) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_set_minimizable.invokeExact(
                (SegmentAllocator) arena, win, minimizable);
            checkResult(result, "jux_window_set_minimizable");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets whether the window can be maximized.
     *
     * @param win         the window handle
     * @param maximizable {@code true} if the window should be maximizable
     */
    public static void jux_window_set_maximizable(MemorySegment win, boolean maximizable) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_set_maximizable.invokeExact(
                (SegmentAllocator) arena, win, maximizable);
            checkResult(result, "jux_window_set_maximizable");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets whether the window has OS decorations.
     *
     * @param win         the window handle
     * @param decorations {@code true} to show decorations
     */
    public static void jux_window_set_decorations(MemorySegment win, boolean decorations) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_set_decorations.invokeExact(
                (SegmentAllocator) arena, win, decorations);
            checkResult(result, "jux_window_set_decorations");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets whether the window is always on top.
     *
     * @param win      the window handle
     * @param onTop    {@code true} to keep on top
     */
    public static void jux_window_set_always_on_top(MemorySegment win, boolean onTop) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_set_always_on_top.invokeExact(
                (SegmentAllocator) arena, win, onTop);
            checkResult(result, "jux_window_set_always_on_top");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets the window visibility.
     *
     * @param win     the window handle
     * @param visible {@code true} to show the window
     */
    public static void jux_window_set_visible(MemorySegment win, boolean visible) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_set_visible.invokeExact(
                (SegmentAllocator) arena, win, visible);
            checkResult(result, "jux_window_set_visible");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets window visibility asynchronously (thread-safe).
     *
     * @param win     the window handle
     * @param visible {@code true} to show the window
     */
    public static void jux_window_set_visible_async(MemorySegment win, boolean visible) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_set_visible_async.invokeExact(
                (SegmentAllocator) arena, win, visible);
            checkResult(result, "jux_window_set_visible_async");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets whether the window is fullscreen.
     *
     * @param win        the window handle
     * @param fullscreen {@code true} for fullscreen
     */
    public static void jux_window_set_fullscreen(MemorySegment win, boolean fullscreen) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_set_fullscreen.invokeExact(
                (SegmentAllocator) arena, win, fullscreen);
            checkResult(result, "jux_window_set_fullscreen");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Minimizes the window.
     *
     * @param win the window handle
     */
    public static void jux_window_minimize(MemorySegment win) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_minimize.invokeExact(
                (SegmentAllocator) arena, win);
            checkResult(result, "jux_window_minimize");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Minimizes the window (thread-safe, async).
     *
     * @param win the window handle
     */
    public static void jux_window_minimize_async(MemorySegment win) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_minimize_async.invokeExact(
                (SegmentAllocator) arena, win);
            checkResult(result, "jux_window_minimize_async");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Maximizes the window.
     *
     * @param win the window handle
     */
    public static void jux_window_maximize(MemorySegment win) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_maximize.invokeExact(
                (SegmentAllocator) arena, win);
            checkResult(result, "jux_window_maximize");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Maximizes the window (thread-safe, async).
     *
     * @param win the window handle
     */
    public static void jux_window_maximize_async(MemorySegment win) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_maximize_async.invokeExact(
                (SegmentAllocator) arena, win);
            checkResult(result, "jux_window_maximize_async");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Centers the window on its current monitor.
     *
     * @param win the window handle
     */
    public static void jux_window_center(MemorySegment win) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_center.invokeExact(
                (SegmentAllocator) arena, win);
            checkResult(result, "jux_window_center");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Closes the window (thread-safe, async).
     *
     * @param win the window handle
     */
    public static void jux_window_close_async(MemorySegment win) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_close_async.invokeExact(
                (SegmentAllocator) arena, win);
            checkResult(result, "jux_window_close_async");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Starts a window drag operation for custom titlebar (thread-safe).
     *
     * @param win the window handle
     */
    public static void jux_window_drag_async(MemorySegment win) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_drag_async.invokeExact(
                (SegmentAllocator) arena, win);
            checkResult(result, "jux_window_drag_async");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Returns whether the window is currently maximized (native query).
     *
     * @param win the window handle
     * @return {@code true} if maximized
     */
    public static boolean jux_window_is_maximized(MemorySegment win) {
        try {
            return (boolean) h_window_is_maximized.invokeExact(win);
        } catch (Throwable t) { throw new RuntimeException("jux_window_is_maximized failed", t); }
    }

    /**
     * Installs custom chrome (WndProc subclass) on the given window.
     *
     * <p>The native layer removes the titlebar, keeps resize borders and
     * DWM shadows, and calls the {@code hitTestCallback} on every
     * {@code WM_NCHITTEST} to determine how the hit point should be
     * treated (caption, close button, etc.).</p>
     *
     * @param win             the window handle
     * @param hitTestCallback the upcall stub for the hit-test callback
     * @param ctx             the context pointer passed to the callback
     */
    public static void jux_window_install_custom_chrome(MemorySegment win,
                                                         MemorySegment hitTestCallback,
                                                         MemorySegment ctx) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_install_custom_chrome.invokeExact(
                (SegmentAllocator) arena, win, hitTestCallback, ctx);
            checkResult(result, "jux_window_install_custom_chrome");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Creates the snap layout overlay HWND after WebView2 is ready.
     */
    public static void jux_chrome_create_overlay() {
        try {
            h_chrome_create_overlay.invokeExact();
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Updates the maximize button rect for the snap layout overlay.
     * Coordinates are in DIP (CSS pixels).
     */
    public static void jux_chrome_update_max_btn(int x, int y, int w, int h) {
        try {
            h_chrome_update_max_btn.invokeExact(x, y, w, h);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets the cursor for the snap layout overlay.
     * The cursor ID maps to Win32 cursors:
     * 0=arrow, 1=pointer/hand, 2=crosshair, 3=text, 4=move,
     * 5=not-allowed, 6=wait, 7=progress, 8=help.
     *
     * <p>This is called automatically by the JS hover bridge which
     * reads the CSS {@code cursor} property from the HTML button
     * and maps it to a native cursor ID.</p>
     *
     * @param cursorId the cursor ID (0-8)
     */
    public static void jux_chrome_set_snap_cursor(int cursorId) {
        try {
            h_chrome_set_snap_cursor.invokeExact(cursorId);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Requests focus for the window (brings to foreground).
     *
     * @param win the window handle
     */
    public static void jux_window_request_focus(MemorySegment win) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_request_focus.invokeExact(
                (SegmentAllocator) arena, win);
            checkResult(result, "jux_window_request_focus");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Releases focus from the window.
     *
     * <p>On Windows this sets the foreground window to the desktop. On Linux/X11
     * this lowers the window in the stacking order. On macOS and Wayland this
     * is currently a no-op.</p>
     *
     * @param win the window handle
     */
    public static void jux_window_release_focus(MemorySegment win) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_release_focus.invokeExact(
                (SegmentAllocator) arena, win);
            checkResult(result, "jux_window_release_focus");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets or clears the owner window for a dialog window.
     *
     * <p>On Windows this establishes HWND ownership so the dialog stays
     * in front of its owner in the Z-order. Pass {@link MemorySegment#NULL}
     * for {@code ownerWin} to clear ownership.</p>
     *
     * @param childWin the dialog/child window handle
     * @param ownerWin the owner window handle, or {@link MemorySegment#NULL} to clear
     */
    @SuppressWarnings("restricted")
    public static void jux_window_set_owner(MemorySegment childWin, MemorySegment ownerWin) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_set_owner.invokeExact(
                (SegmentAllocator) arena, childWin, ownerWin);
            checkResult(result, "jux_window_set_owner");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_window_set_owner failed", t); }
    }

    /**
     * Enables or disables a window for user input.
     *
     * <p>When disabled, the window does not receive keyboard or mouse
     * input — this is the standard Win32 mechanism for modal dialog
     * behavior. The window remains visible and painted but is
     * unresponsive to user interaction.</p>
     *
     * @param win     the window handle
     * @param enabled {@code true} to enable input, {@code false} to disable
     */
    @SuppressWarnings("restricted")
    public static void jux_window_set_enabled(MemorySegment win, boolean enabled) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_set_enabled.invokeExact(
                (SegmentAllocator) arena, win, enabled);
            checkResult(result, "jux_window_set_enabled");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_window_set_enabled failed", t); }
    }

    /**
     * Centers the child window on the same monitor as the owner window.
     *
     * <p>If the owner is {@link MemorySegment#NULL}, the child is centered
     * on its own (primary) monitor as a fallback.</p>
     *
     * @param childWin the dialog/child window handle
     * @param ownerWin the owner window handle, or {@link MemorySegment#NULL}
     */
    @SuppressWarnings("restricted")
    public static void jux_window_center_on_owner(MemorySegment childWin, MemorySegment ownerWin) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_window_center_on_owner.invokeExact(
                (SegmentAllocator) arena, childWin, ownerWin);
            checkResult(result, "jux_window_center_on_owner");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_window_center_on_owner failed", t); }
    }

    /**
     * Sets the window icon from raw image bytes (PNG or JPEG).
     *
     * @param win  the window handle
     * @param data the image bytes
     */
    public static void jux_window_set_icon(MemorySegment win, byte[] data) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment dataSeg = arena.allocate(data.length);
            dataSeg.copyFrom(MemorySegment.ofArray(data));
            MemorySegment result = (MemorySegment) h_window_set_icon.invokeExact(
                (SegmentAllocator) arena, win, dataSeg, (long) data.length);
            checkResult(result, "jux_window_set_icon");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    // ── WebView ─────────────────────────────────────────────────

    /**
     * Creates a webview attached to a window.
     *
     * @param win      the window handle
     * @param devtools whether to enable DevTools
     * @return the webview handle segment
     */
    public static MemorySegment jux_webview_create(MemorySegment win, boolean devtools) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outPtr = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment result = (MemorySegment) h_webview_create.invokeExact(
                (SegmentAllocator) arena, win, devtools, outPtr);
            checkResult(result, "jux_webview_create");
            return outPtr.get(ValueLayout.ADDRESS, 0);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_webview_create failed", t); }
    }

    /**
     * Creates a webview with asset protocol support and an optional initial URL.
     *
     * @param win      the window handle
     * @param devtools whether to enable DevTools
     * @param assetDir the directory to serve via the jux:// protocol, or null
     * @param url      the initial URL to load, or null
     * @return the webview handle segment
     */
    public static MemorySegment jux_webview_create_with_assets(
            MemorySegment win, boolean devtools, String assetDir, String url) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outPtr = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment assetSeg = assetDir != null
                ? arena.allocateFrom(assetDir) : MemorySegment.NULL;
            MemorySegment urlSeg = url != null
                ? arena.allocateFrom(url) : MemorySegment.NULL;
            MemorySegment result = (MemorySegment) h_webview_create_with_assets.invokeExact(
                (SegmentAllocator) arena, win, devtools, assetSeg, urlSeg, outPtr);
            checkResult(result, "jux_webview_create_with_assets");
            return outPtr.get(ValueLayout.ADDRESS, 0);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_webview_create_with_assets failed", t); }
    }

    /**
     * Destroys a webview handle.
     *
     * @param ptr the webview handle segment
     */
    public static void jux_webview_destroy(MemorySegment ptr) {
        try {
            h_webview_destroy.invokeExact(ptr);
        } catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Destroys a webview handle (long overload for {@link com.xss.it.jux.core.mem.Destructor}).
     *
     * @param ptr the webview handle address
     */
    public static void jux_webview_destroy(long ptr) {
        jux_webview_destroy(MemorySegment.ofAddress(ptr));
    }

    /**
     * Loads a URL in the webview.
     *
     * @param wv  the webview handle
     * @param url the URL to load
     */
    public static void jux_webview_load_url(MemorySegment wv, String url) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment urlSeg = arena.allocateFrom(url);
            MemorySegment result = (MemorySegment) h_webview_load_url.invokeExact(
                (SegmentAllocator) arena, wv, urlSeg);
            checkResult(result, "jux_webview_load_url");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Loads HTML content in the webview.
     *
     * @param wv   the webview handle
     * @param html the HTML string to load
     */
    public static void jux_webview_load_html(MemorySegment wv, String html) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment htmlSeg = arena.allocateFrom(html);
            MemorySegment result = (MemorySegment) h_webview_load_html.invokeExact(
                (SegmentAllocator) arena, wv, htmlSeg);
            checkResult(result, "jux_webview_load_html");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Evaluates JavaScript in the webview.
     *
     * @param wv the webview handle
     * @param js the JavaScript code to evaluate
     */
    public static void jux_webview_evaluate_script(MemorySegment wv, String js) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment jsSeg = arena.allocateFrom(js);
            MemorySegment result = (MemorySegment) h_webview_eval.invokeExact(
                (SegmentAllocator) arena, wv, jsSeg);
            checkResult(result, "jux_webview_evaluate_script");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Evaluates JavaScript on the main thread (thread-safe, posts to event loop).
     *
     * @param wv the webview handle
     * @param js the JavaScript code to evaluate
     */
    public static void jux_webview_evaluate_script_main_thread(MemorySegment wv, String js) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment jsSeg = arena.allocateFrom(js);
            MemorySegment result = (MemorySegment) h_webview_eval_main_thread.invokeExact(
                (SegmentAllocator) arena, wv, jsSeg);
            checkResult(result, "jux_webview_evaluate_script_main_thread");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Opens the developer tools for the webview.
     *
     * @param wv the webview handle
     */
    public static void jux_webview_open_devtools(MemorySegment wv) {
        try { h_webview_open_devtools.invokeExact(wv); }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Closes the developer tools for the webview.
     *
     * @param wv the webview handle
     */
    public static void jux_webview_close_devtools(MemorySegment wv) {
        try { h_webview_close_devtools.invokeExact(wv); }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Checks if the developer tools are currently open.
     *
     * @param wv the webview handle
     * @return {@code true} if DevTools are open
     */
    public static boolean jux_webview_is_devtools_open(MemorySegment wv) {
        try { return (boolean) h_webview_is_devtools_open.invokeExact(wv); }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets the zoom level of the webview.
     *
     * @param wv   the webview handle
     * @param zoom the zoom factor (1.0 = 100%)
     */
    public static void jux_webview_set_zoom(MemorySegment wv, double zoom) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_webview_set_zoom.invokeExact(
                (SegmentAllocator) arena, wv, zoom);
            checkResult(result, "jux_webview_set_zoom");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets the background color of the webview.
     *
     * @param wv the webview handle
     * @param r  red component (0-255)
     * @param g  green component (0-255)
     * @param b  blue component (0-255)
     * @param a  alpha component (0-255)
     */
    public static void jux_webview_set_background_color(MemorySegment wv, byte r, byte g, byte b, byte a) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_webview_set_bg_color.invokeExact(
                (SegmentAllocator) arena, wv, r, g, b, a);
            checkResult(result, "jux_webview_set_background_color");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Clears all browsing data of the webview.
     *
     * @param wv the webview handle
     */
    public static void jux_webview_clear_all_browsing_data(MemorySegment wv) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_webview_clear_data.invokeExact(
                (SegmentAllocator) arena, wv);
            checkResult(result, "jux_webview_clear_all_browsing_data");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Prints the webview content.
     *
     * @param wv the webview handle
     */
    public static void jux_webview_print(MemorySegment wv) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_webview_print.invokeExact(
                (SegmentAllocator) arena, wv);
            checkResult(result, "jux_webview_print");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Enables or disables the WebView2 status bar (resize overlay) for a webview.
     * On non-Windows platforms this is a no-op.
     *
     * @param wv      the webview memory segment
     * @param enabled true to show the status bar, false to hide it
     */
    public static void jux_webview_set_status_bar_enabled(MemorySegment wv, boolean enabled) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_webview_set_status_bar.invokeExact(
                (SegmentAllocator) arena, wv, enabled);
            checkResult(result, "jux_webview_set_status_bar_enabled");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    // ── IPC ─────────────────────────────────────────────────────

    /**
     * Responds to an IPC request with success JSON.
     *
     * @param token   the response token pointer value
     * @param jsonPtr the JSON string native pointer
     */
    public static void jux_ipc_respond(long token, long jsonPtr) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_ipc_respond.invokeExact(
                (SegmentAllocator) arena, token, MemorySegment.ofAddress(jsonPtr));
            checkResult(result, "jux_ipc_respond");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Responds to an IPC request with an error.
     *
     * @param token  the response token pointer value
     * @param errPtr the error string native pointer
     */
    public static void jux_ipc_respond_error(long token, long errPtr) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_ipc_respond_error.invokeExact(
                (SegmentAllocator) arena, token, MemorySegment.ofAddress(errPtr));
            checkResult(result, "jux_ipc_respond_error");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Drops a response token (frees native memory).
     *
     * @param ptr the response token pointer segment
     */
    public static void jux_response_token_drop(MemorySegment ptr) {
        try {
            h_response_token_drop.invokeExact(ptr);
        } catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Drops a response token (long overload for {@link com.xss.it.jux.core.mem.Destructor}).
     *
     * @param ptr the response token address
     */
    public static void jux_response_token_drop(long ptr) {
        jux_response_token_drop(MemorySegment.ofAddress(ptr));
    }

    /**
     * Clears all pending IPC requests for a specific webview.
     *
     * <p>Called when a dialog is dismissed — the result is already in Java,
     * so sending a response back to the webview is unnecessary. This prevents
     * any in-flight IPC response from touching the webview after it is freed.</p>
     *
     * @param wv the webview handle segment
     */
    @SuppressWarnings("restricted")
    public static void jux_ipc_clear_pending(MemorySegment wv) {
        try {
            h_ipc_clear_pending.invokeExact(wv);
        } catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets the global IPC handler callback.
     *
     * @param handler the handler function pointer (upcall stub)
     */
    public static void jux_ipc_set_handler(MemorySegment handler, MemorySegment ctx) {
        try {
            h_ipc_set_handler.invokeExact(handler, ctx);
        } catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Sets the run-event callback for the event loop.
     *
     * @param callback the callback function pointer
     * @param ctx      the context pointer
     */
    public static void jux_set_run_event_callback(MemorySegment callback, MemorySegment ctx) {
        try {
            h_set_run_event_callback.invokeExact(callback, ctx);
        } catch (Throwable t) { throw new RuntimeException(t); }
    }

    // ── Dialog ───────────────────────────────────────────────────

    /**
     * Opens a native file-open dialog.
     *
     * @param owner       owner window handle (may be {@code null} for no owner)
     * @param title       dialog title (may be {@code null})
     * @param defaultPath initial directory or file path (may be {@code null})
     * @param filters     filter string in format {@code "Images|png,jpg;All|*"} (may be {@code null})
     * @return the selected file path, or {@code null} if the user cancelled
     */
    public static String jux_dialog_open_file(MemorySegment owner, String title, String defaultPath, String filters) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment ownerSeg = owner != null ? owner : MemorySegment.NULL;
            MemorySegment titleSeg = title != null ? arena.allocateFrom(title) : MemorySegment.NULL;
            MemorySegment pathSeg = defaultPath != null ? arena.allocateFrom(defaultPath) : MemorySegment.NULL;
            MemorySegment filtersSeg = filters != null ? arena.allocateFrom(filters) : MemorySegment.NULL;
            MemorySegment result = (MemorySegment) h_dialog_open_file.invokeExact(ownerSeg, titleSeg, pathSeg, filtersSeg);
            if (result.equals(MemorySegment.NULL)) return null;
            String path = NativeArena.copyString(result);
            jux_free_string(result);
            return path;
        } catch (Throwable t) { throw new RuntimeException("jux_dialog_open_file failed", t); }
    }

    /**
     * Opens a native file-save dialog.
     *
     * @param owner       owner window handle (may be {@code null} for no owner)
     * @param title       dialog title (may be {@code null})
     * @param defaultPath initial directory or file path (may be {@code null})
     * @param filters     filter string in format {@code "Images|png,jpg;All|*"} (may be {@code null})
     * @return the selected file path, or {@code null} if the user cancelled
     */
    public static String jux_dialog_save_file(MemorySegment owner, String title, String defaultPath, String filters) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment ownerSeg = owner != null ? owner : MemorySegment.NULL;
            MemorySegment titleSeg = title != null ? arena.allocateFrom(title) : MemorySegment.NULL;
            MemorySegment pathSeg = defaultPath != null ? arena.allocateFrom(defaultPath) : MemorySegment.NULL;
            MemorySegment filtersSeg = filters != null ? arena.allocateFrom(filters) : MemorySegment.NULL;
            MemorySegment result = (MemorySegment) h_dialog_save_file.invokeExact(ownerSeg, titleSeg, pathSeg, filtersSeg);
            if (result.equals(MemorySegment.NULL)) return null;
            String path = NativeArena.copyString(result);
            jux_free_string(result);
            return path;
        } catch (Throwable t) { throw new RuntimeException("jux_dialog_save_file failed", t); }
    }

    /**
     * Shows a native message dialog.
     *
     * @param owner      owner window handle (may be {@code null} for no owner)
     * @param title      dialog title (may be {@code null})
     * @param body       dialog body text (may be {@code null})
     * @param dialogType 0=info, 1=warning, 2=error, 3=confirm
     * @return 0 for ok/yes, 2 for no
     */
    public static int jux_dialog_message(MemorySegment owner, String title, String body, int dialogType) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment ownerSeg = owner != null ? owner : MemorySegment.NULL;
            MemorySegment titleSeg = title != null ? arena.allocateFrom(title) : MemorySegment.NULL;
            MemorySegment bodySeg = body != null ? arena.allocateFrom(body) : MemorySegment.NULL;
            return (int) h_dialog_message.invokeExact(ownerSeg, titleSeg, bodySeg, dialogType);
        } catch (Throwable t) { throw new RuntimeException("jux_dialog_message failed", t); }
    }

    // ── Context Menu ────────────────────────────────────────────

    /**
     * Builds a context menu from an array of item definitions.
     *
     * @param app   the app handle
     * @param items pointer to contiguous array of JuxMenuItemDef structs
     * @param count number of items in the array
     * @return the opaque menu handle
     */
    public static MemorySegment jux_context_menu_build(MemorySegment app, MemorySegment items, long count) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outPtr = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment result = (MemorySegment) h_context_menu_build.invokeExact(
                (SegmentAllocator) arena, app, items, count, outPtr);
            checkResult(result, "jux_context_menu_build");
            return outPtr.get(ValueLayout.ADDRESS, 0);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_context_menu_build failed", t); }
    }

    /**
     * Shows a context menu at the cursor position on the given window.
     *
     * @param win  the window handle
     * @param menu the menu handle
     * @param x    x coordinate (currently unused by native — OS places at cursor)
     * @param y    y coordinate (currently unused by native — OS places at cursor)
     */
    public static void jux_context_menu_popup(MemorySegment win, MemorySegment menu, int x, int y) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_context_menu_popup.invokeExact(
                (SegmentAllocator) arena, win, menu, x, y);
            checkResult(result, "jux_context_menu_popup");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_context_menu_popup failed", t); }
    }

    /**
     * Destroys a menu handle.
     *
     * @param ptr the menu handle segment
     */
    public static void jux_menu_destroy(MemorySegment ptr) {
        try {
            h_menu_destroy.invokeExact(ptr);
        } catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Destroys a menu handle (long overload for {@link com.xss.it.jux.core.mem.Destructor}).
     *
     * @param ptr the menu handle address
     */
    public static void jux_menu_destroy(long ptr) {
        jux_menu_destroy(MemorySegment.ofAddress(ptr));
    }

    /**
     * Sets the global menu event handler callback.
     *
     * @param win     the window handle (reserved)
     * @param handler the callback function pointer
     * @param ctx     the context pointer
     */
    public static void jux_menu_set_event_handler(MemorySegment win, MemorySegment handler, MemorySegment ctx) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_menu_set_event_handler.invokeExact(
                (SegmentAllocator) arena, win, handler, ctx);
            checkResult(result, "jux_menu_set_event_handler");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_menu_set_event_handler failed", t); }
    }

    /**
     * Enables or disables a menu item by its string ID.
     *
     * @param menu    the menu handle
     * @param id      the item ID
     * @param enabled true to enable, false to disable
     */
    public static void jux_menu_item_set_enabled(MemorySegment menu, String id, boolean enabled) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment idSeg = arena.allocateFrom(id);
            MemorySegment result = (MemorySegment) h_menu_item_set_enabled.invokeExact(
                (SegmentAllocator) arena, menu, idSeg, enabled);
            checkResult(result, "jux_menu_item_set_enabled");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_menu_item_set_enabled failed", t); }
    }

    /**
     * Sets the checked state of a menu item by its string ID.
     *
     * @param menu    the menu handle
     * @param id      the item ID
     * @param checked true to check, false to uncheck
     */
    public static void jux_menu_item_set_checked(MemorySegment menu, String id, boolean checked) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment idSeg = arena.allocateFrom(id);
            MemorySegment result = (MemorySegment) h_menu_item_set_checked.invokeExact(
                (SegmentAllocator) arena, menu, idSeg, checked);
            checkResult(result, "jux_menu_item_set_checked");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_menu_item_set_checked failed", t); }
    }

    /**
     * Sets the label text of a menu item by its string ID.
     *
     * @param menu  the menu handle
     * @param id    the item ID
     * @param label the new label text
     */
    public static void jux_menu_item_set_label(MemorySegment menu, String id, String label) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment idSeg = arena.allocateFrom(id);
            MemorySegment labelSeg = arena.allocateFrom(label);
            MemorySegment result = (MemorySegment) h_menu_item_set_label.invokeExact(
                (SegmentAllocator) arena, menu, idSeg, labelSeg);
            checkResult(result, "jux_menu_item_set_label");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_menu_item_set_label failed", t); }
    }

    // ── Tray ────────────────────────────────────────────────────

    /**
     * Creates a system tray icon from raw PNG bytes.
     *
     * @param app      the app handle
     * @param iconData pointer to PNG image bytes
     * @param iconLen  length of PNG data in bytes
     * @param tooltip  tooltip text (may be {@code null})
     * @return the opaque tray handle
     */
    public static MemorySegment jux_tray_create(MemorySegment app, MemorySegment iconData, long iconLen, String tooltip) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment tooltipSeg = tooltip != null ? arena.allocateFrom(tooltip) : MemorySegment.NULL;
            MemorySegment outPtr = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment result = (MemorySegment) h_tray_create.invokeExact(
                (SegmentAllocator) arena, app, iconData, iconLen, tooltipSeg, outPtr);
            checkResult(result, "jux_tray_create");
            return outPtr.get(ValueLayout.ADDRESS, 0);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_tray_create failed", t); }
    }

    /**
     * Destroys a tray icon handle.
     *
     * @param ptr the tray handle segment
     */
    public static void jux_tray_destroy(MemorySegment ptr) {
        try {
            h_tray_destroy.invokeExact(ptr);
        } catch (Throwable t) { throw new RuntimeException(t); }
    }

    /**
     * Destroys a tray icon handle (long overload for {@link com.xss.it.jux.core.mem.Destructor}).
     *
     * @param ptr the tray handle address
     */
    public static void jux_tray_destroy(long ptr) {
        jux_tray_destroy(MemorySegment.ofAddress(ptr));
    }

    /**
     * Updates the tooltip text of a tray icon.
     *
     * @param tray    the tray handle
     * @param tooltip the new tooltip text
     */
    public static void jux_tray_set_tooltip(MemorySegment tray, String tooltip) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment tooltipSeg = tooltip != null ? arena.allocateFrom(tooltip) : MemorySegment.NULL;
            MemorySegment result = (MemorySegment) h_tray_set_tooltip.invokeExact(
                (SegmentAllocator) arena, tray, tooltipSeg);
            checkResult(result, "jux_tray_set_tooltip");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_tray_set_tooltip failed", t); }
    }

    /**
     * Updates the tray icon from raw PNG bytes.
     *
     * @param tray     the tray handle
     * @param iconData pointer to PNG image bytes
     * @param iconLen  length of PNG data in bytes
     */
    public static void jux_tray_set_icon(MemorySegment tray, MemorySegment iconData, long iconLen) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_tray_set_icon.invokeExact(
                (SegmentAllocator) arena, tray, iconData, iconLen);
            checkResult(result, "jux_tray_set_icon");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_tray_set_icon failed", t); }
    }

    /**
     * Attaches a context menu to the tray icon.
     *
     * @param tray the tray handle
     * @param menu the menu handle (must remain valid while attached)
     */
    public static void jux_tray_set_menu(MemorySegment tray, MemorySegment menu) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_tray_set_menu.invokeExact(
                (SegmentAllocator) arena, tray, menu);
            checkResult(result, "jux_tray_set_menu");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_tray_set_menu failed", t); }
    }

    /**
     * Sets the global click handler for tray icon interactions.
     *
     * @param handler the callback function pointer
     * @param ctx     the context pointer
     */
    public static void jux_tray_set_click_handler(MemorySegment handler, MemorySegment ctx) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_tray_set_click_handler.invokeExact(
                (SegmentAllocator) arena, handler, ctx);
            checkResult(result, "jux_tray_set_click_handler");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_tray_set_click_handler failed", t); }
    }

    // ── Notification ───────────────────────────────────────────

    /**
     * Shows an OS notification.
     *
     * @param appName     the application name shown in the notification header
     * @param title       the notification title
     * @param body        the notification body text
     * @param notifType   the notification type (0 = info, 1 = warning, 2 = error)
     * @param soundName   the sound name, or {@code null} for silent
     * @param iconData    icon image data segment for notification body, or {@code MemorySegment.NULL}
     * @param iconLen     length of the icon data in bytes
     * @param appIconData ICO image data for the app identity icon, or {@code MemorySegment.NULL}
     * @param appIconLen  length of the app icon data in bytes
     */
    public static void jux_notification_show(String appName, String title, String body, int notifType,
                                             String soundName, MemorySegment iconData, long iconLen,
                                             MemorySegment appIconData, long appIconLen) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment appNameSeg = arena.allocateFrom(appName);
            MemorySegment titleSeg = arena.allocateFrom(title);
            MemorySegment bodySeg = arena.allocateFrom(body);
            MemorySegment soundSeg = soundName != null ? arena.allocateFrom(soundName) : MemorySegment.NULL;
            MemorySegment result = (MemorySegment) h_notification_show.invokeExact(
                (SegmentAllocator) arena, appNameSeg, titleSeg, bodySeg, notifType, soundSeg,
                iconData, iconLen, appIconData, appIconLen);
            checkResult(result, "jux_notification_show");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_notification_show failed", t); }
    }

    // ── Plugin ──────────────────────────────────────────────────

    /**
     * Registers a named plugin with the application.
     *
     * @param app  the app handle
     * @param name the plugin name
     */
    public static void jux_plugin_register(MemorySegment app, String name) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment nameSeg = arena.allocateFrom(name);
            MemorySegment result = (MemorySegment) h_plugin_register.invokeExact(
                (SegmentAllocator) arena, app, nameSeg);
            checkResult(result, "jux_plugin_register");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_plugin_register failed", t); }
    }

    /**
     * Unregisters a named plugin from the application.
     *
     * @param app  the app handle
     * @param name the plugin name
     */
    public static void jux_plugin_unregister(MemorySegment app, String name) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment nameSeg = arena.allocateFrom(name);
            MemorySegment result = (MemorySegment) h_plugin_unregister.invokeExact(
                (SegmentAllocator) arena, app, nameSeg);
            checkResult(result, "jux_plugin_unregister");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_plugin_unregister failed", t); }
    }

    /**
     * Checks whether a named plugin is currently registered.
     *
     * @param app  the app handle
     * @param name the plugin name
     * @return {@code true} if registered
     */
    public static boolean jux_plugin_is_registered(MemorySegment app, String name) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment nameSeg = arena.allocateFrom(name);
            return (boolean) h_plugin_is_registered.invokeExact(app, nameSeg);
        } catch (Throwable t) { throw new RuntimeException("jux_plugin_is_registered failed", t); }
    }

    // ── Asset ───────────────────────────────────────────────────

    /**
     * Registers the global asset resolver callback.
     *
     * @param app      the app handle
     * @param resolver the resolver function pointer (upcall stub)
     * @param ctx      the context pointer
     */
    public static void jux_asset_set_resolver(MemorySegment app, MemorySegment resolver, MemorySegment ctx) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_asset_set_resolver.invokeExact(
                (SegmentAllocator) arena, app, resolver, ctx);
            checkResult(result, "jux_asset_set_resolver");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("jux_asset_set_resolver failed", t); }
    }

    // ── String ──────────────────────────────────────────────────

    /**
     * Frees a native string allocated by the JUX library.
     *
     * @param ptr the string pointer to free
     */
    public static void jux_free_string(MemorySegment ptr) {
        try {
            h_free_string.invokeExact(ptr);
        } catch (Throwable t) { throw new RuntimeException(t); }
    }
}
