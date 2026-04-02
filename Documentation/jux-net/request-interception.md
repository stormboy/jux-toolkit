# Request Interception

[< Back to jux-net](README.md) | [Documentation Index](../README.md)

---

## Overview

Request interception lets you inspect and control every outgoing HTTP request before it leaves the webview. You can modify headers, change the URL, block the request entirely, redirect it, or return a mock response without hitting the network.

The interception pipeline is powered by Tauri's `wry` crate, which hooks into the native webview's request lifecycle on each platform (WebView2 on Windows, WKWebView on macOS, WebKitGTK on Linux).

---

## RequestInterceptor

A `@FunctionalInterface` that receives an `InterceptedRequest` and returns a `RequestDecision`.

```java
@FunctionalInterface
public interface RequestInterceptor {

    // The core method -- inspect the request and decide what to do
    RequestDecision intercept(InterceptedRequest request);

    // Default filter methods -- narrow when this interceptor fires
    default RequestInterceptor forUrl(String urlPattern);
    default RequestInterceptor forMethod(String method);
    default RequestInterceptor forResourceTypes(String... types);
}
```

**Evaluation order:** Interceptors are called in registration order. The first interceptor that returns something other than `RequestDecision.Proceed` wins -- subsequent interceptors are skipped.

### Default Filter Methods

These methods return a new `RequestInterceptor` that only fires when the condition matches. Non-matching requests pass through with `RequestDecision.proceed(request)`.

| Method | Filter condition | Example |
|---|---|---|
| `forUrl(String urlPattern)` | URL matches a glob pattern (`*` = any sequence, `?` = one char) | `interceptor.forUrl("*/api/*")` |
| `forMethod(String method)` | HTTP method matches (case-insensitive) | `interceptor.forMethod("POST")` |
| `forResourceTypes(String... types)` | Resource type matches one of the given types | `interceptor.forResourceTypes("xhr", "fetch")` |

```java
// Only intercept POST requests to the API
RequestInterceptor filtered = ((RequestInterceptor) request -> {
    request.setHeader("X-Custom", "value");
    return RequestDecision.proceed(request);
}).forMethod("POST").forUrl("https://api.example.com/*");

chain.addRequestInterceptor(filtered);
```

---

## InterceptedRequest

A mutable wrapper around an outgoing HTTP request. All setter methods return `this` for fluent chaining.

### Identity and URL

| Method | Returns | Description |
|---|---|---|
| `getUri()` | `URI` | The request URI |
| `setUri(URI uri)` | `InterceptedRequest` | Changes the request URI |
| `getMethod()` | `String` | The HTTP method (`GET`, `POST`, `PUT`, `DELETE`, etc.) |
| `setMethod(String method)` | `InterceptedRequest` | Changes the HTTP method |

### Headers

| Method | Returns | Description |
|---|---|---|
| `getHeaders()` | `Map<String, String>` | Unmodifiable view of all request headers |
| `getHeader(String name)` | `String` | Value of a specific header, or `null` if absent |
| `hasHeader(String name)` | `boolean` | Whether a header exists |
| `setHeader(String name, String value)` | `InterceptedRequest` | Sets or overwrites a header |
| `removeHeader(String name)` | `InterceptedRequest` | Removes a header |

### Body

| Method | Returns | Description |
|---|---|---|
| `getBody()` | `Optional<byte[]>` | Raw request body bytes, or empty for bodyless requests (GET) |
| `setBody(byte[] body)` | `InterceptedRequest` | Replaces the body with raw bytes |
| `getBodyAsString()` | `Optional<String>` | Body as UTF-8 string, or empty |
| `setBodyAsString(String body)` | `InterceptedRequest` | Replaces the body with a UTF-8 string |
| `getContentType()` | `String` | The `Content-Type` header value, or `null` |

### Request Metadata

| Method | Returns | Description |
|---|---|---|
| `isNavigationRequest()` | `boolean` | `true` for page loads, `false` for XHR/fetch |
| `isMainFrame()` | `boolean` | `true` for main frame, `false` for iframes/subresources |
| `getResourceType()` | `String` | Resource type: `"document"`, `"script"`, `"stylesheet"`, `"image"`, `"font"`, `"xhr"`, etc. |

---

## RequestDecision

A sealed interface with four possible outcomes. Use the static factory methods to create decisions.

### Proceed

Continue with the (possibly modified) request. The request proceeds to the network.

```java
// Modify and proceed
return RequestDecision.proceed(request);
```

### Block

Block the request entirely. The webview receives an empty error response.

```java
// Block with a reason string
return RequestDecision.block("Request blocked by policy");
```

### Redirect

Redirect the request to a different URI transparently.

```java
// Redirect to a new URL
return RequestDecision.redirect(URI.create("https://new-api.example.com/v2/data"));
```

### MockResponse

Return a custom response without making any network call. Useful for testing, offline support, and API stubbing.

```java
// Mock with raw bytes
return RequestDecision.mock(200, "application/json", "{\"status\":\"ok\"}".getBytes());

// Mock with a string body (UTF-8 encoded)
return RequestDecision.mock(200, "text/plain", "Hello, world!");

// Mock JSON specifically
return RequestDecision.mockJson(200, "{\"users\": []}");

// Mock HTML specifically
return RequestDecision.mockHtml(200, "<h1>Maintenance</h1><p>Back soon.</p>");

// Mock with custom headers
return new RequestDecision.MockResponse(
    200, "application/json",
    "{\"data\": []}".getBytes(),
    Map.of("X-Source", "mock", "Cache-Control", "no-store")
);
```

