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

import xss.it.jux.dom.Element;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link ElementImpl}.
 */
class ElementImplTest {

    /** Shared registry instance for tests that do not exercise event registration. */
    private final ListenerRegistry registry = new ListenerRegistry();

    @Test
    void setAttribute_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#btn", captured::add, js -> null, registry);

        el.setAttribute("data-id", "42");

        assertEquals(1, captured.size());
        assertTrue(captured.getFirst().contains("setAttribute"));
    }

    @Test
    void addClass_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl(".item", captured::add, js -> null, registry);

        el.addClass("active");

        assertEquals(1, captured.size());
        assertTrue(captured.getFirst().contains("classList.add"));
    }

    @Test
    void getInnerHtml_callsReadEvaluator() {
        Element el = new ElementImpl("#content", js -> {}, js -> "<div>test</div>", registry);

        String html = el.getInnerHtml();

        assertEquals("<div>test</div>", html);
    }

    @Test
    void find_subSelector_combinesSelectors() {
        Element parent = new ElementImpl("#parent", js -> {}, js -> null, registry);

        Element child = parent.find(".child");

        assertEquals("#parent .child", child.selector());
    }

    @Test
    void selector_returnsOriginalSelector() {
        Element el = new ElementImpl("#myElement", js -> {}, js -> null, registry);

        assertEquals("#myElement", el.selector());
    }

    @Test
    void exists_trueResult_returnsTrue() {
        Element el = new ElementImpl("#exists", js -> {}, js -> "true", registry);

        assertTrue(el.exists());
    }
}
