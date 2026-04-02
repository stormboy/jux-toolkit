# jux-ui Module

[< Back to Documentation Index](../README.md)

The **jux-ui** module is the top-level user-facing module of Jux Toolkit. It provides the application lifecycle, window management, IPC communication, DevTools integration, and all native FFI access. This is the **only module that directly calls native code** -- powered by [Tauri](https://tauri.app/)'s outstanding `wry` and `tao` crates, which handle the native webview and windowing across platforms. Tauri's team has built some of the best open-source desktop infrastructure available, and Jux Toolkit stands on their shoulders.

## What jux-ui Provides

- **Application lifecycle** -- extend `Application<W>`, override `start(Window)`, call `launch()` from `main()`
- **Window management** -- property-driven `Window` class with observable state (title, size, position, focus, etc.)
- **WebView integration** -- embedded native webview per window (WebView2 on Windows, WKWebView on macOS, WebKitGTK on Linux)
- **IPC system** -- two patterns: request/response commands and fire-and-forget messages, with automatic POJO databinding via Jackson Databind
- **DevTools** -- full browser DevTools (inspect, breakpoints, network tab) with runtime toggle
- **Custom chrome** -- remove the native titlebar and implement your own with HTML/CSS, using `HitSpot` (DOM-driven) or `HitTestRegion` (static), with Windows 11 snap layout support
- **Window events** -- JavaFX-style typed event system (close, resize, focus, move, maximize, minimize, fullscreen)
- **Native context menus** -- build OS-native menus with icons, separators, checkboxes, and click handlers
- **System tray** -- tray icons with context menus, event handling with `MouseButton` support, `implicitExit` control
- **OS notifications** -- native toast/banner notifications with app branding, icons, urgency types, and cross-platform sounds
- **Host services** -- open URIs in the default browser, resolve paths
- **Network interception** -- intercept and modify HTTP requests/responses (via jux-net integration)
- **Animation & transitions** -- `PauseTransition` for scheduling delayed actions on the UI thread (JavaFX-style). Visual UI animations should use CSS/JS in the webview.
- **Native FFI bridge** -- all Panama FFI calls to the Rust C ABI are encapsulated here, never exposed publicly

## Package Layout

| Package | Visibility | Contents |
|---------|-----------|----------|
| `xss.it.jux.ui` | Public | `Application`, `Platform`, `HostServices` |
| `xss.it.jux.ui.gui` | Public | `Window`, `Image`, `HitSpot`, `HitTestRegion`, `MouseButton`, `WindowEventHandler` |
| `xss.it.jux.ui.gui.events` | Public | `WindowEvent` |
| `xss.it.jux.ui.gui.misc` | Public | `WindowState`, `Signals` |
| `xss.it.jux.ui.ipc` | Public | `CommandHandler`, `InvokeMessage`, `IpcResponse`, `Message`, `MessageHandler`, `MessageRegistration`, `TypeReference`, `TypedMessageHandler` |
| `xss.it.jux.ui.menu` | Public | `Menu`, `ContextMenu`, `ContextMenuBuilder`, `MenuItem`, `MenuEvent` |
| `xss.it.jux.ui.tray` | Public | `TrayIcon`, `TrayEvent` |
| `xss.it.jux.ui.notification` | Public | `Notification`, `NotificationType`, `NotificationSound` |
| `xss.it.jux.ui.dialog` | Public | `Dialog<T>`, `FileDialogBuilder`, `MessageDialog` |
| `xss.it.jux.ui.animation` | Public | `PauseTransition` |
| `xss.it.jux.ui.plugin` | Public | `Plugin` |
| `com.xss.it.jux.ui.ffi` | Private | `JuxLib` (jextract-generated Panama bindings) |
| `com.xss.it.jux.ui` | Private | `BaseWindow` (abstract base for `Window` and `Dialog`) |
| `com.xss.it.jux.ui.handle` | Private | `AppHandle`, `WindowHandle`, `WebViewHandle`, `MenuHandle`, `TrayHandle`, `WindowAccessor`, `WindowInitializer` |
| `com.xss.it.jux.ui.ipc` | Private | `CommandDispatcher`, `MessageDispatcher`, `ResponseToken`, `UpcallRegistry` |
| `com.xss.it.jux.ui.arena` | Private | `NativeArena` (confined arena helpers) |
| `com.xss.it.jux.ui.js` | Private | `JsLiteral`, `JsSnippets`, `JsonConverter` |
| `com.xss.it.jux.ui.databind` | Private | `Databind`, `JuxObjectMapper` (Jackson wrapper) |

## Sub-Documentation

- [Application Lifecycle](application.md) -- `Application<W>`, `init()`, `start()`, `stop()`, `launch()`
- [Window API](window.md) -- properties, content loading, DevTools, custom chrome, child windows
- [IPC System](ipc.md) -- commands, messages, `InvokeMessage`, `IpcResponse`, `Message`
- [Window Events](window-events.md) -- `WindowEvent` types, handlers, `WindowState`
- [Dialogs, Menus & Utilities](dialogs-menus.md) -- `HitTestRegion`, `Image`, `HostServices`, native menus, system tray

## The Canonical Jux Application

```java
import xss.it.jux.ui.Application;
import xss.it.jux.ui.gui.Window;
import xss.it.jux.ui.gui.Image;
import xss.it.jux.ui.ipc.IpcResponse;

public class HelloWorldApp extends Application<Window> {

    @Override
    public void init() throws Exception {
        // Pre-start setup (runs on Jux-Launcher thread)
        // Safe to do blocking I/O here -- database init, config loading, etc.
    }

    @Override
    public void start(Window window) throws Exception {
        // Configure the primary window (runs on the UI thread)
        window.setTitle("Hello World");
        window.setSize(1024, 768);

        // Set window icon
        window.getIcons().add(Image.of("/icons/app-icon.png"));

        // Register an IPC command handler
        window.command("greet", msg -> {
            String name = msg.getString("name");
            return IpcResponse.ok("Hello, " + name + "!");
        });

        // Load web content from classpath resources
        window.loadResources("/web", "index.html");

        // Show the window
        window.show();
    }

    @Override
    public void stop() throws Exception {
        // Cleanup on shutdown (save state, close connections)
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

## Dependencies

jux-ui depends on all other Jux modules:

```
jux-ui
  +-- jux-dom (transitive)
  +-- jux-net (transitive)
  +-- jux-core (transitive)
  +-- jux-base (transitive via jux-core)
```

Users only need to depend on `jux-ui` to get the full framework.

## Native Access

jux-ui is the single gateway to native code. The native webview integration is powered by Tauri's `wry` (webview) and `tao` (windowing) crates -- two of the most well-engineered pieces of the Tauri ecosystem, maintained by an exceptional team of open-source developers. The Rust C ABI crate (`c-abi/`) exposes `extern "C"` functions that jux-ui calls via Java's Panama FFI (`java.lang.foreign`). No other module calls native code directly.

All native handles (`AppHandle`, `WindowHandle`, `WebViewHandle`) are private implementation details -- they never appear in the public API. Users interact with `Application`, `Window`, `Dialog`, and `Document`.

The internal `BaseWindow` abstract class (in `com.xss.it.jux.ui`, non-exported) provides core window infrastructure shared by both `Window` and `Dialog`. `Window` adds window state management, custom chrome, and snap layouts. `Dialog<T>` adds an optional owner, a typed result property, and `showAndWait()` blocking.
