# Network Utilities

[< Back to jux-net](README.md) | [Documentation Index](../README.md)

---

## Overview

The `jux-net` module includes a set of builder classes and utility types that produce ready-to-use interceptors for common network tasks. Each builder follows the same pattern: configure via fluent methods, then call `build()` to get a `RequestInterceptor` or `ResponseInterceptor`.

---

## CorsPolicy

Builds a `ResponseInterceptor` that injects CORS (Cross-Origin Resource Sharing) headers. Essential when your webview loads from a local file or custom protocol and needs to call external APIs.

### Builder Methods

| Method | Description |
|---|---|
| `CorsPolicy.builder()` | Creates an empty CORS policy builder |
| `CorsPolicy.allowAll()` | Creates a builder preconfigured to allow all origins, methods, and headers |
| `allowOrigin(String origin)` | Sets `Access-Control-Allow-Origin` (`"*"` for all, or a specific origin) |
| `allowMethods(String... methods)` | Adds to `Access-Control-Allow-Methods` (e.g., `"GET"`, `"POST"`) |
| `allowHeaders(String... headers)` | Adds to `Access-Control-Allow-Headers` (e.g., `"Authorization"`, `"Content-Type"`) |
| `exposeHeaders(String... headers)` | Sets `Access-Control-Expose-Headers` (response headers visible to JS) |
| `allowCredentials(boolean allow)` | Sets `Access-Control-Allow-Credentials` |
| `maxAge(long seconds)` | Sets `Access-Control-Max-Age` (preflight cache duration in seconds) |
| `build()` | Returns a `ResponseInterceptor` that applies the CORS policy |

### Examples

```java
// Permissive -- allow everything (good for development)
chain.addResponseInterceptor("cors-dev",
    CorsPolicy.allowAll().build()
);

// Restrictive -- production-grade policy
chain.addResponseInterceptor("cors-prod",
    CorsPolicy.builder()
        .allowOrigin("https://app.example.com")
        .allowMethods("GET", "POST", "PUT", "DELETE")
        .allowHeaders("Authorization", "Content-Type", "X-Request-ID")
        .exposeHeaders("X-Total-Count", "X-Page-Count")
        .allowCredentials(true)
        .maxAge(3600)
        .build()
);

// Read-only API -- only allow GET
chain.addResponseInterceptor("cors-readonly",
    CorsPolicy.builder()
        .allowOrigin("*")
        .allowMethods("GET", "HEAD", "OPTIONS")
        .build()
);
```

---

## HeaderInjector

Builds a `RequestInterceptor` that adds or removes HTTP headers on matching requests. The resulting interceptor always proceeds (it never blocks or redirects).

### Builder Methods

| Method | Description |
|---|---|
| `HeaderInjector.builder()` | Creates a new builder |
| `add(String name, String value)` | Adds a header to inject (overwrites if present) |
| `remove(String name)` | Marks a header for removal from matching requests |
| `forDomains(String... domains)` | Restricts to requests for these domains (subdomains included) |
| `forUrlPattern(String pattern)` | Restricts to requests matching a glob URL pattern |
| `build()` | Returns a `RequestInterceptor` |

### Examples

```java
// Add auth header to all API requests
chain.addRequestInterceptor("auth",
    HeaderInjector.builder()
        .add("Authorization", "Bearer " + token)
        .add("X-Client-Version", "2.1.0")
        .forDomains("api.example.com")
        .build()
);

// Strip tracking headers from all outgoing requests
chain.addRequestInterceptor("strip-tracking",
    HeaderInjector.builder()
        .remove("X-Tracking-ID")
        .remove("X-Analytics-Tag")
        .remove("X-Fingerprint")
        .build()
);

// Add CSRF token to POST requests matching a specific URL pattern
chain.addRequestInterceptor("csrf",
    HeaderInjector.builder()
        .add("X-CSRF-Token", csrfToken)
        .forUrlPattern("https://api.example.com/*/submit")
        .build()
);

// Combine add and remove in one injector
chain.addRequestInterceptor("header-cleanup",
    HeaderInjector.builder()
        .add("Accept", "application/json")
        .add("Accept-Language", "en-US")
        .remove("Cookie")
        .forDomains("api.external.com")
        .build()
);
```

---

## UrlRewriter

Builds a `RequestInterceptor` that rewrites request URLs based on glob pattern rules. The URL is modified transparently on the request object (no HTTP redirect is issued). Rules are evaluated in order; the first match wins.

### Template Placeholders

Templates support these placeholders, replaced with values from the original request URI:

| Placeholder | Replaced with |
|---|---|
| `{host}` | The original hostname |
| `{path}` | The original path (without leading `/`) |
| `{query}` | The original query string |

