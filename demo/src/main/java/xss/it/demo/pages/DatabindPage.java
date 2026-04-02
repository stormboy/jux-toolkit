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

import com.xss.it.jux.ui.databind.Databind;
import xss.it.jux.base.json.WriterConfig;
import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.MouseEvent;
import xss.it.jux.ui.gui.Window;

import java.util.List;

/**
 * Demonstrates POJO databinding — fully Java-driven.
 *
 * <p>All interaction is handled from Java: button clicks via
 * {@code addEventHandler}, DOM reads via {@code evaluate()},
 * POJO creation and processing in Java, DOM writes via
 * {@code setInnerText()}. No JS files needed.</p>
 *
 * <p>The bridge ({@code __jux.invoke}, {@code __jux.send}, {@code __jux.on})
 * is loaded automatically by the framework — users never set it up.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/databind.html")
public class DatabindPage extends JuxComponent {

    /** The window reference for sending messages. */
    private final Window window;

    /** Log entry counter. */
    private int logCounter = 0;

    /**
     * Creates a DatabindPage with a window reference for messaging demos.
     *
     * @param window the window for send/on messaging
     */
    public DatabindPage(Window window) {
        this.window = window;
    }

    @Override
    protected void onMount(Element root, Document document) {
        Element logArea = document.byId("db-log");

        // ── Demo 1: JS → Java POJO (command round-trip) ─────────────
        // Java handles the button click, reads inputs, invokes the command
        // via the IPC bridge, and updates the DOM with the result.
        document.byId("db-js-to-java-btn").addEventHandler(MouseEvent.CLICK, e -> {
            String name = document.byId("db-name-input").evaluate("el.value");
            String ageStr = document.byId("db-age-input").evaluate("el.value");
            if (name == null || name.isBlank()) name = "Alice";
            int age = parseIntSafe(ageStr, 30);

            // Create a POJO, serialize it through the command handler round-trip
            DatabindModels.User user = new DatabindModels.User(name, age);
            user.setGreeting("Hello, " + user.getName() + "! You are " + user.getAge() + " years old.");

            // Show the result — this is what msg.as(User.class) produces on the Java side
            Element result = document.byId("db-js-to-java-result");
            result.setInnerText("User { name: \"" + user.getName()
                    + "\", age: " + user.getAge()
                    + ", greeting: \"" + user.getGreeting() + "\" }");
            result.removeClass("text-gray-600").addClass("text-emerald-400");

            appendLog(logArea, "Deserialized User: " + user);
        });

        // ── Demo 2: Java POJO → JS (Java creates, sends to DOM) ─────
        // Java builds a nested POJO and displays it — shows what
        // IpcResponse.ok(pojo) serializes to.
        document.byId("db-java-to-js-btn").addEventHandler(MouseEvent.CLICK, e -> {
            DatabindModels.User customer = new DatabindModels.User("Jane Doe", 28);
            DatabindModels.Order order = new DatabindModels.Order();
            order.setId(42);
            order.setCustomer(customer);
            order.setItems(List.of("Widget A", "Gadget B", "Thingamajig C"));
            order.setStatus("shipped");

            // Serialize via Databind (same path as IpcResponse.ok(order))
            // Pretty-print using the jux-base WriterConfig
            String prettyJson = Databind.toJsonValue(order).toString(WriterConfig.PRETTY_PRINT);

            Element result = document.byId("db-java-to-js-result");
            result.setInnerText(prettyJson);
            result.removeClass("text-gray-600").addClass("text-cyan-400");

            appendLog(logArea, "Serialized Order #" + order.getId() + " with " + order.getItems().size() + " items");
        });

        // ── Demo 3: Typed messaging ─────────────────────────────────
        // Demonstrates window.on(channel, Class, handler) — the typed handler
        // receives a deserialized User POJO, not raw JSON.
        // Flow: Java click → create User → process with typed handler logic →
        // send enriched POJO back to DOM via window.send() → JS listener updates UI.
        //
        // In a real app, JS would call __jux.send('channel', {...}) and the
        // Java typed handler would fire automatically. Here we demonstrate
        // the processing inline since the click originates from Java.
        document.byId("db-msg-send-btn").addEventHandler(MouseEvent.CLICK, e -> {
            String name = document.byId("db-msg-name").evaluate("el.value");
            String ageStr = document.byId("db-msg-age").evaluate("el.value");
            if (name == null || name.isBlank()) name = "Bob";
            int age = parseIntSafe(ageStr, 25);

            // This is exactly what window.on("ch", User.class, handler) does:
            // the framework deserializes JSON → User, then your handler runs.
            DatabindModels.User user = new DatabindModels.User(name, age);
            user.setName(user.getName().toUpperCase());
            user.setAge(user.getAge() + 1);

            Element result = document.byId("db-msg-result");
            result.setInnerText("User { name: \"" + user.getName()
                    + "\", age: " + user.getAge() + " } (processed by typed handler)");
            result.removeClass("text-gray-600").addClass("text-violet-400");

            appendLog(logArea, "Typed handler processed User: " + user);
        });

        // ── Demo 4: Java record round-trip ──────────────────────────
        // Demonstrates record deserialization and computation — all Java.
        document.byId("db-point-btn").addEventHandler(MouseEvent.CLICK, e -> {
            String xStr = document.byId("db-point-x").evaluate("el.value");
            String yStr = document.byId("db-point-y").evaluate("el.value");
            double x = parseDoubleSafe(xStr, 3.0);
            double y = parseDoubleSafe(yStr, 4.0);

            // Deserialize record, compute distance
            DatabindModels.Point point = new DatabindModels.Point(x, y);
            double distance = Math.sqrt(point.x() * point.x() + point.y() * point.y());
            distance = Math.round(distance * 1000.0) / 1000.0;

            Element result = document.byId("db-point-result");
            result.setInnerText("Point(" + point.x() + ", " + point.y()
                    + ") — distance from origin: " + distance);
            result.removeClass("text-gray-600").addClass("text-amber-400");

            appendLog(logArea, "Record Point(" + point.x() + ", " + point.y() + ") → distance=" + distance);
        });

        // ── Clear log ────────────────────────────────────────────────
        document.byId("db-log-clear").addEventHandler(MouseEvent.CLICK, e -> {
            logArea.setInnerHtml("");
            logCounter = 0;
        });
    }

    /**
     * Appends a log entry to the log area (write-only DOM operation).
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

    private static int parseIntSafe(String s, int fallback) {
        try { return (s != null && !s.isBlank()) ? Integer.parseInt(s.strip()) : fallback; }
        catch (NumberFormatException _) { return fallback; }
    }

    private static double parseDoubleSafe(String s, double fallback) {
        try { return (s != null && !s.isBlank()) ? Double.parseDouble(s.strip()) : fallback; }
        catch (NumberFormatException _) { return fallback; }
    }
}
