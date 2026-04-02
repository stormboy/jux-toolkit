# Properties -- Observable Values & Listeners

[< Back to jux-base](README.md) | [Documentation Index](../README.md)

---

The property system in `jux-base` provides JavaFX-style observable values for reactive programming. Properties notify registered listeners whenever their value changes, and support both unidirectional and bidirectional binding between properties.

This reactive foundation powers Jux Toolkit's UI layer -- when you set a window title via `titleProperty().setValue("My App")`, the native window title updates automatically because the property fires a change event that the framework handles internally. Under the hood, Jux leverages the outstanding work of the [Tauri](https://tauri.app/) developers (wry + tao) to bridge these property changes to the native OS webview.

All property types live in the `xss.it.jux.base.property` package.

---

## Core Interface Hierarchy

```
Observable
  |
  +-- ObservableValue<T>
        |
        +-- ReadOnlyProperty<T>       (adds getBean(), getName())
              |
              +-- Property<T>         (adds bind, unbind, bindBidirectional, WritableValue)
```

### Observable

The root interface for all observable objects. Supports `InvalidationListener` registration.

```java
public interface Observable {
    void addListener(InvalidationListener listener);
    void removeListener(InvalidationListener listener);
}
```

### ObservableValue\<T\>

Extends `Observable` with the ability to read the current value and register `ChangeListener`s that receive old and new values.

```java
public interface ObservableValue<T> extends Observable {
    T getValue();
    void addListener(ChangeListener<? super T> listener);
    void removeListener(ChangeListener<? super T> listener);
}
```

### WritableValue\<T\>

The write side -- allows setting a value.

```java
public interface WritableValue<T> {
    T getValue();
    void setValue(T value);
}
```

### ReadOnlyProperty\<T\>

Adds bean/name metadata to `ObservableValue`. Used for properties that consumers can observe but not write to.

```java
public interface ReadOnlyProperty<T> extends ObservableValue<T> {
    Object getBean();   // the owner object, or null
    String getName();   // the property name, or ""
}
```

### Property\<T\>

The full read-write observable property. Combines `ReadOnlyProperty<T>` and `WritableValue<T>`, and adds binding support.

```java
public interface Property<T> extends ReadOnlyProperty<T>, WritableValue<T> {
    void bind(ObservableValue<? extends T> observable);
    void unbind();
    boolean isBound();
    void bindBidirectional(Property<T> other);
    void unbindBidirectional(Property<T> other);
}
```

---

## Listeners

### ChangeListener\<T\>

A `@FunctionalInterface` notified with the observable, old value, and new value whenever a change occurs.

```java
@FunctionalInterface
public interface ChangeListener<T> {
    void changed(ObservableValue<? extends T> observable, T oldValue, T newValue);
}
```

**Usage:**

```java
SimpleStringProperty name = new SimpleStringProperty("Alice");

name.addListener((obs, oldVal, newVal) -> {
    System.out.println("Name changed from " + oldVal + " to " + newVal);
});

name.setValue("Bob");    // prints: Name changed from Alice to Bob
name.setValue("Bob");    // no output -- value did not change
name.setValue("Carol");  // prints: Name changed from Bob to Carol
```

### InvalidationListener

A lightweight `@FunctionalInterface` notified when an observable becomes invalid. Does not provide old/new values -- useful for lazy evaluation patterns where you only need to know that something changed.

```java
@FunctionalInterface
public interface InvalidationListener {
    void invalidated(Observable observable);
}
```

**Usage:**

```java
SimpleIntegerProperty count = new SimpleIntegerProperty(0);

count.addListener((InvalidationListener) obs -> {
    System.out.println("Count was invalidated");
});

count.set(42);  // prints: Count was invalidated
```

---

## Typed Property Implementations

Each primitive/common type has a three-tier class hierarchy:

1. **Abstract base** -- e.g., `StringProperty`, `IntegerProperty` (implements `Property<T>`)
2. **Concrete implementation** -- e.g., `SimpleStringProperty`, `SimpleIntegerProperty`
3. **Read-only wrapper** -- e.g., `ReadOnlyStringWrapper` (extends the Simple variant, adds `getReadOnlyProperty()`)

