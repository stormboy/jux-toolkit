# Dialogs, Menus & Utilities

[< Back to jux-ui](README.md) | [Documentation Index](../README.md)

This document covers utility classes in jux-ui: custom webview dialogs, native file and message dialogs, native context menus, system tray icons, hit-test regions for custom window chrome, the `Image` class for icons, and `HostServices` for interacting with the host OS.

## Dialog\<T\> -- Custom Webview Dialogs

The `Dialog<T>` class extends the internal `BaseWindow` to provide a dialog window with an optional owner, a typed result, and blocking `showAndWait()` support. Like `Window`, it creates its own native window with an embedded webview -- but without window state management (maximize/minimize/fullscreen) or custom chrome.

### Basic Usage

```java
Dialog<String> dialog = new Dialog<>(ownerWindow);
dialog.setTitle("Enter Name");
dialog.setSize(400, 300);
dialog.loadResources("/web/dialogs", "name-input.html");

// Register a command that sets the result and closes
dialog.command("submit", msg -> {
    String name = msg.get("name", String.class);
    dialog.setResult(name);
    dialog.close();
    return IpcResponse.ok();
});

// Block until the user submits or closes
Optional<String> name = dialog.showAndWait();
name.ifPresent(n -> System.out.println("User entered: " + n));
```

### Owner Window

The owner is optional. When set, the dialog is conceptually associated with that window (e.g., for centering or z-ordering logic). Pass `null` or use the no-arg constructor for a standalone dialog.

```java
Dialog<Boolean> confirm = new Dialog<>(window);  // with owner
Dialog<String> standalone = new Dialog<>();       // no owner
```

### Result Model

The dialog carries a result of type `T`:

```java
dialog.resultProperty()     // ReadOnlyObjectProperty<T>
dialog.getResult()          // T (or null)
dialog.setResult(value)     // set from IPC handler or event callback
```

`showAndWait()` returns `Optional.empty()` if the dialog is closed without calling `setResult()`.

### API Summary

```java
public class Dialog<T> extends BaseWindow {
    Dialog()                                // no owner
    Dialog(Window owner)                    // with optional owner

    Window getOwner()                       // the owner, or null
    ReadOnlyObjectProperty<T> resultProperty()
    T getResult()
    void setResult(T value)

    void show()                             // show (auto-inits webview)
    void hide()
    Optional<T> showAndWait()               // blocks until close
    void close()                            // closes and unblocks waiters
}
```

### Threading

`showAndWait()` blocks the calling thread via `CountDownLatch`. Call it from a virtual thread or background thread -- **never from the UI thread**, or it will deadlock.

### Multi-Window Context

`Dialog<T>` is built on the same multi-window architecture as `Window`. Each dialog:
- Runs on its own OS thread with its own native event loop
- Has its own webview, IPC handlers, and event stream
- Can optionally be owned by a parent `Window` for z-ordering and auto-dismiss

```java
// Dialog with owner — stays above ownerWindow, auto-closes when owner closes
Dialog<UserSettings> dialog = new Dialog<>(ownerWindow);
dialog.setTitle("User Settings");
dialog.setSize(500, 400);
dialog.initWebView(true);
dialog.loadHtml(settingsFormHtml);

dialog.command("submit", msg -> {
    UserSettings settings = msg.as(UserSettings.class);
    dialog.setResult(settings);
    dialog.dismiss();
    return IpcResponse.ok();
});

// showAndWait() blocks the calling virtual thread (not the UI thread)
Optional<UserSettings> result = dialog.showAndWait();
result.ifPresent(this::applySettings);
```

The `showAndWait()` method leverages virtual threads — it parks the calling fiber without blocking any OS thread, making it safe to call from event handlers and IPC command handlers.

---

## FileDialogBuilder -- Native File Dialogs

The `FileDialogBuilder` creates OS-native file open and save dialogs. Dialogs support file type filters, a custom title, a default starting path, and an owner window for modal behavior.

### Opening a File

```java
Optional<Path> result = new FileDialogBuilder()
        .title("Open File")
        .addFilter("Images", "png", "jpg")
        .addFilter("All Files", "*")
        .owner(window)
        .openFile();

result.ifPresent(path -> System.out.println("Selected: " + path));
```

The dialog blocks until the user selects a file or cancels. If cancelled, `Optional.empty()` is returned.

### Saving a File

```java
Optional<Path> result = new FileDialogBuilder()
        .title("Save File")
        .addFilter("Text Files", "txt", "md")
        .addFilter("All Files", "*")
        .owner(window)
        .saveFile();

result.ifPresent(path -> System.out.println("Save to: " + path));
```

### Builder API

