# Observable Collections

[< Back to jux-base](README.md) | [Documentation Index](../README.md)

---

Observable collections extend the standard Java collection interfaces (`List`, `Map`, `Set`) with change notification support. When elements are added, removed, or replaced, registered listeners receive detailed change descriptions.

These collections form the reactive backbone of Jux Toolkit. For instance, a `Window`'s icon list is an `ObservableList<Image>` -- when you add icons to the list, the native window icon updates automatically because the framework's internal listener reacts to the change event. This seamless reactivity is made possible by Jux's integration with [Tauri](https://tauri.app/)'s native windowing layer (wry + tao), whose developers have built an outstanding cross-platform foundation.

All collection types live in the `xss.it.jux.base.collections` package.

---

## ObservableList\<E\>

An `ObservableList<E>` extends `java.util.List<E>` and `Observable`. It supports all standard `List` operations, plus:

- **`ListChangeListener`** registration for detailed change tracking
- **`InvalidationListener`** registration for lightweight notifications
- **`setAll(E... elements)`** -- replaces all content, fires a single change notification
- **`setAll(Collection<? extends E> col)`** -- same, from a collection

### Creating Observable Lists

Use the `JuxCollections` factory class:

```java
// Empty observable list
ObservableList<String> names = JuxCollections.observableArrayList();

// Pre-populated with elements
ObservableList<String> colors = JuxCollections.observableArrayList("red", "green", "blue");

// Wrapping an existing list (contents are copied)
List<Integer> backing = List.of(1, 2, 3);
ObservableList<Integer> observable = JuxCollections.observableList(backing);

// Unmodifiable view (mutations throw UnsupportedOperationException)
ObservableList<String> readOnly = JuxCollections.unmodifiableObservableList(colors);
```

### ListChangeListener\<E\>

A `@FunctionalInterface` that receives a `Change<? extends E>` object describing what happened to the list.

```java
@FunctionalInterface
public interface ListChangeListener<E> {
    void onChanged(Change<? extends E> change);
}
```

### ListChangeListener.Change\<E\>

The `Change` object describes one or more contiguous modifications. You must call `next()` to iterate through sub-changes:

| Method | Description |
|--------|-------------|
| `boolean next()` | Advances to the next sub-change. Returns `false` when done. **Must be called before accessing other methods.** |
| `void reset()` | Resets cursor to before the first sub-change. |
| `int getFrom()` | Start index (inclusive) of the affected range. |
| `int getTo()` | End index (exclusive) of the affected range. |
| `List<E> getAddedSubList()` | Elements added in this sub-change (empty if none). |
| `List<E> getRemoved()` | Elements removed in this sub-change (empty if none). |
| `boolean wasAdded()` | True if elements were added. |
| `boolean wasRemoved()` | True if elements were removed. |
| `boolean wasReplaced()` | True if both added and removed (a replacement). |
| `boolean wasPermutated()` | True if elements were reordered. |
| `boolean wasUpdated()` | True if elements were updated in-place. |
| `int getAddedSize()` | Number of added elements. |
| `int getRemovedSize()` | Number of removed elements. |
| `ObservableList<E> getList()` | The source list after the change. |

### Listening for List Changes

```java
ObservableList<String> items = JuxCollections.observableArrayList();

items.addListener((ListChangeListener<String>) change -> {
    while (change.next()) {
        if (change.wasAdded()) {
            System.out.println("Added: " + change.getAddedSubList()
                + " at index " + change.getFrom());
        }
        if (change.wasRemoved()) {
            System.out.println("Removed: " + change.getRemoved()
                + " from index " + change.getFrom());
        }
        if (change.wasReplaced()) {
            System.out.println("Replaced: " + change.getRemoved()
                + " with " + change.getAddedSubList());
        }
    }
});

// Add a single element
items.add("Alpha");
// prints: Added: [Alpha] at index 0

// Add multiple elements
items.addAll(List.of("Beta", "Gamma"));
// prints: Added: [Beta, Gamma] at index 1

// Remove an element
items.remove("Beta");
// prints: Removed: [Beta] from index 1

// Replace an element by index
items.set(0, "Delta");
// prints: Replaced: [Alpha] with [Delta]

// Clear the list
items.clear();
// prints: Removed: [Delta, Gamma] from index 0
```

### Using setAll

`setAll` replaces all content in a single operation, firing one change notification instead of separate clear + addAll events:

