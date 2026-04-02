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

package com.xss.it.jux.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link Platform}.
 *
 * @author XDSSWAR
 */
class PlatformTest {

    @Test
    void getOS_returnsNonNull() {
        assertNotNull(Platform.getOS(), "getOS() must never return null");
    }

    @Test
    void getOS_calledTwice_returnsSameInstance() {
        Platform.OS first = Platform.getOS();
        Platform.OS second = Platform.getOS();
        assertSame(first, second, "getOS() should return the same cached enum constant");
    }

    @Test
    void getArch_returnsNonNull() {
        assertNotNull(Platform.getArch(), "getArch() must never return null");
    }

    @Test
    void getArch_calledTwice_returnsSameInstance() {
        Platform.Arch first = Platform.getArch();
        Platform.Arch second = Platform.getArch();
        assertSame(first, second, "getArch() should return the same cached enum constant");
    }

    @Test
    void isWindows_or_isMacOS_or_isLinux_atLeastOneTrue() {
        boolean detected = Platform.isWindows() || Platform.isMacOS() || Platform.isLinux();
        // On any standard CI or developer machine at least one should be true.
        // Only UNKNOWN would make all three false — acceptable but unlikely.
        Platform.OS os = Platform.getOS();
        if (os != Platform.OS.UNKNOWN) {
            assertTrue(detected, "At least one of isWindows/isMacOS/isLinux should be true on a known platform");
        }
    }

    @Test
    void nativeLibraryName_returnsNonEmpty() {
        String name = Platform.nativeLibraryName();
        assertNotNull(name);
        assertFalse(name.isEmpty(), "nativeLibraryName() must not be empty");
    }

    @Test
    void nativeLibraryName_containsCorrectExtension() {
        String name = Platform.nativeLibraryName();
        Platform.OS os = Platform.getOS();
        switch (os) {
            case WINDOWS -> assertTrue(name.endsWith(".dll"), "Expected .dll on Windows, got: " + name);
            case MACOS -> assertTrue(name.endsWith(".dylib"), "Expected .dylib on macOS, got: " + name);
            case LINUX -> assertTrue(name.endsWith(".so"), "Expected .so on Linux, got: " + name);
            case UNKNOWN -> assertTrue(name.endsWith(".so"), "Expected .so for unknown OS, got: " + name);
        }
    }

    @Test
    void juxHome_returnsPathInUserHome() throws IOException {
        Path home = Platform.juxHome();
        String userHome = System.getProperty("user.home");
        assertTrue(home.startsWith(Paths.get(userHome)),
                "juxHome() should be under user.home, got: " + home);
        assertTrue(home.getFileName().toString().equals(".jux-toolkit"),
                "juxHome() directory name should be .jux-toolkit");
    }

    @Test
    void juxHome_directoryExists() throws IOException {
        Path home = Platform.juxHome();
        assertTrue(Files.exists(home), "juxHome() should create the directory if absent");
        assertTrue(Files.isDirectory(home), "juxHome() path should be a directory");
    }

    @Test
    void juxHome_calledTwice_returnsSamePath() throws IOException {
        Path first = Platform.juxHome();
        Path second = Platform.juxHome();
        assertEquals(first, second, "juxHome() should return the same path on repeated calls");
    }

    @Test
    void nativeLibraryPath_containsLibSubdir() throws IOException {
        Path libPath = Platform.nativeLibraryPath();
        // The parent directory should be named "lib"
        assertNotNull(libPath.getParent());
        assertEquals("lib", libPath.getParent().getFileName().toString(),
                "nativeLibraryPath() should reside inside a 'lib' subdirectory");
        // The lib dir should exist (created by the method)
        assertTrue(Files.isDirectory(libPath.getParent()),
                "The lib subdirectory should be created by nativeLibraryPath()");
    }

    @Test
    void resourcePath_startsWithSlash() {
        String path = Platform.resourcePath();
        assertTrue(path.startsWith("/"), "resourcePath() should start with '/', got: " + path);
    }

    @Test
    void resourcePath_containsOsAndArch() {
        String path = Platform.resourcePath();
        String os = Platform.getOS().name().toLowerCase();
        String arch = Platform.getArch().name().toLowerCase();
        assertTrue(path.contains(os),
                "resourcePath() should contain the OS name '" + os + "', got: " + path);
        assertTrue(path.contains(arch),
                "resourcePath() should contain the arch name '" + arch + "', got: " + path);
    }
}