```java
public final class FileDialogBuilder {
    FileDialogBuilder owner(Window owner)                 // modal parent window
    FileDialogBuilder title(String title)                 // dialog title
    FileDialogBuilder defaultPath(Path path)              // initial directory or filename
    FileDialogBuilder addFilter(String name, String... exts)  // e.g. "Images", "png", "jpg"
    Optional<Path> openFile()                             // show open dialog
    Optional<Path> saveFile()                             // show save dialog
}
```

### Threading Requirement

Dialogs are **blocking** calls -- they freeze the calling thread until the user responds. Never call `openFile()` or `saveFile()` on the OS main thread. Always invoke dialogs from a virtual thread context such as an IPC command handler or `Platform.runLater()`:

```java
// From a DOM event handler -- dispatch to a virtual thread via Platform.runLater
document.byId("open-btn").addEventHandler(MouseEvent.CLICK, e -> {
    Platform.runLater(() -> {
        Optional<Path> result = new FileDialogBuilder()
                .title("Open File")
                .addFilter("Images", "png", "jpg")
                .addFilter("All Files", "*")
                .owner(window)
                .openFile();
        String msg = result
                .map(p -> "Opened: " + p)
                .orElse("Open dialog cancelled");
        System.out.println(msg);
    });
});
```

### Owner Window Behavior

When `owner(window)` is set:

- The dialog appears as a **modal child** of the specified window -- the user cannot interact with the parent window until the dialog is dismissed.
- The dialog **inherits the owner window's icon** in the taskbar and title bar.
- On Windows, the dialog is centered over the owner window.

Without an owner, the dialog is a standalone top-level window.

## MessageDialog -- Native Message Dialogs

The `MessageDialog` class provides static methods for info, warning, error, and confirmation dialogs using native OS styling. Each method has two overloads: one without an owner (standalone) and one with an owner window (modal child).

### Dialog Types

```java
// Informational -- blue info icon
MessageDialog.info(window, "Info", "This is an informational message.");

// Warning -- yellow triangle icon
MessageDialog.warning(window, "Warning", "Something might go wrong.");

// Error -- red error icon
MessageDialog.error(window, "Error", "An error occurred.");

// Confirmation -- returns true if the user clicks OK/Yes, false otherwise
boolean confirmed = MessageDialog.confirm(window, "Confirm", "Are you sure?");
```

### Standalone Dialogs (No Owner)

For cases where no parent window is available or needed:

```java
MessageDialog.info("Info", "Application started successfully.");
MessageDialog.warning("Warning", "Disk space is low.");
MessageDialog.error("Error", "Failed to connect to database.");
boolean ok = MessageDialog.confirm("Confirm", "Delete all records?");
```

### Threading Requirement

Like file dialogs, message dialogs are **blocking** -- they freeze the calling thread until dismissed. Always call them from a virtual thread context:

```java
// From a DOM click handler -- dispatch to virtual thread
document.byId("error-btn").addEventHandler(MouseEvent.CLICK, e -> {
    Platform.runLater(() -> {
        MessageDialog.error(window, "Error", "Something went wrong");
    });
});

// From an IPC command handler -- already on a virtual thread
window.command("confirm-delete", msg -> {
    boolean confirmed = MessageDialog.confirm(window, "Confirm", "Delete this item?");
    if (confirmed) {
        deleteItem(msg.get("id", String.class));
        return IpcResponse.ok("deleted");
    }
    return IpcResponse.ok("cancelled");
});
```

### API Reference

```java
public final class MessageDialog {
    // No-owner convenience methods (standalone dialogs)
    static void info(String title, String body)
    static void warning(String title, String body)
    static void error(String title, String body)
    static boolean confirm(String title, String body)

    // Owner-aware methods (modal child of window)
    static void info(Window owner, String title, String body)
    static void warning(Window owner, String title, String body)
    static void error(Window owner, String title, String body)
    static boolean confirm(Window owner, String title, String body)
}
```

---

## HitSpot & HitTestRegion -- Custom Window Chrome

When you enable custom chrome (`window.setCustomChrome(true)`), the native titlebar is removed and your HTML/CSS takes over. Jux provides two mechanisms to tell the OS how to interpret mouse interactions in your custom titlebar:

- **HitSpot** (recommended) -- binds an HTML element ID to a native hit-test code. Positions are polled from the DOM automatically, so they stay in sync on resize with no manual tracking.
- **HitTestRegion** (static fallback) -- defines rectangular regions with fixed pixel coordinates. Useful when DOM polling isn't suitable.

### How It Works

On Windows, the framework subclasses the window's WndProc to handle `WM_NCCALCSIZE` (extends the client area over the titlebar while keeping `WS_CAPTION` and `WS_MAXIMIZEBOX` intact) and `WM_NCHITTEST` (calls into Java to resolve hit codes). The window styles are preserved so resize borders, DWM shadow, and Windows 11 snap layouts all work.