### SimpleStringProperty

Wraps a `String` value. Change detection uses `Objects.equals()`.

**Constructors:**

```java
// No-arg: null initial value, no bean, no name
SimpleStringProperty()

// With initial value
SimpleStringProperty(String initialValue)

// Full: bean, name, initial value
SimpleStringProperty(Object bean, String name, String initialValue)
```

**Example:**

```java
SimpleStringProperty title = new SimpleStringProperty("Untitled");

// Read
String current = title.getValue();  // "Untitled"

// Write
title.setValue("My Document");

// With bean and name metadata
SimpleStringProperty prop = new SimpleStringProperty(this, "title", "Hello");
System.out.println(prop.getBean());  // the owning object
System.out.println(prop.getName());  // "title"
```

### SimpleIntegerProperty

Wraps a primitive `int` value. Implements `Property<Number>` for interoperability with other numeric types. Provides `get()`/`set(int)` primitive accessors in addition to `getValue()`/`setValue(Number)`.

**Constructors:**

```java
SimpleIntegerProperty()                                    // initial value: 0
SimpleIntegerProperty(int initialValue)
SimpleIntegerProperty(Object bean, String name, int initialValue)
```

**Example:**

```java
SimpleIntegerProperty count = new SimpleIntegerProperty(0);

// Primitive accessors (avoid boxing)
count.set(42);
int value = count.get();  // 42

// Boxed accessors (from Property<Number>)
count.setValue(100);
Number boxed = count.getValue();  // 100

// Change listener receives Number (boxed)
count.addListener((obs, oldVal, newVal) -> {
    System.out.println("Count: " + oldVal.intValue() + " -> " + newVal.intValue());
});
```

### SimpleDoubleProperty

Wraps a primitive `double` value. Implements `Property<Number>`. Change detection uses `Double.compare()`. Provides `get()`/`set(double)` primitive accessors.

**Constructors:**

```java
SimpleDoubleProperty()                                       // initial value: 0.0
SimpleDoubleProperty(double initialValue)
SimpleDoubleProperty(Object bean, String name, double initialValue)
```

**Example:**

```java
SimpleDoubleProperty price = new SimpleDoubleProperty(9.99);

price.addListener((obs, oldVal, newVal) ->
    System.out.println("Price: $" + newVal.doubleValue()));

price.set(19.99);  // prints: Price: $19.99
```

### SimpleBooleanProperty

Wraps a primitive `boolean` value. Implements `Property<Boolean>`. A `null` value passed to `setValue(Boolean)` is treated as `false`.

**Constructors:**

```java
SimpleBooleanProperty()                                       // initial value: false
SimpleBooleanProperty(boolean initialValue)
SimpleBooleanProperty(Object bean, String name, boolean initialValue)
```

**Example:**

```java
SimpleBooleanProperty visible = new SimpleBooleanProperty(true);

visible.addListener((obs, oldVal, newVal) ->
    System.out.println("Visible: " + newVal));

visible.setValue(false);  // prints: Visible: false
```

### SimpleLongProperty

Wraps a primitive `long` value. Implements `Property<Number>`. Provides `get()`/`set(long)` primitive accessors.

**Constructors:**

```java
SimpleLongProperty()                                        // initial value: 0L
SimpleLongProperty(long initialValue)
SimpleLongProperty(Object bean, String name, long initialValue)
```

### SimpleFloatProperty

Wraps a primitive `float` value. Implements `Property<Number>`. Provides `get()`/`set(float)` primitive accessors.

**Constructors:**

```java
SimpleFloatProperty()                                       // initial value: 0.0f
SimpleFloatProperty(float initialValue)
SimpleFloatProperty(Object bean, String name, float initialValue)
```

### SimpleObjectProperty\<T\>

A generic property wrapping any reference type `T`. Implements `Property<T>`. Change detection uses `Objects.equals()`.

**Constructors:**

