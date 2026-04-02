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

package xss.it.jux.ui.gui.misc;

/**
 * Internal IPC signal names used for communication between Java, the native
 * layer, and JavaScript running in the webview.
 *
 * <p>All constants use the {@code __jux_} prefix to avoid collisions with
 * user-defined IPC commands. These signals are reserved by the framework
 * and should not be registered by application code.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
public final class Signals {

    private Signals() {}

    // ── Window Control Signals ──────────────────────────────────────────────
    // Invoked from the JS side (e.g. custom titlebar buttons) to control
    // the native window. Each requires a corresponding command handler
    // registered on the Window.

    /** Close the window. */
    public static final String CLOSE = "__jux_close";

    /** Minimize the window. */
    public static final String MINIMIZE = "__jux_minimize";

    /** Maximize / restore the window. */
    public static final String MAXIMIZE = "__jux_maximize";

    /** Toggle fullscreen mode. Expects {@code {"enabled": boolean}} payload. */
    public static final String FULLSCREEN = "__jux_fullscreen";

    // ── Lifecycle Signals ───────────────────────────────────────────────────

    /**
     * Fired by the native webview once the page has finished loading.
     * The framework uses this to know when to show the window (avoids
     * white flash on startup).
     */
    public static final String READY = "__jux_ready";

    // ── IPC Infrastructure ──────────────────────────────────────────────────

    /**
     * JS-side function name used to resolve/reject IPC promises.
     * Called as {@code __jux_resolve(id, ok, data)} from the native layer
     * after a command handler produces a response.
     */
    public static final String RESOLVE = "__jux_resolve";

    // ── DOM Signals ─────────────────────────────────────────────────────────
    // Used internally by jux-dom for DOM reads, event registration,
    // and element reference tracking.

    /**
     * IPC command used to deliver DOM read results back from JS to Java.
     * The JS wrapper calls {@code __jux.invoke('__jux_dom_read_result', ...)}
     * with the read ID and result string.
     */
    public static final String DOM_READ_RESULT = "__jux_dom_read_result";

    /**
     * DOM event dispatch signal. Used to forward browser DOM events
     * (click, keydown, etc.) from JS to the Java event system.
     */
    public static final String DOM_EVENT = "__jux_dom_event";

    /**
     * JS-side function to register a DOM event listener on an element.
     * Called as {@code __jux_dom_on(listenerId, selector, eventType [, capture])}.
     */
    public static final String DOM_ON = "__jux_dom_on";

    /**
     * JS-side function to deregister a DOM event listener.
     * Called as {@code __jux_dom_off(listenerId)}.
     */
    public static final String DOM_OFF = "__jux_dom_off";

    /**
     * JS window property ({@code window.__jux_elements}) used to store
     * direct references to DOM elements by their jux-assigned ID,
     * enabling efficient lookups without repeated querySelector calls.
     */
    public static final String DOM_ELEMENTS = "__jux_elements";

    // ── UI Interaction Signals ──────────────────────────────────────────────

    /**
     * Context menu request from JS. Sent when the user right-clicks
     * an element that has a registered context menu.
     */
    public static final String CONTEXT_MENU = "__jux_context_menu";

    /**
     * Hit test region update from JS. Sent when the custom titlebar
     * hit-test regions change (e.g. after a resize), allowing the native
     * layer to correctly handle drag, minimize, maximize, and close zones.
     */
    public static final String HITTEST_UPDATE = "__jux_hittest_update";

    // ── I18n Signals ────────────────────────────────────────────────────────

    /**
     * IPC command sent from JS to Java to request a locale change.
     * Payload: {@code {"locale": "es"}} where locale is a language tag.
     */
    public static final String I18N_SET_LOCALE = "__jux_i18n_set_locale";

    /**
     * Message channel used by Java to push updated translations to JS.
     * Payload: {@code {"locale": "es", "entries": {"key": "value", ...}}}.
     */
    public static final String I18N_UPDATE = "__jux_i18n_update";

    // ── Network Interception Signals ────────────────────────────────────

    /**
     * IPC command sent from JS to Java for each intercepted fetch/XHR request.
     * Payload: {@code {"url": "...", "method": "GET", "resourceType": "fetch"}}.
     * Response: {@code {"action": "proceed"}} or {@code {"action": "block"}}.
     */
    public static final String NET_INTERCEPT = "__jux_net_intercept";
}
