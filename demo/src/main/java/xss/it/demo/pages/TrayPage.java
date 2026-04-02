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
import xss.it.jux.ui.gui.Image;
import xss.it.jux.ui.gui.MouseButton;
import xss.it.jux.ui.gui.Window;
import xss.it.jux.ui.menu.ContextMenu;
import xss.it.jux.ui.menu.ContextMenuBuilder;
import xss.it.jux.ui.tray.TrayEvent;
import xss.it.jux.ui.tray.TrayIcon;

/**
 * Demonstrates the system tray icon and ImplicitExit behavior from jux-ui.
 *
 * <p>Shows how to create a {@link TrayIcon} with a context menu, and how
 * {@link xss.it.jux.ui.Platform#setImplicitExit(boolean)} controls whether
 * the application exits when the last window is closed.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/tray.html")
public class TrayPage extends JuxComponent {

    /** The owner window for tray actions. */
    private final Window window;

    /** The current tray icon, or null if none is active. */
    private TrayIcon trayIcon;

    /** Counter for log entries. */
    private int logCounter = 0;

    /**
     * Creates a TrayPage with a reference to the owner Window.
     *
     * @param window the window for tray show/hide actions
     */
    public TrayPage(Window window) {
        this.window = window;
    }

    @Override
    protected void onMount(Element root, Document document) {
        Element logArea = document.byId("tray-log");

        // ── ImplicitExit Controls ───────────────────────────────────────
        document.byId("tray-ie-false-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Platform.setImplicitExit(false);
            appendLog(logArea, "ImplicitExit set to false");
        });

        document.byId("tray-ie-true-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Platform.setImplicitExit(true);
            appendLog(logArea, "ImplicitExit set to true");
        });

        document.byId("tray-ie-check-btn").addEventHandler(MouseEvent.CLICK, e -> {
            boolean value = Platform.isImplicitExit();
            appendLog(logArea, "ImplicitExit is currently: " + value);
        });

        // ── Tray Icon Controls ──────────────────────────────────────────
        document.byId("tray-create-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Platform.runLater(() -> {
                if (trayIcon != null) {
                    appendLog(logArea, "Tray icon already exists — remove it first");
                    return;
                }
                Image icon = Image.of("/icons/logo.png");
                trayIcon = new TrayIcon(icon, "Jux Showcase");

                ContextMenu menu = new ContextMenuBuilder()
                        .item("show", "Show Window")
                        .separator()
                        .item("exit", "Exit")
                        .build();

                menu.setOnItemClick(event -> {
                    switch (event.itemId()) {
                        case "show" -> Platform.runLater(window::show);
                        case "exit" -> Platform.exit();
                    }
                });

                trayIcon.setMenu(menu);
                trayIcon.setOnEvent(event -> {
                    if (event instanceof TrayEvent.DoubleClick dbl
                            && dbl.button() == MouseButton.LEFT) {
                        Platform.runLater(window::show);
                    }
                });
                appendLog(logArea, "Tray icon created with context menu");
            });
        });

        document.byId("tray-remove-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Platform.runLater(() -> {
                if (trayIcon != null) {
                    trayIcon.close();
                    trayIcon = null;
                    appendLog(logArea, "Tray icon removed");
                } else {
                    appendLog(logArea, "No tray icon to remove");
                }
            });
        });

        // ── Platform.exit() ─────────────────────────────────────────────
        document.byId("tray-exit-btn").addEventHandler(MouseEvent.CLICK, e -> {
            appendLog(logArea, "Calling Platform.exit()...");
            Platform.runLater(Platform::exit);
        });

        // ── Clear log ───────────────────────────────────────────────────
        document.byId("tray-log-clear").addEventHandler(MouseEvent.CLICK, e -> {
            logArea.setInnerHtml("");
            logCounter = 0;
        });
    }

    /**
     * Appends a timestamped entry to the log area.
     *
     * @param logArea the log element
     * @param message the message to append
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
