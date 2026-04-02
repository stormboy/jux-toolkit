# Component System

[< Back to jux-dom](README.md) | [Documentation Index](../README.md)

---

## Overview

The jux-dom component system lets you build reusable, self-contained UI pieces by pairing an HTML template file with Java logic. Each component is a class that extends `JuxComponent` and is annotated with `@Component` to declare its HTML template path. Components are mounted into container elements in the document and have a clear lifecycle: mount, interact, unmount.

This pattern is particularly useful for page-based navigation, sidebar panels, modal content, and any UI region that gets swapped in and out during the application's lifetime.

All rendering is handled by the native webview powered by [Tauri's](https://tauri.app/) `wry` and `tao` crates -- a world-class foundation built by some of the best developers in the open-source community.

---

## JuxComponent Abstract Class

**Package:** `xss.it.jux.dom.component`

`JuxComponent` is the abstract base class for all components. Subclasses implement `onMount()` to wire up event handlers and dynamic behavior after the template is injected into the DOM.

### Lifecycle Methods

| Method | Signature | Description |
|---|---|---|
| `onMount` | `protected abstract void onMount(Element root, Document document)` | Called after the HTML template has been injected into the container. Override this to register event handlers, populate content, and set up bindings. |
| `onUnmount` | `protected void onUnmount()` | Called when the component is being removed. Override to clean up resources, timers, or external subscriptions. Default implementation does nothing. |

### State Methods

| Method | Signature | Description |
|---|---|---|
| `getRoot` | `public final Element getRoot()` | Returns the container element this component is mounted into, or `null` if not mounted. |
| `getDocument` | `public final Document getDocument()` | Returns the document this component is mounted in, or `null` if not mounted. |
| `isMounted` | `public final boolean isMounted()` | Returns `true` if the component is currently mounted. |

### Actions

| Method | Signature | Description |
|---|---|---|
| `unmount` | `public final void unmount()` | Unmounts the component: calls `onUnmount()`, clears the container's content, and resets internal state. No-op if not mounted. |
| `mount` | `public final void mount(Element container, Document document, String html)` | Called by the framework to inject the template and trigger `onMount()`. Not typically called by application code -- use `document.setContent()` instead. |

---

## The @Component Annotation

**Package:** `xss.it.jux.core.annotation`

The `@Component` annotation declares the HTML template path for a component.

```java
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Component {
    /**
     * Path to the HTML template file, relative to the resource directory.
     * Example: "components/sidebar.html"
     */
    String path();
}
```

### Template Path Resolution

The `path` attribute specifies the location of the HTML template file relative to the application's resource directory. When `document.setContent()` is called, the framework reads this file from disk and injects its content into the container element.

---

## Component Lifecycle

The lifecycle of a `JuxComponent` follows these steps:

```
1. Application creates component:     new DashboardPage()
2. Application mounts component:      doc.setContent("main", component)
3. Framework reads HTML template:      loads from @Component.path()
4. Framework injects into container:   container.setInnerHtml(templateMarkup)
5. Framework executes <script> tags:   doc.executeScript(scriptContent)
6. Framework calls onMount():          component.onMount(container, doc)
7. Component is now active and interactive
   ...
8. Application replaces or removes:    doc.setContent("main", otherComponent)
                                       or doc.clearContent("main")
9. Framework calls onUnmount():        component.onUnmount()
10. Framework clears container:        container.setInnerHtml("")
```

**Key detail about `<script>` tags:** Since `innerHTML` does not execute `<script>` tags, the framework automatically extracts script contents from the template and executes them separately via `document.executeScript()` before calling `onMount()`. This means your templates can include inline JavaScript that runs when the component mounts.

---

## Creating a Component

### Step 1: Write the HTML Template

Create an HTML template file in your resources directory. The template contains the markup that will be injected into the container element.

**`resources/components/dashboard.html`**
```html
<div class="dashboard">
    <header class="dashboard-header">
        <h1 id="dashboard-title">Dashboard</h1>
        <span id="last-updated" class="subtitle"></span>
    </header>

    <div class="stats-grid">
        <div class="stat-card" id="stat-users">
            <span class="stat-label">Users</span>
            <span class="stat-value" id="user-count">--</span>
        </div>
        <div class="stat-card" id="stat-revenue">
            <span class="stat-label">Revenue</span>
            <span class="stat-value" id="revenue-total">--</span>
        </div>
    </div>

    <button id="refresh-btn" class="btn btn-primary">Refresh</button>
</div>
```

### Step 2: Create the Java Component Class

```java
import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.MouseEvent;

@Component(path = "components/dashboard.html")
public class DashboardPage extends JuxComponent {

    @Override
    protected void onMount(Element root, Document document) {
        // root is the container element this component was mounted into.
        // document is the full Document for the window.

        // Set initial content
        document.byId("last-updated").setInnerText("Last updated: just now");
        document.byId("user-count").setInnerText("1,234");
        document.byId("revenue-total").setInnerText("$56,789");

        // Register event handlers
        document.byId("refresh-btn").addEventHandler(MouseEvent.CLICK, event -> {
            refreshStats(document);
        });
    }

    @Override
    protected void onUnmount() {
        // Clean up any resources, cancel timers, etc.
        System.out.println("Dashboard unmounted");
    }

    private void refreshStats(Document doc) {
        doc.byId("last-updated").setInnerText("Last updated: refreshing...");
        // Fetch new data and update the UI...
        doc.byId("user-count").setInnerText("1,256");
        doc.byId("revenue-total").setInnerText("$57,102");
        doc.byId("last-updated").setInnerText("Last updated: just now");
    }
}
```

### Step 3: Mount the Component

```java
@Override
public void start(Window window) {
    window.setTitle("My App");
    window.setSize(1024, 768);

    window.documentProperty().addListener((obs, oldDoc, newDoc) -> {
        if (newDoc != null) {
            // Mount the dashboard into the #main-content container
            newDoc.setContent("main-content", new DashboardPage());
        }
    });

    window.show();
}
```

---

## Page Navigation Pattern

The most common use of components is building page-based navigation where different pages are swapped into a main content area.

```java
public class MyApp extends Application<Window> {

    private Document doc;

    @Override
    public void start(Window window) {
        window.setTitle("Multi-Page App");
        window.setSize(1024, 768);

        window.documentProperty().addListener((obs, oldDoc, newDoc) -> {
            if (newDoc != null) {
                doc = newDoc;
                setupNavigation(newDoc);
                navigateTo("dashboard");
            }
        });

        window.show();
    }

    private void setupNavigation(Document doc) {
        doc.byId("nav-dashboard").addEventHandler(MouseEvent.CLICK, e -> {
            navigateTo("dashboard");
        });
        doc.byId("nav-settings").addEventHandler(MouseEvent.CLICK, e -> {
            navigateTo("settings");
        });
        doc.byId("nav-profile").addEventHandler(MouseEvent.CLICK, e -> {
            navigateTo("profile");
        });
    }

    private void navigateTo(String page) {
        // Highlight the active nav item
        doc.select(".nav-item").forEach(item -> item.removeClass("active"));
        doc.byId("nav-" + page).addClass("active");

        // Swap the content -- previous component is auto-unmounted
        switch (page) {
            case "dashboard" -> doc.setContent("main-content", new DashboardPage());
            case "settings"  -> doc.setContent("main-content", new SettingsPage());
            case "profile"   -> doc.setContent("main-content", new ProfilePage());
        }
    }
}
```

The corresponding HTML layout:

```html
<body>
    <nav class="sidebar">
        <a id="nav-dashboard" class="nav-item">Dashboard</a>
        <a id="nav-settings" class="nav-item">Settings</a>
        <a id="nav-profile" class="nav-item">Profile</a>
    </nav>
    <main id="main-content">
        <!-- Components are mounted here -->
    </main>
</body>
```

---

## Component with Constructor Parameters

Components are regular Java classes, so you can pass data through the constructor.

```java
@Component(path = "components/user-card.html")
public class UserCard extends JuxComponent {

    private final String username;
    private final String avatarUrl;

    public UserCard(String username, String avatarUrl) {
        this.username = username;
        this.avatarUrl = avatarUrl;
    }

    @Override
    protected void onMount(Element root, Document document) {
        document.byId("card-username").setInnerText(username);
        document.byId("card-avatar").as(Image.class).setSrc(avatarUrl);
    }
}

// Usage:
doc.setContent("user-panel", new UserCard("alice", "/images/alice.png"));
```

---

## Component with Event Handlers and Cleanup

When a component registers event handlers or external resources, it should clean them up in `onUnmount()`.

```java
@Component(path = "components/chat-panel.html")
public class ChatPanel extends JuxComponent {

    private final List<EventRegistration> registrations = new ArrayList<>();
    private volatile boolean polling = true;

    @Override
    protected void onMount(Element root, Document document) {
        // Register handlers and store registrations for cleanup
        registrations.add(
            document.byId("send-btn").addEventHandler(MouseEvent.CLICK, event -> {
                sendMessage(document);
            })
        );

        registrations.add(
            document.byId("message-input").addEventHandler(KeyEvent.KEYDOWN, event -> {
                if ("Enter".equals(event.getKey())) {
                    sendMessage(document);
                }
            })
        );

        // Start a background polling task
        Thread.startVirtualThread(() -> {
            while (polling) {
                try {
                    Thread.sleep(5000);
                    if (isMounted()) {
                        loadNewMessages(document);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
    }

    @Override
    protected void onUnmount() {
        // Stop polling
        polling = false;

        // Remove all event handlers
        registrations.forEach(EventRegistration::remove);
        registrations.clear();

        System.out.println("Chat panel cleaned up");
    }

    private void sendMessage(Document doc) {
        Input input = doc.byId("message-input").as(Input.class);
        String message = input.getValue();
        if (message != null && !message.isBlank()) {
            doc.byId("chat-messages").appendHtml(
                "<div class='message'>" + message + "</div>"
            );
            input.setValue("");
        }
    }

    private void loadNewMessages(Document doc) {
        // Fetch and display new messages...
    }
}
```

---

## Multiple Component Regions

An application can have multiple container regions, each hosting its own component.

```java
// Mount different components into different containers
doc.setContent("sidebar", new NavigationSidebar());
doc.setContent("main-content", new DashboardPage());
doc.setContent("footer-panel", new StatusBar());

// Replace just one region
doc.setContent("main-content", new SettingsPage());
// sidebar and footer-panel remain unchanged

// Clear a region without replacing it
doc.clearContent("footer-panel");
```

---

## Checking Component State

You can query a component's state at any time using the state methods.

```java
DashboardPage dashboard = new DashboardPage();

// Before mounting
System.out.println(dashboard.isMounted());    // false
System.out.println(dashboard.getRoot());      // null
System.out.println(dashboard.getDocument());  // null

// After mounting
doc.setContent("main", dashboard);
System.out.println(dashboard.isMounted());    // true
System.out.println(dashboard.getRoot());      // the #main container element
System.out.println(dashboard.getDocument());  // the document

// After unmounting
dashboard.unmount();
System.out.println(dashboard.isMounted());    // false
```

---

## HTML Template Guidelines

1. **No outer wrapping element required** -- the template content is injected as the innerHTML of the container element, so the container itself acts as the wrapper.

2. **Use unique IDs within the template** -- since all elements share the same document, use distinctive IDs to avoid collisions between components.

3. **`<script>` tags are executed** -- inline scripts in the template are automatically extracted and executed via `document.executeScript()` when the component mounts. This is useful for initializing JavaScript libraries or setting up client-side state.

4. **CSS can be included** -- use `<style>` tags or link to external stylesheets. Be mindful that styles are global to the document.

5. **Keep templates focused** -- each component should represent a single UI concern. Break large UIs into multiple components mounted in separate containers.

Example template with a script:

```html
<div class="timer-widget">
    <span id="timer-display">00:00</span>
    <button id="timer-start">Start</button>
    <button id="timer-stop">Stop</button>
</div>

<script>
    // This script runs when the component mounts
    console.log('Timer widget initialized');
</script>
```
