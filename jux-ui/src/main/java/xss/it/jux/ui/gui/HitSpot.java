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

import xss.it.jux.dom.DomRect;

import java.util.Objects;

/**
 * A hit-testable spot in the custom chrome titlebar, bound to an HTML
 * element by its {@code id}. The framework polls the element's bounding
 * rect from the DOM and uses it for native WM_NCHITTEST hit testing.
 *
 * <p>Create spots with the factory methods and add them to the window
 * via {@link Window#addHitSpot(HitSpot)}. The framework handles the
 * rest — polling positions, feeding them to the native WndProc, and
 * enabling snap layouts for maximize buttons.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * window.addHitSpot(HitSpot.minimize("btn-min"));
 * window.addHitSpot(HitSpot.maximize("btn-max"));
 * window.addHitSpot(HitSpot.close("btn-close"));
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/29/2026
 * Project: jux-toolkit
 */
public final class HitSpot {

    /** The HTML element ID to poll from the DOM. */
    private final String elementId;

    /** The hit-test result for this spot. */
    private final HitTestRegion.HitTestResult hitResult;

    /** Cached bounding rect from the DOM (updated by the polling thread). */
    private volatile DomRect cachedRect;

    /**
     * Creates a hit spot for the given element ID and hit-test result.
     *
     * @param elementId the HTML element ID
     * @param hitResult the hit-test result type
     */
    private HitSpot(String elementId, HitTestRegion.HitTestResult hitResult) {
        this.elementId = Objects.requireNonNull(elementId, "elementId");
        this.hitResult = Objects.requireNonNull(hitResult, "hitResult");
    }

    // ── Factory methods ─────────────────────────────────────────

    /**
     * Creates a minimize button hit spot.
     *
     * @param elementId the HTML element ID of the minimize button
     * @return the hit spot
     */
    public static HitSpot minimize(String elementId) {
        return new HitSpot(elementId, HitTestRegion.HitTestResult.MINIMIZE);
    }

    /**
     * Creates a maximize button hit spot. When the mouse is over this
     * spot, Windows 11 shows the snap layout flyout.
     *
     * @param elementId the HTML element ID of the maximize button
     * @return the hit spot
     */
    public static HitSpot maximize(String elementId) {
        return new HitSpot(elementId, HitTestRegion.HitTestResult.MAXIMIZE);
    }

    /**
     * Creates a close button hit spot.
     *
     * @param elementId the HTML element ID of the close button
     * @return the hit spot
     */
    public static HitSpot close(String elementId) {
        return new HitSpot(elementId, HitTestRegion.HitTestResult.CLOSE);
    }

    /**
     * Creates a caption (draggable) hit spot. When the mouse is over
     * this area, the OS treats it as a titlebar — the user can drag
     * the window, double-click to maximize, or right-click for the
     * system menu.
     *
     * @param elementId the HTML element ID of the drag region
     * @return the hit spot
     */
    public static HitSpot caption(String elementId) {
        return new HitSpot(elementId, HitTestRegion.HitTestResult.CAPTION);
    }

    /**
     * Creates a client-area hit spot. Clicks in this area pass through
     * to the webview content normally.
     *
     * @param elementId the HTML element ID
     * @return the hit spot
     */
    public static HitSpot client(String elementId) {
        return new HitSpot(elementId, HitTestRegion.HitTestResult.CLIENT);
    }

    /**
     * Creates a system menu hit spot (typically the app icon).
     *
     * @param elementId the HTML element ID
     * @return the hit spot
     */
    public static HitSpot sysMenu(String elementId) {
        return new HitSpot(elementId, HitTestRegion.HitTestResult.SYS_MENU);
    }

    // ── Accessors ───────────────────────────────────────────────

    /** Returns the HTML element ID. */
    public String getElementId() { return elementId; }

    /** Returns the hit-test result type. */
    public HitTestRegion.HitTestResult getHitResult() { return hitResult; }

    /** Returns the cached bounding rect, or {@code null} if not yet polled. */
    public DomRect getCachedRect() { return cachedRect; }

    /**
     * Updates the cached bounding rect. Called by the polling thread.
     *
     * @param rect the new rect from the DOM
     */
    public void updateRect(DomRect rect) { this.cachedRect = rect; }

    /**
     * Tests whether the given point (in DIP) falls within this spot's
     * cached bounding rect.
     *
     * @param x the x-coordinate in DIP
     * @param y the y-coordinate in DIP
     * @return {@code true} if the point is inside
     */
    public boolean contains(double x, double y) {
        DomRect r = cachedRect;
        if (r == null) return false;
        return x >= r.x() && x < r.x() + r.width()
            && y >= r.y() && y < r.y() + r.height();
    }

    @Override
    public String toString() {
        return "HitSpot[" + hitResult + " #" + elementId + "]";
    }
}
