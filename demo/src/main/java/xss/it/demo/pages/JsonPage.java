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

import xss.it.jux.base.json.*;
import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.MouseEvent;

/**
 * Demonstrates the Jux JSON API from jux-base.
 *
 * <p>Covers {@link Json#parse(String)}, {@link Json#object()},
 * {@link Json#array()}, {@link Json#value(int)}, {@link JsonValue} type
 * hierarchy, {@link WriterConfig#PRETTY_PRINT}, and {@link PrettyPrint}.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/json.html")
public class JsonPage extends JuxComponent {

    /** Whether pretty-print mode is active. */
    private boolean prettyPrint = true;

    @Override
    protected void onMount(Element root, Document document) {

        // ── Parse Demo ──
        document.byId("json-parse-btn").addEventHandler(MouseEvent.CLICK, e -> {
            String input = document.byId("json-parse-input").evaluate("el.value");
            parseAndDisplay(document, input);
        });

        // Load a default sample on mount
        parseAndDisplay(document, getDefaultSample());

        // ── Build Demo ──
        document.byId("json-build-btn").addEventHandler(MouseEvent.CLICK, e -> {
            buildAndDisplay(document);
        });

        // Run initial build on mount
        buildAndDisplay(document);

        // ── Pretty-print toggle ──
        updatePrettyToggle(document);
        document.byId("json-pretty-toggle").addEventHandler(MouseEvent.CLICK, e -> {
            prettyPrint = !prettyPrint;
            updatePrettyToggle(document);
            // Re-render both outputs with new formatting
            String parseInput = document.byId("json-parse-input").evaluate("el.value");
            if (parseInput != null && !parseInput.isBlank()) {
                parseAndDisplay(document, parseInput);
            }
            buildAndDisplay(document);
        });

        // ── Load sample buttons ──
        document.byId("json-sample-object").addEventHandler(MouseEvent.CLICK, e -> {
            String sample = getDefaultSample();
            document.byId("json-parse-input").evaluate("el.value = " + jsString(sample));
            parseAndDisplay(document, sample);
        });

        document.byId("json-sample-array").addEventHandler(MouseEvent.CLICK, e -> {
            String sample = "[1, \"two\", true, null, {\"nested\": [3.14]}]";
            document.byId("json-parse-input").evaluate("el.value = " + jsString(sample));
            parseAndDisplay(document, sample);
        });

        document.byId("json-sample-mixed").addEventHandler(MouseEvent.CLICK, e -> {
            String sample = "{\"users\":[{\"name\":\"Alice\",\"age\":30,\"active\":true},"
                    + "{\"name\":\"Bob\",\"age\":25,\"active\":false}],\"count\":2}";
            document.byId("json-parse-input").evaluate("el.value = " + jsString(sample));
            parseAndDisplay(document, sample);
        });
    }

    /**
     * Parses the given JSON string and updates the display.
     *
     * @param document the document
     * @param input    the raw JSON string
     */
    private void parseAndDisplay(Document document, String input) {
        if (input == null || input.isBlank()) {
            document.byId("json-parse-output").setInnerText("(empty input)");
            document.byId("json-parse-type").setInnerText("--");
            return;
        }

        try {
            JsonValue parsed = Json.parse(input);

            // Determine the type
            String type = detectType(parsed);
            document.byId("json-parse-type").setInnerText(type);

            // Format output
            WriterConfig config = prettyPrint ? WriterConfig.PRETTY_PRINT : WriterConfig.MINIMAL;
            String output = parsed.toString(config);
            document.byId("json-parse-output").setInnerText(output);
            document.byId("json-parse-error").setInnerHtml("");

            // Show structure info
            document.byId("json-parse-info").setInnerHtml(buildStructureInfo(document, parsed));

        } catch (Exception ex) {
            document.byId("json-parse-output").setInnerText("");
            document.byId("json-parse-type").setInnerText("ERROR");
            document.byId("json-parse-error").setInnerHtml(
                document.create("span").className("text-red-400", "text-xs").text(ex.getMessage() != null ? ex.getMessage() : "null")
            );
            document.byId("json-parse-info").setInnerHtml("");
        }
    }

    /**
     * Builds a JSON object programmatically and displays it.
     *
     * @param document the document
     */
    private void buildAndDisplay(Document document) {
        // Build a sample object using the fluent API
        JsonObject obj = Json.object()
                .add("name", "Jux Toolkit")
                .add("version", 1)
                .add("stable", true)
                .add("modules", Json.array("jux-base", "jux-core", "jux-dom", "jux-ui", "jux-net"))
                .add("config", Json.object()
                        .add("jdk", 25)
                        .add("gradle", 9.0)
                        .add("panama", true))
                .add("nullable", Json.NULL);

        WriterConfig config = prettyPrint ? WriterConfig.PRETTY_PRINT : WriterConfig.MINIMAL;
        document.byId("json-build-output").setInnerText(obj.toString(config));

        // Also show the array factory demo
        JsonArray nums = Json.array(1, 2, 3, 4, 5);
        JsonArray strs = Json.array("alpha", "beta", "gamma");
        JsonArray bools = Json.array(true, false, true);

        StringBuilder sb = new StringBuilder();
        sb.append("Json.array(1,2,3,4,5)       = ").append(nums.toString(config)).append("\n");
        sb.append("Json.array(\"alpha\",...) = ").append(strs.toString(config)).append("\n");
        sb.append("Json.array(true,false,true)  = ").append(bools.toString(config));

        document.byId("json-factory-output").setInnerText(sb.toString());
    }

    /**
     * Detects and returns the JSON value type as a human-readable string.
     */
    private String detectType(JsonValue value) {
        if (value.isObject()) return "JsonObject (" + value.asObject().size() + " members)";
        if (value.isArray()) return "JsonArray (" + value.asArray().size() + " elements)";
        if (value.isString()) return "JsonString";
        if (value.isNumber()) return "JsonNumber";
        if (value.isTrue()) return "JsonLiteral (true)";
        if (value.isFalse()) return "JsonLiteral (false)";
        if (value.isNull()) return "JsonLiteral (null)";
        return "Unknown";
    }

    /**
     * Builds a brief structure info summary for a parsed value.
     */
    private Element buildStructureInfo(Document document, JsonValue value) {
        Element container = document.create("span");
        if (value.isObject()) {
            JsonObject obj = value.asObject();
            container.addChild(document.create("span").className("text-gray-500").text("Keys:"));
            container.addChild(document.create("span").text(" "));
            boolean first = true;
            for (JsonObject.Member member : obj) {
                if (!first) container.addChild(document.create("span").text(", "));
                container.addChild(document.create("span").className("text-cyan-400").text(member.getName()));
                container.addChild(document.create("span").className("text-gray-600").text(":"));
                container.addChild(document.create("span").className("text-gray-400").text(shortType(member.getValue())));
                first = false;
            }
        } else if (value.isArray()) {
            JsonArray arr = value.asArray();
            container.addChild(document.create("span").className("text-gray-500").text("Elements:"));
            container.addChild(document.create("span").text(" "));
            int max = Math.min(arr.size(), 8);
            for (int i = 0; i < max; i++) {
                if (i > 0) container.addChild(document.create("span").text(", "));
                container.addChild(document.create("span").className("text-gray-400").text(shortType(arr.get(i))));
            }
            if (arr.size() > max) {
                container.addChild(document.create("span").text(", "));
                container.addChild(document.create("span").className("text-gray-600").text("... +(" + (arr.size() - max) + " more)"));
            }
        } else {
            container.addChild(document.create("span").className("text-gray-500").text("Primitive value"));
        }
        return container;
    }

    /**
     * Returns a short type label for a JsonValue.
     */
    private String shortType(JsonValue val) {
        if (val.isObject()) return "obj";
        if (val.isArray()) return "arr";
        if (val.isString()) return "str";
        if (val.isNumber()) return "num";
        if (val.isBoolean()) return "bool";
        if (val.isNull()) return "null";
        return "?";
    }

    /**
     * Updates the pretty-print toggle button display.
     */
    private void updatePrettyToggle(Document document) {
        if (prettyPrint) {
            document.byId("json-pretty-toggle")
                    .setInnerText("Pretty: ON")
                    .removeClass("jux-btn").addClass("jux-btn").addClass("jux-btn-accent");
        } else {
            document.byId("json-pretty-toggle")
                    .setInnerText("Pretty: OFF")
                    .removeClass("jux-btn-accent").addClass("jux-btn");
        }
    }

    /**
     * Returns the default JSON sample for the parse demo.
     */
    private String getDefaultSample() {
        return "{\"name\":\"Jux Toolkit\",\"version\":1,\"modules\":[\"base\",\"core\",\"dom\",\"ui\",\"net\"],\"stable\":true}";
    }

    /**
     * Wraps a Java string as a JS string literal for use in evaluate().
     */
    private String jsString(String value) {
        return "'" + value.replace("\\", "\\\\").replace("'", "\\'") + "'";
    }

}
