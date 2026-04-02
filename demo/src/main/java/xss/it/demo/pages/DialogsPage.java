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
import xss.it.jux.ui.dialog.Dialog;
import xss.it.jux.ui.dialog.FileDialogBuilder;
import xss.it.jux.ui.dialog.MessageDialog;
import xss.it.jux.ui.gui.Image;
import xss.it.jux.ui.gui.Window;
import xss.it.jux.ui.ipc.IpcResponse;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Demonstrates dialogs from jux-ui: custom {@link Dialog Dialog&lt;T&gt;} with
 * typed results, native {@link FileDialogBuilder} for file open/save, and
 * {@link MessageDialog} for info, warning, error, and confirmation dialogs.
 * All dialogs are owned by the parent window for modal behavior.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/dialogs.html")
public class DialogsPage extends JuxComponent {

    /** The owner window for modal dialog behavior. */
    private final Window window;

    /** Counter for log entries. */
    private int logCounter = 0;

    /**
     * Creates a DialogsPage with a reference to the owner Window.
     *
     * @param window the window that owns the dialogs
     */
    public DialogsPage(Window window) {
        this.window = window;
    }

    @Override
    protected void onMount(Element root, Document document) {
        Element logArea = document.byId("dlg-log");

        // ── Custom Dialog<T> ────────────────────────────────────────────
        document.byId("dlg-custom-btn").addEventHandler(MouseEvent.CLICK, e -> {
            // Run on a virtual thread — showAndWait() blocks, so it must NOT
            // run on the main/UI thread (Platform.runLater) or it deadlocks.
            Thread.ofVirtual().name("dialog-thread").start(() -> {
                Dialog<String> dialog = new Dialog<>(window);
                dialog.setTitle("Enter Your Name");
                dialog.setSize(400, 200);
                dialog.setIcon(Image.of("/icons/logo.png"));
                dialog.center();

                dialog.loadHtml("""
                    <!DOCTYPE html>
                    <html>
                    <head>
                    <style>
                        body { font-family: system-ui; background: #1e1e2e; color: #cdd6f4;
                               display: flex; flex-direction: column; align-items: center;
                               justify-content: center; height: 100vh; margin: 0; gap: 16px; }
                        input { padding: 8px 12px; border-radius: 6px; border: 1px solid #45475a;
                                background: #313244; color: #cdd6f4; font-size: 14px; width: 250px;
                                outline: none; }
                        input:focus { border-color: #89b4fa; }
                        button { padding: 8px 24px; border-radius: 6px; border: none;
                                 background: #89b4fa; color: #1e1e2e; font-weight: 600;
                                 cursor: pointer; font-size: 14px; }
                        button:hover { background: #74c7ec; }
                        h3 { margin: 0; font-size: 16px; }
                    </style>
                    </head>
                    <body>
                        <h3>What is your name?</h3>
                        <input id="name-input" type="text" placeholder="Type your name..." autofocus />
                        <button onclick="submit()">Submit</button>
                        <script>
                            function submit() {
                                const name = document.getElementById('name-input').value;
                                if (name) {
                                    __jux.invoke('dlg-submit', { name: name }).then(res => {
                                        console.log('[JS] Dialog response:', res);
                                    });
                                }
                            }
                            document.getElementById('name-input').addEventListener('keydown', e => {
                                if (e.key === 'Enter') submit();
                            });
                        </script>
                    </body>
                    </html>
                """);

                dialog.command("dlg-submit", msg -> {
                    String name = msg.get("name", String.class);
                    System.out.println("[Java] Dialog submitted: " + name);
                    dialog.setResult(name);
                    dialog.dismiss();
                    return IpcResponse.ok(name);
                });

                Optional<String> result = dialog.showAndWait();
                String msg = result
                        .map(name -> "Dialog result: " + name)
                        .orElse("Dialog closed without result");
                appendLog(logArea, msg);
            });
        });

        // ── Custom Titlebar Dialog ──────────────────────────────────────
        document.byId("dlg-chrome-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Thread.ofVirtual().name("chrome-dialog-thread").start(() -> {
                Dialog<String> dialog = new Dialog<>(window);
                dialog.setSize(450, 260);
                dialog.setIcon(Image.of("/icons/logo.png"));
                dialog.center();
                dialog.setCustomChrome(true);
                dialog.setTitleBarHeight(40);
                dialog.setResizable(false);

                dialog.loadHtml("""
                    <!DOCTYPE html>
                    <html>
                    <head>
                    <style>
                        * { margin: 0; padding: 0; box-sizing: border-box; }
                        body { font-family: system-ui; background: #1e1e2e; color: #cdd6f4;
                               display: flex; flex-direction: column; height: 100vh; }
                        .titlebar { display: flex; align-items: center; height: 40px;
                                    padding-left: 12px; background: #181825;
                                    border-bottom: 1px solid #313244; user-select: none; }
                        .titlebar-icon { width: 20px; height: 20px; border-radius: 4px;
                                         background: linear-gradient(135deg, #8b5cf6, #7c3aed);
                                         display: flex; align-items: center; justify-content: center;
                                         margin-right: 8px; flex-shrink: 0; }
                        .titlebar-icon svg { width: 12px; height: 12px; color: white; }
                        .titlebar-title { flex: 1; font-size: 13px; font-weight: 600;
                                          color: #cdd6f4; }
                        .titlebar-close { width: 44px; height: 40px; display: flex;
                                          align-items: center; justify-content: center;
                                          border: none; background: transparent; cursor: pointer;
                                          transition: background-color 0.15s; }
                        .titlebar-close svg { width: 10px; height: 10px; color: #9399b2; }
                        .titlebar-close:hover { background: rgba(220, 38, 38, 0.9); }
                        .titlebar-close:hover svg { color: white; }
                        .content { flex: 1; display: flex; flex-direction: column;
                                   align-items: center; justify-content: center; gap: 16px;
                                   padding: 20px; }
                        input { padding: 8px 12px; border-radius: 6px; border: 1px solid #45475a;
                                background: #313244; color: #cdd6f4; font-size: 14px;
                                width: 280px; outline: none; }
                        input:focus { border-color: #89b4fa; }
                        button.submit { padding: 8px 24px; border-radius: 6px; border: none;
                                        background: #89b4fa; color: #1e1e2e; font-weight: 600;
                                        cursor: pointer; font-size: 14px; }
                        button.submit:hover { background: #74c7ec; }
                        h3 { font-size: 15px; color: #a6adc8; }
                    </style>
                    </head>
                    <body>
                        <div id="drag-region" class="titlebar">
                            <div class="titlebar-icon">
                                <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="3">
                                    <path stroke-linecap="round" stroke-linejoin="round" d="M13 10V3L4 14h7v7l9-11h-7z"/>
                                </svg>
                            </div>
                            <span class="titlebar-title">Custom Titlebar Dialog</span>
                            <button id="close-btn" class="titlebar-close">
                                <svg fill="none" viewBox="0 0 10 10" stroke="currentColor" stroke-width="1.5">
                                    <line x1="1" y1="1" x2="9" y2="9"/><line x1="9" y1="1" x2="1" y2="9"/>
                                </svg>
                            </button>
                        </div>
                        <div class="content">
                            <h3>Enter a message</h3>
                            <input id="msg-input" type="text" placeholder="Type something..." autofocus />
                            <button class="submit" onclick="submitMsg()">Send</button>
                        </div>
                        <script>
                            function submitMsg() {
                                const msg = document.getElementById('msg-input').value;
                                if (msg) __jux.invoke('chrome-dlg-submit', { message: msg });
                            }
                            document.getElementById('msg-input').addEventListener('keydown', e => {
                                if (e.key === 'Enter') submitMsg();
                            });
                        </script>
                    </body>
                    </html>
                """);

                dialog.setDragControl("drag-region");
                dialog.setCloseControl("close-btn");

                dialog.command("chrome-dlg-submit", msg -> {
                    String message = msg.get("message", String.class);
                    System.out.println("[Java] Chrome dialog submitted: " + message);
                    dialog.setResult(message);
                    dialog.dismiss();
                    return IpcResponse.ok(message);
                });

                Optional<String> result = dialog.showAndWait();
                String msg = result
                        .map(m -> "Chrome dialog result: " + m)
                        .orElse("Chrome dialog closed without result");
                appendLog(logArea, msg);
            });
        });

        // ── File Dialogs ────────────────────────────────────────────────
        document.byId("dlg-open-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Platform.runLater(() -> {
                Optional<Path> result = new FileDialogBuilder()
                        .title("Open File")
                        .addFilter("Images", "png", "jpg")
                        .addFilter("All Files", "*")
                        .owner(window)
                        .openFile();
                String msg = result
                        .map(p -> "Opened: " + p)
                        .orElse("Open dialog cancelled");
                appendLog(logArea, msg);
            });
        });

        document.byId("dlg-save-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Platform.runLater(() -> {
                Optional<Path> result = new FileDialogBuilder()
                        .title("Save File")
                        .addFilter("Images", "png", "jpg")
                        .addFilter("All Files", "*")
                        .owner(window)
                        .saveFile();
                String msg = result
                        .map(p -> "Save path: " + p)
                        .orElse("Save dialog cancelled");
                appendLog(logArea, msg);
            });
        });

        // ── Message Dialogs ─────────────────────────────────────────────
        document.byId("dlg-info-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Platform.runLater(() -> {
                MessageDialog.info(window, "Info", "This is an info dialog");
                appendLog(logArea, "Info dialog shown");
            });
        });

        document.byId("dlg-warning-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Platform.runLater(() -> {
                MessageDialog.warning(window, "Warning", "This is a warning");
                appendLog(logArea, "Warning dialog shown");
            });
        });

        document.byId("dlg-error-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Platform.runLater(() -> {
                MessageDialog.error(window, "Error", "Something went wrong");
                appendLog(logArea, "Error dialog shown");
            });
        });

        document.byId("dlg-confirm-btn").addEventHandler(MouseEvent.CLICK, e -> {
            Platform.runLater(() -> {
                boolean confirmed = MessageDialog.confirm(window, "Confirm", "Are you sure?");
                appendLog(logArea, "Confirm result: " + confirmed);
            });
        });

        // ── Clear log ───────────────────────────────────────────────────
        document.byId("dlg-log-clear").addEventHandler(MouseEvent.CLICK, e -> {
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
        document().ifPresent(document -> {
            logCounter++;
            logArea.appendHtml(
                    document.create("div").className("log-entry").children(
                            document.create("span").className("log-time").text("[" + logCounter + "]"),
                            document.create("span").text(" " + message)
                    )
            );
        });
    }
}
