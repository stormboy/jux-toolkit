# Window API

[< Back to jux-ui](README.md) | [Documentation Index](../README.md)

The `Window` class is the primary UI surface in Jux Toolkit. It combines a native platform window with an embedded webview for rendering HTML/CSS/JS content. All window state is exposed as **observable properties** from jux-base, so changes are automatically synchronized with the native window and fire listeners.

Under the hood, the native window and webview are powered by Tauri's `tao` (windowing) and `wry` (webview) crates -- a testament to the excellent engineering by Tauri's open-source community. Jux Toolkit wraps these through a Rust C ABI layer and Java's Panama FFI, but you never see any of that -- just clean, property-driven Java APIs.

## Class Hierarchy

```
BaseWindow  (abstract, internal — com.xss.it.jux.ui, non-exported)
    ^                ^
    |                |
  Window           Dialog<T>
(xss.it.jux.      (xss.it.jux.
 ui.gui)            ui.dialog)
```

- **`BaseWindow`** — internal abstract class providing core infrastructure: native handle management, observable properties (title, size, position, visibility, focus, etc.), webview initialization, content loading, IPC/messaging, event handling, lifecycle, DevTools, and network interception.
- **`Window`** — the primary window class, adds window state management (maximize, minimize, fullscreen), custom chrome (borderless titlebar with hit-test and Windows 11 snap layout support), context menu control, browser accelerator keys, and `requestClose()` with `implicitExit` support.
- **`Dialog<T>`** — a dialog window with an optional owner `Window`, a typed result property, and blocking `showAndWait()`. See [Dialogs, Menus & Utilities](dialogs-menus.md).

## Overview

```java
public class Window extends BaseWindow {
    // Extends BaseWindow with window state, custom chrome, and snap layouts
    // Property-driven API -- every piece of state is observable
    // Native handles are private -- never exposed
    // Thread safety: property setters sync to native on the UI thread
}
```

Windows are created by the framework during `Application.launch()`. You receive the primary window in your `start()` method. You can also subclass `Window` for custom functionality.

## Observable Properties

Every piece of window state is an observable property. When you change a property, the native window updates automatically. When native state changes (user resizes, focuses, etc.), the property updates and fires listeners.

### Title

```java
StringProperty titleProperty()
String getTitle()
void setTitle(String title)
```

The window title displayed in the title bar and taskbar. Changing this property updates the native title bar immediately.

```java
window.setTitle("My Application");

// Listen for title changes
window.titleProperty().addListener((obs, oldTitle, newTitle) -> {
    System.out.println("Title: " + oldTitle + " -> " + newTitle);
});

// Bind title to another property
SimpleStringProperty appName = new SimpleStringProperty("My App");
window.titleProperty().bind(appName);
appName.setValue("Updated App");  // window title updates automatically
```

### Size (Width and Height)

```java
DoubleProperty widthProperty()
double getWidth()
void setWidth(double value)

DoubleProperty heightProperty()
double getHeight()
void setHeight(double value)
```

The window's inner size in logical pixels. Updated automatically when the user resizes the window.

```java
window.setWidth(1024);
window.setHeight(768);

// Or use the convenience method
window.setSize(1024, 768);

// Listen for resize
window.widthProperty().addListener((obs, oldW, newW) -> {
    System.out.println("Width changed: " + oldW + " -> " + newW);
});
```

### Position (X and Y)

```java
DoubleProperty xProperty()
double getX()
void setX(double value)

DoubleProperty yProperty()
double getY()
void setY(double value)
```

The window position in logical pixels. Updated when the user moves the window.

```java
window.setX(100);
window.setY(200);

// Or use the convenience method
window.setPosition(100, 200);

// Center on screen
window.center();
```

### Minimum Size

```java
DoubleProperty minWidthProperty()
double getMinWidth()
void setMinWidth(double value)

DoubleProperty minHeightProperty()
double getMinHeight()
void setMinHeight(double value)
```

Minimum dimensions the window can be resized to.

```java
window.setMinWidth(400);
window.setMinHeight(300);
```

