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
import xss.it.jux.dom.event.EventRegistration;
import xss.it.jux.dom.event.MouseEvent;

/**
 * Demonstrates all eight {@link MouseEvent} types and their properties.
 *
 * <p>The page is split into an interactive event zone on the left and a
 * real-time data panel plus chronological event log on the right. Moving,
 * clicking, and right-clicking inside the zone updates the data panel
 * with coordinates, button state, and modifier keys.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/mouse-events.html")
public class MouseEventsPage extends JuxComponent {

    /** Maximum number of entries to keep in the event log. */
    private static final int MAX_LOG_ENTRIES = 80;

    /** Running counter for log entries. */
    private int logCount = 0;

    @Override
    protected void onMount(Element root, Document document) {
        Element eventZone = document.byId("me-zone");
        Element logArea   = document.byId("me-log");

        // -- Register all eight mouse event types on the zone --

        eventZone.addEventHandler(MouseEvent.CLICK, e -> {
            updateDataPanel(document, "CLICK", e);
            appendLog(logArea, "CLICK", e);
        });

        eventZone.addEventHandler(MouseEvent.DBLCLICK, e -> {
            updateDataPanel(document, "DBLCLICK", e);
            appendLog(logArea, "DBLCLICK", e);
        });

        eventZone.addEventHandler(MouseEvent.MOUSEDOWN, e -> {
            updateDataPanel(document, "MOUSEDOWN", e);
            appendLog(logArea, "MOUSEDOWN", e);
            // Visual feedback: briefly highlight the zone
            eventZone.addClass("ring-2").addClass("ring-violet-500/50");
        });

        eventZone.addEventHandler(MouseEvent.MOUSEUP, e -> {
            updateDataPanel(document, "MOUSEUP", e);
            appendLog(logArea, "MOUSEUP", e);
            eventZone.removeClass("ring-2").removeClass("ring-violet-500/50");
        });

        eventZone.addEventHandler(MouseEvent.MOUSEMOVE, e -> {
            // Update data panel on every move (coordinates change)
            updateDataPanel(document, "MOUSEMOVE", e);
            // Update the crosshair indicator position
            document.byId("me-crosshair-x").setInnerText(String.format("%.0f", e.getOffsetX()));
            document.byId("me-crosshair-y").setInnerText(String.format("%.0f", e.getOffsetY()));
        });

        eventZone.addEventHandler(MouseEvent.MOUSEENTER, e -> {
            updateDataPanel(document, "MOUSEENTER", e);
            appendLog(logArea, "MOUSEENTER", e);
            eventZone.addClass("border-violet-500/60");
            document.byId("me-inside").setInnerText("true");
        });

        eventZone.addEventHandler(MouseEvent.MOUSELEAVE, e -> {
            updateDataPanel(document, "MOUSELEAVE", e);
            appendLog(logArea, "MOUSELEAVE", e);
            eventZone.removeClass("border-violet-500/60");
            document.byId("me-inside").setInnerText("false");
        });

        eventZone.addEventHandler(MouseEvent.CONTEXTMENU, e -> {
            updateDataPanel(document, "CONTEXTMENU", e);
            appendLog(logArea, "CONTEXTMENU", e);
        });

        // -- Clear log button --
        document.byId("me-clear-log").addEventHandler(MouseEvent.CLICK, e -> {
            logArea.setInnerHtml("");
            logCount = 0;
        });
    }

    /**
     * Updates the real-time data panel with the latest event details.
     *
     * @param document  the document
     * @param typeName  the event type name displayed
     * @param e         the mouse event
     */
    private void updateDataPanel(Document document, String typeName, MouseEvent e) {
        document.byId("me-type").setInnerText(typeName);
        document.byId("me-clientX").setInnerText(String.format("%.1f", e.getClientX()));
        document.byId("me-clientY").setInnerText(String.format("%.1f", e.getClientY()));
        document.byId("me-offsetX").setInnerText(String.format("%.1f", e.getOffsetX()));
        document.byId("me-offsetY").setInnerText(String.format("%.1f", e.getOffsetY()));
        document.byId("me-pageX").setInnerText(String.format("%.1f", e.getPageX()));
        document.byId("me-pageY").setInnerText(String.format("%.1f", e.getPageY()));
        document.byId("me-button").setInnerText(buttonName(e.getButton()));
        document.byId("me-buttons").setInnerText(String.valueOf(e.getButtons()));

        // Modifier key indicators
        setModifier(document, "me-ctrl", e.isCtrlKey());
        setModifier(document, "me-shift", e.isShiftKey());
        setModifier(document, "me-alt", e.isAltKey());
        setModifier(document, "me-meta", e.isMetaKey());
    }

    /**
     * Appends a new entry to the event log area.
     *
     * @param logArea  the log container element
     * @param typeName the event type name
     * @param e        the mouse event
     */
    private void appendLog(Element logArea, String typeName, MouseEvent e) {
        logCount++;
        document().ifPresent(doc -> {
            logArea.appendHtml(
                    doc.create("div").className("flex items-center gap-2 text-xs py-0.5").children(
                            doc.create("span").className("text-gray-600 w-8 text-right").text(String.valueOf(logCount)),
                            doc.create("span").className("font-mono font-semibold text-violet-400 w-28").text(typeName),
                            doc.create("span").className("text-gray-400").text(String.format("(%.0f, %.0f)", e.getClientX(), e.getClientY())),
                            doc.create("span").className("text-gray-600").text("btn=" + buttonName(e.getButton())),
                            modifierSpans(doc, e)
                    )
            );

            // Trim old entries to keep log manageable
            if (logCount > MAX_LOG_ENTRIES) {
                doc.executeScript(
                        "let log=document.getElementById('me-log');"
                                + "while(log.children.length>" + MAX_LOG_ENTRIES + ")log.removeChild(log.firstChild);"
                );
            }

            // Auto-scroll to bottom
            doc.executeScript("document.getElementById('me-log').scrollTop=9999999;");
        });
    }

    /**
     * Toggles a modifier-key badge between active (highlighted) and inactive.
     */
    private void setModifier(Document document, String id, boolean active) {
        Element el = document.byId(id);
        if (active) {
            el.addClass("bg-violet-500/30").addClass("text-violet-300")
                    .removeClass("bg-gray-800").removeClass("text-gray-600");
        } else {
            el.removeClass("bg-violet-500/30").removeClass("text-violet-300")
                    .addClass("bg-gray-800").addClass("text-gray-600");
        }
    }

    /**
     * Returns a human-readable name for the given mouse button code.
     */
    private static String buttonName(int button) {
        return switch (button) {
            case 0 -> "Left(0)";
            case 1 -> "Middle(1)";
            case 2 -> "Right(2)";
            case 3 -> "Back(3)";
            case 4 -> "Forward(4)";
            default -> String.valueOf(button);
        };
    }

    /**
     * Builds a modifier badges container element for the log.
     *
     * @param e the mouse event
     * @return an element containing modifier badge spans
     */
    private Element modifierSpans(Document doc, MouseEvent e) {
        java.util.List<Element> badges = new java.util.ArrayList<>();
        if (e.isCtrlKey()) badges.add(doc.create("span").className("text-cyan-400 text-[10px]").text("Ctrl"));
        if (e.isShiftKey()) badges.add(doc.create("span").className("text-amber-400 text-[10px]").text("Shift"));
        if (e.isAltKey()) badges.add(doc.create("span").className("text-emerald-400 text-[10px]").text("Alt"));
        if (e.isMetaKey()) badges.add(doc.create("span").className("text-pink-400 text-[10px]").text("Meta"));
        return doc.create("span").children(badges.toArray(Element[]::new));
    }

}