```java
ObservableList<String> items = JuxCollections.observableArrayList("a", "b", "c");

items.addListener((ListChangeListener<String>) change -> {
    while (change.next()) {
        System.out.println("Removed: " + change.getRemoved());
        System.out.println("Added: " + change.getAddedSubList());
    }
});

// Replace all content at once
items.setAll("x", "y", "z");
// The listener fires once for the complete replacement

// setAll from a collection
items.setAll(List.of("1", "2"));
```

### Using InvalidationListener

For cases where you only need to know that the list changed (without details):

```java
ObservableList<String> items = JuxCollections.observableArrayList();

items.addListener((InvalidationListener) obs -> {
    System.out.println("List was modified, new size: " + ((ObservableList<?>) obs).size());
});

items.add("hello");  // prints: List was modified, new size: 1
items.add("world");  // prints: List was modified, new size: 2
```

### Unmodifiable Observable Lists

An unmodifiable view forwards listener notifications from the source but blocks mutations:

```java
ObservableList<String> source = JuxCollections.observableArrayList("a", "b");
ObservableList<String> readOnly = JuxCollections.unmodifiableObservableList(source);

// Listeners on the read-only view fire when the source changes
readOnly.addListener((ListChangeListener<String>) change -> {
    while (change.next()) {
        System.out.println("Source changed: " + change.getAddedSubList());
    }
});

source.add("c");  // prints: Source changed: [c]

try {
    readOnly.add("d");  // throws UnsupportedOperationException
} catch (UnsupportedOperationException e) {
    System.out.println("Cannot modify read-only list");
}
```

---

## ObservableMap\<K, V\>

An `ObservableMap<K, V>` extends `java.util.Map<K, V>` and `Observable`. It fires per-key change notifications.

### Creating Observable Maps

```java
// Empty observable map
ObservableMap<String, Integer> scores = JuxCollections.observableHashMap();

// Wrapping an existing map (contents are copied)
Map<String, String> config = Map.of("host", "localhost", "port", "8080");
ObservableMap<String, String> observable = JuxCollections.observableMap(config);
```

### MapChangeListener\<K, V\>

A `@FunctionalInterface` that receives a `Change<? extends K, ? extends V>` describing a single key-level modification.

```java
@FunctionalInterface
public interface MapChangeListener<K, V> {
    void onChanged(Change<? extends K, ? extends V> change);
}
```

### MapChangeListener.Change\<K, V\>

Each change describes a single key-level operation. Unlike `ListChangeListener.Change`, there is no `next()` cursor -- each notification is a single change.

| Method | Description |
|--------|-------------|
| `ObservableMap<K, V> getMap()` | The source map. |
| `boolean wasAdded()` | True if a new value was associated with the key. |
| `boolean wasRemoved()` | True if an old value was disassociated from the key. |
| `K getKey()` | The key that was affected. |
| `V getValueAdded()` | The new value, or `null` for pure removals. |
| `V getValueRemoved()` | The old value, or `null` for pure additions. |

**A replacement (putting a new value for an existing key) has both `wasAdded()` and `wasRemoved()` true.**

### Listening for Map Changes

```java
ObservableMap<String, Integer> scores = JuxCollections.observableHashMap();

scores.addListener((MapChangeListener<String, Integer>) change -> {
    if (change.wasAdded() && change.wasRemoved()) {
        // Replacement
        System.out.println("Updated " + change.getKey() + ": "
            + change.getValueRemoved() + " -> " + change.getValueAdded());
    } else if (change.wasAdded()) {
        // New entry
        System.out.println("Added " + change.getKey() + " = " + change.getValueAdded());
    } else if (change.wasRemoved()) {
        // Removal
        System.out.println("Removed " + change.getKey()
            + " (was " + change.getValueRemoved() + ")");
    }
});

scores.put("Alice", 95);     // prints: Added Alice = 95
scores.put("Bob", 87);       // prints: Added Bob = 87
scores.put("Alice", 100);    // prints: Updated Alice: 95 -> 100
scores.remove("Bob");        // prints: Removed Bob (was 87)
```

### Map with InvalidationListener

```java
ObservableMap<String, String> config = JuxCollections.observableHashMap();

config.addListener((InvalidationListener) obs -> {
    System.out.println("Config changed, size: " + ((Map<?, ?>) obs).size());
});

config.put("key", "value");  // prints: Config changed, size: 1
```

---

## ObservableSet\<E\>

An `ObservableSet<E>` extends `java.util.Set<E>` and `Observable`. It fires per-element change notifications.

### Creating Observable Sets

```java
// Empty observable set
ObservableSet<String> tags = JuxCollections.observableHashSet();

// Wrapping an existing set (contents are copied)
Set<Integer> ids = Set.of(1, 2, 3);
ObservableSet<Integer> observable = JuxCollections.observableSet(ids);
```

