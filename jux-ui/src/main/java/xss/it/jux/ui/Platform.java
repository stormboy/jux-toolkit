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

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The single entry point for all platform utilities in the Jux toolkit.
 *
 * <p>This class provides:</p>
 * <ul>
 *   <li><b>OS &amp; Architecture Detection</b> — {@link #getOS()}, {@link #getArch()},
 *       {@link #isWindows()}, {@link #isMacOS()}, {@link #isLinux()}</li>
 *   <li><b>Native Library Paths</b> — {@link #nativeLibraryName()},
 *       {@link #nativeLibraryPath()}, {@link #juxHome()}, {@link #resourcePath()}</li>
 *   <li><b>UI Thread Delegation</b> — {@link #runLater(Runnable)},
 *       {@link #runAndWait(Runnable)}, {@link #isJuxThread()},
 *       {@link #checkJuxThread()}</li>
 *   <li><b>Application Lifecycle</b> — {@link #isInitialized()},
 *       {@link #exit()}, {@link #setImplicitExit(boolean)},
 *       {@link #isImplicitExit()}</li>
 * </ul>
 *
 * <h3>UI Thread Delegation</h3>
 * <pre>{@code
 * // Fire-and-forget — schedule on UI thread
 * Platform.runLater(() -> window.setTitle("Updated"));
 *
 * // Block until the UI thread executes this
 * Platform.runAndWait(() -> window.setSize(800, 600));
 * }</pre>
 *
 * <h3>Application Lifecycle</h3>
 * <pre>{@code
 * // System tray pattern — keep running after last window closes
 * Platform.setImplicitExit(false);
 * TrayIcon tray = new TrayIcon(icon, "My App");
 * // Later, from a tray menu handler:
 * Platform.exit();
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class Platform {

    /**
     * Internal delegate — all OS detection, paths, and thread delegation live here.
     * This type alias avoids fully-qualifying every delegation call.
     */
    private static final Class<?> CORE = com.xss.it.jux.core.Platform.class;

    /**
     * Flag indicating whether the toolkit has been initialized.
     */
    private static final AtomicBoolean initialized = new AtomicBoolean(false);

    /**
     * Controls whether the application exits when the last window is closed.
     *
     * <p>When {@code true} (the default), closing the last window causes the
     * application to shut down — matching standard desktop application behavior.</p>
     *
     * <p>When {@code false}, closing the last window only <em>hides</em> it.
     * The event loop keeps running, which is essential for system tray applications
     * where the tray icon can reopen the window. Call {@link #exit()} to terminate
     * the application explicitly.</p>
     *
     * <p>This is equivalent to JavaFX's {@code Platform.setImplicitExit(boolean)}.</p>
     */
    private static final AtomicBoolean implicitExit = new AtomicBoolean(true);

    /**
     * Runnable that triggers application exit. Set by the Application class
     * during launch.
     */
    private static volatile Runnable exitHandler;

    /**
     * Private constructor to prevent instantiation.
     */
    private Platform() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // ═══════════════════════════════════════════════════════════════
    // OS & ARCHITECTURE DETECTION (delegated to internal Platform)
    // ═══════════════════════════════════════════════════════════════

    /**
     * Represents the operating system on which the JVM is running.
     * Re-exported from the internal platform detection.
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
     * Re-exported from the internal platform detection.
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
     * Returns the detected operating system.
     *
     * <p>The value is determined once at class-load time and cached for the lifetime
     * of the JVM process.</p>
     *
     * @return the current {@link OS}
     */
    public static OS getOS() {
        return mapOS(com.xss.it.jux.core.Platform.getOS());
    }

    /**
     * Returns the detected CPU architecture.
     *
     * <p>The value is determined once at class-load time and cached for the lifetime
     * of the JVM process.</p>
     *
     * @return the current {@link Arch}
     */
    public static Arch getArch() {
        return mapArch(com.xss.it.jux.core.Platform.getArch());
    }

    /**
     * Returns {@code true} if the current operating system is Windows.
     *
     * @return {@code true} on Windows, {@code false} otherwise
     */
    public static boolean isWindows() {
        return com.xss.it.jux.core.Platform.isWindows();
    }

    /**
     * Returns {@code true} if the current operating system is macOS.
     *
     * @return {@code true} on macOS, {@code false} otherwise
     */
    public static boolean isMacOS() {
        return com.xss.it.jux.core.Platform.isMacOS();
    }

    /**
     * Returns {@code true} if the current operating system is Linux.
     *
     * @return {@code true} on Linux, {@code false} otherwise
     */
    public static boolean isLinux() {
        return com.xss.it.jux.core.Platform.isLinux();
    }

    // ═══════════════════════════════════════════════════════════════
    // NATIVE LIBRARY PATHS (delegated to internal Platform)
    // ═══════════════════════════════════════════════════════════════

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
        return com.xss.it.jux.core.Platform.nativeLibraryName();
    }

    /**
     * Returns the path to the JUX home directory ({@code ~/.jux-toolkit/}).
     * The directory is created if it does not already exist.
     *
     * @return the {@link Path} to the JUX home directory
     * @throws IOException if the directory cannot be created
     */
    public static Path juxHome() throws IOException {
        return com.xss.it.jux.core.Platform.juxHome();
    }

    /**
     * Returns the path where the native library should be stored on disk.
     *
     * @return the {@link Path} to the native library file
     * @throws IOException if the parent directories cannot be created
     */
    public static Path nativeLibraryPath() throws IOException {
        return com.xss.it.jux.core.Platform.nativeLibraryPath();
    }

    /**
     * Returns the platform-specific native launcher executable filename.
     *
     * @return the launcher executable filename appropriate for the current OS
     */
    public static String launcherName() {
        return com.xss.it.jux.core.Platform.launcherName();
    }

    /**
     * Returns the path where the native launcher should be stored on disk.
     *
     * @return the {@link Path} to the launcher executable file
     * @throws IOException if the parent directories cannot be created
     */
    public static Path launcherPath() throws IOException {
        return com.xss.it.jux.core.Platform.launcherPath();
    }

    /**
     * Returns the classpath resource path for the native launcher bundled in the JAR.
     *
     * @return the classpath resource path string for the launcher
     */
    public static String launcherResourcePath() {
        return com.xss.it.jux.core.Platform.launcherResourcePath();
    }

    /**
     * Returns the classpath resource path for the native library bundled in the JAR.
     *
     * @return the classpath resource path string
     */
    public static String resourcePath() {
        return com.xss.it.jux.core.Platform.resourcePath();
    }

    // ═══════════════════════════════════════════════════════════════
    // UI THREAD DELEGATION (delegated to internal Platform)
    // ═══════════════════════════════════════════════════════════════

    /**
     * Installs the UI thread executor. Called once during framework startup
     * by the native event loop integration. Not part of the public API.
     *
     * @param executor the executor that dispatches to the OS main thread
     * @param thread   the thread that is the UI thread
     */
    public static void setUiThreadExecutor(Executor executor, Thread thread) {
        com.xss.it.jux.core.Platform.setUiThreadExecutor(executor, thread);
    }

    /**
     * Returns {@code true} if the calling thread is the Jux UI thread.
     *
     * <p>The Jux UI thread is always a <strong>platform thread</strong>
     * (never a virtual thread). It is the OS main thread that runs the
     * native event loop.</p>
     *
     * @return {@code true} if the current thread is the UI thread
     */
    public static boolean isJuxThread() {
        return com.xss.it.jux.core.Platform.isJuxThread();
    }

    /**
     * Throws {@link xss.it.jux.core.exception.JuxThreadException} if the
     * calling thread is <strong>not</strong> the Jux UI thread.
     *
     * <p>Use this at the entry of any method that must run on the UI thread:</p>
     * <pre>{@code
     * @JuxThread
     * public void setTitle(String title) {
     *     Platform.checkJuxThread();
     *     // ... safe to call native
     * }
     * }</pre>
     *
     * @throws xss.it.jux.core.exception.JuxThreadException if not on the UI thread
     */
    public static void checkJuxThread() {
        com.xss.it.jux.core.Platform.checkJuxThread();
    }

    /**
     * Returns {@code true} if the calling thread is <strong>not</strong>
     * the Jux UI thread. Useful for checking background work context.
     *
     * @return {@code true} if the current thread is NOT the UI thread
     */
    public static boolean isBackgroundThread() {
        return com.xss.it.jux.core.Platform.isBackgroundThread();
    }

    /**
     * Schedules a {@link Runnable} to be executed on the UI thread asynchronously.
     *
     * <p>This method returns immediately — the runnable will be executed at some
     * point in the future on the UI thread.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * Platform.runLater(() -> {
     *     window.setTitle("Updated from background thread");
     * });
     * }</pre>
     *
     * @param action the action to execute on the UI thread, must not be {@code null}
     * @throws NullPointerException if {@code action} is {@code null}
     */
    public static void runLater(Runnable action) {
        com.xss.it.jux.core.Platform.runLater(action);
    }

    /**
     * Executes a {@link Runnable} on the UI thread and blocks the calling thread
     * until it completes.
     *
     * <p>If called from the UI thread, the action is executed inline immediately
     * to avoid a deadlock.</p>
     *
     * <p>Example:</p>
     * <pre>{@code
     * Platform.runAndWait(() -> {
     *     window.setSize(800, 600);
     *     window.center();
     * });
     * }</pre>
     *
     * @param action the action to execute on the UI thread, must not be {@code null}
     * @throws NullPointerException if {@code action} is {@code null}
     * @throws RuntimeException     if the action throws or the wait is interrupted
     */
    public static void runAndWait(Runnable action) {
        com.xss.it.jux.core.Platform.runAndWait(action);
    }

    // ═══════════════════════════════════════════════════════════════
    // APPLICATION LIFECYCLE
    // ═══════════════════════════════════════════════════════════════

    /**
     * Returns {@code true} if the Jux UI toolkit has been initialized.
     *
     * <p>The toolkit is considered initialized after
     * {@link Application#launch(Class, String...)} has completed the
     * native library loading and app handle creation.</p>
     *
     * @return {@code true} if initialized, {@code false} otherwise
     */
    public static boolean isInitialized() {
        return initialized.get();
    }

    /**
     * Marks the toolkit as initialized. Called internally by the framework.
     */
    static void markInitialized() {
        initialized.set(true);
    }

    /**
     * Sets the exit handler. Called internally by the framework.
     *
     * @param handler the exit handler runnable
     */
    static void setExitHandler(Runnable handler) {
        exitHandler = handler;
    }

    /**
     * Returns whether the application will exit when the last window is closed.
     *
     * <p>Default is {@code true}. Set to {@code false} for system tray applications
     * where the window should hide rather than cause an exit on close.</p>
     *
     * @return {@code true} if the app exits on last window close
     * @see #setImplicitExit(boolean)
     */
    public static boolean isImplicitExit() {
        return implicitExit.get();
    }

    /**
     * Sets whether the application should exit when the last window is closed.
     *
     * <p>When set to {@code false}, closing the window hides it instead of exiting.
     * This keeps the native event loop alive so that a system tray icon (or other
     * background component) can reopen the window later.</p>
     *
     * <p>Typical usage with a system tray icon:</p>
     * <pre>{@code
     * Platform.setImplicitExit(false);
     * TrayIcon tray = new TrayIcon(icon, "My App");
     * // Right-click tray → "Show" calls window.show()
     * // Right-click tray → "Exit" calls Platform.exit()
     * }</pre>
     *
     * @param value {@code true} to exit on last window close, {@code false} to hide instead
     * @see #isImplicitExit()
     */
    public static void setImplicitExit(boolean value) {
        implicitExit.set(value);
    }

    /**
     * Requests application exit.
     *
     * <p>This method signals the native event loop to shut down. After this
     * call, the application's {@link Application#stop()} method will be invoked
     * and the process will terminate.</p>
     *
     * @throws IllegalStateException if the toolkit has not been initialized
     */
    public static void exit() {
        if (!initialized.get()) {
            throw new IllegalStateException("Jux UI toolkit has not been initialized");
        }
        Runnable handler = exitHandler;
        if (handler != null) {
            handler.run();
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // INTERNAL ENUM MAPPING
    // ═══════════════════════════════════════════════════════════════

    /**
     * Maps the internal OS enum to the public OS enum.
     */
    private static OS mapOS(com.xss.it.jux.core.Platform.OS internal) {
        return switch (internal) {
            case WINDOWS -> OS.WINDOWS;
            case MACOS -> OS.MACOS;
            case LINUX -> OS.LINUX;
            case UNKNOWN -> OS.UNKNOWN;
        };
    }

    /**
     * Maps the internal Arch enum to the public Arch enum.
     */
    private static Arch mapArch(com.xss.it.jux.core.Platform.Arch internal) {
        return switch (internal) {
            case X86_64 -> Arch.X86_64;
            case AARCH64 -> Arch.AARCH64;
            case UNKNOWN -> Arch.UNKNOWN;
        };
    }
}
