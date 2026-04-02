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

/**
 * Demonstrates IPC communication between JavaScript and Java in jux-ui.
 *
 * <p>Shows the full IPC round-trip: JS invoke() calls to Java CommandHandlers,
 * Java emit() pushing data back to JS listeners, the {@code InvokeMessage} API
 * (get, getOptional, command, rawJson), and the {@code IpcResponse} sealed
 * interface (Ok, Err) with factory methods.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/ipc.html")
public class IpcPage extends JuxComponent {

    /** Counter for log entries. */
    private int logCounter = 0;

    @Override
    protected void onMount(Element root, Document document) {
        Element logArea = document.byId("ipc-log");

        // ── Echo Demo ────────────────────────────────────────────────────
        // Calls showcase-echo with a message, displays the round-trip result
        document.byId("ipc-echo-btn").addEventHandler(MouseEvent.CLICK, e -> {
            String message = document.byId("ipc-echo-input").evaluate("el.value");
            if (message == null || message.isBlank()) message = "Hello from IPC!";
            final String msg = message;

            document.executeScript(
                    "__jux.invoke('showcase-echo', { message: '" + escapeJs(msg) + "' })"
                            + ".then(r => {"
                            + "  var d = (typeof r === 'string') ? JSON.parse(r) : r;"
                            + "  document.getElementById('ipc-echo-result').textContent = "
                            + "    'Echo: ' + d.echo + ' (ts: ' + d.timestamp + ')';"
                            + "  document.getElementById('ipc-echo-result').classList.remove('text-gray-600');"
                            + "  document.getElementById('ipc-echo-result').classList.add('text-emerald-400');"
                            + "})"
                            + ".catch(err => {"
                            + "  document.getElementById('ipc-echo-result').textContent = 'Error: ' + err;"
                            + "  document.getElementById('ipc-echo-result').classList.add('text-red-400');"
                            + "});"
            );
            appendLog(logArea, "Sent echo: " + msg);
        });

        // ── Emit Demo ────────────────────────────────────────────────────
        // Registers a JS listener for 'showcase-pushed', then triggers Java emit
        document.executeScript(
                "if (!window.__ipcEmitListener) {"
                        + "  window.__ipcEmitListener = __jux.listen('showcase-pushed', (data) => {"
                        + "    let d = typeof data === 'string' ? JSON.parse(data) : data;"
                        + "    let el = document.getElementById('ipc-emit-result');"
                        + "    if (el) {"
                        + "      el.textContent = 'Received: ' + d.data + ' (fromJava: ' + d.fromJava + ', time: ' + d.time + ')';"
                        + "      el.classList.remove('text-gray-600');"
                        + "      el.classList.add('text-cyan-400');"
                        + "    }"
                        + "    let log = document.getElementById('ipc-log');"
                        + "    if (log) {"
                        + "      let entry = document.createElement('div');"
                        + "      entry.className = 'log-entry';"
                        + "      entry.innerHTML = '<span class=\"log-time\">[emit]</span> Received pushed data: ' + d.data;"
                        + "      log.appendChild(entry);"
                        + "      log.scrollTop = log.scrollHeight;"
                        + "    }"
                        + "  });"
                        + "}"
        );

        document.byId("ipc-emit-btn").addEventHandler(MouseEvent.CLICK, e -> {
            String data = document.byId("ipc-emit-input").evaluate("el.value");
            if (data == null || data.isBlank()) data = "Push from Java!";
            final String payload = data;

            document.executeScript(
                    "__jux.invoke('showcase-emit-test', { data: '" + escapeJs(payload) + "' });"
            );
            appendLog(logArea, "Triggered emit with: " + payload);
        });

        // ── Clear log ────────────────────────────────────────────────────
        document.byId("ipc-log-clear").addEventHandler(MouseEvent.CLICK, e -> {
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
