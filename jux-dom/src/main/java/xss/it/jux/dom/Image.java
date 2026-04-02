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

package xss.it.jux.dom;

/**
 * Typed interface for HTML {@code <img>} elements, providing access to
 * image-specific properties such as the source URL, alternative text,
 * natural dimensions, and load status.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface Image extends Element {

    /**
     * Returns the {@code src} attribute of this image element.
     *
     * @return the image source URL
     */
    String getSrc();

    /**
     * Sets the {@code src} attribute of this image element.
     *
     * @param src the image source URL; must not be {@code null}
     * @return this element for fluent chaining
     */
    Image setSrc(String src);

    /**
     * Returns the {@code alt} attribute of this image element.
     *
     * @return the alternative text
     */
    String getAlt();

    /**
     * Sets the {@code alt} attribute of this image element.
     *
     * @param alt the alternative text; must not be {@code null}
     * @return this element for fluent chaining
     */
    Image setAlt(String alt);

    /**
     * Returns the intrinsic width of the image in pixels, as reported by the
     * browser once the image has loaded.
     *
     * @return the natural width in pixels, or {@code 0} if not yet loaded
     */
    int getNaturalWidth();

    /**
     * Returns the intrinsic height of the image in pixels, as reported by the
     * browser once the image has loaded.
     *
     * @return the natural height in pixels, or {@code 0} if not yet loaded
     */
    int getNaturalHeight();

    /**
     * Returns whether the image has finished loading.
     *
     * @return {@code true} if the image is fully loaded
     */
    boolean isComplete();
}
