# Getting Started with Jux Toolkit

[< Back to Documentation Index](README.md)

---

## Overview

This guide walks you through creating your first Jux Toolkit desktop application. By the end, you'll have a working app with a native window, HTML-based UI, and Java-to-JavaScript communication.

---

## Prerequisites

| Requirement | Version | Notes |
|-------------|---------|-------|
| JDK | 25+ | Must support `--enable-preview` and Panama FFI |
| Gradle | 9.x | Groovy DSL only (no `.gradle.kts`) |
| OS | Windows 10+, macOS 11+, Linux | Native WebView required |

---

## Project Setup

### 1. Create Project Structure

```
my-jux-app/
├── src/
│   └── main/
│       ├── java/
│       │   ├── module-info.java
│       │   └── com/example/myapp/
│       │       └── MyApp.java
│       └── resources/
│           └── web/
│               └── index.html
├── build.gradle
└── settings.gradle
```

### 2. Configure `settings.gradle`

```groovy
rootProject.name = 'my-jux-app'
```

### 3. Configure `build.gradle`

```groovy
plugins {
    id 'java'
    id 'application'
}

group = 'com.example'
version = '1.0.0'

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation 'xss.it:jux-ui:1.0.0'
    implementation 'xss.it:jux-dom:1.0.0'
    // jux-base and jux-core are pulled in transitively
}

application {
    mainClass = 'com.example.myapp.MyApp'
    applicationDefaultJvmArgs = [
        '--enable-preview',
        '--enable-native-access=xss.it.jux.ui'
    ]
}

tasks.withType(JavaCompile).configureEach {
    options.compilerArgs += ['--enable-preview']
}
```

### 4. Configure `module-info.java`

```java
module com.example.myapp {
    requires xss.it.jux.ui;
    requires xss.it.jux.dom;

    // Export your application package
    exports com.example.myapp;
}
```

---

## Your First Application

### 5. Create `MyApp.java`

```java
package com.example.myapp;

import xss.it.jux.ui.Application;
import xss.it.jux.ui.gui.Window;
import xss.it.jux.ui.ipc.IpcResponse;

public class MyApp extends Application<Window> {

    @Override
    public void init() throws Exception {
        // Called before start() — perform non-UI setup here
        System.out.println("Initializing MyApp...");
    }

    @Override
    public void start(Window window) throws Exception {
        // Configure the primary window
        window.setTitle("My First Jux App");
        window.setSize(1024, 768);

        // Load the HTML UI from classpath resources
        window.loadUrl(getClass().getResource("/web/index.html").toURI());

        // Register an IPC command — callable from JavaScript
        window.command("sayHello", msg -> {
            String name = msg.getString("name");
            return IpcResponse.ok("Hello, " + name + "! Welcome to Jux.");
        });

        // Enable DevTools for debugging (Ctrl+Shift+I / Cmd+Option+I)
        window.setDevToolsEnabled(true);

        // Show the window
        window.show();
    }

    @Override
    public void stop() throws Exception {
        // Called on shutdown — clean up resources
        System.out.println("Shutting down MyApp...");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

### 6. Create `index.html`

```html
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My First Jux App</title>
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            height: 100vh;
            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
            color: white;
        }
        h1 { font-size: 2.5rem; margin-bottom: 1rem; }
        p { font-size: 1.2rem; margin-bottom: 2rem; opacity: 0.9; }
        input {
            padding: 0.75rem 1.5rem;
            font-size: 1rem;
            border: none;
            border-radius: 8px;
            width: 300px;
            margin-bottom: 1rem;
        }
        button {
            padding: 0.75rem 2rem;
            font-size: 1rem;
            border: none;
            border-radius: 8px;
            background: white;
            color: #764ba2;
            cursor: pointer;
            font-weight: bold;
            transition: transform 0.1s;
        }
        button:hover { transform: scale(1.05); }
        button:active { transform: scale(0.95); }
        #result {
            margin-top: 1.5rem;
            font-size: 1.3rem;
            font-weight: bold;
            min-height: 2rem;
        }
    </style>
</head>
<body>
    <h1>My First Jux App</h1>
    <p>Enter your name and click the button to invoke a Java command:</p>

    <input type="text" id="nameInput" placeholder="Your name..." />
    <button onclick="greet()">Say Hello</button>
    <div id="result"></div>

    <script>
        // Import the Tauri invoke API
        const { invoke } = window.__TAURI__.core;

        async function greet() {
            const name = document.getElementById('nameInput').value || 'World';
            try {
                // Call the Java command handler registered with window.command("sayHello", ...)
                const response = await invoke('sayHello', { name: name });
                document.getElementById('result').textContent = response;
            } catch (error) {
                document.getElementById('result').textContent = 'Error: ' + error;
            }
        }

        // Allow pressing Enter to submit
        document.getElementById('nameInput').addEventListener('keydown', (e) => {
            if (e.key === 'Enter') greet();
        });
    </script>
