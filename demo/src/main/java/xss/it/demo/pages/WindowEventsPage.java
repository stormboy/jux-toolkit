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
 * Demonstrates WindowEvent types and the Application lifecycle from jux-ui.
 *
 * <p>Shows the full WindowEvent type hierarchy (DOCUMENT_READY, CLOSE_REQUEST,
 * RESIZED, FOCUSED, UNFOCUSED, MOVED, MAXIMIZED, MINIMIZED, RESTORED,
 * FULLSCREEN), the Application lifecycle stages (init, start, stop),
 * and live window state via the {@code window-state} JS listener.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/window-events.html")
public class WindowEventsPage extends JuxComponent {

    /** Counter for state change entries. */
    private int stateCounter = 0;

    @Override
    protected void onMount(Element root, Document document) {
        // ── Live window state listener ───────────────────────────────────
        // The JuxShowcaseApp emits 'window-state' whenever windowStateProperty changes.
        // Register a JS listener to display state changes in the log.
        document.executeScript(
                "if (!window.__weStateListener) {"
                        + "  window.__weStateListener = __jux.listen('window-state', (data) => {"
                        + "    let d = typeof data === 'string' ? JSON.parse(data) : data;"
                        + "    let log = document.getElementById('we-state-log');"
                        + "    if (log) {"
                        + "      let entry = document.createElement('div');"
                        + "      entry.className = 'log-entry';"
                        + "      entry.innerHTML = '<span class=\"log-time\">[' + new Date().toLocaleTimeString() + ']</span> '"
                        + "        + 'WindowState changed to: <span class=\"text-emerald-400\">' + d.state + '</span>';"
                        + "      log.appendChild(entry);"
                        + "      log.scrollTop = log.scrollHeight;"
                        + "    }"
                        + "    let badge = document.getElementById('we-current-state');"
                        + "    if (badge) badge.textContent = d.state;"
                        + "  });"
                        + "}"
        );

        // ── Fetch current state on mount ─────────────────────────────────
        document.executeScript(
                "__jux.invoke('showcase-get-window-props', {}).then(r => {"
                        + "  var d = (typeof r === 'string') ? JSON.parse(r) : r;"
                        + "  let badge = document.getElementById('we-current-state');"
                        + "  if (badge) badge.textContent = d.windowState || 'NORMAL';"
                        + "});"
        );

        // ── Clear state log ──────────────────────────────────────────────
        document.byId("we-clear-log").addEventHandler(MouseEvent.CLICK, e ->
                document.byId("we-state-log").setInnerHtml(""));
    }
}
