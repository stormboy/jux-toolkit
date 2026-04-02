# jux-dom -- DOM Manipulation from Java

[< Back to Documentation Index](../README.md)

---

## Overview

The `jux-dom` module provides a rich DOM manipulation API that lets Java code interact with HTML elements in the webview as naturally as JavaScript does in the browser. It mirrors the browser's DOM with typed element interfaces, a JavaFX-style event system, a component abstraction for building reusable UI pieces, and proxied access to web APIs like `localStorage` and the browser `console`.

Under the hood, all DOM operations flow through the native webview powered by [Tauri's](https://tauri.app/) outstanding `wry` and `tao` crates. The Tauri team has built some of the best open-source infrastructure for native webview integration, and Jux Toolkit builds directly on top of their work to bring that power to Java developers.

`jux-dom` never calls native code directly. Instead, it delegates to `jux-ui` for all webview communication, keeping the module focused on the DOM abstraction layer.

---

## Key Capabilities

- **Selector-based element access** -- `document.getElementById()`, `document.querySelector()`, `document.select()` with CSS selectors
- **Fluent element API** -- chain attribute, class, style, and content operations: `element.addClass("active").setStyle("color", "red").setInnerText("Hello")`
- **Convenience builders** -- concise shorthand methods: `element.className("card", "shadow").text("Hello").attr("data-id", "42")`
- **Typed event convenience methods** -- `onClick()`, `onKeyDown()`, `onInput()`, `onScroll()`, `onDragStart()`, and more
- **String-based event registration** -- jQuery-style `element.on("click", handler)` for quick event wiring
- **HTML builder pattern** -- `document.create("div")` builds detached element trees in memory with deferred event binding
- **Typed element interfaces** -- `Input`, `Image`, `Form`, `Anchor`, `Select`, `Video`, `Canvas` with element-specific methods
- **Children API** -- `addChild()`, `removeChild()`, `getChildren()` with `ObservableList` that auto-syncs to the DOM
- **JavaFX-style events** -- type-safe `EventType` hierarchy with `MouseEvent`, `KeyEvent`, `InputEvent`, `FocusEvent`, `ScrollEvent`, `DragEvent`
- **Component system** -- `JuxComponent` abstract class with lifecycle hooks (`onMount`, `onUnmount`) and HTML template loading
- **Web API proxies** -- `LocalStorage` and `Console` accessible from Java
- **Batched writes** -- `DomTransaction` queues multiple mutations and flushes them in a single round-trip
- **Live element creation** -- `document.createElement("div")` creates live detached elements in the webview
- **Detached element creation** -- `document.create("div")` creates lightweight in-memory elements with full fluent API

---

## Quick Example

```java
public class MyApp extends Application<Window> {

    @Override
    public void start(Window window) {
        window.setTitle("DOM Demo");
        window.setSize(800, 600);

        // Listen for document ready
        window.documentProperty().addListener((obs, oldDoc, newDoc) -> {
            if (newDoc != null) {
                setupUI(newDoc);
            }
        });

        window.show();
    }

    private void setupUI(Document doc) {
        // Select and modify elements
        doc.byId("greeting").setInnerText("Hello from Java!");

        // Fluent chaining
        doc.querySelector(".card")
           .addClass("highlighted")
           .setStyle("border", "2px solid blue")
           .setVisible(true);

        // Typed element access
        Input nameField = doc.byId("name-input").as(Input.class);
        nameField.setPlaceholder("Enter your name");

        // Typed event convenience method
        doc.byId("submit-btn").onClick(event -> {
            String name = nameField.getValue();
            doc.byId("output").setInnerText("Hello, " + name + "!");
        });

        // Build a complex UI tree with the HTML builder
        Element card = doc.create("div").className("card", "shadow").children(
            doc.create("h2").text("User Profile"),
            doc.create("p").text("Welcome back!"),
            doc.create("button")
                .className("btn", "btn-primary")
                .text("Edit Profile")
                .onClick(e -> editProfile())
        );
        doc.byId("content").setInnerHtml(card);
    }
}
```

---

## Two-Path Element Creation

jux-dom provides two distinct ways to create DOM elements, each optimized for different use cases:

### Live Elements -- `document.createElement()`

Creates a real DOM element in the webview immediately. Every operation (setAttribute, addClass, etc.) triggers an IPC call to the browser. Best for when you need to interact with the live DOM immediately.

```java
Element div = doc.createElement("div");
div.addClass("active");         // IPC call to webview
String cls = div.getClassName(); // IPC call to webview
doc.byId("app").addChild(div);  // IPC call to webview
```

### Detached Elements -- `document.create()`

Creates a lightweight, in-memory element that is **not** attached to the DOM. All operations are local -- no IPC calls until the element is injected. Best for building complex UI trees efficiently.

```java
Element card = doc.create("div")     // in-memory only
    .className("card", "shadow")     // local operation
    .children(                       // local operation
        doc.create("h2").text("Title"),
        doc.create("p").text("Content")
    );
doc.byId("app").setInnerHtml(card);  // single IPC call serializes + injects
```

Events registered on detached elements are **deferred** -- they are stored in memory and applied automatically after the HTML is injected into the live DOM. This means you can build interactive trees declaratively and the event wiring happens transparently.

---

## Package Layout

| Package | Visibility | Contents |
|---|---|---|
| `xss.it.jux.dom` | **Public** | `Document`, `Element`, `Input`, `Image`, `Form`, `Anchor`, `Select`, `Video`, `Canvas`, `LocalStorage`, `Console`, `DomRect`, `DomTransaction` |
| `xss.it.jux.dom.event` | **Public** | `Event`, `EventType`, `EventHandler`, `EventRegistration`, `DomEvent`, `MouseEvent`, `KeyEvent`, `InputEvent`, `FocusEvent`, `ScrollEvent`, `DragEvent` |
| `xss.it.jux.dom.component` | **Public** | `JuxComponent` abstract base class |
| `com.xss.it.jux.dom` | **Private** | `DocumentImpl`, `ElementImpl`, `NthElement`, `TransactionalElement`, `DomReadBroker`, `DomWriteQueue`, `DomEventDispatcher`, `ListenerRegistry`, `JsExprBuilder`, `JsString`, `DomFactory` |
| `com.xss.it.jux.dom.html` | **Private** | `HtmlElement`, `HtmlText`, `HtmlRaw`, `HtmlSerializer`, `HtmlContentResult`, `DeferredEventBinding` |

---

## Module Dependencies

```
jux-dom
  |
  +-- jux-core (api)       Platform detection, @Component annotation, exceptions
  |
  +-- jux-base (transitive) Observable properties and collections
```

`jux-dom` depends on `jux-core` for the `@Component` annotation and shared exception types, and on `jux-base` for `ObservableList` (used by `Element.getChildren()`). It does **not** depend on `jux-ui` -- native access goes the other direction, with `jux-ui` importing `jux-dom` and wiring up the implementations.

---

## Documentation

| Document | Description |
|---|---|
| [Document API](document.md) | The `Document` interface -- element selection, script execution, page properties, element creation, HTML builder |
| [Element Hierarchy](elements.md) | Base `Element` interface, convenience builders, typed event methods, and typed element interfaces (`Input`, `Image`, `Form`, etc.) |
| [Event System](events.md) | JavaFX-style event types, handlers, filters, and the full event type hierarchy |
| [Component System](components.md) | `JuxComponent` lifecycle, HTML templates, and `@Component` annotation |
| [Web APIs](web-apis.md) | `LocalStorage`, `Console`, `DomRect`, and `DomTransaction` |

---

## Module Declaration

```java
module xss.it.jux.dom {
    requires transitive xss.it.jux.base;
    requires transitive xss.it.jux.core;

    exports xss.it.jux.dom;
    exports xss.it.jux.dom.event;
    exports xss.it.jux.dom.component;

    // Qualified exports -- DOM implementation shared with jux-ui
    exports com.xss.it.jux.dom to xss.it.jux.ui;
    exports com.xss.it.jux.dom.html to xss.it.jux.ui;
}
```
