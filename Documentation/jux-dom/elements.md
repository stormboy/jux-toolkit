# Element Hierarchy

[< Back to jux-dom](README.md) | [Documentation Index](../README.md)

---

## Overview

The `Element` interface (`xss.it.jux.dom.Element`) is the base type for all DOM elements in Jux Toolkit. It provides a comprehensive, fluent API for manipulating HTML elements from Java -- covering identity, attributes, CSS classes, inline styles, content, DOM tree operations, visibility, focus, geometry, selection, raw JavaScript evaluation, event handling, and children management.

On top of the base `Element`, jux-dom provides typed interfaces for specific HTML elements: `Input`, `Image`, `Form`, `Anchor`, `Select`, `Video`, and `Canvas`. Each adds element-specific methods while inheriting the full `Element` API.

The `Element` interface also includes a rich set of **convenience builder methods** (default methods) for concise, declarative element construction, plus **typed event convenience methods** for common event handling patterns.

All DOM operations are ultimately executed in the native webview powered by [Tauri's](https://tauri.app/) `wry` crate. The Tauri team has done exceptional work making webview integration reliable across platforms.

---

## Element Implementations

The `Element` interface has four concrete implementations, each serving a different purpose:

| Implementation | Created By | Description |
|---|---|---|
| `ElementImpl` | `document.getElementById()`, `document.querySelector()`, `document.select()`, `document.createElement()` | Live DOM proxy. Every operation is an IPC call to the webview. |
| `HtmlElement` | `document.create()` | In-memory builder. All state is local until injected into the DOM. |
| `NthElement` | `element.nth(int)` | Nth-child selector proxy for indexed access into a matched set. |
| `TransactionalElement` | `transaction.element()`, `transaction.byId()` | Batched write proxy that queues mutations for a single flush. |

All four implement the same `Element` interface, so user code works identically regardless of the underlying implementation.

---

## Base Element Interface

All write methods return `Element` (or `this`) to support fluent chaining:

```java
element.setId("hero")
       .addClass("active")
       .setStyle("color", "red")
       .setInnerText("Hello");
```

### Identity

| Method | Signature | Description |
|---|---|---|
| `getTagName` | `String getTagName()` | Returns the uppercase tag name (e.g., `"DIV"`, `"SPAN"`). |
| `getId` | `String getId()` | Returns the `id` attribute, or empty string if not set. |
| `setId` | `Element setId(String id)` | Sets the `id` attribute. |
| `getJuxId` | `String getJuxId()` | Returns the unique Jux tracking ID stored as `data-jux-id`. |

### Attributes

| Method | Signature | Description |
|---|---|---|
| `setAttribute` | `Element setAttribute(String name, String value)` | Sets an attribute, creating it if needed. |
| `getAttribute` | `String getAttribute(String name)` | Returns the attribute value, or `null` if not present. |
| `removeAttribute` | `Element removeAttribute(String name)` | Removes the specified attribute. |
| `hasAttribute` | `boolean hasAttribute(String name)` | Returns `true` if the attribute exists. |

```java
element.setAttribute("data-role", "admin")
       .setAttribute("aria-label", "User menu");

String role = element.getAttribute("data-role"); // "admin"
boolean hasRole = element.hasAttribute("data-role"); // true

element.removeAttribute("data-role");
```

### CSS Classes

| Method | Signature | Description |
|---|---|---|
| `addClass` | `Element addClass(String className)` | Adds a CSS class. No-op if already present. |
| `removeClass` | `Element removeClass(String className)` | Removes a CSS class. No-op if not present. |
| `toggleClass` | `Element toggleClass(String className)` | Toggles a CSS class on or off. |
| `hasClass` | `boolean hasClass(String className)` | Returns `true` if the element has the class. |
| `getClassName` | `String getClassName()` | Returns the full space-separated class string. |

```java
element.addClass("btn").addClass("btn-primary");
element.hasClass("btn"); // true
element.getClassName();  // "btn btn-primary"

element.toggleClass("active"); // adds "active"
element.toggleClass("active"); // removes "active"

element.removeClass("btn-primary");
```

### Inline Styles

| Method | Signature | Description |
|---|---|---|
| `setStyle` | `Element setStyle(String property, String value)` | Sets an inline style property. |
| `getStyle` | `String getStyle(String property)` | Returns the inline style value, or empty string. |
| `removeStyle` | `Element removeStyle(String property)` | Removes an inline style property. |

```java
element.setStyle("background-color", "#f0f0f0")
       .setStyle("padding", "16px")
       .setStyle("border-radius", "8px");

String bg = element.getStyle("background-color"); // "#f0f0f0"

element.removeStyle("padding");
```

### Content

| Method | Signature | Description |
|---|---|---|
| `setInnerHtml` | `Element setInnerHtml(String html)` | Sets the inner HTML, replacing all children. |
| `setInnerHtml` | `Element setInnerHtml(Element node)` | Sets content from a detached element tree (serializes + applies deferred events). |
| `getInnerHtml` | `String getInnerHtml()` | Returns the inner HTML string. |
| `setInnerText` | `Element setInnerText(String text)` | Sets the text content, escaping HTML. |
| `getInnerText` | `String getInnerText()` | Returns the text content with HTML tags stripped. |
| `setOuterHtml` | `Element setOuterHtml(String html)` | Replaces this element entirely in the DOM. |
| `getOuterHtml` | `String getOuterHtml()` | Returns the outer HTML including the element's own tag. |

```java
// Set rich HTML content
element.setInnerHtml("<strong>Bold</strong> and <em>italic</em>");

// Set plain text (HTML is escaped)
element.setInnerText("Hello <world>"); // displays literally as "Hello <world>"

// Set content from a detached element tree
Element card = doc.create("div").className("card").children(
    doc.create("h2").text("Title"),
    doc.create("p").text("Content")
);
element.setInnerHtml(card); // serializes tree + applies deferred events

// Read content
String html = element.getInnerHtml();   // "<strong>Bold</strong> and <em>italic</em>"
String text = element.getInnerText();   // "Bold and italic"
String outer = element.getOuterHtml();  // "<div id=\"example\">...</div>"
```

### DOM Manipulation

| Method | Signature | Description |
|---|---|---|
| `appendHtml` | `Element appendHtml(String html)` | Appends HTML as the last child. |
| `appendHtml` | `Element appendHtml(Element node)` | Appends a detached element tree as the last child. |
| `prependHtml` | `Element prependHtml(String html)` | Prepends HTML as the first child. |
| `prependHtml` | `Element prependHtml(Element node)` | Prepends a detached element tree as the first child. |
| `insertBefore` | `Element insertBefore(String html)` | Inserts HTML immediately before this element. |
| `insertBefore` | `Element insertBefore(Element node)` | Inserts a detached element tree before this element. |
| `insertAfter` | `Element insertAfter(String html)` | Inserts HTML immediately after this element. |
| `insertAfter` | `Element insertAfter(Element node)` | Inserts a detached element tree after this element. |
| `remove` | `void remove()` | Removes this element from the DOM tree. |

```java
// Append raw HTML
doc.byId("todo-list").appendHtml("<li>New task</li>");

// Append a detached element tree
Element newItem = doc.create("li")
    .className("todo-item")
    .text("Buy groceries")
    .onClick(e -> toggleComplete(e));
doc.byId("todo-list").appendHtml(newItem);

// Prepend with a detached element
Element urgentItem = doc.create("li")
    .className("priority")
    .text("Urgent task");
doc.byId("todo-list").prependHtml(urgentItem);

// Insert before/after
doc.byId("section-2").insertBefore("<hr class='divider'>");
doc.byId("main-heading").insertAfter(
    doc.create("p").className("subtitle").text("Last updated today")
);

// Remove an element entirely
doc.byId("old-banner").remove();
```

### Visibility and State

| Method | Signature | Description |
|---|---|---|
| `setVisible` | `Element setVisible(boolean visible)` | Shows or hides the element (via `display: none`). |
| `isVisible` | `boolean isVisible()` | Returns `true` if the element is visible. |
| `setDisabled` | `Element setDisabled(boolean disabled)` | Sets the disabled state. |
| `isDisabled` | `boolean isDisabled()` | Returns `true` if the element is disabled. |

```java
// Hide a loading spinner
doc.byId("spinner").setVisible(false);

// Disable a submit button during processing
doc.byId("submit-btn").setDisabled(true);

// Re-enable when done
doc.byId("submit-btn").setDisabled(false);
```

### Focus and Actions

| Method | Signature | Description |
|---|---|---|
| `focus` | `Element focus()` | Gives keyboard focus to this element. |
| `blur` | `Element blur()` | Removes keyboard focus. |
| `click` | `Element click()` | Simulates a click. |
| `scrollIntoView` | `Element scrollIntoView()` | Scrolls the viewport so this element is visible. |

```java
// Focus an input field
doc.byId("search-input").focus();

// Programmatically click a button
doc.byId("hidden-submit").click();

// Scroll to an element
doc.byId("section-5").scrollIntoView();
```

### Geometry

| Method | Signature | Description |
|---|---|---|
| `getBoundingRect` | `DomRect getBoundingRect()` | Returns the bounding rectangle relative to the viewport. |

```java
DomRect rect = doc.byId("popup-anchor").getBoundingRect();
System.out.println("Position: " + rect.x() + ", " + rect.y());
System.out.println("Size: " + rect.width() + " x " + rect.height());
System.out.println("Center: " + rect.centerX() + ", " + rect.centerY());
```

### Query

| Method | Signature | Description |
|---|---|---|
| `exists` | `boolean exists()` | Returns `true` if this element is present in the DOM. |
| `count` | `int count()` | Returns the number of elements matched by the underlying selector. |

```java
if (doc.byId("optional-panel").exists()) {
    doc.byId("optional-panel").addClass("loaded");
}

int itemCount = doc.select(".list-item").count();
System.out.println("Found " + itemCount + " items");
```

### Sub-selection

| Method | Signature | Description |
|---|---|---|
| `find` | `Element find(String selector)` | Finds descendant elements matching a CSS selector, scoped to this element. |
| `nth` | `Element nth(int index)` | Selects the nth element (zero-based) from the matched set. |
| `forEach` | `void forEach(Consumer<Element> action)` | Iterates over each element in the matched set. |
| `selector` | `String selector()` | Returns the CSS selector string associated with this element. |

```java
// Scoped selection -- find children within a container
Element nav = doc.byId("main-nav");
Element activeLink = nav.find("a.active");

// Iterate over a matched set
doc.select(".notification").forEach(notification -> {
    notification.addClass("read");
});

// Access by index
Element secondTab = doc.select(".tab").nth(1);
secondTab.addClass("selected");

// Get the selector string
String sel = doc.byId("app").selector(); // "#app" or similar
```

**Note:** `find()`, `nth()`, and `forEach()` are only available on live elements (`ElementImpl`). Calling them on detached elements (`HtmlElement`) throws `UnsupportedOperationException`.

### Raw JavaScript

| Method | Signature | Description |
|---|---|---|
| `evaluate` | `String evaluate(String js)` | Evaluates JavaScript in the context of this element. `$el` refers to the DOM element. |

```java
// Execute JS with element reference
String tagName = doc.byId("app").evaluate("$el.tagName");

// Get a computed style
String color = doc.byId("header").evaluate(
    "getComputedStyle($el).getPropertyValue('color')"
);

// Call an element method
doc.byId("my-canvas").evaluate("$el.getContext('2d').clearRect(0, 0, 800, 600)");
```

### Events

| Method | Signature | Description |
|---|---|---|
| `addEventHandler` | `<T extends Event> EventRegistration addEventHandler(EventType<T> type, EventHandler<? super T> handler)` | Registers a handler for the bubbling phase. |
| `addEventFilter` | `<T extends Event> EventRegistration addEventFilter(EventType<T> type, EventHandler<? super T> handler)` | Registers a filter for the capturing phase. |

```java
// Click handler
EventRegistration reg = doc.byId("btn").addEventHandler(MouseEvent.CLICK, event -> {
    System.out.println("Clicked at: " + event.getClientX() + ", " + event.getClientY());
});

// Remove later
reg.remove();
```

For full event system documentation, see [Events](events.md).

### Children

| Method | Signature | Description |
|---|---|---|
| `addChild` | `Element addChild(Element child)` | Appends a child element. |
| `addChildren` | `Element addChildren(Element... children)` | Appends multiple children in order. |
| `removeChild` | `Element removeChild(Element child)` | Removes a specific child. |
| `removeChildren` | `Element removeChildren(Element... children)` | Removes multiple children. |
| `clearChildren` | `Element clearChildren()` | Removes all children. |
| `getChildren` | `ObservableList<Element> getChildren()` | Returns the observable list of children. Modifications auto-sync to the DOM. |
| `getParent` | `Element getParent()` | Returns the parent element, or `null` if not in the DOM. |

```java
Document doc = window.getDocument();

// Build a list programmatically
Element list = doc.byId("item-list");

Element item1 = doc.createElement("li");
item1.setInnerText("First item");

Element item2 = doc.createElement("li");
item2.setInnerText("Second item");

Element item3 = doc.createElement("li");
item3.setInnerText("Third item");

// Add multiple children at once
list.addChildren(item1, item2, item3);

// Listen for child changes via ObservableList
list.getChildren().addListener(change -> {
    while (change.next()) {
        if (change.wasAdded()) {
            System.out.println("Added " + change.getAddedSubList().size() + " children");
        }
        if (change.wasRemoved()) {
            System.out.println("Removed " + change.getRemoved().size() + " children");
        }
    }
});

// Remove a specific child
list.removeChild(item2);

// Clear all children
list.clearChildren();

// Navigate up the tree
Element parent = item1.getParent(); // the <ul> element (or null after removal)
```

### Type Casting

| Method | Signature | Description |
|---|---|---|
| `as` | `<T extends Element> T as(Class<T> type)` | Casts this element to a typed interface. Throws `ClassCastException` if invalid. |

```java
// Cast a generic Element to Input for input-specific methods
Input nameField = doc.byId("name-input").as(Input.class);
String value = nameField.getValue();

// Cast to Image
Image logo = doc.byId("logo").as(Image.class);
String src = logo.getSrc();

// Cast to Form
Form loginForm = doc.querySelector("form#login").as(Form.class);
loginForm.submit();
```

---

## Convenience Builder Methods

The `Element` interface provides a rich set of `default` methods that serve as shorthand for common operations. These are especially useful with the HTML builder pattern (`document.create()`) for concise, declarative element construction.

### Attribute Shortcuts

| Method | Signature | Description |
|---|---|---|
| `id` | `Element id(String id)` | Alias for `setId()`. |
| `className` | `Element className(String... classNames)` | Adds one or more CSS classes at once. |
| `attr` | `Element attr(String name, String value)` | Alias for `setAttribute()`. |
| `boolAttr` | `Element boolAttr(String name)` | Sets a boolean attribute (rendered without value, e.g. `<input disabled>`). |
| `boolAttr` | `Element boolAttr(String name, boolean on)` | Conditionally sets or removes a boolean attribute. |
| `data` | `Element data(String key, String value)` | Sets a `data-*` attribute (auto-prefixed). |

```java
doc.create("input")
    .id("email-field")
    .attr("type", "email")
    .attr("placeholder", "Enter email")
    .className("form-control", "input-lg")
    .boolAttr("required")
    .boolAttr("autofocus")
    .data("validate", "email")
    .data("max-length", "255");
// Renders: <input id="email-field" type="email" placeholder="Enter email"
//          class="form-control input-lg" required autofocus
//          data-validate="email" data-max-length="255">
```

### Content Shortcut

| Method | Signature | Description |
|---|---|---|
| `text` | `Element text(String text)` | Alias for `setInnerText()`. HTML is auto-escaped. |

```java
doc.create("p").text("Hello, World!").className("intro");
doc.create("span").text("<script> is escaped safely");
```

### Style Shortcut

| Method | Signature | Description |
|---|---|---|
| `style` | `Element style(String property, String value)` | Alias for `setStyle()`. |

```java
doc.create("div")
    .style("color", "red")
    .style("font-size", "14px")
    .style("display", "flex");
```

### Children Shortcut

| Method | Signature | Description |
|---|---|---|
| `children` | `Element children(Element... children)` | Alias for `addChildren()`. |

```java
doc.create("ul").children(
    doc.create("li").text("Item 1"),
    doc.create("li").text("Item 2"),
    doc.create("li").text("Item 3")
);
```

### Accessibility & HTML Attributes

| Method | Signature | Description |
|---|---|---|
| `title` | `Element title(String text)` | Sets the tooltip text (`title` attribute). |
| `tabIndex` | `Element tabIndex(int index)` | Sets the `tabindex` attribute for keyboard navigation order. |
| `role` | `Element role(String role)` | Sets the `role` ARIA attribute (e.g. "button", "dialog"). |
| `aria` | `Element aria(String name, String value)` | Sets an `aria-*` attribute (auto-prefixed). |
| `hidden` | `Element hidden(boolean hidden)` | Sets the HTML `hidden` attribute (not CSS `display`). |
| `draggable` | `Element draggable(boolean draggable)` | Sets the `draggable` attribute. |
| `contentEditable` | `Element contentEditable(boolean editable)` | Sets the `contenteditable` attribute. |
| `spellcheck` | `Element spellcheck(boolean check)` | Sets the `spellcheck` attribute. |

```java
// Accessible progress bar
doc.create("div")
    .role("progressbar")
    .aria("valuenow", "75")
    .aria("valuemin", "0")
    .aria("valuemax", "100")
    .tabIndex(0)
    .title("75% complete");

// Draggable card
doc.create("div")
    .className("card")
    .draggable(true)
    .onDragStart(e -> startDrag(e));

// Editable region
doc.create("div")
    .contentEditable(true)
    .spellcheck(true)
    .text("Click to edit...");
```

---

## String-Based Event Registration

The `on()` method provides a jQuery-style syntax for attaching event listeners using string event names. It resolves the string to the corresponding typed `EventType` and registers the handler.

### Method

| Method | Signature | Description |
|---|---|---|
| `on` | `Element on(String event, EventHandler<? extends Event> handler)` | Registers an event handler by event name string. Throws `IllegalArgumentException` for unrecognized names. |

### Supported Event Names

| Category | Event Names |
|---|---|
| **Mouse** | `"click"`, `"dblclick"`, `"mousedown"`, `"mouseup"`, `"mousemove"`, `"mouseenter"`, `"mouseleave"`, `"contextmenu"` |
| **Keyboard** | `"keydown"`, `"keyup"`, `"keypress"` |
| **Input** | `"input"`, `"change"` |
| **Focus** | `"focus"`, `"blur"`, `"focusin"`, `"focusout"` |
| **Scroll** | `"scroll"` |
| **Drag** | `"dragstart"`, `"drag"`, `"dragend"`, `"dragenter"`, `"dragover"`, `"dragleave"`, `"drop"` |

### Examples

```java
// Click handler
doc.create("button").text("Save").on("click", e -> save());

// Hover effect
doc.create("div").className("card")
    .on("mouseenter", e -> highlight())
    .on("mouseleave", e -> unhighlight());

// Drag and drop
doc.create("div").draggable(true)
    .on("dragstart", e -> startDrag(e))
    .on("dragend", e -> endDrag(e));
```

---

## Typed Event Convenience Methods

For the most common event types, the `Element` interface provides typed convenience methods that offer better type safety and more concise code than `addEventHandler()` or `on()`.

### Mouse Events

| Method | Signature |
|---|---|
| `onClick` | `Element onClick(EventHandler<? super MouseEvent> handler)` |
| `onDblClick` | `Element onDblClick(EventHandler<? super MouseEvent> handler)` |
| `onMouseDown` | `Element onMouseDown(EventHandler<? super MouseEvent> handler)` |
| `onMouseUp` | `Element onMouseUp(EventHandler<? super MouseEvent> handler)` |
| `onMouseMove` | `Element onMouseMove(EventHandler<? super MouseEvent> handler)` |
| `onMouseEnter` | `Element onMouseEnter(EventHandler<? super MouseEvent> handler)` |
| `onMouseLeave` | `Element onMouseLeave(EventHandler<? super MouseEvent> handler)` |
| `onContextMenu` | `Element onContextMenu(EventHandler<? super MouseEvent> handler)` |

### Keyboard Events

| Method | Signature |
|---|---|
| `onKeyDown` | `Element onKeyDown(EventHandler<? super KeyEvent> handler)` |
| `onKeyUp` | `Element onKeyUp(EventHandler<? super KeyEvent> handler)` |

### Input Events

| Method | Signature |
|---|---|
| `onInput` | `Element onInput(EventHandler<? super InputEvent> handler)` |
| `onChange` | `Element onChange(EventHandler<? super InputEvent> handler)` |

### Focus Events

| Method | Signature |
|---|---|
| `onFocus` | `Element onFocus(EventHandler<? super FocusEvent> handler)` |
| `onBlur` | `Element onBlur(EventHandler<? super FocusEvent> handler)` |

### Scroll Events

| Method | Signature |
|---|---|
| `onScroll` | `Element onScroll(EventHandler<? super ScrollEvent> handler)` |

### Drag Events

| Method | Signature |
|---|---|
| `onDragStart` | `Element onDragStart(EventHandler<? super DragEvent> handler)` |
| `onDrag` | `Element onDrag(EventHandler<? super DragEvent> handler)` |
| `onDragEnd` | `Element onDragEnd(EventHandler<? super DragEvent> handler)` |
| `onDragEnter` | `Element onDragEnter(EventHandler<? super DragEvent> handler)` |
| `onDragOver` | `Element onDragOver(EventHandler<? super DragEvent> handler)` |
| `onDragLeave` | `Element onDragLeave(EventHandler<? super DragEvent> handler)` |
| `onDrop` | `Element onDrop(EventHandler<? super DragEvent> handler)` |

### Examples

```java
// Button with click handler -- fully typed, no casts needed
doc.create("button")
    .className("btn", "btn-primary")
    .text("Save")
    .onClick(e -> {
        System.out.println("Clicked at: " + e.getClientX() + ", " + e.getClientY());
        saveData();
    });

// Input with validation
doc.create("input")
    .attr("type", "email")
    .attr("placeholder", "Enter email")
    .onInput(e -> {
        String value = e.getValue();
        boolean valid = value != null && value.contains("@");
        doc.byId("email-error").setVisible(!valid);
    })
    .onKeyDown(e -> {
        if ("Enter".equals(e.getKey())) submitForm();
    });

// Tooltip with mouse events
doc.create("div")
    .className("tooltip-trigger")
    .text("Hover me")
    .onMouseEnter(e -> showTooltip())
    .onMouseLeave(e -> hideTooltip());

// Draggable item
doc.create("div")
    .className("drag-item")
    .draggable(true)
    .text("Drag me")
    .onDragStart(e -> {
        System.out.println("Drag started at: " + e.getClientX() + ", " + e.getClientY());
    })
    .onDragEnd(e -> System.out.println("Drag ended"));

// Scrollable container
doc.create("div")
    .className("scroll-container")
    .style("overflow", "auto")
    .style("height", "400px")
    .onScroll(e -> {
        double scrollY = e.getElementScrollTop();
        doc.byId("scroll-indicator").text("Scrolled: " + (int) scrollY + "px");
    });
```

### Event Registration Comparison

Three ways to register the same click handler:

```java
// 1. Type-safe with EventType constant (most verbose, full control)
element.addEventHandler(MouseEvent.CLICK, event -> handleClick(event));

// 2. String-based (jQuery-style, concise)
element.on("click", event -> handleClick(event));

// 3. Typed convenience method (most concise, fully typed)
element.onClick(event -> handleClick(event));
```

All three are equivalent. Use whichever fits your style -- convenience methods for quick wiring, `addEventHandler` when you need the `EventRegistration` return value for later removal.

---

## Typed Element Interfaces

Each typed interface extends `Element` and adds methods specific to that HTML element type.

### Input -- `<input>` and `<textarea>` Elements

**Interface:** `xss.it.jux.dom.Input`

| Method | Signature | Description |
|---|---|---|
| `getValue` | `String getValue()` | Returns the current value. |
| `setValue` | `Input setValue(String value)` | Sets the value. |
| `getType` | `String getType()` | Returns the input type (`"text"`, `"checkbox"`, `"password"`, etc.). |
| `setType` | `Input setType(String type)` | Sets the input type. |
| `getPlaceholder` | `String getPlaceholder()` | Returns the placeholder text. |
| `setPlaceholder` | `Input setPlaceholder(String placeholder)` | Sets the placeholder text. |
| `isChecked` | `boolean isChecked()` | Returns `true` if checked (for checkboxes and radio buttons). |
| `setChecked` | `Input setChecked(boolean checked)` | Sets the checked state. |
| `isReadOnly` | `boolean isReadOnly()` | Returns `true` if read-only. |
| `setReadOnly` | `Input setReadOnly(boolean readOnly)` | Sets the read-only state. |
| `getMaxLength` | `int getMaxLength()` | Returns the max length, or `-1` if not set. |
| `setMaxLength` | `Input setMaxLength(int maxLength)` | Sets the max length. Use `-1` to remove. |
| `select` | `Input select()` | Selects all text content. |

```java
Input emailField = doc.byId("email").as(Input.class);
emailField.setType("email")
          .setPlaceholder("user@example.com")
          .setMaxLength(255);

// Read the value
String email = emailField.getValue();

// Checkbox
Input agreeBox = doc.byId("agree-checkbox").as(Input.class);
agreeBox.setChecked(true);
if (agreeBox.isChecked()) {
    System.out.println("User agreed");
}

// Select all text for easy replacement
Input searchField = doc.byId("search").as(Input.class);
searchField.select();
```

### Image -- `<img>` Elements

**Interface:** `xss.it.jux.dom.Image`

| Method | Signature | Description |
|---|---|---|
| `getSrc` | `String getSrc()` | Returns the `src` URL. |
| `setSrc` | `Image setSrc(String src)` | Sets the `src` URL. |
| `getAlt` | `String getAlt()` | Returns the `alt` text. |
| `setAlt` | `Image setAlt(String alt)` | Sets the `alt` text. |
| `getNaturalWidth` | `int getNaturalWidth()` | Returns the intrinsic width in pixels (0 if not loaded). |
| `getNaturalHeight` | `int getNaturalHeight()` | Returns the intrinsic height in pixels (0 if not loaded). |
| `isComplete` | `boolean isComplete()` | Returns `true` if the image has finished loading. |

```java
Image avatar = doc.byId("user-avatar").as(Image.class);
avatar.setSrc("/images/default-avatar.png")
      .setAlt("User avatar");

if (avatar.isComplete()) {
    System.out.println("Image dimensions: "
        + avatar.getNaturalWidth() + "x" + avatar.getNaturalHeight());
}
```

### Form -- `<form>` Elements

**Interface:** `xss.it.jux.dom.Form`

| Method | Signature | Description |
|---|---|---|
| `getAction` | `String getAction()` | Returns the form action URL. |
| `setAction` | `Form setAction(String action)` | Sets the form action URL. |
| `getMethod` | `String getMethod()` | Returns the HTTP method (`"GET"`, `"POST"`). |
| `setMethod` | `Form setMethod(String method)` | Sets the HTTP method. |
| `submit` | `void submit()` | Submits the form. |
| `reset` | `void reset()` | Resets all controls to their default values. |

```java
Form loginForm = doc.querySelector("form#login").as(Form.class);
loginForm.setAction("/api/login")
         .setMethod("POST");

// Reset the form
loginForm.reset();

// Note: In Jux apps, you typically handle submission via IPC commands
// rather than traditional form submission. Use event handlers instead:
doc.byId("login-btn").onClick(event -> {
    Input username = doc.byId("username").as(Input.class);
    Input password = doc.byId("password").as(Input.class);
    // Handle login via IPC...
});
```

### Anchor -- `<a>` Elements

**Interface:** `xss.it.jux.dom.Anchor`

| Method | Signature | Description |
|---|---|---|
| `getHref` | `String getHref()` | Returns the `href` URL. |
| `setHref` | `Anchor setHref(String href)` | Sets the `href` URL. |
| `getTarget` | `String getTarget()` | Returns the `target` attribute (`"_blank"`, `"_self"`, etc.). |
| `setTarget` | `Anchor setTarget(String target)` | Sets the `target` attribute. |

```java
Anchor link = doc.byId("docs-link").as(Anchor.class);
link.setHref("https://docs.example.com")
    .setTarget("_blank");

String url = link.getHref();
```

### Select -- `<select>` Elements

**Interface:** `xss.it.jux.dom.Select`

| Method | Signature | Description |
|---|---|---|
| `getSelectedIndex` | `int getSelectedIndex()` | Returns the zero-based index of the selected option, or `-1`. |
| `setSelectedIndex` | `Select setSelectedIndex(int index)` | Sets the selected option by index. |
| `getSelectedValue` | `String getSelectedValue()` | Returns the value of the selected option, or empty string. |
| `isMultiple` | `boolean isMultiple()` | Returns `true` if multiple selection is enabled. |
| `setMultiple` | `Select setMultiple(boolean multiple)` | Sets whether multiple selection is allowed. |

```java
Select countrySelect = doc.byId("country").as(Select.class);

// Get the currently selected value
String country = countrySelect.getSelectedValue();
int index = countrySelect.getSelectedIndex();

// Select the third option
countrySelect.setSelectedIndex(2);

// Enable multi-select
countrySelect.setMultiple(true);
```

### Video -- `<video>` and `<audio>` Elements

**Interface:** `xss.it.jux.dom.Video`

| Method | Signature | Description |
|---|---|---|
| `getSrc` | `String getSrc()` | Returns the media source URL. |
| `setSrc` | `Video setSrc(String src)` | Sets the media source URL. |
| `play` | `Video play()` | Starts playback. |
| `pause` | `Video pause()` | Pauses playback. |
| `isPaused` | `boolean isPaused()` | Returns `true` if paused. |
| `getCurrentTime` | `double getCurrentTime()` | Returns the current playback position in seconds. |
| `setCurrentTime` | `Video setCurrentTime(double time)` | Seeks to a position in seconds. |
| `getDuration` | `double getDuration()` | Returns the total duration in seconds (or `NaN` if unknown). |
| `getVolume` | `double getVolume()` | Returns the volume (0.0 to 1.0). |
| `setVolume` | `Video setVolume(double volume)` | Sets the volume (0.0 to 1.0). |
| `isMuted` | `boolean isMuted()` | Returns `true` if muted. |
| `setMuted` | `Video setMuted(boolean muted)` | Sets the muted state. |

```java
Video player = doc.byId("video-player").as(Video.class);
player.setSrc("/media/intro.mp4")
      .setVolume(0.8)
      .play();

// Seek to 30 seconds
player.setCurrentTime(30.0);

// Check playback state
if (!player.isPaused()) {
    System.out.println("Playing at " + player.getCurrentTime()
        + " / " + player.getDuration() + " seconds");
}

// Mute
player.setMuted(true);
```

### Canvas -- `<canvas>` Elements

**Interface:** `xss.it.jux.dom.Canvas`

| Method | Signature | Description |
|---|---|---|
| `getCanvasWidth` | `int getCanvasWidth()` | Returns the drawing surface width in pixels. |
| `setCanvasWidth` | `Canvas setCanvasWidth(int width)` | Sets the drawing surface width. |
| `getCanvasHeight` | `int getCanvasHeight()` | Returns the drawing surface height in pixels. |
| `setCanvasHeight` | `Canvas setCanvasHeight(int height)` | Sets the drawing surface height. |
| `toDataURL` | `String toDataURL(String type)` | Exports canvas content as a data URL (e.g., `"image/png"`). |

```java
Canvas canvas = doc.byId("drawing-area").as(Canvas.class);
canvas.setCanvasWidth(800)
      .setCanvasHeight(600);

// Export the canvas as a PNG data URL
String dataUrl = canvas.toDataURL("image/png");
System.out.println("Canvas exported: " + dataUrl.substring(0, 40) + "...");

// Draw on the canvas via raw JS
canvas.evaluate("var ctx = $el.getContext('2d');"
    + "ctx.fillStyle = 'blue';"
    + "ctx.fillRect(10, 10, 100, 100);");
```

---

## Fluent Chaining Patterns

### Traditional Chaining (works on all elements)

```java
doc.createElement("div")
   .setId("notification")
   .addClass("toast")
   .addClass("toast-success")
   .setStyle("opacity", "0")
   .setStyle("transition", "opacity 0.3s ease")
   .setInnerHtml("<strong>Success!</strong> Your changes have been saved.")
   .setVisible(true);
```

### Concise Builder Syntax (convenience methods, ideal with `create()`)

```java
doc.create("div")
   .id("notification")
   .className("toast", "toast-success")
   .style("opacity", "0")
   .style("transition", "opacity 0.3s ease")
   .text("Your changes have been saved.")
   .onClick(e -> dismiss());
```

### Declarative Tree Building

```java
Element nav = doc.create("nav").className("sidebar").children(
    doc.create("a").className("nav-item", "active").text("Dashboard")
        .attr("href", "#dashboard")
        .onClick(e -> navigateTo("dashboard")),
    doc.create("a").className("nav-item").text("Settings")
        .attr("href", "#settings")
        .onClick(e -> navigateTo("settings")),
    doc.create("a").className("nav-item").text("Profile")
        .attr("href", "#profile")
        .onClick(e -> navigateTo("profile"))
);

doc.byId("sidebar-container").setInnerHtml(nav);
```

The only methods that break the chain are those that return a value (`getTagName()`, `getAttribute()`, `getInnerHtml()`, etc.) or `void` methods like `remove()`.
