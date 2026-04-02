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
import xss.it.jux.dom.event.KeyEvent;

/**
 * Demonstrates all three {@link KeyEvent} types and their properties.
 *
 * <p>Includes a text input for capturing keyboard events, a prominent
 * key visualizer showing the last pressed key, property readouts for
 * key/code/keyCode/repeat and modifiers, and a hotkey detection demo
 * that recognizes common shortcuts.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/key-events.html")
public class KeyEventsPage extends JuxComponent {

    /** Maximum log entries before trimming. */
    private static final int MAX_LOG_ENTRIES = 80;

    /** Running counter for log entries. */
    private int logCount = 0;

    @Override
    protected void onMount(Element root, Document document) {
        Element keyInput = document.byId("ke-input");
        Element logArea  = document.byId("ke-log");

        // -- KEYDOWN: the primary keyboard event --
        keyInput.addEventHandler(KeyEvent.KEYDOWN, e -> {
            updateDataPanel(document, "KEYDOWN", e);
            updateKeyVisualizer(document, e);
            detectHotkey(document, e);
            appendLog(logArea, "KEYDOWN", e);
        });

        // -- KEYUP: fired when the key is released --
        keyInput.addEventHandler(KeyEvent.KEYUP, e -> {
            updateDataPanel(document, "KEYUP", e);
            appendLog(logArea, "KEYUP", e);
        });

        // -- KEYPRESS: legacy event, fires for printable characters --
        keyInput.addEventHandler(KeyEvent.KEYPRESS, e -> {
            updateDataPanel(document, "KEYPRESS", e);
            appendLog(logArea, "KEYPRESS", e);
        });

        // -- Clear log --
        document.byId("ke-clear-log").addEventHandler(
                xss.it.jux.dom.event.MouseEvent.CLICK, e -> {
                    logArea.setInnerHtml("");
                    logCount = 0;
                }
        );

        // -- Focus the input on page load so user can start typing --
        keyInput.focus();
    }

    /**
     * Updates the real-time data panel with key event properties.
     */
    private void updateDataPanel(Document document, String typeName, KeyEvent e) {
        document.byId("ke-type").setInnerText(typeName);
        document.byId("ke-key").setInnerText(e.getKey());
        document.byId("ke-code").setInnerText(e.getCode());
        document.byId("ke-keyCode").setInnerText(String.valueOf(e.getKeyCode()));
        document.byId("ke-repeat").setInnerText(String.valueOf(e.isRepeat()));

        // Repeat indicator styling
        Element repeatEl = document.byId("ke-repeat");
        if (e.isRepeat()) {
            repeatEl.addClass("text-amber-400").removeClass("text-gray-400");
        } else {
            repeatEl.removeClass("text-amber-400").addClass("text-gray-400");
        }

        // Modifier key indicators
        setModifier(document, "ke-ctrl", e.isCtrlKey());
        setModifier(document, "ke-shift", e.isShiftKey());
        setModifier(document, "ke-alt", e.isAltKey());
        setModifier(document, "ke-meta", e.isMetaKey());
    }

    /**
     * Updates the large key visualizer with the last pressed key.
     */
    private void updateKeyVisualizer(Document document, KeyEvent e) {
        String display = e.getKey();
        // Use friendlier names for special keys
        if (display.length() > 1) {
            display = switch (display) {
                case "Control" -> "Ctrl";
                case "Escape" -> "Esc";
                case " " -> "Space";
                case "ArrowUp" -> "Up";
                case "ArrowDown" -> "Down";
                case "ArrowLeft" -> "Left";
                case "ArrowRight" -> "Right";
                default -> display;
            };
        } else {
            display = display.toUpperCase();
        }
        document.byId("ke-viz-key").setInnerText(display);
        document.byId("ke-viz-code").setInnerText(e.getCode());

        // Flash animation: remove and re-add class
        document.executeScript(
                "let v=document.getElementById('ke-viz-key');"
                        + "v.classList.remove('animate-pulse');"
                        + "void v.offsetWidth;"
                        + "v.classList.add('animate-pulse');"
        );
    }

    /**
     * Detects common hotkey combinations and displays them.
     */
    private void detectHotkey(Document document, KeyEvent e) {
        String hotkey = null;

        if (e.isCtrlKey() && "s".equalsIgnoreCase(e.getKey())) {
            hotkey = "Ctrl+S (Save)";
        } else if (e.isCtrlKey() && "c".equalsIgnoreCase(e.getKey())) {
            hotkey = "Ctrl+C (Copy)";
        } else if (e.isCtrlKey() && "v".equalsIgnoreCase(e.getKey())) {
            hotkey = "Ctrl+V (Paste)";
        } else if (e.isCtrlKey() && "z".equalsIgnoreCase(e.getKey())) {
            hotkey = "Ctrl+Z (Undo)";
        } else if (e.isCtrlKey() && e.isShiftKey() && "z".equalsIgnoreCase(e.getKey())) {
            hotkey = "Ctrl+Shift+Z (Redo)";
        } else if (e.isCtrlKey() && "a".equalsIgnoreCase(e.getKey())) {
            hotkey = "Ctrl+A (Select All)";
        } else if (e.isAltKey() && "F4".equals(e.getKey())) {
            hotkey = "Alt+F4 (Close)";
        } else if ("Escape".equals(e.getKey())) {
            hotkey = "Escape";
        } else if ("Enter".equals(e.getKey())) {
            hotkey = "Enter";
        } else if ("Tab".equals(e.getKey())) {
            hotkey = "Tab";
        }

        Element hotkeyEl = document.byId("ke-hotkey");
        if (hotkey != null) {
            hotkeyEl.setInnerText(hotkey + " detected!");
            hotkeyEl.addClass("text-emerald-400").removeClass("text-gray-600");
            // Clear after 2 seconds via JS setTimeout
            document.executeScript(
                    "clearTimeout(window.__keHotkeyTimer);"
                            + "window.__keHotkeyTimer=setTimeout(()=>{"
                            + "let el=document.getElementById('ke-hotkey');"
                            + "el.textContent='Press a shortcut...';"
                            + "el.classList.remove('text-emerald-400');"
                            + "el.classList.add('text-gray-600');"
                            + "},2000);"
            );
        }
    }

    /**
     * Appends a log entry for a key event.
     */
    private void appendLog(Element logArea, String typeName, KeyEvent e) {
        logCount++;
        String color = switch (typeName) {
            case "KEYDOWN" -> "text-violet-400";
            case "KEYUP" -> "text-cyan-400";
            case "KEYPRESS" -> "text-amber-400";
            default -> "text-gray-400";
        };
        document().ifPresent(doc -> {
            logArea.appendHtml(
                    doc.create("div").className("flex items-center gap-2 text-xs py-0.5").children(
                            doc.create("span").className("text-gray-600 w-8 text-right").text(String.valueOf(logCount)),
                            doc.create("span").className("font-mono font-semibold " + color + " w-20").text(typeName),
                            doc.create("span").className("text-white font-mono").text(e.getKey()),
                            doc.create("span").className("text-gray-500").text("(" + e.getCode() + ")"),
                            doc.create("span").className("text-gray-600").text("code=" + e.getKeyCode()),
                            e.isRepeat()
                                    ? doc.create("span").className("text-amber-400").text("[repeat]")
                                    : doc.create("span")
                    )
            );

            // Trim old entries
            if (logCount > MAX_LOG_ENTRIES) {
                doc.executeScript(
                        "let log=document.getElementById('ke-log');"
                                + "while(log.children.length>" + MAX_LOG_ENTRIES + ")log.removeChild(log.firstChild);"
                );
            }
            // Auto-scroll
            doc.executeScript("document.getElementById('ke-log').scrollTop=9999999;");
        });
    }

    /**
     * Toggles a modifier badge between active and inactive state.
     */
    private void setModifier(Document document, String id, boolean active) {
        Element el = document.byId(id);
        if (active) {
            el.addClass("bg-violet-500/30").addClass("text-violet-300")
                    .removeClass("bg-gray-800").removeClass("text-gray-600");
        } else {
            el.removeClass("bg-violet-500/30").removeClass("text-violet-300")
                    .addClass("bg-gray-800").addClass("text-gray-600");
        }
    }
}