### Resizable

```java
BooleanProperty resizableProperty()
boolean isResizable()
void setResizable(boolean value)
```

Whether the window can be resized by the user. Default: `true`.

```java
window.setResizable(false);  // fixed-size window
```

### Decorated

```java
BooleanProperty decoratedProperty()
boolean isDecorated()
void setDecorated(boolean value)
```

Whether the window has OS decorations (title bar, borders). Default: `true`. Set to `false` for a borderless window. For custom titlebars with system integration, use `setCustomChrome(true)` instead.

```java
window.setDecorated(false);  // borderless window
```

### Always On Top

```java
BooleanProperty alwaysOnTopProperty()
boolean isAlwaysOnTop()
void setAlwaysOnTop(boolean value)
```

Whether the window stays above all other windows. Default: `false`.

```java
window.setAlwaysOnTop(true);
```

### Visible

```java
BooleanProperty visibleProperty()
boolean isVisible()
void setVisible(boolean value)
```

Whether the window is visible. Before the event loop starts, visibility changes are buffered and applied when the webview content finishes loading (prevents white flash).

```java
window.show();   // equivalent to setVisible(true)
window.hide();   // equivalent to setVisible(false)
```

**Note:** `show()` automatically initializes the webview if it has not been initialized yet.

### Focused (Read-Only)

```java
ReadOnlyBooleanProperty focusedProperty()
boolean isFocused()
```

Whether the window currently has input focus. This property is read-only -- it is updated by the OS when focus changes.

```java
window.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
    System.out.println("Focus: " + isFocused);
});
```

### Window State

```java
ObjectProperty<WindowState> windowStateProperty()
WindowState getWindowState()
void setWindowState(WindowState state)
```

A consolidated property representing the window's visual state. See the [WindowState enum](#windowstate-enum) below. Setting this property drives the native window to the corresponding state. Native state changes update the property and fire listeners.

```java
window.setWindowState(WindowState.MAXIMIZED);

window.windowStateProperty().addListener((obs, oldState, newState) -> {
    System.out.println("State: " + oldState + " -> " + newState);
});
```

### Opacity

```java
DoubleProperty opacityProperty()
double getOpacity()
void setOpacity(double value)
```

Window opacity from 0.0 (fully transparent) to 1.0 (fully opaque).

### DevTools Enabled

```java
BooleanProperty devToolsEnabledProperty()
```

Whether the browser DevTools are enabled for this window. Set before calling `show()` or `initWebView()`.

### Status Bar Enabled

```java
BooleanProperty statusBarEnabledProperty()
boolean isStatusBarEnabled()
void setStatusBarEnabled(boolean enabled)
```

The WebView2 status bar overlay in the bottom-left corner that shows page dimensions during resize and link URLs on hover. Disabled by default. Only affects Windows (WebView2).

### Document (Read-Only)

```java
ReadOnlyObjectProperty<Document> documentProperty()
Document getDocument()
```

The DOM document for this window's webview. Becomes non-null after the webview content loads (DOCUMENT_READY event). Listen for changes to know when the document is ready.

```java
window.documentProperty().addListener((obs, oldDoc, newDoc) -> {
    if (newDoc != null) {
        newDoc.getElementById("app").setInnerText("Ready!");
    }
});
```

### Custom Chrome

```java
BooleanProperty customChromeProperty()
boolean isCustomChrome()
void setCustomChrome(boolean enabled)
```

When enabled, the native titlebar is removed and your application can draw its own titlebar with HTML/CSS. Native resize borders and DWM shadows are preserved. Windows 11 snap layouts continue to work.

### Default Context Menu

```java
BooleanProperty defaultContextMenuEnabledProperty()
boolean isDefaultContextMenuEnabled()
void setDefaultContextMenuEnabled(boolean enabled)
```

Controls whether the browser's built-in right-click menu (Reload, Inspect, Copy, etc.) is shown. Default: `true`. Custom application context menus are not affected.

### Browser Accelerator Keys

