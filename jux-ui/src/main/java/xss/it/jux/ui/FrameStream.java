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
package xss.it.jux.ui;

import com.xss.it.jux.ui.ffi.FramesLib;

import java.lang.foreign.MemorySegment;
import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * A stream of raw video frames that a page can draw, such as a camera feed, without encoding or sockets.
 *
 * <p>Each {@link #publish} copies the frame once into native memory, where it waits as the latest frame. The page
 * fetches {@link #path()} on the {@code jux://} origin of a window that loaded its resources with
 * {@code loadResources}; the response is the latest frame, handed over without another copy, or
 * {@code 204 No Content} when there is no new frame since the last fetch. Frames the page does not fetch in time
 * are replaced, never queued.</p>
 *
 * <p>The response body is a 16-byte little-endian header, then tightly packed rows: bytes 0–3 {@code "JXF1"},
 * 4–7 width, 8–11 height, 12 the {@link PixelFormat} code, 13–15 zero. A page can upload the pixels to a WebGL
 * texture straight from the response's {@code ArrayBuffer} (offset 16); BGRA needs a red–blue swap in the
 * shader, as WebGL has no BGRA upload format.</p>
 *
 * <pre>{@code
 * try (FrameStream feed = FrameStream.open("camera-0")) {
 *     window.send("cameraFeed", feed.path());
 *     while (running) {
 *         feed.publish(frame, 640, 480, 640 * 4, FrameStream.PixelFormat.BGRA);
 *     }
 * }
 * }</pre>
 *
 * <p>Thread-safe: publish from the thread that produces the frames, never the UI thread.</p>
 */
public final class FrameStream implements AutoCloseable {

    /** Pixel layouts, with their header codes and bytes per pixel. */
    public enum PixelFormat {
        BGRA(0, 4), RGBA(1, 4), RGB(2, 3);

        private final byte code;
        private final int  bytesPerPixel;

        PixelFormat(int code, int bytesPerPixel) {
            this.code          = (byte) code;
            this.bytesPerPixel = bytesPerPixel;
        }

        public int bytesPerPixel() {
            return bytesPerPixel;
        }
    }

    /** Path prefix of frame streams on the {@code jux://} origin; must match c-abi/src/frames.rs. */
    public static final String PATH_PREFIX = "/__jux/frames/";

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private final String   name;
    private volatile boolean closed;

    private FrameStream(String name) {
        this.name = name;
    }

    /**
     * Opens a stream. Until its first frame, the page's fetches get {@code 204 No Content}.
     *
     * @param name {@code [A-Za-z0-9_-]{1,64}}, unique among open streams
     * @return the stream
     */
    public static FrameStream open(String name) {
        Objects.requireNonNull(name, "name");
        if (!NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("Frame stream names may only contain letters, digits, '-' and '_': " + name);
        }
        FramesLib.open(name);
        return new FrameStream(name);
    }

    public String name() {
        return name;
    }

    /** The path the page fetches frames from, relative to its {@code jux://} origin. */
    public String path() {
        return PATH_PREFIX + name;
    }

    /**
     * Publishes the latest frame.
     *
     * @param pixels the first pixel; native memory, or heap memory read in place
     * @param width  the width in pixels
     * @param height the height in pixels
     * @param stride bytes from one row to the next, at least {@code width * format.bytesPerPixel()}
     * @param format the pixel layout
     */
    public void publish(MemorySegment pixels, int width, int height, int stride, PixelFormat format) {
        Objects.requireNonNull(pixels, "pixels");
        Objects.requireNonNull(format, "format");
        if (closed) {
            throw new IllegalStateException("Frame stream " + name + " is closed");
        }
        if (width <= 0 || height <= 0 || stride < width * format.bytesPerPixel()) {
            throw new IllegalArgumentException("Bad frame size %dx%d, stride %d".formatted(width, height, stride));
        }
        long needed = (long) stride * (height - 1) + (long) width * format.bytesPerPixel();
        if (pixels.byteSize() < needed) {
            throw new IllegalArgumentException("Frame needs %d bytes; got %d".formatted(needed, pixels.byteSize()));
        }
        FramesLib.publish(name, pixels, width, height, stride, format.code);
    }

    /** Publishes the latest frame from a buffer, direct or heap, starting at its position. */
    public void publish(ByteBuffer pixels, int width, int height, int stride, PixelFormat format) {
        publish(MemorySegment.ofBuffer(pixels), width, height, stride, format);
    }

    /** Removes the stream; the page's fetches then get {@code 404 Not Found}. */
    @Override
    public void close() {
        if (!closed) {
            closed = true;
            FramesLib.close(name);
        }
    }
}