```java
SimpleObjectProperty()                                       // initial value: null
SimpleObjectProperty(T initialValue)
SimpleObjectProperty(Object bean, String name, T initialValue)
```

**Example:**

```java
SimpleObjectProperty<Color> bgColor = new SimpleObjectProperty<>(Color.WHITE);

bgColor.addListener((obs, oldVal, newVal) ->
    System.out.println("Background changed to: " + newVal));

bgColor.setValue(Color.BLUE);  // prints: Background changed to: java.awt.Color[r=0,g=0,b=255]
```

---

## Unidirectional Binding

A property can be bound to another observable so that it mirrors the source value automatically. While bound, calling `setValue()` throws `IllegalStateException`.

```java
SimpleStringProperty source = new SimpleStringProperty("Hello");
SimpleStringProperty target = new SimpleStringProperty();

// Bind target to source
target.bind(source);

System.out.println(target.getValue());  // "Hello"

source.setValue("World");
System.out.println(target.getValue());  // "World"

// Cannot set while bound
try {
    target.setValue("manual");
} catch (IllegalStateException e) {
    System.out.println(e.getMessage());
    // "Cannot set the value of a bound property. Unbind it first by calling unbind()."
}

// Unbind to allow manual setting again
target.unbind();
target.setValue("Free");  // works fine
System.out.println(target.getValue());  // "Free"

// Check if bound
System.out.println(target.isBound());  // false
```

**Replacing a binding:** If a property is already bound and you call `bind()` with a different source, the previous binding is automatically replaced.

```java
SimpleStringProperty a = new SimpleStringProperty("A");
SimpleStringProperty b = new SimpleStringProperty("B");
SimpleStringProperty prop = new SimpleStringProperty();

prop.bind(a);
System.out.println(prop.getValue());  // "A"

prop.bind(b);  // replaces previous binding
System.out.println(prop.getValue());  // "B"
```

---

## Bidirectional Binding

Two properties can be bound so that changes to either one are reflected in both.

```java
SimpleStringProperty first = new SimpleStringProperty("Hello");
SimpleStringProperty second = new SimpleStringProperty("World");

// Bind bidirectionally -- second's value is copied to first
first.bindBidirectional(second);
System.out.println(first.getValue());   // "World"
System.out.println(second.getValue());  // "World"

// Changing either updates both
first.setValue("Jux");
System.out.println(second.getValue());  // "Jux"

second.setValue("Toolkit");
System.out.println(first.getValue());   // "Toolkit"

// Remove the bidirectional binding
first.unbindBidirectional(second);
first.setValue("Independent");
System.out.println(second.getValue());  // "Toolkit" (unchanged)
```

---

## Read-Only Properties & Wrappers

The ReadOnly pattern lets a class expose a property that consumers can observe but not write to. The owner holds a `ReadOnlyStringWrapper` (which extends `SimpleStringProperty`) and exposes only the `ReadOnlyStringProperty` view.

### ReadOnlyStringProperty

An abstract base for read-only string properties. Implements `ReadOnlyProperty<String>` -- no `setValue()`, `bind()`, or `bindBidirectional()` methods.

### ReadOnlyStringWrapper

Extends `SimpleStringProperty` and adds `getReadOnlyProperty()` which returns a `ReadOnlyStringProperty` view.

**Constructors:**

```java
ReadOnlyStringWrapper()
ReadOnlyStringWrapper(String initialValue)
ReadOnlyStringWrapper(Object bean, String name, String initialValue)
```

**Usage pattern:**

```java
public class Window {
    // Internal: full read-write access
    private final ReadOnlyStringWrapper title =
        new ReadOnlyStringWrapper(this, "title", "Untitled");

    // Public: read-only view for consumers
    public ReadOnlyStringProperty titleProperty() {
        return title.getReadOnlyProperty();
    }

    public String getTitle() {
        return title.getValue();
    }

    // Only internal code can set the title
    void setTitle(String value) {
        title.setValue(value);
    }
}
```

**Consumer side:**

