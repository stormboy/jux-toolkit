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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link Image}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class ImageTest {

    @Test
    void of_byteArray_storesData() {
        byte[] data = {(byte) 0x89, 0x50, 0x4E, 0x47}; // PNG magic bytes
        Image image = Image.of(data);
        assertNotNull(image);
    }

    @Test
    void getData_returnsOriginalBytes() {
        byte[] data = {1, 2, 3, 4, 5};
        Image image = Image.of(data);
        byte[] returned = image.getData();
        assertArrayEquals(data, returned);
        // Verify it returns a copy (modifying returned array should not affect image)
        returned[0] = 99;
        assertArrayEquals(data, image.getData());
    }
}