### Builder Methods

| Method | Description |
|---|---|
| `UrlRewriter.builder()` | Creates a new builder |
| `rewrite(String fromPattern, String toTemplate)` | Adds a rewrite rule (glob pattern to template) |
| `build()` | Returns a `RequestInterceptor` |

### Safety

The rewriter validates the scheme of every rewritten URL. Only `http` and `https` schemes are allowed. Rules that produce `javascript:`, `file:`, or other dangerous schemes are silently skipped, preventing SSRF attacks.

### Examples

```java
// Proxy API calls from old domain to new domain
chain.addRequestInterceptor("api-migration",
    UrlRewriter.builder()
        .rewrite("https://api.old.com/*", "https://api.new.com/{path}")
        .rewrite("https://cdn.old.com/*", "https://cdn.new.com/{path}")
        .build()
);

// Route all API traffic through a local proxy during development
chain.addRequestInterceptor("dev-proxy",
    UrlRewriter.builder()
        .rewrite("https://api.production.com/*", "http://localhost:8080/{path}")
        .build()
);

// Preserve the query string when rewriting
chain.addRequestInterceptor("query-rewrite",
    UrlRewriter.builder()
        .rewrite("https://search.old.com/*", "https://search.new.com/{path}?{query}")
        .build()
);

// Multiple rules -- first match wins
chain.addRequestInterceptor("multi-rewrite",
    UrlRewriter.builder()
        .rewrite("https://api.example.com/v1/*", "https://api.example.com/v2/{path}")
        .rewrite("https://api.example.com/legacy/*", "https://api.example.com/v2/{path}")
        .rewrite("https://static.old.com/*", "https://cdn.new.com/{path}")
        .build()
);
```

---

## DomainFilter

Builds a `RequestInterceptor` that whitelists or blacklists requests by hostname. Subdomain matching is enabled by default (a filter for `"example.com"` also matches `"sub.example.com"`).

### Factory Methods

| Method | Description |
|---|---|
| `DomainFilter.whitelist(String... domains)` | Only allow requests to listed domains; block everything else |
| `DomainFilter.blacklist(String... domains)` | Block requests to listed domains; allow everything else |

### Builder Methods

| Method | Description |
|---|---|
| `includeSubdomains(boolean include)` | Whether subdomains match (default: `true`) |
| `reason(String reason)` | Custom block reason (default: `"Domain blocked by filter"`) |
| `build()` | Returns a `RequestInterceptor` |

### Examples

```java
// Whitelist -- only allow requests to known-good domains
chain.addRequestInterceptor("whitelist",
    DomainFilter.whitelist("example.com", "api.example.com", "cdn.example.com")
        .reason("Domain not in whitelist")
        .build()
);

// Blacklist -- block ad and tracking domains
chain.addRequestInterceptor("ad-blocker",
    DomainFilter.blacklist(
        "ads.doubleclick.net",
        "analytics.google.com",
        "tracker.example.com"
    )
    .reason("Blocked by ad filter")
    .build()
);

// Exact domain matching only (no subdomains)
chain.addRequestInterceptor("exact-block",
    DomainFilter.blacklist("malware.example.com")
        .includeSubdomains(false)
        .reason("Exact domain blocked")
        .build()
);
```

Requests with no host (e.g., custom protocols, local file URIs) always pass through regardless of mode.

---

## ContentFilter

Builds a `ResponseInterceptor` that filters responses based on their MIME type. Supports wildcard patterns using the `type/*` syntax. Blocked responses are replaced with an empty body and a 204 status code.

### Factory Methods

| Method | Description |
|---|---|
| `ContentFilter.blockMimeTypes(String... mimeTypes)` | Block responses with matching MIME types |
| `ContentFilter.allowOnlyMimeTypes(String... mimeTypes)` | Allow only responses with matching MIME types; block everything else |

### Wildcard Support

MIME type patterns ending in `/*` match any subtype. For example, `"image/*"` matches `"image/png"`, `"image/jpeg"`, `"image/gif"`, etc.

### Examples

```java
// Block all JavaScript execution
chain.addResponseInterceptor("no-scripts",
    ContentFilter.blockMimeTypes(
        "application/javascript",
        "text/javascript"
    ).build()
);

// Allow only HTML and images (block everything else)
chain.addResponseInterceptor("content-gate",
    ContentFilter.allowOnlyMimeTypes(
        "text/html",
        "text/css",
        "image/*"
    ).build()
);

// Block all media content (video and audio)
chain.addResponseInterceptor("no-media",
    ContentFilter.blockMimeTypes(
        "video/*",
        "audio/*"
    ).build()
);
```

---

