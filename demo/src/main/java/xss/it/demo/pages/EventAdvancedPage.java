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
import xss.it.jux.dom.event.DomEvent;
import xss.it.jux.dom.event.EventRegistration;
import xss.it.jux.dom.event.MouseEvent;

/**
 * Demonstrates advanced event system features: handler removal via
 * {@link EventRegistration#remove()}, event consumption via
 * {@link xss.it.jux.dom.event.Event#consume()}, the difference between
 * {@code addEventFilter} (capture phase) and {@code addEventHandler}
 * (bubble phase), and the {@link xss.it.jux.dom.event.EventType} hierarchy.
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/event-advanced.html")
public class EventAdvancedPage extends JuxComponent {

    /** The current click registration for the remove-handler demo. */
    private EventRegistration clickRegistration;

    /** Whether consume mode is active. */
    private boolean consumeEnabled = false;

    /** Running counter for demo log. */
    private int logCount = 0;

    @Override
    protected void onMount(Element root, Document document) {

        // ================================================================
        // DEMO 1: EventRegistration.remove()
        // ================================================================
        Element removeBtn    = document.byId("ea-remove-target");
        Element removeLog    = document.byId("ea-remove-log");
        Element toggleBtn    = document.byId("ea-remove-toggle");
        Element statusEl     = document.byId("ea-remove-status");

        // Start with the handler registered
        registerClickHandler(document, removeBtn, removeLog, statusEl);

        toggleBtn.addEventHandler(MouseEvent.CLICK, e -> {
            if (clickRegistration != null) {
                // Handler is active -> remove it
                clickRegistration.remove();
                clickRegistration = null;
                statusEl.setInnerText("REMOVED");
                statusEl.addClass("text-pink-400").removeClass("text-emerald-400");
                toggleBtn.setInnerText("Re-register Handler");
                appendDemoLog(removeLog, "Handler removed via registration.remove()");
            } else {
                // Handler is removed -> re-register
                registerClickHandler(document, removeBtn, removeLog, statusEl);
                toggleBtn.setInnerText("Remove Handler");
                appendDemoLog(removeLog, "Handler re-registered");
            }
        });

        // ================================================================
        // DEMO 2: event.consume()
        // ================================================================
        Element consumeToggle = document.byId("ea-consume-toggle");
        Element parentDiv     = document.byId("ea-consume-parent");
        Element childDiv      = document.byId("ea-consume-child");
        Element consumeLog    = document.byId("ea-consume-log");
        Element consumeStatus = document.byId("ea-consume-status");

        // Parent click handler
        parentDiv.addEventHandler(MouseEvent.CLICK, e -> {
            appendDemoLog(consumeLog, "PARENT handler fired");
        });

        // Child click handler - conditionally consumes
        childDiv.addEventHandler(MouseEvent.CLICK, e -> {
            appendDemoLog(consumeLog, "CHILD handler fired");
            if (consumeEnabled) {
                e.consume();
                appendDemoLog(consumeLog, "  -> event.consume() called! Parent will NOT fire.");
            }
        });

        // Toggle consume behavior
        consumeToggle.addEventHandler(MouseEvent.CLICK, e -> {
            consumeEnabled = !consumeEnabled;
            if (consumeEnabled) {
                consumeStatus.setInnerText("ON");
                consumeStatus.addClass("text-emerald-400").removeClass("text-gray-600");
                consumeToggle.setInnerText("Disable Consume");
            } else {
                consumeStatus.setInnerText("OFF");
                consumeStatus.removeClass("text-emerald-400").addClass("text-gray-600");
                consumeToggle.setInnerText("Enable Consume");
            }
        });

        // ================================================================
        // DEMO 3: addEventFilter vs addEventHandler
        // ================================================================
        Element filterParent = document.byId("ea-filter-parent");
        Element filterChild  = document.byId("ea-filter-child");
        Element filterLog    = document.byId("ea-filter-log");

        // Event FILTER on parent (capture phase - fires FIRST)
        filterParent.addEventFilter(MouseEvent.CLICK, e -> {
            appendDemoLog(filterLog, "1. Parent FILTER (capture phase)");
        });

        // Event HANDLER on child (bubble phase)
        filterChild.addEventHandler(MouseEvent.CLICK, e -> {
            appendDemoLog(filterLog, "2. Child HANDLER (bubble phase)");
        });

        // Event HANDLER on parent (bubble phase - fires LAST)
        filterParent.addEventHandler(MouseEvent.CLICK, e -> {
            appendDemoLog(filterLog, "3. Parent HANDLER (bubble phase)");
        });

        // Filter on child (capture phase)
        filterChild.addEventFilter(MouseEvent.CLICK, e -> {
            appendDemoLog(filterLog, "1.5 Child FILTER (capture phase)");
        });

        // ================================================================
        // DEMO 4: EventType hierarchy (visual only, wired in HTML)
        // ================================================================
        // The hierarchy tree is rendered statically in the HTML.
        // We add a catch-all handler to demonstrate hierarchical matching.
        Element hierarchyZone = document.byId("ea-hierarchy-zone");
        Element hierarchyLog  = document.byId("ea-hierarchy-log");

        // Register on DomEvent.ANY to catch ALL DOM events
        hierarchyZone.addEventHandler(DomEvent.ANY, e -> {
            appendDemoLog(hierarchyLog,
                    "DomEvent.ANY caught: " + e.getEventType().getName());
        });

        // Register specifically on MouseEvent.ANY
        hierarchyZone.addEventHandler(MouseEvent.ANY, e -> {
            appendDemoLog(hierarchyLog,
                    "MouseEvent.ANY caught: " + e.getEventType().getName());
        });

        // Register specifically on CLICK
        hierarchyZone.addEventHandler(MouseEvent.CLICK, e -> {
            appendDemoLog(hierarchyLog,
                    "MouseEvent.CLICK caught specifically");
        });

        // -- Clear buttons --
        document.byId("ea-clear-remove-log").addEventHandler(MouseEvent.CLICK,
                e -> { removeLog.setInnerHtml(""); logCount = 0; });
        document.byId("ea-clear-consume-log").addEventHandler(MouseEvent.CLICK,
                e -> { consumeLog.setInnerHtml(""); logCount = 0; });
        document.byId("ea-clear-filter-log").addEventHandler(MouseEvent.CLICK,
                e -> { filterLog.setInnerHtml(""); logCount = 0; });
        document.byId("ea-clear-hierarchy-log").addEventHandler(MouseEvent.CLICK,
                e -> { hierarchyLog.setInnerHtml(""); logCount = 0; });
    }

    /**
     * Registers the click handler for the remove-handler demo.
     */
    private void registerClickHandler(Document document, Element target,
                                      Element logArea, Element statusEl) {
        clickRegistration = target.addEventHandler(MouseEvent.CLICK, e -> {
            appendDemoLog(logArea, "Click handler fired! (x="
                    + String.format("%.0f", e.getClientX()) + ")");
        });
        statusEl.setInnerText("ACTIVE");
        statusEl.removeClass("text-pink-400").addClass("text-emerald-400");
    }

    /**
     * Appends a timestamped entry to a demo log area.
     */
    private void appendDemoLog(Element logArea, String message) {
        document().ifPresent(doc -> {
            logCount++;
            logArea.appendHtml(
                    doc.create("div").className("text-xs py-0.5 flex items-start gap-2").children(
                            doc.create("span").className("text-gray-600 w-6 text-right shrink-0").text(String.valueOf(logCount)),
                            doc.create("span").className("text-gray-300").text(message)
                    )
            );

            // Auto-scroll
            doc.executeScript(
                    "let el=arguments?arguments[0]:null;"
                            + "if(!el){el=document.querySelector('[id=\"" + logArea.getId() + "\"]');}"
                            + "if(el)el.scrollTop=9999999;"
            );
        });
    }
}
