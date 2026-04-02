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
import xss.it.jux.dom.DomTransaction;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.MouseEvent;

/**
 * DomTransaction demo page for the Showcase.
 *
 * <p>Demonstrates batched DOM writes via {@link DomTransaction}.
 * Creates 20 elements and compares the performance of updating them
 * individually versus using a single transaction flush.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/transaction.html")
public class TransactionPage extends JuxComponent {

    /** Number of test elements to create. */
    private static final int ELEMENT_COUNT = 20;

    @Override
    protected void onMount(Element root, Document document) {
        // ── Create test elements ─────────────────────────────────────────
        document.byId("btn-create-elements").addEventHandler(MouseEvent.CLICK, e -> {
            Element container = document.create("div");
            for (int i = 0; i < ELEMENT_COUNT; i++) {
                container.addChild(
                    document.create("div").id("tx-item-" + i)
                        .className("tx-item", "px-3", "py-1.5", "rounded", "bg-gray-800", "border", "border-gray-700", "text-gray-400", "text-xs", "font-mono")
                        .text("Item #" + i)
                );
            }
            document.byId("tx-grid").setInnerHtml(container);
            log(document, "Created " + ELEMENT_COUNT + " elements");
        });

        // ── Update individually ──────────────────────────────────────────
        document.byId("btn-update-individual").addEventHandler(MouseEvent.CLICK, e -> {
            long start = System.nanoTime();
            for (int i = 0; i < ELEMENT_COUNT; i++) {
                Element item = document.byId("tx-item-" + i);
                if (item != null && item.exists()) {
                    item.setInnerText("Updated #" + i + " (individual)");
                    item.setStyle("background", "rgba(139, 92, 246, 0.15)");
                    item.setStyle("border-color", "rgba(139, 92, 246, 0.3)");
                    item.setStyle("color", "#a78bfa");
                }
            }
            long elapsed = (System.nanoTime() - start) / 1_000_000;
            log(document, "Individual updates: " + ELEMENT_COUNT + " elements in " + elapsed + " ms");
            document.byId("time-individual").setInnerText(elapsed + " ms");
        });

        // ── Update via transaction ───────────────────────────────────────
        document.byId("btn-update-transaction").addEventHandler(MouseEvent.CLICK, e -> {
            long start = System.nanoTime();
            DomTransaction tx = document.transaction();
            for (int i = 0; i < ELEMENT_COUNT; i++) {
                Element item = tx.byId("tx-item-" + i);
                item.setInnerText("Updated #" + i + " (batched)");
                item.setStyle("background", "rgba(34, 211, 238, 0.15)");
                item.setStyle("border-color", "rgba(34, 211, 238, 0.3)");
                item.setStyle("color", "#22d3ee");
            }
            int pending = tx.pendingCount();
            tx.flush();
            long elapsed = (System.nanoTime() - start) / 1_000_000;
            log(document, "Transaction update: " + ELEMENT_COUNT + " elements, "
                    + pending + " mutations, flushed in " + elapsed + " ms");
            document.byId("time-transaction").setInnerText(elapsed + " ms");
            document.byId("pending-count").setInnerText(String.valueOf(pending));
        });

        // ── Reset elements ───────────────────────────────────────────────
        document.byId("btn-reset-tx").addEventHandler(MouseEvent.CLICK, e -> {
            for (int i = 0; i < ELEMENT_COUNT; i++) {
                Element item = document.byId("tx-item-" + i);
                if (item != null && item.exists()) {
                    item.setInnerText("Item #" + i);
                    item.removeStyle("background");
                    item.removeStyle("border-color");
                    item.removeStyle("color");
                }
            }
            document.byId("time-individual").setInnerText("--");
            document.byId("time-transaction").setInnerText("--");
            document.byId("pending-count").setInnerText("--");
            log(document, "Elements reset to default");
        });

        // ── Batched attribute demo ───────────────────────────────────────
        document.byId("btn-batch-attrs").addEventHandler(MouseEvent.CLICK, e -> {
            DomTransaction tx = document.transaction();
            for (int i = 0; i < ELEMENT_COUNT; i++) {
                tx.byId("tx-item-" + i).setAttribute("data-batch", "true");
                tx.byId("tx-item-" + i).addClass("pulse-border");
            }
            int pending = tx.pendingCount();
            tx.flush();
            log(document, "Batched " + pending + " attribute/class mutations in one flush");
        });

        // ── Clear Log ────────────────────────────────────────────────────
        document.byId("btn-clear-tx-log").addEventHandler(MouseEvent.CLICK, e ->
                document.byId("tx-log").setInnerHtml(""));
    }

    /** Appends a timestamped entry to the log area. */
    private void log(Document document, String message) {
        String time = String.valueOf(System.currentTimeMillis() % 100000);
        document.byId("tx-log").appendHtml(
            document.create("div").className("log-entry").children(
                document.create("span").className("log-time").text("[" + time + "]"),
                document.create("span").text(" " + message)
            )
        );
        document.executeScript(
                "document.getElementById('tx-log').scrollTop = "
                        + "document.getElementById('tx-log').scrollHeight;");
    }
}
