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

package xss.it.jux.ui.gui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link HitTestRegion}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class HitTestRegionTest {

    @Test
    void contains_pointInside_returnsTrue() {
        HitTestRegion region = HitTestRegion.titlebar(10, 10, 100, 40);
        assertTrue(region.contains(50, 30));
    }

    @Test
    void contains_pointOutside_returnsFalse() {
        HitTestRegion region = HitTestRegion.titlebar(10, 10, 100, 40);
        assertFalse(region.contains(200, 200));
    }

    @Test
    void contains_pointOnEdge_returnsTrue() {
        HitTestRegion region = HitTestRegion.titlebar(10, 10, 100, 40);
        // Top-left corner (x=10, y=10) should be inside (>= check)
        assertTrue(region.contains(10, 10));
    }

    @Test
    void titlebar_factory_setsCaptionResult() {
        HitTestRegion region = HitTestRegion.titlebar(0, 0, 800, 40);
        assertEquals(HitTestRegion.HitTestResult.CAPTION, region.result());
    }

    @Test
    void close_factory_setsCloseResult() {
        HitTestRegion region = HitTestRegion.close(760, 5, 30, 30);
        assertEquals(HitTestRegion.HitTestResult.CLOSE, region.result());
    }

    @Test
    void maximize_factory_setsMaximizeResult() {
        HitTestRegion region = HitTestRegion.maximize(725, 5, 30, 30);
        assertEquals(HitTestRegion.HitTestResult.MAXIMIZE, region.result());
    }

    @Test
    void minimize_factory_setsMinimizeResult() {
        HitTestRegion region = HitTestRegion.minimize(690, 5, 30, 30);
        assertEquals(HitTestRegion.HitTestResult.MINIMIZE, region.result());
    }

    @Test
    void client_factory_setsClientResult() {
        HitTestRegion region = HitTestRegion.client(0, 40, 800, 560);
        assertEquals(HitTestRegion.HitTestResult.CLIENT, region.result());
    }

    @Test
    void getCode_caption_returns2() {
        assertEquals(2, HitTestRegion.HitTestResult.CAPTION.getCode());
    }

    @Test
    void getCode_close_returns20() {
        assertEquals(20, HitTestRegion.HitTestResult.CLOSE.getCode());
    }
}
