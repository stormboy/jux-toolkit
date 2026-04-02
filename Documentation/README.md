# Jux Toolkit Documentation

> **Build desktop apps with Java + HTML/CSS/JS** — powered by native webviews, modeled after JavaFX.

Jux Toolkit is a Java desktop application framework that combines the power of Java for application logic with the flexibility of web technologies for UI rendering. It uses the operating system's native WebView (WebKit on macOS, WebView2 on Windows, WebKitGTK on Linux) for rendering, resulting in small binaries and modern browser-grade UI capabilities.

### Powered by Tauri

None of this would be possible without the incredible work of the [Tauri](https://tauri.app/) team. Jux Toolkit is built on top of Tauri's `wry` (webview) and `tao` (windowing) crates — two of the most well-engineered pieces of open-source infrastructure in the desktop application space. The Tauri developers have done an outstanding job creating a reliable, performant, and cross-platform foundation for native webview integration. We owe them a massive thank you for making projects like Jux Toolkit possible. If you're building desktop apps in Rust, go check out [Tauri](https://tauri.app/) — they are some of the best developers in the open-source community.

---

## Quick Navigation

### Getting Started

- [Getting Started Guide](getting-started.md) — Your first Jux application in 5 minutes
- [Architecture Overview](architecture.md) — How Jux Toolkit is structured

### Module Documentation

| Module | Description | Guide |
|--------|-------------|-------|
| [**jux-base**](jux-base/README.md) | Observable properties, collections, bindings, JSON | Foundation layer (pure Java, zero native deps) |
| [**jux-core**](jux-core/README.md) | Platform detection, annotations, exceptions, i18n | Shared utilities, types & internationalization |
| [**jux-dom**](jux-dom/README.md) | Document, Element hierarchy, events, components | DOM manipulation from Java |
| [**jux-ui**](jux-ui/README.md) | Application, Window, IPC, POJO Databind, DevTools | Application framework & native bridge |
| [**jux-net**](jux-net/README.md) | Request/response interception, CORS, filtering | Network interception layer |
| [**jux-robot**](jux-robot/README.md) | Mouse, keyboard, screen capture, pixel color | Desktop automation via Rust FFI |

### Animation & Transitions

The `xss.it.jux.ui.animation` package provides JavaFX-style timed transitions for scheduling delayed actions on the UI thread:

- **`PauseTransition`** -- waits for a duration, then executes an action on the UI thread via `Platform.runLater()`

```java
var pause = new PauseTransition(Duration.ofMillis(600));
pause.setOnFinished(() -> window.maximize());
pause.play();
```

> **Note:** For visual UI animations (transitions, transforms, keyframes), use CSS animations or the Web Animations API in the webview -- they run at native frame rates. The Java-side animation classes are for scheduling timed Java-side actions, not visual animations.

### Frontend Freedom

Jux does not dictate what frontend technology you use. The webview is a full-featured browser engine, so you can use **any web framework** for your UI:

- **React**, **Vue**, **Svelte**, **Angular**, **Solid** -- or plain HTML/CSS/JS
- **Tailwind CSS**, **Bootstrap**, **Material UI** -- any CSS framework
- **i18next**, **vue-i18n**, **react-intl** -- any JS i18n library (in addition to or instead of the Java-side i18n)
- **Web Animations API**, **GSAP**, **Framer Motion** -- any animation library
- **Clipboard API**, **Drag and Drop**, **IndexedDB**, **Web Workers** -- all standard web APIs work

Jux provides the native shell (windows, tray, dialogs, IPC, custom chrome). You pick the frontend stack.

### Advanced Topics

| Topic | Description |
|-------|-------------|
| [Threading Model](advanced/threading.md) | Main thread, virtual threads, `Platform.runLater()` |
| [Memory Management](advanced/memory-management.md) | PointerRegistry, handle lifecycle, GC safety |
| [Native Bridge (FFI)](advanced/native-bridge.md) | Panama FFI, C ABI, Rust interop |

---

## Module Dependency Graph

```
demo (examples)
  |
  +-- jux-ui        <-- Top-level user-facing module
  |     |
  |     +-- jux-dom      DOM API & events
  |     +-- jux-net      Network interception
  |     +-- jux-core     Platform, exceptions, annotations
  |           |
  |           +-- jux-base   Properties, collections, bindings, JSON
  |
  +-- jux-dom (direct)
  +-- jux-net (direct)

jux-robot          <-- Standalone desktop automation
  |
  +-- jux-core     Platform, native library loading
        |
        +-- jux-base   Properties, collections, bindings, JSON
```

**Key rule:** `jux-ui` and `jux-robot` call native FFI directly. All other modules access native functionality through `jux-ui`'s public API.

---

## Requirements

- **Java 25+** (with preview features enabled)
- **Gradle 9.x** (Groovy DSL)
- OS: Windows 10+, macOS 11+, or Linux (with GTK3 + WebKitGTK)

## JVM Flags

```
--enable-preview
--enable-native-access=xss.it.jux.ui,xss.it.jux.robot
```

---

## At a Glance

```java
public class HelloWorldApp extends Application<Window> {

    @Override
    public void start(Window window) {
        window.setTitle("Hello World");
        window.setSize(800, 600);

        // Load HTML content
        window.loadHtml("<h1>Hello from Jux!</h1><button id='btn'>Click Me</button>");

        // Register an IPC command handler
        window.command("greet", msg -> {
            String name = msg.getString("name");
            return IpcResponse.ok("Hello, " + name + "!");
        });

        // React to window property changes (JavaFX-style)
        window.titleProperty().addListener((obs, oldVal, newVal) -> {
            System.out.println("Title changed: " + oldVal + " -> " + newVal);
        });

        window.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

---

## Documentation Conventions

Throughout this documentation:

- **`xss.it.jux.*`** packages are **public API** — safe to use in your application code
- **`com.xss.it.jux.*`** packages are **internal** — never import these
- Code examples are complete and runnable unless noted otherwise
- `// ...` in code indicates omitted boilerplate for brevity
- Cross-references link to related documentation sections

---

*Jux Toolkit v1.0.0 | Java 25 | [GitHub Repository](https://github.com/xss-it/jux-toolkit)*