For the maximize button, a transparent overlay child HWND returns `HTMAXBUTTON` to the OS, which triggers the snap layout flyout. The overlay forwards click events to the WebView and toggles a `data-jux-snap-hover` attribute via JS for CSS hover styling.

### Window Control Methods (Recommended)

The simplest way to set up custom chrome. Each method binds an HTML element (by `id`) to a native window control. The framework handles everything: hit-test registration, IPC wiring, `data-jux-hit` injection, click handling, and snap layouts.

```java
window.setCustomChrome(true);
window.setTitleBarHeight(40);
window.setDragControl("titlebar");      // draggable caption area
window.setMinimizeControl("btn-min");
window.setMaximizeControl("btn-max");   // snap layouts automatic
window.setCloseControl("btn-close");
```

The HTML only needs elements with `id` attributes -- no CSS app-region, `data-*`, or `onclick` required:

```html
<header id="titlebar">
    <span>My App</span>
    <button id="btn-min">—</button>
    <button id="btn-max">☐</button>
    <button id="btn-close">✕</button>
</header>
```

`setDragControl` injects `-webkit-app-region: drag` on the element and `no-drag` on all interactive children (buttons, inputs, links) so they remain clickable.

### HitSpot -- Lower-Level DOM-Driven Hit Testing

For advanced use, `HitSpot` provides direct control over hit-test registration without the automatic IPC wiring:

```java
window.addHitSpot(HitSpot.minimize("btn-min"));
window.addHitSpot(HitSpot.maximize("btn-max"));
window.addHitSpot(HitSpot.close("btn-close"));
```

Factory methods: `HitSpot.minimize(id)`, `HitSpot.maximize(id)`, `HitSpot.close(id)`, `HitSpot.client(id)`, `HitSpot.sysMenu(id)`.

When using `addHitSpot` directly, you must register the IPC commands and add `data-jux-hit` / `onclick` attributes on the HTML yourself. Prefer `setMinimizeControl` / `setMaximizeControl` / `setCloseControl` for typical use.

### Snap Hover CSS

CSS `:hover` works natively for minimize and close buttons. For the maximize button, the snap layout overlay blocks native mouse events, so the framework toggles a `data-jux-snap-hover` attribute via JS. Mirror your `:hover` rules with this selector:

```css
#btn-min:hover, #btn-min[data-jux-snap-hover],
#btn-max:hover, #btn-max[data-jux-snap-hover] {
    background: var(--jux-snap-hover-bg, rgba(55,65,81,0.6));
}
#btn-close:hover, #btn-close[data-jux-snap-hover] { background: rgba(220,38,38,0.9); }
#btn-close:hover svg, #btn-close[data-jux-snap-hover] svg { color: #fff; }
```

The `--jux-snap-hover-bg` CSS variable provides a global default. The CSS `cursor` property is read automatically from the button element and applied to the native overlay.

The hit-test callback is powered by Tauri's `tao` windowing library -- the same battle-tested infrastructure that handles window management for thousands of Tauri applications, maintained by one of the best teams in open-source desktop development.

### HitTestRegion Record (Static Fallback)

```java
public record HitTestRegion(
    HitTestResult result,    // what this region does
    double x,                // x-coordinate (logical pixels, client-area relative)
    double y,                // y-coordinate
    double width,            // region width
    double height            // region height
) {
    public boolean contains(double px, double py)  // point-in-rect test
}
```

### HitTestResult Enum

```java
public enum HitTestResult {
    CLIENT(1),          // Normal client area -- clicks pass to the webview
    CAPTION(2),         // Draggable titlebar -- OS moves the window on drag
    SYS_MENU(3),        // System menu area (window icon)
    MINIMIZE(8),        // Minimize button -- triggers system minimize
    MAXIMIZE(9),        // Maximize/restore button -- triggers system maximize
    CLOSE(20),          // Close button -- triggers system close
    TOP(12),            // Top resize border
    BOTTOM(15),         // Bottom resize border
    LEFT(10),           // Left resize border
    RIGHT(11),          // Right resize border
    TOP_LEFT(13),       // Top-left corner resize
    TOP_RIGHT(14),      // Top-right corner resize
    BOTTOM_LEFT(16),    // Bottom-left corner resize
    BOTTOM_RIGHT(17)    // Bottom-right corner resize
}
```

Each enum value carries a numeric code compatible with Win32 `HT*` constants.

### Factory Methods

Convenience factory methods for common regions:

```java
HitTestRegion.titlebar(x, y, w, h)   // CAPTION -- draggable area
HitTestRegion.close(x, y, w, h)      // CLOSE button
HitTestRegion.maximize(x, y, w, h)   // MAXIMIZE button
HitTestRegion.minimize(x, y, w, h)   // MINIMIZE button
HitTestRegion.client(x, y, w, h)     // CLIENT -- pass-through to webview
```

### Region Evaluation Order

Regions are evaluated in **list order -- the last matching region wins**. This means you should place more specific regions (buttons) after less specific ones (titlebar):

```java
window.setHitTestRegions(List.of(
    // 1. The entire titlebar area (40px high)
    HitTestRegion.titlebar(0, 0, 800, 40),

    // 2. Buttons overlay the titlebar -- placed AFTER so they take priority
    HitTestRegion.close(760, 5, 30, 30),
    HitTestRegion.maximize(725, 5, 30, 30),
    HitTestRegion.minimize(690, 5, 30, 30)
));
```

### Title Bar Height Fallback

When no explicit `HitTestRegion` matches the mouse position, the framework uses a fallback based on the title bar height:

- If `y < titleBarHeight` --> `CAPTION` (draggable)
- Otherwise --> `CLIENT` (pass-through)

```java
window.setTitleBarHeight(40.0);  // default is 40.0
```

### Complete Custom Chrome Example

```java
@Override
public void start(Window window) throws Exception {
    window.setTitle("Custom Chrome App");
    window.setSize(1024, 700);

    window.setCustomChrome(true);
    window.setTitleBarHeight(36);
    window.setDragControl("titlebar");
    window.setMinimizeControl("btn-min");
    window.setMaximizeControl("btn-max");
    window.setCloseControl("btn-close");

    window.setDefaultContextMenuEnabled(false);
    window.setBrowserAcceleratorKeysEnabled(false);

    window.loadResources("/web", "index.html");
    window.show();
}
```

### Window Drag

For custom chrome, you can initiate a window drag from a mousedown handler:

```java
window.startDrag();  // call from a mousedown handler on your titlebar element
```

This tells the native layer to begin tracking the drag asynchronously on the main thread.

## Image -- Window Icons

The `Image` class is a simple wrapper for raw image bytes (PNG, JPEG, ICO, etc.) used as window icons.

### Creating Images

```java
// From a classpath resource
Image icon = Image.of("/icons/app-icon.png");

// From raw byte data
byte[] pngBytes = Files.readAllBytes(Path.of("icon.png"));
Image icon = Image.of(pngBytes);
```

### Using Images as Window Icons

The `Window.getIcons()` method returns an `ObservableList<Image>`. The native side creates appropriate size variants from each image. Add multiple sizes for best quality across different UI contexts (taskbar, title bar, alt-tab):

```java
// Multiple icon sizes for best quality
window.getIcons().addAll(
    Image.of("/icons/icon-16.png"),
    Image.of("/icons/icon-32.png"),
    Image.of("/icons/icon-48.png"),
    Image.of("/icons/icon-256.png")
);

// Or set a single icon directly
window.setIcon(Image.of("/icons/app-icon.png"));
```

The icon list is observable -- modifying it automatically updates the native window icon:

```java
window.getIcons().addListener(
    (ListChangeListener.Change<? extends Image> c) -> {
        while (c.next()) {
            if (c.wasAdded()) {
                System.out.println("Icons added: " + c.getAddedSubList().size());
            }
        }
    }
);
```

### Image API Reference

```java
public final class Image {
    // Factory methods
    static Image of(String classpathResource)  // load from classpath
    static Image of(byte[] imageData)          // from raw bytes

    // Data access
    byte[] getData()     // returns a defensive copy of the image bytes
}
```

**Null safety:** Both factory methods reject `null` with `NullPointerException`. `Image.of(byte[])` also rejects empty arrays with `IllegalArgumentException`. `Image.of(String)` throws `IllegalArgumentException` if the classpath resource cannot be found.

## HostServices -- Host Environment Access

`HostServices` provides access to the host operating system for opening URIs, resolving paths, and querying the application's location. Modeled after JavaFX's `HostServices`.

### Obtaining HostServices

```java
HostServices host = getHostServices();  // inside an Application subclass
```

Available from `init()`, `start()`, or any point during the application lifecycle. Lazily initialized and cached.

### showDocument(String uri)

Opens a URI in the user's default browser or OS handler. Supports any scheme the OS recognizes:

```java
// Web page
host.showDocument("https://example.com");

// Email
host.showDocument("mailto:support@example.com?subject=Help");

// Local file in default handler
host.showDocument("file:///home/user/readme.pdf");
```

**Throws:**
- `NullPointerException` if `uri` is null
- `IllegalArgumentException` if `uri` is empty or malformed
- `IOException` if the document cannot be opened (no default browser, unsupported platform)

### getCodeBase()