### SetChangeListener\<E\>

A `@FunctionalInterface` that receives a `Change<? extends E>` describing a single element-level modification.

```java
@FunctionalInterface
public interface SetChangeListener<E> {
    void onChanged(Change<? extends E> change);
}
```

### SetChangeListener.Change\<E\>

| Method | Description |
|--------|-------------|
| `ObservableSet<E> getSet()` | The source set. |
| `boolean wasAdded()` | True if an element was added. |
| `boolean wasRemoved()` | True if an element was removed. |
| `E getElementAdded()` | The element added, or `null` for removals. |
| `E getElementRemoved()` | The element removed, or `null` for additions. |

**Unlike maps, a set change is either an addition or a removal, never both simultaneously.**

### Listening for Set Changes

```java
ObservableSet<String> tags = JuxCollections.observableHashSet();

tags.addListener((SetChangeListener<String>) change -> {
    if (change.wasAdded()) {
        System.out.println("Tag added: " + change.getElementAdded());
    }
    if (change.wasRemoved()) {
        System.out.println("Tag removed: " + change.getElementRemoved());
    }
});

tags.add("urgent");       // prints: Tag added: urgent
tags.add("important");    // prints: Tag added: important
tags.add("urgent");       // no output -- already in set, no change
tags.remove("urgent");    // prints: Tag removed: urgent
```

---

## JuxCollections -- Factory Reference

All factory methods are static on `JuxCollections`:

| Method | Returns | Description |
|--------|---------|-------------|
| `observableArrayList()` | `ObservableList<E>` | Empty list backed by `ArrayList` |
| `observableArrayList(E... elements)` | `ObservableList<E>` | Pre-populated list |
| `observableList(List<E> list)` | `ObservableList<E>` | Copies contents from existing list |
| `unmodifiableObservableList(ObservableList<E> list)` | `ObservableList<E>` | Read-only view of a source list |
| `observableHashMap()` | `ObservableMap<K, V>` | Empty map backed by `HashMap` |
| `observableMap(Map<K, V> map)` | `ObservableMap<K, V>` | Copies entries from existing map |
| `observableHashSet()` | `ObservableSet<E>` | Empty set backed by `HashSet` |
| `observableSet(Set<E> set)` | `ObservableSet<E>` | Copies elements from existing set |

---

## Removing Listeners

All three collection types support removing listeners by reference:

```java
ObservableList<String> list = JuxCollections.observableArrayList();

ListChangeListener<String> listener = change -> {
    while (change.next()) {
        System.out.println("Changed!");
    }
};

list.addListener(listener);
list.add("hello");     // prints: Changed!

list.removeListener(listener);
list.add("world");     // no output
```

The same pattern applies to `MapChangeListener` and `SetChangeListener`.

---

## Complete Example

```java
import xss.it.jux.base.collections.*;
import xss.it.jux.base.property.*;

public class CollectionsDemo {
    public static void main(String[] args) {
        // -- Observable List --
        ObservableList<String> tasks = JuxCollections.observableArrayList();

        tasks.addListener((ListChangeListener<String>) change -> {
            while (change.next()) {
                if (change.wasAdded()) {
                    for (String task : change.getAddedSubList()) {
                        System.out.println("[LIST] New task: " + task);
                    }
                }
                if (change.wasRemoved()) {
                    for (String task : change.getRemoved()) {
                        System.out.println("[LIST] Completed: " + task);
                    }
                }
            }
        });

        tasks.add("Write documentation");
        tasks.add("Review PR");
        tasks.remove("Write documentation");

        // -- Observable Map --
        ObservableMap<String, Integer> scores = JuxCollections.observableHashMap();

        scores.addListener((MapChangeListener<String, Integer>) change -> {
            System.out.println("[MAP] " + change.getKey() + " -> "
                + (change.wasAdded() ? change.getValueAdded() : "removed"));
        });

        scores.put("Alice", 100);
        scores.put("Bob", 85);

        // -- Observable Set --
        ObservableSet<String> activeUsers = JuxCollections.observableHashSet();

        activeUsers.addListener((SetChangeListener<String>) change -> {
            if (change.wasAdded()) {
                System.out.println("[SET] User online: " + change.getElementAdded());
            }
            if (change.wasRemoved()) {
                System.out.println("[SET] User offline: " + change.getElementRemoved());
            }
        });

        activeUsers.add("alice");
        activeUsers.add("bob");
        activeUsers.remove("alice");
    }
}
```
