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

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link AssetSource} and its sealed variants.
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class AssetSourceTest {

    @Test
    void classpath_atWebRoot_returnsWebPrefix() {
        AssetSource.Classpath source = AssetSource.Classpath.atWebRoot();
        assertEquals("/web", source.prefix(),
                "atWebRoot() should return a Classpath with prefix '/web'");
    }

    @Test
    void classpath_customPrefix_storesPrefix() {
        AssetSource.Classpath source = new AssetSource.Classpath("/static");
        assertEquals("/static", source.prefix());
    }

    @Test
    void directory_withPath_storesPath() {
        Path dir = Path.of("/tmp/assets");
        AssetSource.Directory source = new AssetSource.Directory(dir);
        assertEquals(dir, source.root());
    }

    @Test
    void devServer_withUri_storesUri() {
        URI uri = URI.create("http://localhost:5173");
        AssetSource.DevServer source = new AssetSource.DevServer(uri);
        assertEquals(uri, source.url());
    }

    @Test
    void sealedPermits_onlyThreeVariants() {
        // Verify that AssetSource is sealed and permits exactly 3 implementations
        Class<?>[] permitted = AssetSource.class.getPermittedSubclasses();
        assertNotNull(permitted, "AssetSource should be a sealed interface");
        assertEquals(3, permitted.length,
                "AssetSource should permit exactly 3 variants");

        // Verify the specific classes
        assertTrue(containsClass(permitted, AssetSource.Classpath.class));
        assertTrue(containsClass(permitted, AssetSource.Directory.class));
        assertTrue(containsClass(permitted, AssetSource.DevServer.class));
    }

    @Test
    void classpath_instanceOfAssetSource() {
        AssetSource source = AssetSource.Classpath.atWebRoot();
        assertInstanceOf(AssetSource.class, source);
        assertInstanceOf(AssetSource.Classpath.class, source);
    }

    @Test
    void directory_instanceOfAssetSource() {
        AssetSource source = new AssetSource.Directory(Path.of("."));
        assertInstanceOf(AssetSource.class, source);
        assertInstanceOf(AssetSource.Directory.class, source);
    }

    @Test
    void devServer_instanceOfAssetSource() {
        AssetSource source = new AssetSource.DevServer(URI.create("http://localhost:3000"));
        assertInstanceOf(AssetSource.class, source);
        assertInstanceOf(AssetSource.DevServer.class, source);
    }

    @Test
    void patternMatch_allVariantsCovered() {
        AssetSource classpath = AssetSource.Classpath.atWebRoot();
        AssetSource directory = new AssetSource.Directory(Path.of("/tmp"));
        AssetSource devServer = new AssetSource.DevServer(URI.create("http://localhost:8080"));

        assertEquals("classpath", matchSource(classpath));
        assertEquals("directory", matchSource(directory));
        assertEquals("devserver", matchSource(devServer));
    }

    /**
     * Helper that pattern-matches an {@link AssetSource} variant.
     */
    private String matchSource(AssetSource source) {
        return switch (source) {
            case AssetSource.Classpath _ -> "classpath";
            case AssetSource.Directory _ -> "directory";
            case AssetSource.DevServer _ -> "devserver";
        };
    }

    /**
     * Checks whether the given class array contains the specified class.
     */
    private boolean containsClass(Class<?>[] classes, Class<?> target) {
        for (Class<?> c : classes) {
            if (c.equals(target)) return true;
        }
        return false;
    }
}
