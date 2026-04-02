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

/**
 * Defines a rectangular region in the window with a specific hit-test behavior.
 * Used with custom chrome to tell the OS how to treat different areas of the
 * window when the native titlebar has been removed.
 *
 * <p>Each region maps a rectangle (in logical pixels, relative to the window's
 * client area origin) to a {@link HitTestResult} code. The native WndProc
 * queries these regions on every {@code WM_NCHITTEST} message to determine
 * whether the mouse is over a draggable caption, a close button, a resize
 * border, etc.</p>
 *
 * <p>Regions are evaluated in list order — the <em>last</em> matching region
 * wins, so place more specific regions (buttons) after less specific ones
 * (titlebar).</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * window.setHitTestRegions(List.of(
 *     HitTestRegion.titlebar(0, 0, 800, 40),
 *     HitTestRegion.close(760, 5, 30, 30),
 *     HitTestRegion.maximize(725, 5, 30, 30),
 *     HitTestRegion.minimize(690, 5, 30, 30)
 * ));
 * }</pre>
 *
 * @param result the hit-test result code for this region
 * @param x      the x-coordinate of the region's origin (logical pixels)
 * @param y      the y-coordinate of the region's origin (logical pixels)
 * @param width  the width of the region (logical pixels)
 * @param height the height of the region (logical pixels)
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public record HitTestRegion(HitTestResult result, double x, double y, double width, double height) {

    /**
     * Win32 hit-test result codes mapped to cross-platform equivalents.
     *
     * <p>These codes correspond to the Win32 {@code HT*} constants
     * (e.g., {@code HTCLIENT = 1}, {@code HTCAPTION = 2}). On other
     * platforms the native layer maps them to the appropriate OS
     * equivalents.</p>
     */
    public enum HitTestResult {

        /** Normal client area — clicks pass through to the webview. */
        CLIENT(1),

        /** Draggable title bar area — the OS moves the window on drag. */
        CAPTION(2),

        /** System menu area (typically the window icon). */
        SYS_MENU(3),

        /** Minimize button — triggers the system minimize action. */
        MINIMIZE(8),

        /** Maximize / restore button — triggers the system maximize action. */
        MAXIMIZE(9),

        /** Close button — triggers the system close action. */
        CLOSE(20),

        /** Top resize border. */
        TOP(12),

        /** Bottom resize border. */
        BOTTOM(15),

        /** Left resize border. */
        LEFT(10),

        /** Right resize border. */
        RIGHT(11),

        /** Top-left corner resize handle. */
        TOP_LEFT(13),

        /** Top-right corner resize handle. */
        TOP_RIGHT(14),

        /** Bottom-left corner resize handle. */
        BOTTOM_LEFT(16),

        /** Bottom-right corner resize handle. */
        BOTTOM_RIGHT(17);

        /** The numeric code sent back to the native layer. */
        private final int code;

        /**
         * Creates a hit-test result with the given numeric code.
         *
         * @param code the Win32-compatible hit-test code
         */
        HitTestResult(int code) {
            this.code = code;
        }

        /**
         * Returns the numeric hit-test code.
         *
         * @return the code
         */
        public int getCode() {
            return code;
        }

        /**
         * Returns the {@code HitTestResult} for the given numeric code,
         * or {@code null} if no match is found.
         *
         * @param code the Win32-compatible hit-test code
         * @return the matching result, or {@code null}
         */
        public static HitTestResult fromCode(int code) {
            for (HitTestResult r : values()) {
                if (r.code == code) {
                    return r;
                }
            }
            return null;
        }
    }

    /**
     * Tests whether the given point (in logical pixels, relative to the
     * window's client area origin) falls within this region.
     *
     * @param px the x-coordinate of the point
     * @param py the y-coordinate of the point
     * @return {@code true} if the point is inside this region
     */
    public boolean contains(double px, double py) {
        return px >= x && px < x + width && py >= y && py < y + height;
    }

    // ── Factory Methods ──────────────────────────────────────────

    /**
     * Creates a titlebar (caption) region. Dragging inside this area
     * moves the window.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param w the width
     * @param h the height
     * @return a new {@code HitTestRegion} with {@link HitTestResult#CAPTION}
     */
    public static HitTestRegion titlebar(double x, double y, double w, double h) {
        return new HitTestRegion(HitTestResult.CAPTION, x, y, w, h);
    }

    /**
     * Creates a close-button region.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param w the width
     * @param h the height
     * @return a new {@code HitTestRegion} with {@link HitTestResult#CLOSE}
     */
    public static HitTestRegion close(double x, double y, double w, double h) {
        return new HitTestRegion(HitTestResult.CLOSE, x, y, w, h);
    }

    /**
     * Creates a maximize-button region.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param w the width
     * @param h the height
     * @return a new {@code HitTestRegion} with {@link HitTestResult#MAXIMIZE}
     */
    public static HitTestRegion maximize(double x, double y, double w, double h) {
        return new HitTestRegion(HitTestResult.MAXIMIZE, x, y, w, h);
    }

    /**
     * Creates a minimize-button region.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param w the width
     * @param h the height
     * @return a new {@code HitTestRegion} with {@link HitTestResult#MINIMIZE}
     */
    public static HitTestRegion minimize(double x, double y, double w, double h) {
        return new HitTestRegion(HitTestResult.MINIMIZE, x, y, w, h);
    }

    /**
     * Creates a client-area region. Clicks inside this area pass through
     * to the webview content.
     *
     * @param x the x-coordinate
     * @param y the y-coordinate
     * @param w the width
     * @param h the height
     * @return a new {@code HitTestRegion} with {@link HitTestResult#CLIENT}
     */
    public static HitTestRegion client(double x, double y, double w, double h) {
        return new HitTestRegion(HitTestResult.CLIENT, x, y, w, h);
    }
}
