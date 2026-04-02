# Response Interception

[< Back to jux-net](README.md) | [Documentation Index](../README.md)

---

## Overview

Response interception lets you inspect and modify HTTP responses after they arrive from the network but before the webview processes them. You can change status codes, inject or remove headers, rewrite the response body, and filter content by MIME type.

Unlike request interceptors (which short-circuit on the first non-`Proceed` decision), response interceptors are chained sequentially. Each interceptor receives the response as modified by the previous one, and the final result is delivered to the webview.

---

## ResponseInterceptor

A `@FunctionalInterface` that receives an `InterceptedResponse` and returns the (possibly modified) response.

```java
@FunctionalInterface
public interface ResponseInterceptor {

    // The core method -- inspect and optionally modify the response
    InterceptedResponse intercept(InterceptedResponse response);

    // Default filter methods -- narrow when this interceptor fires
    default ResponseInterceptor forStatus(int... statusCodes);
    default ResponseInterceptor forMimeType(String mimePattern);
}
```

**Evaluation order:** All response interceptors fire in registration order. Each receives the output of the previous interceptor. There is no short-circuiting.

### Default Filter Methods

| Method | Filter condition | Example |
|---|---|---|
| `forStatus(int... statusCodes)` | Response status code matches one of the given codes | `interceptor.forStatus(404, 500)` |
| `forMimeType(String mimePattern)` | Response MIME type contains the pattern string | `interceptor.forMimeType("json")` |

```java
// Only modify 404 responses
ResponseInterceptor custom404 = ((ResponseInterceptor) response -> {
    response.setBodyAsString("<h1>Page Not Found</h1><p>Try the homepage.</p>");
    response.setMimeType("text/html");
    return response;
}).forStatus(404);

chain.addResponseInterceptor(custom404);
```

The `forMimeType` method uses substring matching, so `"json"` matches both `"application/json"` and `"application/vnd.api+json"`:

```java
// Transform all JSON responses
ResponseInterceptor jsonTransformer = ((ResponseInterceptor) response -> {
    String body = response.getBodyAsString();
    response.setBodyAsString(wrapInEnvelope(body));
    return response;
}).forMimeType("json");

chain.addResponseInterceptor(jsonTransformer);
```

---

## InterceptedResponse

A mutable wrapper around an incoming HTTP response. All setter methods return `this` for fluent chaining.

### Status

| Method | Returns | Description |
|---|---|---|
| `getStatusCode()` | `int` | The HTTP status code (200, 404, 500, etc.) |
| `setStatusCode(int code)` | `InterceptedResponse` | Changes the status code |

### Headers

| Method | Returns | Description |
|---|---|---|
| `getHeaders()` | `Map<String, String>` | Unmodifiable view of all response headers |
| `setHeader(String name, String value)` | `InterceptedResponse` | Sets or overwrites a header |
| `removeHeader(String name)` | `InterceptedResponse` | Removes a header |

### Body

| Method | Returns | Description |
|---|---|---|
| `getBody()` | `byte[]` | Raw response body bytes |
| `setBody(byte[] body)` | `InterceptedResponse` | Replaces the body with raw bytes |
| `getBodyAsString()` | `String` | Body decoded as UTF-8 |
| `setBodyAsString(String body)` | `InterceptedResponse` | Replaces the body with a UTF-8 string |

### MIME Type

| Method | Returns | Description |
|---|---|---|
| `getMimeType()` | `String` | MIME type derived from `Content-Type`, or `null` |
| `setMimeType(String mimeType)` | `InterceptedResponse` | Updates the MIME type (writes the `Content-Type` header) |

### Metadata

| Method | Returns | Description |
|---|---|---|
| `getRequest()` | `InterceptedRequest` | The original request that produced this response |
| `isFromCache()` | `boolean` | Whether the response was served from cache |
| `getResponseTimeMs()` | `long` | Total time from request to response, in milliseconds |

---

## NetworkInterceptorChain -- Response Side

### Registration

```java
NetworkInterceptorChain chain = window.getNetworkInterceptorChain();

// Anonymous interceptor
chain.addResponseInterceptor(response -> {
    response.setHeader("X-Processed-By", "jux-net");
    return response;
});

// Named interceptor (removable by name)
chain.addResponseInterceptor("cors", response -> {
    response.setHeader("Access-Control-Allow-Origin", "*");
    return response;
});
```

### Removal

```java
// Remove by name
chain.removeResponseInterceptor("cors");

// Remove by reference
chain.removeResponseInterceptor(myInterceptor);

// Remove all response interceptors
chain.clearResponseInterceptors();

// Remove everything (request + response)
chain.clearAll();
```

### Management

```java
// Count registered response interceptors
int count = chain.responseInterceptorCount();

// Disable/enable all interception (affects both request and response)
chain.setEnabled(false);
chain.setEnabled(true);
```

---

## Complete Examples

### Response Logging

