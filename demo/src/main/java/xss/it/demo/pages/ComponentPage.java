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
 * Component lifecycle demo page for the Showcase.
 *
 * <p>Demonstrates the {@link JuxComponent} lifecycle: mounting via
 * {@code document.setContent()}, unmounting via {@code document.clearContent()},
 * the {@code isMounted()}/{@code getRoot()}/{@code getDocument()} accessors,
 * and swapping components between mount slots.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/component.html")
public class ComponentPage extends JuxComponent {

    /** Reference to mini component A mounted in slot 1. */
    private MiniComponentA compA;

    /** Reference to mini component B mounted in slot 2. */
    private MiniComponentB compB;

    @Override
    protected void onMount(Element root, Document document) {
        // ── Mount Component A into Slot 1 ────────────────────────────────
        document.byId("btn-mount-a").addEventHandler(MouseEvent.CLICK, e -> {
            compA = new MiniComponentA();
            document.setContent("comp-slot-1", compA);
            log(document, "Mounted Component A into Slot 1");
            refreshStatus(document);
        });

        // ── Mount Component B into Slot 2 ────────────────────────────────
        document.byId("btn-mount-b").addEventHandler(MouseEvent.CLICK, e -> {
            compB = new MiniComponentB();
            document.setContent("comp-slot-2", compB);
            log(document, "Mounted Component B into Slot 2");
            refreshStatus(document);
        });

        // ── Unmount Slot 1 ───────────────────────────────────────────────
        document.byId("btn-unmount-1").addEventHandler(MouseEvent.CLICK, e -> {
            document.clearContent("comp-slot-1");
            log(document, "Cleared Slot 1 (clearContent)");
            if (compA != null) {
                log(document, "Component A isMounted() => " + compA.isMounted());
            }
            refreshStatus(document);
        });

        // ── Unmount Slot 2 ───────────────────────────────────────────────
        document.byId("btn-unmount-2").addEventHandler(MouseEvent.CLICK, e -> {
            document.clearContent("comp-slot-2");
            log(document, "Cleared Slot 2 (clearContent)");
            if (compB != null) {
                log(document, "Component B isMounted() => " + compB.isMounted());
            }
            refreshStatus(document);
        });

        // ── Swap: Move A to Slot 2, B to Slot 1 ─────────────────────────
        document.byId("btn-swap").addEventHandler(MouseEvent.CLICK, e -> {
            // Create fresh instances since components can only be in one slot
            MiniComponentA newA = new MiniComponentA();
            MiniComponentB newB = new MiniComponentB();
            document.setContent("comp-slot-1", newB);
            document.setContent("comp-slot-2", newA);
            compA = newA;
            compB = newB;
            log(document, "Swapped: Component B in Slot 1, Component A in Slot 2");
            refreshStatus(document);
        });

        // ── Replace Slot 1 with B ────────────────────────────────────────
        document.byId("btn-replace-1").addEventHandler(MouseEvent.CLICK, e -> {
            compB = new MiniComponentB();
            document.setContent("comp-slot-1", compB);
            log(document, "Replaced Slot 1 content with Component B (auto-unmounts previous)");
            refreshStatus(document);
        });

        // ── Check isMounted ──────────────────────────────────────────────
        document.byId("btn-check-mounted").addEventHandler(MouseEvent.CLICK, e -> {
            boolean aMounted = compA != null && compA.isMounted();
            boolean bMounted = compB != null && compB.isMounted();
            log(document, "Component A isMounted() => " + aMounted);
            log(document, "Component B isMounted() => " + bMounted);
            refreshStatus(document);
        });

        // ── Check getRoot / getDocument ──────────────────────────────────
        document.byId("btn-check-root").addEventHandler(MouseEvent.CLICK, e -> {
            if (compA != null && compA.isMounted()) {
                Element r = compA.getRoot();
                Document d = compA.getDocument();
                log(document, "Component A getRoot() => " + (r != null ? "exists" : "null"));
                log(document, "Component A getDocument() => " + (d != null ? "present" : "null"));
            } else {
                log(document, "Component A is not mounted (getRoot/getDocument would be null)");
            }
            if (compB != null && compB.isMounted()) {
                Element r = compB.getRoot();
                Document d = compB.getDocument();
                log(document, "Component B getRoot() => " + (r != null ? "exists" : "null"));
                log(document, "Component B getDocument() => " + (d != null ? "present" : "null"));
            } else {
                log(document, "Component B is not mounted (getRoot/getDocument would be null)");
            }
        });

        // ── Clear Log ────────────────────────────────────────────────────
        document.byId("btn-clear-comp-log").addEventHandler(MouseEvent.CLICK, e ->
                document.byId("comp-log").setInnerHtml(""));

        refreshStatus(document);
    }

    /**
     * Refreshes the mounted status display.
     */
    private void refreshStatus(Document document) {
        boolean aMounted = compA != null && compA.isMounted();
        boolean bMounted = compB != null && compB.isMounted();

        document.byId("status-a").setInnerText(aMounted ? "MOUNTED" : "NOT MOUNTED");
        document.byId("status-a").setStyle("color", aMounted ? "#a78bfa" : "#64748b");
        document.byId("status-b").setInnerText(bMounted ? "MOUNTED" : "NOT MOUNTED");
        document.byId("status-b").setStyle("color", bMounted ? "#22d3ee" : "#64748b");
    }

    /** Appends a timestamped entry to the log area. */
    private void log(Document document, String message) {
        String time = String.valueOf(System.currentTimeMillis() % 100000);
        document.byId("comp-log").appendHtml(
                document.create("div").className("log-entry").children(
                        document.create("span").className("log-time").text("[" + time + "]"),
                        document.create("span").text(" " + message)
                )
        );
        document.executeScript(
                "document.getElementById('comp-log').scrollTop = "
                        + "document.getElementById('comp-log').scrollHeight;");
    }

    // ── Inner mini-components ────────────────────────────────────────────

    /**
     * A simple mini-component (violet themed) for demo purposes.
     */
    @Component(path = "pages/mini-comp-a.html")
    public static class MiniComponentA extends JuxComponent {

        @Override
        protected void onMount(Element root, Document document) {
            document.byId("comp-a-status").setInnerText("Mounted at " + System.currentTimeMillis() % 100000);
        }

        @Override
        protected void onUnmount() {
            System.out.println("[MiniComponentA] onUnmount called");
        }
    }

    /**
     * A simple mini-component (cyan themed) for demo purposes.
     */
    @Component(path = "pages/mini-comp-b.html")
    public static class MiniComponentB extends JuxComponent {

        @Override
        protected void onMount(Element root, Document document) {
            document.byId("comp-b-status").setInnerText("Mounted at " + System.currentTimeMillis() % 100000);
        }

        @Override
        protected void onUnmount() {
            System.out.println("[MiniComponentB] onUnmount called");
        }
    }
}