Returns the location of the application class -- typically the directory containing the JAR file, or the class output directory when running from an IDE:

```java
String codeBase = host.getCodeBase();
// e.g., "file:///opt/myapp/" or "file:///C:/Users/user/myapp/build/classes/"
```

Returns an empty string if the code base cannot be determined.

### getDocumentBase()

Returns the URI of the current working directory:

```java
String docBase = host.getDocumentBase();
// e.g., "file:///home/user/myproject/"
```

Always ends with `/`.

### resolveURI(String base, String rel)

Resolves a relative URI against a base URI using standard RFC 3986 resolution:

```java
String asset = host.resolveURI(host.getDocumentBase(), "assets/style.css");
// e.g., "file:///home/user/myproject/assets/style.css"

String image = host.resolveURI("https://cdn.example.com/v2/", "images/logo.png");
// "https://cdn.example.com/v2/images/logo.png"
```

**Throws:**
- `NullPointerException` if either argument is null
- `IllegalArgumentException` if either argument cannot be parsed as a valid URI

### Complete HostServices Example

```java
@Override
public void start(Window window) throws Exception {
    HostServices host = getHostServices();

    window.setTitle("Host Services Demo");
    window.setSize(800, 600);

    // Open links in the default browser
    window.command("openLink", msg -> {
        String url = msg.getString("url");
        try {
            host.showDocument(url);
            return IpcResponse.ok("Opened: " + url);
        } catch (IOException e) {
            return IpcResponse.error("Failed to open: " + e.getMessage());
        }
    });

    // Provide code base info to the frontend
    window.command("getAppInfo", msg -> {
        return IpcResponse.Ok.raw(Json.object()
            .add("codeBase", host.getCodeBase())
            .add("documentBase", host.getDocumentBase())
            .toString());
    });

    window.loadResources("/web", "index.html");
    window.show();
}
```

## Native Context Menus

Native context menus are OS-level menus rendered by the platform (Win32 `HMENU` on Windows, GTK on Linux, AppKit on macOS). They are **not** styleable with CSS -- they follow the OS theme automatically. Use them for system tray menus and native right-click menus.

### Building a Menu

Use `ContextMenuBuilder` to construct a menu with items, separators, and checkboxes:

```java
ContextMenu menu = new ContextMenuBuilder()
    .item("open", "Open File")
    .item("save", "Save", Image.of("/icons/save.png").getData())  // with icon
    .separator()
    .checkItem("bold", "Bold", false)
    .item("exit", "Exit")
    .build();
```

To add icons on every item, load the icon bytes once and reuse them. From the Jux Showcase demo (`JuxShowcaseApp.java`):

```java
byte[] iconBytes = Image.of("/icons/logo.png").getData();

ContextMenu menu = new ContextMenuBuilder()
    .item("show", "Show Window", iconBytes)
    .item("devtools", "Open DevTools", iconBytes)
    .separator()
    .item("about", "About", iconBytes)
    .separator()
    .item("exit", "Exit", iconBytes)
    .build();
```

A simpler menu without icons, from the `TrayPage.java` demo:

```java
ContextMenu menu = new ContextMenuBuilder()
    .item("show", "Show Window")
    .separator()
    .item("exit", "Exit")
    .build();
```

### MenuItem Record

Menu items are described by the `MenuItem` record:

```java
public record MenuItem(String id, String label, MenuItemType type,
                       boolean checked, boolean enabled, byte[] iconData) {
    // Factory methods
    static MenuItem normal(String id, String label)                 // no icon
    static MenuItem normal(String id, String label, byte[] icon)    // with PNG icon
    static MenuItem separator()
    static MenuItem checkbox(String id, String label, boolean checked)
    static MenuItem radio(String id, String label, boolean checked)
}
```

The `iconData` field accepts raw PNG bytes. The native layer decodes the PNG to RGBA and renders it as a menu item icon. Pass `null` or use the two-argument `normal()` for items without icons.

### Handling Menu Events

Register a click handler via `Menu.setOnItemClick()`. The handler runs on a virtual thread:

```java
menu.setOnItemClick(event -> {
    switch (event.itemId()) {
        case "open" -> openFile();
        case "save" -> saveFile();
        case "bold" -> toggleBold(event.checked());
        case "exit" -> Platform.exit();
    }
});
```

The `MenuEvent` record carries:
- `itemId()` -- the unique string ID of the clicked item
- `checked()` -- the checked state after the click (for checkbox/radio items)

### Destroying a Menu

A `ContextMenu` holds a native handle. When you no longer need the menu, call `close()` to release the native resource immediately. From the `ContextMenuPage.java` demo:

```java
if (menu != null) {
    menu.close();
    menu = null;
}
```

