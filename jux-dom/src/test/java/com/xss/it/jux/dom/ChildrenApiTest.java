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

package com.xss.it.jux.dom;

import org.junit.jupiter.api.Test;

import xss.it.jux.base.collections.ListChangeListener;
import xss.it.jux.dom.Element;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the children management API on {@link ElementImpl} and
 * {@link DocumentImpl#createElement(String)}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class ChildrenApiTest {

    /** Shared registry instance for tests. */
    private final ListenerRegistry registry = new ListenerRegistry();

    // ── Helper ──────────────────────────────────────────────────────────

    /**
     * Creates an ElementImpl with a capturing write evaluator.
     */
    private ElementImpl createElement(String selector, List<String> captured) {
        return new ElementImpl(selector, captured::add, js -> null, registry);
    }

    /**
     * Creates an ElementImpl with a specific jux ID and a capturing write evaluator.
     */
    private ElementImpl createElement(String selector, List<String> captured, String juxId) {
        return new ElementImpl(selector, captured::add, js -> null, juxId, registry);
    }

    // ── addChild ────────────────────────────────────────────────────────

    @Test
    void addChild_singleChild_firesWriteEval() {
        List<String> captured = new ArrayList<>();
        ElementImpl parent = createElement("#parent", captured);
        ElementImpl child = createElement("#child", captured, "jux-child01");

        parent.addChild(child);

        // Should have fired an appendChild JS call
        assertTrue(captured.stream().anyMatch(js -> js.contains("appendChild")),
                "Expected appendChild JS to be generated, got: " + captured);
    }

    @Test
    void addChild_childGetParent_returnsParent() {
        List<String> captured = new ArrayList<>();
        ElementImpl parent = createElement("#parent", captured);
        ElementImpl child = createElement("#child", captured, "jux-child01");

        parent.addChild(child);

        assertSame(parent, child.getParent(),
                "Child's parent should be the element it was added to");
    }

    // ── removeChild ─────────────────────────────────────────────────────

    @Test
    void removeChild_removesFromList_firesWriteEval() {
        List<String> captured = new ArrayList<>();
        ElementImpl parent = createElement("#parent", captured);
        ElementImpl child = createElement("#child", captured, "jux-child01");

        parent.addChild(child);
        captured.clear();

        parent.removeChild(child);

        assertTrue(captured.stream().anyMatch(js -> js.contains("removeChild")),
                "Expected removeChild JS to be generated, got: " + captured);
        assertFalse(parent.getChildren().contains(child),
                "Child should no longer be in children list");
    }

    @Test
    void removeChild_childGetParent_returnsNull() {
        List<String> captured = new ArrayList<>();
        ElementImpl parent = createElement("#parent", captured);
        ElementImpl child = createElement("#child", captured, "jux-child01");

        parent.addChild(child);
        parent.removeChild(child);

        assertNull(child.getParent(),
                "Child's parent should be null after removal");
    }

    // ── addChildren ─────────────────────────────────────────────────────

    @Test
    void addChildren_multiple_allAppended() {
        List<String> captured = new ArrayList<>();
        ElementImpl parent = createElement("#parent", captured);
        ElementImpl c1 = createElement("#c1", captured, "jux-c1");
        ElementImpl c2 = createElement("#c2", captured, "jux-c2");
        ElementImpl c3 = createElement("#c3", captured, "jux-c3");

        parent.addChildren(c1, c2, c3);

        assertEquals(3, parent.getChildren().size(),
                "Should have 3 children");
        // Should have generated 3 appendChild calls
        long appendCount = captured.stream().filter(js -> js.contains("appendChild")).count();
        assertEquals(3, appendCount,
                "Expected 3 appendChild JS calls, got: " + appendCount);
    }

    // ── getChildren (list operations) ───────────────────────────────────

    @Test
    void getChildren_addViaList_firesWriteEval() {
        List<String> captured = new ArrayList<>();
        ElementImpl parent = createElement("#parent", captured);
        ElementImpl child = createElement("#child", captured, "jux-child01");

        parent.getChildren().add(child);

        assertTrue(captured.stream().anyMatch(js -> js.contains("appendChild")),
                "Expected appendChild JS when adding via getChildren().add()");
        assertEquals(1, parent.getChildren().size());
    }

    @Test
    void getChildren_removeViaList_firesWriteEval() {
        List<String> captured = new ArrayList<>();
        ElementImpl parent = createElement("#parent", captured);
        ElementImpl child = createElement("#child", captured, "jux-child01");

        parent.getChildren().add(child);
        captured.clear();

        parent.getChildren().remove(child);

        assertTrue(captured.stream().anyMatch(js -> js.contains("removeChild")),
                "Expected removeChild JS when removing via getChildren().remove()");
        assertEquals(0, parent.getChildren().size());
    }

    @Test
    void getChildren_observableList_firesChangeListener() {
        List<String> captured = new ArrayList<>();
        ElementImpl parent = createElement("#parent", captured);
        ElementImpl child = createElement("#child", captured, "jux-child01");

        AtomicBoolean listenerFired = new AtomicBoolean(false);
        parent.getChildren().addListener((ListChangeListener<Element>) change -> {
            while (change.next()) {
                if (change.wasAdded()) {
                    listenerFired.set(true);
                }
            }
        });

        parent.getChildren().add(child);

        assertTrue(listenerFired.get(),
                "ListChangeListener should have been notified on add");
    }

    // ── getJuxId ────────────────────────────────────────────────────────

    @Test
    void getJuxId_returnsNonNull() {
        List<String> captured = new ArrayList<>();
        ElementImpl el = createElement("#test", captured);

        assertNotNull(el.getJuxId(), "juxId should not be null");
    }

    @Test
    void getJuxId_startsWithJux() {
        List<String> captured = new ArrayList<>();
        ElementImpl el = createElement("#test", captured);

        assertTrue(el.getJuxId().startsWith("jux-"),
                "juxId should start with 'jux-', got: " + el.getJuxId());
    }

    // ── createElement on Document ───────────────────────────────────────

    @Test
    void createElement_on_document_firesWriteEval() {
        List<String> captured = new ArrayList<>();
        DocumentImpl doc = new DocumentImpl(captured::add, js -> null);

        Element el = doc.createElement("div");

        assertNotNull(el, "Created element should not be null");
        assertNotNull(el.getJuxId(), "Created element should have a juxId");
        assertTrue(el.getJuxId().startsWith("jux-"),
                "juxId should start with 'jux-'");
        // Should have fired createElement JS
        assertTrue(captured.stream().anyMatch(js -> js.contains("createElement")),
                "Expected createElement JS to be generated, got: " + captured);
        assertTrue(captured.stream().anyMatch(js -> js.contains("data-jux-id")),
                "Expected data-jux-id in the JS, got: " + captured);
    }

    @Test
    void removeChildren_multiple_allRemoved() {
        List<String> captured = new ArrayList<>();
        Element parent = new ElementImpl("#parent", captured::add, js -> "", registry);
        Element c1 = new ElementImpl("[data-jux-id=\"a\"]", captured::add, js -> "", registry);
        Element c2 = new ElementImpl("[data-jux-id=\"b\"]", captured::add, js -> "", registry);
        parent.addChildren(c1, c2);

        captured.clear();
        parent.removeChildren(c1, c2);

        assertEquals(0, parent.getChildren().size(), "All children should be removed");
        assertFalse(captured.isEmpty(), "Should have fired remove JS");
    }

    @Test
    void clearChildren_removesAll() {
        List<String> captured = new ArrayList<>();
        Element parent = new ElementImpl("#parent", captured::add, js -> "", registry);
        Element c1 = new ElementImpl("[data-jux-id=\"a\"]", captured::add, js -> "", registry);
        Element c2 = new ElementImpl("[data-jux-id=\"b\"]", captured::add, js -> "", registry);
        Element c3 = new ElementImpl("[data-jux-id=\"c\"]", captured::add, js -> "", registry);
        parent.addChildren(c1, c2, c3);
        assertEquals(3, parent.getChildren().size());

        captured.clear();
        parent.clearChildren();

        assertEquals(0, parent.getChildren().size(), "All children should be cleared");
        assertFalse(captured.isEmpty(), "Should have fired remove JS for all");
    }

    @Test
    void clearChildren_childrenParentBecomesNull() {
        List<String> captured = new ArrayList<>();
        Element parent = new ElementImpl("#parent", captured::add, js -> "", registry);
        Element child = new ElementImpl("[data-jux-id=\"x\"]", captured::add, js -> "", registry);
        parent.addChild(child);
        assertEquals(parent, child.getParent());

        parent.clearChildren();
        assertNull(child.getParent(), "Parent should be null after clearChildren");
    }
}
