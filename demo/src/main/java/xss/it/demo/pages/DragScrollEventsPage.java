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
import xss.it.jux.dom.event.DragEvent;
import xss.it.jux.dom.event.MouseEvent;
import xss.it.jux.dom.event.ScrollEvent;

/**
 * Demonstrates {@link DragEvent} (DRAGSTART, DRAG, DRAGEND, DRAGOVER,
 * DRAGENTER, DRAGLEAVE, DROP) and {@link ScrollEvent} (SCROLL).
 *
 * <p>The page features draggable colored items that can be dropped into
 * a target zone, plus a scrollable container that reports scroll
 * position via {@link ScrollEvent}.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/drag-scroll-events.html")
public class DragScrollEventsPage extends JuxComponent {

    /** Maximum log entries. */
    private static final int MAX_LOG_ENTRIES = 80;

    /** Running counter for log entries. */
    private int logCount = 0;

    /** ID of the item currently being dragged, or {@code null}. */
    private volatile String draggingId;

    @Override
    protected void onMount(Element root, Document document) {
        Element logArea  = document.byId("ds-log");
        Element dropZone = document.byId("ds-drop-zone");

        // -- Draggable items --
        String[] dragIds = {"ds-drag-1", "ds-drag-2", "ds-drag-3"};
        for (String dragId : dragIds) {
            Element item = document.byId(dragId);

            item.addEventHandler(DragEvent.DRAGSTART, e -> {
                draggingId = dragId;
                updateDragPanel(document, "DRAGSTART", e);
                appendLog(logArea, "DRAGSTART", dragId, e);
                item.addClass("opacity-50");
            });

            item.addEventHandler(DragEvent.DRAG, e -> {
                // Update coordinates during drag (fired continuously)
                document.byId("ds-drag-x").setInnerText(String.format("%.0f", e.getClientX()));
                document.byId("ds-drag-y").setInnerText(String.format("%.0f", e.getClientY()));
            });

            item.addEventHandler(DragEvent.DRAGEND, e -> {
                updateDragPanel(document, "DRAGEND", e);
                appendLog(logArea, "DRAGEND", dragId, e);
                item.removeClass("opacity-50");
                draggingId = null;
            });
        }

        // -- Drop zone events --
        dropZone.addEventHandler(DragEvent.DRAGENTER, e -> {
            updateDragPanel(document, "DRAGENTER", e);
            appendLog(logArea, "DRAGENTER", "drop-zone", e);
            dropZone.addClass("border-violet-500/60").addClass("bg-violet-500/10");
        });

        dropZone.addEventHandler(DragEvent.DRAGOVER, e -> {
            // Update position while hovering over drop zone
            document.byId("ds-drag-x").setInnerText(String.format("%.0f", e.getClientX()));
            document.byId("ds-drag-y").setInnerText(String.format("%.0f", e.getClientY()));
            document.byId("ds-drag-type").setInnerText("DRAGOVER");
        });

        dropZone.addEventHandler(DragEvent.DRAGLEAVE, e -> {
            updateDragPanel(document, "DRAGLEAVE", e);
            appendLog(logArea, "DRAGLEAVE", "drop-zone", e);
            dropZone.removeClass("border-violet-500/60").removeClass("bg-violet-500/10");
        });

        dropZone.addEventHandler(DragEvent.DROP, e -> {
            updateDragPanel(document, "DROP", e);
            appendLog(logArea, "DROP", "drop-zone", e);
            dropZone.removeClass("border-violet-500/60").removeClass("bg-violet-500/10");

            // Move the dragged item into the drop zone using Java DOM API
            String itemId = draggingId;
            if (itemId != null) {
                moveElement(document, itemId, "ds-drop-zone");
            }

            // Show the dropped data types
            if (!e.getDataTransferTypes().isEmpty()) {
                document.byId("ds-drop-types").setInnerText(
                        String.join(", ", e.getDataTransferTypes())
                );
                // Try to display text/plain data
                String textData = e.getDataTransferData("text/plain");
                if (textData != null) {
                    document.byId("ds-drop-data").setInnerText(textData);
                }
            }

            // Increment drop counter via Java DOM API
            Element counter = document.byId("ds-drop-count");
            String current = counter.getInnerText();
            int count = 0;
            try { count = Integer.parseInt(current); } catch (NumberFormatException _) {}
            counter.setInnerText(String.valueOf(count + 1));
        });

        // -- Scroll event demo --
        Element scrollBox = document.byId("ds-scroll-box");
        scrollBox.addEventHandler(ScrollEvent.SCROLL, e -> {
            document.byId("ds-scrollX").setInnerText(String.format("%.1f", e.getScrollX()));
            document.byId("ds-scrollY").setInnerText(String.format("%.1f", e.getScrollY()));
            document.byId("ds-elScrollTop").setInnerText(String.format("%.1f", e.getElementScrollTop()));
            document.byId("ds-elScrollLeft").setInnerText(String.format("%.1f", e.getElementScrollLeft()));

            // Update scroll progress bar via Java DOM API
            String pct = scrollBox.evaluate(
                    "String(el.scrollTop / (el.scrollHeight - el.clientHeight) * 100)"
            );
            document.byId("ds-scroll-progress").setStyle("width", pct + "%");
        });

        // -- Clear log --
        document.byId("ds-clear-log").addEventHandler(MouseEvent.CLICK, e -> {
            logArea.setInnerHtml("");
            logCount = 0;
        });

        // -- Reset drop zone: move items back to their original container --
        document.byId("ds-reset-drop").addEventHandler(MouseEvent.CLICK, e -> {
            document.byId("ds-drop-count").setInnerText("0");
            document.byId("ds-drop-types").setInnerText("--");
            document.byId("ds-drop-data").setInnerText("--");

            // Move all items back to the original container using Java DOM API
            for (String id : dragIds) {
                moveElement(document, id, "ds-drag-container");
            }
        });
    }

    /**
     * Updates the drag data panel with the current event info.
     */
    private void updateDragPanel(Document document, String typeName, DragEvent e) {
        document.byId("ds-drag-type").setInnerText(typeName);
        document.byId("ds-drag-x").setInnerText(String.format("%.0f", e.getClientX()));
        document.byId("ds-drag-y").setInnerText(String.format("%.0f", e.getClientY()));

        if (!e.getDataTransferTypes().isEmpty()) {
            document.byId("ds-transfer-types").setInnerText(
                    String.join(", ", e.getDataTransferTypes())
            );
        }
    }

    /**
     * Appends a drag event log entry.
     */
    private void appendLog(Element logArea, String typeName, String target, DragEvent e) {
        logCount++;
        String color = switch (typeName) {
            case "DRAGSTART" -> "text-violet-400";
            case "DRAG" -> "text-gray-400";
            case "DRAGEND" -> "text-violet-400";
            case "DRAGENTER" -> "text-emerald-400";
            case "DRAGOVER" -> "text-emerald-300";
            case "DRAGLEAVE" -> "text-pink-400";
            case "DROP" -> "text-amber-400";
            default -> "text-gray-400";
        };
        document().ifPresent(doc -> {
            logArea.appendHtml(
                    doc.create("div").className("flex items-center gap-2 text-xs py-0.5").children(
                            doc.create("span").className("text-gray-600 w-8 text-right").text(String.valueOf(logCount)),
                            doc.create("span").className("font-mono font-semibold " + color + " w-24").text(typeName),
                            doc.create("span").className("text-gray-500").text(target),
                            doc.create("span").className("text-gray-600").text(String.format("(%.0f, %.0f)", e.getClientX(), e.getClientY()))
                    )
            );
            trimAndScroll(doc, "ds-log");
        });
    }

    /**
     * Moves a DOM element (by ID) into a new parent container (by ID).
     * Uses {@link Element#evaluate(String)} to perform the reparenting
     * entirely from Java control flow.
     *
     * @param document the active document
     * @param childId  the ID of the element to move
     * @param parentId the ID of the target parent container
     */
    private void moveElement(Document document, String childId, String parentId) {
        document.byId(parentId).evaluate(
                "(function(p){var c=document.getElementById('"
                        + childId + "');if(c)p.appendChild(c);})(el)"
        );
    }

    /**
     * Trims old log entries and scrolls to the bottom.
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
}
