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

package xss.it.demo.components;

import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.MouseEvent;

import java.util.function.Consumer;

/**
 * Sidebar navigation component for the Showcase app.
 *
 * <p>Displays collapsible module sections with navigation items.
 * Clicking a nav item triggers the {@link #onNavigate} callback
 * and visually highlights the active item.</p>
 *
 * <p><b>Threading note:</b> {@code onMount} runs during event dispatch.
 * Only fire-and-forget DOM writes (addClass, removeClass, setStyle, etc.)
 * are safe here. Synchronous DOM reads (exists, hasClass, getAttribute,
 * forEach, evaluate) will deadlock.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "components/sidebar.html")
public class ShowcaseSidebar extends JuxComponent {

    /** All page IDs for navigation. */
    private static final String[] ALL_PAGES = {
            "welcome",
            "properties", "bindings", "collections", "json",
            "platform", "i18n",
            "document", "element", "typed-elements", "storage-console",
            "transaction", "component",
            "mouse-events", "key-events", "input-focus-events",
            "drag-scroll-events", "event-advanced",
            "window-props", "window-events", "custom-chrome", "ipc", "messaging", "databind", "devtools",
            "dialogs", "multi-window", "context-menu", "tray", "notification", "plugin",
            "interceptors", "network-events", "network-utils",
            "robot"
    };

    /** Section IDs used in data-section attributes. */
    private static final String[] SECTIONS = {
            "overview", "base", "core", "dom", "events", "ui", "net", "robot"
    };

    /** Callback when a page is selected. */
    private Consumer<String> onNavigate;

    /** Tracks collapsed state per section (avoids DOM reads). */
    private final boolean[] sectionCollapsed = new boolean[SECTIONS.length];

    /**
     * Sets the navigation callback.
     *
     * @param onNavigate callback receiving the page ID
     */
    public void setOnNavigate(Consumer<String> onNavigate) {
        this.onNavigate = onNavigate;
    }

    @Override
    protected void onMount(Element root, Document document) {
        // Register click handlers on all nav items (write-only — no DOM reads)
        for (String page : ALL_PAGES) {
            document.byId("nav-" + page).addEventHandler(MouseEvent.CLICK, e -> {
                setActive(document, page);
                if (onNavigate != null) onNavigate.accept(page);
            });
        }

        // Section toggle (collapse/expand) — track state in Java to avoid reads
        for (int i = 0; i < SECTIONS.length; i++) {
            final int idx = i;
            final String section = SECTIONS[i];
            document.querySelector("[data-section='" + section + "']")
                    .addEventHandler(MouseEvent.CLICK, e -> toggleSection(document, idx, section));
        }

        // Default: all sections expanded — set arrow rotation (write-only)
        for (String section : SECTIONS) {
            document.querySelector("[data-section='" + section + "'] .section-arrow")
                    .setStyle("transform", "rotate(90deg)");
        }

        // Set welcome as active by default
        setActive(document, "welcome");
    }

    /**
     * Toggles a section's collapsed state. Uses Java-side tracking
     * to avoid synchronous DOM reads (hasClass).
     */
    private void toggleSection(Document document, int idx, String section) {
        sectionCollapsed[idx] = !sectionCollapsed[idx];
        Element items = document.querySelector("[data-section-items='" + section + "']");
        Element arrow = document.querySelector("[data-section='" + section + "'] .section-arrow");

        if (sectionCollapsed[idx]) {
            items.addClass("collapsed");
            arrow.setStyle("transform", "rotate(0deg)");
        } else {
            items.removeClass("collapsed");
            arrow.setStyle("transform", "rotate(90deg)");
        }
    }

    /**
     * Highlights the active nav item and removes highlight from others.
     * Uses only write operations (addClass/removeClass) — no DOM reads.
     */
    private void setActive(Document document, String activePage) {
        // Remove active from all nav items
        document.select(".nav-item").removeClass("active");
        // Add active to the selected one
        document.byId("nav-" + activePage).addClass("active");
    }
}
