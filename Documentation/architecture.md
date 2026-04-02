# Architecture Overview

[< Back to Documentation Index](README.md)

---

## Overview

Jux Toolkit is a layered desktop application framework where **Java handles application logic** and **web technologies handle the UI**. The two sides communicate via a JSON-based IPC channel. Under the hood, Jux uses the OS's native WebView for rendering and Panama FFI to bridge Java and a Rust C ABI layer built on top of [Tauri](https://tauri.app/)'s `wry` and `tao` crates.

---

## Layer Architecture

```
+-------------------------------------------------------------+
|                   Your Application Code                      |
|     (extends Application<Window>, overrides start(Window))   |
+-----------------------------+-------------------------------+
                              | uses
+-----------------------------v-------------------------------+
|  PUBLIC API  --  xss.it.jux.ui.* / xss.it.jux.dom.*        |
|  Application - Window - Document - Element - Animation       |
|  IpcResponse - Properties - ObservableList - ChangeListener  |
+-----------------------------+-------------------------------+
                              | delegates to
+-----------------------------v-------------------------------+
|  PRIVATE API  --  com.xss.it.jux.ui.* / com.xss.it.jux.dom.*|
|  handle (Pointer) - ipc - ffi - arena - mem                  |
|  PointerRegistry -- GC safety net for all handles            |
+-----------------------------+-------------------------------+
                              | Panama FFI (jux-ui only)
+-----------------------------v-------------------------------+
|          C ABI  --  c-abi/ (.so / .dll / .dylib)            |
|  extern "C"  --  jux_window_* - jux_ipc_* - ...            |
+-----------------------------+-------------------------------+
                              | Rust
+-----------------------------v-------------------------------+
|      wry - tao - tauri-runtime - tauri-plugin-*             |
+-----------------------------+-------------------------------+
                              | OS
+-----------------------------v-------------------------------+
|  macOS: AppKit + WKWebView                                  |
|  Windows: Win32 + WebView2                                  |
|  Linux: GTK + WebKitGTK                                     |
+-------------------------------------------------------------+
```

---

## Module Structure

Jux Toolkit is split into 5 Java modules, each with a focused responsibility:

### Module Dependency Graph

```
jux-ui            <-- ONLY module that calls native FFI
  |
  +-- jux-dom     <-- DOM API, events, components
  +-- jux-net     <-- Network interception
  +-- jux-core    <-- Platform detection, exceptions, annotations, i18n
        |
        +-- jux-base  <-- Properties, collections, bindings, JSON (pure Java)
```

### Module Summaries

| Module | Artifact | Responsibility |
|--------|----------|----------------|
| **[jux-base](jux-base/README.md)** | `xss.it:jux-base` | Observable properties, collections, bindings, JSON. Pure Java, zero native dependencies. The foundation everything else builds on. |
| **[jux-core](jux-core/README.md)** | `xss.it:jux-core` | Platform detection (OS, arch), native library extraction/loading, shared annotations (`@Component`, `@JuxThread`), exception hierarchy, internationalization (i18n). Does not call FFI. |
| **[jux-dom](jux-dom/README.md)** | `xss.it:jux-dom` | DOM manipulation from Java: `Document`, `Element`, typed elements (`Input`, `Image`, `Form`, ...), JavaFX-style event system (`MouseEvent`, `KeyEvent`, ...), component abstraction. |
| **[jux-ui](jux-ui/README.md)** | `xss.it:jux-ui` | Application lifecycle, Window management, WebView control, IPC (commands and messages), animation transitions, DevTools, dialogs, menus, tray icons. **The only module that calls native code directly.** |
| **[jux-net](jux-net/README.md)** | `xss.it:jux-net` | Network request/response interception, CORS policies, URL rewriting, header injection, domain filtering, content filtering. |

---

## Package Naming Convention

Jux Toolkit enforces a strict two-tier package naming convention:

### Public API Packages: `xss.it.jux.{module}.*`

These packages are exported via `module-info.java`. They contain the interfaces, records, sealed types, and classes your application code interacts with.

```
xss.it.jux.base.property       // StringProperty, BooleanProperty, ChangeListener, ...
xss.it.jux.base.collections    // ObservableList, ObservableMap, JuxCollections, ...
xss.it.jux.base.binding        // Bindings, StringBinding, BooleanBinding, ...
xss.it.jux.base.json           // Json, JsonObject, JsonArray, JsonParser, ...
xss.it.jux.core                // Platform, OS, Arch
xss.it.jux.core.annotation     // @Component, @JuxThread
xss.it.jux.core.exception      // JuxException, JuxRuntimeException, ...
xss.it.jux.dom                 // Document, Element, Input, Image, Form, ...
xss.it.jux.dom.event           // Event, EventType, MouseEvent, KeyEvent, ...
xss.it.jux.dom.component       // JuxComponent
xss.it.jux.ui                  // Application, Platform
xss.it.jux.ui.gui              // Window, Image
xss.it.jux.ui.ipc              // CommandHandler, InvokeMessage, IpcResponse, ...
xss.it.jux.ui.gui.events       // WindowEvent
xss.it.jux.net                 // RequestInterceptor, InterceptedRequest, ...
xss.it.jux.ui.animation        // PauseTransition
```

### Private Implementation Packages: `com.xss.it.jux.{module}.*`

These are **NOT exported**. They contain internal implementation details, native handles, FFI bindings, and memory management. Never import from these packages.