## CacheControl

Builds a `ResponseInterceptor` that sets HTTP cache control headers on every response. Provides convenience factory methods for common caching strategies.

### Factory Methods

| Method | Description |
|---|---|
| `CacheControl.builder()` | Creates an empty builder |
| `CacheControl.noCache()` | Preconfigured: `no-cache, no-store, must-revalidate` plus `Pragma: no-cache` and `Expires: 0` |
| `CacheControl.maxAge(Duration duration)` | Preconfigured with a max-age value |

### Builder Methods

| Method | Description |
|---|---|
| `maxAge(long seconds)` | Sets the `max-age` directive |
| `noStore(boolean noStore)` | Adds the `no-store` directive |
| `mustRevalidate(boolean mustRevalidate)` | Adds the `must-revalidate` directive |
| `isPublic(boolean isPublic)` | Adds the `public` directive (cacheable by shared caches) |
| `isPrivate(boolean isPrivate)` | Adds the `private` directive (single-user cache only) |
| `build()` | Returns a `ResponseInterceptor` |

### Examples

```java
// Disable all caching (development mode)
chain.addResponseInterceptor("no-cache",
    CacheControl.noCache().build()
);

// Cache for one hour
chain.addResponseInterceptor("cache-1h",
    CacheControl.maxAge(Duration.ofHours(1)).build()
);

// Custom cache policy -- 30 minutes, public, must revalidate
chain.addResponseInterceptor("cache-policy",
    CacheControl.builder()
        .maxAge(1800)
        .isPublic(true)
        .mustRevalidate(true)
        .build()
);

// Private cache -- 5 minutes, user-specific content
chain.addResponseInterceptor("private-cache",
    CacheControl.builder()
        .maxAge(300)
        .isPrivate(true)
        .build()
);
```

When `noCache()` is used, the builder also sets `Pragma: no-cache` and `Expires: 0` for HTTP/1.0 backward compatibility.

---

## NetworkLogger

A factory class that creates `Consumer<NetworkEvent>` instances for structured logging. These plug directly into `NetworkInterceptorChain.addNetworkEventListener()`.

### Factory Methods

| Method | Returns | Description |
|---|---|---|
| `NetworkLogger.toConsole()` | `Consumer<NetworkEvent>` | Logs formatted lines to `System.out` |
| `NetworkLogger.toLogger(Logger logger)` | `Consumer<NetworkEvent>` | Logs to a `java.util.logging.Logger` at `INFO` level |
| `NetworkLogger.to(Consumer<String> output)` | `Consumer<NetworkEvent>` | Sends formatted lines to any custom consumer |

### Log Format

Each event is formatted with a timestamp and event-specific details:

```
[14:32:05.123] -> GET https://api.example.com/users          (RequestStarted)
[14:32:05.456] <- 200 https://api.example.com/users (333ms)  (ResponseReceived)
[14:32:05.789] x BLOCKED https://ads.example.com -- Ad blocked  (RequestBlocked)
[14:32:06.001] -> REDIRECT https://old.com -> https://new.com   (RequestRedirected)
[14:32:06.100] MOCK 200 https://api.example.com/mock            (ResponseMocked)
[14:32:06.200] x FAILED https://down.com -- Connection refused   (RequestFailed)
```

### Examples

```java
// Log to console (simplest approach)
chain.addNetworkEventListener(NetworkLogger.toConsole());

// Log to java.util.logging
Logger logger = Logger.getLogger("network");
chain.addNetworkEventListener(NetworkLogger.toLogger(logger));

// Log to a list (useful for testing or in-app network inspector)
List<String> logBuffer = Collections.synchronizedList(new ArrayList<>());
chain.addNetworkEventListener(NetworkLogger.to(logBuffer::add));

// Log to a file via a custom consumer
chain.addNetworkEventListener(NetworkLogger.to(line -> {
    try {
        Files.writeString(
            Path.of("network.log"),
            line + System.lineSeparator(),
            StandardOpenOption.CREATE, StandardOpenOption.APPEND
        );
    } catch (IOException e) {
        System.err.println("Failed to write network log: " + e.getMessage());
    }
}));
```

---

## NetworkEvent

A sealed interface with six event types, emitted by the network layer for monitoring and debugging. Observe events via `NetworkInterceptorChain.addNetworkEventListener()`.

| Event Record | Fields | When it fires |
|---|---|---|
| `RequestStarted` | `request`, `timestampMs` | A request is about to be sent |
| `ResponseReceived` | `response`, `timestampMs` | A response has been received |
| `RequestBlocked` | `request`, `reason`, `timestampMs` | An interceptor blocked the request |
| `RequestRedirected` | `original`, `newUri`, `timestampMs` | An interceptor redirected the request |
| `ResponseMocked` | `request`, `statusCode`, `timestampMs` | A mock response was served (no network call) |
| `RequestFailed` | `request`, `error`, `timestampMs` | A request failed due to a network error |

