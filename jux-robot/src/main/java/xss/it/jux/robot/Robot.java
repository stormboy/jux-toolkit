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

package xss.it.jux.robot;

import com.xss.it.jux.robot.RobotNative;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Desktop automation entry point — provides programmatic control over mouse,
 * keyboard, and screen operations.
 *
 * <p>All platform-specific work is performed in native Rust code accessed via
 * the Panama FFI layer. <strong>No AWT or Swing classes are used.</strong></p>
 *
 * <h2>Creating a Robot</h2>
 * <pre>{@code
 * Robot robot = Robot.create();
 * }</pre>
 *
 * <h2>Mouse Control</h2>
 * <pre>{@code
 * robot.mouseMove(500, 300);
 * robot.mouseClick(MouseButton.LEFT);
 * robot.mouseMoveSmoothly(800, 600, Duration.ofMillis(500));
 * robot.mouseScroll(0, -3);  // scroll up 3 notches
 * }</pre>
 *
 * <h2>Keyboard Control</h2>
 * <pre>{@code
 * robot.keyType(KeyCode.ENTER);
 * robot.typeText("Hello, World!");
 *
 * // Ctrl+C
 * robot.keyPress(KeyCode.CONTROL_LEFT);
 * robot.keyType(KeyCode.C);
 * robot.keyRelease(KeyCode.CONTROL_LEFT);
 * }</pre>
 *
 * <h2>Screen Capture</h2>
 * <pre>{@code
 * ScreenCapture capture = robot.captureScreen();
 * Color pixel = capture.pixelAt(100, 200);
 * capture.saveAsPng(Path.of("screenshot.png"));
 *
 * Color c = robot.pixelColor(500, 400);
 * List<ScreenInfo> monitors = robot.screens();
 * }</pre>
 *
 * <p><strong>Thread safety:</strong> Robot methods may be called from any thread.
 * The native layer uses a global mutex to serialize access to the underlying
 * input simulation library.</p>
 *
 * @author XDSSWAR
 * Created on 04/02/2026
 * Project: jux-toolkit
 */
public final class Robot {

    /**
     * Private constructor — use {@link #create()} factory method.
     */
    private Robot() {
        // Empty — native library is loaded lazily on first native call
        // via RobotNative's static initializer
    }

    /**
     * Creates a new {@code Robot} instance.
     *
     * <p>The native library is loaded lazily on the first operation that
     * requires it (any mouse, keyboard, or screen method). If the native
     * library cannot be loaded, those methods will throw
     * {@link UnsatisfiedLinkError}.</p>
     *
     * @return a new robot instance
     */
    public static Robot create() {
        return new Robot();
    }

    // ── Mouse Operations ────────────────────────────────────────

    /**
     * Moves the mouse cursor to the given absolute screen coordinates.
     *
     * <p>Coordinates are in logical (unscaled) pixels using the virtual desktop
     * coordinate system. On multi-monitor setups, coordinates may extend beyond
     * the primary monitor's bounds.</p>
     *
     * @param x the horizontal position
     * @param y the vertical position
     */
    public void mouseMove(int x, int y) {
        RobotNative.mouseMove(x, y);
    }

    /**
     * Moves the mouse cursor smoothly to the target coordinates over the
     * specified duration, using ease-in-out interpolation.
     *
     * @param x        the target horizontal position
     * @param y        the target vertical position
     * @param duration the animation duration (clamped to 0–10 seconds)
     * @throws NullPointerException if {@code duration} is null
     */
    public void mouseMoveSmoothly(int x, int y, Duration duration) {
        Objects.requireNonNull(duration, "duration");
        int millis = (int) Math.min(duration.toMillis(), 10_000);
        RobotNative.mouseMoveSmoothly(x, y, millis);
    }

    /**
     * Simulates a single mouse button click (press + release) at the current
     * cursor position.
     *
     * @param button the button to click
     * @throws NullPointerException if {@code button} is null
     */
    public void mouseClick(MouseButton button) {
        Objects.requireNonNull(button, "button");
        RobotNative.mouseClick(button.nativeCode());
    }

    /**
     * Simulates a double-click at the current cursor position.
     *
     * @param button the button to double-click
     * @throws NullPointerException if {@code button} is null
     */
    public void mouseDoubleClick(MouseButton button) {
        Objects.requireNonNull(button, "button");
        RobotNative.mouseDoubleClick(button.nativeCode());
    }

    /**
     * Presses a mouse button down without releasing it.
     *
     * <p>Pair with {@link #mouseRelease(MouseButton)} to complete the gesture.</p>
     *
     * @param button the button to press
     * @throws NullPointerException if {@code button} is null
     */
    public void mousePress(MouseButton button) {
        Objects.requireNonNull(button, "button");
        RobotNative.mousePress(button.nativeCode());
    }

    /**
     * Releases a previously pressed mouse button.
     *
     * @param button the button to release
     * @throws NullPointerException if {@code button} is null
     */
    public void mouseRelease(MouseButton button) {
        Objects.requireNonNull(button, "button");
        RobotNative.mouseRelease(button.nativeCode());
    }

    /**
     * Scrolls the mouse wheel by the given deltas.
     *
     * @param deltaX horizontal scroll amount (positive = right)
     * @param deltaY vertical scroll amount (positive = down/away from user)
     */
    public void mouseScroll(int deltaX, int deltaY) {
        RobotNative.mouseScroll(deltaX, deltaY);
    }

