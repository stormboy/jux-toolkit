# Bindings -- Computed Observable Values

[< Back to jux-base](README.md) | [Documentation Index](../README.md)

---

Bindings are computed `ObservableValue`s whose values are derived from one or more dependency observables. When any dependency changes, the binding automatically invalidates and recomputes its value on the next read. This enables declarative, reactive data flows without manual bookkeeping.

The bindings system in `jux-base` is modeled after JavaFX's bindings API, providing the same lazy evaluation semantics and dependency tracking. Together with observable properties and collections, it forms the reactive foundation that powers Jux Toolkit's UI layer -- built on top of the amazing [Tauri](https://tauri.app/) webview framework.

All binding types live in the `xss.it.jux.base.binding` package.

---

## Binding\<T\> Interface

The core interface for all bindings. Extends `ObservableValue<T>` with validity tracking and lifecycle management.

```java
public interface Binding<T> extends ObservableValue<T> {
    boolean isValid();    // true if cached value is up to date
    void invalidate();    // marks the binding as needing recomputation
    void dispose();       // releases dependency listeners for GC
}
```

| Method | Description |
|--------|-------------|
| `isValid()` | Returns `true` if the cached value reflects the current state of all dependencies. |
| `invalidate()` | Marks the binding as invalid. The value will be recomputed on the next `getValue()` call. No-op if already invalid. |
| `dispose()` | Removes all dependency listeners. The binding can still be read, but will no longer auto-update. |

---

## Binding Types

All concrete binding types extend `ObjectBinding<T>` (or implement `Binding<Number>` for numeric types) and provide lazy evaluation with dependency tracking.

### ObjectBinding\<T\>

The abstract base class for bindings computing a value of arbitrary type `T`. Subclasses implement `computeValue()` and call `bind(Observable...)` to register dependencies.

```java
public abstract class ObjectBinding<T> implements Binding<T> {
    protected void bind(Observable... deps);      // register dependencies
    protected abstract T computeValue();          // compute the value
    // ... listener management, lazy evaluation
}
```

### StringBinding

Extends `ObjectBinding<String>`. Computes a `String` value.

```java
public abstract class StringBinding extends ObjectBinding<String> {
    protected abstract String computeValue();
}
```

### BooleanBinding

Extends `ObjectBinding<Boolean>`. Adds a `get()` method returning primitive `boolean` (defaults to `false` for `null`).

```java
public abstract class BooleanBinding extends ObjectBinding<Boolean> {
    public boolean get();                          // primitive accessor
    protected abstract Boolean computeValue();
}
```

### IntegerBinding

Implements `Binding<Number>` directly with internal primitive `int` storage for performance. Provides `get()` for primitive `int` access.

```java
public abstract class IntegerBinding implements Binding<Number> {
    protected void bind(Observable... deps);
    protected abstract int computeValue();
    public int get();                              // primitive accessor
    public Number getValue();                      // boxed accessor
}
```

### LongBinding

Same pattern as `IntegerBinding` but for `long` values.

```java
public abstract class LongBinding implements Binding<Number> {
    protected abstract long computeValue();
    public long get();
}
```

### DoubleBinding

Same pattern for `double` values.

```java
public abstract class DoubleBinding implements Binding<Number> {
    protected abstract double computeValue();
    public double get();
}
```

### FloatBinding

Same pattern for `float` values.

```java
public abstract class FloatBinding implements Binding<Number> {
    protected abstract float computeValue();
    public float get();
}
```

---

## Creating Custom Bindings

You can create bindings by subclassing the abstract binding types directly:

```java
SimpleStringProperty firstName = new SimpleStringProperty("John");
SimpleStringProperty lastName = new SimpleStringProperty("Doe");

// Anonymous subclass with instance initializer block for dependencies
StringBinding fullName = new StringBinding() {
    { bind(firstName, lastName); }  // register dependencies

    @Override
    protected String computeValue() {
        return firstName.getValue() + " " + lastName.getValue();
    }
};

System.out.println(fullName.getValue());  // "John Doe"

firstName.setValue("Jane");
System.out.println(fullName.getValue());  // "Jane Doe"
```

---

## Bindings Utility Class

The `Bindings` class provides static factory methods for creating common bindings without writing anonymous subclasses. This is the recommended way to create bindings in most cases.

### Factory Methods

#### createStringBinding

Creates a `StringBinding` from a `Callable<String>` and dependency observables. If the callable throws, the value defaults to `""`.

```java
public static StringBinding createStringBinding(
    Callable<String> func, Observable... dependencies)
```

**Example:**

```java
SimpleStringProperty first = new SimpleStringProperty("John");
SimpleStringProperty last  = new SimpleStringProperty("Doe");

StringBinding fullName = Bindings.createStringBinding(
    () -> first.getValue() + " " + last.getValue(),
    first, last
);

System.out.println(fullName.getValue());  // "John Doe"
first.setValue("Jane");
System.out.println(fullName.getValue());  // "Jane Doe"
```

#### createBooleanBinding

Creates a `BooleanBinding` from a `Callable<Boolean>`. Defaults to `false` on exception.

```java
public static BooleanBinding createBooleanBinding(
    Callable<Boolean> func, Observable... dependencies)
```

**Example:**

```java
SimpleIntegerProperty age = new SimpleIntegerProperty(25);

BooleanBinding isAdult = Bindings.createBooleanBinding(
    () -> age.getValue().intValue() >= 18,
    age
);

System.out.println(isAdult.get());  // true
age.set(10);
System.out.println(isAdult.get());  // false
```

#### createIntegerBinding

Creates an `IntegerBinding` from a `Callable<Integer>`. Defaults to `0` on exception or `null`.

```java
public static IntegerBinding createIntegerBinding(
    Callable<Integer> func, Observable... dependencies)
```

**Example:**

```java
SimpleIntegerProperty a = new SimpleIntegerProperty(3);
SimpleIntegerProperty b = new SimpleIntegerProperty(7);

IntegerBinding sum = Bindings.createIntegerBinding(
    () -> a.getValue().intValue() + b.getValue().intValue(),
    a, b
);

System.out.println(sum.get());  // 10
a.set(5);
System.out.println(sum.get());  // 12
```

#### createLongBinding

Creates a `LongBinding` from a `Callable<Long>`. Defaults to `0L` on exception or `null`.

```java
public static LongBinding createLongBinding(
    Callable<Long> func, Observable... dependencies)
```

**Example:**

```java
SimpleLongProperty fileSize = new SimpleLongProperty(1024L);
SimpleLongProperty overhead = new SimpleLongProperty(64L);

LongBinding total = Bindings.createLongBinding(
    () -> fileSize.getValue().longValue() + overhead.getValue().longValue(),
    fileSize, overhead
);

System.out.println(total.get());  // 1088
```

#### createDoubleBinding

Creates a `DoubleBinding` from a `Callable<Double>`. Defaults to `0.0` on exception or `null`.

```java
public static DoubleBinding createDoubleBinding(
    Callable<Double> func, Observable... dependencies)
```

**Example:**

```java
SimpleDoubleProperty width  = new SimpleDoubleProperty(10.0);
SimpleDoubleProperty height = new SimpleDoubleProperty(5.0);

DoubleBinding area = Bindings.createDoubleBinding(
    () -> width.getValue().doubleValue() * height.getValue().doubleValue(),
    width, height
);

System.out.println(area.get());  // 50.0
width.set(20.0);
System.out.println(area.get());  // 100.0
```

---

### Boolean Operations

#### not

Logical negation of a boolean observable. `null` is treated as `false`.

```java
public static BooleanBinding not(ObservableValue<Boolean> op)
```

**Example:**

```java
SimpleBooleanProperty visible = new SimpleBooleanProperty(true);
BooleanBinding hidden = Bindings.not(visible);

System.out.println(hidden.get());  // false
visible.setValue(false);
System.out.println(hidden.get());  // true
```

#### and

Logical AND of two boolean observables. `null` operands are treated as `false`.

```java
public static BooleanBinding and(ObservableValue<Boolean> a, ObservableValue<Boolean> b)
```

**Example:**

```java
SimpleBooleanProperty hasName  = new SimpleBooleanProperty(true);
SimpleBooleanProperty hasEmail = new SimpleBooleanProperty(false);

BooleanBinding canSubmit = Bindings.and(hasName, hasEmail);

System.out.println(canSubmit.get());  // false
hasEmail.setValue(true);
System.out.println(canSubmit.get());  // true
```

#### or

Logical OR of two boolean observables. `null` operands are treated as `false`.

```java
public static BooleanBinding or(ObservableValue<Boolean> a, ObservableValue<Boolean> b)
```

**Example:**

```java
SimpleBooleanProperty isAdmin = new SimpleBooleanProperty(false);
SimpleBooleanProperty isOwner = new SimpleBooleanProperty(true);

BooleanBinding hasAccess = Bindings.or(isAdmin, isOwner);

System.out.println(hasAccess.get());  // true
isOwner.setValue(false);
System.out.println(hasAccess.get());  // false
```

---

### Equality Checks

#### equal

Returns a `BooleanBinding` that is `true` when two observables have equal values (using `Objects.equals`).

```java
public static BooleanBinding equal(ObservableValue<?> a, ObservableValue<?> b)
```

**Example:**

```java
SimpleStringProperty selected = new SimpleStringProperty("A");
SimpleStringProperty expected = new SimpleStringProperty("A");

BooleanBinding match = Bindings.equal(selected, expected);

System.out.println(match.get());  // true
selected.setValue("B");
System.out.println(match.get());  // false
```

#### notEqual

Returns a `BooleanBinding` that is `true` when two observables have different values.

```java
public static BooleanBinding notEqual(ObservableValue<?> a, ObservableValue<?> b)
```

**Example:**

```java
SimpleStringProperty current  = new SimpleStringProperty("draft");
SimpleStringProperty original = new SimpleStringProperty("draft");

BooleanBinding isDirty = Bindings.notEqual(current, original);

System.out.println(isDirty.get());  // false
current.setValue("modified");
System.out.println(isDirty.get());  // true
```

---

### Conversion Methods

#### asString

Converts any observable value to a `StringBinding` using `String.valueOf()`. `null` values become the string `"null"`.

```java
public static StringBinding asString(ObservableValue<?> observable)
```

**Example:**

```java
SimpleIntegerProperty count = new SimpleIntegerProperty(42);
StringBinding countText = Bindings.asString(count);

System.out.println(countText.getValue());  // "42"
count.set(99);
System.out.println(countText.getValue());  // "99"
```

#### format

Creates a `StringBinding` using `String.format()` with observable arguments. Re-evaluates whenever any argument changes.

```java
public static StringBinding format(String format, ObservableValue<?>... args)
```

**Example:**

```java
SimpleStringProperty name = new SimpleStringProperty("Alice");
SimpleIntegerProperty age  = new SimpleIntegerProperty(30);

StringBinding greeting = Bindings.format(
    "%s is %d years old", name, age
);

System.out.println(greeting.getValue());  // "Alice is 30 years old"
name.setValue("Bob");
System.out.println(greeting.getValue());  // "Bob is 30 years old"
```

---

### Collection Utilities

#### size

Returns an `IntegerBinding` tracking the size of an `ObservableList`.

```java
public static IntegerBinding size(ObservableList<?> list)
```

**Example:**

```java
ObservableList<String> items = JuxCollections.observableArrayList();
IntegerBinding sizeBinding = Bindings.size(items);

System.out.println(sizeBinding.get());  // 0
items.add("hello");
System.out.println(sizeBinding.get());  // 1
items.addAll(List.of("a", "b", "c"));
System.out.println(sizeBinding.get());  // 4
```

#### isEmpty

Returns a `BooleanBinding` that is `true` when the list is empty.

```java
public static BooleanBinding isEmpty(ObservableList<?> list)
```

**Example:**

```java
ObservableList<String> items = JuxCollections.observableArrayList();
BooleanBinding emptyBinding = Bindings.isEmpty(items);

System.out.println(emptyBinding.get());  // true
items.add("data");
System.out.println(emptyBinding.get());  // false
```

#### isNotEmpty

Returns a `BooleanBinding` that is `true` when the list has at least one element.

```java
public static BooleanBinding isNotEmpty(ObservableList<?> list)
```

**Example:**

```java
ObservableList<String> items = JuxCollections.observableArrayList();
BooleanBinding notEmptyBinding = Bindings.isNotEmpty(items);

System.out.println(notEmptyBinding.get());  // false
items.add("entry");
System.out.println(notEmptyBinding.get());  // true
```

---

## Lazy Evaluation

Bindings compute their values lazily. The `computeValue()` method is only called when `getValue()` is invoked and the binding is currently invalid. This avoids unnecessary computation when properties change frequently but the binding value is only read occasionally.

```java
SimpleIntegerProperty x = new SimpleIntegerProperty(5);

IntegerBinding doubled = Bindings.createIntegerBinding(() -> {
    System.out.println("Computing...");
    return x.get() * 2;
}, x);

// First read: triggers computation
System.out.println(doubled.get());
// prints: Computing...
// prints: 10

// Second read (still valid): uses cached value
System.out.println(doubled.get());
// prints: 10  (no "Computing..." -- cached)

// Dependency changes: binding becomes invalid
x.set(10);

// Next read: triggers recomputation
System.out.println(doubled.get());
// prints: Computing...
// prints: 20
```

---

## Chaining Bindings

Bindings can depend on other bindings, creating chains of computed values:

```java
SimpleStringProperty firstName = new SimpleStringProperty("John");
SimpleStringProperty lastName  = new SimpleStringProperty("Doe");
SimpleIntegerProperty age      = new SimpleIntegerProperty(30);

// Binding that depends on two properties
StringBinding fullName = Bindings.createStringBinding(
    () -> firstName.getValue() + " " + lastName.getValue(),
    firstName, lastName
);

// Binding that depends on another binding and a property
StringBinding profile = Bindings.createStringBinding(
    () -> fullName.getValue() + " (age " + age.get() + ")",
    fullName, age
);

System.out.println(profile.getValue());  // "John Doe (age 30)"

firstName.setValue("Jane");
System.out.println(profile.getValue());  // "Jane Doe (age 30)"

age.set(25);
System.out.println(profile.getValue());  // "Jane Doe (age 25)"
```

---

## Listening to Bindings

Since bindings implement `ObservableValue`, you can add listeners to them:

```java
SimpleIntegerProperty count = new SimpleIntegerProperty(0);

IntegerBinding doubled = Bindings.createIntegerBinding(
    () -> count.get() * 2,
    count
);

// Change listener on the binding
doubled.addListener((obs, oldVal, newVal) -> {
    System.out.println("Doubled changed: " + oldVal + " -> " + newVal);
});

// Invalidation listener on the binding
doubled.addListener((InvalidationListener) obs -> {
    System.out.println("Doubled was invalidated");
});

count.set(5);
// prints: Doubled was invalidated
// prints: Doubled changed: 0 -> 10
```

---

## Disposing Bindings

When a binding is no longer needed, call `dispose()` to release dependency listeners and allow the binding to be garbage collected:

```java
SimpleStringProperty source = new SimpleStringProperty("hello");

StringBinding upper = Bindings.createStringBinding(
    () -> source.getValue().toUpperCase(),
    source
);

System.out.println(upper.getValue());  // "HELLO"

// Release the binding
upper.dispose();

// The binding can still be read but no longer auto-updates
source.setValue("world");
System.out.println(upper.getValue());  // still "HELLO" (stale)
```

---

## Complete Bindings Reference

| Method | Returns | Description |
|--------|---------|-------------|
| `createStringBinding(Callable, Observable...)` | `StringBinding` | Custom string computation |
| `createBooleanBinding(Callable, Observable...)` | `BooleanBinding` | Custom boolean computation |
| `createIntegerBinding(Callable, Observable...)` | `IntegerBinding` | Custom int computation |
| `createLongBinding(Callable, Observable...)` | `LongBinding` | Custom long computation |
| `createDoubleBinding(Callable, Observable...)` | `DoubleBinding` | Custom double computation |
| `not(ObservableValue<Boolean>)` | `BooleanBinding` | Logical NOT |
| `and(ObservableValue<Boolean>, ObservableValue<Boolean>)` | `BooleanBinding` | Logical AND |
| `or(ObservableValue<Boolean>, ObservableValue<Boolean>)` | `BooleanBinding` | Logical OR |
| `equal(ObservableValue<?>, ObservableValue<?>)` | `BooleanBinding` | Equality check |
| `notEqual(ObservableValue<?>, ObservableValue<?>)` | `BooleanBinding` | Inequality check |
| `asString(ObservableValue<?>)` | `StringBinding` | String.valueOf conversion |
| `format(String, ObservableValue<?>...)` | `StringBinding` | String.format formatting |
| `size(ObservableList<?>)` | `IntegerBinding` | List size tracking |
| `isEmpty(ObservableList<?>)` | `BooleanBinding` | True when list is empty |
| `isNotEmpty(ObservableList<?>)` | `BooleanBinding` | True when list has elements |
