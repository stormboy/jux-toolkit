# Threading Model

[< Back to Documentation Index](../README.md)

---

Jux Toolkit is a multi-threaded framework where different categories of work run on
specific threads. Understanding the threading model is essential for writing correct
Jux applications -- violating thread rules leads to deadlocks, crashes, or undefined
behavior in the native layer.

The native side is powered by [Tauri's](https://tauri.app/) outstanding `tao` and `wry`
crates, which provide cross-platform windowing and webview integration. Tauri has some of
the best developers in the open-source community, and their work is the backbone that
makes Jux Toolkit's native webview integration possible.

---

## Thread Types

Jux Toolkit operates with three distinct thread categories.

### 1. OS Main Thread (UI Thread)

The OS main thread runs the native event loop provided by `tao`. On macOS this is the
AppKit main thread; on Windows it is the Win32 message pump thread; on Linux it is the
GTK main loop thread.

This thread is responsible for:

- Processing window events (resize, move, focus, close)
- Dispatching native-to-Java upcalls
- Executing JavaScript in the webview (WebView2 on Windows requires this)
- Handling hit-test callbacks for custom chrome
- Running any work posted via `Platform.runLater()`

The native event loop is started by `jux_run_loop()`, which **never returns**. Once
this function is called, the OS main thread is permanently consumed by the event loop.
All Java setup -- window configuration, IPC registration, content loading -- must happen
before the event loop starts.

### 2. Jux-Launcher Thread

A dedicated thread named `Jux-Launcher` is created during `Application.launch()` to run
`Application.init()`. This mirrors JavaFX's launcher thread behavior:

```java
public class MyApp extends Application<Window> {

    @Override
    public void init() throws Exception {
        // Runs on the Jux-Launcher thread (NOT the UI thread).
        // Safe to perform blocking I/O here:
        loadConfiguration();
        initializeDatabase();
        prefetchNetworkResources();
    }

    @Override
    public void start(Window window) throws Exception {
        // Runs on the OS main thread (UI thread).
        window.setTitle("My App");
        window.show();
    }
}
```

The main thread blocks (via `CountDownLatch.await()`) until `init()` completes, then
proceeds with native UI setup and calls `start()` on the main thread.

### 3. Virtual Thread Pool

All IPC command handlers and DOM event handlers run on virtual threads created by
`Executors.newVirtualThreadPerTaskExecutor()`. This is the workhorse of the framework.

Virtual threads are ideal because:

- **Blocking I/O is safe.** JDBC queries, file reads, HTTP calls -- all fine. Each handler
  gets its own virtual thread, so blocking one does not starve others.
- **Lightweight.** Thousands of concurrent handlers cost almost nothing in memory.
- **No thread pool tuning.** The JVM schedules virtual threads onto carrier threads
  automatically.

When a native event arrives (IPC message from JavaScript, window event from the OS), the
upcall on the main thread copies the data immediately, then hands it off to a virtual
thread. The upcall returns in microseconds -- it never blocks.

---

## Thread Assignment Table

| Code / Operation | Thread | Can Block? |
|---|---|---|
| `Application.init()` | Jux-Launcher | Yes |
| `Application.start(Window)` | OS Main Thread | No |
| `Application.stop()` | OS Main Thread | No |
| IPC command handlers | Virtual Thread | Yes |
| DOM event handlers | Virtual Thread | Yes |
| Window event handlers | Virtual Thread | Yes |
| `Platform.runLater()` callbacks | OS Main Thread | No |
| `Platform.runAndWait()` callbacks | OS Main Thread | No |
| Hit-test callbacks | OS Main Thread | No |
| Native upcalls (raw) | OS Main Thread | No |

---

## Key Constraints

### macOS Main Thread Requirement

AppKit requires that all UI operations happen on the process's main thread (thread 0).
The `tao` event loop enforces this. On macOS, Jux uses a native C launcher that starts
the JVM on a secondary thread so the main thread is free for the event loop.

### `jux_run_loop()` Never Returns

Once the native event loop starts, the calling thread is consumed forever. The Rust
function `jux_run_loop()` calls `event_loop.run()` which diverges on macOS and Windows.
All Java configuration must happen before this call:

```
Application.launch() sequence:
  1. Load native library
  2. Instantiate Application
  3. Run init() on Jux-Launcher thread (blocks main thread)
  4. Create native app handle
  5. Create native window
  6. Set up Platform UI thread executor
  7. Register IPC upcall handlers
  8. Call start(window) on main thread     <-- your code runs here
  9. Call jux_run_loop()                   <-- NEVER RETURNS
```

### Upcalls Must Return Immediately

Every native-to-Java callback (upcall) is invoked on the OS main thread. If a upcall
blocks, the entire event loop freezes -- no window events, no JS evaluation, no
repainting. The framework enforces this by immediately dispatching work to virtual
threads:

```java
// Inside Application.java -- how native events are handled
static void runEventCallback(int eventTag, MemorySegment payloadSeg, MemorySegment ctx) {
    // Copy native string NOW -- pointer is only valid during this upcall
    String payload = NativeArena.copyString(payloadSeg);

    // Dispatch to virtual thread so we never block the native event loop
    EVENT_EXECUTOR.execute(() -> window.fireNativeEvent(eventTag, payload));
}
```

---

## Platform Threading API

The `xss.it.jux.core.Platform` class provides methods for thread identification and
cross-thread scheduling.

### `Platform.isJuxThread()`

Returns `true` if the calling thread is the OS main / UI thread. The UI thread identity
is set during `Application.launch()` via `Platform.setUiThreadExecutor()`.

```java
if (Platform.isJuxThread()) {
    // Safe to call native UI operations directly
    nativeSetTitle(handle, title);
} else {
    // Must schedule on UI thread
    Platform.runLater(() -> nativeSetTitle(handle, title));
}
```

### `Platform.isBackgroundThread()`

Returns `true` if the calling thread is NOT the UI thread. Convenience inverse of
`isJuxThread()`.

### `Platform.checkJuxThread()`

Throws `JuxThreadException` if the calling thread is not the UI thread. Use this as a
guard at the top of methods that must run on the UI thread:

```java
public void setTitle(String title) {
    Platform.checkJuxThread();
    // ... safe to call native
}
```

### `Platform.runLater(Runnable)`

Schedules a `Runnable` to execute asynchronously on the UI thread. Returns immediately.
Even if called from the UI thread itself, the runnable is still scheduled (not executed
inline) to avoid re-entrancy issues.

Under the hood, `runLater` works by:

1. Storing the `Runnable` in a `ConcurrentHashMap` keyed by a unique ID
2. Creating a Panama upcall stub that the native layer can call back
3. Calling `jux_run_on_main_thread()`, which posts a `UserEvent::RunCallback` to the
   `tao` event loop proxy
4. When the event loop processes the callback, it invokes the stub, which retrieves and
   runs the `Runnable`

```java
// Fire-and-forget UI update from a background thread
Platform.runLater(() -> {
    window.setTitle("Processing complete");
});
```

### `Platform.runAndWait(Runnable)`

Executes a `Runnable` on the UI thread and **blocks** the calling thread until it
completes. Uses a `CountDownLatch` internally with a **30-second timeout** to prevent
permanent deadlocks.

If called from the UI thread, the action is executed inline immediately to avoid a
self-deadlock.

```java
// Block until the UI thread has applied the changes
Platform.runAndWait(() -> {
    window.setSize(800, 600);
    window.center();
});
// At this point, the window is already resized and centered.
```

If the action throws an exception, it is captured via `AtomicReference<Throwable>` and
rethrown on the calling thread wrapped in a `RuntimeException`. If the calling thread is
interrupted, the interrupt flag is restored.

---

## Complete Examples

### Using runLater() for UI Updates from Background Work

```java
public class DataApp extends Application<Window> {

    @Override
    public void start(Window window) throws Exception {
        window.setTitle("Data Loader");
        window.setSize(1024, 768);

        // Register a command that does heavy background work
        window.command("load-data", msg -> {
            // This runs on a virtual thread -- blocking is safe
            String dataset = msg.get("dataset", String.class);

            List<Record> records = database.query(dataset);  // may take seconds

            // Update the UI from the virtual thread
            Platform.runLater(() -> {
                window.setTitle("Loaded " + records.size() + " records");
            });

            return IpcResponse.ok(records);
        });

        window.show();
    }
}
```

### Safe Database Access in Command Handlers

```java
window.command("get-users", msg -> {
    // Virtual thread -- all blocking calls are safe
    int page = msg.get("page", Integer.class);
    int size = msg.get("size", Integer.class);

    // JDBC call blocks the virtual thread, not the UI thread
    try (var conn = dataSource.getConnection();
         var stmt = conn.prepareStatement("SELECT * FROM users LIMIT ? OFFSET ?")) {
        stmt.setInt(1, size);
        stmt.setInt(2, page * size);

        var rs = stmt.executeQuery();
        List<Map<String, Object>> users = new ArrayList<>();
        while (rs.next()) {
            users.add(Map.of(
                "id", rs.getLong("id"),
                "name", rs.getString("name"),
                "email", rs.getString("email")
            ));
        }
        return IpcResponse.ok(Map.of("users", users, "page", page));
    }
});
```

### runAndWait() Usage

```java
// From a virtual thread, synchronously read window state
Thread.startVirtualThread(() -> {
    // Need to query something that requires the UI thread
    Platform.runAndWait(() -> {
        double width = window.getWidth();
        double height = window.getHeight();
        saveWindowBounds(width, height);
    });

    System.out.println("Bounds saved.");
});
```

### Common Threading Mistakes to Avoid

```java
// WRONG: Blocking the UI thread
Platform.runLater(() -> {
    // This blocks the event loop -- the UI will freeze
    var data = database.query("SELECT ...");    // DON'T DO THIS
    window.setTitle("Loaded");
});

// CORRECT: Do blocking work on a virtual thread, update UI via runLater
Thread.startVirtualThread(() -> {
    var data = database.query("SELECT ...");    // safe on virtual thread
    Platform.runLater(() -> window.setTitle("Loaded"));
});

// WRONG: Calling native UI methods from a virtual thread without runLater
window.command("resize", msg -> {
    // Command handlers run on virtual threads, but setSize may need
    // the UI thread for native calls
    Platform.runLater(() -> window.setSize(800, 600));  // schedule it properly
    return IpcResponse.ok("done");
});

// WRONG: Calling runAndWait from the UI thread with a long operation
Platform.runLater(() -> {
    // runAndWait detects same-thread and runs inline, but the
    // blocking work still freezes the event loop
    Platform.runAndWait(() -> {
        Thread.sleep(5000);   // freezes the UI for 5 seconds
    });
});
```

---

## Rules Summary

1. **Never block the OS main thread.** Upcalls and `runLater` callbacks must return in
   microseconds.
2. **Use `Platform.runLater()` for UI updates from background threads.** This is the
   only safe way to touch native UI state from a virtual thread.
3. **IPC command handlers run on virtual threads.** Blocking I/O (JDBC, HTTP, file I/O)
   is safe and encouraged.
4. **`Application.init()` runs on the Jux-Launcher thread.** Use it for setup that does
   not need the UI toolkit.
5. **`Application.start()` runs on the UI thread.** Configure windows and register
   commands here, but do not perform long-running work.
6. **`jux_run_loop()` never returns.** All setup must happen before step 9 of the launch
   sequence.
7. **DOM reads park the calling virtual thread** via `SynchronousQueue`. Never attempt a
   DOM read from the UI thread.
8. **Use `Platform.runAndWait()` sparingly.** It blocks the calling thread for up to 30
   seconds. Prefer `runLater()` when you do not need the result synchronously.

---

## Multi-Window Threading Model

Jux supports multiple windows, each running its own native event loop on a dedicated OS
thread. This section describes the threading model for multi-window applications.

### Per-Window Event Loops

Each window in Jux runs its own native event loop on its own OS thread:

```
Primary Window  → Main OS thread (created by Application.launch())
Secondary Win 1 → Dedicated OS thread (created by Thread.ofVirtual + win.show())
Secondary Win 2 → Dedicated OS thread
Dialog          → Dedicated OS thread
```

The Rust event loop for secondary windows is created in `c-abi/src/window.rs`. Each event
loop handles:

- Window events (resize, move, focus, close)
- Webview events (IPC, navigation)
- User events (JS eval, visibility changes)

### Creating Windows on Virtual Threads

Secondary windows must be created and shown on a virtual thread (or any non-main thread).
The `show()` call blocks until the window closes:

```java
Thread.ofVirtual().name("settings-window").start(() -> {
    Window settings = new Window();
    settings.setOwner(primaryWindow);
    settings.setTitle("Settings");
    settings.setSize(600, 400);
    settings.initWebView(true);
    settings.loadHtml(settingsHtml);
    settings.show(); // blocks until window is closed
    // cleanup runs here after window closes
});
```

### Webview Resize on State Change

When a window is maximized, restored, or resized, the native event loop calls
`resize_webview_to_window()` to sync the webview bounds with the new window size. This
happens in both:

- `c-abi/src/app.rs` (primary window)
- `c-abi/src/window.rs` (secondary windows)

```rust
// Called on every Resized event in both primary and secondary event loops
TaoWindowEvent::Resized(size) => {
    resize_webview_to_window(&window_id);  // sync webview bounds
    // ... fire state change events (maximize/restore/minimize)
    // ... fire resize event with new dimensions
}
```

### Thread Safety for Window Operations

Property listeners on window handles use `trySegment()` for TOCTOU-safe access:

```java
title.addListener((obs, oldVal, newVal) -> {
    WindowHandle h = windowHandle;
    if (h != null) {
        MemorySegment seg = h.trySegment(); // atomic check+segment
        if (seg != null) {
            JuxLib.jux_window_set_title(seg, newVal);
        }
    }
});
```

### IPC Threading

Each window's IPC handlers run on virtual threads from a shared executor. The
`ResponseToken` uses reference counting for thread-safe cleanup. Handlers call
`ptrOrThrow()` (not `ptr()`) to prevent passing null pointers to native code if the token
was released.
