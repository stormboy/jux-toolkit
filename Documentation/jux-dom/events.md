# Event System

[< Back to jux-dom](README.md) | [Documentation Index](../README.md)

---

## Overview

The jux-dom event system provides JavaFX-style type-safe event handling for DOM interactions. It uses a hierarchical `EventType` system where handlers registered for a parent type automatically receive events of any child type. Events support both capturing (filters) and bubbling (handlers) phases, and can be consumed to stop propagation.

All event infrastructure lives in `xss.it.jux.dom.event`. The system bridges browser DOM events to Java through the native webview layer powered by [Tauri's](https://tauri.app/) `wry` and `tao` crates -- an outstanding foundation that makes cross-platform event delivery reliable and performant.

---

## Event Infrastructure

### Event -- Abstract Base Class

`xss.it.jux.dom.event.Event` is the root of all events in the system. Every event carries an `EventType` identifying it within the hierarchy, a `source` object that originated it, and a consumed flag.

| Method | Signature | Description |
|---|---|---|
| `getEventType` | `EventType<? extends Event> getEventType()` | Returns the type of this event. |
| `getSource` | `Object getSource()` | Returns the object that originated this event. |
| `consume` | `void consume()` | Marks this event as consumed, stopping further propagation. |
| `isConsumed` | `boolean isConsumed()` | Returns `true` if the event has been consumed. |

**Static field:**

- `Event.ROOT` -- the root `EventType<Event>` at the top of the hierarchy. All other event types descend from it.

### EventType -- Type-Safe Event Hierarchy

`xss.it.jux.dom.event.EventType<T extends Event>` provides compile-time type safety through its generic parameter. Each `EventType` can reference a parent (super) type, enabling handlers registered for a parent type to receive events of any child type.

| Method | Signature | Description |
|---|---|---|
| `EventType(String name)` | Constructor | Creates a root event type with no parent. |
| `EventType(EventType<? super T> superType, String name)` | Constructor | Creates a child event type under the given parent. |
| `getSuperType` | `EventType<? super T> getSuperType()` | Returns the parent event type, or `null` for root types. |
| `getName` | `String getName()` | Returns the human-readable name. |
| `toString` | `String toString()` | Returns the name (same as `getName()`). |

```java
// Built-in hierarchy example:
// Event.ROOT -> DomEvent.ANY -> MouseEvent.ANY -> MouseEvent.CLICK

// Creating custom event types:
EventType<DomEvent> CUSTOM = new EventType<>(DomEvent.ANY, "CUSTOM");
```

### EventHandler -- Functional Interface

`xss.it.jux.dom.event.EventHandler<T extends Event>` is a functional interface for handling events of a specific type.

```java
@FunctionalInterface
public interface EventHandler<T extends Event> {
    void handle(T event);
}
```

Designed for lambda expressions:

```java
EventHandler<MouseEvent> handler = event -> {
    System.out.println("Clicked at: " + event.getClientX() + ", " + event.getClientY());
};
```

### EventRegistration -- Handler Removal Token

`xss.it.jux.dom.event.EventRegistration` is returned when a handler is registered. It provides a single method to unregister the handler.

| Method | Signature | Description |
|---|---|---|
| `remove` | `void remove()` | Removes the associated handler. Calling more than once has no additional effect. |

```java
EventRegistration reg = element.addEventHandler(MouseEvent.CLICK, e -> { /* ... */ });

// Later, when the handler is no longer needed:
reg.remove();
```

---

## Event Type Hierarchy

The complete event type tree:

```
Event.ROOT
|
+-- DomEvent.ANY
    |
    +-- MouseEvent.ANY
    |   +-- MouseEvent.CLICK
    |   +-- MouseEvent.DBLCLICK
    |   +-- MouseEvent.MOUSEDOWN
    |   +-- MouseEvent.MOUSEUP
    |   +-- MouseEvent.MOUSEMOVE
    |   +-- MouseEvent.MOUSEENTER
    |   +-- MouseEvent.MOUSELEAVE
    |   +-- MouseEvent.CONTEXTMENU
    |
    +-- KeyEvent.ANY
    |   +-- KeyEvent.KEYDOWN
    |   +-- KeyEvent.KEYUP
    |   +-- KeyEvent.KEYPRESS
    |
    +-- InputEvent.ANY
    |   +-- InputEvent.INPUT
    |   +-- InputEvent.CHANGE
    |
    +-- FocusEvent.ANY
    |   +-- FocusEvent.FOCUS
    |   +-- FocusEvent.BLUR
    |   +-- FocusEvent.FOCUSIN
    |   +-- FocusEvent.FOCUSOUT
    |
    +-- ScrollEvent.ANY
    |   +-- ScrollEvent.SCROLL
    |
    +-- DragEvent.ANY
        +-- DragEvent.DRAGSTART
        +-- DragEvent.DRAG
        +-- DragEvent.DRAGEND
        +-- DragEvent.DRAGOVER
        +-- DragEvent.DRAGENTER
        +-- DragEvent.DRAGLEAVE
        +-- DragEvent.DROP
```

**Hierarchy rule:** A handler registered for `MouseEvent.ANY` will receive `CLICK`, `DBLCLICK`, `MOUSEDOWN`, and all other mouse events. A handler for `DomEvent.ANY` will receive every DOM event. A handler for `MouseEvent.CLICK` will receive only click events.

---

## DomEvent -- Base DOM Event

`xss.it.jux.dom.event.DomEvent` extends `Event` with DOM-specific information.

**Static fields:**

- `DomEvent.ANY` -- parent type for all DOM events (child of `Event.ROOT`)

| Method | Signature | Description |
|---|---|---|
| `getTargetSelector` | `String getTargetSelector()` | Returns the CSS selector identifying the target element, or `null`. |
| `getTimestamp` | `long getTimestamp()` | Returns the timestamp in milliseconds since epoch. |

```java
element.addEventHandler(DomEvent.ANY, event -> {
    System.out.println("DOM event: " + event.getEventType().getName()
        + " on " + event.getTargetSelector()
        + " at " + event.getTimestamp());
});
```

---

## MouseEvent

`xss.it.jux.dom.event.MouseEvent` represents mouse interactions. It carries pointer coordinates in three coordinate systems, button information, and modifier key state.

### Event Types

| Constant | Name | Description |
|---|---|---|
| `MouseEvent.ANY` | `MOUSE` | Parent of all mouse events. |
| `MouseEvent.CLICK` | `CLICK` | Mouse click (press + release). |
| `MouseEvent.DBLCLICK` | `DBLCLICK` | Mouse double-click. |
| `MouseEvent.MOUSEDOWN` | `MOUSEDOWN` | Mouse button pressed. |
| `MouseEvent.MOUSEUP` | `MOUSEUP` | Mouse button released. |
| `MouseEvent.MOUSEMOVE` | `MOUSEMOVE` | Mouse pointer moved. |
| `MouseEvent.MOUSEENTER` | `MOUSEENTER` | Mouse entered the element (does not bubble). |
| `MouseEvent.MOUSELEAVE` | `MOUSELEAVE` | Mouse left the element (does not bubble). |
| `MouseEvent.CONTEXTMENU` | `CONTEXTMENU` | Right-click / context menu activation. |

### Properties

| Method | Return Type | Description |
|---|---|---|
| `getClientX()` | `double` | Horizontal coordinate relative to the viewport. |
| `getClientY()` | `double` | Vertical coordinate relative to the viewport. |
| `getOffsetX()` | `double` | Horizontal coordinate relative to the target element. |
| `getOffsetY()` | `double` | Vertical coordinate relative to the target element. |
| `getPageX()` | `double` | Horizontal coordinate relative to the entire document. |
| `getPageY()` | `double` | Vertical coordinate relative to the entire document. |
| `getButton()` | `int` | Button that was pressed: 0 = primary (left), 1 = middle (wheel), 2 = secondary (right). |
| `getButtons()` | `int` | Bitmask of currently pressed buttons: bit 0 = primary, bit 1 = secondary, bit 2 = middle. |
| `isCtrlKey()` | `boolean` | `true` if the Ctrl key was held. |
| `isShiftKey()` | `boolean` | `true` if the Shift key was held. |
| `isAltKey()` | `boolean` | `true` if the Alt key was held. |
| `isMetaKey()` | `boolean` | `true` if the Meta key was held (Cmd on macOS, Win on Windows). |

### Examples

```java
// Basic click handler
doc.byId("save-btn").addEventHandler(MouseEvent.CLICK, event -> {
    System.out.println("Save button clicked at viewport position: "
        + event.getClientX() + ", " + event.getClientY());
});

// Detect modifier keys
doc.byId("item").addEventHandler(MouseEvent.CLICK, event -> {
    if (event.isCtrlKey()) {
        System.out.println("Ctrl+Click -- toggle selection");
    } else if (event.isShiftKey()) {
        System.out.println("Shift+Click -- range selection");
    } else {
        System.out.println("Normal click -- single selection");
    }
});

// Distinguish mouse buttons
doc.byId("canvas").addEventHandler(MouseEvent.MOUSEDOWN, event -> {
    switch (event.getButton()) {
        case 0 -> System.out.println("Left button pressed");
        case 1 -> System.out.println("Middle button pressed");
        case 2 -> System.out.println("Right button pressed");
    }
});

// Track mouse position relative to an element
doc.byId("drawing-area").addEventHandler(MouseEvent.MOUSEMOVE, event -> {
    double x = event.getOffsetX();
    double y = event.getOffsetY();
    doc.byId("coords").setInnerText("x=" + x + " y=" + y);
});

// Handle right-click context menu
doc.byId("file-tree").addEventHandler(MouseEvent.CONTEXTMENU, event -> {
    System.out.println("Context menu at: " + event.getClientX() + ", " + event.getClientY());
    event.consume(); // Prevent default browser context menu
});

// Double-click to edit
doc.byId("editable-label").addEventHandler(MouseEvent.DBLCLICK, event -> {
    Input editor = doc.byId("inline-editor").as(Input.class);
    editor.setValue(doc.byId("editable-label").getInnerText());
    editor.setVisible(true);
    editor.focus();
    editor.select();
});

// Mouse enter/leave for hover effects (from Java)
doc.byId("tooltip-trigger").addEventHandler(MouseEvent.MOUSEENTER, event -> {
    doc.byId("tooltip").setVisible(true);
});
doc.byId("tooltip-trigger").addEventHandler(MouseEvent.MOUSELEAVE, event -> {
    doc.byId("tooltip").setVisible(false);
});

// Catch all mouse events on an element
doc.byId("interactive-area").addEventHandler(MouseEvent.ANY, event -> {
    System.out.println("Mouse event: " + event.getEventType().getName());
});
```

---

## KeyEvent

`xss.it.jux.dom.event.KeyEvent` represents keyboard interactions. It carries the key value, physical key code, legacy numeric code, repeat flag, and modifier key state.

### Event Types

| Constant | Name | Description |
|---|---|---|
| `KeyEvent.ANY` | `KEY` | Parent of all key events. |
| `KeyEvent.KEYDOWN` | `KEYDOWN` | Key pressed down. |
| `KeyEvent.KEYUP` | `KEYUP` | Key released. |
| `KeyEvent.KEYPRESS` | `KEYPRESS` | Key press (deprecated in browsers but still supported). |

### Properties

| Method | Return Type | Description |
|---|---|---|
| `getKey()` | `String` | The key value (e.g., `"a"`, `"Enter"`, `"ArrowUp"`, `"Escape"`). |
| `getCode()` | `String` | The physical key code (e.g., `"KeyA"`, `"ArrowUp"`, `"Space"`). |
| `getKeyCode()` | `int` | The legacy numeric key code. |
| `isRepeat()` | `boolean` | `true` if the key is being held down (auto-repeat). |
| `isCtrlKey()` | `boolean` | `true` if Ctrl was held. |
| `isShiftKey()` | `boolean` | `true` if Shift was held. |
| `isAltKey()` | `boolean` | `true` if Alt was held. |
| `isMetaKey()` | `boolean` | `true` if Meta was held. |

### Examples

```java
// Simple keyboard shortcut: Ctrl+S to save
doc.byId("editor").addEventHandler(KeyEvent.KEYDOWN, event -> {
    if ("s".equals(event.getKey()) && event.isCtrlKey()) {
        event.consume(); // Prevent browser's default Save dialog
        saveDocument();
    }
});

// Enter key in a search field
doc.byId("search-input").addEventHandler(KeyEvent.KEYDOWN, event -> {
    if ("Enter".equals(event.getKey())) {
        Input input = doc.byId("search-input").as(Input.class);
        performSearch(input.getValue());
    }
});

// Escape key to close a modal
doc.byId("modal").addEventHandler(KeyEvent.KEYDOWN, event -> {
    if ("Escape".equals(event.getKey())) {
        doc.byId("modal").setVisible(false);
    }
});

// Arrow key navigation
doc.byId("list-container").addEventHandler(KeyEvent.KEYDOWN, event -> {
    switch (event.getKey()) {
        case "ArrowUp" -> selectPreviousItem();
        case "ArrowDown" -> selectNextItem();
        case "Home" -> selectFirstItem();
        case "End" -> selectLastItem();
    }
});

// Detect physical key vs logical key
// (useful for games or keyboard-layout-independent shortcuts)
doc.byId("game-area").addEventHandler(KeyEvent.KEYDOWN, event -> {
    // getCode() gives the physical key position, unaffected by keyboard layout
    switch (event.getCode()) {
        case "KeyW" -> moveForward();
        case "KeyA" -> moveLeft();
        case "KeyS" -> moveBackward();
        case "KeyD" -> moveRight();
    }
});

// Ignore auto-repeat events
doc.byId("action-trigger").addEventHandler(KeyEvent.KEYDOWN, event -> {
    if (!event.isRepeat() && "Space".equals(event.getCode())) {
        triggerAction(); // Only fires once per key press
    }
});

// Multi-key shortcuts: Ctrl+Shift+P for command palette
doc.byId("app").addEventHandler(KeyEvent.KEYDOWN, event -> {
    if ("p".equals(event.getKey()) && event.isCtrlKey() && event.isShiftKey()) {
        event.consume();
        openCommandPalette();
    }
});
```

---

## InputEvent

`xss.it.jux.dom.event.InputEvent` fires when the value of an `<input>`, `<select>`, or `<textarea>` element changes.

### Event Types

| Constant | Name | Description |
|---|---|---|
| `InputEvent.ANY` | `INPUT_EVENT` | Parent of all input events. |
| `InputEvent.INPUT` | `INPUT` | Fires on every value change (each keystroke or programmatic change). |
| `InputEvent.CHANGE` | `CHANGE` | Fires when the element loses focus after its value has been modified. |

### Properties

| Method | Return Type | Description |
|---|---|---|
| `getValue()` | `String` | The current value of the input element at the time of the event, or `null`. |

### Examples

```java
// Live search -- fires on every keystroke
doc.byId("search-input").addEventHandler(InputEvent.INPUT, event -> {
    String query = event.getValue();
    updateSearchResults(query);
});

// Committed change -- fires when the user finishes editing (focus leaves)
doc.byId("username-field").addEventHandler(InputEvent.CHANGE, event -> {
    String newUsername = event.getValue();
    System.out.println("Username changed to: " + newUsername);
    validateUsername(newUsername);
});

// Track all input events on a form
doc.select("form#settings input").addEventHandler(InputEvent.ANY, event -> {
    System.out.println("Input event (" + event.getEventType().getName()
        + "): value = " + event.getValue());
});

// Character counter
doc.byId("bio-textarea").addEventHandler(InputEvent.INPUT, event -> {
    int length = event.getValue() != null ? event.getValue().length() : 0;
    doc.byId("char-count").setInnerText(length + " / 280");
    if (length > 280) {
        doc.byId("char-count").addClass("over-limit");
    } else {
        doc.byId("char-count").removeClass("over-limit");
    }
});
```

---

## FocusEvent

`xss.it.jux.dom.event.FocusEvent` fires when elements gain or lose focus.

### Event Types

| Constant | Name | Description |
|---|---|---|
| `FocusEvent.ANY` | `FOCUS_EVENT` | Parent of all focus events. |
| `FocusEvent.FOCUS` | `FOCUS` | Element gained focus (does **not** bubble). |
| `FocusEvent.BLUR` | `BLUR` | Element lost focus (does **not** bubble). |
| `FocusEvent.FOCUSIN` | `FOCUSIN` | Element gained focus (bubbles). |
| `FocusEvent.FOCUSOUT` | `FOCUSOUT` | Element lost focus (bubbles). |

### Properties

| Method | Return Type | Description |
|---|---|---|
| `getRelatedTargetSelector()` | `String` | CSS selector of the element on the other end of the focus change, or `null`. For `FOCUS`/`FOCUSIN`, this is the element that lost focus. For `BLUR`/`FOCUSOUT`, this is the element that gained focus. |

### Examples

```java
// Highlight a field when focused
doc.byId("email-input").addEventHandler(FocusEvent.FOCUS, event -> {
    doc.byId("email-input").addClass("focused");
    doc.byId("email-hint").setVisible(true);
});

doc.byId("email-input").addEventHandler(FocusEvent.BLUR, event -> {
    doc.byId("email-input").removeClass("focused");
    doc.byId("email-hint").setVisible(false);

    // Check what element received focus
    String newFocusTarget = event.getRelatedTargetSelector();
    if (newFocusTarget != null) {
        System.out.println("Focus moved to: " + newFocusTarget);
    }
});

// Use FOCUSIN/FOCUSOUT for bubbling (listen on a parent container)
doc.byId("form-container").addEventHandler(FocusEvent.FOCUSIN, event -> {
    System.out.println("Focus entered a field: " + event.getTargetSelector());
});

doc.byId("form-container").addEventHandler(FocusEvent.FOCUSOUT, event -> {
    System.out.println("Focus left a field: " + event.getTargetSelector());
});
```

---

## ScrollEvent

`xss.it.jux.dom.event.ScrollEvent` fires when an element or the document is scrolled.

### Event Types

| Constant | Name | Description |
|---|---|---|
| `ScrollEvent.ANY` | `SCROLL_EVENT` | Parent of all scroll events. |
| `ScrollEvent.SCROLL` | `SCROLL` | A scroll occurred. |

### Properties

| Method | Return Type | Description |
|---|---|---|
| `getScrollX()` | `double` | Horizontal scroll position of the document/window. |
| `getScrollY()` | `double` | Vertical scroll position of the document/window. |
| `getElementScrollTop()` | `double` | Pixels scrolled from the element's top edge. |
| `getElementScrollLeft()` | `double` | Pixels scrolled from the element's left edge. |

### Examples

```java
// Show/hide a "back to top" button based on scroll position
doc.select("body").addEventHandler(ScrollEvent.SCROLL, event -> {
    boolean showButton = event.getScrollY() > 300;
    doc.byId("back-to-top").setVisible(showButton);
});

// Infinite scroll -- load more when near the bottom
doc.byId("scrollable-list").addEventHandler(ScrollEvent.SCROLL, event -> {
    double scrollTop = event.getElementScrollTop();
    // You can compare scrollTop to element height to detect near-bottom
    System.out.println("Scrolled to: " + scrollTop + "px from top");
});

// Parallax or header shrink effect
doc.select("body").addEventHandler(ScrollEvent.SCROLL, event -> {
    double y = event.getScrollY();
    if (y > 100) {
        doc.byId("header").addClass("compact");
    } else {
        doc.byId("header").removeClass("compact");
    }
});
```

---

## DragEvent

`xss.it.jux.dom.event.DragEvent` handles drag-and-drop operations. It carries pointer coordinates, MIME types available in the data transfer, and the actual data keyed by MIME type.

### Event Types

| Constant | Name | Description |
|---|---|---|
| `DragEvent.ANY` | `DRAG_EVENT` | Parent of all drag events. |
| `DragEvent.DRAGSTART` | `DRAGSTART` | Drag operation started. |
| `DragEvent.DRAG` | `DRAG` | Fired continuously while dragging. |
| `DragEvent.DRAGEND` | `DRAGEND` | Drag operation ended. |
| `DragEvent.DRAGOVER` | `DRAGOVER` | Dragged item is over a drop target. |
| `DragEvent.DRAGENTER` | `DRAGENTER` | Dragged item entered a drop target. |
| `DragEvent.DRAGLEAVE` | `DRAGLEAVE` | Dragged item left a drop target. |
| `DragEvent.DROP` | `DROP` | Item was dropped on the target. |

### Drag-and-Drop Lifecycle

```
Source element:  DRAGSTART --> DRAG (continuous) --> DRAGEND
Drop target:     DRAGENTER --> DRAGOVER (continuous) --> DROP
                                                   or  DRAGLEAVE (if cursor leaves)
```

### Properties

| Method | Return Type | Description |
|---|---|---|
| `getClientX()` | `double` | Horizontal coordinate relative to the viewport. |
| `getClientY()` | `double` | Vertical coordinate relative to the viewport. |
| `getDataTransferTypes()` | `List<String>` | Unmodifiable list of MIME types in the data transfer (e.g., `["text/plain", "text/html"]`). |
| `getDataTransferData(String type)` | `String` | Returns data for a MIME type, or `null` if not available. |

### Examples

```java
// Drag-and-drop file reordering
doc.select(".draggable-item").addEventHandler(DragEvent.DRAGSTART, event -> {
    System.out.println("Started dragging from: " + event.getTargetSelector());
});

doc.byId("drop-zone").addEventHandler(DragEvent.DRAGENTER, event -> {
    doc.byId("drop-zone").addClass("drag-over");
});

doc.byId("drop-zone").addEventHandler(DragEvent.DRAGLEAVE, event -> {
    doc.byId("drop-zone").removeClass("drag-over");
});

doc.byId("drop-zone").addEventHandler(DragEvent.DROP, event -> {
    doc.byId("drop-zone").removeClass("drag-over");

    // Read transferred data
    List<String> types = event.getDataTransferTypes();
    System.out.println("Data transfer types: " + types);

    String textData = event.getDataTransferData("text/plain");
    if (textData != null) {
        doc.byId("drop-zone").setInnerText("Dropped: " + textData);
    }

    System.out.println("Dropped at: " + event.getClientX() + ", " + event.getClientY());
});

doc.select(".draggable-item").addEventHandler(DragEvent.DRAGEND, event -> {
    System.out.println("Drag operation finished");
});
```

---

## Handlers vs. Filters

Jux Toolkit supports two phases of event dispatch, following the JavaFX model:

### Event Handlers (Bubbling Phase)

Registered with `addEventHandler()`. Handlers fire during the bubbling phase -- the event starts at the target element and propagates up to ancestor elements.

```java
element.addEventHandler(MouseEvent.CLICK, event -> {
    // Fires during bubbling (after the event reaches the target)
    System.out.println("Handler: click on " + event.getTargetSelector());
});
```

### Event Filters (Capturing Phase)

Registered with `addEventFilter()`. Filters fire during the capturing phase -- the event starts at the root and propagates down toward the target element. Filters fire **before** handlers.

```java
element.addEventFilter(MouseEvent.CLICK, event -> {
    // Fires during capturing (before the event reaches the target)
    System.out.println("Filter: click heading toward " + event.getTargetSelector());
});
```

### Consuming Events

Calling `event.consume()` in either a filter or a handler stops further propagation. This is useful for preventing default behavior or blocking events from reaching other handlers.

```java
// Block all clicks on disabled items using a filter on the parent
doc.byId("item-list").addEventFilter(MouseEvent.CLICK, event -> {
    // If the target is disabled, consume the event before it reaches handlers
    if (event.getTargetSelector() != null
            && event.getTargetSelector().contains(".disabled")) {
        event.consume(); // No handler will receive this event
    }
});

// Prevent a modal from closing when clicking inside it
doc.byId("modal-content").addEventHandler(MouseEvent.CLICK, event -> {
    event.consume(); // Stop the click from reaching the modal backdrop handler
});

doc.byId("modal-backdrop").addEventHandler(MouseEvent.CLICK, event -> {
    // Only fires if the click was NOT inside modal-content
    doc.byId("modal").setVisible(false);
});
```

---

## Typed Event Convenience Methods

In addition to `addEventHandler()` and `addEventFilter()`, the `Element` interface provides typed convenience methods for the most common event types. These are default methods that call `addEventHandler()` internally and return the element for fluent chaining.

```java
// Instead of:
element.addEventHandler(MouseEvent.CLICK, e -> save());

// You can write:
element.onClick(e -> save());
```

### Available Methods

| Method | Event Type |
|---|---|
| `onClick(handler)` | `MouseEvent.CLICK` |
| `onDblClick(handler)` | `MouseEvent.DBLCLICK` |
| `onMouseDown(handler)` | `MouseEvent.MOUSEDOWN` |
| `onMouseUp(handler)` | `MouseEvent.MOUSEUP` |
| `onMouseMove(handler)` | `MouseEvent.MOUSEMOVE` |
| `onMouseEnter(handler)` | `MouseEvent.MOUSEENTER` |
| `onMouseLeave(handler)` | `MouseEvent.MOUSELEAVE` |
| `onContextMenu(handler)` | `MouseEvent.CONTEXTMENU` |
| `onKeyDown(handler)` | `KeyEvent.KEYDOWN` |
| `onKeyUp(handler)` | `KeyEvent.KEYUP` |
| `onInput(handler)` | `InputEvent.INPUT` |
| `onChange(handler)` | `InputEvent.CHANGE` |
| `onFocus(handler)` | `FocusEvent.FOCUS` |
| `onBlur(handler)` | `FocusEvent.BLUR` |
| `onScroll(handler)` | `ScrollEvent.SCROLL` |
| `onDragStart(handler)` | `DragEvent.DRAGSTART` |
| `onDrag(handler)` | `DragEvent.DRAG` |
| `onDragEnd(handler)` | `DragEvent.DRAGEND` |
| `onDragEnter(handler)` | `DragEvent.DRAGENTER` |
| `onDragOver(handler)` | `DragEvent.DRAGOVER` |
| `onDragLeave(handler)` | `DragEvent.DRAGLEAVE` |
| `onDrop(handler)` | `DragEvent.DROP` |

### Examples with HTML Builder

These methods are especially useful when building UI trees with `document.create()`:

```java
Element toolbar = doc.create("div").className("toolbar").children(
    doc.create("button").text("Bold").onClick(e -> toggleBold()),
    doc.create("button").text("Italic").onClick(e -> toggleItalic()),
    doc.create("button").text("Save")
        .className("btn-primary")
        .onClick(e -> saveDocument())
);

Element editor = doc.create("div")
    .className("editor")
    .contentEditable(true)
    .onKeyDown(e -> {
        if ("s".equals(e.getKey()) && e.isCtrlKey()) {
            e.consume();
            saveDocument();
        }
    })
    .onInput(e -> markDirty())
    .onFocus(e -> showToolbar())
    .onBlur(e -> hideToolbar());
```

### String-Based Event Registration

The `on()` method provides a jQuery-style syntax for attaching event listeners using string event names:

```java
// Equivalent to onClick(handler)
element.on("click", e -> handleClick());

// Hover effects
element.on("mouseenter", e -> highlight())
       .on("mouseleave", e -> unhighlight());

// Keyboard shortcut
element.on("keydown", e -> {
    if (((KeyEvent) e).getKey().equals("Enter")) submit();
});
```

**Note:** The `on()` method returns the element for chaining but does **not** return an `EventRegistration`. If you need to remove the handler later, use `addEventHandler()` instead.

---

## Managing Handler Lifecycle

Every `addEventHandler` and `addEventFilter` call returns an `EventRegistration` that can be used to remove the handler later.

```java
// Register a handler
EventRegistration reg = doc.byId("btn").addEventHandler(MouseEvent.CLICK, event -> {
    System.out.println("Clicked!");
});

// Remove it when no longer needed
reg.remove();

// Calling remove() again is safe -- no effect
reg.remove();
```

### Common Patterns

```java
// One-shot handler -- removes itself after the first invocation
var ref = new Object() { EventRegistration reg; };
ref.reg = doc.byId("confirm-btn").addEventHandler(MouseEvent.CLICK, event -> {
    processConfirmation();
    ref.reg.remove(); // Unregister after first click
});

// Store registrations for cleanup
List<EventRegistration> registrations = new ArrayList<>();

registrations.add(
    doc.byId("btn1").addEventHandler(MouseEvent.CLICK, e -> { /* ... */ })
);
registrations.add(
    doc.byId("btn2").addEventHandler(MouseEvent.CLICK, e -> { /* ... */ })
);

// Clean up all handlers at once
registrations.forEach(EventRegistration::remove);
registrations.clear();
```

---

## Catching All Events with ANY Types

Each event class has an `ANY` type that matches all sub-events in that category. This is useful for logging, debugging, or applying broad behavior.

```java
// Log all DOM events on an element
doc.byId("app").addEventHandler(DomEvent.ANY, event -> {
    System.out.println("[" + event.getEventType().getName()
        + "] target=" + event.getTargetSelector()
        + " time=" + event.getTimestamp());
});

// React to any mouse event
doc.byId("interactive-widget").addEventHandler(MouseEvent.ANY, event -> {
    System.out.println("Mouse: " + event.getEventType().getName()
        + " at (" + event.getClientX() + ", " + event.getClientY() + ")");
});

// Track all keyboard activity
doc.byId("text-editor").addEventHandler(KeyEvent.ANY, event -> {
    System.out.println("Key: " + event.getEventType().getName()
        + " key=" + event.getKey()
        + " code=" + event.getCode()
        + " repeat=" + event.isRepeat());
});

// Monitor all focus changes in a form
doc.byId("signup-form").addEventHandler(FocusEvent.ANY, event -> {
    System.out.println("Focus: " + event.getEventType().getName()
        + " on " + event.getTargetSelector());
});
```

---

## Complete Example

```java
public class EventDemoApp extends Application<Window> {

    @Override
    public void start(Window window) {
        window.setTitle("Event System Demo");
        window.setSize(900, 700);

        window.documentProperty().addListener((obs, oldDoc, newDoc) -> {
            if (newDoc != null) {
                setupEventHandlers(newDoc);
            }
        });

        window.show();
    }

    private void setupEventHandlers(Document doc) {
        // Click with modifier detection
        doc.byId("action-btn").addEventHandler(MouseEvent.CLICK, event -> {
            String action = event.isCtrlKey()  ? "Ctrl+Click"
                          : event.isShiftKey() ? "Shift+Click"
                          : event.isAltKey()   ? "Alt+Click"
                          : "Click";
            doc.byId("status").setInnerText(action + " at "
                + event.getClientX() + ", " + event.getClientY());
        });

        // Keyboard shortcuts
        doc.select("body").addEventHandler(KeyEvent.KEYDOWN, event -> {
            if (event.isCtrlKey()) {
                switch (event.getKey()) {
                    case "s" -> { event.consume(); save(); }
                    case "z" -> { event.consume(); undo(); }
                    case "y" -> { event.consume(); redo(); }
                }
            }
            if ("F5".equals(event.getKey())) {
                event.consume();
                refresh();
            }
        });

        // Live input tracking
        doc.byId("search").addEventHandler(InputEvent.INPUT, event -> {
            doc.byId("search-preview").setInnerText(
                "Searching: " + event.getValue()
            );
        });

        // Focus management
        doc.byId("email").addEventHandler(FocusEvent.FOCUS, event -> {
            doc.byId("email-help").setVisible(true);
        });
        doc.byId("email").addEventHandler(FocusEvent.BLUR, event -> {
            doc.byId("email-help").setVisible(false);
        });

        // Scroll-based header
        doc.select("body").addEventHandler(ScrollEvent.SCROLL, event -> {
            boolean compact = event.getScrollY() > 80;
            if (compact) {
                doc.byId("header").addClass("compact");
            } else {
                doc.byId("header").removeClass("compact");
            }
        });

        // Drop zone
        doc.byId("drop-target").addEventHandler(DragEvent.DRAGENTER, e ->
            doc.byId("drop-target").addClass("active")
        );
        doc.byId("drop-target").addEventHandler(DragEvent.DRAGLEAVE, e ->
            doc.byId("drop-target").removeClass("active")
        );
        doc.byId("drop-target").addEventHandler(DragEvent.DROP, event -> {
            doc.byId("drop-target").removeClass("active");
            String data = event.getDataTransferData("text/plain");
            doc.byId("drop-result").setInnerText("Received: " + data);
        });

        // Filter example -- block clicks on disabled items
        doc.byId("menu").addEventFilter(MouseEvent.CLICK, event -> {
            if (event.getTargetSelector() != null
                    && event.getTargetSelector().contains(".disabled")) {
                event.consume();
                doc.byId("status").setInnerText("That item is disabled.");
            }
        });
    }

    private void save() { System.out.println("Saving..."); }
    private void undo() { System.out.println("Undoing..."); }
    private void redo() { System.out.println("Redoing..."); }
    private void refresh() { System.out.println("Refreshing..."); }

    public static void main(String[] args) {
        launch(EventDemoApp.class, args);
    }
}
```
