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

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/**
 * Simple image wrapper for window icons.
 *
 * <p>An {@code Image} holds raw image bytes (PNG, JPEG, ICO, etc.) that can
 * be used as a window icon via {@link xss.it.jux.ui.gui.Window#getIcons()}.
 * Images can be loaded from classpath resources or provided as raw byte arrays.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * // Load from classpath
 * Image icon = Image.of("/icons/app-icon.png");
 * window.getIcons().add(icon);
 *
 * // From raw bytes
 * byte[] pngData = ...;
 * Image icon = Image.of(pngData);
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class Image {

    /**
     * The raw image byte data.
     */
    private final byte[] data;

    /**
     * Constructs an {@code Image} from raw byte data.
     *
     * @param data the image bytes; must not be {@code null} or empty
     */
    private Image(byte[] data) {
        this.data = data;
    }

    /**
     * Creates an {@code Image} by loading a classpath resource.
     *
     * @param classpathResource the classpath resource path (e.g., {@code "/icons/app.png"})
     * @return the loaded image
     * @throws NullPointerException     if {@code classpathResource} is {@code null}
     * @throws IllegalArgumentException if the resource cannot be found or read
     */
    public static Image of(String classpathResource) {
        Objects.requireNonNull(classpathResource, "classpathResource");
        try (InputStream in = Image.class.getResourceAsStream(classpathResource)) {
            if (in == null) {
                throw new IllegalArgumentException(
                    "Classpath resource not found: " + classpathResource);
            }
            return new Image(in.readAllBytes());
        } catch (IOException e) {
            throw new IllegalArgumentException(
                "Failed to read classpath resource: " + classpathResource, e);
        }
    }

    /**
     * Creates an {@code Image} from raw byte data (PNG, JPEG, ICO, etc.).
     *
     * @param imageData the raw image bytes; must not be {@code null} or empty
     * @return the image
     * @throws NullPointerException     if {@code imageData} is {@code null}
     * @throws IllegalArgumentException if {@code imageData} is empty
     */
    public static Image of(byte[] imageData) {
        Objects.requireNonNull(imageData, "imageData");
        if (imageData.length == 0) {
            throw new IllegalArgumentException("Image data must not be empty");
        }
        return new Image(imageData.clone());
    }

    /**
     * Returns the raw image byte data.
     *
     * <p>The returned array is a copy — modifications will not affect this image.</p>
     *
     * @return a copy of the image bytes
     */
    public byte[] getData() {
        return data.clone();
    }

    /**
     * Returns the raw image byte data without copying.
     *
     * <p>This method is intended for internal use by the framework. Callers
     * must not modify the returned array.</p>
     *
     * @return the image bytes (not copied)
     */
    byte[] dataRef() {
        return data;
    }
}
