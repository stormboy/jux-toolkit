# Application Lifecycle

[< Back to jux-ui](README.md) | [Documentation Index](../README.md)

The `Application<W extends Window>` class is the entry point for every Jux application. It follows the JavaFX lifecycle pattern -- extend it, override `start(Window)`, and call `launch()` from `main()`.

## Generic Type Parameter

`Application` is generic over `W extends Window`. This allows you to receive a custom `Window` subclass in `start()`:

```java
// Plain Window -- most common
public class MyApp extends Application<Window> {
    @Override
    public void start(Window window) { ... }
}

// Custom Window subclass -- typed access to custom methods
public class DashboardApp extends Application<DashboardWindow> {
    @Override
    public void start(DashboardWindow window) {
        window.loadDashboard();  // custom method
    }
}
```

The framework resolves `W` at runtime from the generic superclass declaration. If `W` is a custom subclass, it is instantiated via its **no-arg constructor** and the native handle is injected via `initHandle()` before `start()` is called. If `W` is plain `Window` or the class uses a raw type, a standard `Window` is created directly.

## Lifecycle Phases

```
main() --> launch() --> [load native lib]
                        --> init()          (Jux-Launcher thread)
                        --> [create native app + window]
                        --> start(Window)   (main/UI thread)
                        --> [run event loop -- blocks forever]
                        --> stop()          (on exit)
```

### Phase 1: `main()` and `launch()`

Your application's `main()` method calls `launch()` to start the Jux lifecycle. There are two variants:

```java
// Auto-detect -- uses StackWalker to find the calling Application subclass
public static void main(String[] args) {
    launch(args);
}

// Explicit -- pass the Application class directly
public static void main(String[] args) {
    launch(MyApp.class, args);
}
```

**Thread:** `launch()` must be called on the main thread (the thread that runs `main()`).

`launch()` performs these steps in order:

1. Loads the native library via `NativeLibraryLoader.ensureLoaded()`
2. Instantiates the Application class via reflection (no-arg constructor)
3. Calls `init()` on the Jux-Launcher thread (blocks main thread until complete)
4. Creates the native app handle and event loop proxy
5. Resolves window type `W` and creates the primary window
6. Sets up the UI thread executor on `Platform`
7. Registers the IPC upcall handler and internal signals
8. Calls `start(window)` on the main (UI) thread
9. Runs the native event loop (**this call never returns**)

### Phase 2: `init()`

```java
@Override
public void init() throws Exception {
    // Pre-start initialization
    // Runs on the Jux-Launcher thread (NOT the UI thread)
}
```

**Thread:** Jux-Launcher thread (a background thread).

**Purpose:** Perform initialization that does not require the UI toolkit -- loading configuration files, initializing database connections, prefetching network resources, setting up services.

**Important constraints:**
- Do **not** call any UI methods (no `Platform.runLater()`, no window operations)
- The toolkit is not yet initialized at this point
- Blocking I/O is safe and encouraged -- the main thread waits for `init()` to complete
- `getHostServices()` is safe to call here
- `getArgs()` is safe to call here
- If `init()` throws, the launch is aborted with a `RuntimeException`

The default implementation does nothing.

### Phase 3: `start(Window)`

```java
@Override
public void start(Window window) throws Exception {
    // Configure and show the primary window
    // Runs on the main (UI) thread
}
```

**Thread:** Main (UI) thread.

**Purpose:** This is where you configure the primary window -- set the title, size, position, register IPC handlers, load web content, and show the window. This is the heart of your application setup.

**What to do here:**
- Configure window properties (title, size, position, decorations)
- Set window icons
- Register IPC command handlers via `window.command()`
- Register message handlers via `window.on()`
- Load web content via `window.loadResources()`, `window.loadUrl()`, or `window.loadHtml()`
- Register window event handlers
- Call `window.show()` when ready

**Important:** `start()` runs **before** the native event loop starts. The window is not visible yet (even after `show()`). Visibility is deferred until the webview content finishes loading (the DOCUMENT_READY event), which prevents the white-flash problem on startup.

