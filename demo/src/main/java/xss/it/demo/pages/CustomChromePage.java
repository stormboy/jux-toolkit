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
 * Demonstrates custom chrome (frameless window) features from jux-ui.
 *
 * <p>Shows the custom titlebar setup, {@link xss.it.jux.ui.gui.HitTestRegion}
 * configuration, and how the showcase app itself uses custom chrome with
 * dynamically-updated hit-test regions on window resize.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/custom-chrome.html")
public class CustomChromePage extends JuxComponent {

    @Override
    protected void onMount(Element root, Document document) {
        // ── Highlight regions on hover ───────────────────────────────────
        // The visual diagram has overlay elements that can be toggled
        document.byId("cc-highlight-btn").addEventHandler(MouseEvent.CLICK, e -> {
            document.executeScript(
                    "document.querySelectorAll('.cc-region-overlay').forEach(el => {"
                            + "  el.classList.toggle('opacity-0');"
                            + "  el.classList.toggle('opacity-100');"
                            + "});"
            );
        });

        // ── Show current window width for region context ─────────────────
        document.executeScript(
                "__jux.invoke('showcase-get-window-props', {}).then(r => {"
                        + "  var d = (typeof r === 'string') ? JSON.parse(r) : r;"
                        + "  let el = document.getElementById('cc-current-width');"
                        + "  if (el) el.textContent = Math.round(d.width) + 'px';"
                        + "});"
        );
    }
}