```java
// Log every response with timing information
chain.addResponseInterceptor("logger", response -> {
    System.out.printf("[%d] %s %s (%dms, cached=%b)%n",
        response.getStatusCode(),
        response.getRequest().getMethod(),
        response.getRequest().getUri(),
        response.getResponseTimeMs(),
        response.isFromCache()
    );
    return response;
});
```

### Injecting CORS Headers

```java
// Add permissive CORS headers to every response
chain.addResponseInterceptor("cors", response -> {
    response.setHeader("Access-Control-Allow-Origin", "*")
            .setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS")
            .setHeader("Access-Control-Allow-Headers", "Authorization, Content-Type")
            .setHeader("Access-Control-Max-Age", "3600");
    return response;
});
```

For a cleaner approach, use the `CorsPolicy` builder (documented in [Utilities](utilities.md)):

```java
chain.addResponseInterceptor("cors",
    CorsPolicy.builder()
        .allowOrigin("https://myapp.example.com")
        .allowMethods("GET", "POST")
        .allowHeaders("Authorization", "Content-Type")
        .allowCredentials(true)
        .maxAge(3600)
        .build()
);
```

### Modifying Response Content -- HTML Injection

```java
// Inject a debug toolbar into every HTML page
chain.addResponseInterceptor("debug-toolbar", response -> {
    String mime = response.getMimeType();
    if (mime != null && mime.contains("html")) {
        String html = response.getBodyAsString();
        // Insert a script tag before </body>
        String debugScript = """
            <script>
                console.log('[debug] Page loaded at', new Date().toISOString());
                // Add your debug overlay here
            </script>
            """;
        html = html.replace("</body>", debugScript + "</body>");
        response.setBodyAsString(html);
    }
    return response;
});
```

### Custom Error Pages

```java
// Replace 404 and 500 error responses with custom pages
chain.addResponseInterceptor("custom-errors", response -> {
    if (response.getStatusCode() == 404) {
        response.setBodyAsString("""
            <html>
            <body style="font-family: sans-serif; text-align: center; padding: 50px;">
                <h1>404 - Not Found</h1>
                <p>The page you requested does not exist.</p>
                <a href="/">Go Home</a>
            </body>
            </html>
            """);
        response.setMimeType("text/html");
    } else if (response.getStatusCode() >= 500) {
        response.setBodyAsString("""
            <html>
            <body style="font-family: sans-serif; text-align: center; padding: 50px;">
                <h1>Server Error</h1>
                <p>Something went wrong. Please try again later.</p>
            </body>
            </html>
            """);
        response.setMimeType("text/html");
    }
    return response;
});
```

### Content-Type Filtering with forMimeType

```java
// Strip inline scripts from JSON API responses for security
ResponseInterceptor sanitizeJson = ((ResponseInterceptor) response -> {
    String body = response.getBodyAsString();
    // Remove any embedded <script> tags in JSON string values
    body = body.replaceAll("<script[^>]*>.*?</script>", "");
    response.setBodyAsString(body);
    return response;
}).forMimeType("json");

chain.addResponseInterceptor("sanitize-json", sanitizeJson);
```

### Slow Response Detection

```java
// Log a warning for any response that takes longer than 2 seconds
chain.addResponseInterceptor("slow-detector", response -> {
    if (response.getResponseTimeMs() > 2000) {
        System.err.printf("SLOW RESPONSE: %s took %dms%n",
            response.getRequest().getUri(),
            response.getResponseTimeMs()
        );
    }
    return response;
});
```

### Chaining Multiple Response Interceptors

Response interceptors execute in order, each receiving the previous interceptor's output:

```java
// First: add security headers
chain.addResponseInterceptor("security-headers", response -> {
    response.setHeader("X-Content-Type-Options", "nosniff")
            .setHeader("X-Frame-Options", "DENY")
            .setHeader("X-XSS-Protection", "1; mode=block");
    return response;
});

// Second: add cache control (runs after security headers are set)
chain.addResponseInterceptor("cache-control", response -> {
    if (response.getMimeType() != null && response.getMimeType().contains("html")) {
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
    }
    return response;
});

// Third: log the final state of every response (sees all previous modifications)
chain.addResponseInterceptor("final-log", response -> {
    System.out.printf("Final: %d %s [headers=%d]%n",
        response.getStatusCode(),
        response.getRequest().getUri(),
        response.getHeaders().size()
    );
    return response;
});
```

---

## Accessing the Original Request

Every `InterceptedResponse` carries a reference to the `InterceptedRequest` that produced it. This is useful for correlating responses with their requests:

```java
chain.addResponseInterceptor("correlate", response -> {
    InterceptedRequest req = response.getRequest();
    System.out.printf("%s %s -> %d (%s)%n",
        req.getMethod(),
        req.getUri(),
        response.getStatusCode(),
        response.getMimeType()
    );
    return response;
});
```

---

[< Request Interception](request-interception.md) | [Utilities -->](utilities.md)
