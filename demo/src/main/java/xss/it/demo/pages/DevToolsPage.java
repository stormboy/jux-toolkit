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

import xss.it.jux.ui.Platform;
import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.MouseEvent;
import xss.it.jux.ui.gui.Window;

/**
 * Demonstrates DevTools, Signals constants, Platform.runLater(), and Image from jux-ui.
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/devtools.html")
public class DevToolsPage extends JuxComponent {

    /** The window reference for DevTools control. */
    private final Window window;

    /** Counter for log entries. */
    private int logCounter = 0;

    /**
     * Creates a DevToolsPage with a reference to the Window.
     *
     * @param window the window to control DevTools on
     */
    public DevToolsPage(Window window) {
        this.window = window;
    }

    @Override
    protected void onMount(Element root, Document document) {
        Element logArea = document.byId("dt-log");

        // All DevTools calls must dispatch to the main thread
        document.byId("dt-open-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Platform.runLater(window::openDevTools);
            appendLog(logArea, "Opened DevTools");
        });

        document.byId("dt-close-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Platform.runLater(window::closeDevTools);
            appendLog(logArea, "closeDevTools() called (no-op on Windows — WebView2 limitation)");
        });

        document.byId("dt-toggle-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Platform.runLater(window::toggleDevTools);
            appendLog(logArea, "toggleDevTools() called (close is no-op on Windows)");
        });

        // Clear log
        document.byId("dt-log-clear").addEventHandler(MouseEvent.CLICK, e -> {
            logArea.setInnerHtml("");
            logCounter = 0;
        });
    }

    /**
     * Appends a timestamped entry to the log area.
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
