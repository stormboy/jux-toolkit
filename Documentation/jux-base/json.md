# JSON -- Lightweight Parser & Writer

[< Back to jux-base](README.md) | [Documentation Index](../README.md)

---

The `xss.it.jux.base.json` package provides a self-contained, lightweight JSON library with no external dependencies. It supports parsing JSON text into an object model, building JSON values programmatically, and serializing them back to JSON text with configurable formatting.

This JSON library is used internally by Jux Toolkit for IPC message serialization between the Java application layer and the native webview layer. The webview integration is powered by the incredible [Tauri](https://tauri.app/) ecosystem (wry + tao), whose developers have made cross-platform native webview access a reality.

---

## Json -- Entry Point

The `Json` class is the central entry point for creating and parsing JSON values. It provides static factory methods and constants.

### Constants

```java
Json.NULL    // the JSON literal null
Json.TRUE    // the JSON literal true
Json.FALSE   // the JSON literal false
```

### Creating Values

```java
// Numbers
Json.value(42)          // int -> JsonValue
Json.value(100L)        // long -> JsonValue
Json.value(3.14f)       // float -> JsonValue (throws on Infinity/NaN)
Json.value(2.718)       // double -> JsonValue (throws on Infinity/NaN)

// Strings
Json.value("hello")     // String -> JsonValue
Json.value(null)        // null String -> Json.NULL

// Booleans
Json.value(true)        // returns Json.TRUE
Json.value(false)       // returns Json.FALSE
```

### Creating Arrays

```java
// Empty array
JsonArray empty = Json.array();

// From int values
JsonArray ints = Json.array(1, 2, 3);

// From long values
JsonArray longs = Json.array(100L, 200L, 300L);

// From float values
JsonArray floats = Json.array(1.1f, 2.2f, 3.3f);

// From double values
JsonArray doubles = Json.array(1.5, 2.5, 3.5);

// From boolean values
JsonArray bools = Json.array(true, false, true);

// From strings
JsonArray strings = Json.array("alpha", "beta", "gamma");
```

### Creating Objects

```java
// Empty object
JsonObject empty = Json.object();
```

### Parsing

```java
// Parse from a string
JsonValue value = Json.parse("{\"name\":\"Jux\",\"version\":1}");

// Parse from a Reader
try (Reader reader = new FileReader("data.json")) {
    JsonValue value = Json.parse(reader);
}
```

---

## JsonValue -- Abstract Base

`JsonValue` is the abstract base class for all JSON values. Every JSON value (object, array, string, number, boolean, null) is a `JsonValue`.

### Type Checking

```java
JsonValue value = Json.parse("...");

value.isObject()     // true if JsonObject
value.isArray()      // true if JsonArray
value.isString()     // true if JSON string
value.isNumber()     // true if JSON number
value.isBoolean()    // true if true or false
value.isTrue()       // true if JSON true
value.isFalse()      // true if JSON false
value.isNull()       // true if JSON null
```

### Type Conversion

These methods extract the underlying Java value. They throw `UnsupportedOperationException` if the value is the wrong type.

```java
JsonObject obj    = value.asObject();     // cast to JsonObject
JsonArray  arr    = value.asArray();      // cast to JsonArray
String     str    = value.asString();     // extract string
int        i      = value.asInt();        // extract int
long       l      = value.asLong();       // extract long
float      f      = value.asFloat();      // extract float
double     d      = value.asDouble();     // extract double
boolean    b      = value.asBoolean();    // extract boolean
```

### Serialization

```java
// Minimal JSON string (no whitespace)
String compact = value.toString();
// equivalent to:
String compact = value.toString(WriterConfig.MINIMAL);

// Pretty-printed with 2-space indentation
String pretty = value.toString(WriterConfig.PRETTY_PRINT);

// Write to a Writer
value.writeTo(writer);                          // minimal
value.writeTo(writer, WriterConfig.PRETTY_PRINT); // pretty
```

---

## JsonObject -- JSON Objects

`JsonObject` represents an ordered set of name/value pairs. It preserves insertion order and implements `Iterable<JsonObject.Member>`.

### Building Objects

Use the `add()` methods for fast construction (no duplicate checking):

```java
JsonObject user = Json.object()
    .add("name", "Alice")
    .add("age", 30)
    .add("active", true)
    .add("score", 95.5)
    .add("id", 1000L)
    .add("address", Json.object()
        .add("city", "Portland")
        .add("state", "OR"));

System.out.println(user.toString(WriterConfig.PRETTY_PRINT));
```

Output:

```json
{
  "name": "Alice",
  "age": 30,
  "active": true,
  "score": 95.5,
  "id": 1000,
  "address": {
    "city": "Portland",
    "state": "OR"
  }
}
```

### Adding Values

All `add()` methods return `this` for method chaining. They do **not** check for duplicate names -- use `set()` when updating existing members.

```java
JsonObject add(String name, int value)
JsonObject add(String name, long value)
JsonObject add(String name, float value)
JsonObject add(String name, double value)
JsonObject add(String name, boolean value)
JsonObject add(String name, String value)
JsonObject add(String name, JsonValue value)    // for nested objects/arrays
```

### Setting Values (Update or Insert)

The `set()` methods search for an existing member by name and update it, or append a new member if not found:

```java
JsonObject config = Json.object()
    .add("host", "localhost")
    .add("port", 8080);

// Update existing member
config.set("port", 3000);

// Add new member (does not exist yet)
config.set("debug", true);
```

Available `set()` overloads mirror the `add()` methods:

```java
JsonObject set(String name, int value)
JsonObject set(String name, long value)
JsonObject set(String name, float value)
JsonObject set(String name, double value)
JsonObject set(String name, boolean value)
JsonObject set(String name, String value)
JsonObject set(String name, JsonValue value)
```

### Reading Values

```java
JsonObject obj = Json.parse("{\"name\":\"Jux\",\"version\":1}").asObject();

// Get raw JsonValue (returns null if missing)
JsonValue nameVal = obj.get("name");

// Typed getters with default values (returns default if missing)
String  name    = obj.getString("name", "unknown");       // "Jux"
int     version = obj.getInt("version", 0);               // 1
long    id      = obj.getLong("id", -1L);                 // -1 (missing)
double  score   = obj.getDouble("score", 0.0);            // 0.0 (missing)
float   ratio   = obj.getFloat("ratio", 1.0f);            // 1.0 (missing)
boolean active  = obj.getBoolean("active", false);         // false (missing)
```

### Querying Objects

```java
obj.size()               // number of members
obj.isEmpty()            // true if no members
obj.contains("name")     // true if member exists
obj.names()              // unmodifiable List<String> of member names
```

### Removing Members

```java
obj.remove("version");   // removes the member, returns this for chaining
```

### Merging Objects

Copy all members from another object, replacing existing ones with the same names:

```java
JsonObject defaults = Json.object()
    .add("host", "localhost")
    .add("port", 8080)
    .add("debug", false);

JsonObject overrides = Json.object()
    .add("port", 3000)
    .add("debug", true);

defaults.merge(overrides);
// defaults now: {"host":"localhost","port":3000,"debug":true}
```

### Iterating Over Members

`JsonObject` implements `Iterable<JsonObject.Member>`:

```java
JsonObject obj = Json.object()
    .add("a", 1)
    .add("b", 2)
    .add("c", 3);

for (JsonObject.Member member : obj) {
    String name = member.getName();
    JsonValue value = member.getValue();
    System.out.println(name + " = " + value);
}
// prints:
//   a = 1
//   b = 2
//   c = 3
```

### Unmodifiable Objects

```java
JsonObject original = Json.object().add("key", "value");
JsonObject readOnly = JsonObject.unmodifiableObject(original);

readOnly.add("new", "entry");  // throws UnsupportedOperationException
```

---

## JsonArray -- JSON Arrays

`JsonArray` represents an ordered collection of `JsonValue`s. It implements `Iterable<JsonValue>`.

### Building Arrays

```java
JsonArray colors = Json.array("red", "green", "blue");

// Or build incrementally
JsonArray numbers = Json.array()
    .add(1)
    .add(2)
    .add(3);

// Mixed types
JsonArray mixed = Json.array()
    .add("hello")
    .add(42)
    .add(true)
    .add(Json.NULL)
    .add(Json.object().add("nested", true));
```

### Adding Values

All `add()` methods return `this` for chaining:

```java
JsonArray add(int value)
JsonArray add(long value)
JsonArray add(float value)
JsonArray add(double value)
JsonArray add(boolean value)
JsonArray add(String value)
JsonArray add(JsonValue value)
```

### Replacing Values

Replace the element at a given index:

```java
JsonArray arr = Json.array("a", "b", "c");
arr.set(1, "B");    // ["a", "B", "c"]
```

Available `set()` overloads:

```java
JsonArray set(int index, int value)
JsonArray set(int index, long value)
JsonArray set(int index, float value)
JsonArray set(int index, double value)
JsonArray set(int index, boolean value)
JsonArray set(int index, String value)
JsonArray set(int index, JsonValue value)
```

### Reading Values

```java
JsonArray arr = Json.parse("[10, 20, 30]").asArray();

JsonValue first = arr.get(0);     // JsonValue wrapping 10
int firstInt = arr.get(0).asInt(); // 10

arr.size()      // 3
arr.isEmpty()   // false
```

### Removing Values

```java
arr.remove(1);   // removes element at index 1, returns this
```

### Iterating

```java
JsonArray arr = Json.array(1, 2, 3);

for (JsonValue value : arr) {
    System.out.println(value.asInt());
}
// prints: 1, 2, 3

// Or use the values() method for a List view
List<JsonValue> values = arr.values();  // unmodifiable List<JsonValue>
```

### Unmodifiable Arrays

```java
JsonArray original = Json.array(1, 2, 3);
JsonArray readOnly = JsonArray.unmodifiableArray(original);

readOnly.add(4);  // throws UnsupportedOperationException
```

---

## WriterConfig -- Output Formatting

`WriterConfig` controls how JSON is serialized to text.

| Config | Description |
|--------|-------------|
| `WriterConfig.MINIMAL` | No extra whitespace. Default. Produces the most compact output. |
| `WriterConfig.PRETTY_PRINT` | Human-readable format with 2-space indentation and newlines. |

```java
JsonObject obj = Json.object()
    .add("name", "Jux")
    .add("version", 1);

// Minimal output
System.out.println(obj.toString(WriterConfig.MINIMAL));
// {"name":"Jux","version":1}

// Pretty-printed output
System.out.println(obj.toString(WriterConfig.PRETTY_PRINT));
// {
//   "name": "Jux",
//   "version": 1
// }
```

---

## ParseException

Thrown when `Json.parse()` encounters invalid JSON. Contains location information.

```java
try {
    Json.parse("{invalid}");
} catch (ParseException e) {
    System.out.println(e.getMessage());
    System.out.println("At offset: " + e.getOffset());
    System.out.println("At line: " + e.getLine());
    System.out.println("At column: " + e.getColumn());
}
```

---

## Complete Examples

### Building and Serializing

```java
import xss.it.jux.base.json.*;

// Build a complex JSON structure
JsonObject response = Json.object()
    .add("status", "ok")
    .add("code", 200)
    .add("data", Json.object()
        .add("users", Json.array()
            .add(Json.object()
                .add("id", 1)
                .add("name", "Alice")
                .add("active", true))
            .add(Json.object()
                .add("id", 2)
                .add("name", "Bob")
                .add("active", false)))
        .add("total", 2));

// Pretty print
System.out.println(response.toString(WriterConfig.PRETTY_PRINT));
```

Output:

```json
{
  "status": "ok",
  "code": 200,
  "data": {
    "users": [
      {
        "id": 1,
        "name": "Alice",
        "active": true
      },
      {
        "id": 2,
        "name": "Bob",
        "active": false
      }
    ],
    "total": 2
  }
}
```

### Parsing and Traversing

```java
String json = """
    {
        "app": "Jux Toolkit",
        "version": 1,
        "features": ["properties", "collections", "bindings", "json"],
        "config": {
            "debug": false,
            "maxConnections": 100
        }
    }
    """;

JsonObject root = Json.parse(json).asObject();

// Read simple values
String app = root.getString("app", "");               // "Jux Toolkit"
int version = root.getInt("version", 0);               // 1

// Read nested object
JsonObject config = root.get("config").asObject();
boolean debug = config.getBoolean("debug", true);      // false
int maxConn = config.getInt("maxConnections", 10);     // 100

// Read array
JsonArray features = root.get("features").asArray();
System.out.println("Features (" + features.size() + "):");
for (JsonValue feature : features) {
    System.out.println("  - " + feature.asString());
}
// prints:
//   Features (4):
//     - properties
//     - collections
//     - bindings
//     - json
```

### Safe Value Extraction with Type Checking

```java
JsonValue value = Json.parse(someInput);

if (value.isObject()) {
    JsonObject obj = value.asObject();
    // process object
} else if (value.isArray()) {
    JsonArray arr = value.asArray();
    // process array
} else if (value.isString()) {
    String str = value.asString();
    // process string
} else if (value.isNumber()) {
    double num = value.asDouble();
    // process number
} else if (value.isBoolean()) {
    boolean bool = value.asBoolean();
    // process boolean
} else if (value.isNull()) {
    // handle null
}
```

### Writing to a File

```java
JsonObject data = Json.object()
    .add("saved", true)
    .add("timestamp", System.currentTimeMillis());

try (Writer writer = new FileWriter("output.json")) {
    data.writeTo(writer, WriterConfig.PRETTY_PRINT);
}
```

### Modifying Parsed JSON

```java
String json = "{\"name\":\"Jux\",\"version\":1}";
JsonObject obj = Json.parse(json).asObject();

// Update existing field
obj.set("version", 2);

// Add new fields
obj.add("license", "AGPL-3.0");
obj.add("stable", true);

// Remove a field
obj.remove("license");

System.out.println(obj.toString(WriterConfig.PRETTY_PRINT));
// {
//   "name": "Jux",
//   "version": 2,
//   "stable": true
// }
```

---

## API Reference Summary

### Json (static methods)

| Method | Returns | Description |
|--------|---------|-------------|
| `value(int)` | `JsonValue` | JSON number from int |
| `value(long)` | `JsonValue` | JSON number from long |
| `value(float)` | `JsonValue` | JSON number from float |
| `value(double)` | `JsonValue` | JSON number from double |
| `value(String)` | `JsonValue` | JSON string, or `NULL` for null input |
| `value(boolean)` | `JsonValue` | `TRUE` or `FALSE` |
| `array()` | `JsonArray` | Empty array |
| `array(int...)` | `JsonArray` | Array of ints |
| `array(long...)` | `JsonArray` | Array of longs |
| `array(float...)` | `JsonArray` | Array of floats |
| `array(double...)` | `JsonArray` | Array of doubles |
| `array(boolean...)` | `JsonArray` | Array of booleans |
| `array(String...)` | `JsonArray` | Array of strings |
| `object()` | `JsonObject` | Empty object |
| `parse(String)` | `JsonValue` | Parse JSON string |
| `parse(Reader)` | `JsonValue` | Parse JSON from reader |

### JsonValue (instance methods)

| Method | Returns | Description |
|--------|---------|-------------|
| `isObject()` / `isArray()` / `isString()` / `isNumber()` / `isBoolean()` / `isNull()` | `boolean` | Type checking |
| `isTrue()` / `isFalse()` | `boolean` | Literal checking |
| `asObject()` / `asArray()` / `asString()` / `asInt()` / `asLong()` / `asFloat()` / `asDouble()` / `asBoolean()` | varies | Type conversion (throws on mismatch) |
| `toString()` | `String` | Minimal JSON |
| `toString(WriterConfig)` | `String` | Formatted JSON |
| `writeTo(Writer)` | `void` | Write minimal JSON |
| `writeTo(Writer, WriterConfig)` | `void` | Write formatted JSON |
