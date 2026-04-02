# Memory Management

[< Back to Documentation Index](../README.md)

---

Jux Toolkit bridges Java and native code via Panama FFI. Every native resource -- windows,
webviews, event loop handles, IPC response tokens -- is represented by a raw memory
pointer on the Rust side. Java must ensure these pointers are freed exactly once: no leaks,
no double-frees, no use-after-free. The memory management system provides these guarantees
through a combination of explicit cleanup, atomic operations, and a GC safety net.

---

## Why Memory Management Matters for FFI

When Java calls into native code via Panama, the native side often allocates resources
and returns opaque pointers. These pointers must eventually be passed back to a
corresponding destroy function (`jux_window_destroy`, `jux_app_destroy`, etc.) to free
the native memory. Unlike Java objects, native memory is invisible to the garbage
collector -- if the Java wrapper is collected without calling the destroy function, the
native memory leaks permanently.

Conversely, if the destroy function is called twice on the same pointer, the native side
will attempt to free already-freed memory, leading to crashes or heap corruption. Jux
Toolkit's memory management system prevents both failure modes.

---

## Core Abstractions

All memory management types live in `com.xss.it.jux.core.mem` (private, internal to
`jux-core`, with qualified exports to `jux-ui`). They are never exposed in any public
API.

### Pointer Interface

`Pointer` is the base contract for all Java objects that own a native memory pointer.
It extends `AutoCloseable` so callers can use try-with-resources for deterministic
cleanup.

```java
public interface Pointer extends AutoCloseable {

    /**
     * Returns the raw native pointer address, or 0 if closed.
     */
    long ptr();

    /**
     * Returns true if the native pointer is still live (non-zero).
     */
    default boolean isAlive() {
        return ptr() != 0;
    }

    /**
     * Returns the native pointer if still live, or throws if closed.
     * Use as the first line in every native-calling method.
     */
    default long ptrOrThrow() {
        long p = ptr();
        if (p == 0) throw new IllegalStateException("closed");
        return p;
    }

    /**
     * Releases the native resource. Redeclared to remove the checked Exception.
     */
    @Override
    void close();
}
```

Implementation requirements:

- Store the native pointer in an `AtomicLong` (returned by `PointerRegistry.register()`)
- Implement `close()` using `AtomicLong.getAndSet(0)` to atomically claim the pointer
- In `ptr()`, return the current pointer value; callers check for `0` before native calls

### Destructor Interface

`Destructor` is a `@FunctionalInterface` representing a type-specific cleanup function.
Each native resource type provides its own destructor that knows how to properly tear
down that specific resource.

```java
@FunctionalInterface
public interface Destructor {

    /**
     * Releases the native resource at the given pointer address.
     * Must be idempotent -- calling free(0) must be a no-op.
     * Must not throw exceptions.
     *
     * @param ptr the native pointer address; 0 means already freed
     */
    void free(long ptr);
}
```

Destructors are typically passed as method references:

```java
// In WindowHandle constructor:
this.nativePtr = PointerRegistry.register(this, rawPtr, JuxLib::jux_window_destroy);

// In WebViewHandle constructor:
this.nativePtr = PointerRegistry.register(this, rawPtr, JuxLib::jux_webview_destroy);
```

### PointerRegistry Singleton

`PointerRegistry` is the central registry that guarantees native memory is freed exactly
once, either via explicit `close()` or as a GC safety net.

#### How It Works

1. When a `Pointer` is registered, the registry creates a `PhantomReference` pointing to
   it and stores a strong reference to that phantom in a `ConcurrentHashMap`.
2. A cleanup `Runnable` is associated with each phantom reference.
3. A single daemon thread (named `JUX Cleanup Thread`, priority `MAX_PRIORITY - 1`)
   blocks on the `ReferenceQueue`.
4. When the GC determines that a registered `Pointer` is unreachable, its phantom
   reference is enqueued.
