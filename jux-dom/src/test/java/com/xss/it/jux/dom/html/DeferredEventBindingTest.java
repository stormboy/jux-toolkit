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

package com.xss.it.jux.dom.html;

import org.junit.jupiter.api.Test;
import xss.it.jux.dom.event.MouseEvent;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link DeferredEventBinding}.
 */
class DeferredEventBindingTest {

    @Test
    void constructor_validArgs_createsBinding() {
        var binding = new DeferredEventBinding(
                "[data-jux-id=\"test\"]",
                MouseEvent.CLICK,
                e -> {}
        );
        assertEquals("[data-jux-id=\"test\"]", binding.selector());
        assertEquals(MouseEvent.CLICK, binding.eventType());
        assertNotNull(binding.handler());
    }

    @Test
    void constructor_nullSelector_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> new DeferredEventBinding(null, MouseEvent.CLICK, e -> {}));
    }

    @Test
    void constructor_nullEventType_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> new DeferredEventBinding("[x]", null, e -> {}));
    }

    @Test
    void constructor_nullHandler_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> new DeferredEventBinding("[x]", MouseEvent.CLICK, null));
    }
}