---

## NetworkInterceptorChain -- Request Side

The chain is obtained from a `Window` via `window.getNetworkInterceptorChain()`.

### Registration

```java
NetworkInterceptorChain chain = window.getNetworkInterceptorChain();

// Anonymous interceptor
chain.addRequestInterceptor(request -> {
    request.setHeader("X-App-Version", "1.0.0");
    return RequestDecision.proceed(request);
});

// Named interceptor (can be removed by name later)
chain.addRequestInterceptor("auth", request -> {
    request.setHeader("Authorization", "Bearer " + getToken());
    return RequestDecision.proceed(request);
});
```

### Removal

```java
// Remove by name
chain.removeRequestInterceptor("auth");

// Remove by reference
RequestInterceptor myInterceptor = request -> { ... };
chain.addRequestInterceptor(myInterceptor);
chain.removeRequestInterceptor(myInterceptor);

// Remove all request interceptors
chain.clearRequestInterceptors();

// Remove everything (request + response interceptors)
chain.clearAll();
```

### Management

```java
// Check how many interceptors are registered
int count = chain.requestInterceptorCount();

// Temporarily disable all interception
chain.setEnabled(false);

// Re-enable
chain.setEnabled(true);

// Check state
boolean active = chain.isEnabled();

// Enable built-in request logging
chain.setLoggingEnabled(true);
```

---

## Complete Examples

### Basic Request Logging

```java
// Log every outgoing request to the console
chain.addRequestInterceptor("logger", request -> {
    System.out.printf("[%s] %s %s%n",
        request.getResourceType(),
        request.getMethod(),
        request.getUri()
    );
    return RequestDecision.proceed(request);
});
```

### Ad Blocking -- Block Requests to Certain Domains

```java
// Block all requests to known ad/tracking domains
chain.addRequestInterceptor("ad-blocker", request -> {
    String host = request.getUri().getHost();
    if (host != null && (host.contains("ads.") || host.contains("tracker."))) {
        return RequestDecision.block("Blocked by ad filter: " + host);
    }
    return RequestDecision.proceed(request);
});
```

### API Proxy -- Redirect Requests to a Local Server

```java
// Redirect all API calls from production to a local dev server
chain.addRequestInterceptor("api-proxy", request -> {
    URI uri = request.getUri();
    if ("api.production.com".equals(uri.getHost())) {
        URI local = URI.create("http://localhost:8080" + uri.getPath());
        return RequestDecision.redirect(local);
    }
    return RequestDecision.proceed(request);
});
```

### Adding Authentication Headers

```java
// Add an auth token to every request going to api.example.com
chain.addRequestInterceptor("auth", request -> {
    if ("api.example.com".equals(request.getUri().getHost())) {
        request.setHeader("Authorization", "Bearer " + tokenStore.getAccessToken());
        request.setHeader("X-Request-ID", java.util.UUID.randomUUID().toString());
    }
    return RequestDecision.proceed(request);
});
```

### Filtering by Resource Type

```java
// Block all image requests (useful for bandwidth-constrained environments)
chain.addRequestInterceptor("no-images", request -> {
    if ("image".equals(request.getResourceType())) {
        return RequestDecision.block("Images disabled");
    }
    return RequestDecision.proceed(request);
});
```

### Conditional Interception with Default Methods

```java
// Define the interceptor logic once, apply filters with defaults
RequestInterceptor addCsrf = request -> {
    request.setHeader("X-CSRF-Token", csrfTokenStore.get());
    return RequestDecision.proceed(request);
};

// Only apply CSRF token to POST requests matching the API URL pattern
chain.addRequestInterceptor("csrf",
    addCsrf.forMethod("POST").forUrl("https://api.example.com/*")
);
```

### Mocking API Responses for Testing

```java
// Return mock data for a specific endpoint without hitting the network
chain.addRequestInterceptor("mock-users", request -> {
    if (request.getUri().getPath().equals("/api/users")) {
        return RequestDecision.mockJson(200, """
            {
                "users": [
                    {"id": 1, "name": "Alice"},
                    {"id": 2, "name": "Bob"}
                ]
            }
            """);
    }
    return RequestDecision.proceed(request);
});
```

### Pattern Matching with switch

Because `RequestDecision` is a sealed interface, you can use pattern matching in your monitoring code:

```java
chain.addNetworkEventListener(event -> {
    switch (event) {
        case NetworkEvent.RequestBlocked blocked ->
            System.err.println("BLOCKED: " + blocked.reason());
        case NetworkEvent.RequestRedirected redirected ->
            System.out.println("REDIRECT: " + redirected.original().getUri()
                + " -> " + redirected.newUri());
        case NetworkEvent.ResponseMocked mocked ->
            System.out.println("MOCKED: " + mocked.statusCode()
                + " for " + mocked.request().getUri());
        default -> { }
    }
});
```

---

[< Back to jux-net](README.md) | [Response Interception -->](response-interception.md)