If you do not call `close()`, the `PointerRegistry` GC safety net will eventually reclaim the native handle, but explicit cleanup is preferred.

### Mutating Items After Build

```java
menu.setItemEnabled("save", false);      // gray out the Save item
menu.setItemChecked("bold", true);       // check the Bold item
menu.setItemLabel("open", "Open...");    // change the label
```

## MouseButton Enum

The `MouseButton` enum identifies which physical mouse button triggered an event. Used by tray icon events and potentially other UI events.

```java
// xss.it.jux.ui.gui.MouseButton
public enum MouseButton {
    LEFT(0),      // primary button
    RIGHT(1),     // secondary (context menu) button
    MIDDLE(2);    // scroll wheel click

    public int code()                       // native wire code
    public static MouseButton fromCode(int) // from native code
}
```

## System Tray Icon

A `TrayIcon` places an icon in the OS notification area with optional context menu and event handling.

### Creating a Tray Icon

```java
Image icon = Image.of("/icons/tray.png");
TrayIcon tray = new TrayIcon(icon, "My App");
```

The icon is immediately visible in the system tray. Store the `TrayIcon` as a field -- if it gets garbage collected, the native handle is destroyed and the icon disappears.

### Attaching a Context Menu

The menu appears on **right-click only**. Left-click does not show the menu.

```java
ContextMenu menu = new ContextMenuBuilder()
    .item("show", "Show Window", icon.getData())
    .separator()
    .item("exit", "Exit")
    .build();

menu.setOnItemClick(event -> {
    switch (event.itemId()) {
        case "show" -> Platform.runLater(window::show);
        case "exit" -> Platform.exit();
    }
});

tray.setMenu(menu);
```

### Handling Click Events

Use `setOnEvent()` to receive typed `TrayEvent` instances with `MouseButton` info:

```java
tray.setOnEvent(event -> {
    if (event instanceof TrayEvent.DoubleClick dbl
            && dbl.button() == MouseButton.LEFT) {
        Platform.runLater(window::show);
    }
});
```

### TrayEvent

A sealed interface with two record variants, each carrying the `MouseButton`:

```java
public sealed interface TrayEvent permits TrayEvent.Click, TrayEvent.DoubleClick {
    MouseButton button();
    record Click(MouseButton button) implements TrayEvent {}
    record DoubleClick(MouseButton button) implements TrayEvent {}
}
```

### ImplicitExit

By default, closing the last window exits the application. Set `implicitExit` to `false` so the window hides on close and the event loop stays alive for tray icons:

```java
xss.it.jux.ui.Platform.setImplicitExit(false);
```

Use `xss.it.jux.ui.Platform.exit()` to terminate explicitly (typically from a tray "Exit" menu item).

### Complete Tray Application Example

This pattern is taken from the Jux Showcase demo (`JuxShowcaseApp.java`). It demonstrates the full tray lifecycle: loading an icon, building a menu with icon bytes on each item, wiring up menu actions (including navigation), and handling double-click to restore the window.

```java
@Override
public void start(Window window) throws Exception {
    window.setTitle("Tray App");
    window.setSize(800, 600);

    // Hide on close instead of exiting
    xss.it.jux.ui.Platform.setImplicitExit(false);

    // Create tray icon
    Image icon = Image.of("/icons/logo.png");
    byte[] iconBytes = icon.getData();
    TrayIcon tray = new TrayIcon(icon, "My App");

    // Context menu with icons on every item
    ContextMenu menu = new ContextMenuBuilder()
        .item("show", "Show Window", iconBytes)
        .item("devtools", "Open DevTools", iconBytes)
        .separator()
        .item("about", "About", iconBytes)
        .separator()
        .item("exit", "Exit", iconBytes)
        .build();

    menu.setOnItemClick(event -> {
        switch (event.itemId()) {
            case "show" -> Platform.runLater(window::show);
            case "devtools" -> Platform.runLater(window::openDevTools);
            case "about" -> Platform.runLater(() -> {
                window.show();
                // Navigate to the about page if using a router
            });
            case "exit" -> xss.it.jux.ui.Platform.exit();
        }
    });
    tray.setMenu(menu);

    // Double-click tray to show window
    tray.setOnEvent(event -> {
        if (event instanceof TrayEvent.DoubleClick dbl
                && dbl.button() == MouseButton.LEFT) {
            Platform.runLater(window::show);
        }
    });

    window.loadResources("/web", "index.html");
    window.show();
}
```

**Important:** Store the `TrayIcon` and `ContextMenu` as instance fields (not local variables) to prevent garbage collection. If either object is GC'd, the native handle is destroyed and the tray icon or menu disappears. The showcase demo stores them as:

