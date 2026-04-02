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
import xss.it.jux.dom.event.FocusEvent;
import xss.it.jux.dom.event.InputEvent;
import xss.it.jux.dom.event.MouseEvent;

/**
 * Demonstrates {@link InputEvent} (INPUT, CHANGE) and
 * {@link FocusEvent} (FOCUS, BLUR, FOCUSIN, FOCUSOUT).
 *
 * <p>Multiple input fields and a select dropdown show the difference
 * between real-time INPUT events and committed CHANGE events, as well
 * as the difference between non-bubbling FOCUS/BLUR and bubbling
 * FOCUSIN/FOCUSOUT. A visual focus tracker highlights the currently
 * focused element.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/input-focus-events.html")
public class InputFocusEventsPage extends JuxComponent {

    /** Maximum log entries. */
    private static final int MAX_LOG_ENTRIES = 80;

    /** Running counter for log entries. */
    private int logCount = 0;

    @Override
    protected void onMount(Element root, Document document) {
        Element logArea = document.byId("if-log");

        // -- InputEvent demos on each field --
        String[] inputIds = {"if-text", "if-email", "if-number"};
        for (String inputId : inputIds) {
            Element field = document.byId(inputId);

            // INPUT fires on every keystroke
            field.addEventHandler(InputEvent.INPUT, e -> {
                document.byId("if-input-value").setInnerText(e.getValue() != null ? e.getValue() : "");
                document.byId("if-input-type").setInnerText("INPUT");
                document.byId("if-input-type")
                        .addClass("text-cyan-400").removeClass("text-amber-400");
                appendLog(logArea, "INPUT", inputId, e.getValue());
            });

            // CHANGE fires when the field loses focus after value changed
            field.addEventHandler(InputEvent.CHANGE, e -> {
                document.byId("if-change-value").setInnerText(e.getValue() != null ? e.getValue() : "");
                document.byId("if-input-type").setInnerText("CHANGE");
                document.byId("if-input-type")
                        .removeClass("text-cyan-400").addClass("text-amber-400");
                appendLog(logArea, "CHANGE", inputId, e.getValue());
            });
        }

        // -- Select dropdown --
        Element select = document.byId("if-select");
        select.addEventHandler(InputEvent.CHANGE, e -> {
            document.byId("if-change-value").setInnerText(e.getValue() != null ? e.getValue() : "");
            document.byId("if-input-type").setInnerText("CHANGE");
            appendLog(logArea, "CHANGE", "if-select", e.getValue());
        });

        // -- FocusEvent demos --
        // Register on each individual field for FOCUS/BLUR (non-bubbling)
        String[] allFields = {"if-text", "if-email", "if-number", "if-select", "if-textarea"};
        for (String fieldId : allFields) {
            Element field = document.byId(fieldId);

            field.addEventHandler(FocusEvent.FOCUS, e -> {
                document.byId("if-focused-id").setInnerText(fieldId);
                document.byId("if-focus-type").setInnerText("FOCUS (non-bubbling)");
                highlightFocused(document, fieldId, allFields);
                appendFocusLog(logArea, "FOCUS", fieldId, e.getRelatedTargetSelector());
            });

            field.addEventHandler(FocusEvent.BLUR, e -> {
                document.byId("if-focus-type").setInnerText("BLUR (non-bubbling)");
                appendFocusLog(logArea, "BLUR", fieldId, e.getRelatedTargetSelector());
            });
        }

        // Register on the container for FOCUSIN/FOCUSOUT (bubbling)
        Element container = document.byId("if-fields-container");

        container.addEventHandler(FocusEvent.FOCUSIN, e -> {
            document.byId("if-bubbling-type").setInnerText("FOCUSIN (bubbles)");
            document.byId("if-bubbling-type")
                    .addClass("text-emerald-400").removeClass("text-pink-400");
            appendFocusLog(logArea, "FOCUSIN", "container", e.getRelatedTargetSelector());
        });

        container.addEventHandler(FocusEvent.FOCUSOUT, e -> {
            document.byId("if-bubbling-type").setInnerText("FOCUSOUT (bubbles)");
            document.byId("if-bubbling-type")
                    .removeClass("text-emerald-400").addClass("text-pink-400");
            appendFocusLog(logArea, "FOCUSOUT", "container", e.getRelatedTargetSelector());
        });

        // -- Textarea for INPUT events --
        Element textarea = document.byId("if-textarea");
        textarea.addEventHandler(InputEvent.INPUT, e -> {
            document.byId("if-input-value").setInnerText(e.getValue() != null ? e.getValue() : "");
            document.byId("if-input-type").setInnerText("INPUT");
            int len = e.getValue() != null ? e.getValue().length() : 0;
            document.byId("if-char-count").setInnerText(String.valueOf(len));
            appendLog(logArea, "INPUT", "if-textarea", truncate(e.getValue(), 30));
        });

        // -- Clear log --
        document.byId("if-clear-log").addEventHandler(MouseEvent.CLICK, e -> {
            logArea.setInnerHtml("");
            logCount = 0;
        });
    }

    /**
     * Highlights the currently focused field by applying a ring style.
     */
    private void highlightFocused(Document document, String activeId, String[] allIds) {
        for (String id : allIds) {
            Element el = document.byId(id);
            if (id.equals(activeId)) {
                el.addClass("ring-2").addClass("ring-violet-500/50");
            } else {
                el.removeClass("ring-2").removeClass("ring-violet-500/50");
            }
        }
    }

    /**
     * Appends an input event log entry.
     */
    private void appendLog(Element logArea, String typeName, String fieldId, String value) {
        document().ifPresent(doc -> {
            logCount++;
            String color = "INPUT".equals(typeName) ? "text-cyan-400" : "text-amber-400";
            String displayVal = value != null ? truncate(value, 40) : "";
            logArea.appendHtml(
                    doc.create("div").className("flex items-center gap-2 text-xs py-0.5").children(
                            doc.create("span").className("text-gray-600 w-8 text-right").text(String.valueOf(logCount)),
                            doc.create("span").className("font-mono font-semibold " + color + " w-16").text(typeName),
                            doc.create("span").className("text-gray-500").text(fieldId),
                            doc.create("span").className("text-gray-400 truncate").text("\"" + displayVal + "\"")
                    )
            );
            trimAndScroll(doc, "if-log");
        });
    }

    /**
     * Appends a focus event log entry.
     */
    private void appendFocusLog(Element logArea, String typeName, String target, String related) {
        document().ifPresent(doc -> {
            logCount++;
            String color = switch (typeName) {
                case "FOCUS" -> "text-emerald-400";
                case "BLUR" -> "text-pink-400";
                case "FOCUSIN" -> "text-emerald-300";
                case "FOCUSOUT" -> "text-pink-300";
                default -> "text-gray-400";
            };
            String relDisplay = related != null && !related.isEmpty() ? related : "none";
            logArea.appendHtml(
                    doc.create("div").className("flex items-center gap-2 text-xs py-0.5").children(
                            doc.create("span").className("text-gray-600 w-8 text-right").text(String.valueOf(logCount)),
                            doc.create("span").className("font-mono font-semibold " + color + " w-20").text(typeName),
                            doc.create("span").className("text-gray-500").text("target=" + target),
                            doc.create("span").className("text-gray-600").text("related=" + relDisplay)
                    )
            );
            trimAndScroll(doc, "if-log");
        });
    }

    /**
     * Trims old entries and scrolls log to bottom.
     */
    private void trimAndScroll(Document doc, String logId) {
        if (logCount > MAX_LOG_ENTRIES) {
            doc.executeScript(
                    "let log=document.getElementById('" + logId + "');"
                            + "while(log.children.length>" + MAX_LOG_ENTRIES + ")log.removeChild(log.firstChild);"
            );
        }
        doc.executeScript("document.getElementById('" + logId + "').scrollTop=9999999;");
    }

    /** Truncates a string to a max length with ellipsis. */
    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