**Real-world example** -- from the Jux Toolkit Showcase demo:

```java
@Override
public void start(Window window) throws Exception {
    // Basic window setup
    window.setTitle("Jux Toolkit Showcase");
    window.setSize(1280, 820);
    window.center();
    window.setIcon(Image.of("/icons/logo.png"));

    // Custom chrome -- frameless window with our own titlebar
    window.setCustomChrome(true);
    window.setTitleBarHeight(40);

    // Dynamically update hit-test regions when window resizes
    window.widthProperty().addListener((obs, oldW, newW) ->
            updateHitTestRegions(window, newW.doubleValue()));

    // Register IPC commands, signals, messaging handlers...
    registerWindowSignals(window);
    registerShowcaseCommands(window);

    // Push window state changes to JavaScript
    window.windowStateProperty().addListener((obs, oldState, newState) ->
            window.emit("window-state", Json.object()
                    .add("state", newState.name())
                    .toString()));

    // Mount components when the document is ready
    window.addEventHandler(WindowEvent.DOCUMENT_READY, e -> {
        Document doc = window.getDocument();
        sidebar = new ShowcaseSidebar();
        doc.setContent("sidebar-mount", sidebar);
    });

    // System tray -- keep app alive when window closes
    xss.it.jux.ui.Platform.setImplicitExit(false);
    setupTrayIcon(window);

    // Load UI and show
    window.loadResources("showcase", "/showcase-web", "index.html");
    window.show();
}
```

This example demonstrates the typical ordering in `start()`: configure the window first, register handlers and listeners, set up the tray icon, load content, and finally call `show()`.

### Phase 4: Running

After `start()` returns, the native event loop runs. This is powered by Tauri's `tao` event loop -- one of the most robust cross-platform event loops available, maintained by Tauri's talented team of developers. The event loop processes window events, IPC messages, and timer callbacks. Your application is alive and responsive.

During this phase:
- IPC command handlers run on virtual threads when invoked from JavaScript
- Window events fire and are dispatched to registered handlers
- Property changes synchronize with the native window
- `Platform.runLater()` can be used to schedule work on the UI thread

### Phase 5: `stop()`

```java
@Override
public void stop() throws Exception {
    // Cleanup on shutdown
}
```

**Thread:** Called during shutdown (before `System.exit(0)`).

**Purpose:** Release resources, save application state, close database connections, flush logs. Called when `Platform.exit()` is invoked or the last window is closed.

The default implementation does nothing.

## Accessing Command-Line Arguments

Arguments passed to `launch()` are available via the static `getArgs()` method:

```java
@Override
public void init() throws Exception {
    String[] args = Application.getArgs();
    for (String arg : args) {
        System.out.println("Arg: " + arg);
    }
}
```

`getArgs()` returns a defensive copy and is safe to call from any thread at any point after `launch()` is invoked.

## Accessing Host Services

`HostServices` provides access to the host environment -- opening URIs, resolving paths, and querying the application's code base:

```java
@Override
public void start(Window window) throws Exception {
    HostServices host = getHostServices();

    // Open a URL in the default browser
    host.showDocument("https://example.com");

    // Get the application's code base (JAR directory)
    String codeBase = host.getCodeBase();

    // Get the working directory
    String docBase = host.getDocumentBase();

    // Resolve a relative URI
    String assetUrl = host.resolveURI(docBase, "assets/style.css");
}
```

`getHostServices()` is lazily initialized, thread-safe, and can be called from `init()`, `start()`, or any point during the application's lifecycle.

## Practical Patterns from the Demo Application

The Jux Toolkit Showcase (`JuxShowcaseApp.java`) is a full-featured demo that exercises every module. Below are the key patterns it uses, extracted as reusable recipes.

### Window Setup and Custom Chrome

A frameless window with a custom titlebar requires disabling OS decorations and defining hit-test regions so the OS knows where the user can drag, minimize, maximize, and close:

```java
// Basic window configuration
window.setTitle("Jux Toolkit Showcase");
window.setSize(1280, 820);
window.center();
window.setIcon(Image.of("/icons/logo.png"));

// Enable frameless mode with a custom titlebar
window.setCustomChrome(true);
window.setTitleBarHeight(40);

// Define hit-test regions for the titlebar buttons
window.setHitTestRegions(List.of(
        HitTestRegion.titlebar(0, 0, 1280, 40),
        HitTestRegion.close(1280 - 44, 0, 44, 40),
        HitTestRegion.maximize(1280 - 88, 0, 44, 40),
        HitTestRegion.minimize(1280 - 132, 0, 44, 40)
));

// Keep hit-test regions in sync when the window resizes
window.widthProperty().addListener((obs, oldW, newW) -> {
    double w = newW.doubleValue();
    window.setHitTestRegions(List.of(
            HitTestRegion.titlebar(0, 0, w, 40),
            HitTestRegion.close(w - 44, 0, 44, 40),
            HitTestRegion.maximize(w - 88, 0, 44, 40),
            HitTestRegion.minimize(w - 132, 0, 44, 40)
    ));
});
```

### System Tray with implicitExit

By default, closing the last window exits the application. Setting `implicitExit` to `false` keeps the event loop alive so a tray icon can restore the window:

```java
// Disable implicit exit -- closing the window hides it instead of terminating
xss.it.jux.ui.Platform.setImplicitExit(false);

// Create a tray icon with a context menu
Image icon = Image.of("/icons/logo.png");
TrayIcon tray = new TrayIcon(icon, "Jux Toolkit Showcase");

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
        case "exit"     -> xss.it.jux.ui.Platform.exit();
    }
});

tray.setMenu(trayMenu);

// Double-click the tray icon to restore the window
tray.setOnEvent(event -> {
    if (event instanceof TrayEvent.DoubleClick dbl
            && dbl.button() == MouseButton.LEFT) {
        Platform.runLater(window::show);
    }
});
```

Note that tray menu actions dispatch to the UI thread via `Platform.runLater()` because tray callbacks may arrive on a different thread.

### Component Mounting on DOCUMENT_READY

Components should not be mounted until the webview content has fully loaded. Use the `WindowEvent.DOCUMENT_READY` event to mount persistent UI components:

```java
window.addEventHandler(WindowEvent.DOCUMENT_READY, e -> {
    Document doc = window.getDocument();

    // Mount the sidebar component into a placeholder element
    sidebar = new ShowcaseSidebar();
    sidebar.setOnNavigate(page -> router.navigateTo(page));
    doc.setContent("sidebar-mount", sidebar);

    // Mount the status bar
    statusBar = new ShowcaseStatusBar();
    doc.setContent("statusbar-mount", statusBar);
    statusBar.setPlatformInfo();

    // Disable browser defaults now that the webview is ready
    window.setDefaultContextMenuEnabled(false);
    window.setBrowserAcceleratorKeysEnabled(false);

    // Navigate to the initial page
    router.navigateTo("welcome");
});
```

The `DOCUMENT_READY` handler is the right place for any work that depends on the DOM being available -- querying elements, injecting content, or registering DOM event listeners.

### Emitting Window State to JavaScript

Observable properties make it easy to push Java-side state changes to the frontend. The showcase pushes window state (maximized, minimized, normal) to JS so the custom titlebar can update its icons:

```java
window.windowStateProperty().addListener((obs, oldState, newState) ->
        window.emit("window-state", Json.object()
                .add("state", newState.name())
                .toString()));
```

On the JavaScript side, a listener registered via `window.__jux.on("window-state", ...)` receives the JSON payload and updates the UI accordingly.

### Resource Loading

The `loadResources()` method serves static files from the classpath through Tauri's custom protocol, enabling proper relative paths for CSS, JS, and images:

```java
// Signature: loadResources(protocolName, classpathPrefix, entryFile)
window.loadResources("showcase", "/showcase-web", "index.html");
```

This maps requests like `showcase://localhost/style.css` to the classpath resource `/showcase-web/style.css`. The protocol name must be unique per application.