    /**
     * Simulates a mouse drag from one screen position to another.
     *
     * <p>The operation moves the cursor to the start position, presses the button,
     * smoothly moves to the end position, then releases the button.</p>
     *
     * @param fromX  the start horizontal position
     * @param fromY  the start vertical position
     * @param toX    the end horizontal position
     * @param toY    the end vertical position
     * @param button the button to hold during the drag
     * @throws NullPointerException if {@code button} is null
     */
    public void mouseDrag(int fromX, int fromY, int toX, int toY, MouseButton button) {
        Objects.requireNonNull(button, "button");
        RobotNative.mouseDrag(fromX, fromY, toX, toY, button.nativeCode());
    }

    /**
     * Returns the current mouse cursor position.
     *
     * @return the cursor position in logical screen coordinates
     */
    public MousePosition mousePosition() {
        return RobotNative.mousePosition();
    }

    // ── Keyboard Operations ─────────────────────────────────────

    /**
     * Presses a key down without releasing it.
     *
     * <p>Pair with {@link #keyRelease(KeyCode)} to complete the gesture.
     * Useful for modifier key combinations.</p>
     *
     * @param key the key to press
     * @throws NullPointerException if {@code key} is null
     */
    public void keyPress(KeyCode key) {
        Objects.requireNonNull(key, "key");
        RobotNative.keyPress(key.nativeCode());
    }

    /**
     * Releases a previously pressed key.
     *
     * @param key the key to release
     * @throws NullPointerException if {@code key} is null
     */
    public void keyRelease(KeyCode key) {
        Objects.requireNonNull(key, "key");
        RobotNative.keyRelease(key.nativeCode());
    }

    /**
     * Types a key (press then release).
     *
     * @param key the key to type
     * @throws NullPointerException if {@code key} is null
     */
    public void keyType(KeyCode key) {
        Objects.requireNonNull(key, "key");
        RobotNative.keyType(key.nativeCode());
    }

    /**
     * Types an entire text string.
     *
     * <p>This is the preferred way to enter text rather than sending individual
     * key codes, because the native layer handles keyboard layout translation
     * and Unicode characters correctly.</p>
     *
     * @param text the text to type
     * @throws NullPointerException if {@code text} is null
     */
    public void typeText(String text) {
        Objects.requireNonNull(text, "text");
        if (!text.isEmpty()) {
            RobotNative.typeText(text);
        }
    }

    // ── Screen Operations ───────────────────────────────────────

    /**
     * Captures the entire primary screen.
     *
     * @return the screen capture
     * @throws RuntimeException if the capture fails
     */
    public ScreenCapture captureScreen() {
        return RobotNative.captureScreen(-1);
    }

    /**
     * Captures the entire screen of the specified monitor.
     *
     * @param monitorIndex the zero-based monitor index
     * @return the screen capture
     * @throws RuntimeException if the index is out of range or capture fails
     */
    public ScreenCapture captureScreen(int monitorIndex) {
        return RobotNative.captureScreen(monitorIndex);
    }

    /**
     * Captures a rectangular region of the primary screen.
     *
     * @param x      the left edge in physical pixels
     * @param y      the top edge in physical pixels
     * @param width  the region width
     * @param height the region height
     * @return the screen capture of the region
     * @throws IllegalArgumentException if width or height is non-positive
     * @throws RuntimeException         if the capture fails
     */
    public ScreenCapture captureRegion(int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                    "region dimensions must be positive: " + width + "x" + height
            );
        }
        return RobotNative.captureRegion(x, y, width, height);
    }

    /**
     * Returns the color of a single pixel at the given screen coordinates.
     *
     * @param x the horizontal coordinate in physical pixels
     * @param y the vertical coordinate in physical pixels
     * @return the pixel color
     * @throws RuntimeException if the coordinates are out of bounds or sampling fails
     */
    public Color pixelColor(int x, int y) {
        return RobotNative.pixelColor(x, y);
    }

    /**
     * Returns information about all connected monitors.
     *
     * @return an unmodifiable list of screen information records
     * @throws RuntimeException if monitor enumeration fails
     */
    public List<ScreenInfo> screens() {
        return RobotNative.screens();
    }

    // ── Global Hotkeys ─────────────────────────────────────────

    /**
     * Registers a system-wide global hotkey.
     *
     * <p>The hotkey fires even when the application window is <strong>not
     * focused</strong>. The listener is invoked on a virtual thread.</p>
     *
     * <p>This is a convenience wrapper around
     * {@link GlobalHotkey#register(KeyCode, HotkeyListener, Modifier...)}.</p>
     *
     * @param key       the primary key
     * @param listener  the callback to invoke on hotkey press
     * @param modifiers zero or more modifier keys
     * @return a handle that unregisters the hotkey when {@link GlobalHotkey#close() closed}
     * @throws NullPointerException if any argument is null
     * @throws RuntimeException     if registration fails
     * @see GlobalHotkey
     */
    public GlobalHotkey registerHotkey(KeyCode key, HotkeyListener listener, Modifier... modifiers) {
        return GlobalHotkey.register(key, listener, modifiers);
    }

    // ── Utility ─────────────────────────────────────────────────

    /**
     * Pauses execution for the specified duration.
     *
     * <p>This is a convenience method that delegates to the native sleep
     * implementation, avoiding the need to handle {@code InterruptedException}
     * from {@code Thread.sleep}.</p>
     *
     * @param duration the time to wait
     * @throws NullPointerException if {@code duration} is null
     */
    public void delay(Duration duration) {
        Objects.requireNonNull(duration, "duration");
        int millis = (int) Math.min(duration.toMillis(), Integer.MAX_VALUE);
        if (millis > 0) {
            RobotNative.delay(millis);
        }
    }
}
