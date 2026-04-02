# IPC System

[< Back to jux-ui](README.md) | [Documentation Index](../README.md)

Jux Toolkit provides two IPC patterns for communication between Java and JavaScript running in the webview. Both patterns run handlers on **virtual threads**, so blocking I/O (JDBC, HTTP, file I/O) is safe and encouraged. The underlying IPC channel is powered by Tauri's webview infrastructure -- one of the most reliable IPC implementations in the desktop application ecosystem, built by Tauri's exceptional engineering team.

---

## Table of Contents

- [Two IPC Patterns](#two-ipc-patterns)
- [Pattern 1: Commands (Request/Response)](#pattern-1-commands-requestresponse)
- [Pattern 2: Messages (Fire-and-Forget)](#pattern-2-messages-fire-and-forget)
- [Emitting Events to JavaScript](#emitting-events-to-javascript)
- [POJO Databinding (Jackson Databind)](#pojo-databinding-jackson-databind)
- [Practical Patterns from the Demo](#practical-patterns-from-the-demo)
- [Commands vs Messages: When to Use Which](#commands-vs-messages-when-to-use-which)
- [Reserved IPC Commands](#reserved-ipc-commands)
- [Thread Safety Summary](#thread-safety-summary)

---

## Two IPC Patterns

| Pattern | Direction | Return Value | Java API | JS API |
|---------|-----------|-------------|----------|--------|
| **Commands** | JS -> Java -> JS | `IpcResponse` (request/response) | `window.command()` | `__jux.invoke()` |
| **Messages** | Bidirectional | None (fire-and-forget) | `window.on()` / `window.send()` | `__jux.send()` / `__jux.on()` |

## Pattern 1: Commands (Request/Response)

Commands follow a request/response model. JavaScript invokes a named command, Java processes it and returns a response.

### Registering a Command Handler

```java
window.command("commandName", handler);
```

The handler is a `CommandHandler<T>` -- a `@FunctionalInterface` that receives an `InvokeMessage` and returns an `IpcResponse`:

```java
@FunctionalInterface
public interface CommandHandler<T> {
    IpcResponse handle(InvokeMessage message) throws Exception;
}
```

**Threading:** Handlers always execute on a virtual thread. The framework guarantees the handler will never be called on the UI thread. Blocking operations are safe.

**Error handling:** If the handler throws an exception, it is automatically converted to an `IpcResponse.Err` and sent back to JavaScript.

### InvokeMessage

The `InvokeMessage` provides typed access to the command name and JSON payload sent from JavaScript.

#### Core Methods

```java
String command()                    // the command name
String rawJson()                    // the raw JSON payload string
```

#### Typed Parameter Access

```java
String getString(String key)        // required string, throws if missing
int getInt(String key)              // required integer, throws if missing
boolean getBoolean(String key)      // required boolean, throws if missing
<T> T get(String key, Class<T> type)  // required typed value
```

**Supported types for `get()`:** `String`, `Integer`/`int`, `Long`/`long`, `Double`/`double`, `Boolean`/`boolean`, and **any POJO or record** (deserialized via Jackson Databind).

All "required" methods throw `IllegalArgumentException` if the key is missing from the payload.

#### Optional Parameter Access

```java
<T> Optional<T> getOptional(String key, Class<T> type)
```

Returns `Optional.empty()` if the key is missing, null, or cannot be parsed. Never throws for missing keys.

#### POJO Deserialization

Deserialize the entire payload or a generic type directly into a Java object:

```java
<T> T as(Class<T> type)                      // entire payload -> POJO
<T> T as(TypeReference<T> typeRef)            // entire payload -> generic type
<T> T get(String key, TypeReference<T> typeRef) // single key -> generic type
```

These methods use Jackson Databind internally. No annotations are required on your POJOs -- getter/setter convention is sufficient. Records are fully supported.

```java
// Deserialize entire payload to a POJO
window.command("create-user", msg -> {
    User user = msg.as(User.class);
    userService.save(user);
    return IpcResponse.ok(user);
});

// Deserialize to a generic type
window.command("bulk-create", msg -> {
    List<User> users = msg.as(new TypeReference<List<User>>() {});
    userService.saveAll(users);
    return IpcResponse.ok(users.size());
});

// Deserialize a nested field
window.command("process", msg -> {
    User user = msg.get("user", User.class);
    List<String> tags = msg.get("tags", new TypeReference<List<String>>() {});
    return IpcResponse.ok("Done");
});
```

### IpcResponse

The response sent back to JavaScript. A sealed interface with two variants:

```java
public sealed interface IpcResponse permits IpcResponse.Ok, IpcResponse.Err {
    record Ok(String json) implements IpcResponse { ... }
    record Err(String message) implements IpcResponse { ... }
}
```

#### Creating Success Responses

```java
// Wrap a value in {"result": ...} JSON
IpcResponse.ok("Hello!")              // {"result": "Hello!"}
IpcResponse.ok(42)                    // {"result": 42}
IpcResponse.ok(true)                  // {"result": true}
IpcResponse.ok(null)                  // {"result": null}

// POJOs and records — auto-serialized via Jackson Databind
IpcResponse.ok(user)                  // {"result": {"name": "Alice", "age": 30}}
IpcResponse.ok(order)                 // {"result": {"id": 1, "customer": {...}, "items": [...]}}
IpcResponse.ok(List.of(u1, u2))       // {"result": [{"name": "A"}, {"name": "B"}]}

// Using Ok.of() directly (same behavior)
IpcResponse.Ok.of("Hello!")           // {"result": "Hello!"}
IpcResponse.Ok.of(someJsonValue)      // {"result": <jsonValue>}

// Raw pre-formatted JSON (no wrapping)
IpcResponse.Ok.raw("{\"users\": []}")
IpcResponse.Ok.raw(Json.object().add("count", 42).toString())

// Reusable "ok" constant
IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString())  // {"ok": true}
```

#### Creating Error Responses

```java
IpcResponse.error("User not found")           // from a message string
IpcResponse.error(new RuntimeException("oops")) // from a Throwable
```

### Command Examples

#### Simple Command

```java
window.command("greet", msg -> {
    String name = msg.getString("name");
    return IpcResponse.ok("Hello, " + name + "!");
});
```

JavaScript side:

```javascript
const result = await __jux.invoke("greet", { name: "World" });
// result = { result: "Hello, World!" }
```

#### Command with Complex Response

```java
window.command("getUsers", msg -> {
    int page = msg.getInt("page");
    int limit = msg.getOptional("limit", Integer.class).orElse(20);

    // Safe to block -- runs on a virtual thread
    List<User> users = database.findUsers(page, limit);
    int total = database.countUsers();

    JsonObject response = Json.object()
        .add("users", usersToJson(users))
        .add("total", total)
        .add("page", page);

    return IpcResponse.Ok.raw(response.toString());
});
```

#### Error Handling in Commands

```java
window.command("deleteUser", msg -> {
    String userId = msg.getString("id");

    try {
        boolean deleted = userService.delete(userId);
        if (!deleted) {
            return IpcResponse.error("User not found: " + userId);
        }
        return IpcResponse.ok("Deleted");
    } catch (DatabaseException e) {
        // Explicit error response
        return IpcResponse.error("Database error: " + e.getMessage());
    }
    // If an uncaught exception escapes, the framework converts it to IpcResponse.Err
});
```

#### Accessing Optional Parameters

```java
window.command("search", msg -> {
    String query = msg.getString("query");  // required
    Optional<Integer> page = msg.getOptional("page", Integer.class);
    Optional<String> sortBy = msg.getOptional("sortBy", String.class);

    var results = searchService.search(
        query,
        page.orElse(1),
        sortBy.orElse("relevance")
    );

    return IpcResponse.ok(results);
});
```

## Pattern 2: Messages (Fire-and-Forget)

Messages are bidirectional fire-and-forget communications. There is no response -- the sender does not wait for or receive a reply.

### Java Receiving Messages from JavaScript

```java
MessageRegistration on(String channel, MessageHandler handler)
MessageRegistration once(String channel, MessageHandler handler)
```

`on()` registers a persistent listener. `once()` registers a one-time listener that is automatically removed after the first invocation.

Both return a `MessageRegistration` that can be used to remove the listener:

```java
MessageRegistration reg = window.on("analytics:event", msg -> {
    String action = msg.getString("action");
    analyticsService.track(action);
});

// Later, stop listening:
reg.remove();  // safe to call multiple times
```

### MessageHandler

```java
@FunctionalInterface
public interface MessageHandler {
    void handle(Message message) throws Exception;
}
```

**Threading:** Always called on a virtual thread. Blocking operations are safe.

**Error handling:** Exceptions are logged internally but do not propagate back to JavaScript (there is no response channel).

### Message

The `Message` class provides typed access to the channel name and JSON payload. It uses the jux-base JSON API for parsing.

#### Core Methods

```java
String channel()                     // the channel name
String rawJson()                     // the raw JSON payload string
JsonObject payload()                 // parsed JSON object
```

#### Typed Parameter Access

```java
String getString(String key)         // required string, throws if missing
int getInt(String key)               // required integer
long getLong(String key)             // required long
double getDouble(String key)         // required double
boolean getBoolean(String key)       // required boolean
<T> T get(String key, Class<T> type) // required typed value
```

**Supported types for `get()`:** `String`, `Integer`/`int`, `Long`/`long`, `Double`/`double`, `Boolean`/`boolean`, `JsonValue`, `JsonObject`, `JsonArray`, and **any POJO or record** (deserialized via Jackson Databind).

#### Optional Parameter Access

```java
<T> Optional<T> getOptional(String key, Class<T> type)
```

#### POJO Deserialization

Same as `InvokeMessage`, `Message` supports full POJO deserialization:

```java
<T> T as(Class<T> type)                      // entire payload -> POJO
<T> T as(TypeReference<T> typeRef)            // entire payload -> generic type
<T> T get(String key, TypeReference<T> typeRef) // single key -> generic type
```

### Typed Message Handlers

Instead of receiving a raw `Message`, you can register handlers that receive a deserialized POJO directly:

```java
// Receive a typed POJO — no manual JSON extraction
window.on("user:created", User.class, (User user) -> {
    System.out.println("New user: " + user.getName());
    userService.save(user);
});

// With generics via TypeReference
window.on("data:batch", new TypeReference<List<User>>() {}, (List<User> users) -> {
    userService.saveAll(users);
});

// One-time typed listener
window.once("config:loaded", AppConfig.class, (AppConfig config) -> {
    applyConfig(config);
});
```

The `TypedMessageHandler<T>` functional interface:

```java
@FunctionalInterface
public interface TypedMessageHandler<T> {
    void handle(T payload) throws Exception;
}
```

### Java Sending Messages to JavaScript

```java
void send(String channel, Object data)
```

Sends a fire-and-forget message to JavaScript. JavaScript listeners registered via `__jux.on(channel, callback)` will receive the data.

Supported data types:
- `null` -- sent as `null`
- `String` -- sent as a JSON string
- `Number`, `Boolean` -- sent as JSON primitives
- `Map` -- sent as a JSON object (keys must be strings)
- `Iterable` / `Collection` -- sent as a JSON array
- **POJOs, records, enums** -- auto-serialized via Jackson Databind

```java
window.send("data:update", Map.of("count", 42, "status", "ok"));
window.send("notification", "Hello from Java!");
window.send("clear", null);
```

### JavaScript Side

```javascript
// Send a message to Java (fire-and-forget)
__jux.send("user:login", { username: "alice", timestamp: Date.now() });

// Listen for messages from Java
__jux.on("data:update", (data) => {
    console.log("Update:", data.count, data.status);
});

// Listen once
__jux.once("app:initialized", (data) => {
    console.log("App is ready!");
});
```

### Message Examples

#### Fire-and-Forget Logging

```java
// Track user interactions without blocking the UI
window.on("analytics:pageview", msg -> {
    String page = msg.getString("page");
    long timestamp = msg.getLong("timestamp");
    analyticsService.logPageview(page, timestamp);  // blocking I/O is fine
});

window.on("analytics:click", msg -> {
    String element = msg.getString("element");
    analyticsService.logClick(element);
});
```

#### One-Time Initialization

```java
window.once("app:ready", msg -> {
    System.out.println("Frontend reported ready");
    // Handler is automatically removed after this
});
```

#### Bidirectional Communication

```java
// Java sends periodic updates to JavaScript
ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
scheduler.scheduleAtFixedRate(() -> {
    var metrics = metricsService.getCurrent();
    window.send("metrics:update", Map.of(
        "cpu", metrics.cpuUsage(),
        "memory", metrics.memoryUsage(),
        "uptime", metrics.uptimeSeconds()
    ));
}, 0, 5, TimeUnit.SECONDS);

// JavaScript sends user preferences back
window.on("preferences:save", msg -> {
    String theme = msg.getString("theme");
    int fontSize = msg.getInt("fontSize");
    prefsService.save(theme, fontSize);
});
```

#### Removing Handlers

```java
// Store the registration for later removal
MessageRegistration reg = window.on("updates", msg -> {
    processUpdate(msg);
});

// Remove when no longer needed
window.command("stopUpdates", cmdMsg -> {
    reg.remove();
    return IpcResponse.ok("Stopped listening for updates");
});
```

## Emitting Events to JavaScript

In addition to `send()`, you can emit named events:

```java
window.emit("status-changed", Map.of("status", "ready"));
```

JavaScript can listen via `__jux.listen()`:

```javascript
__jux.listen("status-changed", (payload) => {
    console.log("Status:", payload);
});
```

## POJO Databinding (Jackson Databind)

Both Commands and Messages support automatic POJO serialization and deserialization powered by [Jackson Databind](https://github.com/FasterXML/jackson-databind). Jackson is included as a dependency of `jux-ui` — no extra setup required.

### Defining POJOs

Plain Java classes with getters/setters or Java records. No annotations needed:

```java
// POJO — getters/setters convention
public class User {
    private String name;
    private int age;
    public User() {}
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }
}

// Java record — works out of the box
public record Point(double x, double y) {}

// Nested types — fully supported
public class Order {
    private int id;
    private User customer;
    private List<String> items;
    // getters/setters
}
```

### Full Round-Trip Example

```java
// JS sends { name: "Alice", age: 30 }
// Java receives a User POJO, not raw JSON
window.command("create-user", msg -> {
    User user = msg.as(User.class);              // JSON -> POJO
    user.setGreeting("Welcome, " + user.getName());
    return IpcResponse.ok(user);                  // POJO -> JSON
});
// JS receives { result: { name: "Alice", age: 30, greeting: "Welcome, Alice" } }
```

### TypeReference for Generics

Java erases generic types at runtime. Use `TypeReference<T>` to preserve them:

```java
// Deserialize a generic type
List<User> users = msg.as(new TypeReference<List<User>>() {});

// Works with any generic nesting
Map<String, List<User>> grouped = msg.as(
    new TypeReference<Map<String, List<User>>>() {});
```

### Supported Types

| Java Type | Serialization | Deserialization |
|-----------|--------------|-----------------|
| Primitives, wrappers, String | JSON primitives | JSON primitives |
| Enum | `"NAME"` | `Enum.valueOf()` |
| `Optional<T>` | Value or omitted | `Optional.of/empty` |
| `List<T>`, `Set<T>` | JSON array | `ArrayList`, `LinkedHashSet` |
| `Map<String, V>` | JSON object | `LinkedHashMap` |
| Java Record | JSON object | Canonical constructor |
| POJO (getters/setters) | JSON object | No-arg constructor + setters |
| Nested objects | Recursive | Recursive |

### Jackson Configuration

The internal `ObjectMapper` is configured for maximum interoperability:

- Unknown JSON properties are silently ignored
- Empty beans serialize to `{}` (no error)
- `null` fields are omitted from output
- `java.util.Optional` is supported via the JDK8 module

Jackson annotations (`@JsonProperty`, `@JsonIgnore`, `@JsonCreator`, etc.) are available if you need fine-grained control, but are not required.

## Practical Patterns from the Demo

The Jux Showcase application (`JuxShowcaseApp.java`) demonstrates real-world IPC patterns across commands, messaging, and POJO databinding. The examples below are taken directly from the demo and illustrate how the API is used in practice.

### Echo Command -- Basic Request/Response

The simplest IPC pattern: JavaScript sends a payload, Java processes it and returns structured JSON. Uses `Json.object()` from jux-base to build the response, and `IpcResponse.Ok.raw()` to return pre-formatted JSON without automatic wrapping.

```java
window.command("showcase-echo", msg -> {
    String message = msg.get("message", String.class);
    return IpcResponse.Ok.raw(Json.object()
            .add("echo", message)
            .add("timestamp", System.currentTimeMillis())
            .toString());
});
```

JavaScript side:

```javascript
const result = await __jux.invoke("showcase-echo", { message: "Hello!" });
// result = { echo: "Hello!", timestamp: 1711612800000 }
```

Key points:
- `msg.get("message", String.class)` extracts a typed value from the JSON payload. Throws `IllegalArgumentException` if the key is missing.
- `IpcResponse.Ok.raw(...)` sends the JSON string as-is, without wrapping it in `{"result": ...}`. Use this when you control the full response shape.

### Exposing Window Properties via IPC

A common need: JavaScript queries the current state of the window. This command reads observable properties from the `Window` object and returns them as a JSON object.

```java
window.command("showcase-get-window-props", msg ->
        IpcResponse.Ok.raw(Json.object()
                .add("title", window.getTitle())
                .add("width", window.getWidth())
                .add("height", window.getHeight())
                .add("x", window.getX())
                .add("y", window.getY())
                .add("focused", window.isFocused())
                .add("windowState", window.windowStateProperty().getValue().name())
                .toString()));
```

JavaScript side:

```javascript
const props = await __jux.invoke("showcase-get-window-props");
// props = { title: "Jux Toolkit Showcase", width: 1280, height: 820, ... }
```

### Mutating Window State from JavaScript

When JavaScript needs to change window properties, the handler must dispatch to the main thread using `Platform.runLater()` because window mutations are not thread-safe.

```java
window.command("showcase-set-title", msg -> {
    String title = msg.get("title", String.class);
    Platform.runLater(() -> window.setTitle(title));
    return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
});

window.command("showcase-set-size", msg -> {
    double w = msg.get("width", Double.class);
    double h = msg.get("height", Double.class);
    Platform.runLater(() -> window.setSize(w, h));
    return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
});
```

Key points:
- `Platform.runLater(...)` posts the mutation to the main thread. The IPC handler itself runs on a virtual thread, but window operations must happen on the main thread.
- `IpcResponse.OK_JSON` is a reusable constant (`{"ok": true}`) for acknowledgment responses.

### POJO Databinding -- Full Round-Trip

The demo shows three distinct databinding patterns. No Jackson annotations are required on any of these types.

**Pattern A: Deserialize, enrich, and return the same POJO.**

JavaScript sends `{ name: "Alice", age: 30 }`. Java deserializes it into a `User` POJO, adds a computed greeting, and returns the enriched object. `IpcResponse.ok(user)` auto-serializes the POJO back to JSON, wrapping it in `{"result": {...}}`.

```java
window.command("showcase-databind-user", msg -> {
    DatabindModels.User user = msg.as(DatabindModels.User.class);
    user.setGreeting("Hello, " + user.getName() + "! You are " + user.getAge() + " years old.");
    return IpcResponse.ok(user);
});
// JS receives: { result: { name: "Alice", age: 30, greeting: "Hello, Alice! You are 30 years old." } }
```

**Pattern B: Construct and return a nested POJO entirely in Java.**

No payload needed from JavaScript. Java builds a complex object graph and the framework serializes it, including nested objects and lists.

```java
window.command("showcase-databind-order", msg -> {
    DatabindModels.User customer = new DatabindModels.User("Jane Doe", 28);
    DatabindModels.Order order = new DatabindModels.Order();
    order.setId(42);
    order.setCustomer(customer);
    order.setItems(List.of("Widget A", "Gadget B", "Thingamajig C"));
    order.setStatus("shipped");
    return IpcResponse.ok(order);
});
// JS receives: { result: { id: 42, customer: { name: "Jane Doe", age: 28 }, items: [...], status: "shipped" } }
```

**Pattern C: Deserialize a Java record, compute a result, and return a different POJO.**

Records work seamlessly -- Jackson uses the canonical constructor for deserialization and component accessors for serialization.

```java
window.command("showcase-databind-point", msg -> {
    DatabindModels.Point point = msg.as(DatabindModels.Point.class);
    double distance = Math.sqrt(point.x() * point.x() + point.y() * point.y());
    return IpcResponse.ok(new DatabindModels.PointResult(
            point.x(), point.y(), Math.round(distance * 1000.0) / 1000.0));
});
// JS sends: { x: 3, y: 4 }
// JS receives: { result: { x: 3.0, y: 4.0, distance: 5.0 } }
```

The POJO and record definitions used above:

```java
public static class User {
    private String name;
    private int age;
    private String greeting;
    public User() {}
    public User(String name, int age) { this.name = name; this.age = age; }
    // getters and setters...
}

public record Point(double x, double y) {}

public static class Order {
    private int id;
    private User customer;
    private List<String> items;
    private String status;
    // getters and setters...
}
```

### Bidirectional Messaging -- `window.on()` / `window.send()`

The messaging pattern is fire-and-forget: there is no return value. Instead, the listener processes the message and optionally sends a new message back on a different channel.

**Basic receive-and-reply:**

JavaScript sends a message on `"showcase:js-to-java"`. Java receives it, extracts the text, and pushes a confirmation back on a different channel.

```java
window.on("showcase:js-to-java", msg -> {
    String text = msg.getString("text");
    long ts = msg.getLong("ts");
    // Push confirmation back to JS on a different channel
    window.send("showcase:js-received", Map.of(
            "text", text,
            "ts", ts,
            "javaTs", System.currentTimeMillis()
    ));
});
```

JavaScript side:

```javascript
// Send to Java
__jux.send("showcase:js-to-java", { text: "Hello!", ts: Date.now() });

// Listen for the confirmation
__jux.on("showcase:js-received", (data) => {
    console.log("Java received:", data.text, "at", data.javaTs);
});
```

**Typed messaging with POJO deserialization:**

Instead of receiving a raw `Message` and extracting fields manually, you can register a typed handler that auto-deserializes the payload into a POJO. The second argument to `window.on()` is the target class.

```java
window.on("showcase:databind-user", DatabindModels.User.class, user -> {
    // 'user' is already a deserialized User POJO
    user.setName(user.getName().toUpperCase());
    user.setAge(user.getAge() + 1);
    window.send("showcase:databind-response", user);
});
```

JavaScript side:

```javascript
__jux.send("showcase:databind-user", { name: "Alice", age: 30 });

__jux.on("showcase:databind-response", (user) => {
    console.log(user.name);  // "ALICE"
    console.log(user.age);   // 31
});
```

**One-time listener (`window.once()`):**

Registers a handler that fires exactly once, then automatically removes itself. Useful for initialization signals, one-shot confirmations, or handshake protocols.

```java
window.once("showcase:once-js", msg -> {
    String text = msg.getString("text");
    window.send("showcase:once-js-received", Map.of(
            "text", text,
            "fired", true
    ));
});
// After the first message arrives, this handler is removed.
// Subsequent messages on "showcase:once-js" are silently ignored.
```

**Ping-pong pattern:**

A persistent listener that echoes back every message it receives. Useful for latency testing, heartbeats, or any ongoing bidirectional exchange.

```java
window.on("showcase:ping", msg -> {
    String text = msg.getString("text");
    long ts = msg.getLong("ts");
    window.send("showcase:pong", Map.of(
            "reply", "pong!",
            "originalTs", ts,
            "javaTs", System.currentTimeMillis()
    ));
});
```

### Pushing Events from Java to JavaScript

The `window.emit()` method sends a named event that JavaScript can listen for with `__jux.listen()`. The demo uses this to push window state changes in real time.

```java
// Push window state changes to JS whenever the state property changes
window.windowStateProperty().addListener((obs, oldState, newState) ->
        window.emit("window-state", Json.object()
                .add("state", newState.name())
                .toString()));

// Command that triggers an emit (useful when JS needs to request a push)
window.command("showcase-emit-test", msg -> {
    String data = msg.get("data", String.class);
    window.emit("showcase-pushed", Json.object()
            .add("data", data)
            .add("fromJava", true)
            .add("time", System.currentTimeMillis())
            .toString());
    return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
});
```

JavaScript side:

```javascript
__jux.listen("window-state", (payload) => {
    console.log("Window state:", payload.state);  // "NORMAL", "MAXIMIZED", etc.
});

__jux.listen("showcase-pushed", (payload) => {
    console.log("Pushed from Java:", payload.data, "at", payload.time);
});
```

### Window Control Signals

The demo registers standard window control commands using the `Signals` constants. This is the canonical pattern for custom titlebar applications where JavaScript buttons need to trigger minimize, maximize, and close.

```java
window.command(Signals.MINIMIZE, msg -> {
    window.minimize();
    return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
});
window.command(Signals.MAXIMIZE, msg -> {
    window.maximize();
    return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
});
window.command(Signals.CLOSE, msg -> {
    window.requestClose();
    return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
});
window.command(Signals.FULLSCREEN, msg -> {
    boolean enabled = msg.get("enabled", Boolean.class);
    window.setFullscreen(enabled);
    return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
});
```

### Summary of Response Styles

The demo uses two distinct response styles. Choose the one that fits your use case:

| Style | Method | When to Use |
|-------|--------|-------------|
| Auto-wrapped | `IpcResponse.ok(value)` | Returning a single value or POJO. JS receives `{ result: ... }` |
| Raw JSON | `IpcResponse.Ok.raw(json)` | Full control over the response shape (e.g., multiple top-level keys) |
| Acknowledgment | `IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString())` | Command succeeded, no meaningful return value |
| Error | `IpcResponse.error("message")` | Explicit error sent back to JS |

---

## Commands vs Messages: When to Use Which

| Use Case | Pattern | Why |
|----------|---------|-----|
| Fetch data from Java | Command | Need the response in JS |
| Submit a form | Command | Need success/error feedback |
| Log analytics | Message | No response needed |
| Push data to JS | Message (`send()`) | Java-initiated, no response |
| User navigation event | Message | No response needed |
| Authentication check | Command | Need pass/fail result |
| Real-time metrics | Message (`send()`) | Periodic push to JS |

## Reserved IPC Commands

The following command names are reserved by the framework and must not be used by application code:

| Command | Purpose |
|---------|---------|
| `__jux_ready` | Page loaded signal |
| `__jux_close` | Window close (from custom titlebar) |
| `__jux_minimize` | Window minimize (from custom titlebar) |
| `__jux_maximize` | Window maximize (from custom titlebar) |
| `__jux_fullscreen` | Toggle fullscreen |
| `__jux_dom_read_result` | DOM read result callback |
| `__jux_dom_event` | DOM event dispatch |
| `__jux_message` | Fire-and-forget message routing |
| `__jux_context_menu` | Context menu request |
| `__jux_hittest_update` | Hit test region update |
| `__jux_i18n_set_locale` | Locale change request from JS |
| `__jux_i18n_update` | Translation push from Java (message channel) |

All reserved commands use the `__jux_` prefix. Avoid this prefix for your own commands.

## Thread Safety Summary

| Operation | Thread |
|-----------|--------|
| `window.command()` registration | Any thread |
| Command handler execution | Virtual thread |
| `window.on()` / `window.once()` registration | Any thread |
| Message handler execution | Virtual thread |
| `window.send()` | Any thread |
| `window.emit()` | Any thread |

All handler executions are on virtual threads. All registration methods are thread-safe.