```java
BooleanProperty browserAcceleratorKeysEnabledProperty()
boolean isBrowserAcceleratorKeysEnabled()
void setBrowserAcceleratorKeysEnabled(boolean enabled)
```

Controls whether browser keyboard shortcuts (F5 reload, Ctrl+R, Ctrl+L, etc.) are active. Default: `true`. Application key event handlers are not affected.

## WindowState Enum

```java
public enum WindowState {
    NORMAL,       // Restored -- not maximized, minimized, or fullscreen
    MAXIMIZED,    // Fills the work area (excluding taskbar)
    ICONIFIED,    // Minimized to the taskbar
    FULL_SCREEN   // Covers the entire screen
}
```

## Convenience Methods

### Size and Position

```java
void setSize(double width, double height)    // sets both width and height
void setPosition(double x, double y)         // sets both x and y
void center()                                // centers on the current monitor
```

### Visibility and State

```java
void show()          // auto-inits webview if needed, sets visible=true
void hide()          // sets visible=false
void minimize()      // sets windowState to ICONIFIED
void maximize()      // toggles between MAXIMIZED and NORMAL
void setFullscreen(boolean value)  // sets or clears FULL_SCREEN state
```

### State Queries

```java
boolean isMaximized()    // windowState == MAXIMIZED
boolean isMinimized()    // windowState == ICONIFIED
boolean isFullscreen()   // windowState == FULL_SCREEN
```

## Icons

```java
ObservableList<Image> getIcons()
void setIcon(Image image)
```

Window icons at various sizes. The native side creates appropriate size variants from each image. Add multiple sizes for best quality across taskbar, title bar, and alt-tab.

```java
// Add multiple icon sizes
window.getIcons().addAll(
    Image.of("/icons/icon-16.png"),
    Image.of("/icons/icon-32.png"),
    Image.of("/icons/icon-48.png"),
    Image.of("/icons/icon-256.png")
);

// Or set a single icon
window.setIcon(Image.of("/icons/app-icon.png"));

// Listen for icon changes
window.getIcons().addListener(
    (ListChangeListener.Change<? extends Image> c) -> {
        System.out.println("Icons updated");
    }
);
```

The `Image` class supports loading from classpath resources or raw byte arrays:

```java
Image icon = Image.of("/icons/app.png");       // from classpath
Image icon = Image.of(rawPngBytes);             // from byte array
```

## Content Loading

### Loading from Classpath Resources

The recommended approach. Extracts resources from the classpath to a local directory and serves them via the `jux://` protocol:

```java
// Basic -- extracts /web/ resources, loads index.html
window.loadResources("/web", "index.html");

// With app prefix -- isolates resources per application
window.loadResources("my-app", "/web", "index.html");
```

Resources are cached with SHA-256 hash verification -- extraction is skipped if resources have not changed since the last run.

### Loading a URL

```java
window.loadUrl("https://example.com");
```

Allowed schemes: `http`, `https`, `jux`, `data`, `about`. The `javascript:` and `file:` schemes are rejected for security.

### Loading Raw HTML

```java
window.loadHtml("<html><body><h1>Hello</h1></body></html>");
```

## JavaScript Evaluation

```java
// Fire-and-forget (UI thread)
window.evaluateJs("document.title = 'Updated'");

// Fire-and-forget (thread-safe, posts to UI thread)
window.evaluateJsAsync("console.log('hello')");
```

## WebView Initialization

```java
void initWebView(boolean enableDevTools)
```

Initializes the webview for this window. Usually you do not need to call this directly -- `show()` and `loadResources()` call it automatically. The `enableDevTools` parameter controls whether the DevTools inspector is available.

## DevTools

```java
void openDevTools()       // opens the inspector panel
void closeDevTools()      // closes the inspector panel
void toggleDevTools()     // toggles open/closed
```

Full browser DevTools with inspect, breakpoints, network tab, console, and more. Requires `devToolsEnabled` to be `true` (set before `initWebView()` or via `devToolsEnabledProperty()`).

```java
window.devToolsEnabledProperty().setValue(true);
window.show();
window.openDevTools();
```

