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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry of all live windows and dialogs in the application.
 *
 * <p>Maps native window pointer addresses to their Java {@link BaseWindow}
 * instances. Used by the event callback to route native events to the
 * correct window, and by the framework to track primary/secondary windows
 * for lifecycle management (implicitExit, primary close → exit all).</p>
 *
 * <h3>Window vs Dialog separation</h3>
 * <p>Dialogs are stored in a <em>separate</em> internal map so they never
 * participate in application lifecycle decisions. Methods like
 * {@link #isEmpty()}, {@link #all()}, and {@link #size()} only consider
 * regular windows. Dialogs closing cannot trigger application exit or
 * affect the primary window in any way.</p>
 *
 * <p>Event routing via {@link #get(long)} checks both maps, so dialogs
 * still receive native events correctly.</p>
 *
 * <p>This class is internal to the {@code jux-ui} module.</p>
 *
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 */
public final class WindowRegistry {

    /** Map of native window pointer address → BaseWindow instance (regular windows only). */
    private static final ConcurrentHashMap<Long, BaseWindow> windows = new ConcurrentHashMap<>();

    /**
     * Separate map for dialogs. Dialogs are isolated from lifecycle management
     * so they can never cause the primary window to close or the app to exit.
     */
    private static final ConcurrentHashMap<Long, BaseWindow> dialogs = new ConcurrentHashMap<>();

    /**
     * Owner → children mapping. Tracks which dialogs (children) are owned
     * by which window (owner). Used to auto-dismiss owned dialogs when an
     * owner window closes.
     */
    private static final ConcurrentHashMap<Long, Set<Long>> children = new ConcurrentHashMap<>();

    /**
     * Child → owner inverse mapping. Allows efficient lookup of a child's
     * owner and cleanup when a child is unregistered.
     */
    private static final ConcurrentHashMap<Long, Long> owners = new ConcurrentHashMap<>();

    /**
     * Lock for atomic updates to the owner/children dual-map structure.
     * Both maps must be updated together to maintain consistency — without
     * this lock, concurrent register/unregister calls can leave orphaned
     * entries that point to disposed windows.
     */
    private static final Object ownershipLock = new Object();

    /** The primary window (from Application.start). */
    private static volatile BaseWindow primaryWindow;

    private WindowRegistry() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Registers a window with its native pointer address.
     *
     * @param nativePtr the native window pointer address
     * @param window    the Java window instance
     */
    public static void register(long nativePtr, BaseWindow window) {
        if (nativePtr != 0 && window != null) {
            windows.put(nativePtr, window);
        }
    }

    /**
     * Registers a dialog with its native pointer address.
     *
     * <p>Dialogs are stored separately from regular windows so they
     * do not participate in lifecycle management. A dialog closing
     * will never cause {@link #isEmpty()} to return {@code true}
     * or trigger application exit.</p>
     *
     * @param nativePtr the native window pointer address
     * @param dialog    the Java dialog instance
     */
    public static void registerDialog(long nativePtr, BaseWindow dialog) {
        if (nativePtr != 0 && dialog != null) {
            // Ensure the dialog is not in the windows map
            windows.remove(nativePtr);
            dialogs.put(nativePtr, dialog);
        }
    }

    /**
     * Unregisters a window or dialog by its native pointer address.
     *
     * <p>Also cleans up any owner→child relationships involving this
     * pointer. If this window is an owner, its children are removed
     * from the {@code owners} map. If it is a child, it is removed
     * from its parent's children set.</p>
     *
     * @param nativePtr the native window pointer address
     */
    public static void unregister(long nativePtr) {
        windows.remove(nativePtr);
        dialogs.remove(nativePtr);

        // Synchronize ownership cleanup to prevent races with concurrent
        // registerOwnership/unregisterOwnership calls on the dual-map structure.
        synchronized (ownershipLock) {
            // If this pointer is a child, remove it from its owner's children set
            Long ownerPtr = owners.remove(nativePtr);
            if (ownerPtr != null) {
                Set<Long> siblings = children.get(ownerPtr);
                if (siblings != null) {
                    siblings.remove(nativePtr);
                }
            }

            // If this pointer is an owner, remove all its children from the owners map
            Set<Long> ownedChildren = children.remove(nativePtr);
            if (ownedChildren != null) {
                for (Long childPtr : ownedChildren) {
                    owners.remove(childPtr);
                }
            }
        }
    }

    /**
     * Returns the window or dialog for the given native pointer address.
     * Checks both the window and dialog maps for event routing.
     *
     * @param nativePtr the native window pointer address
     * @return the window or dialog, or {@code null} if not found
     */
    public static BaseWindow get(long nativePtr) {
        BaseWindow w = windows.get(nativePtr);
        return w != null ? w : dialogs.get(nativePtr);
    }

    /**
     * Sets the primary window.
     *
     * @param window the primary window
     */
    public static void setPrimary(BaseWindow window) {
        primaryWindow = window;
    }

    /**
     * Returns the primary window.
     *
     * @return the primary window, or {@code null} if not set
     */
    public static BaseWindow getPrimary() {
        return primaryWindow;
    }

    /**
     * Returns all registered <em>windows</em> (excludes dialogs).
     *
     * <p>Used by the exit handler to close secondary windows. Dialogs
     * are intentionally excluded so they cannot interfere with the
     * application lifecycle.</p>
     *
     * @return a snapshot of all regular windows
     */
    public static Collection<BaseWindow> all() {
        return List.copyOf(windows.values());
    }

    /**
     * Returns all registered <em>dialogs</em>.
     *
     * @return a snapshot of all dialogs
     */
    public static Collection<BaseWindow> allDialogs() {
        return List.copyOf(dialogs.values());
    }

    /**
     * Returns all registered windows <em>and</em> dialogs.
     * Used only for complete cleanup during shutdown.
     *
     * @return a combined list of all windows and dialogs
     */
    public static Collection<BaseWindow> allIncludingDialogs() {
        List<BaseWindow> result = new ArrayList<>(windows.size() + dialogs.size());
        result.addAll(windows.values());
        result.addAll(dialogs.values());
        return result;
    }

    /**
     * Returns whether the registry has no regular windows.
     * Dialogs are excluded from this check.
     *
     * @return {@code true} if no regular windows are registered
     */
    public static boolean isEmpty() {
        return windows.isEmpty();
    }

    /**
     * Returns the number of registered regular windows (excludes dialogs).
     *
     * @return the window count
     */
    public static int size() {
        return windows.size();
    }

    // ═══════════════════════════════════════════════════════════════
    // Owner → Child Hierarchy
    // ═══════════════════════════════════════════════════════════════

    /**
     * Registers an owner→child relationship between two windows.
     *
     * <p>Typically called when a {@code Dialog} is created with an owner.
     * The relationship is used to auto-dismiss owned dialogs when the
     * owner window closes.</p>
     *
     * @param childPtr the native pointer of the child (dialog) window
     * @param ownerPtr the native pointer of the owner window
     */
    public static void registerOwnership(long childPtr, long ownerPtr) {
        if (childPtr == 0 || ownerPtr == 0) return;
        synchronized (ownershipLock) {
            owners.put(childPtr, ownerPtr);
            children.computeIfAbsent(ownerPtr, _ -> ConcurrentHashMap.newKeySet())
                    .add(childPtr);
        }
    }

    /**
     * Removes the owner→child relationship for the given child.
     *
     * <p>Called when a dialog is disposed or its owner is changed.
     * Removes the child from both the {@code owners} inverse map
     * and the parent's children set.</p>
     *
     * @param childPtr the native pointer of the child window
     */
    public static void unregisterOwnership(long childPtr) {
        synchronized (ownershipLock) {
            Long ownerPtr = owners.remove(childPtr);
            if (ownerPtr != null) {
                Set<Long> siblings = children.get(ownerPtr);
                if (siblings != null) {
                    siblings.remove(childPtr);
                }
            }
        }
    }

    /**
     * Returns a snapshot of all child pointers owned by the given window.
     *
     * <p>Returns an empty set if the window has no children. The returned
     * set is a snapshot — mutations to the registry after this call are
     * not reflected.</p>
     *
     * @param ownerPtr the native pointer of the owner window
     * @return an unmodifiable snapshot of child pointers
     */
    public static Set<Long> getChildren(long ownerPtr) {
        Set<Long> kids = children.get(ownerPtr);
        if (kids == null || kids.isEmpty()) {
            return Set.of();
        }
        return Set.copyOf(kids);
    }

    /**
     * Returns the owner pointer for the given child, or {@code 0L}
     * if the child has no registered owner.
     *
     * @param childPtr the native pointer of the child window
     * @return the owner pointer, or {@code 0L}
     */
    public static long getOwner(long childPtr) {
        Long ownerPtr = owners.get(childPtr);
        return ownerPtr != null ? ownerPtr : 0L;
    }
}
