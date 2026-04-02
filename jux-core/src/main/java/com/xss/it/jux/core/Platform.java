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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Internal platform detection, native library path resolution, and UI thread delegation.
 *
 * <p>This is the <strong>internal</strong> implementation of platform utilities.
 * User-facing code should use {@code xss.it.jux.ui.Platform} instead, which
 * delegates to this class and adds application lifecycle methods.</p>
 *
 * <p>This class detects the current operating system and CPU architecture at class-load time
 * and provides convenience methods for resolving platform-specific native library paths,
 * the JUX home directory, and classpath resource locations.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class Platform {

    /**
     * The detected operating system, cached at class-load time.
     */
    private static final OS CURRENT_OS = detectOS();

    /**
     * The detected CPU architecture, cached at class-load time.
     */
    private static final Arch CURRENT_ARCH = detectArch();

    /**
     * Private constructor to prevent instantiation of this utility class.
     */
    private Platform() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Represents the operating system on which the JVM is running.
     */
    public enum OS {
        /** Microsoft Windows. */
        WINDOWS,
        /** Apple macOS. */
        MACOS,
        /** Linux-based operating systems. */
        LINUX,
        /** An unrecognized operating system. */
        UNKNOWN
    }

    /**
     * Represents the CPU architecture on which the JVM is running.
     */
    public enum Arch {
        /** 64-bit x86 architecture (AMD64 / Intel 64). */
        X86_64,
        /** 64-bit ARM architecture (ARMv8-A and later). */
        AARCH64,
        /** An unrecognized CPU architecture. */
        UNKNOWN
    }

    /**
     * Detects the operating system from the {@code os.name} system property.
     *
     * @return the detected {@link OS}
     */
    private static OS detectOS() {
        String name = System.getProperty("os.name", "").toLowerCase();
        if (name.contains("win")) {
            return OS.WINDOWS;
        } else if (name.contains("mac") || name.contains("darwin")) {
            return OS.MACOS;
        } else if (name.contains("nux") || name.contains("nix")) {
            return OS.LINUX;
        }
        return OS.UNKNOWN;
    }

    /**
     * Detects the CPU architecture from the {@code os.arch} system property.
     *
     * @return the detected {@link Arch}
     */
    private static Arch detectArch() {
        String arch = System.getProperty("os.arch", "").toLowerCase();
        if (arch.equals("amd64") || arch.equals("x86_64")) {
            return Arch.X86_64;
        } else if (arch.equals("aarch64") || arch.equals("arm64")) {
            return Arch.AARCH64;
        }
        return Arch.UNKNOWN;
    }

    /**
     * Returns the detected operating system.
     *
     * @return the current {@link OS}
     */
    public static OS getOS() {
        return CURRENT_OS;
    }

    /**
     * Returns the detected CPU architecture.
     *
     * @return the current {@link Arch}
     */
    public static Arch getArch() {
        return CURRENT_ARCH;
    }

    /**
     * Returns {@code true} if the current operating system is Windows.
     *
     * @return {@code true} on Windows, {@code false} otherwise
     */
    public static boolean isWindows() {
        return CURRENT_OS == OS.WINDOWS;
    }

    /**
     * Returns {@code true} if the current operating system is macOS.
     *
     * @return {@code true} on macOS, {@code false} otherwise
     */
    public static boolean isMacOS() {
        return CURRENT_OS == OS.MACOS;
    }

    /**
     * Returns {@code true} if the current operating system is Linux.
     *
     * @return {@code true} on Linux, {@code false} otherwise
     */
    public static boolean isLinux() {
        return CURRENT_OS == OS.LINUX;
    }

    /**
     * Returns the platform-specific native library filename for JUX.
     * <ul>
     *   <li>Windows: {@code "jux.dll"}</li>
     *   <li>macOS: {@code "libjux.dylib"}</li>
     *   <li>Linux: {@code "libjux.so"}</li>
     * </ul>
     *
     * @return the native library filename appropriate for the current OS
     */
    public static String nativeLibraryName() {
        return switch (CURRENT_OS) {
            case WINDOWS -> "jux.dll";
            case MACOS -> "libjux.dylib";
            case LINUX -> "libjux.so";
            case UNKNOWN -> "libjux.so";
        };
    }

    /**
     * Returns the path to the JUX home directory ({@code ~/.jux-toolkit/}).
     * The directory is created if it does not already exist.
     *
     * @return the {@link Path} to the JUX home directory
     * @throws IOException if the directory cannot be created
     */
    public static Path juxHome() throws IOException {
        Path home = Paths.get(System.getProperty("user.home"), ".jux-toolkit");
        Files.createDirectories(home);
        return home;
    }

    /**
     * Returns the path where the native library should be stored on disk.
     *
     * @return the {@link Path} to the native library file
     * @throws IOException if the parent directories cannot be created
     */
    public static Path nativeLibraryPath() throws IOException {
        Path libDir = juxHome().resolve("lib");
        Files.createDirectories(libDir);
        return libDir.resolve(nativeLibraryName());
    }

    /**
     * Returns the platform-specific native launcher executable filename.
     *
     * @return the launcher executable filename appropriate for the current OS
     */
    public static String launcherName() {
        return CURRENT_OS == OS.WINDOWS ? "jux-launcher.exe" : "jux-launcher";
    }

    /**
     * Returns the path where the native launcher should be stored on disk.
     *
     * @return the {@link Path} to the launcher executable file
     * @throws IOException if the parent directories cannot be created
     */
    public static Path launcherPath() throws IOException {
        Path libDir = juxHome().resolve("lib");
        Files.createDirectories(libDir);
        return libDir.resolve(launcherName());
    }

    /**
     * Returns the classpath resource path for the native launcher bundled in the JAR.
     *
     * @return the classpath resource path string for the launcher
     */
    public static String launcherResourcePath() {
        String os = CURRENT_OS.name().toLowerCase();
        String arch = CURRENT_ARCH.name().toLowerCase();
        return "/native/" + os + "/" + arch + "/" + launcherName();
    }

    /**
     * Returns the classpath resource path for the native library bundled in the JAR.
     *
     * @return the classpath resource path string
     */
    public static String resourcePath() {
        String os = CURRENT_OS.name().toLowerCase();
        String arch = CURRENT_ARCH.name().toLowerCase();
        return "/native/" + os + "/" + arch + "/" + nativeLibraryName();
    }

    // -----------------------------------------------------------------------
    //  UI Thread Delegation
    // -----------------------------------------------------------------------

    /** The executor that dispatches work to the UI/main thread. */
    private static volatile Executor uiThreadExecutor = Runnable::run;

    /** The thread that is considered the UI thread. */
    private static volatile Thread uiThread = null;

    /**
     * Installs the UI thread executor. Called once during framework startup.
     *
     * @param executor the executor that dispatches to the OS main thread
     * @param thread   the thread that is the UI thread
     */
    public static void setUiThreadExecutor(Executor executor, Thread thread) {
        Objects.requireNonNull(executor, "UI thread executor must not be null");
        uiThreadExecutor = executor;
        uiThread = thread;
    }

    /**
     * Returns {@code true} if the calling thread is the Jux UI thread.
     *
     * @return {@code true} if the current thread is the UI thread
     */
    public static boolean isJuxThread() {
        Thread ui = uiThread;
        return ui != null && Thread.currentThread() == ui;
    }

    /**
     * Throws {@link xss.it.jux.core.exception.JuxThreadException} if the
     * calling thread is <strong>not</strong> the Jux UI thread.
     *
     * @throws xss.it.jux.core.exception.JuxThreadException if not on the UI thread
     */
    public static void checkJuxThread() {
        if (!isJuxThread()) {
            String expected = uiThread != null ? uiThread.getName() : "JuxThread (not yet initialized)";
            String actual = Thread.currentThread().getName();
            throw xss.it.jux.core.exception.JuxThreadException.wrongThread(expected, actual);
        }
    }

    /**
     * Returns {@code true} if the calling thread is <strong>not</strong> the Jux UI thread.
     *
     * @return {@code true} if the current thread is NOT the UI thread
     */
    public static boolean isBackgroundThread() {
        return !isJuxThread();
    }

    /**
     * Schedules a {@link Runnable} to be executed on the UI thread asynchronously.
     *
     * @param action the action to execute on the UI thread, must not be {@code null}
     */
    public static void runLater(Runnable action) {
        Objects.requireNonNull(action, "action must not be null");
        uiThreadExecutor.execute(action);
    }

    /**
     * Executes a {@link Runnable} on the UI thread and blocks the calling thread
     * until it completes.
     *
     * @param action the action to execute on the UI thread, must not be {@code null}
     * @throws RuntimeException if the action throws or the wait is interrupted
     */
    public static void runAndWait(Runnable action) {
        Objects.requireNonNull(action, "action must not be null");

        // If already on the UI thread, execute inline to avoid deadlock
        if (isJuxThread()) {
            action.run();
            return;
        }

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();

        uiThreadExecutor.execute(() -> {
            try {
                action.run();
            } catch (Throwable t) {
                error.set(t);
            } finally {
                latch.countDown();
            }
        });

        try {
            if (!latch.await(30, java.util.concurrent.TimeUnit.SECONDS)) {
                throw new RuntimeException("UI thread did not respond within 30 seconds — possible deadlock");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while waiting for UI thread", e);
        }

        Throwable t = error.get();
        if (t != null) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error err) throw err;
            throw new RuntimeException("Exception on UI thread", t);
        }
    }
}
