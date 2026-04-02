# Platform Detection & Threading

[< Back to jux-core](README.md) | [Documentation Index](../README.md)

> The `Platform` class provides OS and architecture detection, native library path resolution, and safe UI thread delegation -- all cached at class-load time for zero-cost repeated access.

---

## Table of Contents

1. [Overview](#overview)
2. [OS and Arch Enums](#os-and-arch-enums)
3. [Platform Detection Methods](#platform-detection-methods)
4. [Native Library Path Resolution](#native-library-path-resolution)
5. [UI Thread Delegation](#ui-thread-delegation)
6. [Thread Checking Methods](#thread-checking-methods)
7. [Complete Examples](#complete-examples)

---

## Overview

`xss.it.jux.core.Platform` is a utility class (final, private constructor) that provides three categories of functionality:

1. **Platform detection** -- determine the current OS and CPU architecture
2. **Native path resolution** -- resolve platform-specific paths for the native library and launcher
3. **UI thread delegation** -- schedule work on the OS main thread that runs the native event loop

The OS and architecture are detected once at class-load time from the `os.name` and `os.arch` system properties and cached for the lifetime of the JVM process.

Jux Toolkit's native integration is powered by the amazing [Tauri](https://tauri.app/) project -- specifically the `tao` crate for windowing/event loop and `wry` for webview management. The `Platform` class provides the Java-side infrastructure that makes this native bridge work across Windows, macOS, and Linux.

```java
package xss.it.jux.core;

public final class Platform {
    // Cannot be instantiated -- all methods are static
    private Platform() { }
}
```

---

## OS and Arch Enums

### Platform.OS

Represents the operating system family.

```java
public enum OS {
    WINDOWS,    // Microsoft Windows
    MACOS,      // Apple macOS
    LINUX,      // Linux-based operating systems
    UNKNOWN     // Unrecognized operating system
}
```

### Platform.Arch

Represents the CPU architecture.

```java
public enum Arch {
    X86_64,     // 64-bit x86 (AMD64 / Intel 64)
    AARCH64,    // 64-bit ARM (ARMv8-A and later)
    UNKNOWN     // Unrecognized CPU architecture
}
```

Both enums are nested inside the `Platform` class and accessed as `Platform.OS.WINDOWS`, `Platform.Arch.X86_64`, etc.

---

## Platform Detection Methods

### getOS()

```java
public static OS getOS()
```

Returns the detected operating system. The value is determined once at class-load time from the `os.name` system property and cached.

- `"win"` in `os.name` maps to `OS.WINDOWS`
- `"mac"` or `"darwin"` maps to `OS.MACOS`
- `"nux"` or `"nix"` maps to `OS.LINUX`
- Anything else maps to `OS.UNKNOWN`

### getArch()

```java
public static Arch getArch()
```

Returns the detected CPU architecture. The value is determined once at class-load time from the `os.arch` system property and cached.

- `"amd64"` or `"x86_64"` maps to `Arch.X86_64`
- `"aarch64"` or `"arm64"` maps to `Arch.AARCH64`
- Anything else maps to `Arch.UNKNOWN`

### Convenience Checks

```java
public static boolean isWindows()   // true if OS == WINDOWS
public static boolean isMacOS()     // true if OS == MACOS
public static boolean isLinux()     // true if OS == LINUX
```

Each method is a simple comparison against the cached `OS` value.

### Example: Platform Detection

```java
import xss.it.jux.core.Platform;

public class PlatformInfo {
    public static void main(String[] args) {
        // Query OS and architecture
        System.out.println("OS: " + Platform.getOS());       // e.g., WINDOWS
        System.out.println("Arch: " + Platform.getArch());   // e.g., X86_64

        // Conditional logic per platform
        if (Platform.isWindows()) {
            System.out.println("Running on Windows");
        } else if (Platform.isMacOS()) {
            System.out.println("Running on macOS");
        } else if (Platform.isLinux()) {
            System.out.println("Running on Linux");
        }

        // Use with switch expression
        String platformLabel = switch (Platform.getOS()) {
            case WINDOWS -> "Windows " + Platform.getArch();
            case MACOS   -> "macOS " + Platform.getArch();
            case LINUX   -> "Linux " + Platform.getArch();
            case UNKNOWN -> "Unknown Platform";
        };
        System.out.println("Platform: " + platformLabel);
        // Output: "Platform: Windows X86_64"
    }
}
```

---

## Native Library Path Resolution

These methods resolve platform-specific paths for the native library (the Rust C ABI crate compiled as a shared library) and the native launcher executable.

### nativeLibraryName()

```java
public static String nativeLibraryName()
```

Returns the platform-specific native library filename:

| OS | Returned Value |
|----|---------------|
| Windows | `"jux.dll"` |
| macOS | `"libjux.dylib"` |
| Linux | `"libjux.so"` |
| Unknown | `"libjux.so"` |

### juxHome()

```java
public static Path juxHome() throws IOException
```

Returns the path to the `.jux-toolkit` directory in the user's home directory. Creates the directory if it does not exist.

- Unix/macOS: `~/.jux-toolkit/`
- Windows: `C:\Users\<username>\.jux-toolkit\`

**Throws:** `IOException` if the directory cannot be created.

### nativeLibraryPath()

```java
public static Path nativeLibraryPath() throws IOException
```

Returns the full path where the native library should be stored on disk. Resolves to `~/.jux-toolkit/lib/{nativeLibraryName}`. Creates the `lib/` subdirectory if it does not exist.

**Throws:** `IOException` if the parent directories cannot be created.

### launcherName()

```java
public static String launcherName()
```

Returns the platform-specific launcher executable filename:

| OS | Returned Value |
|----|---------------|
| Windows | `"jux-launcher.exe"` |
| macOS/Linux | `"jux-launcher"` |

### launcherPath()

```java
public static Path launcherPath() throws IOException
```

Returns the full path where the native launcher should be stored on disk. Resolves to `~/.jux-toolkit/lib/{launcherName}`. Creates the `lib/` subdirectory if it does not exist.

**Throws:** `IOException` if the parent directories cannot be created.

### resourcePath()

```java
public static String resourcePath()
```

Returns the classpath resource path for the native library bundled inside the JAR. Follows the pattern `/native/{os}/{arch}/{filename}` where `os` and `arch` are lowercase enum names.

Examples:
- Windows x86_64: `/native/windows/x86_64/jux.dll`
- macOS aarch64: `/native/macos/aarch64/libjux.dylib`
- Linux x86_64: `/native/linux/x86_64/libjux.so`

### launcherResourcePath()

```java
public static String launcherResourcePath()
```

Returns the classpath resource path for the native launcher bundled inside the JAR. Same pattern as `resourcePath()` but for the launcher executable.

### Example: Path Resolution

```java
import xss.it.jux.core.Platform;
import java.nio.file.Path;

public class PathResolution {
    public static void main(String[] args) throws Exception {
        // Native library filename for this platform
        System.out.println("Library: " + Platform.nativeLibraryName());
        // On Windows: "jux.dll"

        // Full disk path where the library will be extracted
        Path libPath = Platform.nativeLibraryPath();
        System.out.println("Library path: " + libPath);
        // On Windows: "C:\Users\dev\.jux-toolkit\lib\jux.dll"

        // Classpath resource path (inside JAR)
        System.out.println("Resource: " + Platform.resourcePath());
        // On Windows x86_64: "/native/windows/x86_64/jux.dll"

        // Jux home directory
        Path home = Platform.juxHome();
        System.out.println("Jux home: " + home);
        // On Windows: "C:\Users\dev\.jux-toolkit"

        // Launcher paths
        System.out.println("Launcher: " + Platform.launcherName());
        // On Windows: "jux-launcher.exe"

        Path launcherPath = Platform.launcherPath();
        System.out.println("Launcher path: " + launcherPath);
        // On Windows: "C:\Users\dev\.jux-toolkit\lib\jux-launcher.exe"
    }
}
```

---

## UI Thread Delegation

Jux Toolkit's native integration (powered by Tauri's `tao` and `wry`) requires that many operations -- window creation, webview manipulation, event loop interaction -- run on the **OS main thread**. The `Platform` class provides methods to safely schedule work on that thread from any Java thread.

The UI thread executor is installed during framework startup by the native event loop integration. Before initialization, a fallback direct executor is used (the runnable executes on the calling thread).

### runLater()

```java
public static void runLater(Runnable action)
```

Schedules a `Runnable` to be executed on the UI thread **asynchronously**. This method returns immediately -- the runnable will execute at some point in the future on the UI thread.

Even if called from the UI thread itself, the runnable is still scheduled (not executed inline) to avoid re-entrancy issues.

**Parameters:**
- `action` -- the action to execute on the UI thread. Must not be null.

**Throws:**
- `NullPointerException` if `action` is null.

### runAndWait()

```java
public static void runAndWait(Runnable action)
```

Executes a `Runnable` on the UI thread and **blocks the calling thread** until it completes. This is useful when you need to perform a UI operation and wait for the result.

**Special behaviors:**
- If called **from the UI thread**, the action is executed inline immediately to avoid a deadlock.
- If the calling thread is **interrupted** while waiting, the interrupt flag is restored and a `RuntimeException` wrapping the `InterruptedException` is thrown.
- If the action **throws an exception**, it is rethrown wrapped in a `RuntimeException`.
- A **30-second timeout** protects against deadlocks -- if the UI thread does not respond within 30 seconds, a `RuntimeException` is thrown.

**Parameters:**
- `action` -- the action to execute on the UI thread. Must not be null.

**Throws:**
- `NullPointerException` if `action` is null.
- `RuntimeException` if the action throws, the wait is interrupted, or the 30-second timeout expires.

### Example: UI Thread Scheduling

```java
import xss.it.jux.core.Platform;

public class ThreadingExample {

    // Fire-and-forget -- schedule title update on the UI thread
    public void updateTitle(Window window, String title) {
        Platform.runLater(() -> {
            window.setTitle(title);
        });
        // Returns immediately -- title will be set later on the UI thread
    }

    // Blocking -- wait for the UI thread to complete the operation
    public void resizeAndCenter(Window window, double width, double height) {
        Platform.runAndWait(() -> {
            window.setSize(width, height);
            window.center();
        });
        // At this point, the window is guaranteed to be resized and centered
        System.out.println("Window resized to " + width + "x" + height);
    }

    // Safe pattern for background work that updates the UI
    public void loadDataAndDisplay(Window window) {
        // This method is called from a virtual thread (e.g., IPC handler)
        // Step 1: Do blocking I/O on the current (virtual) thread
        String data = loadFromDatabase();

        // Step 2: Update the UI on the UI thread
        Platform.runLater(() -> {
            Document doc = window.getDocument();
            doc.getElementById("result").setInnerText(data);
        });
    }
}
```

---

## Thread Checking Methods

### isJuxThread()

```java
public static boolean isJuxThread()
```

Returns `true` if the calling thread is the Jux UI thread. The UI thread is always a **platform thread** (never a virtual thread) -- it is the OS main thread that runs the native event loop.

### isBackgroundThread()

```java
public static boolean isBackgroundThread()
```

Returns `true` if the calling thread is **not** the Jux UI thread. This is the logical inverse of `isJuxThread()`.

### checkJuxThread()

```java
public static void checkJuxThread()
```

Throws `JuxThreadException` if the calling thread is **not** the Jux UI thread. Use this as a guard at the entry point of any method that must run on the UI thread.

**Throws:**
- `JuxThreadException` with the expected and actual thread names if the check fails.

### setUiThreadExecutor()

```java
public static void setUiThreadExecutor(Executor executor, Thread thread)
```

Installs the UI thread executor and registers the UI thread identity. Called once during framework startup by the native event loop integration. This is not intended for application code.

**Parameters:**
- `executor` -- the executor that dispatches to the OS main thread. Must not be null.
- `thread` -- the thread that is the UI thread.

**Throws:**
- `NullPointerException` if `executor` is null.

### Example: Thread Safety

```java
import xss.it.jux.core.Platform;
import xss.it.jux.core.annotation.JuxThread;
import xss.it.jux.core.exception.JuxThreadException;

public class ThreadSafetyExample {

    // Guard a method that must run on the UI thread
    @JuxThread
    public void setWindowTitle(String title) {
        Platform.checkJuxThread(); // throws JuxThreadException if wrong thread
        // ... safe to call native operations here
        nativeSetTitle(title);
    }

    // Check thread context before deciding how to proceed
    public void updateUI(Runnable action) {
        if (Platform.isJuxThread()) {
            // Already on the UI thread -- run directly
            action.run();
        } else {
            // On a background thread -- schedule for later
            Platform.runLater(action);
        }
    }

    // Handle thread violations gracefully
    public void safeUpdate(Window window) {
        try {
            Platform.checkJuxThread();
            window.setTitle("Direct update");
        } catch (JuxThreadException e) {
            System.err.println("Wrong thread! Expected: " + e.getExpectedThread()
                             + ", Actual: " + e.getActualThread());
            // Fall back to scheduling on the UI thread
            Platform.runLater(() -> window.setTitle("Scheduled update"));
        }
    }

    // Virtual thread IPC handler -- background thread awareness
    public void handleIpcCommand(Window window, String data) {
        // IPC handlers always run on virtual threads (background)
        assert Platform.isBackgroundThread();

        // Do blocking work freely -- this is a virtual thread
        String processed = processData(data);

        // Switch to UI thread for DOM updates
        Platform.runLater(() -> {
            window.getDocument().getElementById("output").setInnerText(processed);
        });
    }
}
```

---

## Summary of All Methods

| Method | Returns | Description |
|--------|---------|-------------|
| `getOS()` | `OS` | Cached OS detection (WINDOWS, MACOS, LINUX, UNKNOWN) |
| `getArch()` | `Arch` | Cached architecture detection (X86_64, AARCH64, UNKNOWN) |
| `isWindows()` | `boolean` | True if running on Windows |
| `isMacOS()` | `boolean` | True if running on macOS |
| `isLinux()` | `boolean` | True if running on Linux |
| `nativeLibraryName()` | `String` | Platform-specific library filename (e.g., `jux.dll`) |
| `juxHome()` | `Path` | Path to `~/.jux-toolkit/` (creates if needed) |
| `nativeLibraryPath()` | `Path` | Full path to native library on disk |
| `launcherName()` | `String` | Platform-specific launcher filename |
| `launcherPath()` | `Path` | Full path to launcher on disk |
| `resourcePath()` | `String` | Classpath resource path for native library in JAR |
| `launcherResourcePath()` | `String` | Classpath resource path for launcher in JAR |
| `runLater(Runnable)` | `void` | Schedule async work on the UI thread |
| `runAndWait(Runnable)` | `void` | Execute on UI thread and block until done (30s timeout) |
| `isJuxThread()` | `boolean` | True if current thread is the UI thread |
| `isBackgroundThread()` | `boolean` | True if current thread is NOT the UI thread |
| `checkJuxThread()` | `void` | Throws `JuxThreadException` if not on UI thread |
| `setUiThreadExecutor(Executor, Thread)` | `void` | Install the UI thread executor (framework internal) |
