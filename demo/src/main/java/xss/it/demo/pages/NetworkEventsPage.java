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
 * Network events demo page for the Showcase.
 *
 * <p>Demonstrates the {@code NetworkEvent} sealed interface and its six
 * record variants: {@code RequestStarted}, {@code ResponseReceived},
 * {@code RequestBlocked}, {@code RequestRedirected}, {@code ResponseMocked},
 * and {@code RequestFailed}. Shows pattern matching with {@code switch}
 * expressions and event listener registration on the
 * {@code NetworkInterceptorChain}.</p>
 *
 * <p>Includes an interactive live event feed where users simulate each
 * event type by clicking buttons and observe the formatted output.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/network-events.html")
public class NetworkEventsPage extends JuxComponent {

    /** Counter for simulated event timestamps. */
    private int eventCounter = 0;

    @Override
    protected void onMount(Element root, Document document) {

        // ── Simulate each event type ───────────────────────────────────
        document.byId("btn-ev-started").addEventHandler(MouseEvent.CLICK, e -> {
            appendEvent(document, "started",
                    "RequestStarted",
                    "GET https://api.example.com/users",
                    "A request is about to be sent to the network.");
        });

        document.byId("btn-ev-received").addEventHandler(MouseEvent.CLICK, e -> {
            appendEvent(document, "received",
                    "ResponseReceived",
                    "200 OK https://api.example.com/users (142ms)",
                    "A response has been received from the network.");
        });

        document.byId("btn-ev-blocked").addEventHandler(MouseEvent.CLICK, e -> {
            appendEvent(document, "blocked",
                    "RequestBlocked",
                    "BLOCKED https://tracker.ads.io/pixel — \"Tracking blocked\"",
                    "A request was blocked by an interceptor.");
        });

        document.byId("btn-ev-redirected").addEventHandler(MouseEvent.CLICK, e -> {
            appendEvent(document, "redirected",
                    "RequestRedirected",
                    "REDIRECT https://old-api.com/data -> https://new-api.com/data",
                    "A request was transparently redirected to a different URI.");
        });

        document.byId("btn-ev-mocked").addEventHandler(MouseEvent.CLICK, e -> {
            appendEvent(document, "mocked",
                    "ResponseMocked",
                    "MOCK 200 https://api.example.com/stub",
                    "A mock response was served without a network call.");
        });

        document.byId("btn-ev-failed").addEventHandler(MouseEvent.CLICK, e -> {
            appendEvent(document, "failed",
                    "RequestFailed",
                    "FAILED https://unreachable.local/api — \"Connection timed out\"",
                    "A request failed due to a network error or timeout.");
        });

        // ── Clear feed ─────────────────────────────────────────────────
        document.byId("btn-clear-ev-feed").addEventHandler(MouseEvent.CLICK, e ->
                document.byId("ev-feed").setInnerHtml(""));

        // ── Fire all at once ───────────────────────────────────────────
        document.byId("btn-ev-all").addEventHandler(MouseEvent.CLICK, e -> {
            appendEvent(document, "started", "RequestStarted",
                    "GET https://api.example.com/users", null);
            appendEvent(document, "received", "ResponseReceived",
                    "200 OK https://api.example.com/users (142ms)", null);
            appendEvent(document, "blocked", "RequestBlocked",
                    "BLOCKED https://tracker.ads.io/pixel — \"Tracking blocked\"", null);
            appendEvent(document, "redirected", "RequestRedirected",
                    "REDIRECT https://old-api.com -> https://new-api.com", null);
            appendEvent(document, "mocked", "ResponseMocked",
                    "MOCK 200 https://api.example.com/stub", null);
            appendEvent(document, "failed", "RequestFailed",
                    "FAILED https://unreachable.local — \"Connection timed out\"", null);
        });
    }

    /**
     * Appends a simulated event to the live feed area.
     *
     * @param document  the DOM document
     * @param cssClass  the CSS class suffix for the event type color
     * @param typeName  the event type name (e.g., "RequestStarted")
     * @param detail    the formatted event detail
     * @param tooltip   optional tooltip description, or null
     */
    private void appendEvent(Document document, String cssClass,
                             String typeName, String detail, String tooltip) {
        eventCounter++;
        String time = String.format("%05d", eventCounter);

        // Color mapping based on event type
        String color = switch (cssClass) {
            case "started" -> "#a78bfa";    // violet
            case "received" -> "#22c55e";   // green
            case "blocked" -> "#ef4444";    // red
            case "redirected" -> "#f59e0b"; // amber
            case "mocked" -> "#22d3ee";     // cyan
            case "failed" -> "#f87171";     // red-light
            default -> "#94a3b8";
        };

        String icon = switch (cssClass) {
            case "started" -> "\u2192";     // →
            case "received" -> "\u2190";    // ←
            case "blocked" -> "\u2717";     // ✗
            case "redirected" -> "\u21AA";  // ↪
            case "mocked" -> "\u26A1";      // ⚡
            case "failed" -> "\u2717";      // ✗
            default -> "\u2022";            // •
        };

        document.byId("ev-feed").appendHtml(
            document.create("div").className("log-entry", "flex", "items-start", "gap-2").children(
                document.create("span").className("log-time").text("[" + time + "]"),
                document.create("span").text(" "),
                document.create("span").style("color", color).text(icon),
                document.create("span").text(" "),
                document.create("span").style("color", color).className("font-mono", "text-xs").text(typeName),
                document.create("span").text(" "),
                document.create("span").className("text-gray-400", "text-xs").text(detail)
            )
        );
        document.executeScript(
                "document.getElementById('ev-feed').scrollTop = "
                        + "document.getElementById('ev-feed').scrollHeight;");
    }
}
