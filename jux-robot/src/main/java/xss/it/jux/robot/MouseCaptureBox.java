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

import java.util.Base64;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;

/**
 * A live magnifier that continuously captures a rectangular region of the
 * screen centered on the mouse cursor.
 *
 * <p>The capture box follows the cursor in real-time, producing a stream of
 * {@link Frame} objects at a configurable frame rate. Each frame contains the
 * raw RGBA pixel data, the cursor position, and the pixel color under the
 * cursor. Consumers can display the frame zoomed/scaled for a magnifier effect.</p>
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * MouseCaptureBox box = MouseCaptureBox.builder()
 *     .captureSize(80, 80)    // 80x80 pixel capture region
 *     .frameRate(30)          // 30 fps
 *     .build();
 *
 * box.start(robot, (frame, error) -> {
 *     if (frame != null) {
 *         // Display frame.pixels() scaled up for magnifier effect
 *         String base64 = frame.toBase64Png();
 *         // ... update UI with zoomed image
 *     }
 * });
 *
 * // Later:
 * box.stop();
 * }</pre>
 *
 * <p><strong>Thread safety:</strong> The capture loop runs on a dedicated virtual
 * thread. The callback is invoked on that thread — callers must dispatch to the
 * UI thread if needed.</p>
 *
 * @author XDSSWAR
 * Created on 04/02/2026
 * Project: jux-toolkit
 */
public final class MouseCaptureBox {

    /** Default capture region width in logical pixels. */
    private static final int DEFAULT_WIDTH = 80;

    /** Default capture region height in logical pixels. */
    private static final int DEFAULT_HEIGHT = 80;

    /** Default frame rate in frames per second. */
    private static final int DEFAULT_FPS = 20;

    /** The capture region width in logical pixels. */
    private final int captureWidth;

    /** The capture region height in logical pixels. */
    private final int captureHeight;

    /** Target interval between frames in milliseconds. */
    private final long frameIntervalMs;

    /** Whether the capture loop is currently running. */
    private final AtomicBoolean running = new AtomicBoolean(false);

    /**
     * Private constructor — use {@link #builder()}.
     */
    private MouseCaptureBox(int captureWidth, int captureHeight, int frameRate) {
        this.captureWidth = captureWidth;
        this.captureHeight = captureHeight;
        this.frameIntervalMs = 1000L / Math.max(1, Math.min(frameRate, 60));
    }

    /**
     * Creates a new builder for configuring a {@code MouseCaptureBox}.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns whether the capture loop is currently running.
     *
     * @return {@code true} if running
     */
    public boolean isRunning() {
        return running.get();
    }

    /**
     * Returns the capture region width.
     *
     * @return width in logical pixels
     */
    public int captureWidth() {
        return captureWidth;
    }

    /**
     * Returns the capture region height.
     *
     * @return height in logical pixels
     */
    public int captureHeight() {
        return captureHeight;
    }

    /**
     * Starts the live capture loop on a virtual thread.
     *
     * <p>On each frame, the region centered on the current mouse position is
     * captured and delivered to the callback. If capture fails for a frame
     * (e.g., cursor between monitors), the error string is delivered instead.</p>
     *
     * @param robot    the robot instance to use for capture
     * @param callback receives {@code (frame, null)} on success or
     *                 {@code (null, errorMessage)} on failure
     * @throws NullPointerException  if {@code robot} or {@code callback} is null
     * @throws IllegalStateException if already running
     */
    public void start(Robot robot, BiConsumer<Frame, String> callback) {
        Objects.requireNonNull(robot, "robot");
        Objects.requireNonNull(callback, "callback");
        if (!running.compareAndSet(false, true)) {
            throw new IllegalStateException("MouseCaptureBox is already running");
        }

        Thread.ofVirtual().name("mouse-capture-box").start(() -> {
            while (running.get()) {
                long start = System.nanoTime();
                try {
                    MousePosition pos = robot.mousePosition();
                    int x = pos.x() - captureWidth / 2;
                    int y = pos.y() - captureHeight / 2;

                    ScreenCapture capture = robot.captureRegion(
                            x, y, captureWidth, captureHeight);

                    Color centerColor = null;
                    try {
                        centerColor = robot.pixelColor(pos.x(), pos.y());
                    } catch (Exception ignored) {
                        // Pixel color may fail on monitor edges
                    }

                    callback.accept(
                            new Frame(capture, pos, centerColor, captureWidth, captureHeight),
                            null);
                } catch (Exception e) {
                    callback.accept(null, e.getMessage());
                }

                // Sleep for remaining frame time
                long elapsed = (System.nanoTime() - start) / 1_000_000;
                long sleepMs = frameIntervalMs - elapsed;
                if (sleepMs > 0) {
                    try {
                        Thread.sleep(sleepMs);
                    } catch (InterruptedException ie) {
                        running.set(false);
                        break;
                    }
                }
            }
        });
    }

