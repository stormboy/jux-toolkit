# jux-core Module

[< Back to Documentation Index](../README.md)

> Platform detection, native library loading, annotations, and the exception hierarchy -- the shared foundation that every other Jux module depends on.

---

## Overview

`jux-core` is the shared utilities module of Jux Toolkit. It sits between the pure-Java `jux-base` foundation and the higher-level modules (`jux-dom`, `jux-ui`, `jux-net`), providing platform-aware infrastructure that the rest of the framework relies on.

Jux Toolkit uses native webviews under the hood -- powered by the incredible [Tauri](https://tauri.app/) project and its `wry` and `tao` crates -- to render HTML/CSS/JS inside desktop windows. The `jux-core` module provides the platform detection and native library loading that makes this cross-platform integration possible.

**Key responsibilities:**

- **Platform detection** -- detect OS (Windows, macOS, Linux) and CPU architecture (x86_64, aarch64) at class-load time
- **Native library path resolution** -- resolve platform-specific paths for the native library and launcher executable
- **UI thread delegation** -- schedule work on the native event loop thread via `runLater()` and `runAndWait()`
- **Annotations** -- `@Component` for HTML-backed DOM components, `@JuxThread` for thread-safety documentation
- **Internationalization (i18n)** -- `I18n` singleton for ResourceBundle-based translations with observable locale and live bidirectional sync between Java and WebView
- **Exception hierarchy** -- a complete set of checked and unchecked exceptions with contextual fields and factory methods

**What jux-core does NOT do:**

- It does **not** call FFI functions directly -- that is exclusively `jux-ui`'s responsibility
- It does **not** contain any UI types (Window, WebView, Application) -- those live in `jux-ui`
- It does **not** contain DOM types (Document, Element) -- those live in `jux-dom`

---

## Module Dependencies

```
jux-core
  |
  +-- jux-base (transitive)   <-- Properties, collections, bindings
```

`jux-core` depends only on `jux-base` and re-exports it transitively. Any module that depends on `jux-core` automatically gets access to `jux-base` as well.

---

## Package Layout

| Package | Visibility | Contents |
|---------|-----------|----------|
| `xss.it.jux.core` | **Public** | `Platform` class with OS/Arch enums, detection methods, UI thread delegation |
| `xss.it.jux.core.annotation` | **Public** | `@Component`, `@JuxThread` annotations |
| `xss.it.jux.core.exception` | **Public** | Full exception hierarchy -- `JuxException`, `JuxRuntimeException`, and all domain-specific exceptions |
| `xss.it.jux.core.i18n` | **Public** | `I18n` singleton -- locale management, ResourceBundle translation, bidirectional sync |
| `com.xss.it.jux.core` | Private | `NativeLibraryLoader` -- extracts and loads native libraries (shared with `jux-ui` via qualified export) |
| `com.xss.it.jux.core.mem` | Private | `Pointer`, `Destructor`, `PointerRegistry` -- native handle memory management (shared with `jux-ui` via qualified export) |

---

## JPMS Module Declaration

```java
module xss.it.jux.core {
    requires transitive xss.it.jux.base;

    exports xss.it.jux.core.annotation;
    exports xss.it.jux.core.exception;
    exports xss.it.jux.core.i18n;

    // Qualified exports -- private packages shared with jux-ui only
    exports com.xss.it.jux.core.mem to xss.it.jux.ui;
    exports com.xss.it.jux.core to xss.it.jux.ui;
}
```

---

## Sub-Documentation

| Document | Description |
|----------|-------------|
| [Platform Detection & Threading](platform.md) | `Platform` class -- OS/Arch detection, native paths, `runLater()`, `runAndWait()`, thread checks |
| [Annotations](annotations.md) | `@Component` and `@JuxThread` -- purpose, attributes, usage examples |
| [Exception Hierarchy](exceptions.md) | Complete exception tree -- checked vs unchecked, contextual fields, factory methods |
| [Internationalization (i18n)](i18n.md) | `I18n` singleton -- `%{key}` template placeholders, bidirectional locale sync, MessageFormat. Also covers web-side alternatives (i18next, vue-i18n, etc.) |

---

## Quick Example

```java
import xss.it.jux.core.Platform;
import xss.it.jux.core.exception.JuxThreadException;

// Platform detection
if (Platform.isWindows()) {
    System.out.println("Running on Windows, arch: " + Platform.getArch());
    System.out.println("Native library: " + Platform.nativeLibraryName());
    // Output: "Native library: jux.dll"
}

// UI thread scheduling
Platform.runLater(() -> {
    // This runs on the Jux UI thread (the OS main thread)
    window.setTitle("Updated safely from any thread");
});

// Thread safety check
try {
    Platform.checkJuxThread(); // throws if not on UI thread
} catch (JuxThreadException e) {
    System.err.println("Expected: " + e.getExpectedThread());
    System.err.println("Actual: " + e.getActualThread());
}
```