## IPC: Commands and Messages

See the [IPC documentation](ipc.md) for full details. Quick reference:

```java
// Register a request/response command handler
window.command("greet", msg -> {
    String name = msg.getString("name");
    return IpcResponse.ok("Hello, " + name + "!");
});

// POJO databinding — auto-serialize/deserialize via Jackson Databind
window.command("create-user", msg -> {
    User user = msg.as(User.class);       // JSON -> POJO
    return IpcResponse.ok(user);           // POJO -> JSON
});

// Register a fire-and-forget message listener
MessageRegistration reg = window.on("user:action", msg -> {
    System.out.println("Action: " + msg.getString("type"));
});

// Typed message listener — receives a deserialized POJO
window.on("user:created", User.class, (User user) -> {
    System.out.println("New user: " + user.getName());
});

// Send a message to JavaScript (POJOs auto-serialized)
window.send("data:update", Map.of("count", 42));
window.send("user:data", myUser);  // POJO -> JSON automatically

// Emit a named event to JavaScript
window.emit("status-changed", Map.of("status", "ready"));
```

## Window Events

See the [Window Events documentation](window-events.md) for full details.

```java
// Intercept close request
window.addEventHandler(WindowEvent.CLOSE_REQUEST, event -> {
    System.out.println("Close requested");
    event.consume();  // prevent close
});

// React when the document is ready for DOM manipulation
window.addEventHandler(WindowEvent.DOCUMENT_READY, event -> {
    System.out.println("Page loaded, DOM ready");
});

// Visibility lifecycle -- fires when window is shown/hidden
window.addEventHandler(WindowEvent.WINDOW_SHOWING, event -> {
    System.out.println("About to show");
    // event.consume() would prevent showing
});

window.addEventHandler(WindowEvent.WINDOW_SHOWN, event -> {
    System.out.println("Window is now visible");
});

// Window state changes
window.addEventHandler(WindowEvent.MAXIMIZED, event -> {
    System.out.println("Window maximized");
});
```

## Close Request Handler

A simplified callback for handling window close requests:

```java
window.setOnCloseRequest(() -> {
    System.out.println("User wants to close");
    // Perform cleanup, show confirmation dialog, etc.
});
```

Note: the `onCloseRequest` handler runs in addition to `CLOSE_REQUEST` event handlers. To prevent closing, consume the event in an event handler.

## Custom Chrome (Custom Titlebar)

Remove the native titlebar and implement your own with HTML/CSS. Resize borders, DWM shadow, and Windows 11 snap layouts are all preserved.

### Setup (Java)

```java
window.setCustomChrome(true);
window.setTitleBarHeight(40);
window.setDragControl("titlebar");      // draggable caption area
window.setMinimizeControl("btn-min");
window.setMaximizeControl("btn-max");   // snap layouts work automatically
window.setCloseControl("btn-close");
```

That's it. The framework automatically registers hit-test spots, wires the IPC commands, injects `data-jux-hit` and `onclick` on the buttons, and sets `-webkit-app-region: drag` on the drag element (with `no-drag` on interactive children).

### HTML

Just give your elements an `id`. No CSS app-region, `data-*`, or `onclick` needed:

```html
<header id="titlebar" style="height:40px">
    <span>My App</span>
    <button id="btn-min">—</button>
    <button id="btn-max">☐</button>
    <button id="btn-close">✕</button>
</header>
```

### CSS

CSS `:hover` works for minimize and close buttons. For the maximize button, the snap layout overlay blocks native hover, so you must also use the `[data-jux-snap-hover]` attribute selector:

```css
.titlebar-drag    { -webkit-app-region: drag; }
.titlebar-no-drag { -webkit-app-region: no-drag; }

/* Hover for minimize & maximize */
#btn-min:hover, #btn-min[data-jux-snap-hover],
#btn-max:hover, #btn-max[data-jux-snap-hover] {
    background: var(--jux-snap-hover-bg, rgba(55,65,81,0.6));
}

/* Close button -- red hover with white icon */
#btn-close:hover, #btn-close[data-jux-snap-hover] { background: rgba(220,38,38,0.9); }
#btn-close:hover svg, #btn-close[data-jux-snap-hover] svg { color: #fff; }

/* Cursor is read from CSS automatically */
#btn-min, #btn-max, #btn-close { cursor: pointer; }
```

