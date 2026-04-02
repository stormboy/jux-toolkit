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
import xss.it.jux.dom.Console;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.LocalStorage;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.MouseEvent;

/**
 * LocalStorage and Console demo page for the Showcase.
 *
 * <p>Demonstrates the full {@link LocalStorage} API (setItem, getItem,
 * removeItem, clear, length, key) with a visual key-value editor, and
 * all {@link Console} methods (log, warn, error, info, debug, clear,
 * table, time/timeEnd, group/groupEnd) called from Java.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/storage-console.html")
public class StorageConsolePage extends JuxComponent {

    @Override
    protected void onMount(Element root, Document document) {
        LocalStorage storage = document.localStorage();
        Console console = document.console();

        // ── LocalStorage: setItem ────────────────────────────────────────
        document.byId("btn-storage-set").addEventHandler(MouseEvent.CLICK, e -> {
            String key = document.byId("storage-key").evaluate("el.value");
            String value = document.byId("storage-value").evaluate("el.value");
            if (key == null || key.isBlank()) key = "demo-key";
            if (value == null) value = "";
            storage.setItem(key, value);
            log(document, "setItem('" + key + "', '" + value + "')");
            refreshStorageDisplay(document, storage);
        });

        // ── LocalStorage: getItem ────────────────────────────────────────
        document.byId("btn-storage-get").addEventHandler(MouseEvent.CLICK, e -> {
            String key = document.byId("storage-key").evaluate("el.value");
            if (key == null || key.isBlank()) key = "demo-key";
            String value = storage.getItem(key);
            log(document, "getItem('" + key + "') => " + (value != null ? "\"" + value + "\"" : "null"));
            document.byId("storage-result").setInnerText(value != null ? value : "null");
        });

        // ── LocalStorage: removeItem ─────────────────────────────────────
        document.byId("btn-storage-remove").addEventHandler(MouseEvent.CLICK, e -> {
            String key = document.byId("storage-key").evaluate("el.value");
            if (key == null || key.isBlank()) key = "demo-key";
            storage.removeItem(key);
            log(document, "removeItem('" + key + "')");
            refreshStorageDisplay(document, storage);
        });

        // ── LocalStorage: clear ──────────────────────────────────────────
        document.byId("btn-storage-clear").addEventHandler(MouseEvent.CLICK, e -> {
            storage.clear();
            log(document, "clear() — all items removed");
            refreshStorageDisplay(document, storage);
        });

        // ── LocalStorage: length ─────────────────────────────────────────
        document.byId("btn-storage-length").addEventHandler(MouseEvent.CLICK, e -> {
            int len = storage.length();
            log(document, "length() => " + len);
        });

        // ── LocalStorage: key(index) ─────────────────────────────────────
        document.byId("btn-storage-key").addEventHandler(MouseEvent.CLICK, e -> {
            String idxStr = document.byId("storage-key-index").evaluate("el.value");
            int idx = 0;
            try { idx = Integer.parseInt(idxStr); } catch (NumberFormatException ignored) {}
            String key = storage.key(idx);
            log(document, "key(" + idx + ") => " + (key != null ? "\"" + key + "\"" : "null"));
        });

        // ── Seed some data ───────────────────────────────────────────────
        document.byId("btn-storage-seed").addEventHandler(MouseEvent.CLICK, e -> {
            storage.setItem("app.theme", "dark");
            storage.setItem("app.lang", "en");
            storage.setItem("user.name", "Jux Developer");
            storage.setItem("user.role", "admin");
            log(document, "Seeded 4 items into localStorage");
            refreshStorageDisplay(document, storage);
        });

        // ── Console methods ──────────────────────────────────────────────
        document.byId("btn-console-log").addEventHandler(MouseEvent.CLICK, e -> {
            console.log("Hello from Java!", "Multiple", "args");
            log(document, "console.log('Hello from Java!', 'Multiple', 'args')");
        });

        document.byId("btn-console-warn").addEventHandler(MouseEvent.CLICK, e -> {
            console.warn("This is a warning from Java");
            log(document, "console.warn('This is a warning from Java')");
        });

        document.byId("btn-console-error").addEventHandler(MouseEvent.CLICK, e -> {
            console.error("Error triggered from Java!");
            log(document, "console.error('Error triggered from Java!')");
        });

        document.byId("btn-console-info").addEventHandler(MouseEvent.CLICK, e -> {
            console.info("Info message from Java");
            log(document, "console.info('Info message from Java')");
        });

        document.byId("btn-console-debug").addEventHandler(MouseEvent.CLICK, e -> {
            console.debug("Debug-level message");
            log(document, "console.debug('Debug-level message')");
        });

        document.byId("btn-console-clear").addEventHandler(MouseEvent.CLICK, e -> {
            console.clear();
            log(document, "console.clear()");
        });

        document.byId("btn-console-table").addEventHandler(MouseEvent.CLICK, e -> {
            console.table("[{\"name\":\"Alpha\",\"value\":1},{\"name\":\"Beta\",\"value\":2}]");
            log(document, "console.table([...]) — check DevTools");
        });

        document.byId("btn-console-time").addEventHandler(MouseEvent.CLICK, e -> {
            console.time("java-timer");
            log(document, "console.time('java-timer') — started");
        });

        document.byId("btn-console-timeend").addEventHandler(MouseEvent.CLICK, e -> {
            console.timeEnd("java-timer");
            log(document, "console.timeEnd('java-timer') — check DevTools for elapsed");
        });

        document.byId("btn-console-group").addEventHandler(MouseEvent.CLICK, e -> {
            console.group("Java Group");
            console.log("Nested message 1");
            console.log("Nested message 2");
            console.groupEnd();
            log(document, "console.group/groupEnd — check DevTools for nested output");
        });

        // ── Clear Log ────────────────────────────────────────────────────
        document.byId("btn-clear-sc-log").addEventHandler(MouseEvent.CLICK, e ->
                document.byId("sc-log").setInnerHtml(""));

        // Initial display
        refreshStorageDisplay(document, storage);
    }

    /**
     * Refreshes the visual storage display table.
     */
    private void refreshStorageDisplay(Document document, LocalStorage storage) {
        int len = storage.length();
        Element container = document.create("div");
        for (int i = 0; i < len; i++) {
            String key = storage.key(i);
            String value = key != null ? storage.getItem(key) : null;
            container.addChild(
                document.create("tr").children(
                    document.create("td").className("font-mono", "text-violet-400", "text-xs").text(key != null ? key : ""),
                    document.create("td").className("font-mono", "text-emerald-400", "text-xs").text(value != null ? value : "")
                )
            );
        }
        if (len == 0) {
            container.addChild(
                document.create("tr").children(
                    document.create("td").attr("colspan", "2").className("text-gray-600", "text-center", "text-xs", "italic").text("Empty")
                )
            );
        }
        document.byId("storage-table-body").setInnerHtml(container);
        document.byId("storage-count").setInnerText(String.valueOf(len));
    }

    private void log(Document document, String message) {
        String time = String.valueOf(System.currentTimeMillis() % 100000);
        document.byId("sc-log").appendHtml(
            document.create("div").className("log-entry").children(
                document.create("span").className("log-time").text("[" + time + "]"),
                document.create("span").text(" " + message)
            )
        );
        document.executeScript(
                "document.getElementById('sc-log').scrollTop = "
                        + "document.getElementById('sc-log').scrollHeight;");
    }
}
