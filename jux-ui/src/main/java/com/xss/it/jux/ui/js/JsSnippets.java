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

package com.xss.it.jux.ui.js;

/**
 * Pre-built JavaScript snippets used by Window for webview-level behaviors.
 *
 * <p>These are constant JS expressions injected into the webview to enable
 * or disable browser behaviors such as context menus and accelerator keys.
 * Centralizing them here keeps the public Window class free of raw JS strings.</p>
 *
 * <p>This class is internal to the {@code jux-ui} module and must not be
 * exposed in the public API.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
public final class JsSnippets {

    /** Private constructor to prevent instantiation. */
    private JsSnippets() {}

    // ── Context Menu ──────────────────────────────────────────────

    /**
     * Removes the context menu blocker, restoring the browser's default
     * right-click context menu.
     */
    public static final String CONTEXT_MENU_ENABLE =
            "if(window.__juxCtxBlocker){"
                    + "document.removeEventListener('contextmenu',window.__juxCtxBlocker,true);"
                    + "window.__juxCtxBlocker=null;"
                    + "}";

    /**
     * Installs a context menu blocker that suppresses the browser's default
     * right-click context menu via {@code preventDefault()}.
     */
    public static final String CONTEXT_MENU_DISABLE =
            "if(!window.__juxCtxBlocker){"
                    + "window.__juxCtxBlocker=function(e){e.preventDefault();};"
                    + "document.addEventListener('contextmenu',window.__juxCtxBlocker,true);"
                    + "}";

    // ── Browser Accelerator Keys ──────────────────────────────────

    /**
     * Removes the accelerator key blocker, restoring browser keyboard
     * shortcuts (F5, Ctrl+R, Ctrl+L, etc.).
     */
    public static final String ACCELERATOR_KEYS_ENABLE =
            "if(window.__juxAccelBlocker){"
                    + "document.removeEventListener('keydown',window.__juxAccelBlocker,true);"
                    + "window.__juxAccelBlocker=null;"
                    + "}";

    /**
     * Installs an accelerator key blocker that prevents browser keyboard
     * shortcuts (F5 reload, Ctrl+R, Ctrl+L) while leaving application-defined
     * key handlers unaffected.
     */
    public static final String ACCELERATOR_KEYS_DISABLE =
            "if(!window.__juxAccelBlocker){"
                    + "window.__juxAccelBlocker=function(e){"
                    + "if(e.key==='F5'||(e.ctrlKey&&(e.key==='r'||e.key==='R'||e.key==='l'||e.key==='L'))){e.preventDefault();}"
                    + "};document.addEventListener('keydown',window.__juxAccelBlocker,true);"
                    + "}";

    // ── Emit (Java → JS events) ───────────────────────────────────

    /**
     * Builds a JavaScript IIFE that emits a named event to the webview.
     *
     * <p>Attempts to parse the payload as JSON so listeners receive an object.
     * Falls back to passing the raw escaped string if {@code JSON.parse} fails.</p>
     *
     * @param escapedEvent   the event name, already escaped via {@link JsLiteral#escape(String)}
     * @param escapedPayload the payload string, already escaped via {@link JsLiteral#escape(String)}
     * @return the complete JS IIFE expression
     */
    public static String emitEvent(String escapedEvent, String escapedPayload) {
        return JsLiteral.iife(
                "try{var d=JSON.parse('" + escapedPayload + "');"
                        + "window.__jux.emit('" + escapedEvent + "',d)}catch(e){"
                        + "window.__jux.emit('" + escapedEvent + "','" + escapedPayload + "')}");
    }
}
