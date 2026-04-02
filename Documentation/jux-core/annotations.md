# Annotations

[< Back to jux-core](README.md) | [Documentation Index](../README.md)

> `@Component` marks Java classes as DOM components backed by HTML templates. `@JuxThread` documents methods that must run on the native UI thread.

---

## Table of Contents

1. [Overview](#overview)
2. [@Component](#component)
3. [@JuxThread](#juxthread)
4. [Integration with jux-dom](#integration-with-jux-dom)
5. [Complete Examples](#complete-examples)

---

## Overview

The `xss.it.jux.core.annotation` package provides two annotations used throughout the Jux Toolkit framework:

| Annotation | Target | Retention | Purpose |
|------------|--------|-----------|---------|
| `@Component` | `TYPE` (classes) | `RUNTIME` | Marks a class as a DOM component backed by an HTML template |
| `@JuxThread` | `METHOD`, `CONSTRUCTOR` | `RUNTIME` | Documents that the annotated method must be called on the Jux UI thread |

Both annotations are `@Documented`, meaning they appear in generated Javadoc output.

---

## @Component

```java
package xss.it.jux.core.annotation;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Documented
public @interface Component {
    String path();
    String selector() default "";
}
```

### Purpose

`@Component` marks a Java class as a DOM component that is backed by an HTML template file. The Jux Toolkit discovers these annotations at runtime and uses them to:

1. Load the HTML template from the classpath
2. Mount the component's HTML into the DOM at the specified CSS selector
3. Wire up the component lifecycle (`onMount`, `onUnmount`)

### Attributes

#### path() -- Required

```java
String path();
```

The classpath path to the HTML template for this component. The path should start with `"/"` and refer to a resource on the classpath (typically under `src/main/resources/`).

**Examples:**
- `@Component(path = "/components/sidebar.html")`
- `@Component(path = "/views/dashboard.html")`
- `@Component(path = "/ui/nav/header.html")`

The template file contains the HTML markup that will be injected into the DOM when the component is mounted. It can include any valid HTML, CSS (via `<style>` tags), and JavaScript (via `<script>` tags).

#### selector() -- Optional

```java
String selector() default "";
```

An optional CSS selector specifying where this component should be mounted in the DOM tree. If empty (the default), the component is responsible for managing its own mounting point.

**Examples:**
- `@Component(path = "/comp.html", selector = "#sidebar")` -- mounts into the element with id `sidebar`
- `@Component(path = "/comp.html", selector = ".main-content")` -- mounts into the first element with class `main-content`
- `@Component(path = "/comp.html", selector = "")` -- no auto-mount point; component manages its own placement

### Usage

```java
import xss.it.jux.core.annotation.Component;

// Minimal -- just the template path
@Component(path = "/components/sidebar.html")
public class Sidebar extends xss.it.jux.dom.component.Component {

    @Override
    protected void onMount(Element root, Document document) {
        // Called after the component's HTML is mounted in the DOM
        root.find(".nav-item").addEventHandler(MouseEvent.CLICK, e -> {
            System.out.println("Navigation item clicked");
        });
    }

    @Override
    protected void onUnmount() {
        // Called before the component is removed from the DOM
        System.out.println("Sidebar unmounted");
    }
}
```

```java
// With an explicit mount point
@Component(path = "/components/header.html", selector = "#app-header")
public class Header extends xss.it.jux.dom.component.Component {

    @Override
    protected void onMount(Element root, Document document) {
        // The component's HTML has been injected into the #app-header element
        root.byId("logo").addEventHandler(MouseEvent.CLICK, e -> {
            // Navigate to home
        });
    }
}
```

### Template File Example

The HTML template referenced by `path()` is a standard HTML fragment:

```html
<!-- src/main/resources/components/sidebar.html -->
<nav class="sidebar">
    <div class="sidebar-header">
        <h2>Navigation</h2>
    </div>
    <ul class="nav-list">
        <li class="nav-item" data-page="home">Home</li>
        <li class="nav-item" data-page="settings">Settings</li>
        <li class="nav-item" data-page="about">About</li>
    </ul>
</nav>
```

---

## @JuxThread

```java
package xss.it.jux.core.annotation;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.CONSTRUCTOR})
@Documented
public @interface JuxThread { }
```

### Purpose

`@JuxThread` is a documentation annotation that indicates the annotated method or constructor **must be called on the Jux UI thread**. The Jux UI thread is the OS main thread that runs the native event loop (powered by Tauri's `tao` crate -- AppKit on macOS, Win32 on Windows, GTK on Linux). It is always a platform thread, never a virtual thread.

This annotation does **not** enforce thread checking automatically -- it serves as a marker for developers and tools. Methods annotated with `@JuxThread` should guard themselves with `Platform.checkJuxThread()` at entry.

### Usage

```java
import xss.it.jux.core.annotation.JuxThread;
import xss.it.jux.core.Platform;

public class WindowManager {

    // This method must be called on the UI thread
    @JuxThread
    public void setTitle(String title) {
        Platform.checkJuxThread(); // Runtime enforcement
        // ... safe to make native calls
        nativeSetTitle(title);
    }

    // Constructor that must run on the UI thread
    @JuxThread
    public WindowManager() {
        Platform.checkJuxThread();
        // ... initialize native resources
    }

    // This method is safe from any thread
    public String getTitle() {
        // No @JuxThread -- can be called from anywhere
        return currentTitle;
    }
}
```

### When to Use @JuxThread

Annotate a method with `@JuxThread` when it:

- Makes direct native FFI calls that require the OS main thread
- Modifies native window state (title, size, position, visibility)
- Interacts with the native event loop
- Creates or destroys native resources (windows, webviews, menus)

### Calling @JuxThread Methods from Background Threads

If you need to call a `@JuxThread` method from a background or virtual thread, use `Platform.runLater()` or `Platform.runAndWait()`:

```java
// From a virtual thread (e.g., an IPC command handler)
Platform.runLater(() -> {
    windowManager.setTitle("Updated from IPC handler");
});

// Or if you need to wait for completion
Platform.runAndWait(() -> {
    windowManager.setTitle("Updated synchronously");
});
```

---

## Integration with jux-dom

The `@Component` annotation defined in `jux-core` integrates with the component system in `jux-dom`. Here is the full picture of how a component flows from annotation to mounted DOM element.

### Step 1: Define the Component

```java
import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.component.Component as JuxComponent;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.event.MouseEvent;
import xss.it.jux.dom.event.InputEvent;
import xss.it.jux.dom.event.EventRegistration;

@Component(path = "/components/search-bar.html", selector = "#search-container")
public class SearchBar extends JuxComponent {

    private EventRegistration inputReg;
    private EventRegistration buttonReg;

    @Override
    protected void onMount(Element root, Document document) {
        // Register event handlers on elements within the component
        inputReg = root.find("input[type='text']")
            .addEventHandler(InputEvent.INPUT, event -> {
                String query = event.getValue();
                System.out.println("Search query: " + query);
            });

        buttonReg = root.find("button.search-btn")
            .addEventHandler(MouseEvent.CLICK, event -> {
                String query = root.find("input[type='text']")
                    .as(xss.it.jux.dom.InputElement.class)
                    .getValue();
                performSearch(query);
            });
    }

    @Override
    protected void onUnmount() {
        // Clean up event handlers
        if (inputReg != null) inputReg.remove();
        if (buttonReg != null) buttonReg.remove();
    }

    private void performSearch(String query) {
        // Application-specific search logic
        System.out.println("Searching for: " + query);
    }
}
```

### Step 2: Create the Template

```html
<!-- src/main/resources/components/search-bar.html -->
<div class="search-bar">
    <input type="text" placeholder="Search..." class="search-input" />
    <button class="search-btn">Search</button>
</div>
```

### Step 3: Mount the Component

```java
import xss.it.jux.ui.Application;
import xss.it.jux.ui.gui.Window;

public class MyApp extends Application<Window> {

    @Override
    public void start(Window window) throws Exception {
        window.setTitle("Search Demo");
        window.setSize(800, 600);

        // When the document is ready, mount the component
        window.documentProperty().addListener((obs, oldDoc, newDoc) -> {
            if (newDoc != null) {
                newDoc.mount(new SearchBar());
            }
        });

        window.show();
    }

    public static void main(String[] args) {
        launch(MyApp.class, args);
    }
}
```

### Step 4: Host Page HTML

```html
<!-- src/main/resources/web/index.html -->
<!DOCTYPE html>
<html>
<head>
    <title>Search Demo</title>
</head>
<body>
    <!-- The SearchBar component will be mounted here -->
    <div id="search-container"></div>

    <div id="results">
        <!-- Search results appear here -->
    </div>
</body>
</html>
```

---

## Complete Examples

### Multi-Component Application

```java
import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.component.Component as JuxComponent;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.event.MouseEvent;

// Header component -- mounts into #header
@Component(path = "/components/header.html", selector = "#header")
public class AppHeader extends JuxComponent {

    @Override
    protected void onMount(Element root, Document document) {
        root.byId("menu-toggle").addEventHandler(MouseEvent.CLICK, e -> {
            document.byId("sidebar").toggleClass("collapsed");
        });
    }
}

// Footer component -- mounts into #footer
@Component(path = "/components/footer.html", selector = "#footer")
public class AppFooter extends JuxComponent {

    @Override
    protected void onMount(Element root, Document document) {
        root.find(".year").setInnerText(String.valueOf(java.time.Year.now().getValue()));
    }
}

// Application wiring
public class MultiComponentApp extends Application<Window> {

    @Override
    public void start(Window window) throws Exception {
        window.setTitle("Multi-Component Demo");
        window.setSize(1024, 768);

        window.documentProperty().addListener((obs, oldDoc, doc) -> {
            if (doc != null) {
                // Mount all components
                doc.mount(new AppHeader());
                doc.mount(new AppFooter());
            }
        });

        window.show();
    }

    public static void main(String[] args) {
        launch(MultiComponentApp.class, args);
    }
}
```

### @JuxThread with Platform Delegation

```java
import xss.it.jux.core.Platform;
import xss.it.jux.core.annotation.JuxThread;

public class NativeWindowController {

    // These methods require the UI thread
    @JuxThread
    public void showWindow() {
        Platform.checkJuxThread();
        nativeShowWindow();
    }

    @JuxThread
    public void hideWindow() {
        Platform.checkJuxThread();
        nativeHideWindow();
    }

    // Safe wrapper that handles threading automatically
    public void toggleVisibility(boolean visible) {
        if (Platform.isJuxThread()) {
            // Already on the UI thread -- call directly
            if (visible) showWindow();
            else hideWindow();
        } else {
            // On a background thread -- schedule on UI thread
            Platform.runLater(() -> {
                if (visible) showWindow();
                else hideWindow();
            });
        }
    }

    // IPC handler (runs on a virtual thread)
    public void handleToggleCommand(boolean visible) {
        // Background thread -- must delegate to UI thread
        assert Platform.isBackgroundThread();

        Platform.runAndWait(() -> {
            if (visible) showWindow();
            else hideWindow();
        });

        // At this point, the visibility change is complete
        System.out.println("Window visibility set to: " + visible);
    }
}
```
