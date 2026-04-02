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

import xss.it.jux.base.collections.*;
import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.InputEvent;
import xss.it.jux.dom.event.MouseEvent;

/**
 * Demonstrates observable collections from jux-base.
 *
 * <p>Covers {@link ObservableList} with {@link ListChangeListener},
 * {@link ObservableMap} with {@link MapChangeListener}, and
 * {@link ObservableSet} with {@link SetChangeListener}. All created
 * via {@link JuxCollections} factory methods.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/collections.html")
public class CollectionsPage extends JuxComponent {

    /** Counter for list items. */
    private int listCounter = 0;

    /** Counter for log entries. */
    private int logCounter = 0;

    @Override
    protected void onMount(Element root, Document document) {

        // ═══════════════════════════════════════════════
        // ObservableList
        // ═══════════════════════════════════════════════
        ObservableList<String> list = JuxCollections.observableArrayList();
        Element listLog = document.byId("col-list-log");
        Element listDisplay = document.byId("col-list-display");

        list.addListener((ListChangeListener.Change<? extends String> change) -> {
            while (change.next()) {
                if (change.wasAdded()) {
                    appendLog(listLog, "LIST ADD",
                            "added=" + change.getAddedSubList()
                                    + " from=" + change.getFrom()
                                    + " to=" + change.getTo());
                }
                if (change.wasRemoved()) {
                    appendLog(listLog, "LIST REMOVE",
                            "removed=" + change.getRemoved()
                                    + " from=" + change.getFrom());
                }
                if (change.wasReplaced()) {
                    appendLog(listLog, "LIST REPLACE",
                            "removed=" + change.getRemoved()
                                    + " added=" + change.getAddedSubList());
                }
            }
            renderList(listDisplay, list);
        });

        // Add item
        document.byId("col-list-add").addEventHandler(MouseEvent.CLICK, e -> {
            String input = document.evaluateScript("document.getElementById('col-list-input').value");
            String item = (input != null && !input.isBlank()) ? input.trim() : "Item #" + (++listCounter);
            list.add(item);
            document.executeScript("document.getElementById('col-list-input').value=''");
        });

        // Remove last — use remove(index) to ensure ObservableList fires listeners
        document.byId("col-list-remove").addEventHandler(MouseEvent.CLICK, e -> {
            if (!list.isEmpty()) {
                list.remove(list.size() - 1);
            }
        });

        // Clear all
        document.byId("col-list-clear").addEventHandler(MouseEvent.CLICK, e -> {
            list.clear();
        });

        // Add batch of 3
        document.byId("col-list-batch").addEventHandler(MouseEvent.CLICK, e -> {
            listCounter++;
            list.addAll(java.util.List.of("Batch-" + listCounter + "a", "Batch-" + listCounter + "b", "Batch-" + listCounter + "c"));
        });

        // ═══════════════════════════════════════════════
        // ObservableMap
        // ═══════════════════════════════════════════════
        ObservableMap<String, String> map = JuxCollections.observableHashMap();
        Element mapLog = document.byId("col-map-log");
        Element mapDisplay = document.byId("col-map-display");

        map.addListener((MapChangeListener.Change<? extends String, ? extends String> change) -> {
            if (change.wasAdded() && change.wasRemoved()) {
                appendLog(mapLog, "MAP REPLACE",
                        "key=" + change.getKey()
                                + " old=" + change.getValueRemoved()
                                + " new=" + change.getValueAdded());
            } else if (change.wasAdded()) {
                appendLog(mapLog, "MAP PUT",
                        "key=" + change.getKey()
                                + " value=" + change.getValueAdded());
            } else if (change.wasRemoved()) {
                appendLog(mapLog, "MAP REMOVE",
                        "key=" + change.getKey()
                                + " was=" + change.getValueRemoved());
            }
            renderMap(mapDisplay, map);
        });

        // Put entry — read values via JS eval on the document, not on the element
        document.byId("col-map-put").addEventHandler(MouseEvent.CLICK, e -> {
            String key = document.evaluateScript("document.getElementById('col-map-key').value");
            String val = document.evaluateScript("document.getElementById('col-map-val').value");
            if (key != null && !key.isBlank()) {
                map.put(key.trim(), val != null ? val.trim() : "");
                document.executeScript("document.getElementById('col-map-key').value='';document.getElementById('col-map-val').value=''");
            } else {
                appendLog(mapLog, "MAP", "key is empty — type a key first");
            }
        });

        // Remove by key
        document.byId("col-map-remove").addEventHandler(MouseEvent.CLICK, e -> {
            String key = document.evaluateScript("document.getElementById('col-map-key').value");
            if (key != null && !key.isBlank()) {
                map.remove(key.trim());
            } else {
                appendLog(mapLog, "MAP", "key is empty — type a key to remove");
            }
        });

        // Clear map
        document.byId("col-map-clear").addEventHandler(MouseEvent.CLICK, e -> {
            if (!map.isEmpty()) {
                map.clear();
            }
            renderMap(mapDisplay, map);
        });

        // ═══════════════════════════════════════════════
        // ObservableSet
        // ═══════════════════════════════════════════════
        ObservableSet<String> set = JuxCollections.observableHashSet();
        Element setLog = document.byId("col-set-log");
        Element setDisplay = document.byId("col-set-display");

        set.addListener((SetChangeListener.Change<? extends String> change) -> {
            if (change.wasAdded()) {
                appendLog(setLog, "SET ADD", "element=" + change.getElementAdded());
            }
            if (change.wasRemoved()) {
                appendLog(setLog, "SET REMOVE", "element=" + change.getElementRemoved());
            }
            renderSet(setDisplay, set);
        });

        // Add to set
        document.byId("col-set-add").addEventHandler(MouseEvent.CLICK, e -> {
            String val = document.evaluateScript("document.getElementById('col-set-input').value");
            if (val != null && !val.isBlank()) {
                set.add(val.trim());
                document.executeScript("document.getElementById('col-set-input').value=''");
            } else {
                appendLog(setLog, "SET", "value is empty — type a value first");
            }
        });

        // Remove from set
        document.byId("col-set-remove").addEventHandler(MouseEvent.CLICK, e -> {
            String val = document.evaluateScript("document.getElementById('col-set-input').value");
            if (val != null && !val.isBlank()) {
                set.remove(val.trim());
            } else {
                appendLog(setLog, "SET", "value is empty — type a value to remove");
            }
        });

        // Clear set
        document.byId("col-set-clear").addEventHandler(MouseEvent.CLICK, e -> {
            if (!set.isEmpty()) {
                set.clear();
            }
            renderSet(setDisplay, set);
        });
    }

    /**
     * Renders the list items as visual tags.
     */
    private void renderList(Element display, ObservableList<String> list) {
        Document document = getDocument();
        Element container = document.create("span");
        for (int i = 0; i < list.size(); i++) {
            container.addChild(
                document.create("span").className("inline-flex", "items-center", "gap-1", "px-2.5", "py-1", "mr-1.5", "mb-1.5", "rounded-md", "bg-violet-500/15", "text-violet-400", "text-xs", "border", "border-violet-500/20").children(
                    document.create("span").className("text-gray-600", "font-mono", "text-[10px]").text(String.valueOf(i)),
                    document.create("span").text(" " + list.get(i))
                )
            );
        }
        if (list.isEmpty()) {
            container.addChild(
                document.create("span").className("text-gray-600", "text-xs", "italic").text("Empty list")
            );
        }
        display.setInnerHtml(container);
    }

    /**
     * Renders the map entries as a table.
     */
    private void renderMap(Element display, ObservableMap<String, String> map) {
        Document document = getDocument();
        if (map.isEmpty()) {
            display.setInnerHtml(
                document.create("span").className("text-gray-600", "text-xs", "italic").text("Empty map")
            );
            return;
        }
        Element tbody = document.create("tbody");
        for (var entry : map.entrySet()) {
            tbody.addChild(
                document.create("tr").children(
                    document.create("td").className("text-cyan-400", "font-mono").text(entry.getKey()),
                    document.create("td").className("text-emerald-400").text(entry.getValue())
                )
            );
        }
        display.setInnerHtml(
            document.create("table").className("jux-table").children(
                document.create("thead").children(
                    document.create("tr").children(
                        document.create("th").text("Key"),
                        document.create("th").text("Value")
                    )
                ),
                tbody
            )
        );
    }

    /**
     * Renders the set elements as chips/tags.
     */
    private void renderSet(Element display, ObservableSet<String> set) {
        Document document = getDocument();
        Element container = document.create("span");
        for (String item : set) {
            container.addChild(
                document.create("span").className("inline-block", "px-2.5", "py-1", "mr-1.5", "mb-1.5", "rounded-full", "bg-pink-500/15", "text-pink-400", "text-xs", "border", "border-pink-500/20").text(item)
            );
        }
        if (set.isEmpty()) {
            container.addChild(
                document.create("span").className("text-gray-600", "text-xs", "italic").text("Empty set")
            );
        }
        display.setInnerHtml(container);
    }

    /**
     * Appends a log entry to a log area element.
     */
    private void appendLog(Element logArea, String label, String detail) {
        logCounter++;
        Document document = getDocument();
        logArea.appendHtml(
            document.create("div").className("log-entry").children(
                document.create("span").className("log-time").text("[" + logCounter + "]"),
                document.create("span").text(" "),
                document.create("span").className("log-label").text(label),
                document.create("span").text(" "),
                document.create("span").className("log-new").text(detail)
            )
        );
    }
}
