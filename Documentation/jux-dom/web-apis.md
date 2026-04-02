# Web APIs

[< Back to jux-dom](README.md) | [Documentation Index](../README.md)

---

## Overview

The jux-dom module provides Java proxies for several browser web APIs, letting you interact with localStorage, the developer console, element geometry, and batched DOM writes without writing raw JavaScript. These proxies translate Java method calls into the corresponding JavaScript operations in the native webview.

The native webview is powered by [Tauri's](https://tauri.app/) `wry` and `tao` crates. Thanks to the incredible work of the Tauri team, these web APIs work reliably across Windows (WebView2), macOS (WKWebView), and Linux (WebKitGTK).

---

## LocalStorage

**Interface:** `xss.it.jux.dom.LocalStorage`

Provides persistent key-value storage scoped to the document's origin, mirroring the browser's `window.localStorage` API. All keys and values are strings. Data is persisted by the browser and survives page reloads and application restarts.

### Methods

| Method | Signature | Description |
|---|---|---|
| `getItem` | `String getItem(String key)` | Returns the value for the key, or `null` if not found. |
| `setItem` | `void setItem(String key, String value)` | Stores a value under the key. Overwrites if the key exists. |
| `removeItem` | `void removeItem(String key)` | Removes the key-value pair. No-op if the key doesn't exist. |
| `clear` | `void clear()` | Removes all key-value pairs for the current origin. |
| `length` | `int length()` | Returns the number of stored key-value pairs. |
| `key` | `String key(int index)` | Returns the key at the given zero-based index, or `null` if out of range. Order is implementation-defined. |

### Accessing LocalStorage

```java
Document doc = window.getDocument();
LocalStorage storage = doc.localStorage();
```

### Examples

```java
LocalStorage storage = doc.localStorage();

// Store user preferences
storage.setItem("theme", "dark");
storage.setItem("language", "en");
storage.setItem("sidebar-collapsed", "false");

// Retrieve a value
String theme = storage.getItem("theme"); // "dark"

// Check for a missing key
String missing = storage.getItem("nonexistent"); // null

// Count stored items
int count = storage.length(); // 3

// Iterate over all stored keys
for (int i = 0; i < storage.length(); i++) {
    String key = storage.key(i);
    String value = storage.getItem(key);
    System.out.println(key + " = " + value);
}

// Remove a single item
storage.removeItem("sidebar-collapsed");

// Clear everything
storage.clear();
System.out.println(storage.length()); // 0
```

### Practical Use Cases

```java
// Save and restore application state
public void saveState(LocalStorage storage) {
    storage.setItem("last-page", "settings");
    storage.setItem("scroll-position", "450");
    storage.setItem("last-visit", String.valueOf(System.currentTimeMillis()));
}

public void restoreState(LocalStorage storage, Document doc) {
    String lastPage = storage.getItem("last-page");
    if (lastPage != null) {
        navigateTo(lastPage);
    }

    String scrollPos = storage.getItem("scroll-position");
    if (scrollPos != null) {
        doc.executeScript("window.scrollTo(0, " + scrollPos + ")");
    }
}

// Store JSON data as a string
public void saveUserPrefs(LocalStorage storage, Map<String, String> prefs) {
    // Convert to a simple JSON string for storage
    StringBuilder json = new StringBuilder("{");
    prefs.forEach((k, v) -> {
        if (json.length() > 1) json.append(",");
        json.append("\"").append(k).append("\":\"").append(v).append("\"");
    });
    json.append("}");
    storage.setItem("user-prefs", json.toString());
}
```

---

## Console

**Interface:** `xss.it.jux.dom.Console`

Provides a proxy for the browser's developer console, allowing Java code to emit log messages, warnings, errors, and use grouping and timing utilities. Output is visible in the browser DevTools panel (open with `window.openDevTools()`).

### Methods

| Method | Signature | Description |
|---|---|---|
| `log` | `void log(Object... args)` | Logs at the default level. |
| `warn` | `void warn(Object... args)` | Logs at the warning level. |
| `error` | `void error(Object... args)` | Logs at the error level. |
| `info` | `void info(Object... args)` | Logs at the informational level. |
| `debug` | `void debug(Object... args)` | Logs at the debug level. |
| `clear` | `void clear()` | Clears the console output. |
| `table` | `void table(Object data)` | Displays data as a table. |
| `time` | `void time(String label)` | Starts a named timer. |
| `timeEnd` | `void timeEnd(String label)` | Stops the named timer and prints elapsed time. |
| `group` | `void group(String label)` | Creates an indented group in the console. |
| `groupEnd` | `void groupEnd()` | Exits the current group. |

### Accessing Console

```java
Document doc = window.getDocument();
Console console = doc.console();
```

### Examples

```java
Console console = doc.console();

// Basic logging at different levels
console.log("Application started");
console.info("Loading configuration...");
console.warn("Cache is 90% full");
console.error("Failed to connect to database");
console.debug("Query took 42ms");

// Log multiple values
console.log("User:", "alice", "Role:", "admin");

// Clear the console
console.clear();

// Display structured data as a table
console.table(Map.of(
    "name", "Alice",
    "email", "alice@example.com",
    "role", "admin"
));
```

### Timing Operations

```java
Console console = doc.console();

// Measure how long an operation takes
console.time("data-load");

// ... perform the operation ...
loadDataFromDatabase();

console.timeEnd("data-load");
// Output in DevTools: "data-load: 142.5ms"

// Multiple independent timers
console.time("render");
console.time("layout");

performLayout();
console.timeEnd("layout"); // "layout: 12ms"

performRender();
console.timeEnd("render"); // "render: 45ms"
```

### Grouping Output

```java
Console console = doc.console();

console.group("Application Startup");
console.log("Loading native library...");
console.log("Initializing window...");

    console.group("Configuration");
    console.log("Theme: dark");
    console.log("Language: en");
    console.groupEnd(); // exits "Configuration" group

console.log("Startup complete");
console.groupEnd(); // exits "Application Startup" group
```

The output in DevTools appears as a collapsible, indented tree:

```
> Application Startup
    Loading native library...
    Initializing window...
    > Configuration
        Theme: dark
        Language: en
    Startup complete
```

### Debugging with Console

```java
// Use the console for development-time debugging
public void handleCommand(Document doc, String command, Map<String, Object> data) {
    Console console = doc.console();

    console.group("IPC Command: " + command);
    console.log("Data:", data.toString());
    console.time("command-" + command);

    try {
        processCommand(command, data);
        console.log("Command completed successfully");
    } catch (Exception e) {
        console.error("Command failed:", e.getMessage());
    } finally {
        console.timeEnd("command-" + command);
        console.groupEnd();
    }
}
```

---

## DomRect

**Record:** `xss.it.jux.dom.DomRect`

An immutable record representing the bounding rectangle of a DOM element, equivalent to the browser's `DOMRect`. Describes an element's position and dimensions relative to the viewport.

### Fields

| Field | Type | Description |
|---|---|---|
| `x` | `double` | The x-coordinate of the rectangle's origin. |
| `y` | `double` | The y-coordinate of the rectangle's origin. |
| `width` | `double` | The width of the rectangle. |
| `height` | `double` | The height of the rectangle. |
| `top` | `double` | The top edge coordinate. |
| `right` | `double` | The right edge coordinate. |
| `bottom` | `double` | The bottom edge coordinate. |
| `left` | `double` | The left edge coordinate. |

### Methods

| Method | Signature | Description |
|---|---|---|
| `isEmpty` | `boolean isEmpty()` | Returns `true` if both width and height are zero. |
| `contains` | `boolean contains(double px, double py)` | Returns `true` if the point lies inside the rectangle. |
| `centerX` | `double centerX()` | Returns the horizontal center (`x + width / 2`). |
| `centerY` | `double centerY()` | Returns the vertical center (`y + height / 2`). |

### Constants

| Constant | Description |
|---|---|
| `DomRect.ZERO` | A zero-sized rectangle at the origin. Suitable as a default value. |

### Examples

```java
// Get an element's bounding rectangle
DomRect rect = doc.byId("popup-anchor").getBoundingRect();

System.out.println("Position: " + rect.x() + ", " + rect.y());
System.out.println("Size: " + rect.width() + " x " + rect.height());
System.out.println("Edges: top=" + rect.top() + " right=" + rect.right()
    + " bottom=" + rect.bottom() + " left=" + rect.left());
System.out.println("Center: " + rect.centerX() + ", " + rect.centerY());

// Check if a point is inside the element
boolean isInside = rect.contains(200.0, 150.0);

// Check if the element has size (is visible and laid out)
if (!rect.isEmpty()) {
    System.out.println("Element is rendered with dimensions");
}

// Position a popup relative to an anchor element
DomRect anchorRect = doc.byId("menu-button").getBoundingRect();
doc.byId("dropdown-menu")
   .setStyle("left", anchorRect.left() + "px")
   .setStyle("top", anchorRect.bottom() + "px")
   .setVisible(true);

// Use the ZERO constant as a default
DomRect fallback = DomRect.ZERO;
System.out.println(fallback.isEmpty()); // true
System.out.println(fallback.contains(0, 0)); // true (0,0 is within 0..0 range)
```

### Overlap Detection

```java
// Check if two elements overlap
DomRect a = doc.byId("element-a").getBoundingRect();
DomRect b = doc.byId("element-b").getBoundingRect();

boolean overlaps = a.left() < b.right()
                && a.right() > b.left()
                && a.top() < b.bottom()
                && a.bottom() > b.top();

if (overlaps) {
    System.out.println("Elements overlap!");
}
```

---

## DomTransaction

**Interface:** `xss.it.jux.dom.DomTransaction`

A batched DOM-write context that queues mutations and applies them in a single flush. This reduces the number of round-trips to the browser engine, which is important when updating many elements at once.

### Methods

| Method | Signature | Description |
|---|---|---|
| `element` | `Element element(String selector)` | Returns an `Element` proxy for the given CSS selector. Mutations on this proxy are queued in the transaction. |
| `byId` | `Element byId(String id)` | Returns an `Element` proxy for the given element ID. Mutations are queued. |
| `flush` | `void flush()` | Sends all queued mutations to the browser in a single batch. The transaction should not be reused after this. |
| `pendingCount` | `int pendingCount()` | Returns the number of mutations currently queued. |

### How Transactions Work

When you call `tx.element(selector)` or `tx.byId(id)`, you get back a **transactional element proxy** (`TransactionalElement`). This proxy looks and feels like a normal `Element`, but it behaves differently:

- **Write operations** (e.g., `setInnerText()`, `addClass()`, `setStyle()`, `setVisible()`) are **queued** in the transaction, not executed immediately.
- **Read operations** (e.g., `getInnerText()`, `hasClass()`, `getStyle()`, `isVisible()`) are **executed immediately** against the live DOM, because they need current values.
- **Event handler registration** is **executed immediately**, since the JavaScript listener must be installed in the webview right away.

This means you can freely mix reads and writes in a transaction -- reads always return the latest live value, while writes accumulate until `flush()`.

### Basic Usage

```java
Document doc = window.getDocument();

// Create a transaction
DomTransaction tx = doc.transaction();

// Queue mutations -- nothing happens in the browser yet
tx.byId("title").setInnerText("Updated Title");
tx.byId("subtitle").addClass("highlight");
tx.element(".status").setStyle("color", "green");
tx.element("#loading").setVisible(false);

// Reads still work immediately
int count = tx.element(".item").count(); // live DOM query

// Check how many mutations are pending
System.out.println("Pending: " + tx.pendingCount()); // 4

// Flush -- all mutations applied in a single round-trip
tx.flush();
```

### When to Use Transactions

Transactions are most useful when you need to update many elements at once. Without a transaction, each mutation is a separate call to the browser engine. With a transaction, all mutations are concatenated and sent as a single JavaScript evaluation.

```java
// Without transaction: 100 separate round-trips
for (int i = 0; i < 100; i++) {
    doc.byId("cell-" + i).setInnerText("Value " + i);
}

// With transaction: 1 round-trip
DomTransaction tx = doc.transaction();
for (int i = 0; i < 100; i++) {
    tx.byId("cell-" + i).setInnerText("Value " + i);
}
tx.flush(); // All 100 updates applied at once
```

### Practical Example: Updating a Data Table

```java
private void updateTable(Document doc, List<Map<String, String>> rows) {
    DomTransaction tx = doc.transaction();

    for (int i = 0; i < rows.size(); i++) {
        Map<String, String> row = rows.get(i);
        String prefix = "row-" + i;

        tx.byId(prefix + "-name").setInnerText(row.get("name"));
        tx.byId(prefix + "-email").setInnerText(row.get("email"));
        tx.byId(prefix + "-status").setInnerText(row.get("status"));

        // Highlight active rows
        if ("active".equals(row.get("status"))) {
            tx.byId(prefix).addClass("active-row");
        } else {
            tx.byId(prefix).removeClass("active-row");
        }
    }

    // Update the footer
    tx.byId("row-count").setInnerText(rows.size() + " rows");
    tx.byId("last-refresh").setInnerText("Updated just now");

    System.out.println("Flushing " + tx.pendingCount() + " mutations");
    tx.flush();
}
```

### Transaction with Mixed Operations

```java
DomTransaction tx = doc.transaction();

// Different types of mutations can be mixed
tx.byId("header").setInnerText("Dashboard");         // content
tx.byId("header").addClass("page-header");            // class
tx.element(".sidebar").setStyle("width", "250px");    // style
tx.byId("notification-badge").setVisible(true);       // visibility
tx.element(".old-alert").setVisible(false);            // hide
tx.byId("footer").setAttribute("data-version", "2"); // attribute

tx.flush();
```

---

## Complete Example: Using All Web APIs Together

```java
public class WebApiDemoApp extends Application<Window> {

    @Override
    public void start(Window window) {
        window.setTitle("Web APIs Demo");
        window.setSize(900, 700);
        window.setDevToolsEnabled(true); // Enable DevTools to see console output

        window.documentProperty().addListener((obs, oldDoc, newDoc) -> {
            if (newDoc != null) {
                initializeApp(newDoc);
            }
        });

        window.show();
    }

    private void initializeApp(Document doc) {
        Console console = doc.console();
        LocalStorage storage = doc.localStorage();

        // Start timing the initialization
        console.time("init");
        console.group("App Initialization");

        // Restore saved state from localStorage
        String savedTheme = storage.getItem("theme");
        if (savedTheme != null) {
            console.info("Restoring saved theme: " + savedTheme);
            doc.select("body").addClass("theme-" + savedTheme);
        } else {
            console.info("No saved theme, using default");
            storage.setItem("theme", "light");
        }

        // Track visit count
        String visitCountStr = storage.getItem("visit-count");
        int visitCount = visitCountStr != null ? Integer.parseInt(visitCountStr) : 0;
        visitCount++;
        storage.setItem("visit-count", String.valueOf(visitCount));
        console.log("Visit #" + visitCount);

        // Batch-update the UI with a transaction
        DomTransaction tx = doc.transaction();
        tx.byId("visit-counter").setInnerText("Visit #" + visitCount);
        tx.byId("theme-indicator").setInnerText("Theme: " + storage.getItem("theme"));
        tx.byId("storage-count").setInnerText(storage.length() + " items stored");
        tx.flush();

        // Log element geometry
        DomRect headerRect = doc.byId("header").getBoundingRect();
        console.log("Header bounds: "
            + headerRect.width() + "x" + headerRect.height()
            + " at (" + headerRect.x() + ", " + headerRect.y() + ")");

        // Set up theme toggle
        doc.byId("toggle-theme").addEventHandler(
            xss.it.jux.dom.event.MouseEvent.CLICK, event -> {
                String current = storage.getItem("theme");
                String next = "light".equals(current) ? "dark" : "light";
                storage.setItem("theme", next);

                doc.select("body").removeClass("theme-" + current);
                doc.select("body").addClass("theme-" + next);
                doc.byId("theme-indicator").setInnerText("Theme: " + next);

                console.log("Theme switched to: " + next);
            }
        );

        console.groupEnd();
        console.timeEnd("init");
    }

    public static void main(String[] args) {
        launch(WebApiDemoApp.class, args);
    }
}
```
