# Jux Toolkit — Architecture & Design

> Architecture, design decisions, FFI contract, package layout, and implementation guide for **Jux Toolkit**: a Java desktop application framework powered by native webviews via Panama FFI — built in the spirit of JavaFX.
>
> **Stack:** Java 25 · Gradle 9 (Groovy DSL) · Panama `java.lang.foreign` · Rust `extern "C"` · Tauri 2.x (wry + tao)

---

## Table of Contents

1. [Project Vision](#1-project-vision)
2. [Non-Goals](#2-non-goals)
3. [Technology Stack](#3-technology-stack)
4. [Module Structure](#4-module-structure)
5. [Package Naming Conventions](#5-package-naming-conventions)
6. [jux-base — Properties & Observable Collections](#6-jux-base--properties--observable-collections)
7. [jux-core — Core Utilities](#7-jux-core--core-utilities)
   7.4. [Internationalization (i18n)](#74-internationalization-i18n)
8. [jux-dom — DOM API & Events](#8-jux-dom--dom-api--events)
9. [jux-ui — Application Framework & Native Bridge](#9-jux-ui--application-framework--native-bridge)
9.7. [Multi-Window Architecture](#97-multi-window-architecture)
9.8. [jux-robot — Desktop Automation](#98-jux-robot--desktop-automation)
10. [Native Code Organization](#10-native-code-organization)
11. [Critical Architectural Constraints](#11-critical-architectural-constraints)
12. [Memory Management](#12-memory-management)
13. [Layer Architecture](#13-layer-architecture)
14. [The C ABI Crate — jux-c-abi](#14-the-c-abi-crate--jux-c-abi)
15. [Panama FFI Layer](#15-panama-ffi-layer)
16. [Public API Design](#16-public-api-design)
17. [Event System — JavaFX-Style](#17-event-system--javafx-style)
18. [IPC & JS Bridge](#18-ipc--js-bridge)
19. [Threading Model](#19-threading-model)
20. [Context Menus](#20-context-menus)
21. [Custom Titlebar & Hit Testing](#21-custom-titlebar--hit-testing)
22. [Tray Icon](#22-tray-icon)
23. [Dialog API](#23-dialog-api)
24. [Asset Serving](#24-asset-serving)
25. [Plugin System](#25-plugin-system)
26. [Error Handling Contract](#26-error-handling-contract)
27. [Build System — Gradle 9 Groovy DSL](#27-build-system--gradle-9-groovy-dsl)
28. [Module System (module-info.java)](#28-module-system-module-infojava)
29. [Versioning & ABI Stability](#29-versioning--abi-stability)
30. [Known Risks & Mitigations](#30-known-risks--mitigations)

---

## 1. Project Vision

Jux Toolkit is a Java desktop application framework that enables developers to build desktop applications using **Java + HTML + CSS + JavaScript** — modeled after the JavaFX developer experience but backed by the OS's native WebView (WebKit on macOS, WebView2 on Windows, WebKitGTK on Linux).

The Java side handles application logic, IPC command handling, window management, and business rules. The web side handles the UI. Communication flows over a JSON IPC channel with Java handlers.

**Key advantages:**

- **JavaFX-style API** — extend `Application`, override `start(Window)`, call `launch()`
- **JavaFX-style observable properties** — `StringProperty`, `IntegerProperty`, `ObservableList`, `ObservableMap` with `ChangeListener(obs, oldVal, newVal)` lambdas
- **JavaFX-style event system** — typed `Event` hierarchy with bubbling, capturing, and handler registration
- Modern browser-grade rendering on every platform
- Full DevTools — inspect, breakpoints, network tab
- Small binary (system webview, not bundled Chromium)
- Zero native memory leaks — guaranteed by PointerRegistry
- Virtual thread IPC — all command handlers run on virtual threads, blocking I/O safe
- Selector-based DOM manipulation from Java (jux-dom module)

---

## 2. Non-Goals

- Replacing Tauri's Rust plugin system
- A generic Panama FFI framework
- JVM SecurityManager sandbox support
- Android / iOS (desktop only: Windows, macOS, Linux)
- Bundling a JVM (users bring JRE 25+)
- Custom webview rendering (OS webview as-is)
- WASM or web deployment

---

## 3. Technology Stack

| Component | Technology | Version |
|---|---|---|
| Java | JDK 25 | **25 required** |
| Build system | Gradle + **Groovy DSL** | **9.x** |
| Java FFI | Panama (`java.lang.foreign`) | stable (JDK 25) |
| FFI stub generation | `jextract` | JDK 25 distribution |
| Rust C ABI crate | `jux-c-abi` (internal, in `c-abi/`) | Rust stable |
| Webview | `wry` | 0.40+ |
| Event loop / windowing | `tao` | 0.28+ |
| Tauri runtime | `tauri-runtime` | Tauri 2.x |
| JSON | Jackson Databind | 2.18+ |

---

## 4. Module Structure

```
jux-toolkit/                        Root project (group: xss.it)
├── jux-base/                       Foundation — observable properties, collections, bindings
├── jux-core/                       Core — platform detection, native lib loading, shared utilities
├── jux-dom/                        DOM API — Document, Element hierarchy, events, Component system
├── jux-ui/                         UI framework — Application, Window, DevTools, native FFI bridge
├── jux-net/                        Network — request interception, proxying, response modification
├── jux-robot/                      Robot — desktop automation (mouse, keyboard, screen capture) via Rust FFI
├── c-abi/                          ALL native code — Rust C ABI crate, compiled binaries, headers
│   ├── Cargo.toml                  Rust crate definition
│   ├── build.rs                    cbindgen → generates jux.h
│   ├── include/
│   │   └── jux.h                   Generated C header (do not hand-edit)
│   ├── src/                        Rust source files
│   │   ├── lib.rs
│   │   ├── app.rs
│   │   ├── window.rs
│   │   ├── webview.rs
│   │   ├── ipc.rs
│   │   ├── event.rs
│   │   ├── menu.rs
│   │   ├── tray.rs
│   │   ├── strings.rs
│   │   └── robot/              Robot automation module
│   │       ├── mod.rs
│   │       ├── mouse.rs
│   │       ├── keyboard.rs
│   │       └── screen.rs
│   └── bin/                        Compiled platform-specific binaries
│       ├── windows/x86_64/         jux.dll
│       ├── macos/aarch64/          libjux.dylib
│       ├── macos/x86_64/           libjux.dylib
│       └── linux/x86_64/           libjux.so
├── demo/                           Example applications
├── gradle/
│   └── libs.versions.toml          Version catalog
├── settings.gradle
├── build.gradle
└── CLAUDE.md
```

### Module Dependency Graph

```
demo (examples)
  ↓
  ├─ jux-ui (api)       ← the top-level user-facing module
  ├─ jux-dom (api)
  └─ jux-net (api)

jux-ui                   ← ONLY module that calls native FFI directly
  ↓
  ├─ jux-dom (api)
  ├─ jux-net (api)
  ├─ jux-core (api)
  └─ jux-base (transitive via jux-core)

jux-robot                ← desktop automation — calls native FFI directly
  ↓
  ├─ jux-core (api)
  └─ jux-base (transitive via jux-core)

jux-net                  ← network interception, uses jux-core
  ↓
  ├─ jux-core (api)
  └─ jux-base (transitive via jux-core)

jux-dom                  ← calls native ONLY through jux-ui
  ↓
  ├─ jux-core (api)
  └─ jux-base (transitive via jux-core)

jux-core                 ← platform detection, native lib loading, shared types
  ↓
  └─ jux-base (api)

jux-base                 ← foundation, zero dependencies
  ↓
  └─ (none)
```

**Native access rule:** `jux-ui` and `jux-robot` call native FFI directly. `jux-core` handles native library extraction/loading but does not call FFI functions. `jux-dom` and `jux-net` access native through `jux-ui`'s public API.

---

## 5. Package Naming Conventions

Jux Toolkit uses a strict two-tier package naming convention that enforces visibility boundaries via JPMS.

### Public API Packages — `xss.it.jux.{module}.*`

Exported via `module-info.java`. Contains interfaces, records, sealed types, builders, and the types users interact with.

```
xss.it.jux.base.property        Property types (StringProperty, IntegerProperty, ...)
xss.it.jux.base.collections     ObservableList, ObservableMap, ObservableSet
xss.it.jux.base.binding         Bindings utility class
xss.it.jux.base.json            Lightweight JSON parser/writer (Json, JsonParser, JsonObject, ...)

xss.it.jux.core                 Core shared types, constants
xss.it.jux.core.annotation      @Component and other annotations
xss.it.jux.core.exception       Exception hierarchy (JuxException, JuxRuntimeException, ...)

xss.it.jux.dom                  DOM interfaces (Document, Element, typed elements)
xss.it.jux.dom.event            DOM event types (DomEvent, MouseEvent, KeyEvent, ...)
xss.it.jux.dom.component        Component system (JuxComponent)

xss.it.jux.ui                   Application, Platform
xss.it.jux.ui.gui               Window, WebView, MouseButton
xss.it.jux.ui.ipc               CommandHandler, InvokeMessage, IpcResponse
xss.it.jux.ui.gui.events        UI events (WindowEvent)
xss.it.jux.ui.gui.misc          Signals, WindowState

xss.it.jux.net                  Network interception (RequestInterceptor, ResponseInterceptor, ...)
```

### Private Implementation Packages — `com.xss.it.jux.{module}.*`

**NOT exported.** Internal implementation details. Never appear in any public API signature. **All native handles live here.**

```
com.xss.it.jux.base.property    Property implementation internals

com.xss.it.jux.core             Core implementation internals

com.xss.it.jux.dom              DOM implementation (DocumentImpl, ElementImpl, DomReadBroker, ...)

com.xss.it.jux.ui.ffi           Panama FFI bindings (JuxLib — jextract-generated)
com.xss.it.jux.ui.handle        Native handles (AppHandle, WindowHandle, WebViewHandle, ...)
com.xss.it.jux.ui.ipc           IPC dispatch (CommandDispatcher, ResponseToken, UpcallRegistry)
com.xss.it.jux.ui.arena         Native memory utilities (NativeArena)
com.xss.it.jux.ui.js            JavaScript utilities

com.xss.it.jux.net              Network interception implementation
```

### Rules

1. **Public packages: `xss.it.jux.{module}.*`** — user-facing APIs
2. **Private packages: `com.xss.it.jux.{module}.*`** — internal implementation
3. **All native handles (`Pointer` implementors) live in `com.xss.it.jux.ui.handle`** — NEVER exposed in public API
4. **No `MemorySegment`, `Arena`, or `MemoryLayout` above `com.xss.it.jux.ui.ffi`** — Panama types stay internal
5. **No raw `long` pointer above `com.xss.it.jux.ui.handle`** — always wrapped in `Pointer`
6. **All Rust/C/native code lives in the `c-abi/` directory** at project root

---

## 6. jux-base — Properties & Observable Collections

The foundation module provides a JavaFX-style observable properties and collections API. **Pure Java — zero native dependencies.**

### 6.1 Observable Values — Core Contracts

```java
// xss.it.jux.base.property.ObservableValue<T> — read-only observable
public interface ObservableValue<T> {

    /**
     * Returns the current value.
     *
     * @return the current value, may be null for object properties
     */
    T getValue();

    /**
     * Adds a change listener that is notified whenever the value changes.
     * The listener receives the observable, the old value, and the new value.
     *
     * @param listener the listener to register
     */
    void addListener(ChangeListener<? super T> listener);

    /**
     * Removes a previously registered change listener.
     *
     * @param listener the listener to remove
     */
    void removeListener(ChangeListener<? super T> listener);

    /**
     * Adds an invalidation listener that is notified when the value becomes invalid.
     *
     * @param listener the invalidation listener to register
     */
    void addListener(InvalidationListener listener);

    /**
     * Removes a previously registered invalidation listener.
     *
     * @param listener the invalidation listener to remove
     */
    void removeListener(InvalidationListener listener);
}

// xss.it.jux.base.property.WritableValue<T> — read-write
public interface WritableValue<T> {

    /**
     * Returns the current value.
     *
     * @return the current value
     */
    T getValue();

    /**
     * Sets a new value. If the value differs from the current value,
     * all registered ChangeListeners are notified.
     *
     * @param value the new value
     */
    void setValue(T value);
}

// xss.it.jux.base.property.Property<T> — full read-write observable
public interface Property<T> extends ObservableValue<T>, WritableValue<T> {

    /**
     * Binds this property to another observable value.
     * This property will mirror the source — setting a value manually
     * while bound throws IllegalStateException.
     *
     * @param observable the source to bind to
     */
    void bind(ObservableValue<? extends T> observable);

    /**
     * Removes the current binding, if any.
     */
    void unbind();

    /**
     * Returns true if this property is currently bound to another observable.
     *
     * @return true if bound
     */
    boolean isBound();

    /**
     * Creates a bidirectional binding between this property and another.
     * Changes to either property are reflected in both.
     *
     * @param other the other property to bind with
     */
    void bindBidirectional(Property<T> other);

    /**
     * Removes a bidirectional binding.
     *
     * @param other the other property to unbind from
     */
    void unbindBidirectional(Property<T> other);

    /**
     * Returns the name of this property (for debugging and reflection).
     *
     * @return the property name, or empty string if unnamed
     */
    String getName();

    /**
     * Returns the bean (owner object) of this property, if any.
     *
     * @return the owner object, or null if standalone
     */
    Object getBean();
}
```

### 6.2 Change & Invalidation Listeners

```java
// xss.it.jux.base.property.ChangeListener<T> — the core callback
@FunctionalInterface
public interface ChangeListener<T> {

    /**
     * Called when the observed value changes.
     *
     * <p>Example usage with lambda:
     * <pre>{@code
     * name.addListener((obs, oldVal, newVal) -> {
     *     System.out.println("Changed from " + oldVal + " to " + newVal);
     * });
     * }</pre>
     *
     * @param observable the ObservableValue that changed
     * @param oldValue   the previous value
     * @param newValue   the new value
     */
    void changed(ObservableValue<? extends T> observable, T oldValue, T newValue);
}

// xss.it.jux.base.property.InvalidationListener — lightweight notification
@FunctionalInterface
public interface InvalidationListener {

    /**
     * Called when an observable becomes invalid (value may have changed,
     * but the new value is not yet computed — useful for lazy evaluation).
     *
     * @param observable the observable that was invalidated
     */
    void invalidated(Observable observable);
}

// xss.it.jux.base.property.Observable — base for anything observable
public interface Observable {
    void addListener(InvalidationListener listener);
    void removeListener(InvalidationListener listener);
}
```

### 6.3 Typed Property Implementations

```java
// xss.it.jux.base.property.StringProperty
public abstract class StringProperty implements Property<String> { ... }

// xss.it.jux.base.property.SimpleStringProperty — concrete
public class SimpleStringProperty extends StringProperty {

    /**
     * Creates a new SimpleStringProperty with no name and null initial value.
     */
    public SimpleStringProperty() { ... }

    /**
     * Creates a new SimpleStringProperty with an initial value.
     *
     * @param initialValue the initial string value
     */
    public SimpleStringProperty(String initialValue) { ... }

    /**
     * Creates a new SimpleStringProperty with a bean owner, name, and initial value.
     *
     * @param bean         the owner object
     * @param name         the property name (for debugging)
     * @param initialValue the initial value
     */
    public SimpleStringProperty(Object bean, String name, String initialValue) { ... }
}

// Other typed properties follow the same pattern:
// xss.it.jux.base.property.IntegerProperty / SimpleIntegerProperty
// xss.it.jux.base.property.LongProperty / SimpleLongProperty
// xss.it.jux.base.property.DoubleProperty / SimpleDoubleProperty
// xss.it.jux.base.property.FloatProperty / SimpleFloatProperty
// xss.it.jux.base.property.BooleanProperty / SimpleBooleanProperty
// xss.it.jux.base.property.ObjectProperty<T> / SimpleObjectProperty<T>

// ReadOnly variants:
// xss.it.jux.base.property.ReadOnlyStringProperty
// xss.it.jux.base.property.ReadOnlyStringWrapper (internal, provides readOnlyProperty())
// ... same pattern for all types
```

### 6.4 Observable Collections

```java
// xss.it.jux.base.collections.ObservableList<E> — extends java.util.List<E>
public interface ObservableList<E> extends List<E>, Observable {

    /**
     * Adds a list change listener that receives detailed change information.
     *
     * <p>Example:
     * <pre>{@code
     * list.addListener((ListChangeListener.Change<? extends String> change) -> {
     *     while (change.next()) {
     *         if (change.wasAdded()) {
     *             System.out.println("Added: " + change.getAddedSubList());
     *         }
     *         if (change.wasRemoved()) {
     *             System.out.println("Removed: " + change.getRemoved());
     *         }
     *     }
     * });
     * }</pre>
     *
     * @param listener the list change listener
     */
    void addListener(ListChangeListener<? super E> listener);

    /**
     * Removes a list change listener.
     *
     * @param listener the listener to remove
     */
    void removeListener(ListChangeListener<? super E> listener);

    /**
     * Replaces all elements with the given varargs, firing a single change event.
     *
     * @param elements the new elements
     * @return true if the list was modified
     */
    @SuppressWarnings("unchecked")
    boolean setAll(E... elements);

    /**
     * Replaces all elements with the given collection, firing a single change event.
     *
     * @param col the new elements
     * @return true if the list was modified
     */
    boolean setAll(Collection<? extends E> col);
}

// xss.it.jux.base.collections.ListChangeListener<E>
@FunctionalInterface
public interface ListChangeListener<E> {

    /**
     * Called when the list contents change.
     *
     * @param change the change descriptor — call next() to iterate sub-changes
     */
    void onChanged(Change<? extends E> change);

    /**
     * Describes a contiguous change to a list. Call next() to advance through
     * multiple sub-changes in a single notification.
     */
    abstract class Change<E> {
        /** Advance to the next sub-change. Returns false when done. */
        public abstract boolean next();

        /** Reset to before the first sub-change. */
        public abstract void reset();

        // Query methods — valid only after next() returns true
        public abstract boolean wasAdded();
        public abstract boolean wasRemoved();
        public abstract boolean wasReplaced();
        public abstract boolean wasPermutated();
        public abstract boolean wasUpdated();

        /** The list of added elements (empty if none). */
        public abstract List<E> getAddedSubList();

        /** The list of removed elements (empty if none). */
        public abstract List<E> getRemoved();

        /** Start index (inclusive) of the affected range. */
        public abstract int getFrom();

        /** End index (exclusive) of the affected range. */
        public abstract int getTo();

        /** The source list after the change. */
        public abstract ObservableList<E> getList();
    }
}

// xss.it.jux.base.collections.ObservableMap<K, V> — extends java.util.Map<K, V>
public interface ObservableMap<K, V> extends Map<K, V>, Observable {

    /**
     * Adds a map change listener.
     *
     * <p>Example:
     * <pre>{@code
     * map.addListener((MapChangeListener.Change<? extends String, ? extends Integer> change) -> {
     *     if (change.wasAdded()) {
     *         System.out.println("Put: " + change.getKey() + " = " + change.getValueAdded());
     *     }
     *     if (change.wasRemoved()) {
     *         System.out.println("Removed: " + change.getKey() + " was " + change.getValueRemoved());
     *     }
     * });
     * }</pre>
     *
     * @param listener the map change listener
     */
    void addListener(MapChangeListener<? super K, ? super V> listener);
    void removeListener(MapChangeListener<? super K, ? super V> listener);
}

// xss.it.jux.base.collections.MapChangeListener<K, V>
@FunctionalInterface
public interface MapChangeListener<K, V> {

    void onChanged(Change<? extends K, ? extends V> change);

    abstract class Change<K, V> {
        public abstract ObservableMap<K, V> getMap();
        public abstract boolean wasAdded();
        public abstract boolean wasRemoved();
        public abstract K getKey();
        public abstract V getValueAdded();
        public abstract V getValueRemoved();
    }
}

// xss.it.jux.base.collections.ObservableSet<E> — extends java.util.Set<E>
public interface ObservableSet<E> extends Set<E>, Observable {
    void addListener(SetChangeListener<? super E> listener);
    void removeListener(SetChangeListener<? super E> listener);
}

// xss.it.jux.base.collections.SetChangeListener<E>
@FunctionalInterface
public interface SetChangeListener<E> {

    void onChanged(Change<? extends E> change);

    abstract class Change<E> {
        public abstract ObservableSet<E> getSet();
        public abstract boolean wasAdded();
        public abstract boolean wasRemoved();
        public abstract E getElementAdded();
        public abstract E getElementRemoved();
    }
}
```

### 6.5 Factory — FXCollections Equivalent

```java
// xss.it.jux.base.collections.JuxCollections
public final class JuxCollections {

    private JuxCollections() {}

    /** Creates an empty observable list. */
    public static <E> ObservableList<E> observableArrayList() { ... }

    /** Creates an observable list with initial elements. */
    @SafeVarargs
    public static <E> ObservableList<E> observableArrayList(E... elements) { ... }

    /** Wraps an existing list as an observable list. */
    public static <E> ObservableList<E> observableList(List<E> list) { ... }

    /** Creates an unmodifiable observable list. */
    public static <E> ObservableList<E> unmodifiableObservableList(ObservableList<E> list) { ... }

    /** Creates an empty observable map. */
    public static <K, V> ObservableMap<K, V> observableHashMap() { ... }

    /** Wraps an existing map as an observable map. */
    public static <K, V> ObservableMap<K, V> observableMap(Map<K, V> map) { ... }

    /** Creates an empty observable set. */
    public static <E> ObservableSet<E> observableHashSet() { ... }

    /** Creates a sorted observable list backed by a comparator. */
    public static <E> ObservableList<E> sortedObservableList(ObservableList<E> source, Comparator<E> comparator) { ... }

    /** Creates a filtered observable list backed by a predicate. */
    public static <E> ObservableList<E> filteredObservableList(ObservableList<E> source, Predicate<E> predicate) { ... }
}
```

### 6.6 Bindings Utility

```java
// xss.it.jux.base.binding.Bindings
public final class Bindings {

    private Bindings() {}

    /** Creates a string binding from a function applied to an observable. */
    public static StringBinding createStringBinding(Callable<String> func, Observable... dependencies) { ... }

    /** Creates a boolean binding from a function. */
    public static BooleanBinding createBooleanBinding(Callable<Boolean> func, Observable... dependencies) { ... }

    /** Creates an integer binding from a function. */
    public static IntegerBinding createIntegerBinding(Callable<Integer> func, Observable... dependencies) { ... }

    /** Selects a nested property: bind to "address.city" style paths. */
    public static <T> ObservableValue<T> select(ObservableValue<?> root, String... steps) { ... }

    /** Converts an observable value to a string binding. */
    public static StringBinding asString(ObservableValue<?> observable) { ... }

    /** Logical NOT of a boolean observable. */
    public static BooleanBinding not(ObservableValue<Boolean> op) { ... }

    /** Logical AND of two boolean observables. */
    public static BooleanBinding and(ObservableValue<Boolean> a, ObservableValue<Boolean> b) { ... }

    /** Logical OR of two boolean observables. */
    public static BooleanBinding or(ObservableValue<Boolean> a, ObservableValue<Boolean> b) { ... }

    /** Size of an observable list as an integer binding. */
    public static IntegerBinding size(ObservableList<?> list) { ... }

    /** True when the list is empty. */
    public static BooleanBinding isEmpty(ObservableList<?> list) { ... }
}
```

### 6.7 Usage Example

```java
// Properties with change listeners
SimpleStringProperty name = new SimpleStringProperty("World");
name.addListener((obs, oldVal, newVal) -> {
    System.out.println("Name changed: " + oldVal + " → " + newVal);
});
name.setValue("Jux");  // prints: Name changed: World → Jux

// Observable list with fine-grained change tracking
ObservableList<String> items = JuxCollections.observableArrayList();
items.addListener((ListChangeListener.Change<? extends String> c) -> {
    while (c.next()) {
        if (c.wasAdded()) System.out.println("Added: " + c.getAddedSubList());
        if (c.wasRemoved()) System.out.println("Removed: " + c.getRemoved());
    }
});
items.addAll("Alpha", "Beta");  // prints: Added: [Alpha, Beta]

// Property binding
SimpleStringProperty greeting = new SimpleStringProperty();
greeting.bind(Bindings.createStringBinding(() -> "Hello, " + name.getValue() + "!", name));
// greeting.getValue() == "Hello, Jux!"

// Observable map
ObservableMap<String, Integer> scores = JuxCollections.observableHashMap();
scores.addListener((MapChangeListener.Change<? extends String, ? extends Integer> c) -> {
    if (c.wasAdded()) System.out.println(c.getKey() + " = " + c.getValueAdded());
});
scores.put("player1", 100);  // prints: player1 = 100
```

### 6.8 Package Layout

```
xss.it.jux.base                      PUBLIC — base module root
xss.it.jux.base.property             PUBLIC — property interfaces and implementations
    Observable
    ObservableValue<T>
    WritableValue<T>
    Property<T>
    ChangeListener<T>
    InvalidationListener
    StringProperty / SimpleStringProperty / ReadOnlyStringProperty / ReadOnlyStringWrapper
    IntegerProperty / SimpleIntegerProperty / ReadOnlyIntegerProperty / ReadOnlyIntegerWrapper
    LongProperty / SimpleLongProperty / ...
    DoubleProperty / SimpleDoubleProperty / ...
    FloatProperty / SimpleFloatProperty / ...
    BooleanProperty / SimpleBooleanProperty / ...
    ObjectProperty<T> / SimpleObjectProperty<T> / ...
xss.it.jux.base.collections          PUBLIC — observable collections
    ObservableList<E>
    ObservableMap<K,V>
    ObservableSet<E>
    ListChangeListener<E>
    MapChangeListener<K,V>
    SetChangeListener<E>
    JuxCollections                    factory methods
xss.it.jux.base.binding              PUBLIC — bindings utility
    Bindings
    StringBinding / IntegerBinding / LongBinding / DoubleBinding / FloatBinding / BooleanBinding
    ObjectBinding<T>

com.xss.it.jux.base.property         PRIVATE — property internals
    PropertyHelper                    shared listener notification logic
    ExpressionHelper<T>               lazy listener list management
    ...
com.xss.it.jux.base.collections      PRIVATE — collection internals
    ObservableArrayList<E>            concrete list implementation
    ObservableHashMap<K,V>            concrete map implementation
    ObservableHashSet<E>              concrete set implementation
    ListChangeBuilder<E>              builds Change objects
    ...
```

---

## 7. jux-core — Platform, Native Loading & Shared Utilities

The core module provides platform detection, native library extraction/loading, and shared types used by both `jux-dom` and `jux-ui`. It does **not** call FFI functions — it only extracts and loads the native library so `jux-ui` can use it.

### 7.1 Platform Detection

```java
// xss.it.jux.core.Platform — public API for platform info
public final class Platform {

    /**
     * The operating system family.
     */
    public enum OS {
        WINDOWS, MACOS, LINUX, UNKNOWN
    }

    /**
     * The CPU architecture.
     */
    public enum Arch {
        X86_64, AARCH64, UNKNOWN
    }

    /** Returns the current OS. */
    public static OS getOS() { ... }

    /** Returns the current CPU architecture. */
    public static Arch getArch() { ... }

    /** Returns true if running on Windows. */
    public static boolean isWindows() { ... }

    /** Returns true if running on macOS. */
    public static boolean isMacOS() { ... }

    /** Returns true if running on Linux. */
    public static boolean isLinux() { ... }

    /**
     * Returns the platform-specific native library filename.
     * e.g., "jux.dll" on Windows, "libjux.dylib" on macOS, "libjux.so" on Linux.
     */
    public static String nativeLibraryName() { ... }

    /**
     * Returns the path to the .jux-toolkit directory in the user's home.
     * Creates the directory if it does not exist.
     * e.g., ~/.jux-toolkit/ on Unix, C:\Users\X\.jux-toolkit\ on Windows.
     */
    public static Path juxHome() { ... }
}
```

### 7.2 Native Library Loading

```java
// com.xss.it.jux.core.NativeLibraryLoader — PRIVATE
public final class NativeLibraryLoader {

    /**
     * Extracts the correct platform-specific native library from the classpath
     * (packaged inside the JAR under /native/{os}/{arch}/) to
     * ~/.jux-toolkit/lib/ and loads it via System.load().
     *
     * <p>If the library already exists at the target path and has the same
     * size, extraction is skipped (cached). This avoids slow I/O on every
     * application launch.</p>
     *
     * @throws UnsatisfiedLinkError if no native library is found for the current platform
     * @throws IOException if extraction fails
     */
    public static void load() throws IOException { ... }

    /**
     * Returns true if the native library has already been loaded.
     */
    public static boolean isLoaded() { ... }
}
```

### 7.3 Shared Annotations

```java
// xss.it.jux.core.annotation.Component — marks a Java class as a DOM component
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Component {
    /**
     * Classpath path to the HTML template for this component.
     * e.g., @Component(path = "/components/sidebar.html")
     */
    String path();

    /**
     * Optional CSS selector where this component mounts.
     * If empty, the component manages its own mounting.
     */
    String selector() default "";
}
```

### 7.4 Internationalization (i18n)

The `xss.it.jux.core.i18n` package provides application-wide internationalization support backed by standard Java `ResourceBundle` property files. Translations are resolved at template load time via `%{key}` placeholders and updated live when the locale changes — bidirectionally between Java and JavaScript.

#### 7.4.1 I18n — The Singleton

```java
// xss.it.jux.core.i18n.I18n — public API
public final class I18n {

    /**
     * Configures the global I18n singleton.
     * Must be called once during application startup (typically in Application.init()).
     *
     * @param baseName the ResourceBundle base name (e.g. "messages")
     * @param locale   the initial locale
     */
    public static void configure(String baseName, Locale locale) { ... }

    /** Overload with custom ClassLoader for bundle loading. */
    public static void configure(String baseName, Locale locale, ClassLoader cl) { ... }

    /** Returns the singleton. Throws if not configured. */
    public static I18n getInstance() { ... }

    /** Returns the singleton or null. Used by framework internals. */
    public static I18n getInstanceOrNull() { ... }

    /** Whether configure() has been called. */
    public static boolean isConfigured() { ... }

    /** Observable locale property — fires on locale change. */
    public ReadOnlyObjectProperty<Locale> localeProperty() { ... }

    /** Returns the current locale. */
    public Locale getLocale() { ... }

    /** Changes the locale. Reloads the bundle and fires listeners. */
    public void setLocale(Locale newLocale) { ... }

    /**
     * Resolves a translation key. Returns the raw key if missing (never throws).
     */
    public String get(String key) { ... }

    /**
     * Resolves a key with MessageFormat parameters.
     * Falls back to raw key on missing key or format error.
     */
    public String get(String key, Object... args) { ... }

    /**
     * Returns all key-value entries from the current bundle.
     * Used by the framework to push translations to the WebView.
     */
    public Map<String, String> getAllEntries() { ... }

    /**
     * An immutable snapshot of the current locale and all translation entries,
     * captured atomically under the read lock.
     */
    public record Snapshot(Locale locale, Map<String, String> entries) {}

    /**
     * Returns an atomic snapshot of locale + entries under the same lock.
     * Guarantees consistency even during concurrent setLocale() calls.
     */
    public Snapshot getSnapshot() { ... }
}
```

#### 7.4.2 Setup

```java
public class MyApp extends Application<Window> {
    @Override
    public void init() {
        // Loads messages_en.properties from the classpath
        I18n.configure("messages", Locale.ENGLISH);
    }
}
```

Resource files follow the standard Java `ResourceBundle` convention:

```
src/main/resources/
  messages.properties            ← default/fallback
  messages_en.properties         ← English
  messages_es.properties         ← Spanish
  messages_fr.properties         ← French
```

#### 7.4.3 HTML Template Placeholders

Use `%{key}` in HTML templates to reference translation keys:

```html
<!-- Text content -->
<p>%{welcome.message}</p>

<!-- Attributes -->
<input placeholder="%{search.hint}">

<!-- Buttons -->
<button>%{button.save}</button>
```

The `I18nProcessor` (in `jux-dom`) resolves these before HTML injection. It also injects `data-i18n` marker attributes so the JavaScript bridge can update them at runtime:

```html
<!-- After processing: -->
<p data-i18n="welcome.message">Welcome to the app</p>
<input data-i18n-placeholder="search.hint" placeholder="Search...">
<button data-i18n="button.save">Save</button>
```

**Fallback behavior:** If a key is missing or the bundle fails to load, the raw key is used as the displayed text. No exceptions are thrown — i18n errors are always graceful.

**Protected regions:** Placeholders inside `<script>`, `<style>`, and HTML comments (`<!-- ... -->`) are **not** processed. These regions are stripped before placeholder resolution and restored afterward, ensuring that a `%{key}` in JavaScript code or CSS is left untouched.

**Locale validation:** When a locale change is requested from JavaScript, the framework validates that the locale tag is non-empty and produces a meaningful locale (with a non-empty language). Invalid tags are silently ignored.

#### 7.4.4 Bidirectional Locale Switching

Locale changes propagate in both directions and update all windows in real time.

**From Java:**

```java
// Change locale — fires property listeners, reloads bundle,
// pushes new translations to all open WebViews
I18n.getInstance().setLocale(Locale.FRENCH);
```

**From JavaScript:**

```javascript
// Request locale change — sends to Java via IPC,
// Java reloads bundle and pushes back to all windows
__jux.i18n.setLocale("es");
```

**Flow diagram:**

```
  JS: __jux.i18n.setLocale("es")
    │
    ▼
  IPC: __jux_i18n_set_locale {locale: "es"}
    │
    ▼
  Java: I18n.setLocale(Locale.of("es"))
    │  ├─ reloads ResourceBundle for "es"
    │  └─ fires localeProperty() listeners
    ▼
  Java: broadcasts __jux_i18n_update to ALL windows
    │  payload: {locale: "es", entries: {key: value, ...}}
    ▼
  JS: i18n-bridge receives update
    ├─ updates local translation cache
    └─ walks DOM: updates all [data-i18n] and [data-i18n-*] elements
```

The same flow applies when Java changes the locale — the property listener triggers the broadcast to all windows.

#### 7.4.5 JavaScript API

The `i18n-bridge.js` is injected alongside the message bridge during `initDocument()` and provides:

```javascript
// Lookup a translation key from the cached bundle
__jux.i18n.get("welcome");       // → "Welcome" (en) / "Bienvenido" (es)

// Get current locale
__jux.i18n.getLocale();          // → "en"

// Request locale change (sends to Java, which broadcasts back)
__jux.i18n.setLocale("fr");      // → Promise

// Direct access to the cached entries map
__jux.i18n.entries;              // → {welcome: "Welcome", ...}

// Invalidate cached attribute names after dynamic component mounting
__jux.i18n.invalidateAttrCache();
```

The bridge uses a retry mechanism (up to 200 attempts at 5ms intervals) to wait for `window.__jux` before installing. Translated attribute names (e.g., `data-i18n-placeholder`) are discovered lazily from the DOM on first locale update and cached for subsequent updates. Call `invalidateAttrCache()` after dynamically mounting new components with `data-i18n-*` attributes.

#### 7.4.6 MessageFormat Parameters

Translation values can use `java.text.MessageFormat` placeholders:

```properties
# messages_en.properties
greeting=Hello, {0}! You have {1} messages.
```

```java
I18n.getInstance().get("greeting", "Alice", 5);
// → "Hello, Alice! You have 5 messages."
```

If formatting fails (bad pattern, wrong argument count), the raw key is returned.

#### 7.4.7 Reserved IPC Signals

| Signal | Direction | Purpose |
|---|---|---|
| `__jux_i18n_set_locale` | JS → Java | Request locale change. Payload: `{locale: "es"}` |
| `__jux_i18n_update` | Java → JS | Push updated translations. Payload: `{locale: "es", entries: {...}}` |

#### 7.4.8 Thread Safety

- `I18n.get()` and `getAllEntries()` acquire a read lock — concurrent lookups never block each other.
- `setLocale()` acquires a write lock only during bundle reload — callers are briefly blocked.
- The `localeProperty()` fires change listeners synchronously on the calling thread. The framework listener that broadcasts to windows runs on the thread that triggered the locale change.

### 7.5 Package Layout

```
xss.it.jux.core                      PUBLIC — Platform, OS, Arch enums
xss.it.jux.core.annotation           PUBLIC — @Component and other annotations
xss.it.jux.core.i18n                 PUBLIC — I18n singleton, locale management

com.xss.it.jux.core                  PRIVATE — NativeLibraryLoader, internal utils
```

---

## 8. jux-dom — DOM API, Element Hierarchy & Components

Provides a rich DOM manipulation API from Java, mirroring the browser DOM with typed element interfaces, a JavaFX-style event system, component abstraction, an HTML builder pattern for declarative UI construction, and web API access (localStorage, console, script execution).

### 8.1 Document — The Root DOM Proxy

```java
// xss.it.jux.dom.Document — root document, set on Window as a Property
public interface Document {

    // ── Selection (like JavaScript's document.querySelector / getElementById) ──

    /** Selects elements by CSS selector. Like document.querySelectorAll(). */
    Element select(String selector);

    /** Selects a single element by ID (without #). Like document.getElementById(). */
    Element getElementById(String id);

    /** Shorthand for getElementById. */
    default Element byId(String id) { return getElementById(id); }

    /** Selects the first matching element. Like document.querySelector(). */
    Element querySelector(String selector);

    // ── Script execution ──

    /** Evaluates JavaScript in the webview. Fire-and-forget. */
    void executeScript(String js);

    /** Evaluates JavaScript and returns the result (blocks on virtual thread). */
    String evaluateScript(String js);

    /** Evaluates JavaScript with a result callback (async, virtual thread). */
    void evaluateScript(String js, Consumer<String> resultCallback);

    // ── HTML manipulation ──

    /** Returns the full page HTML (document.documentElement.outerHTML). */
    String getHtml();

    /** Returns the document title. */
    String getTitle();

    /** Sets the document title. */
    void setTitle(String title);

    // ── Web APIs ──

    /** Access to localStorage for this webview. */
    LocalStorage localStorage();

    /** Access to the browser console (log, warn, error from Java). */
    Console console();

    // ── Batched writes ──

    /** Creates a batched DOM transaction. */
    DomTransaction transaction();

    // ── Live element creation ──

    /** Creates a live DOM element in the webview (immediate IPC). */
    Element createElement(String tagName);

    // ── Detached element creation (HTML builder) ──

    /**
     * Creates an in-memory element builder. No IPC until injected.
     * Supports full fluent API with deferred event binding.
     */
    Element create(String tagName);

    // ── Component mounting ──

    /** Mounts a JuxComponent into a container element by ID. */
    void setContent(String containerId, JuxComponent component);

    /** Unmounts and clears a container. */
    void clearContent(String containerId);
}
```

### 8.2 Element — Base Interface & Typed Hierarchy

All element types extend `Element`. Only interfaces are exposed publicly — implementations live in `com.xss.it.jux.dom`.

Four concrete implementations:
- **`ElementImpl`** — Live DOM proxy via CSS selectors (created by `document.getElementById()`, `document.select()`, etc.)
- **`HtmlElement`** — In-memory builder (created by `document.create()`)
- **`NthElement`** — Nth-child selector proxy (created by `element.nth(int)`)
- **`TransactionalElement`** — Batched write proxy (created by `transaction.element()`)

```java
// xss.it.jux.dom.Element — base DOM element proxy
public interface Element {

    // ── Identity ──
    String getTagName();
    String getId();
    Element setId(String id);

    // ── Attributes ──
    Element setAttribute(String name, String value);
    String getAttribute(String name);
    Element removeAttribute(String name);
    boolean hasAttribute(String name);

    // ── CSS Classes ──
    Element addClass(String className);
    Element removeClass(String className);
    Element toggleClass(String className);
    boolean hasClass(String className);
    String getClassName();

    // ── Inline Styles ──
    Element setStyle(String property, String value);
    String getStyle(String property);
    Element removeStyle(String property);

    // ── Content (with Element overloads for HTML builder) ──
    Element setInnerHtml(String html);
    Element setInnerHtml(Element node);    // serializes + applies deferred events
    String getInnerHtml();
    Element setInnerText(String text);
    String getInnerText();
    Element setOuterHtml(String html);
    String getOuterHtml();

    // ── DOM Manipulation (with Element overloads for HTML builder) ──
    Element appendHtml(String html);
    Element appendHtml(Element node);      // serializes + applies deferred events
    Element prependHtml(String html);
    Element prependHtml(Element node);
    Element insertBefore(String html);
    Element insertBefore(Element node);
    Element insertAfter(String html);
    Element insertAfter(Element node);
    void remove();

    // ── Visibility & State ──
    Element setVisible(boolean visible);
    boolean isVisible();
    Element setDisabled(boolean disabled);
    boolean isDisabled();

    // ── Focus ──
    Element focus();
    Element blur();
    Element click();
    Element scrollIntoView();

    // ── Geometry ──
    DomRect getBoundingRect();

    // ── Query ──
    boolean exists();
    int count();

    // ── Sub-selection ──
    Element find(String selector);
    Element nth(int n);
    void forEach(Consumer<Element> action);
    String selector();

    // ── Raw JS ──
    String evaluate(String jsExpression);

    // ── Events (JavaFX-style) ──
    <T extends Event> EventRegistration addEventHandler(EventType<T> type, EventHandler<? super T> handler);
    <T extends Event> EventRegistration addEventFilter(EventType<T> type, EventHandler<? super T> handler);

    // ── Children ──
    Element addChild(Element child);
    Element addChildren(Element... children);
    Element removeChild(Element child);
    Element removeChildren(Element... children);
    Element clearChildren();
    ObservableList<Element> getChildren();
    Element getParent();
    String getJuxId();

    // ── Type casting ──
    <T extends Element> T as(Class<T> type);

    // ── Convenience Builders (default methods) ──
    default Element id(String id) { ... }
    default Element className(String... classNames) { ... }
    default Element attr(String name, String value) { ... }
    default Element boolAttr(String name) { ... }
    default Element boolAttr(String name, boolean on) { ... }
    default Element data(String key, String value) { ... }
    default Element text(String text) { ... }
    default Element style(String property, String value) { ... }
    default Element children(Element... children) { ... }
    default Element title(String title) { ... }
    default Element tabIndex(int index) { ... }
    default Element role(String role) { ... }
    default Element aria(String name, String value) { ... }
    default Element hidden(boolean hidden) { ... }
    default Element draggable(boolean draggable) { ... }
    default Element contentEditable(boolean editable) { ... }
    default Element spellcheck(boolean check) { ... }

    // ── String-based event registration (jQuery-style) ──
    default Element on(String event, EventHandler<? extends Event> handler) { ... }

    // ── Typed event convenience methods ──
    default Element onClick(EventHandler<? super MouseEvent> handler) { ... }
    default Element onDblClick(EventHandler<? super MouseEvent> handler) { ... }
    default Element onMouseDown(EventHandler<? super MouseEvent> handler) { ... }
    default Element onMouseUp(EventHandler<? super MouseEvent> handler) { ... }
    default Element onMouseMove(EventHandler<? super MouseEvent> handler) { ... }
    default Element onMouseEnter(EventHandler<? super MouseEvent> handler) { ... }
    default Element onMouseLeave(EventHandler<? super MouseEvent> handler) { ... }
    default Element onContextMenu(EventHandler<? super MouseEvent> handler) { ... }
    default Element onKeyDown(EventHandler<? super KeyEvent> handler) { ... }
    default Element onKeyUp(EventHandler<? super KeyEvent> handler) { ... }
    default Element onInput(EventHandler<? super InputEvent> handler) { ... }
    default Element onChange(EventHandler<? super InputEvent> handler) { ... }
    default Element onFocus(EventHandler<? super FocusEvent> handler) { ... }
    default Element onBlur(EventHandler<? super FocusEvent> handler) { ... }
    default Element onScroll(EventHandler<? super ScrollEvent> handler) { ... }
    default Element onDragStart(EventHandler<? super DragEvent> handler) { ... }
    default Element onDrag(EventHandler<? super DragEvent> handler) { ... }
    default Element onDragEnd(EventHandler<? super DragEvent> handler) { ... }
    default Element onDragEnter(EventHandler<? super DragEvent> handler) { ... }
    default Element onDragOver(EventHandler<? super DragEvent> handler) { ... }
    default Element onDragLeave(EventHandler<? super DragEvent> handler) { ... }
    default Element onDrop(EventHandler<? super DragEvent> handler) { ... }
}
```

### 8.3 Typed Element Interfaces

```java
// xss.it.jux.dom.Image — <img> element
public interface Image extends Element {
    String getSrc();
    Image setSrc(String src);
    String getAlt();
    Image setAlt(String alt);
    int getNaturalWidth();
    int getNaturalHeight();
    boolean isComplete();
}

// xss.it.jux.dom.Input — <input>, <textarea> elements
public interface Input extends Element {
    String getValue();
    Input setValue(String value);
    String getType();
    Input setType(String type);
    String getPlaceholder();
    Input setPlaceholder(String placeholder);
    boolean isChecked();
    Input setChecked(boolean checked);
    boolean isReadOnly();
    Input setReadOnly(boolean readOnly);
    int getMaxLength();
    Input setMaxLength(int maxLength);
    Input select();   // select all text
}

// xss.it.jux.dom.Form — <form> element
public interface Form extends Element {
    String getAction();
    Form setAction(String action);
    String getMethod();
    Form setMethod(String method);
    void submit();
    void reset();
}

// xss.it.jux.dom.Anchor — <a> element
public interface Anchor extends Element {
    String getHref();
    Anchor setHref(String href);
    String getTarget();
    Anchor setTarget(String target);
}

// xss.it.jux.dom.Select — <select> element
public interface Select extends Element {
    int getSelectedIndex();
    Select setSelectedIndex(int index);
    String getSelectedValue();
    boolean isMultiple();
    Select setMultiple(boolean multiple);
}

// xss.it.jux.dom.Video — <video> / <audio> element
public interface Video extends Element {
    String getSrc();
    Video setSrc(String src);
    Video play();
    Video pause();
    boolean isPaused();
    double getCurrentTime();
    Video setCurrentTime(double seconds);
    double getDuration();
    double getVolume();
    Video setVolume(double volume);
    boolean isMuted();
    Video setMuted(boolean muted);
}

// xss.it.jux.dom.Canvas — <canvas> element
public interface Canvas extends Element {
    int getCanvasWidth();
    Canvas setCanvasWidth(int width);
    int getCanvasHeight();
    Canvas setCanvasHeight(int height);
    String toDataURL(String type);
}
```

### 8.4 HTML Builder Pattern (com.xss.it.jux.dom.html)

The HTML builder creates in-memory element trees that are serialized and injected in a single operation:

```java
// HtmlElement — in-memory Element created by document.create()
// HtmlText — text node for mixed content: new HtmlText("Hello, ")
// HtmlRaw — raw HTML passthrough (no escaping, trusted content only)
// HtmlSerializer — converts HtmlElement trees to HTML + DeferredEventBindings
// HtmlContentResult — record(String html, List<DeferredEventBinding> eventBindings)
// DeferredEventBinding — record(String selector, EventType type, EventHandler handler)
```

**Event binding flow for detached elements:**
1. User calls `element.onClick(handler)` on an `HtmlElement`
2. Handler stored as `DeferredEventBinding` with a `data-jux-id` selector
3. `HtmlSerializer.serialize()` produces HTML string + list of deferred bindings
4. `ElementImpl.setInnerHtml(Element)` injects the HTML into the live DOM
5. Each deferred binding is applied: a live `ElementImpl` proxy is created and `addEventHandler()` is called

### 8.5 Web APIs — LocalStorage & Console

```java
// xss.it.jux.dom.LocalStorage — localStorage access from Java
public interface LocalStorage {
    String getItem(String key);
    void setItem(String key, String value);
    void removeItem(String key);
    void clear();
    int length();
    String key(int index);
}

// xss.it.jux.dom.Console — browser console from Java
public interface Console {
    void log(Object... args);
    void warn(Object... args);
    void error(Object... args);
    void info(Object... args);
    void debug(Object... args);
    void clear();
    void table(Object data);
    void time(String label);
    void timeEnd(String label);
    void group(String label);
    void groupEnd();
}
```

### 8.6 Component System

```java
// xss.it.jux.dom.component.JuxComponent — abstract base for Java-defined components
public abstract class JuxComponent {

    /** Called after the component's HTML is mounted in the DOM. */
    protected abstract void onMount(Element root, Document document);

    /** Called before the component is removed from the DOM. Override to clean up. */
    protected void onUnmount() {}

    /** Returns the container element this component is mounted into, or null. */
    public final Element getRoot() { ... }

    /** Returns the document this component is mounted in, or null. */
    public final Document getDocument() { ... }

    /** Returns true if the component is currently mounted. */
    public final boolean isMounted() { ... }

    /** Unmounts and removes the component from the DOM. */
    public final void unmount() { ... }
}

// Usage with @Component annotation:
@Component(path = "components/sidebar.html")
public class Sidebar extends JuxComponent {

    @Override
    protected void onMount(Element root, Document document) {
        document.byId("nav-home").onClick(e -> navigate("home"));
    }
}

// Mount it:
document.mount(new Sidebar());
```

### 8.7 DomRect

```java
// xss.it.jux.dom.DomRect
public record DomRect(double x, double y, double width, double height,
                      double top, double right, double bottom, double left) {
    public static final DomRect ZERO = new DomRect(0, 0, 0, 0, 0, 0, 0, 0);
    public boolean isEmpty() { ... }
    public boolean contains(double px, double py) { ... }
    public double centerX() { ... }
    public double centerY() { ... }
}
```

### 8.9 DOM Event Types — JavaFX-Style Hierarchy

```java
// xss.it.jux.dom.event.DomEvent — base event class (like javafx.event.Event)
public class DomEvent extends Event {

    /** The root event type for all DOM events. */
    public static final EventType<DomEvent> ANY = new EventType<>(Event.ROOT, "DOM");

    private final String targetSelector;
    private final long timestamp;

    // ... constructors, getters
}

// xss.it.jux.dom.event.MouseEvent — mouse interactions
public class MouseEvent extends DomEvent {

    public static final EventType<MouseEvent> ANY        = new EventType<>(DomEvent.ANY, "MOUSE");
    public static final EventType<MouseEvent> CLICK      = new EventType<>(ANY, "CLICK");
    public static final EventType<MouseEvent> DBLCLICK   = new EventType<>(ANY, "DBLCLICK");
    public static final EventType<MouseEvent> MOUSEDOWN  = new EventType<>(ANY, "MOUSEDOWN");
    public static final EventType<MouseEvent> MOUSEUP    = new EventType<>(ANY, "MOUSEUP");
    public static final EventType<MouseEvent> MOUSEMOVE  = new EventType<>(ANY, "MOUSEMOVE");
    public static final EventType<MouseEvent> MOUSEENTER = new EventType<>(ANY, "MOUSEENTER");
    public static final EventType<MouseEvent> MOUSELEAVE = new EventType<>(ANY, "MOUSELEAVE");
    public static final EventType<MouseEvent> CONTEXTMENU = new EventType<>(ANY, "CONTEXTMENU");

    private final double clientX, clientY;
    private final double offsetX, offsetY;
    private final double pageX, pageY;
    private final int button, buttons;
    private final boolean ctrlKey, shiftKey, altKey, metaKey;

    // ... constructors, getters
}

// xss.it.jux.dom.event.KeyEvent — keyboard interactions
public class KeyEvent extends DomEvent {

    public static final EventType<KeyEvent> ANY     = new EventType<>(DomEvent.ANY, "KEY");
    public static final EventType<KeyEvent> KEYDOWN = new EventType<>(ANY, "KEYDOWN");
    public static final EventType<KeyEvent> KEYUP   = new EventType<>(ANY, "KEYUP");
    public static final EventType<KeyEvent> KEYPRESS = new EventType<>(ANY, "KEYPRESS");

    private final String key;
    private final String code;
    private final int keyCode;
    private final boolean repeat;
    private final boolean ctrlKey, shiftKey, altKey, metaKey;

    // ... constructors, getters
}

// xss.it.jux.dom.event.InputEvent — form input changes
public class InputEvent extends DomEvent {

    public static final EventType<InputEvent> ANY    = new EventType<>(DomEvent.ANY, "INPUT_EVENT");
    public static final EventType<InputEvent> INPUT  = new EventType<>(ANY, "INPUT");
    public static final EventType<InputEvent> CHANGE = new EventType<>(ANY, "CHANGE");

    private final String value;

    // ... constructors, getters
}

// xss.it.jux.dom.event.FocusEvent — focus changes
public class FocusEvent extends DomEvent {

    public static final EventType<FocusEvent> ANY      = new EventType<>(DomEvent.ANY, "FOCUS_EVENT");
    public static final EventType<FocusEvent> FOCUS    = new EventType<>(ANY, "FOCUS");
    public static final EventType<FocusEvent> BLUR     = new EventType<>(ANY, "BLUR");
    public static final EventType<FocusEvent> FOCUSIN  = new EventType<>(ANY, "FOCUSIN");
    public static final EventType<FocusEvent> FOCUSOUT = new EventType<>(ANY, "FOCUSOUT");

    private final String relatedTargetSelector;

    // ... constructors, getters
}

// xss.it.jux.dom.event.ScrollEvent
public class ScrollEvent extends DomEvent {

    public static final EventType<ScrollEvent> ANY    = new EventType<>(DomEvent.ANY, "SCROLL_EVENT");
    public static final EventType<ScrollEvent> SCROLL = new EventType<>(ANY, "SCROLL");

    private final double scrollX, scrollY;
    private final double elementScrollTop, elementScrollLeft;

    // ... constructors, getters
}

// xss.it.jux.dom.event.DragEvent
public class DragEvent extends DomEvent {

    public static final EventType<DragEvent> ANY       = new EventType<>(DomEvent.ANY, "DRAG_EVENT");
    public static final EventType<DragEvent> DRAGSTART = new EventType<>(ANY, "DRAGSTART");
    public static final EventType<DragEvent> DRAG      = new EventType<>(ANY, "DRAG");
    public static final EventType<DragEvent> DRAGEND   = new EventType<>(ANY, "DRAGEND");
    public static final EventType<DragEvent> DRAGOVER  = new EventType<>(ANY, "DRAGOVER");
    public static final EventType<DragEvent> DROP      = new EventType<>(ANY, "DROP");

    private final List<String> dataTransferTypes;

    // ... constructors, getters
}
```

### 8.10 Event Infrastructure (in jux-dom, JavaFX-style)

```java
// xss.it.jux.dom.event.Event — abstract base for all events
public abstract class Event {

    /** Root event type — parent of all event types. */
    public static final EventType<Event> ROOT = new EventType<>("EVENT");

    private final EventType<? extends Event> eventType;
    private final Object source;
    private boolean consumed;

    /** Marks this event as consumed — stops further propagation. */
    public void consume() { this.consumed = true; }

    /** Returns true if this event has been consumed. */
    public boolean isConsumed() { return consumed; }

    public EventType<? extends Event> getEventType() { return eventType; }
    public Object getSource() { return source; }
}

// xss.it.jux.dom.event.EventType<T extends Event> — type-safe event type
public final class EventType<T extends Event> {

    private final EventType<? super T> superType;
    private final String name;

    /**
     * Creates a root event type (no parent).
     *
     * @param name the event type name
     */
    public EventType(String name) { ... }

    /**
     * Creates a child event type.
     *
     * @param superType the parent event type
     * @param name      the event type name
     */
    public EventType(EventType<? super T> superType, String name) { ... }

    public EventType<? super T> getSuperType() { return superType; }
    public String getName() { return name; }
}

// xss.it.jux.dom.event.EventHandler<T extends Event> — handler interface
@FunctionalInterface
public interface EventHandler<T extends Event> {

    /**
     * Handle the given event.
     *
     * @param event the event to handle
     */
    void handle(T event);
}

// xss.it.jux.dom.event.EventRegistration — returned when registering a handler
public interface EventRegistration {

    /**
     * Removes this handler registration.
     * After calling this, the handler will no longer receive events.
     */
    void remove();
}
```

### 8.11 Event Usage Example

```java
// Register typed event handlers on DOM elements — exactly like JavaFX
Document doc = window.document().orElseThrow();

// Click handler on a button
doc.byId("submit-btn").addEventHandler(MouseEvent.CLICK, event -> {
    System.out.println("Clicked at: " + event.getClientX() + ", " + event.getClientY());
    if (event.isCtrlKey()) {
        System.out.println("Ctrl+Click!");
    }
});

// Key handler on an input field
doc.byId("search-input").addEventHandler(KeyEvent.KEYDOWN, event -> {
    if ("Enter".equals(event.getKey())) {
        String query = doc.byId("search-input").getValue();
        performSearch(query);
    }
});

// Input value changes
doc.byId("name-field").addEventHandler(InputEvent.CHANGE, event -> {
    System.out.println("New value: " + event.getValue());
});

// Catch all mouse events on any element
doc.select(".interactive").addEventHandler(MouseEvent.ANY, event -> {
    System.out.println("Mouse event: " + event.getEventType().getName());
});

// Remove a handler later
EventRegistration reg = doc.byId("btn").addEventHandler(MouseEvent.CLICK, e -> { ... });
reg.remove();
```

### 8.8 DOM Package Layout

```
xss.it.jux.dom                        PUBLIC — DOM interfaces
    Document
    Element
    Input
    Image
    Form
    Anchor
    Select
    Video
    Canvas
    LocalStorage
    Console
    DomRect
    DomTransaction

xss.it.jux.dom.component              PUBLIC — component system
    JuxComponent                       abstract base
    (uses @Component from xss.it.jux.core.annotation)

xss.it.jux.dom.event                   PUBLIC — event system
    Event                              abstract base event
    EventType<T>                       type-safe event type with hierarchy
    EventHandler<T>                    @FunctionalInterface handler
    EventRegistration                  handler removal token
    DomEvent                           base DOM event
    MouseEvent                         click, dblclick, mousedown, mouseup, mousemove, ...
    KeyEvent                           keydown, keyup, keypress
    InputEvent                         input, change
    FocusEvent                         focus, blur, focusin, focusout
    ScrollEvent                        scroll
    DragEvent                          dragstart, drag, dragend, dragover, drop

com.xss.it.jux.dom                     PRIVATE — DOM implementation
    DocumentImpl                       Document implementation
    ElementImpl                        Element implementation (live DOM proxy)
    NthElement                         nth(n) proxy for indexed access
    TransactionalElement               transaction-batched element proxy
    DomReadBroker                      synchronous read via SynchronousQueue
    DomWriteQueue                      batched write queue
    DomEventDispatcher                 dispatches native/IPC events to handlers
    ListenerRegistry                   tracks handlers per selector per event type
    JsExprBuilder                      safe JS expression construction
    JsString                           JS string escaping
    DomFactory                         factory for creating Element/Transaction proxies

com.xss.it.jux.dom.html               PRIVATE — HTML builder (qualified export to jux-ui)
    HtmlElement                        in-memory Element builder (document.create())
    HtmlText                           text node for mixed content trees
    HtmlRaw                            raw HTML passthrough (no escaping)
    HtmlSerializer                     serializes HtmlElement trees to HTML strings
    HtmlContentResult                  record: html + deferred event bindings
    DeferredEventBinding               record: selector + EventType + EventHandler
```

---

## 9. jux-ui — Application Framework & Native Bridge

The top-level module. Contains `Application`, `Window`, `Dialog`, `WebView`, and **all native FFI access**. This is the **only module that directly calls native code**.

#### Window Class Hierarchy

```
BaseWindow  (abstract, internal — com.xss.it.jux.ui, non-exported)
    ^                ^
    |                |
  Window           Dialog<T>
(xss.it.jux.      (xss.it.jux.
 ui.gui)            ui.dialog)
```

- **`BaseWindow`** (non-exported) — core infrastructure: native handles, observable properties, webview init, content loading, IPC/messaging, event handling, lifecycle, DevTools, network interception.
- **`Window`** — extends BaseWindow with window state (maximize/minimize/fullscreen), custom chrome (hit-test, snap layouts), context menu, accelerator keys, `requestClose()` with `implicitExit`.
- **`Dialog<T>`** — extends BaseWindow with optional owner `Window`, typed result property, and blocking `showAndWait()` → `Optional<T>`.

### 9.1 Application Lifecycle

```java
// xss.it.jux.ui.Application — the main entry point (JavaFX-style)
public abstract class Application<W extends Window> {

    /**
     * Called before start() — perform non-UI initialization here.
     * Override to set up resources, databases, services.
     * Default implementation does nothing.
     *
     * @throws Exception if initialization fails
     */
    public void init() throws Exception {}

    /**
     * Called when the application is ready. Override this to configure
     * your primary window — analogous to JavaFX's Application.start(Stage).
     *
     * @param window the primary Window for this application
     * @throws Exception if startup fails
     */
    public abstract void start(W window) throws Exception;

    /**
     * Called when the application is shutting down.
     * Override to clean up resources.
     * Default implementation does nothing.
     *
     * @throws Exception if cleanup fails
     */
    public void stop() throws Exception {}

    /**
     * Launch the application. Must be called from main().
     *
     * @param appClass the concrete Application subclass
     * @param args     command-line arguments
     */
    public static void launch(Class<? extends Application<?>> appClass, String... args) { ... }
}
```

**Usage — the canonical Jux application:**

```java
public class HelloWorldApp extends Application<Window> {

    @Override
    public void start(Window window) {
        window.setTitle("Hello World");
        window.setSize(800, 600);

        window.command("greet", msg -> {
            String name = msg.get("name", String.class);
            return IpcResponse.ok("Hello, " + name + "!");
        });

        window.show();
    }

    public static void main(String[] args) {
        launch(HelloWorldApp.class, args);
    }
}
```

### 9.2 Window — Property-Driven (JavaFX-Style)

All window state is exposed as **observable properties** from jux-base. When you change a property, the native window updates automatically. When native state changes (e.g. user resizes), the property updates and fires listeners.

`Window` extends the internal `BaseWindow` class which provides core infrastructure (handles, properties, webview, IPC, events, lifecycle). `Window` adds window state management, custom chrome, and snap layouts.

```java
// xss.it.jux.ui.gui.Window — the primary window (extends BaseWindow)
public class Window extends BaseWindow {

    // ── Observable Properties ──
    // Every piece of window state is a Property — listeners fire on change,
    // native side syncs automatically.

    /**
     * The window title. Changing this property updates the native title bar.
     * Listeners fire with (obs, oldTitle, newTitle).
     *
     * <p>Example:
     * <pre>{@code
     * window.titleProperty().addListener((obs, old, newTitle) -> {
     *     System.out.println("Title changed to: " + newTitle);
     * });
     * window.setTitle("My App");
     * }</pre>
     */
    public StringProperty titleProperty() { ... }
    public String getTitle() { return titleProperty().getValue(); }
    public void setTitle(String title) { titleProperty().setValue(title); }

    /**
     * The window width in logical pixels. Updates on resize.
     */
    public DoubleProperty widthProperty() { ... }
    public double getWidth() { return widthProperty().getValue(); }
    public void setWidth(double width) { widthProperty().setValue(width); }

    /**
     * The window height in logical pixels. Updates on resize.
     */
    public DoubleProperty heightProperty() { ... }
    public double getHeight() { return heightProperty().getValue(); }
    public void setHeight(double height) { heightProperty().setValue(height); }

    /**
     * The window X position in logical pixels. Updates on move.
     */
    public DoubleProperty xProperty() { ... }
    public double getX() { return xProperty().getValue(); }
    public void setX(double x) { xProperty().setValue(x); }

    /**
     * The window Y position in logical pixels. Updates on move.
     */
    public DoubleProperty yProperty() { ... }
    public double getY() { return yProperty().getValue(); }
    public void setY(double y) { yProperty().setValue(y); }

    /**
     * Minimum window width.
     */
    public DoubleProperty minWidthProperty() { ... }
    public void setMinWidth(double v) { minWidthProperty().setValue(v); }

    /**
     * Minimum window height.
     */
    public DoubleProperty minHeightProperty() { ... }
    public void setMinHeight(double v) { minHeightProperty().setValue(v); }

    /**
     * Maximum window width.
     */
    public DoubleProperty maxWidthProperty() { ... }
    public void setMaxWidth(double v) { maxWidthProperty().setValue(v); }

    /**
     * Maximum window height.
     */
    public DoubleProperty maxHeightProperty() { ... }
    public void setMaxHeight(double v) { maxHeightProperty().setValue(v); }

    /**
     * Whether the window is resizable.
     */
    public BooleanProperty resizableProperty() { ... }
    public boolean isResizable() { return resizableProperty().getValue(); }
    public void setResizable(boolean v) { resizableProperty().setValue(v); }

    /**
     * Whether the window has OS decorations (title bar, borders).
     */
    public BooleanProperty decoratedProperty() { ... }
    public boolean isDecorated() { return decoratedProperty().getValue(); }
    public void setDecorated(boolean v) { decoratedProperty().setValue(v); }

    /**
     * Whether the window is always on top.
     */
    public BooleanProperty alwaysOnTopProperty() { ... }
    public boolean isAlwaysOnTop() { return alwaysOnTopProperty().getValue(); }
    public void setAlwaysOnTop(boolean v) { alwaysOnTopProperty().setValue(v); }

    /**
     * Whether the window is fullscreen.
     */
    public BooleanProperty fullscreenProperty() { ... }
    public boolean isFullscreen() { return fullscreenProperty().getValue(); }
    public void setFullscreen(boolean v) { fullscreenProperty().setValue(v); }

    /**
     * Whether the window is maximized. Read-only — set by OS or maximize().
     */
    public ReadOnlyBooleanProperty maximizedProperty() { ... }
    public boolean isMaximized() { return maximizedProperty().getValue(); }

    /**
     * Whether the window is minimized (iconified). Read-only — set by OS or minimize().
     */
    public ReadOnlyBooleanProperty minimizedProperty() { ... }
    public boolean isMinimized() { return minimizedProperty().getValue(); }

    /**
     * Whether the window is currently focused. Read-only — set by OS.
     */
    public ReadOnlyBooleanProperty focusedProperty() { ... }
    public boolean isFocused() { return focusedProperty().getValue(); }

    /**
     * Whether the window is currently showing.
     */
    public ReadOnlyBooleanProperty showingProperty() { ... }
    public boolean isShowing() { return showingProperty().getValue(); }

    /**
     * The window icons at various sizes (16x16, 32x32, 48x48, 256x256, etc.).
     * The OS picks the best size for each context (taskbar, title bar, alt-tab).
     * Modifying this list automatically updates the native window icon.
     *
     * <p>Example:
     * <pre>{@code
     * window.getIcons().addAll(
     *     Image.of("/icons/icon-16.png"),
     *     Image.of("/icons/icon-32.png"),
     *     Image.of("/icons/icon-48.png"),
     *     Image.of("/icons/icon-256.png")
     * );
     *
     * window.getIcons().addListener((ListChangeListener.Change<? extends Image> c) -> {
     *     while (c.next()) {
     *         if (c.wasAdded()) System.out.println("Icons added: " + c.getAddedSubList().size());
     *     }
     * });
     * }</pre>
     */
    public ObservableList<Image> getIcons() { ... }

    /**
     * The window opacity (0.0 = fully transparent, 1.0 = fully opaque).
     */
    public DoubleProperty opacityProperty() { ... }
    public double getOpacity() { return opacityProperty().getValue(); }
    public void setOpacity(double v) { opacityProperty().setValue(v); }

    // ── Convenience Methods ──

    /** Sets both width and height. */
    public void setSize(double width, double height) { ... }

    /** Sets both x and y position. */
    public void setPosition(double x, double y) { ... }

    /** Centers the window on screen. */
    public void center() { ... }

    /** Shows the window (sets showing to true). */
    public void show() { ... }

    /** Hides the window (sets showing to false). */
    public void hide() { ... }

    /** Minimizes the window. */
    public void minimize() { ... }

    /** Maximizes the window. */
    public void maximize() { ... }

    // ── Document (Property — fires listeners when loaded/changed) ──

    /**
     * The DOM document for this window's webview.
     * This is a read-only property that becomes non-null when the page loads.
     * Listen for changes to know when the document is ready.
     *
     * <pre>{@code
     * window.documentProperty().addListener((obs, oldDoc, newDoc) -> {
     *     if (newDoc != null) {
     *         newDoc.getElementById("app").setInnerText("Ready!");
     *     }
     * });
     * }</pre>
     */
    public ReadOnlyObjectProperty<Document> documentProperty() { ... }
    public Document getDocument() { return documentProperty().getValue(); }

    /**
     * Sets the document for this window. Called internally when content loads.
     * Can also be called to inject a Document implementation.
     */
    public void setDocument(Document document) { ... }

    // ── DevTools ──

    /**
     * Opens the browser DevTools inspector panel.
     * No-op if DevTools are disabled.
     */
    public void openDevTools() { ... }

    /** Closes the DevTools panel. */
    public void closeDevTools() { ... }

    /** Toggles DevTools open/closed. */
    public void toggleDevTools() { ... }

    /** Returns true if DevTools are currently open. */
    public boolean isDevToolsOpen() { ... }

    /**
     * Whether DevTools are enabled for this window.
     * Default: true in dev mode, false in production.
     */
    public BooleanProperty devToolsEnabledProperty() { ... }
    public boolean isDevToolsEnabled() { return devToolsEnabledProperty().getValue(); }
    public void setDevToolsEnabled(boolean v) { devToolsEnabledProperty().setValue(v); }

    // ── URL Loading ──

    /** Loads a URL in the webview. */
    public void loadUrl(URI url) { ... }

    /** Loads HTML content directly. */
    public void loadHtml(String html) { ... }

    /** Loads HTML content with a base URI. */
    public void loadHtml(String html, URI baseUri) { ... }

    // ── IPC Commands ──

    /**
     * Registers an IPC command handler on this window.
     *
     * @param name    the command name (invoked from JS via invoke())
     * @param handler the handler that processes the command
     */
    public void command(String name, CommandHandler<?> handler) { ... }

    // ── Events (JavaFX-style) ──
    public EventRegistration addEventHandler(EventType<? extends WindowEvent> type, EventHandler<? super WindowEvent> handler) { ... }
    public EventRegistration addEventFilter(EventType<? extends WindowEvent> type, EventHandler<? super WindowEvent> handler) { ... }

    // ── Lifecycle ──
    @Override
    public void close() { ... }
}
```

**Property-driven usage example:**

```java
public class MyApp extends Application<Window> {

    @Override
    public void start(Window window) {
        window.setTitle("Property Demo");
        window.setSize(800, 600);

        // Icons — multiple sizes, like JavaFX Stage.getIcons()
        window.getIcons().addAll(
            Image.of("/icons/icon-16.png"),
            Image.of("/icons/icon-32.png"),
            Image.of("/icons/icon-256.png")
        );

        // React to title changes
        window.titleProperty().addListener((obs, oldTitle, newTitle) -> {
            System.out.println("Title: " + oldTitle + " → " + newTitle);
        });

        // React to resize
        window.widthProperty().addListener((obs, oldW, newW) -> {
            System.out.println("Width changed: " + newW);
        });

        // React to focus changes (read-only property)
        window.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            System.out.println("Window focused: " + isFocused);
        });

        // Bind a property
        SimpleStringProperty appTitle = new SimpleStringProperty("My App");
        window.titleProperty().bind(appTitle);
        appTitle.setValue("Updated Title"); // window title updates automatically

        window.show();
    }
}
```

### 9.3 Window Events (JavaFX-style)

```java
// xss.it.jux.ui.event.WindowEvent — window lifecycle events
public class WindowEvent extends Event {

    public static final EventType<WindowEvent> ANY            = new EventType<>(Event.ROOT, "WINDOW");
    public static final EventType<WindowEvent> SHOWN          = new EventType<>(ANY, "WINDOW_SHOWN");
    public static final EventType<WindowEvent> HIDDEN         = new EventType<>(ANY, "WINDOW_HIDDEN");
    public static final EventType<WindowEvent> CLOSE_REQUEST  = new EventType<>(ANY, "WINDOW_CLOSE_REQUEST");
    public static final EventType<WindowEvent> FOCUSED        = new EventType<>(ANY, "WINDOW_FOCUSED");
    public static final EventType<WindowEvent> UNFOCUSED      = new EventType<>(ANY, "WINDOW_UNFOCUSED");
    public static final EventType<WindowEvent> RESIZED        = new EventType<>(ANY, "WINDOW_RESIZED");
    public static final EventType<WindowEvent> MOVED          = new EventType<>(ANY, "WINDOW_MOVED");
    public static final EventType<WindowEvent> MAXIMIZED      = new EventType<>(ANY, "WINDOW_MAXIMIZED");
    public static final EventType<WindowEvent> MINIMIZED      = new EventType<>(ANY, "WINDOW_MINIMIZED");

    private final Window window;

    // ... constructors, getters
}
```

### 9.4 WebView (accessed via Window, not directly constructed)

```java
// Access pattern — WebView is internal to Window
Window window = ...; // from Application.start()
Document doc = window.document().orElseThrow();

// Or for raw JS / URL loading:
window.loadUrl(URI.create("https://example.com"));
window.loadHtml("<h1>Hello</h1>");
window.evaluateJs("console.log('hello')");
window.evaluateJs("document.title", result -> System.out.println(result));
window.openDevTools();
window.closeDevTools();
```

### 9.5 IPC Types

```java
// xss.it.jux.ui.ipc.CommandHandler<T>
@FunctionalInterface
public interface CommandHandler<T> {
    IpcResponse handle(InvokeMessage message) throws Exception;
}

// xss.it.jux.ui.ipc.InvokeMessage
public final class InvokeMessage {
    public String command() { ... }
    public String rawJson() { ... }
    public <T> T get(String key, Class<T> type) { ... }
    public <T> Optional<T> getOptional(String key, Class<T> type) { ... }
}

// xss.it.jux.ui.ipc.IpcResponse — sealed Ok/Err
public sealed interface IpcResponse permits IpcResponse.Ok, IpcResponse.Err {
    record Ok(String json) implements IpcResponse { ... }
    record Err(String message) implements IpcResponse { ... }
    static IpcResponse ok(Object value) { ... }
    static IpcResponse error(String msg) { ... }
}
```

### 9.6 jux-ui Package Layout

```
xss.it.jux.ui                         PUBLIC — Application, Platform, AssetSource
    Application                        abstract — extend + override start(Window)
    Platform                           platform utilities, implicitExit, exit()
    AssetSource                        sealed — Classpath, Directory, DevServer
    Image                              image handle (for window icons, tray icons)
xss.it.jux.ui.gui                      PUBLIC — Window, MouseButton
    Window                             primary window class (extends BaseWindow)
    MouseButton                        LEFT, RIGHT, MIDDLE — used by tray and UI events
xss.it.jux.ui.ipc                      PUBLIC — IPC types
    CommandHandler<T>
    InvokeMessage
    IpcResponse
xss.it.jux.ui.event                    PUBLIC — UI event types
    WindowEvent
    WebViewEvent
xss.it.jux.ui.dialog                   PUBLIC — dialogs
    Dialog<T>                          custom webview dialog (extends BaseWindow)
    FileDialogBuilder
    MessageDialog
xss.it.jux.ui.menu                     PUBLIC — menus
    Menu
    MenuItem
    MenuEvent
    ContextMenu
    ContextMenuBuilder
    ContextMenuRequest
xss.it.jux.ui.tray                     PUBLIC — system tray
    TrayIcon
    TrayEvent
xss.it.jux.ui.plugin                   PUBLIC — plugin system
    Plugin

com.xss.it.jux.ui.mem                  PRIVATE — memory management
    Pointer                            interface (AutoCloseable)
    Destructor                         @FunctionalInterface
    PointerRegistry                    GC-safe native handle tracking
com.xss.it.jux.ui                      PRIVATE — base window infrastructure
    BaseWindow                         abstract base for Window and Dialog<T>
com.xss.it.jux.ui.handle               PRIVATE — native handles (NEVER exposed publicly)
    AppHandle                          Composite Pointer — Pattern B
    WindowHandle                       Single Pointer — Pattern A
    WebViewHandle                      Single Pointer — Pattern A
    MenuHandle                         Single Pointer — Pattern A
    TrayHandle                         Single Pointer — Pattern A
    ContextMenuHandle                  Single Pointer — Pattern A
    WindowAccessor                     internal bridge for native segment access
    WindowInitializer                  internal bridge for handle injection
com.xss.it.jux.ui.ffi                  PRIVATE — Panama FFI
    JuxLib                             jextract-generated — DO NOT HAND-EDIT
com.xss.it.jux.ui.ipc                  PRIVATE — IPC dispatch
    ResponseToken                      Shared Pointer — Pattern C
    CommandDispatcher                  ConcurrentHashMap + virtual threads
    UpcallRegistry                     global arena stubs
com.xss.it.jux.ui.native_              PRIVATE — native library loading
    NativeLibraryLoader                extract + load from classpath
    PlatformDetector                   OS + arch detection
com.xss.it.jux.ui.arena                PRIVATE — memory arenas
    NativeArena                        confined arena helpers
com.xss.it.jux.ui.asset                PRIVATE — asset serving
    AssetResolver
    EmbeddedAssets
com.xss.it.jux.ui.lifecycle            PRIVATE — lifecycle management
    AppLifecycle
    AppHandleHolder                    static app handle for Dialog window creation
    ShutdownHook
com.xss.it.jux.ui.thread               PRIVATE — threading
    MainThreadEnforcer
    PlatformRunLoop
```

---

## 9.7 jux-net — Network Interception & Proxying

A dedicated module for intercepting, inspecting, modifying, and forwarding HTTP requests made by the webview.

```java
// xss.it.jux.net.RequestInterceptor — intercept outgoing requests
@FunctionalInterface
public interface RequestInterceptor {
    /**
     * Intercepts an outgoing request. Return the (possibly modified) request
     * to continue, or null to block the request entirely.
     */
    InterceptedRequest intercept(InterceptedRequest request);
}

// xss.it.jux.net.ResponseInterceptor — intercept incoming responses
@FunctionalInterface
public interface ResponseInterceptor {
    /**
     * Intercepts an incoming response before it reaches the webview.
     * Return the (possibly modified) response.
     */
    InterceptedResponse intercept(InterceptedResponse response);
}

// xss.it.jux.net.InterceptedRequest — mutable request wrapper
public interface InterceptedRequest {
    URI getUri();
    void setUri(URI uri);
    String getMethod();
    void setMethod(String method);
    Map<String, String> getHeaders();
    void setHeader(String name, String value);
    void removeHeader(String name);
    Optional<byte[]> getBody();
    void setBody(byte[] body);
    /** Block this request — returns an empty response to the webview. */
    void block();
    boolean isBlocked();
}

// xss.it.jux.net.InterceptedResponse — mutable response wrapper
public interface InterceptedResponse {
    int getStatusCode();
    void setStatusCode(int code);
    Map<String, String> getHeaders();
    void setHeader(String name, String value);
    byte[] getBody();
    void setBody(byte[] body);
    String getBodyAsString();
    void setBodyAsString(String body);
    String getMimeType();
    void setMimeType(String mimeType);
    InterceptedRequest getRequest();
}

// xss.it.jux.net.NetworkInterceptorChain — register interceptors on a Window
public interface NetworkInterceptorChain {
    void addRequestInterceptor(RequestInterceptor interceptor);
    void addResponseInterceptor(ResponseInterceptor interceptor);
    void removeRequestInterceptor(RequestInterceptor interceptor);
    void removeResponseInterceptor(ResponseInterceptor interceptor);
    void clearInterceptors();
}
```

**Usage:**
```java
// On Window — intercept all fetch/XHR requests
window.getNetworkInterceptorChain().addRequestInterceptor(request -> {
    // Proxy API calls to a different server
    if (request.getUri().getHost().equals("api.example.com")) {
        request.setUri(URI.create("http://localhost:8080" + request.getUri().getPath()));
    }
    // Add auth header
    request.setHeader("Authorization", "Bearer " + getToken());
    return request;
});

// Modify responses
window.getNetworkInterceptorChain().addResponseInterceptor(response -> {
    // Inject CORS headers
    response.setHeader("Access-Control-Allow-Origin", "*");
    return response;
});

// Block requests to certain domains
window.getNetworkInterceptorChain().addRequestInterceptor(request -> {
    if (request.getUri().getHost().contains("ads.")) {
        request.block();
    }
    return request;
});
```

**Package layout:**
```
xss.it.jux.net                        PUBLIC
    RequestInterceptor
    ResponseInterceptor
    InterceptedRequest
    InterceptedResponse
    NetworkInterceptorChain

com.xss.it.jux.net                    PRIVATE
    InterceptedRequestImpl
    InterceptedResponseImpl
    NetworkInterceptorChainImpl
```

---

## 9.7 Multi-Window Architecture

Jux supports creating multiple independent windows at runtime. Each window has its own native event loop, webview, IPC channel, and lifecycle.

### Per-Window Event Loop

```
Application.launch()
│
├── Primary Window (main OS thread)
│   └── EventLoop → Resized → resize_webview_to_window()
│                 → CloseRequested → fire_event(1)
│                 → State changes → fire_event(13/14/15)
│
├── Secondary Window 1 (dedicated OS thread)
│   └── EventLoop → same event handling as primary
│
└── Secondary Window 2 (dedicated OS thread)
    └── EventLoop → same event handling as primary
```

Both primary (`c-abi/src/app.rs`) and secondary (`c-abi/src/window.rs`) event loops call `resize_webview_to_window()` on every `Resized` event to keep the webview bounds in sync with the window.

### WindowRegistry

`WindowRegistry` maintains four concurrent maps:
- `windows` — regular Window instances by native pointer
- `dialogs` — Dialog instances by native pointer (isolated from lifecycle)
- `owners` — child → owner inverse mapping
- `children` — owner → Set<child> mapping

The `owners` and `children` maps are protected by `ownershipLock` for atomic updates:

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

### Handle Safety

Property listeners use `trySegment()` for TOCTOU-safe access to native handles:

```java
// Atomic: reads pointer once, returns MemorySegment or null
MemorySegment seg = handle.trySegment();
if (seg != null) {
    JuxLib.jux_window_set_title(seg, newTitle);
}
```

`BaseWindow.close()` uses `AtomicBoolean closeGuard` to ensure only one thread executes the close body.

### Lifecycle

```
new Window() → initWebView() → loadHtml/loadUrl() → show() [blocks]
                                                        ↓
                                              close() → releaseHandles()
                                                        ↓
                                              dispose() → unregister from all registries
                                                        → cleanup hit-test callbacks
                                                        → cleanup DOM and document
```

---

## 9.8 jux-robot — Desktop Automation

The `jux-robot` module provides programmatic desktop automation — mouse control, keyboard simulation, screen capture, pixel color sampling, display enumeration, and **system-wide global hotkeys** — via Rust FFI. **No AWT or Swing classes are used.**

### Public API (`xss.it.jux.robot`)

| Type | Kind | Description |
|---|---|---|
| `Robot` | final class | Main entry point with factory `create()`; all operations as instance methods |
| `MouseButton` | enum | `LEFT`, `RIGHT`, `MIDDLE` with native code mapping |
| `KeyCode` | enum | ~123 platform-agnostic key codes (letters, digits, F-keys, modifiers, nav, numpad, media, system) |
| `MousePosition` | record | `(int x, int y)` — cursor position in logical screen coordinates |
| `ScreenInfo` | record | `(int index, int x, int y, int width, int height, double scaleFactor, boolean primary)` |
| `Color` | record | `(int red, int green, int blue, int alpha)` with hex/ARGB/RGBA conversions |
| `ScreenCapture` | final class | Screenshot data (RGBA pixels); `pixelAt()`, `subRegion()`, `toPngBytes()`, `saveAsPng/Jpeg/Bmp(Path)` |
| `MouseCaptureBox` | final class | Live magnifier — continuously captures a region centered on the cursor at configurable FPS |
| `MouseCaptureBox.Frame` | record | Single magnifier frame: capture, cursor position, center color; `toBase64Png()`, `saveAsPng/Jpeg/Bmp` |
| `MouseCaptureBox.Builder` | class | Builder for `MouseCaptureBox`: `captureSize()`, `frameRate()` |
| `GlobalHotkey` | final class | System-wide hotkey registration (`AutoCloseable`); static `register()`, `shutdownAll()` |
| `HotkeyListener` | interface | `@FunctionalInterface` callback for hotkey events; invoked on a virtual thread |
| `Modifier` | enum | `SHIFT(1)`, `CONTROL(2)`, `ALT(4)`, `META(8)` with `toBitmask()` |

### Private Implementation (`com.xss.it.jux.robot`)

| Type | Description |
|---|---|
| `RobotNative` | Panama FFI downcall handles for all `jux_robot_*` native symbols |

### Native FFI Contract (`c-abi/src/robot/`)

**Rust crates used:** `enigo` (mouse/keyboard simulation), `xcap` (screen capture & monitor enumeration), `image` (PNG/JPEG/BMP encoding). Global hotkeys use platform-native APIs directly: `windows-sys` on Windows, Carbon FFI on macOS, `x11-dl` on Linux.

| Function | Module | Description |
|---|---|---|
| `jux_robot_mouse_move` | mouse | Move cursor to absolute coordinates |
| `jux_robot_mouse_move_smooth` | mouse | Smoothly animated cursor movement (ease-in-out) |
| `jux_robot_mouse_click` | mouse | Click at current position |
| `jux_robot_mouse_double_click` | mouse | Double-click |
| `jux_robot_mouse_press/release` | mouse | Button down/up |
| `jux_robot_mouse_scroll` | mouse | Horizontal + vertical scrolling |
| `jux_robot_mouse_drag` | mouse | Drag from point A to point B |
| `jux_robot_mouse_position` | mouse | Query current cursor position |
| `jux_robot_key_press/release/type` | keyboard | Key down, up, or press+release |
| `jux_robot_type_text` | keyboard | Type a Unicode text string |
| `jux_robot_capture_screen` | screen | Full-screen capture (by monitor index) |
| `jux_robot_capture_region` | screen | Rectangular region capture |
| `jux_robot_free_capture` | screen | Free a capture buffer |
| `jux_robot_pixel_color` | screen | Sample a single pixel's RGBA color |
| `jux_robot_screen_count/info` | screen | Monitor enumeration |
| `jux_robot_encode_png` | screen | Encode RGBA data to PNG in memory (no file I/O) |
| `jux_robot_save_png/jpeg/bmp` | screen | Save RGBA data to image file |
| `jux_robot_delay` | screen | Sleep for N milliseconds |
| `jux_robot_hotkey_set_callback` | hotkey | Set the global hotkey event callback (upcall from Rust → Java) |
| `jux_robot_hotkey_register` | hotkey | Register a global hotkey (keycode + modifier bitmask → hotkey ID) |
| `jux_robot_hotkey_unregister` | hotkey | Unregister a global hotkey by ID |
| `jux_robot_hotkey_unregister_all` | hotkey | Unregister all hotkeys and clear the callback |

### Memory Model

Screen capture data is **value-copied** to a Java `byte[]` immediately, and the native buffer is freed via `jux_robot_free_capture`. No `Pointer`/`PointerRegistry`/`Destructor` is needed — captures are pure value types.

### MouseCaptureBox (Live Magnifier)

`MouseCaptureBox` provides a high-level API for continuous screen capture centered on the cursor. Built on top of `Robot.captureRegion()` and `ScreenCapture.toPngBytes()`, it runs a capture loop on a virtual thread and delivers `Frame` records to a callback. Frames can be exported as base64 PNG (`toBase64Png()`) for high-quality display in webviews, or saved directly to files.

### Global Hotkeys

`GlobalHotkey` provides system-wide hotkey support — hotkeys fire even when the application window is **not focused**. The implementation spans four layers:

1. **Rust** (`c-abi/src/robot/hotkey.rs`): Platform-native hotkey registration on a dedicated background thread (`jux-hotkey-thread`) with its own event loop. Commands (register/unregister) are dispatched via `mpsc` channels.
2. **Panama FFI** (`RobotNative`): Downcall handles for `jux_robot_hotkey_*` functions. An upcall stub is created via `Linker.nativeLinker().upcallStub()` in `Arena.global()`.
3. **Java dispatch** (`GlobalHotkey.nativeCallback`): A static `ConcurrentHashMap<Integer, HotkeyListener>` maps native hotkey IDs to listeners. Each event is dispatched on a new virtual thread via `Thread.startVirtualThread()`.
4. **Public API**: `GlobalHotkey.register(KeyCode, HotkeyListener, Modifier...)` returns an `AutoCloseable` handle. `GlobalHotkey.shutdownAll()` cleans up on exit.

**Platform support:**
- **Windows:** `RegisterHotKey` / `UnregisterHotKey` via `windows-sys`, with a dedicated `GetMessageW` message loop thread
- **macOS:** Carbon `RegisterEventHotKey` / `UnregisterEventHotKey` with `RunApplicationEventLoop` on a dedicated thread
- **Linux:** X11 `XGrabKey` / `XUngrabKey` via `x11-dl` with `select()`-based event polling — **Wayland is not supported** (no global hotkey protocol)

**Modifier bitmask:** `SHIFT=1`, `CONTROL=2`, `ALT=4`, `META=8` — matches `Modifier.nativeBit()` and the Rust `map_modifiers()` function.

### Threading

Robot methods may be called from any thread. The Rust side uses a global `Mutex<Enigo>` to serialize access to the underlying input simulation library. `MouseCaptureBox` runs its capture loop on a dedicated virtual thread; the callback is invoked on that thread. Global hotkey callbacks arrive from the Rust `jux-hotkey-listener` thread and are dispatched to Java virtual threads.

### Coordinate Systems

- **Mouse coordinates:** logical (unscaled) screen pixels, virtual desktop coordinate system. Negative values are valid on multi-monitor setups.
- **Screen capture dimensions:** physical pixels. Use `ScreenInfo.scaleFactor()` to convert between logical and physical.
- **KeyCode:** represents physical key positions, not characters. Use `Robot.typeText(String)` for character/text input with proper keyboard layout handling.

---

## 10. Native Code Organization

**All native code — Rust sources, C headers, compiled binaries — lives in the `c-abi/` directory at project root.**

### 10.1 Directory Layout

```
c-abi/
├── Cargo.toml                        Rust crate definition
├── build.rs                          cbindgen → generates jux.h
├── include/
│   └── jux.h                         Generated C header (do not hand-edit)
├── src/                              Rust source files
│   ├── lib.rs
│   ├── app.rs                        jux_app_* · jux_app_destroy · jux_run_loop
│   ├── window.rs                     jux_window_* · jux_window_destroy
│   ├── webview.rs                    jux_webview_* · jux_webview_destroy
│   ├── ipc.rs                        jux_ipc_* · jux_response_token_drop
│   ├── dialog.rs                     jux_dialog_*
│   ├── event.rs                      jux_event_*
│   ├── menu.rs                       jux_menu_* · jux_menu_destroy
│   ├── tray.rs                       jux_tray_* · jux_tray_destroy
│   ├── plugin.rs                     jux_plugin_*
│   ├── asset.rs                      jux_asset_*
│   ├── strings.rs                    jux_free_string
│   └── robot/                        Desktop automation module
│       ├── mod.rs                    Module root, global Enigo mutex
│       ├── hotkey.rs                 jux_robot_hotkey_* (global hotkey register/unregister/callback)
│       ├── mouse.rs                  jux_robot_mouse_* (move, click, drag, scroll, position)
│       ├── keyboard.rs               jux_robot_key_* · jux_robot_type_text
│       └── screen.rs                 jux_robot_capture_* · jux_robot_pixel_color · jux_robot_save_*
└── bin/                              Compiled platform-specific binaries
    ├── windows/x86_64/jux.dll
    ├── macos/aarch64/libjux.dylib
    ├── macos/x86_64/libjux.dylib
    └── linux/x86_64/libjux.so
```

### 10.2 JAR Resource Layout

Native libraries are packaged into the **jux-core** JAR under `/native/`:

```
jux-core/src/main/resources/native/
├── windows/x86_64/jux.dll
├── macos/aarch64/libjux.dylib
├── macos/x86_64/libjux.dylib
├── linux/aarch64/libjux.so
└── linux/x86_64/libjux.so
```

`NativeLibraryLoader` (in `com.xss.it.jux.core`) extracts the correct binary at startup to `~/.jux-toolkit/lib/` and loads it via `System.load()`.

### 10.3 buildAll Task

The root `build.gradle` provides a `buildAll` task that:

1. Builds the Rust C ABI crate via `cargo build --release` (in `c-abi/`)
2. Copies the compiled native library to `jux-core/src/main/resources/native/{os}/{arch}/`
3. Also archives it to `c-abi/bin/{os}/{arch}/` for reference
4. Builds and tests all Java modules

```bash
# Full build: native + Java
./gradlew buildAll

# Skip native build (Java only, uses cached native libs)
./gradlew buildAll -PskipNative

# Native build only (no Java)
./gradlew buildAll -PnativeOnly
```

### 10.4 Who Calls Native

- **jux-core** handles extraction and loading of the native library (`NativeLibraryLoader`)
- **jux-ui** calls native FFI functions directly via `com.xss.it.jux.ui.ffi.JuxLib`
- **jux-dom** and **jux-net** access native through `jux-ui`'s public API, never directly

All native source code lives in `c-abi/`, never in any Java module's source tree.

---

## 11. Critical Architectural Constraints

### 11.1 The Main Thread Constraint (macOS)

`tao`'s event loop (`EventLoop::run()`) and AppKit **must run on the OS process main thread**. A native C launcher is mandatory.

### 11.2 `jux_run_loop()` Never Returns

On macOS and Windows this function diverges. All Java setup happens either in the builder phase or in event callbacks after the loop starts.

### 11.3 Upcall Stubs Must Outlive Native Registration

Panama upcall stubs allocated with `Arena.global()` must live in `UpcallRegistry` for the process lifetime. A GC'd stub while registered in the C layer is a guaranteed crash.

### 11.4 No `MemorySegment` Above `com.xss.it.jux.ui.ffi`

Panama types (`MemorySegment`, `Arena`, `MemoryLayout`) never appear in any public API signature. They stay in `com.xss.it.jux.ui.ffi` and `com.xss.it.jux.ui.arena`.

### 11.5 No Raw `long` Pointer Above `com.xss.it.jux.ui.handle`

Raw pointer values are never stored in fields directly. They always live inside an `AtomicLong` owned by `PointerRegistry`, wrapped in a handle type implementing `Pointer`.

### 11.6 No Native Handles in Public API

`Pointer`, `Destructor`, `PointerRegistry`, and all handle types (`AppHandle`, `WindowHandle`, `WebViewHandle`, etc.) live in `com.xss.it.jux.ui.*` packages. They are **NEVER** exposed in any public API signature. Users interact with `Window`, `Application`, and `Document` — never with handles.

### 11.7 Checked Exceptions Cannot Cross FFI

Every upcall catches all `Throwable`, logs it, returns a safe default, and surfaces the error via `jux_ipc_respond_error`. Nothing propagates across the FFI boundary.

---

## 12. Memory Management

### 12.1 Handle Patterns

The memory management system lives in `com.xss.it.jux.ui.mem`:

- **`Pointer`** — interface (`extends AutoCloseable`) — `ptr()`, `isAlive()`, `ptrOrThrow()`, `close()`
- **`Destructor`** — `@FunctionalInterface` — `void free(long ptr)` — idempotent, non-throwing
- **`PointerRegistry`** — singleton — `PhantomReference` + `ReferenceQueue` GC safety net, `AtomicLong.getAndSet(0)` for exactly-once destruction

### 12.2 Handle Types (all in `com.xss.it.jux.ui.handle`)

- **Pattern A — Single Handle** — one native pointer per Java object (`WindowHandle`, `WebViewHandle`, `MenuHandle`, `TrayHandle`)
- **Pattern B — Composite Handle** — multiple ordered pointers (`AppHandle`)
- **Pattern C — Shared Handle** — reference-counted (`ResponseToken`)

### 12.3 Allocation Decision Table

| Resource | Lifetime | Mechanism |
|---|---|---|
| Window / WebView / App / Token handle | Until `close()` or GC | `PointerRegistry` |
| C string argument to a single FFI call | Duration of the call | `Arena.ofConfined()` in try-with-resources |
| Upcall stub (function pointer into Java) | Process lifetime | `Arena.global()` + `UpcallRegistry` |
| `char*` returned by C ABI | Until Java copies it | `jux_free_string()` in `finally` |

### 12.4 Leak Detection in Tests

`PointerRegistry.activeCount()` provides exact handle counts. Every `Pointer` implementation must have:

1. Explicit `close()` test
2. GC collection test (`System.gc()` + sleep + `activeCount()` assert)
3. Concurrent close from N threads — no double-free

Handle classes (`WindowHandle`, `WebViewHandle`) also provide `trySegment()` — a TOCTOU-safe method that atomically reads the pointer and returns a `MemorySegment` or `null`, eliminating the race between `isAlive()` and `segment()` calls. `BaseWindow.close()` uses an `AtomicBoolean` close guard to ensure the close body executes at most once even under concurrent access.

---

## 13. Layer Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                   Java Application Code                     │
│     (extends Application<Window>, overrides start(Window))  │
└───────────────────────────┬─────────────────────────────────┘
                            │ uses
┌───────────────────────────▼─────────────────────────────────┐
│  PUBLIC API — xss.it.jux.ui.* / xss.it.jux.dom.*           │
│  Application · Window · Document · Element · IpcResponse    │
│  Properties · ObservableList · ChangeListener               │
└───────────────────────────┬─────────────────────────────────┘
                            │ delegates to
┌───────────────────────────▼─────────────────────────────────┐
│  PRIVATE API — com.xss.it.jux.ui.* / com.xss.it.jux.dom.*  │
│  handle (Pointer) · ipc · ffi · arena · mem                 │
│  PointerRegistry — GC safety net for all handles            │
└───────────────────────────┬─────────────────────────────────┘
                            │ Panama FFI (jux-ui only)
┌───────────────────────────▼─────────────────────────────────┐
│          C ABI — c-abi/ (.so / .dll / .dylib)                │
│  extern "C" — jux_window_* · jux_ipc_* · …                 │
└───────────────────────────┬─────────────────────────────────┘
                            │ Rust
┌───────────────────────────▼─────────────────────────────────┐
│      wry · tao · tauri-runtime · tauri-plugin-*             │
└───────────────────────────┬─────────────────────────────────┘
                            │ OS
┌───────────────────────────▼─────────────────────────────────┐
│  macOS: AppKit + WKWebView                                  │
│  Windows: Win32 + WebView2                                  │
│  Linux: GTK + WebKitGTK                                     │
└─────────────────────────────────────────────────────────────┘
```

---

## 14. The C ABI Crate — jux-c-abi

Located in `c-abi/`.

### 14.1 Function Naming

```
jux_{module}_{verb}[_{qualifier}]
```

Every resource type has a matching `_destroy`:

```
jux_app_destroy(long)              ← AppHandle destructor
jux_window_destroy(long)           ← WindowHandle destructor
jux_webview_destroy(long)          ← WebViewHandle destructor
jux_response_token_drop(long)      ← ResponseToken destructor
jux_menu_destroy(long)             ← MenuHandle destructor
jux_tray_destroy(long)             ← TrayHandle destructor
```

### 14.2 Result Type

```c
typedef struct {
    int32_t code;      /* 0 = success */
    char*   message;   /* NULL on success — caller must jux_free_string() on failure */
} JuxResult;
```

### 14.3 String Ownership

| Direction | Owner | Java side action |
|---|---|---|
| Java → C (argument) | Java — valid for call duration only | `Arena.ofConfined()`, freed at block exit |
| C → Java (returned `char*`) | C allocates, caller frees | `jux_free_string()` in `finally` |
| C → Java (callback `const char*`) | Valid only during callback | Copy to Java `String` immediately |

---

## 15. Panama FFI Layer

### 15.1 Code Generation

```bash
jextract \
  --output jux-ui/src/main/java \
  --target-package com.xss.it.jux.ui.ffi \
  --library jux \
  c-abi/include/jux.h
```

Generated files are committed, annotated `@Generated`, and never hand-edited. Re-run after any `jux.h` change.

---

## 16. Public API Design

### 16.1 Key Design Principle: No Handles in Public API

Users interact with `Window`, `Document`, `Element`, `Application`. They **never** see `Pointer`, `WindowHandle`, `AppHandle`, `MemorySegment`, or any native type.

```java
// ✅ Public API — clean, handle-free
public class Window extends BaseWindow {  // BaseWindow is internal (non-exported)
    public void setTitle(String title) { ... }
    // internally: com.xss.it.jux.ui.handle.WindowHandle does the FFI call
}

// ❌ NEVER expose handles
// public WindowHandle getHandle() ← FORBIDDEN
```

### 16.2 Event Flow: Native ↔ Java ↔ JS

```
┌──────────────┐     Panama FFI      ┌──────────────────┐
│  Native/OS   │ ──── upcall ─────→  │  com.xss.it.jux  │
│  (tao/wry)   │ ←── downcall ────── │  .ui.handle.*    │
└──────────────┘                      └────────┬─────────┘
                                               │ fires
                                      ┌────────▼─────────┐
                                      │  Event System     │
                                      │  WindowEvent      │
                                      │  DomEvent         │
                                      └────────┬─────────┘
                                               │ dispatches to
                                      ┌────────▼─────────┐
                                      │  User Handlers    │
                                      │  (lambdas)        │
                                      └────────┬─────────┘
                                               │ may call
                                      ┌────────▼─────────┐
                                      │  Window.evaluateJs│
                                      │  (Java → JS)      │
                                      └──────────────────┘

JS → Java (IPC):
  invoke('command', {data}) → CommandDispatcher → virtual thread → IpcResponse

Java → JS:
  window.evaluateJs("updateUI()") → JuxLib.jux_webview_evaluate_script()

Native → Java (events):
  tao WindowEvent → upcall → UpcallRegistry → EventDispatcher → WindowEvent → user handler

Java → Native:
  window.setTitle("X") → WindowHandle.ptrOrThrow() → JuxLib.jux_window_set_title()
```

---

## 17. Event System — JavaFX-Style

The event system spans `jux-dom` (DOM events, base `Event` class) and `jux-ui` (window/UI events). Both use the same `EventType` hierarchy and `EventHandler` interface.

### 17.1 Event Type Hierarchy

```
Event.ROOT
├── DomEvent.ANY                     (in jux-dom)
│   ├── MouseEvent.ANY
│   │   ├── MouseEvent.CLICK
│   │   ├── MouseEvent.DBLCLICK
│   │   ├── MouseEvent.MOUSEDOWN
│   │   ├── MouseEvent.MOUSEUP
│   │   ├── MouseEvent.MOUSEMOVE
│   │   ├── MouseEvent.MOUSEENTER
│   │   ├── MouseEvent.MOUSELEAVE
│   │   └── MouseEvent.CONTEXTMENU
│   ├── KeyEvent.ANY
│   │   ├── KeyEvent.KEYDOWN
│   │   ├── KeyEvent.KEYUP
│   │   └── KeyEvent.KEYPRESS
│   ├── InputEvent.ANY
│   │   ├── InputEvent.INPUT
│   │   └── InputEvent.CHANGE
│   ├── FocusEvent.ANY
│   │   ├── FocusEvent.FOCUS
│   │   ├── FocusEvent.BLUR
│   │   ├── FocusEvent.FOCUSIN
│   │   └── FocusEvent.FOCUSOUT
│   ├── ScrollEvent.ANY
│   │   └── ScrollEvent.SCROLL
│   └── DragEvent.ANY
│       ├── DragEvent.DRAGSTART
│       ├── DragEvent.DRAG
│       ├── DragEvent.DRAGEND
│       ├── DragEvent.DRAGOVER
│       └── DragEvent.DROP
└── WindowEvent.ANY                  (in jux-ui)
    ├── WindowEvent.SHOWN
    ├── WindowEvent.HIDDEN
    ├── WindowEvent.CLOSE_REQUEST
    ├── WindowEvent.FOCUSED
    ├── WindowEvent.UNFOCUSED
    ├── WindowEvent.RESIZED
    ├── WindowEvent.MOVED
    ├── WindowEvent.MAXIMIZED
    └── WindowEvent.MINIMIZED
```

### 17.2 Handler Registration

```java
// On Window — UI events
window.addEventHandler(WindowEvent.CLOSE_REQUEST, event -> {
    System.out.println("Close requested!");
    event.consume(); // prevent close
});

window.addEventHandler(WindowEvent.RESIZED, event -> {
    System.out.println("Window resized");
});

// On DOM elements — DOM events
doc.byId("btn").addEventHandler(MouseEvent.CLICK, event -> {
    System.out.println("Button clicked at " + event.getClientX());
});

// Catch-all — handles any sub-event
doc.select("*").addEventHandler(DomEvent.ANY, event -> {
    System.out.println("DOM event: " + event.getEventType().getName());
});
```

### 17.3 Event Filters (capturing phase)

```java
// Filters fire BEFORE handlers — can consume to prevent handler execution
window.addEventFilter(WindowEvent.CLOSE_REQUEST, event -> {
    if (!canClose()) {
        event.consume(); // block the close
    }
});
```

---

## 18. IPC & JS Bridge

### 18.1 Protocol

```javascript
// JS → Java
import { invoke } from '@tauri-apps/api/core';
const result = await invoke('greet', { name: 'World' });

// Java → JS (push)
window.emit('data-ready', Map.of("rows", 1024));
window.evaluateJs("window.notify()");
```

### 18.2 Reserved IPC Commands

```
__jux_dom_event               DOM event dispatch
__jux_dom_read_result         DOM read result callback
__jux_context_menu            Context menu request from JS
__jux_hittest_update          Hit test region update from JS
__jux_i18n_set_locale         Locale change request from JS (payload: {locale})
__jux_i18n_update             Translation push from Java (channel, payload: {locale, entries})
```

---

## 19. Threading Model

```
OS Main Thread (native launcher)
  └─ tao/AppKit/Win32/GTK event loop
       └─ Java upcalls arrive here  ←  must return in microseconds
            └─ immediately handed off to virtual thread pool

Java App Thread (pthread from launcher)
  └─ Application.start(Window) — then idle

Virtual Thread Pool (Executors.newVirtualThreadPerTaskExecutor)
  └─ All CommandHandlers, EventHandlers, AssetResolver
       ← can block freely: JDBC, Files.readString(), HTTP, etc.
```

**Rules:**

1. Never block the OS main thread. Upcalls must return immediately.
2. Post-launch window mutations go via `Platform.runLater(Runnable)`.
3. IPC commands automatically run on virtual threads.
4. DOM reads park the calling virtual thread — never block a platform thread.
5. `PointerRegistry` is thread-safe — concurrent close from any thread is safe.

---

## 20. Context Menus

### 20.1 Building Menus

```java
// xss.it.jux.ui.menu.ContextMenuBuilder
public final class ContextMenuBuilder {
    public ContextMenuBuilder item(String id, String label) { ... }
    public ContextMenuBuilder item(String id, String label, byte[] icon) { ... }
    public ContextMenuBuilder item(String id, String label, String accelerator) { ... }
    public ContextMenuBuilder checkItem(String id, String label, boolean checked) { ... }
    public ContextMenuBuilder separator() { ... }
    public ContextMenuBuilder submenu(String label, ContextMenu sub) { ... }
    public ContextMenu build() { ... }
}

// xss.it.jux.ui.menu.MenuItem — immutable item descriptor
public record MenuItem(String id, String label, MenuItemType type,
                       boolean checked, boolean enabled, byte[] iconData) {
    public static MenuItem normal(String id, String label) { ... }
    public static MenuItem normal(String id, String label, byte[] icon) { ... }
    public static MenuItem separator() { ... }
    public static MenuItem checkbox(String id, String label, boolean checked) { ... }
    public static MenuItem radio(String id, String label, boolean checked) { ... }
}

// xss.it.jux.ui.menu.MenuEvent — fired when a native menu item is clicked
public record MenuEvent(String itemId, boolean checked) { ... }
```

### 20.2 Menu Event Handling

Native menus (context menus, tray menus) fire events through a global dispatch system. Register a handler via `Menu.setOnItemClick()`:

```java
ContextMenu menu = new ContextMenuBuilder()
    .item("show", "Show Window", Image.of("/icons/show.png").getData())
    .separator()
    .item("exit", "Exit")
    .build();

menu.setOnItemClick(event -> {
    switch (event.itemId()) {
        case "show" -> window.show();
        case "exit" -> Platform.exit();
    }
});
```

Menu items optionally accept PNG icon bytes via the `item(id, label, icon)` overload. Icons are decoded to RGBA and rendered as native menu item icons by the OS. Pass `null` or use the two-argument overload for items without icons.

### 20.3 ContextMenuRequest

```java
// xss.it.jux.ui.menu.ContextMenuRequest
public record ContextMenuRequest(
    double cursorX, double cursorY,
    DomRect elementBounds,
    String elementId,
    String elementType,
    Map<String, String> data,
    Window window
) {}
```

---

## 21. Custom Titlebar & Hit Testing

Enable `setCustomChrome(true)` to replace the native titlebar with your own HTML/CSS while preserving resize borders, DWM shadow, and Windows 11 snap layouts.

### 21.1 How It Works (Windows)

The native layer subclasses the window's WndProc:

- **WM_NCCALCSIZE** — extends the client area over the titlebar. `WS_CAPTION`, `WS_THICKFRAME`, and `WS_MAXIMIZEBOX` are preserved so snap layouts, resize borders, and DWM shadow still work.
- **WM_NCHITTEST** — calls a Java callback that checks registered `HitSpot` / `HitTestRegion` entries and returns the appropriate HT code (`HTCAPTION`, `HTMINBUTTON`, `HTMAXBUTTON`, `HTCLOSE`, `HTCLIENT`).
- **WM_NCMOUSEMOVE / WM_NCLBUTTONDOWN / WM_NCLBUTTONUP** — toggled via JS (`data-jux-snap-hover` attribute) and forwarded as client-area messages so HTML buttons receive hover and click events.
- **WM_NCRBUTTONUP** — opens the native system menu on right-click on the caption area.

A transparent overlay child HWND is positioned over the maximize button and returns `HTMAXBUTTON` from `WM_NCHITTEST`, which triggers the Windows 11 Snap Layouts flyout. The overlay forwards click events to the WebView and toggles hover state via JS.

### 21.2 Window Control API

Bind HTML buttons to native window controls with a single Java call per button. The framework handles everything: hit-test registration, IPC wiring, `data-jux-hit` attribute injection, and click handling. The HTML only needs elements with `id` attributes.

```java
window.setCustomChrome(true);
window.setTitleBarHeight(40);
window.setDragControl("titlebar");      // draggable caption area
window.setMinimizeControl("btn-min");
window.setMaximizeControl("btn-max");   // snap layouts work automatically
window.setCloseControl("btn-close");
```

```html
<header id="titlebar">
    <span>My App</span>
    <button id="btn-min">—</button>
    <button id="btn-max">☐</button>
    <button id="btn-close">✕</button>
</header>
```

Under the hood:
- `setDragControl` registers a `HitSpot.caption`, injects `-webkit-app-region: drag` on the element and `no-drag` on interactive children (buttons, inputs, links)
- `set*Control` (min/max/close) registers a `HitSpot`, registers the IPC command, and injects `data-jux-hit` + `onclick` on the HTML element via JS

CSS hover requires the `[data-jux-snap-hover]` selector alongside `:hover` (the snap layout overlay blocks native hover on the maximize button):

```css
#btn-min:hover, #btn-min[data-jux-snap-hover],
#btn-max:hover, #btn-max[data-jux-snap-hover] {
    background-color: var(--jux-snap-hover-bg, rgba(55,65,81,0.6));
}
#btn-close:hover, #btn-close[data-jux-snap-hover] { background: rgba(220,38,38,0.9); }
```

The CSS `cursor` property is read automatically and applied to the native overlay.

When a window is disposed, it calls `UpcallRegistry.unregisterHitTestWindow(hitTestId)` to remove its entry from the `hitTestWindows` map. This prevents memory leaks (strong references keeping disposed windows alive) and stale callbacks on disposed windows.

---

## 22. Tray Icon & ImplicitExit

### 22.1 Platform.implicitExit

Controls whether the application exits when the last window closes. Like JavaFX's `Platform.setImplicitExit(boolean)`.

```java
// Default: true — app exits when last window closes
Platform.setImplicitExit(false);  // window hides on close, event loop stays alive
Platform.isImplicitExit();        // query current value
Platform.exit();                  // explicitly terminate from tray menu
```

When `implicitExit` is `false`, closing the window calls `hide()` instead of `close()`. The native event loop keeps running, allowing tray icons and background work to continue.

### 22.2 MouseButton

```java
// xss.it.jux.ui.gui.MouseButton — shared across tray and UI events
public enum MouseButton {
    LEFT(0), RIGHT(1), MIDDLE(2);

    public int code() { ... }
    public static MouseButton fromCode(int code) { ... }
}
```

### 22.3 TrayIcon

```java
// xss.it.jux.ui.tray.TrayIcon
public final class TrayIcon implements AutoCloseable {
    public TrayIcon(Image icon, String tooltip) { ... }
    public void setTooltip(String tooltip) { ... }
    public void setIcon(Image icon) { ... }
    public void setMenu(ContextMenu menu) { ... }
    public void setOnEvent(Consumer<TrayEvent> handler) { ... }
    public Consumer<TrayEvent> getOnEvent() { ... }
    public boolean isAlive() { ... }
    public void close() { ... }
}
```

The context menu is shown **only on right-click** (native behavior). Left-click does not show the menu. Use `setOnEvent()` to handle click and double-click events with full `MouseButton` information.

### 22.4 TrayEvent

```java
// xss.it.jux.ui.tray.TrayEvent — sealed, carries MouseButton
public sealed interface TrayEvent permits TrayEvent.Click, TrayEvent.DoubleClick {
    MouseButton button();
    record Click(MouseButton button) implements TrayEvent {}
    record DoubleClick(MouseButton button) implements TrayEvent {}
}
```

### 22.5 Typical Tray Application Pattern

```java
@Override
public void start(Window window) {
    // 1. Disable implicit exit — window hides instead of closing
    Platform.setImplicitExit(false);

    // 2. Create tray icon with context menu
    Image icon = Image.of("/icons/tray.png");
    byte[] iconBytes = icon.getData();
    TrayIcon tray = new TrayIcon(icon, "My App");

    ContextMenu menu = new ContextMenuBuilder()
        .item("show", "Show Window", iconBytes)
        .separator()
        .item("exit", "Exit", iconBytes)
        .build();

    // 3. Handle menu item clicks
    menu.setOnItemClick(event -> {
        switch (event.itemId()) {
            case "show" -> Platform.runLater(window::show);
            case "exit" -> Platform.exit();
        }
    });
    tray.setMenu(menu);

    // 4. Double-click tray → show window
    tray.setOnEvent(event -> {
        if (event instanceof TrayEvent.DoubleClick dbl
                && dbl.button() == MouseButton.LEFT) {
            Platform.runLater(window::show);
        }
    });

    window.show();
}
```

---

## 22.6 OS Notifications

Native desktop notifications are available via the `Notification` builder API. Notifications support an app name, app icon (ICO), notification title, body, type (urgency), inline icon (PNG), and sound.

### NotificationType

```java
// xss.it.jux.ui.notification.NotificationType
public enum NotificationType {
    INFORMATION(0),  // default — low urgency
    WARNING(1),      // normal urgency
    ERROR(2);        // critical urgency

    public int getCode() { ... }
}
```

### NotificationSound

Cross-platform sound enum with per-platform mappings:

```java
// xss.it.jux.ui.notification.NotificationSound
public enum NotificationSound {
    DEFAULT,     // Windows: "Default",   macOS: "Default",  Linux: "message-new-instant"
    IM,          // Windows: "IM",        macOS: "Tink",     Linux: "message-new-instant"
    MAIL,        // Windows: "Mail",      macOS: "Glass",    Linux: "message-new-email"
    REMINDER,    // Windows: "Reminder",  macOS: "Ping",     Linux: "alarm-clock-elapsed"
    SMS,         // Windows: "SMS",       macOS: "Tink",     Linux: "message-new-instant"
    ALARM,       // Windows: "Alarm",     macOS: "Sosumi",   Linux: "alarm-clock-elapsed"
    ALARM2,      // Windows: "Alarm2",    macOS: "Basso",    Linux: "alarm-clock-elapsed"
    CALL,        // Windows: "Call",      macOS: "Purr",     Linux: "phone-incoming-call"
    CALL2;       // Windows: "Call2",     macOS: "Hero",     Linux: "phone-incoming-call"

    public String getSoundName() { ... }    // auto-selects for current OS (uses Platform.getOS())
    public String getWindowsName() { ... }
    public String getMacName() { ... }
    public String getLinuxName() { ... }
}
```

### Notification (Builder API)

```java
// xss.it.jux.ui.notification.Notification
public final class Notification {
    public static Builder builder(String title, String body) { ... }

    public static final class Builder {
        public Builder appName(String appName) { ... }    // app identity name (header)
        public Builder appIcon(Image appIcon) { ... }     // app identity icon (ICO, header)
        public Builder type(NotificationType type) { ... }
        public Builder icon(Image icon) { ... }           // inline image (PNG, body)
        public Builder sound(boolean enabled) { ... }     // default sound on/off
        public Builder sound(NotificationSound s) { ... } // enum sound (cross-platform)
        public Builder sound(String soundName) { ... }    // raw platform-specific name
        public void show() { ... }
    }
}
```

### Usage Examples

```java
// Simple notification with app branding and icon
Notification.builder("Update Available", "Version 2.0 is ready to install.")
    .appName("My App")
    .appIcon(Image.of("/icons/app.ico"))
    .show();

// Error notification with sound and inline image
Notification.builder("Build Failed", "Compilation errors in module core.")
    .appName("My App")
    .appIcon(Image.of("/icons/app.ico"))
    .type(NotificationType.ERROR)
    .icon(Image.of("/icons/error.png"))
    .sound(NotificationSound.ALARM)
    .show();

// Warning with default sound
Notification.builder("Low Disk Space", "Less than 1 GB remaining.")
    .type(NotificationType.WARNING)
    .sound(true)
    .show();
```

### Native Layer

- **Rust:** `c-abi/src/notification.rs`
- **Windows:** Uses WinRT toast notifications via `tauri-winrt-notification` with a properly registered Application User Model ID (AUMID). On first notification, a Start Menu shortcut is created automatically via COM (`IShellLinkW` + `IPropertyStore`) with the app name, app icon, and AUMID. This ensures the notification header shows your app name and icon — not "Windows PowerShell".
- **macOS / Linux:** Uses the `notify-rust` crate. On Linux, `NotificationType` maps to D-Bus urgency levels (Low, Normal, Critical).
- **FFI function:** `jux_notification_show(app_name, title, body, notif_type, sound_name, icon_data, icon_len, app_icon_data, app_icon_len) → JuxResult`
- **Icon handling:** Notification body icons (PNG) are written to a temporary file. App identity icons (ICO) are written to a persistent file in `%APPDATA%/JuxToolkit/` and referenced by the Start Menu shortcut.

### Thread Safety

`Notification.Builder.show()` is safe to call from any thread, including virtual threads. The native call is synchronous and typically completes quickly.

---

## 23. Dialog API

### 23.0 Dialog\<T\> — Custom Webview Dialogs

`Dialog<T>` extends `BaseWindow` to provide a modal-style window with a typed result. It creates its own native window and can block the calling thread until the user closes it or sets a result.

```java
// xss.it.jux.ui.dialog.Dialog<T> — custom dialog with typed result
public class Dialog<T> extends BaseWindow {
    public Dialog()                            // no owner
    public Dialog(Window owner)                // with optional owner

    public Window getOwner()                   // optional owner window
    public ReadOnlyObjectProperty<T> resultProperty()
    public T getResult()
    public void setResult(T value)

    public void show()                         // show (auto-inits webview)
    public void hide()
    public Optional<T> showAndWait()           // blocks until close, returns result
    public void close()                        // closes and signals waiters
}
```

**Usage example:**

```java
Dialog<String> dialog = new Dialog<>(ownerWindow);
dialog.setTitle("Enter Name");
dialog.setSize(400, 300);
dialog.loadResources("/web/dialogs", "name-input.html");

dialog.command("submit", msg -> {
    String name = msg.get("name", String.class);
    dialog.setResult(name);
    dialog.close();
    return IpcResponse.ok();
});

Optional<String> name = dialog.showAndWait();
name.ifPresent(n -> System.out.println("User entered: " + n));
```

**Key differences from Window:**
- `Dialog` does **not** have window state management (maximize/minimize/fullscreen)
- `Dialog` does **not** have custom chrome or snap layout support
- `Dialog` has a typed result (`resultProperty()`, `setResult(T)`, `showAndWait()`)
- `Dialog` has an optional owner `Window` (for centering, z-ordering)
- `Dialog` creates its own native window at construction time (requires `Application.launch()` to have been called)

### 23.1 FileDialogBuilder

```java
// xss.it.jux.ui.dialog.FileDialogBuilder
public final class FileDialogBuilder {
    public FileDialogBuilder owner(Window owner) { ... }  // modal child of window
    public FileDialogBuilder title(String t) { ... }
    public FileDialogBuilder defaultPath(Path p) { ... }
    public FileDialogBuilder addFilter(String name, String... exts) { ... }
    public Optional<Path> openFile() { ... }
    public Optional<Path> saveFile() { ... }
}

// Example
Optional<Path> file = new FileDialogBuilder()
    .owner(window)
    .title("Open Image")
    .addFilter("Images", "png", "jpg", "gif")
    .addFilter("All Files", "*")
    .openFile();
```

### 23.2 MessageDialog

```java
// xss.it.jux.ui.dialog.MessageDialog — with optional owner window
public final class MessageDialog {
    // No-owner convenience methods
    public static void info(String title, String body) { ... }
    public static void warning(String title, String body) { ... }
    public static void error(String title, String body) { ... }
    public static boolean confirm(String title, String body) { ... }

    // Owner-aware methods (modal child of window)
    public static void info(Window owner, String title, String body) { ... }
    public static void warning(Window owner, String title, String body) { ... }
    public static void error(Window owner, String title, String body) { ... }
    public static boolean confirm(Window owner, String title, String body) { ... }
}
```

---

## 24. Asset Serving

```java
// xss.it.jux.ui.AssetSource — sealed
public sealed interface AssetSource permits
    AssetSource.Classpath, AssetSource.Directory, AssetSource.DevServer {

    record Classpath(String prefix) implements AssetSource {
        public static Classpath atWebRoot() { return new Classpath("/web"); }
    }
    record Directory(Path root) implements AssetSource {}
    record DevServer(URI url) implements AssetSource {}
}
```

---

## 25. Plugin System

```java
// xss.it.jux.ui.plugin.Plugin
public interface Plugin {
    String name();
    void onLoad(Application app);
    default IpcResponse onCommand(InvokeMessage msg) { return IpcResponse.error("not handled"); }
    default void onUnload() {}
}
```

---

## 26. Error Handling Contract

### 26.1 Exception Hierarchy

All Jux exceptions live in `xss.it.jux.core.exception` (shared across all modules).

```
JuxException  (checked — recoverable errors)
├── JuxNativeException        — Rust/C returned non-zero JuxResult.code
│   └── includes: int errorCode(), String nativeMessage()
├── JuxIpcException           — IPC dispatch failure
│   └── includes: String command(), String payload()
├── JuxAssetException         — asset resolution failure (missing file, bad path)
│   └── includes: String assetPath()
├── JuxLifecycleException     — lifecycle violation (e.g. action after shutdown)
│   └── includes: String expectedState(), String actualState()
├── JuxNetworkException       — network interception error
│   └── includes: URI requestUri(), int statusCode()
└── JuxComponentException     — component mounting/unmounting failure
    └── includes: String componentClass(), String selector()

JuxRuntimeException  (unchecked — programming errors)
├── JuxThreadException        — wrong-thread access
│   └── includes: String expectedThread(), String actualThread()
├── JuxHandleException        — null or closed Pointer used (internal only)
│   └── includes: String handleType()
├── JuxDomException           — DOM operation failure
│   └── includes: String selector(), String jsExpression()
├── JuxScriptException        — JavaScript execution error
│   └── includes: String script(), String jsError()
└── JuxStateException         — invalid state (e.g. setValue while bound)
    └── includes: String propertyName(), String reason()
```

### 26.2 Exception Design Rules

- Every exception carries **contextual fields** (not just a message string) — enables programmatic error handling
- All exceptions have a human-readable `getMessage()` that includes the contextual fields
- Checked exceptions for **recoverable I/O and native errors** — caller can retry or show a dialog
- Unchecked exceptions for **programming errors** — wrong thread, null handle, bad state
- Every exception has a **builder or factory method** for clean construction:
  ```java
  throw JuxDomException.forSelector("#missing", "Element not found in DOM");
  throw JuxScriptException.forScript("bad()", "SyntaxError: Unexpected token");
  throw JuxIpcException.forCommand("greet", "Handler threw NullPointerException");
  ```

### 26.3 Null Safety

- All public API parameters reject `null` with `NullPointerException` + descriptive message
- All optional returns use `Optional<T>` — never `null`
- `Pointer.ptrOrThrow()` is the internal gate (in `com.xss.it.jux.ui.mem`)

---

## 27. Build System — Gradle 9 Groovy DSL

### 27.1 Root `build.gradle`

```groovy
plugins {
    id 'java'
}

group 'xss.it'

allprojects {
    java {
        toolchain {
            languageVersion = JavaLanguageVersion.of(25)
        }
    }
}

subprojects {
    repositories {
        mavenCentral()
    }
}
```

### 27.2 `settings.gradle`

```groovy
rootProject.name = "jux-toolkit"

include(
    'jux-base',
    'jux-core',
    'jux-dom',
    'jux-ui',
    'demo'
)
```

### 27.3 Build Commands

```bash
# Build all Java modules
./gradlew build

# Run tests
./gradlew test

# Build Rust C ABI library
cd c-abi && cargo build --release

# Regenerate Panama stubs (after any jux.h change)
./gradlew :jux-ui:jextract
```

---

## 28. Module System (module-info.java)

```java
// jux-base
module xss.it.jux.base {
    requires java.logging;

    exports xss.it.jux.base.property;
    exports xss.it.jux.base.collections;
    exports xss.it.jux.base.binding;
    exports xss.it.jux.base.json;
    // com.xss.it.jux.base.* — NOT exported (private)
}

// jux-core
module xss.it.jux.core {
    requires transitive xss.it.jux.base;

    exports xss.it.jux.core;
    exports xss.it.jux.core.annotation;
    exports xss.it.jux.core.exception;

    // Qualified exports — private packages shared with jux-ui only
    exports com.xss.it.jux.core.mem to xss.it.jux.ui;
    exports com.xss.it.jux.core to xss.it.jux.ui;
}

// jux-dom
module xss.it.jux.dom {
    requires transitive xss.it.jux.base;
    requires transitive xss.it.jux.core;

    exports xss.it.jux.dom;
    exports xss.it.jux.dom.event;
    exports xss.it.jux.dom.component;

    // Qualified export — DOM implementation shared with jux-ui
    exports com.xss.it.jux.dom to xss.it.jux.ui;
}

// jux-net
module xss.it.jux.net {
    requires transitive java.logging;
    requires transitive xss.it.jux.core;

    exports xss.it.jux.net;

    // Qualified export — network implementation shared with jux-ui
    exports com.xss.it.jux.net to xss.it.jux.ui;
}

// jux-robot
module xss.it.jux.robot {
    requires transitive xss.it.jux.core;

    exports xss.it.jux.robot;

    // com.xss.it.jux.robot — NOT exported (RobotNative FFI bindings — sealed)
}

// jux-ui
module xss.it.jux.ui {
    requires java.logging;
    requires java.desktop;
    requires transitive xss.it.jux.base;
    requires transitive xss.it.jux.core;
    requires transitive xss.it.jux.dom;
    requires transitive xss.it.jux.net;

    exports xss.it.jux.ui;
    exports xss.it.jux.ui.gui;
    exports xss.it.jux.ui.ipc;
    exports xss.it.jux.ui.gui.events;
    exports xss.it.jux.ui.gui.misc;
    exports xss.it.jux.ui.dialog;
    exports xss.it.jux.ui.menu;
    exports xss.it.jux.ui.tray;
    exports xss.it.jux.ui.plugin;

    // com.xss.it.jux.ui.* — NOT exported (handles, FFI, arena — all sealed)
}
```

Required JVM flags:

```
--enable-native-access=xss.it.jux.ui
--enable-preview
```

---

## 29. Versioning & ABI Stability

### 29.1 C ABI Version Check

```c
uint32_t jux_abi_version(); /* e.g. 0x00010000 = v1.0.0 */
```

`NativeLibraryLoader` checks this at startup. Major version mismatch throws `JuxNativeException`.

### 29.2 Semver Policy

| Bump | ABI impact |
|---|---|
| Patch | Fully backward compatible |
| Minor | Additive only — new functions, no removals |
| Major | ABI may break |

---

## 30. Known Risks & Mitigations

| Risk | Severity | Mitigation |
|---|---|---|
| macOS main thread requirement | Critical | Native C launcher — mandatory |
| `tao::EventLoop::run()` never returns | Critical | Native launcher — Java on spawned thread |
| Native handle leaked if Java side dies | High | PointerRegistry PhantomReference GC safety net |
| Double-free under concurrent close | High | `AtomicLong.getAndSet(0)` — exactly-once |
| Upcall stub GC'd while registered | High | `Arena.global()` + `UpcallRegistry` static store |
| Confined arena segment used after close | High | Arenas only in try-with-resources |
| DOM read timeout on main thread | Medium | Reads only on virtual threads |
| C ABI struct layout mismatch | Medium | `jextract` is sole source of layouts |
| Windows WebView2 not installed | Medium | Embed WebView2 bootstrapper |

---

*This document is the source of truth for Jux Toolkit's architecture. Update it in every PR that changes the FFI contract, package structure, threading model, memory management strategy, or module scope.*