### Pattern Matching Example

Because `NetworkEvent` is sealed, exhaustive `switch` is supported:

```java
chain.addNetworkEventListener(event -> {
    switch (event) {
        case NetworkEvent.RequestStarted started ->
            System.out.println("Requesting: " + started.request().getUri());

        case NetworkEvent.ResponseReceived received ->
            System.out.printf("Response: %d in %dms%n",
                received.response().getStatusCode(),
                received.response().getResponseTimeMs());

        case NetworkEvent.RequestBlocked blocked ->
            System.err.println("Blocked: " + blocked.reason());

        case NetworkEvent.RequestRedirected redirected ->
            System.out.printf("Redirected: %s -> %s%n",
                redirected.original().getUri(), redirected.newUri());

        case NetworkEvent.ResponseMocked mocked ->
            System.out.printf("Mocked: %d for %s%n",
                mocked.statusCode(), mocked.request().getUri());

        case NetworkEvent.RequestFailed failed ->
            System.err.printf("Failed: %s -- %s%n",
                failed.request().getUri(), failed.error());
    }
});
```

---

## GlobMatcher

A utility class for safe glob-to-regex pattern matching. Used internally by `RequestInterceptor.forUrl()`, `HeaderInjector`, and `UrlRewriter`. Also available for direct use.

### Supported Wildcards

| Character | Matches |
|---|---|
| `*` | Any sequence of zero or more characters |
| `?` | Exactly one character |

All other characters are treated as literals. Regex metacharacters (`.`, `+`, `(`, `)`, `[`, `]`, `{`, `}`, `^`, `$`, `\`, `|`) are properly escaped via `Pattern.quote()`, preventing ReDoS attacks.

### API

```java
// Returns true if text matches the glob pattern
boolean result = GlobMatcher.matches(text, pattern);
```

### Examples

```java
// Exact match
GlobMatcher.matches("hello", "hello");           // true
GlobMatcher.matches("hello", "world");           // false

// Wildcard * matches any sequence
GlobMatcher.matches("hello world", "hello*");    // true
GlobMatcher.matches("https://api.example.com/users", "*/api/*"); // true

// Wildcard ? matches exactly one character
GlobMatcher.matches("v1", "v?");                 // true
GlobMatcher.matches("v12", "v?");                // false

// URL patterns
GlobMatcher.matches(
    "https://sub.example.com/api/users",
    "*.example.com/api/*"
);  // true

GlobMatcher.matches(
    "https://api.example.com/v2/data",
    "https://api.example.com/v?/*"
);  // true

// Regex metacharacters are safely escaped
GlobMatcher.matches("file.txt", "file.txt");     // true
GlobMatcher.matches("fileTtxt", "file.txt");     // false (dot is literal)
```

---

## Combining Utilities

These utilities compose naturally. Here is a realistic example of a production-grade interceptor setup:

```java
NetworkInterceptorChain chain = window.getNetworkInterceptorChain();

// 1. Log all network activity
chain.addNetworkEventListener(NetworkLogger.toConsole());

// 2. Block ads and trackers
chain.addRequestInterceptor("ad-blocker",
    DomainFilter.blacklist("ads.doubleclick.net", "analytics.google.com")
        .reason("Blocked by ad filter")
        .build()
);

// 3. Inject auth headers for API calls
chain.addRequestInterceptor("auth",
    HeaderInjector.builder()
        .add("Authorization", "Bearer " + tokenStore.getAccessToken())
        .forDomains("api.example.com")
        .build()
);

// 4. Rewrite old API endpoints to new ones
chain.addRequestInterceptor("api-rewrite",
    UrlRewriter.builder()
        .rewrite("https://api.v1.example.com/*", "https://api.v2.example.com/{path}")
        .build()
);

// 5. Add CORS headers to all responses
chain.addResponseInterceptor("cors",
    CorsPolicy.builder()
        .allowOrigin("*")
        .allowMethods("GET", "POST", "PUT", "DELETE")
        .allowHeaders("Authorization", "Content-Type")
        .build()
);

// 6. Block JavaScript from untrusted sources
chain.addResponseInterceptor("script-filter",
    ContentFilter.blockMimeTypes("application/javascript", "text/javascript")
        .build()
);

// 7. Disable caching during development
chain.addResponseInterceptor("no-cache",
    CacheControl.noCache().build()
);
```

---

[< Response Interception](response-interception.md) | [Back to jux-net](README.md)
