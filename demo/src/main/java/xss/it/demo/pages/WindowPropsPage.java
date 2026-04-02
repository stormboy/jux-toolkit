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

package xss.it.demo.pages;

import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.InputEvent;
import xss.it.jux.dom.event.MouseEvent;

/**
 * Demonstrates all Window observable properties from jux-ui.
 *
 * <p>Shows live window state via IPC calls to the showcase backend:
 * title, width, height, x, y, opacity, focused, windowState.
 * Interactive controls allow changing title, opacity, and size
 * through registered IPC commands.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/window-props.html")
public class WindowPropsPage extends JuxComponent {

    /** Counter for log entries. */
    private int logCounter = 0;

    @Override
    protected void onMount(Element root, Document document) {
        Element logArea = document.byId("wp-log");

        // ── Refresh window properties on demand ──────────────────────────
        document.byId("wp-refresh-btn").addEventHandler(MouseEvent.CLICK, e -> {
            refreshProperties(document);
            appendLog(logArea, "Refreshed window properties via IPC");
        });

        // Initial population of the property table
        refreshProperties(document);

        // ── Title control ────────────────────────────────────────────────
        document.byId("wp-set-title-btn").addEventHandler(MouseEvent.CLICK, e -> {
            String title = document.byId("wp-title-input").evaluate("el.value");
            if (title == null || title.isBlank()) title = "Jux Toolkit Showcase";
            final String newTitle = title;
            document.executeScript(
                    "__jux.invoke('showcase-set-title', { title: '" + escapeJs(newTitle) + "' })"
                            + ".then(() => { document.getElementById('wp-val-title').textContent = '" + escapeJs(newTitle) + "'; });"
            );
            appendLog(logArea, "Set title to: " + newTitle);
        });

        // ── Size controls ────────────────────────────────────────────────
        document.byId("wp-set-size-btn").addEventHandler(MouseEvent.CLICK, e -> {
            String wStr = document.byId("wp-width-input").evaluate("el.value");
            String hStr = document.byId("wp-height-input").evaluate("el.value");
            double w = parseDoubleSafe(wStr, 1280);
            double h = parseDoubleSafe(hStr, 820);
            document.executeScript(
                    "__jux.invoke('showcase-set-size', { width: " + w + ", height: " + h + " });"
            );
            appendLog(logArea, "Set size to: " + (int) w + " x " + (int) h);
        });

        // ── Auto-refresh via JS interval ─────────────────────────────────
        // Set up a JS interval that calls back to Java to refresh the table
        document.byId("wp-auto-refresh").addEventHandler(MouseEvent.CLICK, e -> {
            document.executeScript(
                    "if (window.__wpInterval) { clearInterval(window.__wpInterval); window.__wpInterval = null; "
                            + "document.getElementById('wp-auto-refresh').textContent = 'Start Auto-Refresh'; } "
                            + "else { window.__wpInterval = setInterval(() => {"
                            + "__jux.invoke('showcase-get-window-props', {}).then(r => {"
                            + "var d = (typeof r === 'string') ? JSON.parse(r) : r;"
                            + "document.getElementById('wp-val-title').textContent = d.title || '-';"
                            + "document.getElementById('wp-val-width').textContent = Math.round(d.width);"
                            + "document.getElementById('wp-val-height').textContent = Math.round(d.height);"
                            + "document.getElementById('wp-val-x').textContent = Math.round(d.x);"
                            + "document.getElementById('wp-val-y').textContent = Math.round(d.y);"
                            + "document.getElementById('wp-val-opacity').textContent = d.opacity;"
                            + "document.getElementById('wp-val-focused').textContent = d.focused;"
                            + "document.getElementById('wp-val-state').textContent = d.windowState;"
                            + "});"
                            + "}, 500); document.getElementById('wp-auto-refresh').textContent = 'Stop Auto-Refresh'; }"
            );
            appendLog(logArea, "Toggled auto-refresh");
        });

        // ── Clear log ────────────────────────────────────────────────────
        document.byId("wp-log-clear").addEventHandler(MouseEvent.CLICK, e -> {
            logArea.setInnerHtml("");
            logCounter = 0;
        });
    }

    /**
     * Fetches window properties via IPC and populates the display table.
     *
     * @param document the document for script execution
     */
    private void refreshProperties(Document document) {
        document.executeScript(
                "__jux.invoke('showcase-get-window-props', {}).then(r => {"
                        + "var d = (typeof r === 'string') ? JSON.parse(r) : r;"
                        + "document.getElementById('wp-val-title').textContent = d.title || '-';"
                        + "document.getElementById('wp-val-width').textContent = Math.round(d.width);"
                        + "document.getElementById('wp-val-height').textContent = Math.round(d.height);"
                        + "document.getElementById('wp-val-x').textContent = Math.round(d.x);"
                        + "document.getElementById('wp-val-y').textContent = Math.round(d.y);"
                        + "document.getElementById('wp-val-opacity').textContent = d.opacity;"
                        + "document.getElementById('wp-val-focused').textContent = d.focused;"
                        + "document.getElementById('wp-val-state').textContent = d.windowState;"
                        + "});"
        );
    }

    /**
     * Safely parses a double, returning a fallback on failure.
     *
     * @param value    the string to parse
     * @param fallback the fallback value
     * @return the parsed double or fallback
     */
    private double parseDoubleSafe(String value, double fallback) {
        try {
            return (value != null && !value.isBlank()) ? Double.parseDouble(value) : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /**
     * Appends a timestamped entry to the log area.
     *
     * @param logArea the log element
     * @param message the message to log
     */
    private void appendLog(Element logArea, String message) {
        document().ifPresent(doc -> {
            logCounter++;
            logArea.appendHtml(
                    doc.create("div").className("log-entry").children(
                            doc.create("span").className("log-time").text("[" + logCounter + "]"),
                            doc.create("span").text(" " + message)
                    )
            );
        });
    }

    /**
     * Escapes a string for safe insertion into a JS string literal.
     *
     * @param text the raw text
     * @return JS-escaped text
     */
    private String escapeJs(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\"", "\\\"")
                .replace("\n", "\\n");
    }
}
