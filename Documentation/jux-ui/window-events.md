# Window Events

[< Back to jux-ui](README.md) | [Documentation Index](../README.md)

Jux Toolkit provides a JavaFX-style typed event system for window lifecycle events. Events are dispatched from the native event loop (powered by Tauri's `tao` crate) through the Panama FFI bridge to Java, where they fire on registered handlers.

## WindowEvent Class

`WindowEvent` extends the base `Event` class from jux-dom. It represents an event that occurs on a `Window` -- close requests, resize, focus changes, state transitions, and document readiness.

```java
package xss.it.jux.ui.gui.events;

public final class WindowEvent extends Event {
    // Event type constants (see below)
    // Properties
    public boolean isMainFrame()
}
```

### The `isMainFrame()` Property

Each `WindowEvent` carries a `mainFrame` flag indicating whether the event relates to the main (top-level) frame. This is particularly relevant for the `DOCUMENT_READY` event, where `isMainFrame() == true` means the top-level page finished loading (not an iframe or sub-resource).

```java
window.addEventHandler(WindowEvent.DOCUMENT_READY, event -> {
    if (event.isMainFrame()) {
        System.out.println("Main page loaded");
    } else {
        System.out.println("Iframe or sub-resource loaded");
    }
});
```

## Event Types

All event types form a hierarchy rooted at `WindowEvent.ANY`. Registering a handler on a parent type catches all child events.

### WindowEvent.ANY

The root event type for all window events. Registering a handler on `ANY` catches every window event:

```java
window.addEventHandler(WindowEvent.ANY, event -> {
    System.out.println("Window event: " + event.getEventType().getName());
});
```

### WindowEvent.CLOSE_REQUEST

Fired when the user or system requests the window to close (clicking the X button, Alt+F4, etc.). Consume the event to prevent closing.

**Native event tag:** 1 (CloseRequested)

```java
window.addEventHandler(WindowEvent.CLOSE_REQUEST, event -> {
    System.out.println("Close requested");
    // Optionally prevent closing
    event.consume();
});
```

### WindowEvent.RESIZED

Fired after the window has been resized. The `widthProperty()` and `heightProperty()` are updated before this event fires.

**Native event tag:** 10 (Resized)

### WindowEvent.FOCUSED

Fired when the window gains input focus. The `focusedProperty()` is set to `true` before this event fires.

**Native event tag:** 11 (Focused, payload = "true")

### WindowEvent.UNFOCUSED

Fired when the window loses input focus. The `focusedProperty()` is set to `false` before this event fires.

**Native event tag:** 11 (Focused, payload = "false")

### WindowEvent.MOVED

Fired after the window has been moved. The `xProperty()` and `yProperty()` are updated before this event fires.

**Native event tag:** 12 (Moved)

### WindowEvent.MAXIMIZED

Fired when the window is maximized. The `windowStateProperty()` is set to `MAXIMIZED` before this event fires.

**Native event tag:** 13 (Maximized)

### WindowEvent.MINIMIZED

Fired when the window is minimized (iconified). The `windowStateProperty()` is set to `ICONIFIED` before this event fires.

**Native event tag:** 14 (Minimized)

### WindowEvent.RESTORED

Fired when the window is restored from maximized or minimized state. The `windowStateProperty()` is set to `NORMAL` before this event fires.

**Native event tag:** 15 (Restored)

### WindowEvent.FULLSCREEN

Fired when the window enters fullscreen mode. The `windowStateProperty()` is set to `FULL_SCREEN` before this event fires.

**Native event tag:** 16 (Fullscreen)

### WindowEvent.DOCUMENT_READY

Fired when the webview content has finished loading and the DOM is ready. This is the signal that the `Document` is available via `window.getDocument()` and DOM manipulation is safe.

**Native event tag:** 0 (Ready)

This event triggers several internal actions:
1. The `Document` proxy is created and set on `documentProperty()`
2. The DOM event bridge JavaScript is injected
3. The message bridge JavaScript is injected
4. Buffered visibility and window state changes are applied
5. The event fires on registered handlers

### WindowEvent.WINDOW_SHOWING

Fired just before the window becomes visible. Consuming this event prevents the window from being shown. This is a pre-visibility event -- the window is not yet visible when this fires.

```java
window.addEventHandler(WindowEvent.WINDOW_SHOWING, event -> {
    System.out.println("Window is about to be shown");
    // event.consume() would prevent showing
});
```

### WindowEvent.WINDOW_SHOWN

Fired after the window has become visible. The `showingProperty()` is set to `true` before this event fires. The window is now on screen and rendering.

```java
window.addEventHandler(WindowEvent.WINDOW_SHOWN, event -> {
    System.out.println("Window is now visible");
});
```

### WindowEvent.WINDOW_HIDING

Fired just before the window is hidden. Consuming this event prevents the window from being hidden. This is a pre-visibility event -- the window is still visible when this fires.

```java
window.addEventHandler(WindowEvent.WINDOW_HIDING, event -> {
    System.out.println("Window is about to be hidden");
    // event.consume() would prevent hiding
});
```

### WindowEvent.WINDOW_HIDDEN

Fired after the window has been hidden. The `showingProperty()` is set to `false` before this event fires.

```java
window.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> {
    System.out.println("Window is now hidden");
});
```

## Event Type Hierarchy

```
WindowEvent.ANY
  +-- WindowEvent.CLOSE_REQUEST
  +-- WindowEvent.RESIZED
  +-- WindowEvent.FOCUSED
  +-- WindowEvent.UNFOCUSED
  +-- WindowEvent.MOVED
  +-- WindowEvent.MAXIMIZED
  +-- WindowEvent.MINIMIZED
  +-- WindowEvent.RESTORED
  +-- WindowEvent.FULLSCREEN
  +-- WindowEvent.DOCUMENT_READY
  +-- WindowEvent.WINDOW_SHOWING
  +-- WindowEvent.WINDOW_SHOWN
  +-- WindowEvent.WINDOW_HIDING
  +-- WindowEvent.WINDOW_HIDDEN
```

Registering on a parent type catches child events. For example, registering on `ANY` catches all events, while registering on `CLOSE_REQUEST` only catches close requests.

## WindowEventHandler

The functional interface for handling window events:

```java
@FunctionalInterface
public interface WindowEventHandler {
    void handle(WindowEvent event);
}
```

## Registering Event Handlers

### addEventHandler

Registers a handler that fires when an event of the given type (or any of its subtypes) occurs:

```java
window.addEventHandler(EventType<WindowEvent> eventType, WindowEventHandler handler)
```

Handlers are invoked in registration order. If a handler throws an exception, it is silently caught and subsequent handlers still fire.

### removeEventHandler

Removes a previously registered handler:

```java
window.removeEventHandler(EventType<WindowEvent> eventType, WindowEventHandler handler)
```

Both the event type and handler reference must match the original registration.

## Event Consumption

Call `event.consume()` to mark the event as consumed. For `CLOSE_REQUEST`, consuming the event prevents the window from closing:

```java
window.addEventHandler(WindowEvent.CLOSE_REQUEST, event -> {
    boolean canClose = confirmDialog("Are you sure?");
    if (!canClose) {
        event.consume();  // window stays open
    }
    // If not consumed, window closes normally
});
```

`event.isConsumed()` returns `true` after `consume()` has been called.

## WindowState Enum

The `WindowState` enum represents the visual state of a window. It is the value type for `windowStateProperty()`.

```java
public enum WindowState {
    NORMAL,       // Restored -- not maximized, minimized, or fullscreen
    MAXIMIZED,    // Fills the work area (excluding taskbar)
    ICONIFIED,    // Minimized to the taskbar
    FULL_SCREEN   // Covers the entire screen
}
```

### Using WindowState

```java
// Listen for state changes via the property
window.windowStateProperty().addListener((obs, oldState, newState) -> {
    System.out.println("State: " + oldState + " -> " + newState);
});

// Set state programmatically
window.setWindowState(WindowState.MAXIMIZED);
window.setWindowState(WindowState.NORMAL);

// Query state
boolean isMax = window.getWindowState() == WindowState.MAXIMIZED;

// Convenience methods
window.maximize();   // toggles MAXIMIZED <-> NORMAL
window.minimize();   // sets ICONIFIED
window.setFullscreen(true);   // sets FULL_SCREEN
window.setFullscreen(false);  // sets NORMAL
```

## Complete Examples

### Handling Close Request

```java
@Override
public void start(Window window) throws Exception {
    window.setTitle("Close Guard");
    window.setSize(800, 600);

    // Prevent accidental close
    window.addEventHandler(WindowEvent.CLOSE_REQUEST, event -> {
        System.out.println("Close requested -- checking for unsaved changes");

        if (hasUnsavedChanges()) {
            event.consume();  // prevent close
            // Show a confirmation dialog or notification
            window.send("dialog:show", Map.of(
                "title", "Unsaved Changes",
                "message", "Save before closing?"
            ));
        }
        // If not consumed, the window closes normally
    });

    // Also works with the simplified callback
    window.setOnCloseRequest(() -> {
        System.out.println("Close request handler called");
    });

    window.loadResources("/web", "index.html");
    window.show();
}
```

### Resize Tracking

```java
@Override
public void start(Window window) throws Exception {
    window.setTitle("Resize Tracker");
    window.setSize(800, 600);

    // Track resize via property listeners (fine-grained)
    window.widthProperty().addListener((obs, oldW, newW) -> {
        System.out.printf("Width: %.0f -> %.0f%n", oldW.doubleValue(), newW.doubleValue());
    });

    window.heightProperty().addListener((obs, oldH, newH) -> {
        System.out.printf("Height: %.0f -> %.0f%n", oldH.doubleValue(), newH.doubleValue());
    });

    // Or track via the RESIZED event (coarser)
    window.addEventHandler(WindowEvent.RESIZED, event -> {
        System.out.printf("Window resized to %.0f x %.0f%n",
            window.getWidth(), window.getHeight());
    });

    window.loadHtml("<h1>Resize me!</h1>");
    window.show();
}
```

### Focus and Unfocus Handling

```java
@Override
public void start(Window window) throws Exception {
    window.setTitle("Focus Tracker");
    window.setSize(800, 600);

    // Via property listener (recommended for boolean state)
    window.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
        if (isFocused) {
            window.setTitle("Focus Tracker (Active)");
        } else {
            window.setTitle("Focus Tracker (Inactive)");
        }
    });

    // Via event handlers (for more complex logic)
    window.addEventHandler(WindowEvent.FOCUSED, event -> {
        System.out.println("Window gained focus");
        // Resume animations, refresh data, etc.
    });

    window.addEventHandler(WindowEvent.UNFOCUSED, event -> {
        System.out.println("Window lost focus");
        // Pause animations, reduce refresh rate, etc.
    });

    window.loadHtml("<h1>Focus and unfocus this window</h1>");
    window.show();
}
```

### Document Ready Handler

```java
@Override
public void start(Window window) throws Exception {
    window.setTitle("Document Ready Demo");
    window.setSize(1024, 768);

    window.addEventHandler(WindowEvent.DOCUMENT_READY, event -> {
        if (event.isMainFrame()) {
            System.out.println("Main page loaded -- DOM is ready");

            Document doc = window.getDocument();
            if (doc != null) {
                // Safe to manipulate the DOM now
                doc.getElementById("status").setInnerText("Connected");
                doc.getElementById("version").setInnerText("v1.0.0");

                // Execute JavaScript
                doc.executeScript("console.log('Document ready from Java')");

                // Register DOM event handlers
                doc.byId("submit-btn").addEventHandler(
                    MouseEvent.CLICK, e -> {
                        System.out.println("Button clicked");
                    }
                );
            }
        }
    });

    window.loadResources("/web", "index.html");
    window.show();
}
```

### Window State Changes

```java
@Override
public void start(Window window) throws Exception {
    window.setTitle("State Demo");
    window.setSize(800, 600);

    // Listen for all state changes via the property
    window.windowStateProperty().addListener((obs, oldState, newState) -> {
        System.out.println("State: " + oldState + " -> " + newState);

        switch (newState) {
            case NORMAL -> System.out.println("Window restored to normal");
            case MAXIMIZED -> System.out.println("Window maximized");
            case ICONIFIED -> System.out.println("Window minimized to taskbar");
            case FULL_SCREEN -> System.out.println("Window entered fullscreen");
        }
    });

    // Listen for specific events
    window.addEventHandler(WindowEvent.MAXIMIZED, event -> {
        System.out.println("MAXIMIZED event fired");
    });

    window.addEventHandler(WindowEvent.MINIMIZED, event -> {
        System.out.println("MINIMIZED event fired");
    });

    window.addEventHandler(WindowEvent.RESTORED, event -> {
        System.out.println("RESTORED event fired");
    });

    window.addEventHandler(WindowEvent.FULLSCREEN, event -> {
        System.out.println("FULLSCREEN event fired");
    });

    // Catch all window events
    window.addEventHandler(WindowEvent.ANY, event -> {
        System.out.println("Any window event: " + event.getEventType().getName());
    });

    window.loadHtml("<h1>Try maximizing, minimizing, and restoring</h1>");
    window.show();

    // Start maximized
    window.setWindowState(WindowState.MAXIMIZED);
}
```

### Visibility Lifecycle

```java
@Override
public void start(Window window) throws Exception {
    window.setTitle("Visibility Tracker");
    window.setSize(800, 600);

    window.addEventHandler(WindowEvent.WINDOW_SHOWING, event -> {
        System.out.println("Window is about to be shown");
        // event.consume() would prevent showing
    });

    window.addEventHandler(WindowEvent.WINDOW_SHOWN, event -> {
        System.out.println("Window is now visible");
    });

    window.addEventHandler(WindowEvent.WINDOW_HIDING, event -> {
        System.out.println("Window is about to be hidden");
        // event.consume() would prevent hiding
    });

    window.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> {
        System.out.println("Window is now hidden");
    });

    window.loadResources("/web", "index.html");
    window.show();
}
```

## Event Dispatch Internals

Events flow from the native event loop through Panama FFI to Java:

```
tao event loop (native)
  --> upcall to Application.runEventCallback()
      --> dispatched to virtual thread (never blocks event loop)
          --> Window.fireNativeEvent(tag, payload)
              --> updates observable properties (with updatingFromNative guard)
              --> creates WindowEvent
              --> fires to all matching handlers
```

The `updatingFromNative` guard prevents feedback loops: when a native event updates a property (e.g., resize updates `width`), the property's change listener does not call back to native (which would cause an infinite loop).