5. The daemon thread picks it up, removes it from the map, and runs the cleanup action.
6. The cleanup action uses `AtomicLong.getAndSet(0)` to atomically claim the pointer. If
   `close()` already freed it, the `getAndSet(0)` returns `0` and the cleanup is a no-op.

#### Registration Modes

**Single-handle registration** -- for objects that own exactly one native pointer:

```java
public static <T extends Pointer> AtomicLong register(
    T owner, long ptr, Destructor destructor
)
```

Returns a shared `AtomicLong` that both `close()` and the GC path use. The first to call
`getAndSet(0)` wins and frees the pointer; the other sees `0` and does nothing.

**Composite registration** -- for objects that own multiple native handles:

```java
public static <T extends Pointer> void register(T owner, Runnable cleanupAction)
```

The caller provides a `Runnable` that frees all handles in the correct dependency order.

#### Critical Rule: No Self-References in Cleanup Lambdas

The cleanup action must **never** capture a reference to the `owner` object. Capturing
`owner` creates a strong reference that prevents the GC from ever collecting it, and the
phantom reference will never be enqueued. Always capture only the handles holder or raw
values:

```java
// CORRECT -- captures 'res' (inner class), not 'this' (the Pointer)
PointerRegistry.register(this, (Runnable) res::freeAll);

// WRONG -- captures 'this', preventing GC collection
PointerRegistry.register(this, () -> this.cleanup());  // NEVER DO THIS
```

#### Leak Detection

```java
// Returns the number of registrations still alive
int active = PointerRegistry.activeCount();
```

Use `activeCount()` in tests to verify all native resources were freed. Assert
`activeCount() == expectedCount` at the end of test suites.

---

## Handle Patterns

All handle types live in `com.xss.it.jux.ui.handle` (private, internal to `jux-ui`).
They are never exposed in any public API -- users interact with `Window`, `Application`,
and `Document`, never with handles directly.

### Pattern A: Single Handle

Used by `WindowHandle`, `WebViewHandle`, `MenuHandle`, and `TrayHandle`. Wraps a single
native pointer with atomic close semantics.

```java
public final class WindowHandle implements Pointer {

    private final AtomicLong nativePtr;

    private WindowHandle(long rawPtr) {
        // Register with PointerRegistry -- returns shared AtomicLong
        this.nativePtr = PointerRegistry.register(
            this, rawPtr, JuxLib::jux_window_destroy
        );
    }

    @Override
    public long ptr() {
        return nativePtr.get();
    }

    @Override
    public void close() {
        long p = nativePtr.getAndSet(0L);
        if (p != 0L) {
            JuxLib.jux_window_destroy(p);
        }
    }

    public MemorySegment segment() {
        return MemorySegment.ofAddress(ptrOrThrow());
    }
}
```

The `getAndSet(0)` is the key mechanism: it atomically reads the current value and sets
it to zero in a single operation. If two threads call `close()` concurrently, only one
sees a non-zero value and calls the destructor. The other sees `0` and does nothing.

### Pattern B: Composite Handle

Used by `AppHandle`. Holds multiple native pointers (app handle + event loop proxy) that
must be freed in a specific dependency order.

```java
public final class AppHandle implements Pointer {

    // Inner class holds ALL native pointers -- never references AppHandle.
    // Capturing 'this' would prevent the PhantomReference from firing.
    private static final class Resources {
        final AtomicLong appPtr = new AtomicLong();
        final AtomicLong loopProxyPtr = new AtomicLong();

        Resources(long app, long loopProxy) {
            appPtr.set(app);
            loopProxyPtr.set(loopProxy);
        }

        void freeAll() {
            // Order matters: proxy must be freed before the app handle
            long lp = loopProxyPtr.getAndSet(0L);
            if (lp != 0L) {
                JuxLib.jux_event_loop_proxy_destroy(lp);
            }
            long ap = appPtr.getAndSet(0L);
            if (ap != 0L) {
                JuxLib.jux_app_destroy(ap);
            }
        }
    }

    private final Resources res;

    public AppHandle(long appPtr, long loopProxyPtr) {
        this.res = new Resources(appPtr, loopProxyPtr);
        // Register with composite cleanup -- passes the inner class method
        PointerRegistry.register(this, (Runnable) res::freeAll);
    }

    @Override
    public void close() {
        res.freeAll();
    }
}
```