```
com.xss.it.jux.ui.ffi          // JuxLib (jextract-generated Panama stubs)
com.xss.it.jux.ui.handle       // AppHandle, WindowHandle, WebViewHandle
com.xss.it.jux.core.mem        // Pointer, Destructor, PointerRegistry
com.xss.it.jux.dom             // DocumentImpl, ElementImpl, DomReadBroker
```

---

## Data Flow

### JavaScript to Java (IPC Commands)

```
  Browser (JS)                    Java
  ============                    ====

  invoke('greet', {name: 'World'})
       |
       v
  [Tauri IPC channel]
       |
       v
  Native (Rust) receives IPC message
       |
       v
  Upcall to Java (Panama FFI)
       |
       v
  CommandDispatcher (com.xss.it.jux.ui.ipc)
       |
       v
  Spawns Virtual Thread
       |
       v
  CommandHandler.handle(InvokeMessage)   <-- your code runs here
       |
       v
  msg.as(User.class)                    <-- Jackson Databind: JSON -> POJO
       |
       v
  IpcResponse.ok(user)                  <-- Jackson Databind: POJO -> JSON
       |
       v
  JSON response sent back to JS via native
       |
       v
  Promise resolves in JavaScript
```

### Java to JavaScript (DOM / Script Execution)

```
  Java                                  Browser (JS)
  ====                                  ============

  doc.byId("header").setInnerText("Hi")
       |
       v
  DomWriteQueue batches the operation
       |
       v
  Generates JS: document.querySelector('#header').innerText = 'Hi'
       |
       v
  JuxLib.jux_webview_evaluate_script()  (Panama FFI downcall)
       |
       v
  Native (Rust) injects script into WebView
       |
       v
  Browser executes JavaScript
```

### DOM Events (Browser to Java)

```
  Browser (JS)                         Java
  ============                         ====

  User clicks <button id="btn">
       |
       v
  JS event listener fires (injected by Jux)
       |
       v
  Serializes event data to JSON
       |
       v
  Sends via IPC: __jux_dom_event
       |
       v
  DomEventDispatcher (com.xss.it.jux.dom)
       |
       v
  Finds matching EventHandlers by selector + EventType
       |
       v
  Fires handler on Virtual Thread
       |
       v
  EventHandler.handle(MouseEvent)   <-- your code runs here
```

---

## Threading Model

```
OS Main Thread (native launcher)
  +-- tao/AppKit/Win32/GTK event loop
       +-- Java upcalls arrive here  <--  must return in microseconds
            +-- immediately handed off to virtual thread pool

Java App Thread (from launcher)
  +-- Application.start(Window) -- then idle

Virtual Thread Pool (Executors.newVirtualThreadPerTaskExecutor)
  +-- All CommandHandlers
  +-- All EventHandlers
  +-- All AssetResolvers
  +-- Can block freely: JDBC, Files, HTTP, etc.
```

**Rules:**
1. Never block the OS main thread — upcalls must return immediately
2. Post-launch window mutations go via `Platform.runLater(Runnable)`
3. IPC commands automatically run on virtual threads
4. DOM reads park the calling virtual thread — never block a platform thread
5. All command/event handlers run on virtual threads — safe to do blocking I/O

See: [Threading Model (Advanced)](advanced/threading.md)

---

## Native Code Organization

All native code lives in `c-abi/` at the project root:

```
c-abi/
├── Cargo.toml           Rust crate definition
├── build.rs             cbindgen -> generates jux.h
├── include/
│   └── jux.h            Generated C header (do not hand-edit)
├── src/
│   ├── lib.rs
│   ├── app.rs           jux_app_* functions
│   ├── window.rs        jux_window_* functions
│   ├── webview.rs       jux_webview_* functions
│   ├── ipc.rs           jux_ipc_* functions
│   ├── menu.rs          jux_menu_* functions
│   ├── tray.rs          jux_tray_* functions
│   └── strings.rs       jux_free_string
└── bin/                 Pre-compiled platform binaries
    ├── windows/x86_64/jux.dll
    ├── macos/aarch64/libjux.dylib
    └── linux/x86_64/libjux.so
```

The native library is packaged inside the `jux-core` JAR under `/native/{os}/{arch}/` and extracted at runtime to `~/.jux-toolkit/lib/`.

See: [Native Bridge (Advanced)](advanced/native-bridge.md)

---

## Memory Management

Native handles (window, webview, menu, tray) are tracked by `PointerRegistry` using `PhantomReference` + `ReferenceQueue`. This guarantees:

- **No leaks:** If Java forgets to call `close()`, the GC safety net calls the native destructor
- **No double-free:** `AtomicLong.getAndSet(0)` ensures exactly-once destruction
- **Thread-safe:** Concurrent `close()` from multiple threads is safe

See: [Memory Management (Advanced)](advanced/memory-management.md)

---

## Build System

```bash
# Build everything (native + Java)
./gradlew buildAll

# Java only (uses cached native libs)
./gradlew buildAll -PskipNative

# Run tests
./gradlew test

# Run specific module tests
./gradlew :jux-base:test
./gradlew :jux-dom:test
```

---

## Next Steps

- [Getting Started](getting-started.md) — Build your first Jux application
- [jux-base](jux-base/README.md) — Start with the foundation: properties and collections
- [jux-ui: Application](jux-ui/application.md) — Understand the application lifecycle

---

[< Back to Documentation Index](README.md)
