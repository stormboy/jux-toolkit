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
 * Document API demo page for the Showcase.
 *
 * <p>Demonstrates all {@link Document} methods: selection (select, byId,
 * querySelector), script execution (executeScript, evaluateScript with
 * sync and callback variants), and page properties (getTitle, setTitle).</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/document.html")
public class DocumentPage extends JuxComponent {

    @Override
    protected void onMount(Element root, Document document) {
        // ── Selection Demos ──────────────────────────────────────────────

        // document.select() — select multiple elements
        document.byId("btn-select").addEventHandler(MouseEvent.CLICK, e -> {
            Element items = document.select(".doc-test-item");
            int count = items.count();
            appendLog(document, "doc.select('.doc-test-item') => " + count + " element(s) found");
        });

        // document.byId() — select by ID
        document.byId("btn-byid").addEventHandler(MouseEvent.CLICK, e -> {
            Element el = document.byId("doc-test-target");
            String tag = el.getTagName();
            String text = el.getInnerText();
            appendLog(document, "doc.byId('doc-test-target') => <" + tag + "> \"" + text + "\"");
        });

        // document.querySelector() — first match
        document.byId("btn-queryselector").addEventHandler(MouseEvent.CLICK, e -> {
            Element el = document.querySelector(".doc-test-item");
            String text = el.getInnerText();
            appendLog(document, "doc.querySelector('.doc-test-item') => \"" + text + "\"");
        });

        // ── Script Execution Demos ───────────────────────────────────────

        // executeScript — fire-and-forget
        document.byId("btn-execute").addEventHandler(MouseEvent.CLICK, e -> {
            String js = document.byId("exec-input").evaluate("el.value");
            if (js == null || js.isBlank()) js = "console.log('Hello from executeScript!')";
            document.executeScript(js);
            appendLog(document, "executeScript('" + truncate(js, 60) + "') => (fire-and-forget)");
        });

        // evaluateScript — synchronous return
        document.byId("btn-evaluate-sync").addEventHandler(MouseEvent.CLICK, e -> {
            String js = document.byId("eval-input").evaluate("el.value");
            if (js == null || js.isBlank()) js = "2 + 2";
            String result = document.evaluateScript(js);
            appendLog(document, "evaluateScript('" + truncate(js, 40) + "') => " + result);
            document.byId("eval-result").setInnerText(result != null ? result : "null");
        });

        // evaluateScript — async callback
        document.byId("btn-evaluate-async").addEventHandler(MouseEvent.CLICK, e -> {
            String js = document.byId("eval-input").evaluate("el.value");
            if (js == null || js.isBlank()) js = "document.title";
            final String script = js;
            document.evaluateScript(js, result -> {
                appendLog(document, "evaluateScript('" + truncate(script, 40) + "', callback) => " + result);
                document.byId("eval-result").setInnerText(result != null ? result : "null");
            });
        });

        // ── Title Demos ──────────────────────────────────────────────────

        // getTitle
        document.byId("btn-get-title").addEventHandler(MouseEvent.CLICK, e -> {
            String title = document.getTitle();
            appendLog(document, "document.getTitle() => \"" + title + "\"");
            document.byId("title-display").setInnerText(title);
        });

        // setTitle
        document.byId("btn-set-title").addEventHandler(MouseEvent.CLICK, e -> {
            String newTitle = document.byId("title-input").evaluate("el.value");
            if (newTitle == null || newTitle.isBlank()) newTitle = "Custom Title";
            document.setTitle(newTitle);
            appendLog(document, "document.setTitle('" + newTitle + "')");
            document.byId("title-display").setInnerText(newTitle);
        });

        // Reset title
        document.byId("btn-reset-title").addEventHandler(MouseEvent.CLICK, e -> {
            document.setTitle("Jux Toolkit Showcase");
            appendLog(document, "Title reset to 'Jux Toolkit Showcase'");
            document.byId("title-display").setInnerText("Jux Toolkit Showcase");
        });

        // ── Clear Log ────────────────────────────────────────────────────
        document.byId("btn-clear-log").addEventHandler(MouseEvent.CLICK, e ->
                document.byId("doc-log").setInnerHtml(""));
    }

    /**
     * Appends a timestamped entry to the log area.
     */
    private void appendLog(Document document, String message) {
        String time = String.valueOf(System.currentTimeMillis() % 100000);
        document.byId("doc-log").appendHtml(
                document.create("div").className("log-entry").children(
                        document.create("span").className("log-time").text("[" + time + "]"),
                        document.create("span").text(" " + message)
                )
        );
        // Scroll to bottom
        document.executeScript("document.getElementById('doc-log').scrollTop = document.getElementById('doc-log').scrollHeight;");
    }

    /**
     * Truncates a string with ellipsis if it exceeds the max length.
     */
    private String truncate(String s, int max) {
        return (s != null && s.length() > max) ? s.substring(0, max) + "..." : s;
    }
}