### Registering Window Control Signals

When using custom chrome, the standard minimize/maximize/close buttons are HTML elements. Wire them to native window operations using the built-in signal constants:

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

The `Signals` constants (`Signals.MINIMIZE`, `Signals.MAXIMIZE`, `Signals.CLOSE`, `Signals.FULLSCREEN`) are well-known IPC command names that the frontend JavaScript can invoke to control the window.

---

## Complete Examples

### Minimal Application

```java
public class MinimalApp extends Application<Window> {

    @Override
    public void start(Window window) throws Exception {
        window.setTitle("Minimal");
        window.setSize(640, 480);
        window.loadHtml("<h1>Hello from Jux!</h1>");
        window.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

### Application with Full Lifecycle

```java
public class FullLifecycleApp extends Application<Window> {

    private DatabaseService db;

    @Override
    public void init() throws Exception {
        // Heavy initialization on background thread
        db = new DatabaseService();
        db.connect();
        db.migrate();
        System.out.println("Database ready");
    }

    @Override
    public void start(Window window) throws Exception {
        window.setTitle("Full Lifecycle App");
        window.setSize(1280, 800);

        // Register IPC commands that use the database
        window.command("getUsers", msg -> {
            var users = db.findAllUsers();
            return IpcResponse.ok(users);
        });

        window.loadResources("/web", "index.html");
        window.show();
    }

    @Override
    public void stop() throws Exception {
        // Clean shutdown
        if (db != null) {
            db.close();
        }
        System.out.println("Application stopped");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

### Custom Window Subclass

```java
// Custom Window with domain-specific methods
public class DashboardWindow extends Window {
    private final DashboardService service = new DashboardService();

    public DashboardWindow() {
        super();
        // No native operations here -- handle is not yet injected
    }

    public void loadDashboard() {
        // Safe to call -- handle has been injected by the framework
        setTitle("Dashboard -- " + service.getStatus());
        loadResources("/web", "dashboard.html");
    }

    public void refreshMetrics() {
        Document doc = getDocument();
        if (doc != null) {
            doc.getElementById("metrics").setInnerText(
                service.getMetricsJson()
            );
        }
    }
}

// Application using the custom window
public class DashboardApp extends Application<DashboardWindow> {

    @Override
    public void start(DashboardWindow window) throws Exception {
        window.setSize(1400, 900);
        window.loadDashboard();    // custom method -- typed access

        window.command("refresh", msg -> {
            window.refreshMetrics();
            return IpcResponse.ok("Refreshed");
        });

        window.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

### Accessing Command-Line Arguments

```java
public class ArgDemoApp extends Application<Window> {

    @Override
    public void init() throws Exception {
        String[] args = Application.getArgs();
        if (args.length > 0 && "--verbose".equals(args[0])) {
            System.setProperty("app.verbose", "true");
        }
    }

    @Override
    public void start(Window window) throws Exception {
        window.setTitle("Arg Demo");
        window.setSize(800, 600);

        boolean verbose = "true".equals(System.getProperty("app.verbose"));
        if (verbose) {
            window.setDevToolsEnabled(true);
        }

        window.loadResources("/web", "index.html");
        window.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

## Threading Summary

| Method | Thread | Can block? | Can call UI methods? |
|--------|--------|-----------|---------------------|
| `main()` | Main thread | Yes | No |
| `launch()` | Main thread | Yes (blocks forever) | No |
| `init()` | Jux-Launcher | Yes | No |
| `start(Window)` | Main (UI) thread | Avoid | Yes |
| `stop()` | Shutdown | Briefly | No |
| IPC handlers | Virtual thread | Yes | Via `Platform.runLater()` |

## Key Classes

| Class | Package | Description |
|-------|---------|-------------|
| `Application<W>` | `xss.it.jux.ui` | Abstract base -- extend and override `start()` |
| `Platform` | `xss.it.jux.ui` | `isInitialized()`, `exit()` |
| `HostServices` | `xss.it.jux.ui` | `showDocument()`, `getCodeBase()`, `resolveURI()` |
