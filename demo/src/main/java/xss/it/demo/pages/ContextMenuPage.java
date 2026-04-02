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
import xss.it.jux.dom.event.MouseEvent;
import xss.it.jux.ui.menu.ContextMenu;
import xss.it.jux.ui.menu.ContextMenuBuilder;

/**
 * Demonstrates the Context Menu API from jux-ui.
 *
 * <p>Shows how to use {@link ContextMenuBuilder} to construct native context menus,
 * the {@code MenuItem} record and {@code MenuItemType} enum, menu item mutation
 * methods on {@code Menu}, and the {@code ContextMenuRequest} record that provides
 * contextual information when the user right-clicks inside the webview.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/context-menu.html")
public class ContextMenuPage extends JuxComponent {

    /** The context menu built by the demo, or null if not yet created. */
    private ContextMenu menu;

    /** Counter for log entries. */
    private int logCounter = 0;

    @Override
    protected void onMount(Element root, Document document) {
        Element logArea = document.byId("ctx-log");

        // ── Build Menu ───────────────────────────────────────────────────
        document.byId("ctx-build-btn").addEventHandler(MouseEvent.CLICK, e -> {
            menu = new ContextMenuBuilder()
                    .item("copy", "Copy")
                    .item("paste", "Paste")
                    .separator()
                    .checkItem("dark-mode", "Dark Mode", true)
                    .item("settings", "Settings")
                    .build();
            appendLog(logArea, "Menu built with 5 items (2 normal, 1 separator, 1 checkbox, 1 normal)");
        });

        // ── Destroy Menu ─────────────────────────────────────────────────
        document.byId("ctx-destroy-btn").addEventHandler(MouseEvent.CLICK, e -> {
            if (menu != null) {
                menu.close();
                menu = null;
                appendLog(logArea, "Menu destroyed (native resource released)");
            } else {
                appendLog(logArea, "No menu to destroy — build one first");
            }
        });

        // ── Clear log ────────────────────────────────────────────────────
        document.byId("ctx-log-clear").addEventHandler(MouseEvent.CLICK, e -> {
            logArea.setInnerHtml("");
            logCounter = 0;
        });
    }

    /**
     * Appends a timestamped entry to the log area.
     *
     * @param logArea the log element
     * @param message the message to log
     */
    private void appendLog(Element logArea, String message) {
        logCounter++;
        Document document = getDocument();
        logArea.appendHtml(
                document.create("div").className("log-entry").children(
                        document.create("span").className("log-time").text("[" + logCounter + "]"),
                        document.create("span").text(" " + message)
                )
        );
    }
}