</body>
</html>
```

### 7. Run Your Application

```bash
./gradlew run
```

You should see a native window appear with your HTML UI. Type a name and click "Say Hello" — the JavaScript calls `invoke('sayHello', ...)`, which is handled by your Java `CommandHandler`, and the response is displayed in the UI.

---

## Application Lifecycle

The lifecycle follows the JavaFX pattern:

```
main() -> launch() -> init() -> start(Window) -> [running] -> stop()
```

| Phase | Thread | Purpose |
|-------|--------|---------|
| `main()` | Main thread | Call `launch()` to start the framework |
| `init()` | Launcher thread | Non-UI setup (database, config, services) |
| `start(Window)` | UI thread | Configure window, register handlers, show UI |
| `stop()` | UI thread | Clean up resources on shutdown |

---

## Key Concepts

### Observable Properties (JavaFX-style)

Every piece of window state is an observable property. React to changes with listeners:

```java
// React to title changes
window.titleProperty().addListener((obs, oldTitle, newTitle) -> {
    System.out.println("Title: " + oldTitle + " -> " + newTitle);
});

// React to window resize
window.widthProperty().addListener((obs, oldW, newW) -> {
    System.out.println("Width changed to: " + newW);
});

// Bind properties together
SimpleStringProperty appTitle = new SimpleStringProperty("My App");
window.titleProperty().bind(appTitle);
appTitle.setValue("Updated Title"); // Window title updates automatically
```

See: [Properties Guide](jux-base/properties.md)

### DOM Manipulation from Java

Access and modify the HTML DOM directly from Java code:

```java
Document doc = window.getDocument();

// Select elements and modify them
doc.byId("header").setInnerText("Welcome!");
doc.select(".card").addClass("active");
doc.byId("counter").setAttribute("data-count", "42");

// Execute JavaScript
doc.executeScript("console.log('Hello from Java!')");

// Evaluate JavaScript and get the result
String title = doc.evaluateScript("document.title");
```

See: [Document Guide](jux-dom/document.md), [Elements Guide](jux-dom/elements.md)

### Event Handling (JavaFX-style)

Handle DOM events with type-safe handlers:

```java
// Mouse events
doc.byId("btn").addEventHandler(MouseEvent.CLICK, event -> {
    System.out.println("Clicked at: " + event.getClientX() + ", " + event.getClientY());
});

// Keyboard events
doc.byId("input").addEventHandler(KeyEvent.KEYDOWN, event -> {
    if ("Enter".equals(event.getKey())) {
        System.out.println("Enter pressed!");
    }
});

// Window events
window.addEventHandler(WindowEvent.CLOSE_REQUEST, event -> {
    System.out.println("User wants to close the window");
    event.consume(); // Prevent close
});
```

See: [Events Guide](jux-dom/events.md), [Window Events Guide](jux-ui/window-events.md)

### IPC — Java-JavaScript Communication

Two communication patterns, with automatic POJO databinding (Jackson Databind):

```java
// 1. Commands (request/response) — JS calls Java, gets a response
window.command("fetchUser", msg -> {
    int userId = msg.getInt("id");
    User user = userService.findById(userId);
    return IpcResponse.ok(user);  // POJO auto-serialized to JSON
});

// 2. Commands with POJO deserialization — no manual JSON extraction
window.command("createUser", msg -> {
    User user = msg.as(User.class);     // JSON -> POJO automatically
    userService.save(user);
    return IpcResponse.ok(user);         // POJO -> JSON automatically
});

// 3. Messages (fire-and-forget) — JS sends, Java handles, no response
window.on("analytics", msg -> {
    String event = msg.getString("event");
    analytics.track(event);
});

// 4. Typed messages — receive POJOs directly
window.on("user:created", User.class, (User user) -> {
    System.out.println("New user: " + user.getName());
});
```

See: [IPC Guide](jux-ui/ipc.md)

---

## Web Framework Integration

Since Jux renders UI through a standard webview, you can use any web framework for your frontend. Here are quick setup examples:

### Using with React (Vite)

```bash
# Create a React app in the web directory
npm create vite@latest web -- --template react
cd web && npm install && npm run build
```

Then point your Jux app at the build output:

```java
window.loadResources("myapp", "/web/dist", "index.html");
```

### Using with Vue

```bash
npm create vite@latest web -- --template vue
cd web && npm install && npm run build
```

### Using with Plain HTML/CSS/JS

No build step needed. Place your files in `src/main/resources/web/` and load them directly:

```java
window.loadResources("/web", "index.html");
```

### Calling Java from Any Framework

Regardless of which framework you use, IPC works the same way:

```javascript
// Works in React, Vue, Svelte, plain JS -- any framework
const result = await __jux.invoke('greet', { name: 'World' });

// Listen for events from Java
__jux.on('data:update', (data) => {
    console.log('Received:', data);
});

// Send fire-and-forget messages to Java
__jux.send('analytics:pageview', { page: '/home' });
```

---

## Next Steps

- [Architecture Overview](architecture.md) — Understand how the modules fit together
- [jux-base: Properties](jux-base/properties.md) — Deep dive into the reactive property system
- [jux-dom: Events](jux-dom/events.md) — Full event system reference
- [jux-ui: Window](jux-ui/window.md) — All window configuration options
- [jux-core: Internationalization](jux-core/i18n.md) — Add multi-language support (Java-side or web-side)
- [jux-net: Network Interception](jux-net/request-interception.md) — Intercept and modify HTTP requests

---

[< Back to Documentation Index](README.md)