The `--jux-snap-hover-bg` CSS variable controls the default hover background. The framework injects a fallback rule, but defining `[data-jux-snap-hover]` explicitly in your CSS gives full control.

### Windows 11 Snap Layouts

When the mouse hovers over the maximize button, a transparent overlay returns `HTMAXBUTTON` to the OS, which triggers the snap layout flyout. This works automatically -- no additional configuration needed.

### HitTestRegion (Static Fallback)

For cases where DOM-based `HitSpot` isn't suitable, static rectangular regions can be used:

```java
window.setHitTestRegions(List.of(
    HitTestRegion.titlebar(0, 0, 800, 40),
    HitTestRegion.close(760, 5, 30, 30),
    HitTestRegion.maximize(725, 5, 30, 30),
    HitTestRegion.minimize(690, 5, 30, 30)
));
```

See the [Dialogs, Menus & Utilities documentation](dialogs-menus.md) for details on `HitTestRegion` and `HitSpot`.

## Animation & Delayed Actions

The `xss.it.jux.ui.animation` package provides JavaFX-style timed transitions for scheduling delayed actions on the UI thread.

### PauseTransition

A `PauseTransition` waits for a specified duration, then executes a callback on the UI thread via `Platform.runLater()`. Internally it sleeps on a virtual thread -- no OS thread is blocked.

```java
import xss.it.jux.ui.animation.PauseTransition;
import java.time.Duration;

// Maximize a window after a short delay (used internally for smooth custom-chrome animation)
var pause = new PauseTransition(Duration.ofMillis(600));
pause.setOnFinished(() -> window.maximize());
pause.play();
```

```java
// Show a splash screen, then navigate to the main page
var splash = new PauseTransition(Duration.ofSeconds(3));
splash.setOnFinished(() -> {
    Document doc = window.getDocument();
    doc.setContent("main", new DashboardPage());
});
splash.play();
```

A transition can only be played once. Calling `play()` on a transition that has already started is a no-op.

> **Note:** For visual UI animations (transitions, transforms, keyframes), use CSS animations or the Web Animations API in the webview -- they run at native frame rates and are GPU-accelerated. `PauseTransition` is for scheduling timed Java-side logic, not visual animations.

## Network Interception

Access the network interceptor chain for this window's webview traffic:

```java
window.getNetworkInterceptorChain().addRequestInterceptor(request -> {
    request.setHeader("Authorization", "Bearer " + token);
    return request;
});
```

See the jux-net documentation for full details.

## Lifecycle

`Window` implements `AutoCloseable`. Calling `close()` releases all native resources:

```java
window.close();  // posts close to the event loop
```

After closing, the window cannot be used further. All handles are released and the GC safety net will not fire.

## Complete Examples

### Window Configuration

```java
@Override
public void start(Window window) throws Exception {
    window.setTitle("Configured Window");
    window.setSize(1200, 800);
    window.setMinWidth(600);
    window.setMinHeight(400);
    window.setPosition(100, 100);
    window.setResizable(true);
    window.setAlwaysOnTop(false);

    window.getIcons().add(Image.of("/icons/app.png"));

    window.loadResources("/web", "index.html");
    window.show();
}
```

### Property Listeners

```java
@Override
public void start(Window window) throws Exception {
    // React to resize
    window.widthProperty().addListener((obs, oldW, newW) -> {
        System.out.println("Width: " + newW.doubleValue());
    });
    window.heightProperty().addListener((obs, oldH, newH) -> {
        System.out.println("Height: " + newH.doubleValue());
    });

    // React to focus changes
    window.focusedProperty().addListener((obs, was, is) -> {
        System.out.println("Focused: " + is);
    });

    // React to window state
    window.windowStateProperty().addListener((obs, old, state) -> {
        switch (state) {
            case NORMAL -> System.out.println("Window restored");
            case MAXIMIZED -> System.out.println("Window maximized");
            case ICONIFIED -> System.out.println("Window minimized");
            case FULL_SCREEN -> System.out.println("Window fullscreen");
        }
    });

    window.setSize(800, 600);
    window.loadHtml("<h1>Property Demo</h1>");
    window.show();
}
```

