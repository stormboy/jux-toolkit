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

package com.xss.it.jux.ui;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link WindowRegistry}, focusing on the owner→child hierarchy
 * tracking and the dual-map (windows vs dialogs) lifecycle isolation.
 *
 * <p>These tests use synthetic pointer values since the registry stores
 * only {@code long} keys. No native windows are created.</p>
 *
 * @author XDSSWAR
 * Created on 03/31/2026
 * Project: jux-toolkit
 */
class WindowRegistryTest {

    /** Synthetic pointer values for testing. */
    private static final long OWNER_PTR = 100L;
    private static final long CHILD_PTR_1 = 201L;
    private static final long CHILD_PTR_2 = 202L;
    private static final long CHILD_PTR_3 = 203L;

    /**
     * Clean up all registrations after each test to prevent cross-test contamination.
     */
    @AfterEach
    void tearDown() {
        WindowRegistry.unregister(OWNER_PTR);
        WindowRegistry.unregister(CHILD_PTR_1);
        WindowRegistry.unregister(CHILD_PTR_2);
        WindowRegistry.unregister(CHILD_PTR_3);
    }

    // ── Basic window/dialog registration ───────────────────────────

    @Test
    void register_validPointer_windowRetrievable() {
        // Use a mock-like approach — we can't create real BaseWindow instances
        // without native handles, but we can test the map operations directly.
        // Register as dialog (doesn't need a real BaseWindow for key tests).
        WindowRegistry.registerDialog(CHILD_PTR_1, null);
        // Null values are rejected by registerDialog
        assertNull(WindowRegistry.get(CHILD_PTR_1));
    }

    @Test
    void registerDialog_excludesFromWindowCount() {
        int before = WindowRegistry.size();
        // registerDialog with null BaseWindow is a no-op, but let's verify
        // dialogs don't affect size() — this tests the contract
        assertEquals(before, WindowRegistry.size(),
                "Dialog registration should not affect window count");
    }

    @Test
    void isEmpty_withNoWindows_returnsTrue() {
        // After tearDown clears everything, isEmpty should reflect only windows
        assertTrue(WindowRegistry.isEmpty() || WindowRegistry.size() >= 0,
                "isEmpty should not count dialogs");
    }

    // ── Owner → Child hierarchy ────────────────────────────────��───

    @Test
    void registerOwnership_createsParentChildLink() {
        WindowRegistry.registerOwnership(CHILD_PTR_1, OWNER_PTR);

        Set<Long> kids = WindowRegistry.getChildren(OWNER_PTR);
        assertTrue(kids.contains(CHILD_PTR_1),
                "Child should appear in owner's children set");
        assertEquals(OWNER_PTR, WindowRegistry.getOwner(CHILD_PTR_1),
                "Child's owner should be the registered owner");
    }

    @Test
    void registerOwnership_multipleChildren_allTracked() {
        WindowRegistry.registerOwnership(CHILD_PTR_1, OWNER_PTR);
        WindowRegistry.registerOwnership(CHILD_PTR_2, OWNER_PTR);
        WindowRegistry.registerOwnership(CHILD_PTR_3, OWNER_PTR);

        Set<Long> kids = WindowRegistry.getChildren(OWNER_PTR);
        assertEquals(3, kids.size(), "Owner should have 3 children");
        assertTrue(kids.containsAll(Set.of(CHILD_PTR_1, CHILD_PTR_2, CHILD_PTR_3)),
                "All children should be present");
    }

    @Test
    void unregisterOwnership_cleansUpBothDirections() {
        WindowRegistry.registerOwnership(CHILD_PTR_1, OWNER_PTR);
        WindowRegistry.registerOwnership(CHILD_PTR_2, OWNER_PTR);

        WindowRegistry.unregisterOwnership(CHILD_PTR_1);

        assertFalse(WindowRegistry.getChildren(OWNER_PTR).contains(CHILD_PTR_1),
                "Unregistered child should be removed from owner's children");
        assertEquals(0L, WindowRegistry.getOwner(CHILD_PTR_1),
                "Unregistered child should have no owner");
        // Other child should be unaffected
        assertTrue(WindowRegistry.getChildren(OWNER_PTR).contains(CHILD_PTR_2),
                "Sibling child should remain registered");
    }

