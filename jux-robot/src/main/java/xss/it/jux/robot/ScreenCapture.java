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

import java.nio.file.Path;
import java.util.Objects;

/**
 * An immutable screenshot captured from the screen.
 *
 * <p>The pixel data is stored as a raw RGBA byte array (4 bytes per pixel,
 * row-major order). Pixels are immediately copied from the native buffer at
 * capture time, so there is no ongoing native resource to manage.</p>
 *
 * <p>This class provides utilities for pixel inspection, sub-region extraction,
 * and image file export (PNG, JPEG, BMP). Image encoding is performed by the
 * native Rust {@code image} crate — no AWT/Swing classes are used.</p>
 *
 * @author XDSSWAR
 * Created on 04/02/2026
 * Project: jux-toolkit
 */
public final class ScreenCapture {

    /** Number of bytes per pixel (RGBA). */
    private static final int BYTES_PER_PIXEL = 4;

    /** Default JPEG quality when none is specified. */
    private static final int DEFAULT_JPEG_QUALITY = 85;

    /** The capture width in physical pixels. */
    private final int width;

    /** The capture height in physical pixels. */
    private final int height;

    /** Raw RGBA pixel data: length = width * height * 4. */
    private final byte[] pixels;

    /**
     * Creates a new screen capture from raw pixel data.
     *
     * <p>Although public (required for cross-package access within the module),
     * this constructor is not part of the public API — instances are created
     * only by {@link Robot} via the native capture functions.</p>
     *
     * @param width  the image width in physical pixels
     * @param height the image height in physical pixels
     * @param pixels the RGBA pixel data (must be exactly {@code width * height * 4} bytes)
     * @throws IllegalArgumentException if dimensions are non-positive or data length mismatches
     */
    public ScreenCapture(int width, int height, byte[] pixels) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                    "dimensions must be positive: " + width + "x" + height
            );
        }
        int expected = width * height * BYTES_PER_PIXEL;
        if (pixels.length != expected) {
            throw new IllegalArgumentException(
                    "pixel data length mismatch: expected " + expected + ", got " + pixels.length
            );
        }
        this.width = width;
        this.height = height;
        this.pixels = pixels; // Owned — no external reference
    }

    /**
     * Returns the image width in physical pixels.
     *
     * @return the width
     */
    public int width() {
        return width;
    }

    /**
     * Returns the image height in physical pixels.
     *
     * @return the height
     */
    public int height() {
        return height;
    }

    /**
     * Returns a <em>defensive copy</em> of the raw RGBA pixel data.
     *
     * <p>Modifications to the returned array do not affect this capture.</p>
     *
     * @return a copy of the pixel data
     */
    public byte[] pixels() {
        return pixels.clone();
    }

    /**
     * Returns the color of the pixel at the given coordinates.
     *
     * @param x the horizontal coordinate (0-based, left to right)
     * @param y the vertical coordinate (0-based, top to bottom)
     * @return the pixel color
     * @throws IndexOutOfBoundsException if {@code (x, y)} is outside the image bounds
     */
    public Color pixelAt(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) {
            throw new IndexOutOfBoundsException(
                    "pixel (" + x + ", " + y + ") out of bounds for " + width + "x" + height + " image"
            );
        }
        int offset = (y * width + x) * BYTES_PER_PIXEL;
        return new Color(
                Byte.toUnsignedInt(pixels[offset]),
                Byte.toUnsignedInt(pixels[offset + 1]),
                Byte.toUnsignedInt(pixels[offset + 2]),
                Byte.toUnsignedInt(pixels[offset + 3])
        );
    }

    /**
     * Extracts a rectangular sub-region of this capture as a new {@code ScreenCapture}.
     *
     * @param x      the left edge of the region (0-based)
     * @param y      the top edge of the region (0-based)
     * @param w      the region width
     * @param h      the region height
     * @return a new {@code ScreenCapture} containing only the specified region
     * @throws IllegalArgumentException if the region extends beyond the image bounds
     *                                  or has non-positive dimensions
     */
    public ScreenCapture subRegion(int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) {
            throw new IllegalArgumentException("region dimensions must be positive: " + w + "x" + h);
        }
        if (x < 0 || y < 0 || x + w > width || y + h > height) {
            throw new IllegalArgumentException(
                    "region (" + x + ", " + y + ", " + w + "x" + h
                            + ") exceeds image bounds " + width + "x" + height
            );
        }

        byte[] regionPixels = new byte[w * h * BYTES_PER_PIXEL];
        for (int row = 0; row < h; row++) {
            int srcOffset = ((y + row) * width + x) * BYTES_PER_PIXEL;
            int dstOffset = row * w * BYTES_PER_PIXEL;
            System.arraycopy(pixels, srcOffset, regionPixels, dstOffset, w * BYTES_PER_PIXEL);
        }

        return new ScreenCapture(w, h, regionPixels);
    }

    /**
     * Encodes this capture as PNG bytes in memory (no file I/O).
     *
     * <p>This is fast for small images and produces a compact byte array
     * suitable for base64 encoding, data URLs, or writing to an output stream.</p>
     *
     * @return the PNG-encoded bytes
     * @throws RuntimeException if encoding fails
     */
    public byte[] toPngBytes() {
        return RobotNative.encodePng(pixels, width, height);
    }

    /**
     * Saves this capture as a PNG file.
     *
     * @param path the file path to save to
     * @throws NullPointerException if {@code path} is null
     * @throws RuntimeException     if the native save operation fails
     */
    public void saveAsPng(Path path) {
        Objects.requireNonNull(path, "path");
        RobotNative.savePng(pixels, width, height, path.toAbsolutePath().toString());
    }

    /**
     * Saves this capture as a JPEG file with default quality (85).
     *
     * @param path the file path to save to
     * @throws NullPointerException if {@code path} is null
     * @throws RuntimeException     if the native save operation fails
     */
    public void saveAsJpeg(Path path) {
        saveAsJpeg(path, DEFAULT_JPEG_QUALITY);
    }

    /**
     * Saves this capture as a JPEG file with the specified quality.
     *
     * @param path    the file path to save to
     * @param quality the JPEG quality (1–100; higher = better quality, larger file)
     * @throws NullPointerException     if {@code path} is null
     * @throws IllegalArgumentException if quality is outside 1–100
     * @throws RuntimeException         if the native save operation fails
     */
    public void saveAsJpeg(Path path, int quality) {
        Objects.requireNonNull(path, "path");
        if (quality < 1 || quality > 100) {
            throw new IllegalArgumentException("JPEG quality must be 1–100, got: " + quality);
        }
        RobotNative.saveJpeg(pixels, width, height, path.toAbsolutePath().toString(), quality);
    }

    /**
     * Saves this capture as a BMP file.
     *
     * @param path the file path to save to
     * @throws NullPointerException if {@code path} is null
     * @throws RuntimeException     if the native save operation fails
     */
    public void saveAsBmp(Path path) {
        Objects.requireNonNull(path, "path");
        RobotNative.saveBmp(pixels, width, height, path.toAbsolutePath().toString());
    }

    @Override
    public String toString() {
        return "ScreenCapture[" + width + "x" + height + ", " + pixels.length + " bytes]";
    }
}