```java
Window window = new Window();

// Consumers can observe but not write
window.titleProperty().addListener((obs, oldTitle, newTitle) -> {
    System.out.println("Title changed to: " + newTitle);
});

// This works -- reading
String title = window.titleProperty().getValue();

// This would not compile -- no setValue() on ReadOnlyStringProperty
// window.titleProperty().setValue("hack");
```

The same ReadOnly wrapper pattern exists for all types:

| Wrapper | Read-Only View |
|---------|---------------|
| `ReadOnlyStringWrapper` | `ReadOnlyStringProperty` |
| `ReadOnlyIntegerWrapper` | `ReadOnlyIntegerProperty` |
| `ReadOnlyDoubleWrapper` | `ReadOnlyDoubleProperty` |
| `ReadOnlyFloatWrapper` | `ReadOnlyFloatProperty` |
| `ReadOnlyLongWrapper` | `ReadOnlyLongProperty` |
| `ReadOnlyBooleanWrapper` | `ReadOnlyBooleanProperty` |
| `ReadOnlyObjectWrapper<T>` | `ReadOnlyObjectProperty<T>` |

---

## Multiple Listeners

A property can have any number of listeners. They are all notified when the value changes.

```java
SimpleStringProperty name = new SimpleStringProperty("Alice");

// First listener
name.addListener((obs, old, newVal) ->
    System.out.println("Listener 1: " + newVal));

// Second listener
name.addListener((obs, old, newVal) ->
    System.out.println("Listener 2: " + newVal));

name.setValue("Bob");
// prints:
//   Listener 1: Bob
//   Listener 2: Bob
```

## Removing Listeners

To remove a listener, you must keep a reference to the listener instance.

```java
SimpleStringProperty name = new SimpleStringProperty("Alice");

ChangeListener<String> listener = (obs, old, newVal) ->
    System.out.println("Changed: " + newVal);

name.addListener(listener);
name.setValue("Bob");     // prints: Changed: Bob

name.removeListener(listener);
name.setValue("Carol");   // no output
```

## Exception Safety

If a listener throws an exception, the remaining listeners are still notified. The exception is caught and logged internally.

```java
SimpleStringProperty prop = new SimpleStringProperty("A");

prop.addListener((obs, old, newVal) -> {
    throw new RuntimeException("Listener 1 fails");
});

prop.addListener((obs, old, newVal) ->
    System.out.println("Listener 2 still runs: " + newVal));

prop.setValue("B");  // Listener 2 still fires despite Listener 1 throwing
```

---

## Complete Type Reference

| Abstract Base | Simple Implementation | ReadOnly Property | ReadOnly Wrapper | Generic Type |
|--------------|----------------------|-------------------|------------------|-------------|
| `StringProperty` | `SimpleStringProperty` | `ReadOnlyStringProperty` | `ReadOnlyStringWrapper` | `String` |
| `IntegerProperty` | `SimpleIntegerProperty` | `ReadOnlyIntegerProperty` | `ReadOnlyIntegerWrapper` | `Number` |
| `DoubleProperty` | `SimpleDoubleProperty` | `ReadOnlyDoubleProperty` | `ReadOnlyDoubleWrapper` | `Number` |
| `FloatProperty` | `SimpleFloatProperty` | `ReadOnlyFloatProperty` | `ReadOnlyFloatWrapper` | `Number` |
| `LongProperty` | `SimpleLongProperty` | `ReadOnlyLongProperty` | `ReadOnlyLongWrapper` | `Number` |
| `BooleanProperty` | `SimpleBooleanProperty` | `ReadOnlyBooleanProperty` | `ReadOnlyBooleanWrapper` | `Boolean` |
| `ObjectProperty<T>` | `SimpleObjectProperty<T>` | `ReadOnlyObjectProperty<T>` | `ReadOnlyObjectWrapper<T>` | `T` |

**Note:** Numeric properties (`IntegerProperty`, `DoubleProperty`, etc.) implement `Property<Number>` rather than their boxed type, enabling interoperability between numeric types. They provide primitive `get()`/`set()` methods alongside the boxed `getValue()`/`setValue()` inherited from `Property<Number>`.