The `Resources` inner class is critical: it holds all the `AtomicLong` fields without
referencing the outer `AppHandle`. This allows the GC to collect the `AppHandle` while
the `Resources` instance (captured by the cleanup `Runnable`) remains alive for the
safety net.

### Pattern C: Shared Handle (Reference-Counted)

Used by `ResponseToken` for IPC response correlation. A response token wraps a request ID
that must be cleaned up (removed from the Rust-side pending set) even if the Java handler
forgets to respond.

```java
// ResponseToken calls jux_response_token_drop(requestId) on close
// to remove the request from the pending set without sending a response.
```

---

## Allocation Decision Table

| Resource | Lifetime | Mechanism |
|---|---|---|
| Window / WebView / App handle | Until `close()` or GC | `PointerRegistry` with `AtomicLong` |
| C string argument to a single FFI call | Duration of the call | `Arena.ofConfined()` in try-with-resources |
| Upcall stub (function pointer into Java) | Process lifetime | `Arena.global()` + `UpcallRegistry` static store |
| `char*` returned by C ABI | Until Java copies it | `jux_free_string()` in `finally` block |
| Native strings in upcall callbacks | Duration of the upcall | Copied to Java `String` immediately |

### C String Arguments (Java to Native)

When passing a Java `String` to a native function, it must be converted to a
null-terminated C string in native memory. This is done using a confined arena:

```java
try (Arena arena = Arena.ofConfined()) {
    MemorySegment titleSeg = arena.allocateFrom(title);
    JuxLib.jux_window_set_title(handle.segment(), titleSeg);
}
// Arena is closed here -- the native memory for titleSeg is freed
```

### C Strings Returned by Native (Native to Java)

When the native side returns a heap-allocated `char*` (via `CString::into_raw()` in
Rust), Java must free it with `jux_free_string()`:

```java
MemorySegment titlePtr = JuxLib.jux_window_get_title(handle.segment());
try {
    String title = titlePtr.getString(0);
    return title;
} finally {
    JuxLib.jux_free_string(titlePtr);
}
```

### Upcall Stubs (Process Lifetime)

Panama upcall stubs are function pointers that allow native code to call back into Java.
They are allocated with `Arena.global()` so they live for the entire process, and stored
in `UpcallRegistry`'s static collections (`ConcurrentHashMap` and
`CopyOnWriteArrayList`) to prevent GC:

```java
// In UpcallRegistry -- stubs are NEVER freed
public static MemorySegment registerMisc(MethodHandle mh, FunctionDescriptor fd) {
    MemorySegment stub = Linker.nativeLinker().upcallStub(mh, fd, Arena.global());
    miscStubs.add(stub);  // strong reference prevents GC
    return stub;
}
```

If an upcall stub were garbage collected while still registered in the native layer,
calling the function pointer would jump to freed memory -- a guaranteed crash. The
`Arena.global()` allocation and static storage in `UpcallRegistry` prevents this.

---

## Leak Detection in Tests

Every `Pointer` implementation must have comprehensive tests:

### Explicit Close Test

```java
@Test
void close_explicitClose_decrementsActiveCount() {
    int before = PointerRegistry.activeCount();
    var handle = WindowHandle.fromRaw(createNativeWindow());
    assertEquals(before + 1, PointerRegistry.activeCount());

    handle.close();
    assertEquals(before, PointerRegistry.activeCount());
}
```