    /**
     * Stops the capture loop. Safe to call even if not running.
     */
    public void stop() {
        running.set(false);
    }

    // ── Frame ───────────────────────────────────────────────────

    /**
     * A single frame from the capture box: the captured region, cursor position,
     * and center pixel color.
     *
     * @param capture       the captured screen region (RGBA pixels)
     * @param cursorPosition the cursor position at capture time
     * @param centerColor   the color of the pixel under the cursor (may be null)
     * @param logicalWidth  the requested capture width in logical pixels
     * @param logicalHeight the requested capture height in logical pixels
     */
    public record Frame(
            ScreenCapture capture,
            MousePosition cursorPosition,
            Color centerColor,
            int logicalWidth,
            int logicalHeight
    ) {

        /**
         * Returns the raw RGBA pixels of the captured region.
         *
         * @return the pixel data
         */
        public byte[] pixels() {
            return capture.pixels();
        }

        /**
         * Returns the capture width in physical pixels.
         *
         * @return physical width
         */
        public int width() {
            return capture.width();
        }

        /**
         * Returns the capture height in physical pixels.
         *
         * @return physical height
         */
        public int height() {
            return capture.height();
        }

        /**
         * Encodes the raw RGBA pixel data as a base64 string suitable for
         * use with an HTML Canvas {@code ImageData}.
         *
         * <p>The returned string can be decoded in JavaScript with
         * {@code atob()} and used to create an {@code ImageData} for
         * direct canvas rendering — no PNG encode/decode overhead.</p>
         *
         * @return base64-encoded RGBA byte array
         */
        public String toBase64Rgba() {
            return Base64.getEncoder().encodeToString(capture.pixels());
        }

        /**
         * Encodes the capture as a PNG and returns it as a base64 string.
         *
         * <p>The returned string can be used directly in a data URL:
         * {@code "data:image/png;base64," + frame.toBase64Png()}. This
         * produces higher quality output than raw RGBA when displayed in
         * an {@code <img>} element because the browser uses its native
         * high-quality image scaling.</p>
         *
         * @return base64-encoded PNG bytes
         */
        public String toBase64Png() {
            return Base64.getEncoder().encodeToString(capture.toPngBytes());
        }

        /**
         * Saves the captured frame as a PNG file.
         *
         * @param path the file path to save to
         * @see ScreenCapture#saveAsPng(java.nio.file.Path)
         */
        public void saveAsPng(java.nio.file.Path path) {
            capture.saveAsPng(path);
        }

        /**
         * Saves the captured frame as a JPEG file.
         *
         * @param path    the file path to save to
         * @param quality JPEG quality (1–100)
         * @see ScreenCapture#saveAsJpeg(java.nio.file.Path, int)
         */
        public void saveAsJpeg(java.nio.file.Path path, int quality) {
            capture.saveAsJpeg(path, quality);
        }

        /**
         * Saves the captured frame as a BMP file.
         *
         * @param path the file path to save to
         * @see ScreenCapture#saveAsBmp(java.nio.file.Path)
         */
        public void saveAsBmp(java.nio.file.Path path) {
            capture.saveAsBmp(path);
        }
    }

    // ── Builder ─────────────────────────────────────────────────

    /**
     * Builder for {@link MouseCaptureBox}.
     */
    public static final class Builder {

        private int width = DEFAULT_WIDTH;
        private int height = DEFAULT_HEIGHT;
        private int fps = DEFAULT_FPS;

        private Builder() {}

        /**
         * Sets the capture region size in logical pixels.
         *
         * @param width  the width (clamped to 10–500)
         * @param height the height (clamped to 10–500)
         * @return this builder
         */
        public Builder captureSize(int width, int height) {
            this.width = Math.max(10, Math.min(width, 500));
            this.height = Math.max(10, Math.min(height, 500));
            return this;
        }

        /**
         * Sets the target frame rate.
         *
         * @param fps frames per second (clamped to 1–60)
         * @return this builder
         */
        public Builder frameRate(int fps) {
            this.fps = Math.max(1, Math.min(fps, 60));
            return this;
        }

        /**
         * Builds the {@code MouseCaptureBox}.
         *
         * @return a new capture box
         */
        public MouseCaptureBox build() {
            return new MouseCaptureBox(width, height, fps);
        }
    }
}
