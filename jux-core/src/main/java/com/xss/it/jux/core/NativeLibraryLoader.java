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

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Properties;

/**
 * Handles extraction and loading of the JUX native library.
 * <p>
 * The loader follows a two-phase strategy:
 * </p>
 * <ol>
 *   <li><strong>Extraction</strong> — The native library bundled as a classpath resource
 *       (inside the JAR) is copied to the JUX home directory
 *       ({@code ~/.jux-toolkit/lib/}). If a cached copy already exists on disk with the
 *       same file size as the bundled resource, extraction is skipped to avoid unnecessary
 *       I/O on repeated invocations.</li>
 *   <li><strong>Loading</strong> — The extracted file is loaded into the JVM via
 *       {@link System#load(String)}.</li>
 * </ol>
 * <p>
 * Loading is thread-safe and guaranteed to happen at most once per JVM lifetime.
 * A {@code volatile} flag combined with a synchronized block ensures correct
 * double-checked locking semantics.
 * </p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class NativeLibraryLoader {

    /**
     * Flag indicating whether the native library has been successfully loaded.
     * Marked {@code volatile} to ensure visibility across threads in the
     * double-checked locking pattern.
     */
    private static volatile boolean loaded = false;

    /**
     * Lock object used to synchronize the library loading process.
     */
    private static final Object LOCK = new Object();

    /**
     * Private constructor to prevent instantiation of this utility class.
     */
    private NativeLibraryLoader() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Extracts the native library and launcher from the classpath and loads the library
     * into the JVM.
     * <p>
     * This method is thread-safe. If the library has already been loaded, subsequent
     * calls return immediately. The extraction step is skipped when a cached copy
     * on disk matches the size of the bundled resource.
     * </p>
     * <p>
     * The launcher executable ({@code jux-launcher.exe} on Windows, {@code jux-launcher}
     * on Unix) is also extracted alongside the native library to
     * {@code ~/.jux-toolkit/lib/}. If the launcher resource is not found in the JAR
     * (e.g., not yet built), extraction is silently skipped — the library still loads.
     * </p>
     *
     * @throws IOException if the resource cannot be read or the file cannot be
     *                     written to disk
     * @throws UnsatisfiedLinkError if no native library resource is found for the
     *                              current platform
     */
    public static void load() throws IOException {
        if (loaded) {
            return;
        }

        synchronized (LOCK) {
            if (loaded) {
                return;
            }

            Platform.OS os = Platform.getOS();
            Platform.Arch arch = Platform.getArch();
            String resourcePath = Platform.resourcePath();

            try (InputStream resourceStream = NativeLibraryLoader.class.getResourceAsStream(resourcePath)) {
                if (resourceStream == null) {
                    throw new UnsatisfiedLinkError(
                            "No native library found for platform: " + os + "/" + arch
                                    + " at classpath resource: " + resourcePath
                    );
                }

                Path targetPath = Platform.nativeLibraryPath();

                // Read the resource into a byte array so we can check size before copying
                byte[] resourceBytes = resourceStream.readAllBytes();

                if (Files.exists(targetPath) && Files.size(targetPath) == resourceBytes.length) {
                    // Cached copy matches — skip extraction
                } else {
                    // Write to a temp file first, then atomically move to prevent TOCTOU races.
                    // This ensures another process cannot replace the file between write and load.
                    Path tempFile = targetPath.resolveSibling(targetPath.getFileName() + ".tmp");
                    Files.write(tempFile, resourceBytes);
                    Files.move(tempFile, targetPath,
                            StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                }

                // Verify the extracted binary against embedded SHA-256 checksum (if available).
                // If the checksums file is absent (dev builds), verification is skipped.
                verifyChecksum(targetPath, resourcePath);

                // Also extract the launcher executable if present in the JAR
                extractLauncher();

                System.load(targetPath.toAbsolutePath().toString());
                loaded = true;
            }
        }
    }

    /**
     * Extracts the native launcher executable from the classpath to
     * {@code ~/.jux-toolkit/lib/}. If the launcher resource is not found
     * (e.g., not yet built), extraction is silently skipped.
     *
     * <p>On Unix platforms, the extracted file is marked executable.</p>
     *
     * @throws IOException if file I/O fails during extraction
     */
    private static void extractLauncher() throws IOException {
        String launcherResource = Platform.launcherResourcePath();
        try (InputStream launcherStream = NativeLibraryLoader.class.getResourceAsStream(launcherResource)) {
            if (launcherStream == null) {
                // Launcher not bundled — skip silently
                return;
            }

            Path launcherTarget = Platform.launcherPath();
            byte[] launcherBytes = launcherStream.readAllBytes();

            if (Files.exists(launcherTarget) && Files.size(launcherTarget) == launcherBytes.length) {
                // Cached copy matches — skip extraction
            } else {
                // Atomic write: temp file then rename
                Path tempFile = launcherTarget.resolveSibling(launcherTarget.getFileName() + ".tmp");
                Files.write(tempFile, launcherBytes);
                Files.move(tempFile, launcherTarget,
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            }

            // Mark executable on Unix platforms
            if (Platform.getOS() != Platform.OS.WINDOWS) {
                launcherTarget.toFile().setExecutable(true, false);
            }
        }
    }

    /**
     * Returns whether the native library has been successfully loaded.
     *
     * @return {@code true} if the native library is loaded, {@code false} otherwise
     */
    public static boolean isLoaded() {
        return loaded;
    }

    /**
     * Ensures the native library is loaded, throwing an {@link UnsatisfiedLinkError}
     * if loading fails.
     * <p>
     * This is a convenience wrapper around {@link #load()} that converts any
     * {@link IOException} into an {@link UnsatisfiedLinkError}, making it suitable
     * for use in static initializers or contexts where checked exceptions are
     * not desirable.
     * </p>
     *
     * @throws UnsatisfiedLinkError if the native library cannot be loaded
     */
    public static void ensureLoaded() {
        if (!loaded) {
            try {
                load();
            } catch (IOException e) {
                UnsatisfiedLinkError error = new UnsatisfiedLinkError(
                        "Failed to load native library: " + e.getMessage()
                );
                error.initCause(e);
                throw error;
            }
        }
    }

    /**
     * Verifies the SHA-256 checksum of an extracted native binary against the
     * expected hash stored in {@code /native/checksums.properties} on the classpath.
     *
     * <p>If the checksums file is absent (e.g. development builds without a
     * release pipeline), verification is silently skipped.</p>
     *
     * @param filePath     the extracted file to verify
     * @param resourcePath the classpath resource path (used as key in the properties file)
     * @throws IOException       if the file cannot be read
     * @throws SecurityException if the hash does not match the expected value
     */
    private static void verifyChecksum(Path filePath, String resourcePath) throws IOException {
        String expectedHash = loadExpectedHash(resourcePath);
        if (expectedHash == null) {
            // No checksums file — dev build, skip verification
            return;
        }
        String actualHash = sha256Hex(filePath);
        if (!expectedHash.equalsIgnoreCase(actualHash)) {
            Files.deleteIfExists(filePath);
            throw new SecurityException(
                    "Native library hash mismatch for " + resourcePath
                            + " — expected: " + expectedHash + ", actual: " + actualHash
                            + ". Possible tampering detected; extracted file deleted."
            );
        }
    }

    /**
     * Loads the expected SHA-256 hash for a resource path from
     * {@code /native/checksums.properties} on the classpath.
     *
     * @param resourcePath the resource path key (e.g. {@code /native/windows/x86_64/jux.dll})
     * @return the expected hex hash, or {@code null} if the checksums file is absent
     */
    private static String loadExpectedHash(String resourcePath) {
        try (InputStream in = NativeLibraryLoader.class.getResourceAsStream("/native/checksums.properties")) {
            if (in == null) return null;
            Properties props = new Properties();
            props.load(in);
            String hash = props.getProperty(resourcePath);
            return (hash != null && !hash.isBlank()) ? hash.strip() : null;
        } catch (IOException _) {
            return null;
        }
    }

    /**
     * Computes the SHA-256 hex digest of a file.
     *
     * @param path the file to hash
     * @return the lowercase hex string of the SHA-256 hash
     * @throws IOException if the file cannot be read
     */
    private static String sha256Hex(Path path) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(Files.readAllBytes(path));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is mandatory in every JDK — should never happen
            throw new IOException("SHA-256 not available", e);
        }
    }
}
