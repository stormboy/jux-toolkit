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
import xss.it.jux.dom.event.InputEvent;
import xss.it.jux.dom.event.MouseEvent;

/**
 * Interceptors demo page for the Showcase.
 *
 * <p>Demonstrates the {@code jux-net} request/response interception pipeline:
 * {@code RequestInterceptor}, {@code ResponseInterceptor}, the four
 * {@code RequestDecision} variants (Proceed, Block, Redirect, MockResponse),
 * and the {@code NetworkInterceptorChain} registration API.</p>
 *
 * <p>Includes an interactive simulation where users enter a URL, pick a
 * decision type, and observe the resulting behavior in a visual flow
 * diagram.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/interceptors.html")
public class InterceptorsPage extends JuxComponent {

    /** The currently selected decision type for the simulation. */
    private String selectedDecision = "proceed";

    /** Counter for log entries. */
    private int logCounter = 0;

    @Override
    protected void onMount(Element root, Document document) {

        // ── Decision selection buttons ─────────────────────────────────
        document.byId("btn-decide-proceed").addEventHandler(MouseEvent.CLICK, e -> {
            selectDecision(document, "proceed");
        });

        document.byId("btn-decide-block").addEventHandler(MouseEvent.CLICK, e -> {
            selectDecision(document, "block");
        });

        document.byId("btn-decide-redirect").addEventHandler(MouseEvent.CLICK, e -> {
            selectDecision(document, "redirect");
        });

        document.byId("btn-decide-mock").addEventHandler(MouseEvent.CLICK, e -> {
            selectDecision(document, "mock");
        });

        // ── Simulate button ────────────────────────────────────────────
        document.byId("btn-simulate").addEventHandler(MouseEvent.CLICK, e -> {
            String url = document.byId("sim-url-input").evaluate("el.value");
            if (url == null || url.isBlank()) {
                url = "https://api.example.com/data";
            }
            simulateRequest(document, url);
        });

        // ── Clear Log ──────────────────────────────────────────────────
        document.byId("btn-clear-int-log").addEventHandler(MouseEvent.CLICK, e ->
                document.byId("int-log").setInnerHtml(""));

        // Default selection
        selectDecision(document, "proceed");
    }

    /**
     * Highlights the selected decision button and updates internal state.
     *
     * @param document the DOM document
     * @param decision the decision type string
     */
    private void selectDecision(Document document, String decision) {
        this.selectedDecision = decision;

        // Reset all decision cards
        String[] decisions = {"proceed", "block", "redirect", "mock"};
        for (String d : decisions) {
            String ringClass = d.equals(decision)
                    ? "ring-2 ring-pink-500/60" : "ring-0";
            document.byId("card-" + d).setAttribute("class",
                    "decision-card " + ringClass);
        }

        // Update the flow diagram step
        String decisionLabel = switch (decision) {
            case "proceed" -> "Proceed (modified request sent to network)";
            case "block" -> "Block (empty response returned)";
            case "redirect" -> "Redirect (new URL, transparent)";
            case "mock" -> "MockResponse (custom response, no network)";
            default -> "Unknown";
        };
        document.byId("flow-decision-label").setInnerText(decisionLabel);

        log(document, "Decision selected: " + decision);
    }

    /**
     * Simulates a request through the interceptor pipeline.
     *
     * @param document the DOM document
     * @param url      the URL to simulate
     */
    private void simulateRequest(Document document, String url) {
        log(document, "--- Simulating request to: " + url + " ---");

        // Step 1: Request arrives
        highlightFlowStep(document, "flow-step-request", true);
        log(document, "1. Request received: GET " + url);

        // Step 2: RequestInterceptor evaluates
        highlightFlowStep(document, "flow-step-interceptor", true);
        log(document, "2. RequestInterceptor.intercept() called");

        // Step 3: Decision
        highlightFlowStep(document, "flow-step-decision", true);

        switch (selectedDecision) {
            case "proceed" -> {
                log(document, "3. Decision: Proceed — request.setHeader(\"Authorization\", \"Bearer token123\")");
                log(document, "4. Request sent to network with modified headers");
                highlightFlowStep(document, "flow-step-network", true);
                log(document, "5. Response received: 200 OK");
                highlightFlowStep(document, "flow-step-response", true);
                log(document, "6. ResponseInterceptor.intercept() — added CORS headers");
                log(document, "7. Response delivered to webview");
                updateSimResult(document, "200 OK",
                        "Request proceeded with injected Authorization header. "
                                + "Response interceptor added Access-Control-Allow-Origin: *",
                        "#22c55e");
            }
            case "block" -> {
                log(document, "3. Decision: Block — reason: \"Tracking domain blocked\"");
                log(document, "4. No network call made");
                log(document, "5. Empty response returned to webview");
                updateSimResult(document, "BLOCKED",
                        "Request blocked by interceptor. Reason: Tracking domain blocked. "
                                + "No network call was made.",
                        "#ef4444");
            }
            case "redirect" -> {
                String newUrl = url.replace("api.example.com", "api-v2.example.com");
                log(document, "3. Decision: Redirect — target: " + newUrl);
                log(document, "4. Redirected request sent to: " + newUrl);
                highlightFlowStep(document, "flow-step-network", true);
                log(document, "5. Response received from new URL: 200 OK");
                highlightFlowStep(document, "flow-step-response", true);
                log(document, "6. Response delivered to webview (transparent redirect)");
                updateSimResult(document, "REDIRECTED -> 200 OK",
                        "Request transparently redirected to " + newUrl
                                + ". The webview sees the response as if from the original URL.",
                        "#a78bfa");
            }
            case "mock" -> {
                log(document, "3. Decision: MockResponse — status: 200, mime: application/json");
                log(document, "4. No network call made — returning mock response");
                log(document, "5. Mock body: {\"status\": \"mocked\", \"data\": []}");
                updateSimResult(document, "MOCKED 200",
                        "Mock response returned without network call. "
                                + "Body: {\"status\": \"mocked\", \"data\": []}",
                        "#22d3ee");
            }
        }
    }

    /**
     * Highlights a flow step in the diagram.
     */
    private void highlightFlowStep(Document document, String stepId, boolean active) {
        document.byId(stepId).setStyle("opacity", active ? "1" : "0.4");
    }

    /**
     * Updates the simulation result display.
     */
    private void updateSimResult(Document document, String status, String detail, String color) {
        document.byId("sim-result-status").setInnerText(status);
        document.byId("sim-result-status").setStyle("color", color);
        document.byId("sim-result-detail").setInnerText(detail);
    }

    /**
     * Appends a timestamped entry to the log area.
     */
    private void log(Document document, String message) {
        logCounter++;
        document.byId("int-log").appendHtml(
                document.create("div").className("log-entry").children(
                        document.create("span").className("log-time").text("[" + logCounter + "]"),
                        document.create("span").text(" " + message)
                )
        );
        document.executeScript(
                "document.getElementById('int-log').scrollTop = "
                        + "document.getElementById('int-log').scrollHeight;");
    }
}
