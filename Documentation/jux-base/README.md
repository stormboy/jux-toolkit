# jux-base -- Foundation Module

[< Back to Documentation Index](../README.md)

---

## Overview

`jux-base` is the foundation module of **Jux Toolkit** -- a Java desktop application framework powered by native webviews via Panama FFI, built on top of the incredible [Tauri](https://tauri.app/) ecosystem (wry + tao). Tauri's amazing developers have made it possible for Jux to deliver browser-grade rendering through native OS webviews on every desktop platform.

`jux-base` itself is **pure Java with zero native dependencies**. It provides the reactive data layer that underpins all other Jux modules: JavaFX-style observable properties, observable collections, computed bindings, and a lightweight JSON library.

If you have used JavaFX before, the property and collections API will feel instantly familiar. You get `ChangeListener` lambdas with `(obs, oldVal, newVal)`, unidirectional and bidirectional binding, `ObservableList` with fine-grained change tracking, and a `Bindings` utility class for computed values.

## Module Coordinates

| Attribute | Value |
|-----------|-------|
| Module name | `xss.it.jux.base` |
| Group | `xss.it` |
| Dependencies | None (foundation module) |
| Java version | 25+ |

## Package Layout

| Package | Visibility | Description |
|---------|-----------|-------------|
| `xss.it.jux.base.property` | **Public** | Observable properties, listeners, typed property implementations |
| `xss.it.jux.base.collections` | **Public** | `ObservableList`, `ObservableMap`, `ObservableSet`, change listeners, `JuxCollections` factory |
| `xss.it.jux.base.binding` | **Public** | `Binding<T>` interface, typed binding classes, `Bindings` utility |
| `xss.it.jux.base.json` | **Public** | Lightweight JSON parser/writer (`Json`, `JsonValue`, `JsonObject`, `JsonArray`) |
| `com.xss.it.jux.base.property` | Private | Internal helpers (`ExpressionHelper`, `BidirectionalBinding`) |
| `com.xss.it.jux.base.collections` | Private | Concrete implementations (`ObservableArrayList`, `ObservableHashMap`, `ObservableHashSet`) |

## Quick Start

```java
import xss.it.jux.base.property.*;
import xss.it.jux.base.collections.*;
import xss.it.jux.base.binding.*;

// Observable property with change listener
SimpleStringProperty name = new SimpleStringProperty("World");
name.addListener((obs, oldVal, newVal) ->
    System.out.println("Changed: " + oldVal + " -> " + newVal));
name.setValue("Jux");  // prints: Changed: World -> Jux

// Observable list with fine-grained change tracking
ObservableList<String> items = JuxCollections.observableArrayList();
items.addListener((ListChangeListener<String>) change -> {
    while (change.next()) {
        if (change.wasAdded()) {
            System.out.println("Added: " + change.getAddedSubList());
        }
    }
});
items.addAll(List.of("Alpha", "Beta"));  // prints: Added: [Alpha, Beta]

// Computed binding
StringBinding greeting = Bindings.createStringBinding(
    () -> "Hello, " + name.getValue() + "!",
    name
);
System.out.println(greeting.getValue());  // "Hello, Jux!"
```

## Detailed Documentation

- **[Properties](properties.md)** -- Observable values, change listeners, typed properties, binding, read-only wrappers
- **[Collections](collections.md)** -- Observable lists, maps, and sets with detailed change tracking
- **[Bindings](bindings.md)** -- Computed values, boolean logic, conversions, collection utilities
- **[JSON](json.md)** -- Lightweight JSON parsing, building, and serialization

## Key Design Principles

1. **Pure Java** -- No native code, no external dependencies. This module can be used standalone.
2. **JavaFX compatibility** -- Familiar API patterns: `Property<T>`, `ChangeListener<T>`, `ObservableList<E>`, `Bindings`.
3. **Null safety** -- All public API parameters reject `null` with `NullPointerException`. Optional returns use `Optional<T>`.
4. **Change detection** -- Listeners are only notified when values actually change (via `Objects.equals` or primitive comparison).
5. **Lazy evaluation** -- Bindings compute their values lazily, only when read after invalidation.