```java
/** The system tray icon -- stored to prevent GC. */
private TrayIcon trayIcon;

/** The tray context menu -- stored to prevent GC while attached. */
private xss.it.jux.ui.menu.ContextMenu trayMenu;
```

### TrayIcon API Reference

```java
public final class TrayIcon implements AutoCloseable {
    TrayIcon(Image icon, String tooltip)
    void setTooltip(String tooltip)
    void setIcon(Image icon)
    void setMenu(ContextMenu menu)
    void setOnEvent(Consumer<TrayEvent> handler)
    Consumer<TrayEvent> getOnEvent()
    boolean isAlive()
    void close()
}
```

## OS Notifications

The `Notification` builder API sends native desktop notifications with full app branding, icons, urgency types, and sounds. On Windows, WinRT toast notifications are used with a properly registered AUMID — showing your app name and icon instead of default system branding. On macOS, Notification Center is used. On Linux, libnotify/D-Bus.

### Basic Notification

```java
Notification.builder("Update Available", "Version 2.0 is ready to install.")
    .appName("My App")
    .appIcon(Image.of("/icons/app.ico"))
    .show();
```

### With Type, Sound, and Inline Image

```java
Notification.builder("Build Failed", "Compilation errors in module core.")
    .appName("My App")
    .appIcon(Image.of("/icons/app.ico"))
    .type(NotificationType.ERROR)
    .icon(Image.of("/icons/error.png"))
    .sound(NotificationSound.ALARM)
    .show();
```

### NotificationType

Controls the urgency level:

```java
public enum NotificationType {
    INFORMATION(0),  // default — low urgency
    WARNING(1),      // normal urgency
    ERROR(2);        // critical urgency
}
```

### NotificationSound

Cross-platform sound enum. Each constant maps to platform-specific sound names automatically via `Platform.getOS()`:

```java
public enum NotificationSound {
    DEFAULT,   // Windows: "Default",   macOS: "Default",  Linux: "message-new-instant"
    IM,        // Windows: "IM",        macOS: "Tink",     Linux: "message-new-instant"
    MAIL,      // Windows: "Mail",      macOS: "Glass",    Linux: "message-new-email"
    REMINDER,  // Windows: "Reminder",  macOS: "Ping",     Linux: "alarm-clock-elapsed"
    SMS,       // Windows: "SMS",       macOS: "Tink",     Linux: "message-new-instant"
    ALARM,     // Windows: "Alarm",     macOS: "Sosumi",   Linux: "alarm-clock-elapsed"
    ALARM2,    // Windows: "Alarm2",    macOS: "Basso",    Linux: "alarm-clock-elapsed"
    CALL,      // Windows: "Call",      macOS: "Purr",     Linux: "phone-incoming-call"
    CALL2;     // Windows: "Call2",     macOS: "Hero",     Linux: "phone-incoming-call"
}
```

You can also pass a raw platform-specific sound name:

```java
.sound("Alarm5")  // Windows-specific sound name
```

Or use the boolean shorthand for the default sound:

```java
.sound(true)   // play default OS notification sound
.sound(false)  // silent (default)
```

### App Branding (Windows)

On Windows, the first call to `show()` with an `appName` and `appIcon` automatically creates a Start Menu shortcut with a registered Application User Model ID (AUMID). This is required for WinRT toast notifications to show your app identity instead of "Windows PowerShell".

- The shortcut is created at `%APPDATA%\Microsoft\Windows\Start Menu\Programs\<appName>.lnk`
- The ICO icon is stored at `%APPDATA%\JuxToolkit\app-icon.ico`
- This is a one-time operation (skipped if the shortcut already exists)

For production apps packaged with `jpackage`, the installer creates the Start Menu shortcut with a proper AUMID automatically.

### Threading

`Notification.Builder.show()` is safe to call from any thread, including virtual threads. Since it does not block the UI, you can fire it directly from a DOM event handler on a virtual thread:

```java
document.byId("notify-btn").addEventHandler(MouseEvent.CLICK, e -> {
    Thread.startVirtualThread(() -> {
        Notification.builder("Hello", "Notification from Jux!")
            .appName("My App")
            .appIcon(Image.of("/icons/app.ico"))
            .sound(NotificationSound.DEFAULT)
            .show();
    });
});
```

### Builder API Reference

```java
public final class Notification {
    static Builder builder(String title, String body)

    public static final class Builder {
        Builder appName(String appName)              // app identity name (notification header)
        Builder appIcon(Image appIcon)               // app identity icon (ICO, notification header)
        Builder type(NotificationType type)           // urgency level
        Builder icon(Image icon)                      // inline image (PNG, notification body)
        Builder sound(boolean enabled)                // default sound on/off
        Builder sound(NotificationSound sound)        // cross-platform sound enum
        Builder sound(String soundName)               // raw platform-specific sound name
        void show()                                   // send the notification

        // Getters
        String getAppName()
        String getTitle()
        String getBody()
        NotificationType getType()
        Image getIcon()
        String getSoundName()
    }
}
```