### Property Binding

```java
@Override
public void start(Window window) throws Exception {
    SimpleStringProperty appTitle = new SimpleStringProperty("My App");

    // Bind window title to the property -- changes propagate automatically
    window.titleProperty().bind(appTitle);

    window.command("setTitle", msg -> {
        String newTitle = msg.getString("title");
        appTitle.setValue(newTitle);  // window title updates automatically
        return IpcResponse.ok("Title set to: " + newTitle);
    });

    window.setSize(800, 600);
    window.loadResources("/web", "index.html");
    window.show();
}
```

### Document Ready Listener

```java
@Override
public void start(Window window) throws Exception {
    window.setTitle("Document Ready Demo");
    window.setSize(800, 600);

    // Listen for document availability
    window.documentProperty().addListener((obs, oldDoc, newDoc) -> {
        if (newDoc != null) {
            // DOM is ready -- safe to manipulate
            newDoc.getElementById("status").setInnerText("Connected!");
            newDoc.getElementById("version").setInnerText("v1.0.0");
        }
    });

    // Or use the DOCUMENT_READY event
    window.addEventHandler(WindowEvent.DOCUMENT_READY, event -> {
        Document doc = window.getDocument();
        doc.byId("app").addClass("loaded");
    });

    window.loadResources("/web", "index.html");
    window.show();
}
```

### Custom Undecorated Window

```java
@Override
public void start(Window window) throws Exception {
    window.setTitle("Frameless");
    window.setSize(800, 600);

    // Enable custom chrome -- removes titlebar but keeps resize borders
    window.setCustomChrome(true);
    window.setTitleBarHeight(36);

    // Bind drag region and buttons -- all automatic
    window.setDragControl("titlebar");
    window.setMinimizeControl("btn-min");
    window.setMaximizeControl("btn-max");
    window.setCloseControl("btn-close");

    // Suppress browser context menu and accelerator keys
    window.setDefaultContextMenuEnabled(false);
    window.setBrowserAcceleratorKeysEnabled(false);

    window.loadResources("/web", "index.html");
    window.show();
}
```

### DevTools Usage

```java
@Override
public void start(Window window) throws Exception {
    window.setTitle("DevTools Demo");
    window.setSize(1200, 800);

    // Enable DevTools
    window.devToolsEnabledProperty().setValue(true);

    // Toggle DevTools with a keyboard shortcut from JS
    window.command("toggleDevTools", msg -> {
        window.toggleDevTools();
        return IpcResponse.ok("toggled");
    });

    window.loadResources("/web", "index.html");
    window.show();

    // Auto-open DevTools on startup
    window.addEventHandler(WindowEvent.DOCUMENT_READY, event -> {
        window.openDevTools();
    });
}
```

## Close Behavior: `requestClose()` vs `close()`

Jux provides two distinct ways to close a window, and the distinction matters for tray-based applications:

```java
// requestClose() — respects the implicitExit setting.
// If implicitExit is true (default), this calls close().
// If implicitExit is false, this calls hide() instead — the window
// disappears but the event loop keeps running (for tray apps).
window.requestClose();

// close() — always closes the window and releases native resources.
// Ignores the implicitExit setting. Use this for a hard exit.
window.close();
```

The native close button triggers `requestClose()` internally. If you register a `CLOSE_REQUEST` event handler and consume the event, neither `requestClose()` nor `close()` is called -- the window stays open.

```java
// Intercept the close button
window.addEventHandler(WindowEvent.CLOSE_REQUEST, event -> {
    boolean confirmed = MessageDialog.confirm(window, "Exit", "Are you sure?");
    if (!confirmed) {
        event.consume();  // prevent close
    }
});
```