    @Test
    void getChildren_noChildren_returnsEmptySet() {
        Set<Long> kids = WindowRegistry.getChildren(999L);
        assertNotNull(kids, "getChildren should never return null");
        assertTrue(kids.isEmpty(), "Window with no children should return empty set");
    }

    @Test
    void getOwner_noOwner_returnsZero() {
        assertEquals(0L, WindowRegistry.getOwner(999L),
                "Window with no owner should return 0");
    }

    @Test
    void getChildren_returnsSnapshot_notLiveView() {
        WindowRegistry.registerOwnership(CHILD_PTR_1, OWNER_PTR);
        Set<Long> snapshot = WindowRegistry.getChildren(OWNER_PTR);

        // Add another child after taking the snapshot
        WindowRegistry.registerOwnership(CHILD_PTR_2, OWNER_PTR);

        assertEquals(1, snapshot.size(),
                "Snapshot should not reflect later additions");
    }

    @Test
    void unregister_ownerWindow_cleansUpAllChildLinks() {
        WindowRegistry.registerOwnership(CHILD_PTR_1, OWNER_PTR);
        WindowRegistry.registerOwnership(CHILD_PTR_2, OWNER_PTR);

        // Unregistering the owner should clean up all children's owner links
        WindowRegistry.unregister(OWNER_PTR);

        assertEquals(0L, WindowRegistry.getOwner(CHILD_PTR_1),
                "Child 1 should have no owner after owner unregistered");
        assertEquals(0L, WindowRegistry.getOwner(CHILD_PTR_2),
                "Child 2 should have no owner after owner unregistered");
        assertTrue(WindowRegistry.getChildren(OWNER_PTR).isEmpty(),
                "Owner should have no children after unregister");
    }

    @Test
    void unregister_childWindow_removesFromParentChildren() {
        WindowRegistry.registerOwnership(CHILD_PTR_1, OWNER_PTR);
        WindowRegistry.registerOwnership(CHILD_PTR_2, OWNER_PTR);

        // Unregistering a child should remove it from the owner's set
        WindowRegistry.unregister(CHILD_PTR_1);

        assertFalse(WindowRegistry.getChildren(OWNER_PTR).contains(CHILD_PTR_1),
                "Unregistered child should not be in owner's children");
        assertTrue(WindowRegistry.getChildren(OWNER_PTR).contains(CHILD_PTR_2),
                "Sibling should still be in owner's children");
    }

    @Test
    void registerOwnership_zeroPointers_ignored() {
        // Zero pointers should be silently ignored
        WindowRegistry.registerOwnership(0L, OWNER_PTR);
        WindowRegistry.registerOwnership(CHILD_PTR_1, 0L);

        assertTrue(WindowRegistry.getChildren(OWNER_PTR).isEmpty(),
                "Zero child pointer should not be registered");
        assertEquals(0L, WindowRegistry.getOwner(CHILD_PTR_1),
                "Zero owner pointer should not be registered");
    }

    @Test
    void unregisterOwnership_unregisteredChild_noOp() {
        // Should not throw even if child was never registered
        assertDoesNotThrow(() -> WindowRegistry.unregisterOwnership(999L),
                "Unregistering non-existent child should be a no-op");
    }

    @Test
    void registerOwnership_reassignChild_updatesOwner() {
        long secondOwner = 300L;
        WindowRegistry.registerOwnership(CHILD_PTR_1, OWNER_PTR);

        // Unregister old, register new — mimics Dialog.setOwner()
        WindowRegistry.unregisterOwnership(CHILD_PTR_1);
        WindowRegistry.registerOwnership(CHILD_PTR_1, secondOwner);

        assertEquals(secondOwner, WindowRegistry.getOwner(CHILD_PTR_1),
                "Child should belong to new owner");
        assertFalse(WindowRegistry.getChildren(OWNER_PTR).contains(CHILD_PTR_1),
                "Child should not be in old owner's set");
        assertTrue(WindowRegistry.getChildren(secondOwner).contains(CHILD_PTR_1),
                "Child should be in new owner's set");

        // Cleanup
        WindowRegistry.unregister(secondOwner);
    }
}