---

## Browser Context Menu Control

You can suppress or enable the browser's built-in right-click menu:

```java
// Suppress the browser context menu (Reload, Inspect, Copy, etc.)
window.setDefaultContextMenuEnabled(false);

// Re-enable it
window.setDefaultContextMenuEnabled(true);
```

This only affects the **browser's built-in menu**. Custom application context menus are not affected. The property can be toggled at any time, even while the webview is running.

## Browser Accelerator Keys Control

You can suppress or enable browser keyboard shortcuts:

```java
// Block F5 reload, Ctrl+R, Ctrl+L, etc.
window.setBrowserAcceleratorKeysEnabled(false);

// Re-enable browser shortcuts
window.setBrowserAcceleratorKeysEnabled(true);
```

This only affects **browser shortcuts**. Application-defined keyboard event handlers registered via the Jux event system are not affected.

## Platform Utilities

The `xss.it.jux.ui.Platform` class provides application-lifecycle utilities:

```java
// Check if the toolkit is initialized
boolean ready = Platform.isInitialized();

// Request application exit (triggers stop() and System.exit(0))
Platform.exit();
```

For thread delegation (`runLater`, `runAndWait`), use `xss.it.jux.core.Platform`:

```java
// Schedule work on the UI thread from a background thread
xss.it.jux.core.Platform.runLater(() -> {
    window.setTitle("Updated from background");
});

// Schedule and wait for completion
xss.it.jux.core.Platform.runAndWait(() -> {
    window.setSize(1024, 768);
});
```

## Summary of Utility Classes

| Class | Package | Description |
|-------|---------|-------------|
| `FileDialogBuilder` | `xss.it.jux.ui.dialog` | Fluent builder for native open/save file dialogs |
| `MessageDialog` | `xss.it.jux.ui.dialog` | Static methods for info, warning, error, and confirm dialogs |
| `HitSpot` | `xss.it.jux.ui.gui` | DOM-driven hit-test spot bound to an HTML element ID (recommended) |
| `HitTestRegion` | `xss.it.jux.ui.gui` | Static rectangular region with hit-test behavior (fallback) |
| `HitTestResult` | `xss.it.jux.ui.gui.HitTestRegion` | Enum of hit-test codes (CLIENT, CAPTION, CLOSE, etc.) |
| `Image` | `xss.it.jux.ui.gui` | Image wrapper for window/tray/menu icons |
| `MouseButton` | `xss.it.jux.ui.gui` | Enum: LEFT, RIGHT, MIDDLE -- used by tray events |
| `WindowEventHandler` | `xss.it.jux.ui.gui` | Functional interface for window event handling |
| `WindowState` | `xss.it.jux.ui.gui.misc` | Enum: NORMAL, MAXIMIZED, ICONIFIED, FULL_SCREEN |
| `Signals` | `xss.it.jux.ui.gui.misc` | Reserved IPC signal names (internal) |
| `Menu` | `xss.it.jux.ui.menu` | Native menu with item mutation and click handling |
| `ContextMenu` | `xss.it.jux.ui.menu` | Native context menu (popup display) |
| `ContextMenuBuilder` | `xss.it.jux.ui.menu` | Fluent builder for context menus with icon support |
| `MenuItem` | `xss.it.jux.ui.menu` | Immutable menu item descriptor (normal, separator, checkbox, radio) |
| `MenuEvent` | `xss.it.jux.ui.menu` | Event fired on menu item click (itemId + checked) |
| `TrayIcon` | `xss.it.jux.ui.tray` | System tray icon with menu and event handling |
| `TrayEvent` | `xss.it.jux.ui.tray` | Sealed: Click(MouseButton), DoubleClick(MouseButton) |
| `Notification` | `xss.it.jux.ui.notification` | Builder API for native OS notifications with app branding |
| `NotificationType` | `xss.it.jux.ui.notification` | Enum: INFORMATION, WARNING, ERROR -- urgency levels |
| `NotificationSound` | `xss.it.jux.ui.notification` | Cross-platform sound enum (DEFAULT, IM, MAIL, ALARM, etc.) |
| `Dialog<T>` | `xss.it.jux.ui.dialog` | Custom webview dialog with typed result and blocking `showAndWait()` |
| `PauseTransition` | `xss.it.jux.ui.animation` | JavaFX-style delayed action — waits, then runs callback on UI thread |
| `HostServices` | `xss.it.jux.ui` | Host environment access (browser, paths) |
| `Platform` | `xss.it.jux.ui` | Application lifecycle utilities |
