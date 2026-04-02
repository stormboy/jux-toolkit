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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import xss.it.jux.ui.gui.Window;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link HostServices}.
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
class HostServicesTest {

    /** A concrete Application subclass for testing. */
    static class TestApp extends Application<Window> {
        @Override
        public void start(Window window) {}
    }

    private HostServices hostServices;

    @BeforeEach
    void setUp() {
        hostServices = new HostServices(TestApp.class);
    }

    // ── Constructor ──

    @Test
    void constructor_nullAppClass_throwsNPE() {
        assertThrows(NullPointerException.class, () -> new HostServices(null));
    }

    @Test
    void constructor_validAppClass_createsInstance() {
        assertNotNull(hostServices);
    }

    // ── getCodeBase ──

    @Test
    void getCodeBase_returnsNonNull() {
        String codeBase = hostServices.getCodeBase();
        assertNotNull(codeBase);
    }

    @Test
    void getCodeBase_returnsStringNotContainingNull() {
        // Should return a valid URI string or empty, never literal "null"
        String codeBase = hostServices.getCodeBase();
        assertFalse(codeBase.contains("null"), "Code base should not contain 'null': " + codeBase);
    }

    // ── getDocumentBase ──

    @Test
    void getDocumentBase_returnsNonNull() {
        String docBase = hostServices.getDocumentBase();
        assertNotNull(docBase);
    }

    @Test
    void getDocumentBase_returnsUriEndingWithSlash() {
        String docBase = hostServices.getDocumentBase();
        assertTrue(docBase.endsWith("/"), "Document base should end with /: " + docBase);
    }

    @Test
    void getDocumentBase_matchesWorkingDirectory() {
        String expected = new File(System.getProperty("user.dir")).toURI().toString();
        assertEquals(expected, hostServices.getDocumentBase());
    }

    @Test
    void getDocumentBase_startsWithFileScheme() {
        String docBase = hostServices.getDocumentBase();
        assertTrue(docBase.startsWith("file:"), "Document base should start with file:: " + docBase);
    }

    // ── resolveURI ──

    @Test
    void resolveURI_nullBase_throwsNPE() {
        assertThrows(NullPointerException.class, () -> hostServices.resolveURI(null, "rel"));
    }

    @Test
    void resolveURI_nullRel_throwsNPE() {
        assertThrows(NullPointerException.class, () -> hostServices.resolveURI("http://example.com/", null));
    }

    @Test
    void resolveURI_relativePathAgainstBase_resolvesCorrectly() {
        String resolved = hostServices.resolveURI("http://example.com/app/", "images/icon.png");
        assertEquals("http://example.com/app/images/icon.png", resolved);
    }

    @Test
    void resolveURI_absoluteRelUri_overridesBase() {
        String resolved = hostServices.resolveURI("http://example.com/app/", "http://other.com/page");
        assertEquals("http://other.com/page", resolved);
    }

    @Test
    void resolveURI_emptyRel_returnsBase() {
        String resolved = hostServices.resolveURI("http://example.com/app/", "");
        assertEquals("http://example.com/app/", resolved);
    }

    @Test
    void resolveURI_parentTraversal_resolvesCorrectly() {
        String resolved = hostServices.resolveURI("http://example.com/app/v2/", "../images/logo.png");
        assertEquals("http://example.com/app/images/logo.png", resolved);
    }

    @Test
    void resolveURI_invalidBase_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> hostServices.resolveURI("://invalid", "rel"));
    }

    @Test
    void resolveURI_fileScheme_resolvesCorrectly() {
        String base = "file:///home/user/app/";
        String resolved = hostServices.resolveURI(base, "config/settings.json");
        assertTrue(resolved.startsWith("file:"), "Should preserve file scheme");
        assertTrue(resolved.endsWith("config/settings.json"), "Should append relative path");
    }

    @Test
    void resolveURI_againstDocumentBase_producesAbsoluteUri() {
        String docBase = hostServices.getDocumentBase();
        String resolved = hostServices.resolveURI(docBase, "assets/style.css");
        assertTrue(resolved.startsWith("file:"), "Resolved URI should start with file:");
        assertTrue(resolved.endsWith("assets/style.css"), "Resolved URI should end with relative path");
    }

    // ── showDocument ──

    @Test
    void showDocument_nullUri_throwsNPE() {
        assertThrows(NullPointerException.class, () -> hostServices.showDocument(null));
    }

    @Test
    void showDocument_emptyUri_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> hostServices.showDocument(""));
    }

    @Test
    void showDocument_blankUri_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> hostServices.showDocument("   "));
    }

    @Test
    void showDocument_invalidUri_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> hostServices.showDocument("://bad uri"));
    }

    // Note: We don't test the actual browser opening (showDocument with a valid URI)
    // because that would open a real browser window in CI. The validation logic
    // above covers the input checking thoroughly.

    // ── toString ──

    @Test
    void toString_includesClassName() {
        String str = hostServices.toString();
        assertTrue(str.contains("TestApp"), "toString should include app class name: " + str);
    }

    @Test
    void toString_includesHostServicesPrefix() {
        String str = hostServices.toString();
        assertTrue(str.startsWith("HostServices["), "toString should start with HostServices[: " + str);
    }
}