For tray-based applications, set `implicitExit` to `false` so closing the window hides it:

```java
Platform.setImplicitExit(false);  // close button hides the window
// ...
// Later, from a tray menu "Exit" action:
Platform.exit();  // terminates the application
```

## Practical Patterns from the Demo Application

The Jux Toolkit Showcase (`JuxShowcaseApp.java`) demonstrates real-world patterns for Window usage. The examples below are drawn directly from the demo source code.

### Custom Chrome (from the Demo)

The demo uses a frameless window with a custom HTML titlebar. Four method calls wire everything -- hit-testing, IPC, snap layouts, hover attributes, drag region, and cursor:

```java
@Override
public void start(Window window) throws Exception {
    window.setTitle("Jux Toolkit Showcase");
    window.setSize(1280, 820);
    window.center();
    window.setIcon(Image.of("/icons/logo.png"));

    window.setCustomChrome(true);
    window.setTitleBarHeight(40);
    window.setDragControl("titlebar");
    window.setMinimizeControl("btn-min");
    window.setMaximizeControl("btn-max");
    window.setCloseControl("btn-close");

    window.loadResources("showcase", "/showcase-web", "index.html");
    window.show();
}
```

The HTML elements only need `id` attributes. The framework injects everything at runtime.

### Window Control Signals via IPC

The demo registers IPC command handlers for its custom titlebar buttons using the `Signals` constants:

```java
private void registerWindowSignals(Window window) {
    window.command(Signals.MINIMIZE, msg -> {
        window.minimize();
        return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
    });
    window.command(Signals.MAXIMIZE, msg -> {
        window.maximize();
        return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
    });
    window.command(Signals.CLOSE, msg -> {
        window.requestClose();  // respects implicitExit
        return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
    });
    window.command(Signals.FULLSCREEN, msg -> {
        boolean enabled = msg.get("enabled", Boolean.class);
        window.setFullscreen(enabled);
        return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
    });
}
```

Notice `requestClose()` rather than `close()` in the close handler -- this allows the tray icon to keep the application running when `implicitExit` is `false`.

### Pushing Window State Changes to JavaScript

The demo listens for window state changes on the Java side and emits events to JavaScript so the UI can update (e.g., changing the maximize button icon):

```java
window.windowStateProperty().addListener((obs, oldState, newState) ->
        window.emit("window-state",
                Json.object().add("state", newState.name()).toString()));
```

### DevTools Control from Event Handlers

DevTools methods must be dispatched to the main thread via `Platform.runLater()`. The demo's `DevToolsPage` shows this pattern:

```java
// Open DevTools — must run on the main thread
document.byId("dt-open-btn").addEventHandler(MouseEvent.CLICK, e -> {
    Platform.runLater(window::openDevTools);
});

// Close DevTools
document.byId("dt-close-btn").addEventHandler(MouseEvent.CLICK, e -> {
    Platform.runLater(window::closeDevTools);
});

// Toggle DevTools
document.byId("dt-toggle-btn").addEventHandler(MouseEvent.CLICK, e -> {
    Platform.runLater(window::toggleDevTools);
});
```

Note: on Windows (WebView2), `closeDevTools()` is a no-op due to a WebView2 platform limitation. `openDevTools()` and `toggleDevTools()` work on all platforms.

### System Tray with Window Hide/Show

The demo combines `implicitExit`, a tray icon, and a context menu to create a persistent background application:

