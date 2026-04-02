# Native Bridge (FFI Architecture)

[< Back to Documentation Index](../README.md)

---

Jux Toolkit connects Java application code to native OS webviews through a multi-layer
bridge. This document describes how Java method calls travel through Panama FFI, across a
C ABI boundary, into Rust, and ultimately to the OS-native webview -- and how events
travel back.

The native integration is powered by [Tauri's](https://tauri.app/) `wry` (webview) and
`tao` (windowing) crates. Tauri has some of the best developers in the open-source
community, and their work provides the excellent cross-platform webview backbone that
makes Jux Toolkit possible.

---

## Architecture Overview

```
Java Application Code
        |
        v
Public API (xss.it.jux.ui.Window, Document, etc.)
        |
        v
Private handles (com.xss.it.jux.ui.handle.WindowHandle, etc.)
        |
        v
Panama FFI downcalls (com.xss.it.jux.ui.ffi.JuxLib)
        |                          ^
        v                          | (upcalls)
C ABI boundary (jux.dll / libjux.dylib / libjux.so)
        |
        v
Rust extern "C" functions (c-abi/ crate)
        |
        v
Tauri's wry + tao crates
        |
        v
OS Native WebView
  macOS:   WKWebView (AppKit)
  Windows: WebView2 (Win32)
  Linux:   WebKitGTK (GTK)
```

---

## The C ABI Crate (`c-abi/`)

All native code lives in the `c-abi/` directory at project root. It is a Rust crate that
compiles to a shared library (`jux.dll`, `libjux.dylib`, or `libjux.so`).

### Source Layout

```
c-abi/
  Cargo.toml          Rust crate definition
  build.rs            cbindgen -- generates jux.h
  include/
    jux.h             Generated C header (do not hand-edit)
  src/
    lib.rs            Crate root -- JuxResult, callback types, ffi_try! macro
    app.rs            jux_app_create, jux_app_destroy, jux_run_loop, jux_run_on_main_thread
    window.rs         jux_window_create, jux_window_destroy, jux_window_set_title, ...
    webview.rs        jux_webview_create, jux_webview_destroy, jux_webview_load_url, ...
    ipc.rs            jux_ipc_respond, jux_ipc_respond_error, jux_response_token_drop
    event.rs          Event types and dispatch
    menu.rs           Context menu creation and events
    tray.rs           System tray icon
    dialog.rs         File and message dialogs
    asset.rs          Custom asset resolving
    chrome.rs         Custom titlebar: WndProc subclass (WM_NCCALCSIZE, WM_NCHITTEST,
                      NC mouse forwarding) + snap layout overlay HWND (Windows)
    strings.rs        jux_free_string -- string memory management
    plugin.rs         Plugin lifecycle
```

### Function Naming Convention

All C ABI functions follow the pattern:

```
jux_{module}_{verb}[_{qualifier}]
```

Examples:
- `jux_app_create` -- create an application handle
- `jux_window_set_title` -- set a window's title
- `jux_webview_evaluate_script_main_thread` -- evaluate JS on the main thread
- `jux_ipc_respond_error` -- respond to an IPC request with an error

Every resource type has a matching destroy function:

| Resource | Create | Destroy |
|---|---|---|
| Application | `jux_app_create` | `jux_app_destroy` |
| Event loop proxy | `jux_app_get_proxy` | `jux_event_loop_proxy_destroy` |
| Window | `jux_window_create` | `jux_window_destroy` |
| WebView | `jux_webview_create` | `jux_webview_destroy` |
| Response token | (implicit) | `jux_response_token_drop` |

### JuxResult Type

All fallible C ABI functions return a `JuxResult` struct:

```rust
#[repr(C)]
pub struct JuxResult {
    pub code: i32,       // 0 = success, < 0 = error
    pub message: *mut c_char,  // NULL on success; heap-allocated error message on failure
}
```

The caller must free `message` via `jux_free_string()` when non-null. On the Java side,
`JuxLib` reads the struct layout:

```java
static final StructLayout RESULT_LAYOUT = MemoryLayout.structLayout(
    ValueLayout.JAVA_INT.withName("code"),
    MemoryLayout.paddingLayout(4),
    ValueLayout.ADDRESS.withName("message")
);
```

### Panic Safety

The `ffi_try!` macro wraps every fallible function body in
`std::panic::catch_unwind()`. If the Rust code panics, the panic is caught at the FFI
boundary and converted to a `JuxResult::err("panic caught at FFI boundary")`. No panic
ever crosses the FFI boundary into Java.

```rust
macro_rules! ffi_try {
    ($body:expr) => {
        match std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| -> Result<(), String> {
            $body
        })) {
            Ok(Ok(())) => JuxResult::ok(),
            Ok(Err(e)) => JuxResult::err(&e),
            Err(_) => JuxResult::err("panic caught at FFI boundary"),
        }
    };
}
```

### Handle Lifecycle in Rust

Native resources follow the `Box::into_raw` / `Box::from_raw` pattern:

**Create:** Allocate on the heap, convert to a raw pointer, return to Java.
```rust
let app = JuxApp { event_loop: Some(event_loop), proxy: Some(proxy) };
*out = Box::into_raw(Box::new(app)) as *mut c_void;
```

**Use:** Cast the raw pointer back to a reference (without taking ownership).
```rust
let win = &*(win as *const JuxWindow);
win.window.set_title(title);
```

**Destroy:** Reclaim ownership from the raw pointer and let Rust's drop run.
```rust
pub unsafe extern "C" fn jux_window_destroy(ptr: *mut c_void) {
    if !ptr.is_null() {
        drop(Box::from_raw(ptr as *mut JuxWindow));
    }
}
```

### String Ownership Rules

| Direction | Owner | Java Action |
|---|---|---|
| Java to C (argument) | Java -- valid for call duration only | Use `Arena.ofConfined()`, freed at block exit |
| C to Java (returned `char*`) | C allocates via `CString::into_raw()` | Call `jux_free_string()` in `finally` |
| C to Java (callback `const char*`) | Valid only during the upcall | Copy to Java `String` immediately |

The Rust side provides a single string deallocation function:

```rust
// c-abi/src/strings.rs
pub unsafe extern "C" fn jux_free_string(ptr: *mut c_char) {
    if !ptr.is_null() {
        drop(CString::from_raw(ptr));
    }
}
```

---

## Panama FFI Layer

Jux Toolkit uses Java's Panama Foreign Function & Memory API (`java.lang.foreign`) to
call native functions. No JNI is used anywhere in the project.

### JuxLib -- The FFI Binding Class

`com.xss.it.jux.ui.ffi.JuxLib` contains all Panama downcall stubs. It resolves native
symbols via `SymbolLookup.loaderLookup()` after the native library is loaded and creates
`MethodHandle` downcall stubs for each function.

```java
@SuppressWarnings("restricted")
public final class JuxLib {

    private static final Linker LINKER = Linker.nativeLinker();
    private static final SymbolLookup LOOKUP;

    static {
        NativeLibraryLoader.ensureLoaded();
        LOOKUP = SymbolLookup.loaderLookup();
        initHandles();
    }

    private static MethodHandle downcall(String name, FunctionDescriptor fd) {
        MemorySegment symbol = LOOKUP.find(name)
            .orElseThrow(() -> new UnsatisfiedLinkError("Symbol not found: " + name));
        return LINKER.downcallHandle(symbol, fd);
    }

    // ... MethodHandle fields for every native function
}
```

Each native function has a corresponding `MethodHandle` field:

```java
private static MethodHandle h_window_set_title;

// Initialized in initHandles():
h_window_set_title = downcall("jux_window_set_title",
    FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
```

And a public static method that invokes it:

```java
public static void jux_window_set_title(MemorySegment win, MemorySegment title) {
    try {
        MemorySegment result = (MemorySegment) h_window_set_title.invokeExact(
            allocator, win, title
        );
        checkResult(result);
    } catch (Throwable t) {
        throw new RuntimeException("jux_window_set_title failed", t);
    }
}
```

### Code Generation

The `JuxLib` class is structured to follow `jextract` conventions but is currently
hand-maintained to match the C ABI exactly. After any change to `jux.h`, the bindings
must be updated:

```bash
# If using jextract:
jextract \
  --output jux-ui/src/main/java \
  --target-package com.xss.it.jux.ui.ffi \
  --library jux \
  c-abi/include/jux.h
```

The `jux.h` header is generated by `cbindgen` from the Rust source during `cargo build`:

```bash
cd c-abi && cargo build --release
# cbindgen runs via build.rs and generates include/jux.h
```

---

## Upcall Stubs

Upcall stubs allow native code to call back into Java. They are the mechanism for:

- IPC message dispatch (JS `invoke()` reaches Java command handlers)
- Native window events (resize, focus, close -- routed to Java event handlers)
- Hit-test callbacks (custom titlebar regions)
- `Platform.runLater()` execution (callbacks posted to the event loop)

### How Upcall Stubs Work

1. A Java static method with matching parameter types is identified via `MethodHandles`.
2. A `FunctionDescriptor` describes the C-compatible signature.
3. `Linker.nativeLinker().upcallStub()` creates a native function pointer that, when
   called from C, invokes the Java method.
4. The stub is allocated with `Arena.global()` so it lives for the process lifetime.
5. The stub `MemorySegment` is stored in `UpcallRegistry` to prevent GC.
6. The stub address is passed to the native layer, which stores it as a function pointer.

```java
// Creating the IPC upcall stub
MethodHandle mh = MethodHandles.lookup().findStatic(
    UpcallRegistry.class, "ipcUpcall",
    MethodType.methodType(void.class,
        MemorySegment.class, long.class,
        MemorySegment.class, MemorySegment.class,
        MemorySegment.class)
);

FunctionDescriptor fd = FunctionDescriptor.ofVoid(
    ValueLayout.ADDRESS,     // webview_ptr
    ValueLayout.JAVA_LONG,   // request_id
    ValueLayout.ADDRESS,     // command
    ValueLayout.ADDRESS,     // payload
    ValueLayout.ADDRESS      // ctx
);

MemorySegment stub = Linker.nativeLinker().upcallStub(mh, fd, Arena.global());
miscStubs.add(stub);  // prevent GC
```

### UpcallRegistry

`com.xss.it.jux.ui.ipc.UpcallRegistry` manages all upcall stubs:

- **`ipcStubs`** (`ConcurrentHashMap<String, MemorySegment>`) -- IPC command stubs
- **`miscStubs`** (`CopyOnWriteArrayList<MemorySegment>`) -- event handlers, callbacks
- **`hitTestWindows`** (`ConcurrentHashMap<Long, Window>`) -- hit-test window references

All stubs are allocated with `Arena.global()` and stored in these static collections.
They are never freed -- they live for the process lifetime.

### Why GC'd Stubs Crash

If an upcall stub were collected by the GC, the native side would still hold the function
pointer. The next time native code calls that pointer, it would jump to freed memory.
This is not a NullPointerException -- it is an immediate process crash (segfault / access
violation) with no Java stack trace.

The two safeguards against this are:

1. `Arena.global()` -- the arena itself is never closed, so it never reclaims the memory
2. Static storage in `UpcallRegistry` -- strong references prevent the GC from collecting
   the `MemorySegment` objects

---

## Critical Constraints

### No MemorySegment Above `com.xss.it.jux.ui.ffi`

Panama types (`MemorySegment`, `Arena`, `MemoryLayout`, `FunctionDescriptor`) never
appear in any public API signature. They are confined to:

- `com.xss.it.jux.ui.ffi` -- `JuxLib` downcall stubs
- `com.xss.it.jux.ui.arena` -- `NativeArena` utilities
- `com.xss.it.jux.ui.handle` -- handle `segment()` methods

Users interact with `Window.setTitle(String)`, not `JuxLib.jux_window_set_title(seg, seg)`.

### No Raw `long` Pointers Above `com.xss.it.jux.ui.handle`

Raw pointer values are never stored in fields directly outside the handle package. They
are always wrapped in a `Pointer` implementation with `AtomicLong` for thread-safe
lifecycle management.

### No Native Handles in Public API

`Pointer`, `Destructor`, `PointerRegistry`, `WindowHandle`, `AppHandle`,
`WebViewHandle` -- none of these appear in any `exports` statement in `module-info.java`.
They are strictly internal implementation details.

### Checked Exceptions Cannot Cross FFI

Every upcall method catches all `Throwable`, logs it, returns a safe default, and if
applicable surfaces the error via `jux_ipc_respond_error`. Nothing propagates across the
FFI boundary. An uncaught exception in an upcall would crash the process.

---

## ABI Versioning

The native library exports an ABI version function:

```rust
#[no_mangle]
pub unsafe extern "C" fn jux_abi_version() -> u32 {
    0x0001_0000  // version 1.0.0 encoded as 0xMMmmpp
}
```

`NativeLibraryLoader` checks this at startup. A major version mismatch throws
`JuxNativeException`.

### Semver Policy

| Bump | ABI Impact |
|---|---|
| Patch | Fully backward compatible |
| Minor | Additive only -- new functions, no removals or signature changes |
| Major | ABI may break -- functions may be removed or signatures changed |

---

## Build Process

The full build pipeline from Rust source to runnable Java application:

### 1. Compile the Rust Crate

```bash
cd c-abi
cargo build --release
```

This produces:
- The shared library in `target/release/` (`jux.dll`, `libjux.dylib`, or `libjux.so`)
- The C header `include/jux.h` (generated by `cbindgen` via `build.rs`)

### 2. Copy Native Library to Resources

The compiled library is copied to the `jux-core` module's resources:

```
jux-core/src/main/resources/native/{os}/{arch}/
```

For example: `jux-core/src/main/resources/native/windows/x86_64/jux.dll`

### 3. Build Java Modules

```bash
./gradlew build
```

The native library is packaged inside the JAR. At runtime, `NativeLibraryLoader` extracts
it to `~/.jux-toolkit/lib/` and loads it via `System.load()`.

### 4. Full Build (Native + Java)

```bash
./gradlew buildAll              # build native + Java
./gradlew buildAll -PskipNative # Java only (uses cached native libs)
./gradlew buildAll -PnativeOnly # native only (no Java)
```

---

## Full Call Stack Example: `window.setTitle("Hello")`

Here is the complete journey of a `window.setTitle("Hello")` call through every layer.

### Step 1: User Code

```java
window.setTitle("Hello");
```

### Step 2: Public API (`xss.it.jux.ui.gui.Window`)

The `Window` class validates the input and delegates to the internal handle:

```java
public void setTitle(String title) {
    Objects.requireNonNull(title, "title");
    // Update the property, which triggers the native call
    titleProperty().setValue(title);
}
```

The property's change listener calls the native layer.

### Step 3: Handle Layer (`com.xss.it.jux.ui.handle.WindowHandle`)

The handle checks that the pointer is still alive and converts it to a `MemorySegment`:

```java
public MemorySegment segment() {
    return MemorySegment.ofAddress(ptrOrThrow());
    // ptrOrThrow() reads AtomicLong, throws if 0
}
```

### Step 4: Panama FFI (`com.xss.it.jux.ui.ffi.JuxLib`)

The FFI layer allocates a C string in a confined arena and invokes the downcall:

```java
public static void jux_window_set_title(MemorySegment win, MemorySegment title) {
    // title is already a MemorySegment from Arena.ofConfined().allocateFrom("Hello")
    MemorySegment result = (MemorySegment) h_window_set_title.invokeExact(..., win, title);
    checkResult(result);  // checks JuxResult.code, frees message if error
}
```

### Step 5: C ABI Boundary

The `MethodHandle.invokeExact()` call transfers control to the native function at the
address resolved from `jux_window_set_title` in the shared library.

### Step 6: Rust Function (`c-abi/src/window.rs`)

```rust
#[no_mangle]
pub unsafe extern "C" fn jux_window_set_title(
    win: *mut c_void,
    title: *const c_char,
) -> JuxResult {
    ffi_try!({
        if win.is_null() || title.is_null() {
            return Err("null argument".to_string());
        }
        let win = &*(win as *const JuxWindow);
        let title = CStr::from_ptr(title).to_str().map_err(|e| format!("{e}"))?;
        win.window.set_title(title);
        Ok(())
    })
}
```

### Step 7: tao Window (`tao::window::Window`)

```rust
win.window.set_title(title);
```

### Step 8: OS API

- **Windows:** `SetWindowTextW(hwnd, wide_title)` via Win32 API
- **macOS:** `[NSWindow setTitle:nsString]` via AppKit
- **Linux:** `gtk_window_set_title(gtkWindow, title)` via GTK

The title bar of the native window updates immediately.

### Return Path

The `JuxResult::ok()` (code=0, message=NULL) travels back through:

```
OS API -> tao -> Rust ffi_try! -> JuxResult -> Panama invokeExact return
  -> JuxLib.checkResult(result) -> Window.setTitle returns
```

If any step fails, the error propagates as:
- Rust: `Err(String)` -> `JuxResult::err(msg)`
- Java: `checkResult` reads code != 0, reads message, calls `jux_free_string`,
  throws `JuxNativeException`

---

## Event Flow: Native to Java (Reverse Direction)

When the user resizes a window, the event travels from native to Java:

### Step 1: OS Event

Windows: `WM_SIZE` message arrives on the message pump.

### Step 2: tao Event

tao converts it to `Event::WindowEvent { event: WindowEvent::Resized(size), .. }`.

### Step 3: Rust Event Loop (`c-abi/src/app.rs`)

The event loop handler fires the run event callback:

```rust
WindowEvent::Resized(size) => {
    resize_webview_to_window(&window_id);
    fire_event(10, Some(&format!("{},{}", size.width, size.height)));
}
```

### Step 4: Upcall to Java (`Application.runEventCallback`)

The `fire_event` function calls the registered callback, which is a Panama upcall stub.
Control transfers to `Application.runEventCallback()`:

```java
static void runEventCallback(int eventTag, MemorySegment payloadSeg, MemorySegment ctx) {
    String payload = NativeArena.copyString(payloadSeg);  // copy immediately
    EVENT_EXECUTOR.execute(() -> window.fireNativeEvent(eventTag, payload));
}
```

### Step 5: Virtual Thread Dispatch

The event is handed to a virtual thread via `EVENT_EXECUTOR` (a
`newVirtualThreadPerTaskExecutor`). The upcall returns immediately -- it never blocks the
native event loop.

### Step 6: User Event Handler

On the virtual thread, `Window.fireNativeEvent()` updates the width/height properties,
which fire change listeners registered by the user.

---

## Summary

The native bridge is designed around strict layering:

1. **Users see clean Java APIs** -- `Window`, `Document`, `Application`
2. **Handles wrap raw pointers** with atomic lifecycle and GC safety
3. **JuxLib provides Panama downcalls** -- one static method per native function
4. **The C ABI crate provides `extern "C"` functions** with `JuxResult` error handling
5. **Tauri's wry and tao** do the actual cross-platform heavy lifting
6. **Upcall stubs** allow native events to flow back into Java safely
7. **Virtual threads** ensure handlers never block the native event loop
