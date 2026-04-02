# Document API

[< Back to jux-dom](README.md) | [Documentation Index](../README.md)

---

## Overview

The `Document` interface (`xss.it.jux.dom.Document`) is the root proxy for the browser's `document` object. It provides the primary entry points for selecting elements, executing JavaScript, reading and writing page properties, accessing web APIs (`LocalStorage`, `Console`), batching DOM writes via `DomTransaction`, creating new elements (both live and detached), and mounting `JuxComponent` instances.

Every `Window` in Jux Toolkit exposes a `Document` through its `documentProperty()`. The document becomes available once the webview has loaded its content. All DOM operations flow through the native webview powered by [Tauri's](https://tauri.app/) `wry` crate -- one of the best webview libraries in the open-source ecosystem.

---

## Accessing the Document

The `Document` is obtained from a `Window` instance. Since it may not be available immediately (the page needs to load first), you can either check for it directly or listen for changes via the observable property.

### Direct Access

```java
@Override
public void start(Window window) {
    window.setTitle("My App");
    window.setSize(800, 600);
    window.show();

    // May be null if the page hasn't loaded yet
    Document doc = window.getDocument();
    if (doc != null) {
        doc.byId("app").setInnerText("Ready!");
    }
}
```

### Listening for Document Ready

```java
@Override
public void start(Window window) {
    window.setTitle("My App");
    window.setSize(800, 600);

    // React when the document becomes available
    window.documentProperty().addListener((obs, oldDoc, newDoc) -> {
        if (newDoc != null) {
            initializeUI(newDoc);
        }
    });

    window.show();
}

private void initializeUI(Document doc) {
    doc.byId("status").setInnerText("Document loaded!");
}
```

---

## Element Selection

`Document` provides several methods for finding elements in the DOM, mirroring the browser's native selection APIs.

### Methods

| Method | Signature | Description |
|---|---|---|
| `select` | `Element select(String selector)` | Selects all elements matching a CSS selector. Returns an `Element` representing the matched set. |
| `getElementById` | `Element getElementById(String id)` | Returns the element with the specified `id` attribute. |
| `byId` | `default Element byId(String id)` | Convenience alias for `getElementById()`. |
| `querySelector` | `Element querySelector(String selector)` | Returns the first element matching the CSS selector. |

### Examples

```java
Document doc = window.getDocument();

// Select by ID (two equivalent ways)
Element header = doc.getElementById("page-header");
Element header2 = doc.byId("page-header");

// Select by CSS selector -- returns first match
Element firstButton = doc.querySelector("button.primary");

// Select all matching elements -- returns a set you can iterate
Element allCards = doc.select(".card");
allCards.forEach(card -> {
    card.addClass("loaded");
});

// Count matches
int buttonCount = doc.select("button").count();

// Access the nth match
Element thirdItem = doc.select(".list-item").nth(2); // zero-based
```

---

## JavaScript Execution

`Document` provides three methods for executing JavaScript in the webview. These are useful for operations that don't have a dedicated API, or for calling existing JavaScript functions.

### Methods

| Method | Signature | Description |
|---|---|---|
| `executeScript` | `void executeScript(String js)` | Executes JavaScript without waiting for a result. Fire-and-forget. |
| `evaluateScript` (sync) | `String evaluateScript(String js)` | Evaluates JavaScript and blocks until the result is available. Returns the result as a string. |
| `evaluateScript` (async) | `void evaluateScript(String js, Consumer<String> callback)` | Evaluates JavaScript asynchronously and delivers the result to a callback. |

### Examples

```java
Document doc = window.getDocument();

// Fire-and-forget -- no return value needed
doc.executeScript("document.body.classList.add('dark-mode')");

// Synchronous evaluation -- blocks until result is ready
String title = doc.evaluateScript("document.title");
System.out.println("Page title: " + title);

String count = doc.evaluateScript("document.querySelectorAll('.item').length.toString()");
System.out.println("Item count: " + count);

// Asynchronous evaluation -- result delivered to callback
doc.evaluateScript("navigator.userAgent", userAgent -> {
    System.out.println("User agent: " + userAgent);
});

// Execute a multi-line script
doc.executeScript("""
    const el = document.getElementById('counter');
    let count = parseInt(el.textContent) || 0;
    el.textContent = (count + 1).toString();
    """);
```

**Threading note:** The synchronous `evaluateScript` variant parks the calling virtual thread until the browser returns the result. Never call it from the OS main thread -- always use it from a virtual thread (IPC command handlers and event handlers already run on virtual threads).

---

## Page Properties

### Methods

| Method | Signature | Description |
|---|---|---|
| `getHtml` | `String getHtml()` | Returns the full HTML source of the document (`document.documentElement.outerHTML`). |
| `getTitle` | `String getTitle()` | Returns the document's title. |
| `setTitle` | `void setTitle(String title)` | Sets the document's title. |

### Examples

```java
Document doc = window.getDocument();

// Read the page title
String title = doc.getTitle();
System.out.println("Current title: " + title);

// Change the page title
doc.setTitle("My App - Settings");

// Get the full page HTML (useful for debugging or serialization)
String fullHtml = doc.getHtml();
System.out.println("Page HTML length: " + fullHtml.length());
```

---

## Element Creation

`Document` provides two distinct element creation methods, each optimized for different use cases.

### Live Element Creation -- `createElement()`

Creates a new **live** DOM element in the webview immediately. The element is detached (not yet in the document tree) but exists in the browser. Every operation triggers an IPC call to the webview.

| Method | Signature | Description |
|---|---|---|
| `createElement` | `Element createElement(String tagName)` | Creates a new live detached element with the given HTML tag name. Each created element is assigned a unique `data-jux-id` attribute for tracking. |

```java
Document doc = window.getDocument();

// Create a simple element
Element paragraph = doc.createElement("p");
paragraph.setInnerText("This paragraph was created from Java.");
doc.byId("content").addChild(paragraph);

// Create and configure with fluent chaining
Element button = doc.createElement("button");
button.setId("dynamic-btn")
      .addClass("btn")
      .addClass("btn-primary")
      .setInnerText("Click Me")
      .setAttribute("type", "button");
doc.byId("toolbar").addChild(button);

// Create a complex structure
Element card = doc.createElement("div");
card.addClass("card");

Element cardHeader = doc.createElement("h3");
cardHeader.addClass("card-title").setInnerText("New Card");

Element cardBody = doc.createElement("p");
cardBody.addClass("card-body").setInnerText("Card content goes here.");

card.addChildren(cardHeader, cardBody);
doc.byId("card-list").addChild(card);
```

### Detached Element Creation -- `create()` (HTML Builder)

Creates a new **in-memory** element that does not exist in the webview until injected. All operations are local -- no IPC calls until the element is inserted into the live DOM. This is the preferred approach for building complex UI trees.

| Method | Signature | Description |
|---|---|---|
| `create` | `Element create(String tagName)` | Creates a new detached, in-memory element builder. Supports the full `Element` fluent API. Events are deferred and applied after injection. |

```java
Document doc = window.getDocument();

// Simple element with convenience methods
Element greeting = doc.create("h1").text("Hello!").className("title");

// Card with nested structure and events
Element card = doc.create("div").className("card", "shadow").children(
    doc.create("h2").text("User Profile"),
    doc.create("p").text("Welcome back!"),
    doc.create("button").text("Edit").onClick(e -> editProfile())
);

// Inject into live DOM (single IPC call)
doc.byId("content").setInnerHtml(card);
```

#### Building Complex Forms

```java
Element loginForm = doc.create("form").className("login-form", "card")
    .style("max-width", "400px")
    .children(
        doc.create("h2").className("form-title").text("Sign In"),

        doc.create("div").className("form-group").children(
            doc.create("label").attr("for", "email").text("Email:"),
            doc.create("input").id("email")
                .attr("type", "email")
                .className("form-control")
                .attr("placeholder", "Enter email")
                .boolAttr("required")
                .onInput(e -> validateEmail())
        ),

        doc.create("div").className("form-group").children(
            doc.create("label").attr("for", "password").text("Password:"),
            doc.create("input").id("password")
                .attr("type", "password")
                .className("form-control")
                .boolAttr("required")
        ),

        doc.create("button")
            .className("btn", "btn-primary")
            .attr("type", "submit")
            .text("Sign In")
            .onClick(e -> submitForm())
    );

doc.byId("login-container").setInnerHtml(loginForm);
```

#### Building Tables from Data

```java
Element table = doc.create("table").className("data-table").children(
    doc.create("thead").children(
        doc.create("tr").children(
            doc.create("th").text("Name"),
            doc.create("th").text("Email"),
            doc.create("th").text("Role")
        )
    ),
    doc.create("tbody").children(
        users.stream().map(user ->
            doc.create("tr").children(
                doc.create("td").text(user.name()),
                doc.create("td").text(user.email()),
                doc.create("td").text(user.role())
            )
        ).toArray(Element[]::new)
    )
);

doc.byId("table-container").setInnerHtml(table);
```

#### Accessibility Attributes

```java
Element progressBar = doc.create("div")
    .className("progress-bar")
    .role("progressbar")
    .aria("valuenow", "75")
    .aria("valuemin", "0")
    .aria("valuemax", "100")
    .tabIndex(0)
    .title("75% complete")
    .children(
        doc.create("div")
            .className("progress-fill")
            .style("width", "75%")
    );
```

### When to Use Which

| Use Case | Method | Why |
|---|---|---|
| Simple element to add to DOM | `createElement()` | Straightforward, immediate feedback |
| Complex nested UI trees | `create()` | Efficient single injection, declarative syntax |
| Data-driven lists/tables | `create()` | Build entire structure, inject once |
| Elements with many event handlers | `create()` | Events deferred, cleaner code |
| Elements needing live DOM queries | `createElement()` | `find()`, `nth()`, `getBoundingRect()` work immediately |
| Interactive forms | `create()` | Combine structure + events declaratively |

### Injecting Detached Elements

Detached elements (from `create()`) can be injected into the live DOM using any of these `Element` methods:

| Method | Signature | Description |
|---|---|---|
| `setInnerHtml(Element)` | `Element setInnerHtml(Element node)` | Replaces the element's content with the serialized node tree. |
| `appendHtml(Element)` | `Element appendHtml(Element node)` | Appends the node tree as the last child. |
| `prependHtml(Element)` | `Element prependHtml(Element node)` | Prepends the node tree as the first child. |
| `insertBefore(Element)` | `Element insertBefore(Element node)` | Inserts the node tree before this element. |
| `insertAfter(Element)` | `Element insertAfter(Element node)` | Inserts the node tree after this element. |

When a detached element tree is injected, the HTML is serialized and any deferred event handlers are automatically applied to the corresponding live DOM elements.

---

## Web API Access

`Document` provides proxy access to browser web APIs.

### Methods

| Method | Signature | Description |
|---|---|---|
| `localStorage` | `LocalStorage localStorage()` | Returns the `LocalStorage` proxy for persistent key-value storage. |
| `console` | `Console console()` | Returns the `Console` proxy for browser developer console output. |

### Examples

```java
Document doc = window.getDocument();

// Store and retrieve data
doc.localStorage().setItem("username", "alice");
String username = doc.localStorage().getItem("username"); // "alice"

// Log to the browser console (visible in DevTools)
doc.console().log("Application initialized");
doc.console().warn("Low memory");
doc.console().error("Failed to load resource");
```

For full details on these APIs, see the [Web APIs documentation](web-apis.md).

---

## DOM Transactions

Transactions batch multiple DOM mutations into a single flush, reducing the number of round-trips to the browser engine. This is particularly useful when updating many elements at once.

### Method

| Method | Signature | Description |
|---|---|---|
| `transaction` | `DomTransaction transaction()` | Creates a new `DomTransaction` for batching DOM writes. |

### Example

```java
Document doc = window.getDocument();

// Without a transaction, each call is a separate round-trip
// With a transaction, all writes are flushed at once
DomTransaction tx = doc.transaction();

tx.byId("title").setInnerText("Updated Title");
tx.byId("subtitle").addClass("active");
tx.element(".status-indicator").setStyle("background-color", "green");
tx.element(".loading-spinner").setVisible(false);

System.out.println("Pending mutations: " + tx.pendingCount()); // 4

tx.flush(); // All four mutations applied in a single batch
```

For more details, see the [Web APIs documentation](web-apis.md#domtransaction).

---

## Component Mounting

`Document` supports mounting and unmounting `JuxComponent` instances into container elements. This is the primary mechanism for building page-based or section-based UIs where different components are swapped in and out of container regions.

### Methods

| Method | Signature | Description |
|---|---|---|
| `setContent` | `void setContent(String containerId, JuxComponent component)` | Mounts a component into the container element with the given ID. If another component is currently mounted there, it is automatically unmounted first. |
| `clearContent` | `void clearContent(String containerId)` | Removes any component mounted in the container and clears its content. |

### Examples

```java
Document doc = window.getDocument();

// Mount a component into a container
doc.setContent("main-area", new DashboardPage());
doc.setContent("sidebar", new NavigationSidebar());

// Swap content -- the previous component is automatically unmounted
doc.setContent("main-area", new SettingsPage());

// Clear a container entirely
doc.clearContent("sidebar");
```

For full details on writing components, see the [Component System documentation](components.md).

---

## Complete Example

```java
public class DocumentDemoApp extends Application<Window> {

    @Override
    public void start(Window window) {
        window.setTitle("Document API Demo");
        window.setSize(900, 700);

        window.documentProperty().addListener((obs, oldDoc, newDoc) -> {
            if (newDoc != null) {
                buildUI(newDoc);
            }
        });

        window.show();
    }

    private void buildUI(Document doc) {
        // Set page title
        doc.setTitle("Document API Demo - Ready");

        // Build a dynamic banner using the HTML builder
        Element banner = doc.create("div")
            .id("banner")
            .className("alert", "alert-info")
            .children(
                doc.create("strong").text("Welcome!"),
                doc.create("span").text(" This UI was built from Java.")
            );
        doc.byId("app").setInnerHtml(banner);

        // Batch updates with a transaction
        DomTransaction tx = doc.transaction();
        tx.byId("nav-home").addClass("active");
        tx.byId("nav-settings").removeClass("active");
        tx.byId("footer-year").setInnerText("2026");
        tx.flush();

        // Store user preference
        doc.localStorage().setItem("theme", "dark");

        // Log initialization
        doc.console().log("Application initialized successfully");
        doc.console().time("render");

        // Select and modify elements
        doc.select(".card").forEach(card -> {
            card.addClass("fade-in");
        });

        doc.console().timeEnd("render");

        // Build a search bar with the HTML builder
        Element searchBar = doc.create("div").className("search-bar").children(
            doc.create("input")
                .id("search-input")
                .attr("type", "text")
                .attr("placeholder", "Search...")
                .className("form-control")
                .onKeyDown(event -> {
                    if ("Enter".equals(event.getKey())) {
                        Input input = doc.byId("search-input").as(Input.class);
                        String query = input.getValue();
                        doc.byId("results").setInnerText("Searching for: " + query);
                    }
                }),
            doc.create("button")
                .className("btn", "btn-primary")
                .text("Search")
                .onClick(e -> {
                    Input input = doc.byId("search-input").as(Input.class);
                    doc.byId("results").setInnerText("Searching for: " + input.getValue());
                })
        );
        doc.byId("search-container").setInnerHtml(searchBar);
    }

    public static void main(String[] args) {
        launch(DocumentDemoApp.class, args);
    }
}
```