```java
@Override
public void start(Window window) throws Exception {
    // Closing the window hides it instead of exiting
    Platform.setImplicitExit(false);

    // Create tray icon
    Image icon = Image.of("/icons/logo.png");
    TrayIcon trayIcon = new TrayIcon(icon, "Jux Toolkit Showcase");

    // Tray context menu
    ContextMenu trayMenu = new ContextMenuBuilder()
            .item("show", "Show Window")
            .item("devtools", "Open DevTools")
            .separator()
            .item("exit", "Exit")
            .build();

    trayMenu.setOnItemClick(event -> {
        switch (event.itemId()) {
            case "show"     -> Platform.runLater(window::show);
            case "devtools" -> Platform.runLater(window::openDevTools);
            case "exit"     -> Platform.exit();
        }
    });

    trayIcon.setMenu(trayMenu);

    // Double-click tray icon to show window
    trayIcon.setOnEvent(event -> {
        if (event instanceof TrayEvent.DoubleClick dbl
                && dbl.button() == MouseButton.LEFT) {
            Platform.runLater(window::show);
        }
    });

    window.loadResources("showcase", "/showcase-web", "index.html");
    window.show();
}
```

### Disabling Browser Defaults After Document Load

The demo disables the browser's built-in context menu and keyboard shortcuts only after the webview content has loaded, to avoid timing issues:

```java
window.addEventHandler(WindowEvent.DOCUMENT_READY, e -> {
    window.setDefaultContextMenuEnabled(false);
    window.setBrowserAcceleratorKeysEnabled(false);

    // Now safe to set up DOM event handlers, mount components, etc.
    Document doc = window.getDocument();
    // ...
});
```

### Reading Window Properties via IPC

The demo exposes a command that returns all observable window properties as JSON, which JavaScript can poll or fetch on demand:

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

### Modifying Window Properties from IPC Handlers

When changing window properties from an IPC command handler (which runs on a virtual thread), the demo uses `Platform.runLater()` to ensure the mutation happens on the correct thread:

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

## Thread Safety

Property setters that modify the native window should be called on the UI thread. From background threads, use `Platform.runLater()`:

```java
// From a virtual thread (e.g., inside a command handler)
Platform.runLater(() -> {
    window.setTitle("Updated from background");
});
```

IPC command handlers and message handlers automatically run on virtual threads -- you do not need to manage threading for those.

## Multi-Window Support

Jux supports creating multiple independent windows at runtime. Each secondary window has its own webview, event loop, IPC channel, and lifecycle — running on its own dedicated OS thread.

### Creating a Secondary Window

Secondary windows are created on virtual threads. The `show()` call blocks until the window closes:

```java
Thread.ofVirtual().name("settings-window").start(() -> {
    Window settings = new Window();
    settings.setOwner(primaryWindow);  // optional: sets z-ordering parent
    settings.setTitle("Settings");
    settings.setSize(600, 400);
    settings.initWebView(true);
    settings.loadHtml(settingsHtml);

    // Register per-window IPC handlers
    settings.command("save-settings", msg -> {
        saveSettings(msg.as(Settings.class));
        return IpcResponse.ok();
    });

    settings.show();  // blocks until window closes
});
```

### Owner/Child Relationships

`setOwner(Window)` establishes a parent-child relationship:
- Child windows stay above the owner in z-order
- Closing the owner automatically closes all children
- On Windows, child windows group with the owner in the taskbar

```java
Window child = new Window();
child.setOwner(primaryWindow);  // must be set before show()
```

### Tracking Open Windows

`Window.getWindows()` returns a live `ObservableList<Window>` of all open windows:

```java
Window.getWindows().addListener((ListChangeListener<Window>) change -> {
    int count = Window.getWindows().size();
    updateWindowCount(count);
});
```

### Per-Window IPC

Each window's `command()` handlers are scoped to that window. JavaScript's `__jux.invoke()` in one webview only reaches that window's handlers:

```java
// Window A
windowA.command("greet", msg -> IpcResponse.ok("Hello from A"));

// Window B — same command name, different handler
windowB.command("greet", msg -> IpcResponse.ok("Hello from B"));
```

### Lifecycle Rules

| Action | Effect |
|--------|--------|
| Close primary window | Closes all secondary windows and dialogs → app exits |
| Close secondary window | Only that window is destroyed, app continues |
| Close dialog | Only that dialog is destroyed, signals `showAndWait()` |
| `Platform.exit()` | Closes all windows → app exits |

For the full multi-window architecture, see [Multi-Window Support](../features/multiwindow-feature.md).