### GC Safety Net Test

```java
@Test
void register_abandonedHandle_gcCleansUp() {
    int before = PointerRegistry.activeCount();
    createAndAbandon();  // creates a handle, lets it go out of scope
    System.gc();
    Thread.sleep(300);   // give the cleanup thread time
    assertEquals(before, PointerRegistry.activeCount());
}

private void createAndAbandon() {
    WindowHandle.fromRaw(createNativeWindow());
    // handle goes out of scope here -- GC will collect it
}
```

### Concurrent Close Safety Test

```java
@Test
void close_fromMultipleThreads_noDoubleFree() {
    var handle = WindowHandle.fromRaw(createNativeWindow());
    AtomicInteger destroyCount = new AtomicInteger(0);

    // Spawn 16 threads all calling close() concurrently
    var threads = IntStream.range(0, 16)
        .mapToObj(_ -> Thread.startVirtualThread(handle::close))
        .toList();

    threads.forEach(t -> { try { t.join(); } catch (InterruptedException _) {} });

    // Destructor called exactly once thanks to AtomicLong.getAndSet(0)
    assertFalse(handle.isAlive());
}
```

---

## The Cleanup Daemon Thread

`PointerRegistry` runs a single daemon thread that processes phantom references:

- **Thread name:** `JUX Cleanup Thread`
- **Priority:** `MAX_PRIORITY - 1` (ensures cleanup runs promptly)
- **Daemon:** `true` (does not prevent JVM shutdown)
- **Error handling:** Catches `Throwable` (not just `Exception`) so the loop survives
  even if a destructor throws an `Error`. Only `InterruptedException` causes exit.
- **Started:** Automatically when `PointerRegistry` class is loaded (static initializer)

```java
private static void loop() {
    while (true) {
        try {
            Reference<?> ref = QUEUE.remove();  // blocks until a ref is enqueued
            Runnable cleanup = REFS.remove(ref);
            if (cleanup != null) {
                cleanup.run();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            break;
        } catch (Throwable t) {
            System.err.println("[JUX Cleanup] Destructor threw: " + t);
        }
    }
}
```

---

## Rules Summary

1. **Every native pointer must be wrapped in a `Pointer` implementation** and registered
   with `PointerRegistry`.
2. **Use `AtomicLong.getAndSet(0)` for exactly-once destruction.** Both explicit `close()`
   and the GC safety net use the same atomic, so only one path ever frees the pointer.
3. **Never capture `this` in cleanup lambdas.** Capture only the inner resource holder or
   raw values to avoid preventing GC collection.
4. **Composite handles must free resources in dependency order.** The event loop proxy must
   be freed before the app handle; webviews before windows.
5. **Upcall stubs must live forever.** Allocate with `Arena.global()` and store in
   `UpcallRegistry`. A GC'd stub while registered in native code is a guaranteed crash.
6. **C string arguments use `Arena.ofConfined()` in try-with-resources.** The arena is
   closed immediately after the FFI call.
7. **C strings returned by native must be freed with `jux_free_string()`** in a `finally`
   block after copying the content to a Java `String`.
8. **Test every handle with explicit close, GC collection, and concurrent close tests.**
   Use `PointerRegistry.activeCount()` to verify no leaks.
9. **No `MemorySegment`, `Arena`, or `MemoryLayout` above `com.xss.it.jux.ui.ffi`.**
   Panama types stay internal -- they never appear in any public API signature.
10. **No raw `long` pointers above `com.xss.it.jux.ui.handle`.** Always wrapped in a
    `Pointer` implementation.

---

## Concurrency Safety Patterns

Beyond the core `AtomicLong.getAndSet(0)` mechanism, several additional patterns were
introduced to eliminate race conditions and resource leaks in concurrent scenarios.

### trySegment() -- TOCTOU-Safe Handle Access

