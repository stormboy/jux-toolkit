# Exception Hierarchy

[< Back to jux-core](README.md) | [Documentation Index](../README.md)

> A complete set of checked and unchecked exceptions with contextual fields and factory methods -- designed for precise, programmatic error handling across the Jux Toolkit framework.

---

## Table of Contents

1. [Design Philosophy](#design-philosophy)
2. [Hierarchy Overview](#hierarchy-overview)
3. [Base Exceptions](#base-exceptions)
4. [Checked Exceptions (Recoverable)](#checked-exceptions-recoverable)
5. [Unchecked Exceptions (Programming Errors)](#unchecked-exceptions-programming-errors)
6. [Factory Methods](#factory-methods)
7. [Checked vs Unchecked Guidance](#checked-vs-unchecked-guidance)
8. [Complete Examples](#complete-examples)

---

## Design Philosophy

Jux Toolkit exceptions follow these principles:

1. **Contextual fields** -- every exception carries structured data (not just a message string) that enables programmatic error handling. For example, `JuxThreadException` carries `expectedThread` and `actualThread` as separate fields.

2. **Human-readable messages** -- every exception's `getMessage()` includes the contextual fields in a readable format, suitable for logging.

3. **Factory methods** -- clean static factory methods for common construction patterns, avoiding verbose constructor calls.

4. **Checked for recoverable errors** -- I/O failures, native errors, lifecycle violations, and network errors are checked exceptions because the caller can retry, show a dialog, or take corrective action.

5. **Unchecked for programming errors** -- wrong thread, null handle, bad state, and DOM failures are unchecked exceptions because they indicate bugs that should be fixed in code, not caught at runtime.

---

## Hierarchy Overview

All exceptions live in the `xss.it.jux.core.exception` package.

```
java.lang.Exception
  |
  +-- JuxException (checked -- recoverable errors)
        |
        +-- JuxNativeException        Native FFI returned non-zero error code
        +-- JuxIpcException           IPC dispatch failure
        +-- JuxAssetException         Asset loading/resolution failure
        +-- JuxLifecycleException     Lifecycle state violation
        +-- JuxNetworkException       Network request failure
        +-- JuxComponentException     Component mounting/unmounting failure

java.lang.RuntimeException
  |
  +-- JuxRuntimeException (unchecked -- programming errors)
        |
        +-- JuxThreadException        Wrong-thread access
        +-- JuxStateException         Invalid property/component state
        +-- JuxHandleException        Null or closed native handle
        +-- JuxDomException           DOM operation failure
        +-- JuxScriptException        JavaScript execution error
```

---

## Base Exceptions

### JuxException (Checked)

```java
public class JuxException extends Exception
```

The base checked exception for the Jux Toolkit. All domain-specific checked exceptions extend this class. Use this as a catch-all for any recoverable Jux error.

**Constructors:**

```java
public JuxException(String message)
public JuxException(String message, Throwable cause)
```

### JuxRuntimeException (Unchecked)

```java
public class JuxRuntimeException extends RuntimeException
```

The base unchecked exception for the Jux Toolkit. All domain-specific unchecked exceptions extend this class. Use this as a catch-all for any Jux programming error.

**Constructors:**

```java
public JuxRuntimeException(String message)
public JuxRuntimeException(String message, Throwable cause)
```

---

## Checked Exceptions (Recoverable)

These exceptions extend `JuxException` and must be caught or declared. They represent conditions that the caller can potentially recover from.

---

### JuxNativeException

```java
public class JuxNativeException extends JuxException
```

Thrown when the native layer (the Rust C ABI crate, powered by Tauri's `wry` and `tao`) returns a non-zero error code. Wraps platform-specific error codes and messages.

**Contextual Fields:**

| Field | Type | Getter | Description |
|-------|------|--------|-------------|
| `errorCode` | `int` | `getErrorCode()` | The native error code returned by the platform |
| `nativeMessage` | `String` | `getNativeMessage()` | The native error message from the Rust/C layer |

**Constructors:**

```java
public JuxNativeException(int errorCode, String nativeMessage)
public JuxNativeException(int errorCode, String nativeMessage, Throwable cause)
```

**Factory Method:**

```java
// Creates a new JuxNativeException from a native error code and message
public static JuxNativeException of(int code, String nativeMsg)
```

**Message Format:** `"Native error [code=42]: Window creation failed"`

---

### JuxIpcException

```java
public class JuxIpcException extends JuxException
```

Thrown when an inter-process communication (IPC) operation fails between the Java host and the native/browser process.

**Contextual Fields:**

| Field | Type | Getter | Description |
|-------|------|--------|-------------|
| `command` | `String` | `getCommand()` | The IPC command that was being executed |
| `payload` | `String` | `getPayload()` | The payload involved (may be null) |

**Constructors:**

```java
public JuxIpcException(String message, String command, String payload)
public JuxIpcException(String message, String command, String payload, Throwable cause)
```

**Factory Method:**

```java
// Creates a new JuxIpcException for a failed IPC command
public static JuxIpcException forCommand(String cmd, String reason)
```

**Message Format:** `"IPC error for command 'greet': Handler threw NullPointerException"`

---

### JuxAssetException

```java
public class JuxAssetException extends JuxException
```

Thrown when an asset loading or resolution operation fails -- for example, when a classpath resource cannot be found or an HTML template fails to load.

**Contextual Fields:**

| Field | Type | Getter | Description |
|-------|------|--------|-------------|
| `assetPath` | `String` | `getAssetPath()` | The path of the asset that caused the error |

**Constructors:**

```java
public JuxAssetException(String message, String assetPath)
public JuxAssetException(String message, String assetPath, Throwable cause)
```

**Factory Method:**

```java
// Creates a new JuxAssetException for a failed asset at the given path
public static JuxAssetException forPath(String path, String reason)
```

**Message Format:** `"Asset error [/web/missing.html]: File not found on classpath"`

---

### JuxLifecycleException

```java
public class JuxLifecycleException extends JuxException
```

Thrown when an operation violates the expected lifecycle state -- for example, attempting to show a window after the application has shut down.

**Contextual Fields:**

| Field | Type | Getter | Description |
|-------|------|--------|-------------|
| `expectedState` | `String` | `getExpectedState()` | The lifecycle state that was expected |
| `actualState` | `String` | `getActualState()` | The lifecycle state that was encountered |

**Constructors:**

```java
public JuxLifecycleException(String message, String expectedState, String actualState)
public JuxLifecycleException(String message, String expectedState, String actualState, Throwable cause)
```

**Factory Method:**

```java
// Creates a new JuxLifecycleException for a state mismatch
public static JuxLifecycleException of(String expected, String actual)
```

**Message Format:** `"Lifecycle violation: expected state 'RUNNING' but was 'STOPPED'"`

---

### JuxNetworkException

```java
public class JuxNetworkException extends JuxException
```

Thrown when a network request fails -- used by the `jux-net` module for request/response interception errors.

**Contextual Fields:**

| Field | Type | Getter | Description |
|-------|------|--------|-------------|
| `requestUri` | `URI` | `getRequestUri()` | The URI of the request that failed |
| `statusCode` | `int` | `getStatusCode()` | The HTTP status code, or `-1` if no response |

**Constructors:**

```java
public JuxNetworkException(String message, URI requestUri, int statusCode)
public JuxNetworkException(String message, URI requestUri, int statusCode, Throwable cause)
```

**Factory Method:**

```java
// Creates a new JuxNetworkException for a failed network request
public static JuxNetworkException forRequest(URI uri, int status, String reason)
```

**Message Format:** `"Network error [404] for https://api.example.com/data: Not Found"`

---

### JuxComponentException

```java
public class JuxComponentException extends JuxException
```

Thrown when a component operation fails -- mounting, unmounting, or template loading.

**Contextual Fields:**

| Field | Type | Getter | Description |
|-------|------|--------|-------------|
| `componentClass` | `String` | `getComponentClass()` | The fully qualified class name of the component |
| `selector` | `String` | `getSelector()` | The CSS selector associated with the component |

**Constructors:**

```java
public JuxComponentException(String message, String componentClass, String selector)
public JuxComponentException(String message, String componentClass, String selector, Throwable cause)
```

**Factory Method:**

```java
// Creates a new JuxComponentException for a component failure
public static JuxComponentException forComponent(String clazz, String sel, String reason)
```

**Message Format:** `"Component error [com.app.Sidebar, selector='#sidebar']: Mount point not found in DOM"`

---

## Unchecked Exceptions (Programming Errors)

These exceptions extend `JuxRuntimeException` and do not need to be caught or declared. They indicate bugs in application code that should be fixed.

---

### JuxThreadException

```java
public class JuxThreadException extends JuxRuntimeException
```

Thrown when an operation is invoked on the wrong thread. Typically thrown by `Platform.checkJuxThread()` when a UI-thread-only operation is called from a background thread.

**Contextual Fields:**

| Field | Type | Getter | Description |
|-------|------|--------|-------------|
| `expectedThread` | `String` | `getExpectedThread()` | The name of the expected thread |
| `actualThread` | `String` | `getActualThread()` | The name of the actual thread |

**Constructors:**

```java
public JuxThreadException(String message, String expectedThread, String actualThread)
public JuxThreadException(String message, String expectedThread, String actualThread, Throwable cause)
```

**Factory Method:**

```java
// Creates a new JuxThreadException for a wrong-thread violation
public static JuxThreadException wrongThread(String expected, String actual)
```

**Message Format:** `"Expected thread 'JuxThread-1' but running on 'virtual-thread-42'"`

---

### JuxStateException

```java
public class JuxStateException extends JuxRuntimeException
```

Thrown when a property or component is in an invalid state -- for example, attempting to `setValue()` on a bound property.

**Contextual Fields:**

| Field | Type | Getter | Description |
|-------|------|--------|-------------|
| `propertyName` | `String` | `getPropertyName()` | The name of the property in an invalid state |
| `reason` | `String` | `getReason()` | Description of why the state is invalid |

**Constructors:**

```java
public JuxStateException(String message, String propertyName, String reason)
public JuxStateException(String message, String propertyName, String reason, Throwable cause)
```

**Factory Method:**

```java
// Creates a new JuxStateException for an invalid property state
public static JuxStateException forProperty(String name, String reason)
```

**Message Format:** `"Invalid state for property 'title': Cannot set value while property is bound"`

---

### JuxHandleException

```java
public class JuxHandleException extends JuxRuntimeException
```

Thrown when an operation is attempted on a closed native handle -- the pointer is null because the native resource has already been released.

**Contextual Fields:**

| Field | Type | Getter | Description |
|-------|------|--------|-------------|
| `handleType` | `String` | `getHandleType()` | The type of native handle (e.g., "Window", "WebView") |

**Constructors:**

```java
public JuxHandleException(String message, String handleType)
public JuxHandleException(String message, String handleType, Throwable cause)
```

**Factory Method:**

```java
// Creates a new JuxHandleException for a closed handle
public static JuxHandleException closed(String type)
```

**Message Format:** `"Window handle is closed (pointer is null)"`

---

### JuxDomException

```java
public class JuxDomException extends JuxRuntimeException
```

Thrown when a DOM operation fails -- CSS selector query errors, element manipulation failures, or script evaluation problems.

**Contextual Fields:**

| Field | Type | Getter | Description |
|-------|------|--------|-------------|
| `selector` | `String` | `getSelector()` | The CSS selector involved (nullable) |
| `jsExpression` | `String` | `getJsExpression()` | The JavaScript expression involved (nullable) |

**Constructors:**

```java
public JuxDomException(String message, String selector, String jsExpression)
public JuxDomException(String message, String selector, String jsExpression, Throwable cause)
```

**Factory Methods:**

```java
// For a failed CSS selector query
public static JuxDomException forSelector(String sel, String reason)

// For a failed JavaScript expression
public static JuxDomException forScript(String js, String reason)
```

**Message Formats:**
- `"DOM error for selector '#missing': Element not found in DOM"`
- `"DOM error for script 'document.bad()': TypeError: bad is not a function"`

---

### JuxScriptException

```java
public class JuxScriptException extends JuxRuntimeException
```

Thrown when a JavaScript evaluation fails in the webview.

**Contextual Fields:**

| Field | Type | Getter | Description |
|-------|------|--------|-------------|
| `script` | `String` | `getScript()` | The JavaScript source code that failed |
| `jsError` | `String` | `getJsError()` | The error message from the JavaScript engine |

**Constructors:**

```java
public JuxScriptException(String message, String script, String jsError)
public JuxScriptException(String message, String script, String jsError, Throwable cause)
```

**Factory Method:**

```java
// Creates a new JuxScriptException for a failed JavaScript evaluation
public static JuxScriptException forScript(String script, String jsError)
```

**Message Format:**
```
JavaScript error: SyntaxError: Unexpected token
Script: function( { bad syntax }
```

---

## Factory Methods

Every exception provides static factory methods for clean construction. This avoids verbose constructor calls and ensures consistent message formatting.

### Summary Table

| Exception | Factory Method | Parameters |
|-----------|---------------|------------|
| `JuxNativeException` | `of(code, nativeMsg)` | `int`, `String` |
| `JuxIpcException` | `forCommand(cmd, reason)` | `String`, `String` |
| `JuxAssetException` | `forPath(path, reason)` | `String`, `String` |
| `JuxLifecycleException` | `of(expected, actual)` | `String`, `String` |
| `JuxNetworkException` | `forRequest(uri, status, reason)` | `URI`, `int`, `String` |
| `JuxComponentException` | `forComponent(clazz, sel, reason)` | `String`, `String`, `String` |
| `JuxThreadException` | `wrongThread(expected, actual)` | `String`, `String` |
| `JuxStateException` | `forProperty(name, reason)` | `String`, `String` |
| `JuxHandleException` | `closed(type)` | `String` |
| `JuxDomException` | `forSelector(sel, reason)` | `String`, `String` |
| `JuxDomException` | `forScript(js, reason)` | `String`, `String` |
| `JuxScriptException` | `forScript(script, jsError)` | `String`, `String` |

### Factory Method Usage

```java
// Preferred -- use factory methods
throw JuxThreadException.wrongThread("JuxThread-1", "virtual-thread-42");
throw JuxStateException.forProperty("title", "Cannot set value while bound");
throw JuxHandleException.closed("Window");
throw JuxDomException.forSelector("#missing", "Element not found in DOM");
throw JuxScriptException.forScript("bad()", "SyntaxError: Unexpected token");
throw JuxAssetException.forPath("/web/missing.html", "File not found on classpath");
throw JuxLifecycleException.of("RUNNING", "STOPPED");
throw JuxIpcException.forCommand("greet", "Handler threw NullPointerException");
throw JuxNativeException.of(42, "Window creation failed");
throw JuxNetworkException.forRequest(
    URI.create("https://api.example.com/data"), 404, "Not Found"
);
throw JuxComponentException.forComponent(
    "com.app.Sidebar", "#sidebar", "Mount point not found"
);

// Also valid -- use constructors for full control
throw new JuxThreadException(
    "Custom message", "expectedThread", "actualThread", cause
);
```

---

## Checked vs Unchecked Guidance

### When to Catch Checked Exceptions

Checked exceptions (`JuxException` subtypes) represent conditions that your application can potentially recover from:

```java
// Asset loading -- fall back to a default
try {
    assetResolver.resolve("/templates/custom.html");
} catch (JuxAssetException e) {
    System.err.println("Asset not found: " + e.getAssetPath());
    assetResolver.resolve("/templates/default.html"); // fallback
}

// Lifecycle -- show a user-friendly message
try {
    app.start(window);
} catch (JuxLifecycleException e) {
    System.err.println("Expected: " + e.getExpectedState()
                     + ", Actual: " + e.getActualState());
    showErrorDialog("Application is in an invalid state. Please restart.");
}

// Native errors -- log and retry or report
try {
    nativeBridge.createWindow(config);
} catch (JuxNativeException e) {
    System.err.println("Native error code: " + e.getErrorCode());
    System.err.println("Native message: " + e.getNativeMessage());
    // Possibly retry or show error to user
}

// Network errors -- handle gracefully
try {
    interceptor.processRequest(request);
} catch (JuxNetworkException e) {
    System.err.println("Request to " + e.getRequestUri() + " failed");
    System.err.println("HTTP status: " + e.getStatusCode());
    // Show offline indicator or retry
}

// IPC errors -- respond with error to JS
try {
    dispatcher.dispatch(message);
} catch (JuxIpcException e) {
    System.err.println("IPC command failed: " + e.getCommand());
    return IpcResponse.error("Command failed: " + e.getMessage());
}
```

### When Unchecked Exceptions Indicate Bugs

Unchecked exceptions (`JuxRuntimeException` subtypes) indicate programming errors that should be fixed in the code:

```java
// JuxThreadException -- fix by using Platform.runLater()
// BAD: calling UI-only method from background thread
window.setTitle("Title");  // throws JuxThreadException

// GOOD: schedule on UI thread
Platform.runLater(() -> window.setTitle("Title"));

// JuxStateException -- fix by unbinding before setting
// BAD: setting value on a bound property
titleProperty.bind(otherProperty);
titleProperty.setValue("New");  // throws JuxStateException

// GOOD: unbind first
titleProperty.unbind();
titleProperty.setValue("New");

// JuxHandleException -- fix by checking lifecycle
// BAD: using a closed window
window.close();
window.setTitle("Title");  // throws JuxHandleException

// GOOD: check before using
if (window.isShowing()) {
    window.setTitle("Title");
}

// JuxDomException -- fix the selector or HTML
// BAD: querying a non-existent element
doc.getElementById("nonexistent").setInnerText("Hello");
// throws JuxDomException

// GOOD: check existence first
Element el = doc.getElementById("myElement");
if (el != null && el.exists()) {
    el.setInnerText("Hello");
}
```

---

## Complete Examples

### Comprehensive Error Handling

```java
import xss.it.jux.core.exception.*;
import xss.it.jux.ui.Application;
import xss.it.jux.ui.gui.Window;
import xss.it.jux.ui.ipc.IpcResponse;
import xss.it.jux.core.Platform;
import java.net.URI;

public class ErrorHandlingApp extends Application<Window> {

    @Override
    public void start(Window window) throws Exception {
        window.setTitle("Error Handling Demo");
        window.setSize(800, 600);

        // IPC command with comprehensive error handling
        window.command("loadUserData", msg -> {
            try {
                String userId = msg.get("userId", String.class);
                String data = loadFromDatabase(userId);
                return IpcResponse.ok(data);

            } catch (JuxIpcException e) {
                // IPC-level failure -- command dispatch problem
                System.err.println("IPC command: " + e.getCommand());
                System.err.println("Payload: " + e.getPayload());
                return IpcResponse.error("Internal IPC error");

            } catch (JuxNativeException e) {
                // Native layer failure
                System.err.println("Native error " + e.getErrorCode()
                                 + ": " + e.getNativeMessage());
                return IpcResponse.error("Native operation failed");

            } catch (Exception e) {
                // Catch-all for unexpected errors
                return IpcResponse.error("Unexpected error: " + e.getMessage());
            }
        });

        // Safely update the window from a background task
        window.command("updateTitle", msg -> {
            String newTitle = msg.get("title", String.class);

            // Schedule on UI thread since IPC handlers run on virtual threads
            Platform.runLater(() -> {
                try {
                    window.setTitle(newTitle);
                } catch (JuxHandleException e) {
                    System.err.println("Window already closed: " + e.getHandleType());
                }
            });

            return IpcResponse.ok("Title update scheduled");
        });

        window.show();
    }

    public static void main(String[] args) {
        launch(ErrorHandlingApp.class, args);
    }
}
```

### Catch-All with Base Types

```java
import xss.it.jux.core.exception.JuxException;
import xss.it.jux.core.exception.JuxRuntimeException;

// Catch any recoverable Jux error
try {
    performComplexOperation();
} catch (JuxException e) {
    // Handles JuxNativeException, JuxIpcException, JuxAssetException,
    // JuxLifecycleException, JuxNetworkException, JuxComponentException
    System.err.println("Recoverable error: " + e.getMessage());
    showErrorDialog(e.getMessage());
}

// Catch any Jux programming error (usually indicates a bug)
try {
    performUnsafeOperation();
} catch (JuxRuntimeException e) {
    // Handles JuxThreadException, JuxStateException, JuxHandleException,
    // JuxDomException, JuxScriptException
    System.err.println("Programming error (fix the code): " + e.getMessage());
    // Log the full stack trace for debugging
    e.printStackTrace();
}
```

### Inspecting Contextual Fields

```java
import xss.it.jux.core.exception.*;

// Each exception type provides specific getters for programmatic handling
try {
    processNetworkRequest();
} catch (JuxNetworkException e) {
    URI failedUri = e.getRequestUri();
    int status = e.getStatusCode();

    if (status == 401) {
        // Token expired -- refresh and retry
        refreshAuthToken();
        retryRequest(failedUri);
    } else if (status == 429) {
        // Rate limited -- back off
        scheduleRetry(failedUri, calculateBackoff());
    } else if (status == -1) {
        // No response received -- network is down
        showOfflineIndicator();
    } else {
        // Other HTTP error
        logError("HTTP " + status + " for " + failedUri);
    }
}

try {
    mountComponent();
} catch (JuxComponentException e) {
    String clazz = e.getComponentClass();
    String selector = e.getSelector();
    System.err.println("Failed to mount " + clazz + " at " + selector);
    // Fall back to a simpler component
    mountFallbackComponent(selector);
}
```