The original pattern for calling native functions through a handle had a time-of-check to
time-of-use (TOCTOU) race condition. Between the `isAlive()` check and the `segment()`
call, another thread could close the handle, causing a use-after-free crash:

```java
// UNSAFE: handle can close between isAlive() and segment()
WindowHandle h = windowHandle;
if (h != null && h.isAlive()) {
    JuxLib.jux_window_set_title(h.segment(), title); // may crash
}
```

The new `trySegment()` method performs a single atomic read and returns a `MemorySegment`
or `null`, eliminating the race window entirely:

```java
// SAFE: single atomic read, no TOCTOU race
WindowHandle h = windowHandle;
if (h != null) {
    MemorySegment seg = h.trySegment();
    if (seg != null) {
        JuxLib.jux_window_set_title(seg, title);
    }
}
```

The implementation on `WindowHandle` and `WebViewHandle` reads the pointer exactly once:

```java
public MemorySegment trySegment() {
    long p = nativePtr.get();  // single atomic read
    return p != 0 ? MemorySegment.ofAddress(p) : null;
}
```

### closeGuard -- Safe Concurrent Window Close

`BaseWindow.close()` involves multiple steps (firing events, destroying native handles,
unregistering from the window registry). If two threads call `close()` concurrently, both
could partially execute the close sequence, leading to double-frees or inconsistent state.
An `AtomicBoolean` guard ensures only one thread ever enters the close body:

```java
private final AtomicBoolean closeGuard = new AtomicBoolean(false);

public void close() {
    if (!closeGuard.compareAndSet(false, true)) {
        return; // another thread is already closing
    }
    // ... safe to proceed with close logic
}
```

This is distinct from the `AtomicLong.getAndSet(0)` in the handle itself -- the
`closeGuard` protects the entire close *sequence*, while the handle's atomic protects the
individual native destructor call.

### Hit-Test Window Cleanup

`UpcallRegistry.hitTestWindows` stores strong references to windows so that native hit-test
callbacks can locate the correct `BaseWindow` instance. Without cleanup, these references
would keep disposed windows alive indefinitely and allow callbacks to fire on windows whose
native handles have been destroyed.

On dispose, windows now unregister themselves:

```java
// In BaseWindow.dispose():
long htId = hitTestId;
if (htId != 0) {
    UpcallRegistry.unregisterHitTestWindow(htId);
    hitTestId = 0;
}
```

This prevents memory leaks and ensures hit-test callbacks never fire on disposed windows.

### ownershipLock -- Atomic Dual-Map Updates

`WindowRegistry` maintains two related maps: an owner-to-children map and a child-to-owner
map. These must always be consistent with each other. A plain `ConcurrentHashMap` alone
cannot guarantee atomicity across two map mutations, so all ownership operations are
synchronized on a shared lock:

```java
private static final Object ownershipLock = new Object();

public static void registerOwnership(long childPtr, long ownerPtr) {
    synchronized (ownershipLock) {
        owners.put(childPtr, ownerPtr);
        children.computeIfAbsent(ownerPtr, _ -> ConcurrentHashMap.newKeySet())
                .add(childPtr);
    }
}
```

This ensures that no thread ever observes a state where a child is registered in one map
but not the other.

### Bounded Native String Reads

All native string reads now use `NativeArena.copyString()` with a 16 MB safety cap instead
of the unbounded `reinterpret(Long.MAX_VALUE)` approach. If a native function returns a
corrupt or uninitialized pointer, the unbounded read would scan the entire address space
looking for a null terminator -- potentially reading gigabytes of memory or crashing on an
unmapped page:

```java
// UNSAFE: scans entire address space for null terminator
String msg = ptr.reinterpret(Long.MAX_VALUE).getString(0);

// SAFE: bounded to 16 MB
String msg = NativeArena.copyString(ptr);
```

The 16 MB limit is large enough for any reasonable string returned by native code, while
preventing runaway reads from corrupted pointers.
