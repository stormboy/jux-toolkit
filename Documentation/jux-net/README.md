# jux-net -- Network Interception

[< Back to Documentation Index](../README.md)

---

## Overview

The `jux-net` module provides a complete network interception pipeline for Jux Toolkit applications. It gives you full control over every HTTP request the webview makes and every response it receives -- all from Java, with no JavaScript required.

Under the hood, Jux Toolkit is powered by [Tauri](https://tauri.app/)'s incredible `wry` and `tao` crates -- some of the best open-source work in the desktop webview space, built by an amazing team of developers. The `jux-net` module sits on top of this native webview layer, intercepting network traffic at the platform level before it reaches the webview or the network.

Every interceptor plugs into a `NetworkInterceptorChain` obtained from a `Window`. Request interceptors return a `RequestDecision` -- a sealed type that can proceed, block, redirect, or mock a response. Response interceptors receive the response after the network call and can modify it before the webview sees it.

**Module coordinates:** `xss.it.jux.net`
**Java module name:** `xss.it.jux.net`
**Dependencies:** `xss.it.jux.core` (transitive), `java.logging` (transitive)

---

## Package Layout

| Package | Visibility | Contents |
|---|---|---|
| `xss.it.jux.net` | **Public** | All public interfaces, interceptors, utilities, and builder classes |
| `com.xss.it.jux.net` | Private | Implementation classes (`InterceptedRequestImpl`, `InterceptedResponseImpl`, `NetworkInterceptorChainImpl`) |

---

## Core Types at a Glance

| Type | Kind | Purpose |
|---|---|---|
| `RequestInterceptor` | `@FunctionalInterface` | Intercepts outgoing requests, returns a `RequestDecision` |
| `ResponseInterceptor` | `@FunctionalInterface` | Intercepts incoming responses, returns the (modified) response |
| `InterceptedRequest` | Interface | Mutable wrapper around an outgoing HTTP request |
| `InterceptedResponse` | Interface | Mutable wrapper around an incoming HTTP response |
| `RequestDecision` | Sealed interface | Decision model: `Proceed`, `Block`, `Redirect`, `MockResponse` |
| `NetworkInterceptorChain` | Interface | Manages interceptor registration on a window |
| `NetworkEvent` | Sealed interface | Event hierarchy for monitoring (`RequestStarted`, `ResponseReceived`, `RequestBlocked`, ...) |
| `CorsPolicy` | Builder class | Builds CORS response interceptors |
| `HeaderInjector` | Builder class | Builds request interceptors that add/remove headers |
| `UrlRewriter` | Builder class | Builds request interceptors that rewrite URLs via pattern rules |
| `DomainFilter` | Builder class | Builds request interceptors that whitelist/blacklist domains |
| `ContentFilter` | Builder class | Builds response interceptors that filter by MIME type |
| `CacheControl` | Builder class | Builds response interceptors that set cache headers |
| `NetworkLogger` | Factory class | Creates structured network event loggers |
| `GlobMatcher` | Utility class | Safe glob-to-regex pattern matching (`*` and `?`) |

---

## Sub-Documentation

| Document | Description |
|---|---|
| [Request Interception](request-interception.md) | `RequestInterceptor`, `InterceptedRequest`, `RequestDecision`, blocking, redirecting, mocking |
| [Response Interception](response-interception.md) | `ResponseInterceptor`, `InterceptedResponse`, status/header/body modification |
| [Utilities](utilities.md) | `CorsPolicy`, `HeaderInjector`, `UrlRewriter`, `DomainFilter`, `ContentFilter`, `CacheControl`, `NetworkLogger`, `GlobMatcher` |

---

## Quick Example

```java
import xss.it.jux.net.*;
import xss.it.jux.ui.Application;
import xss.it.jux.ui.gui.Window;

public class NetworkApp extends Application<Window> {

    @Override
    public void start(Window window) {
        window.setTitle("Network Interception Demo");
        window.setSize(1024, 768);

        NetworkInterceptorChain chain = window.getNetworkInterceptorChain();

        // Log all network traffic to the console
        chain.addNetworkEventListener(NetworkLogger.toConsole());

        // Block requests to ad/tracking domains
        chain.addRequestInterceptor("ad-blocker",
            DomainFilter.blacklist("ads.example.com", "tracker.io")
                .reason("Blocked by ad filter")
                .build()
        );

        // Add an authorization header to all API requests
        chain.addRequestInterceptor("auth",
            HeaderInjector.builder()
                .add("Authorization", "Bearer my-secret-token")
                .forDomains("api.example.com")
                .build()
        );

        // Inject CORS headers on all responses
        chain.addResponseInterceptor("cors",
            CorsPolicy.allowAll().build()
        );

        window.loadUrl(java.net.URI.create("https://example.com"));
        window.show();
    }

    public static void main(String[] args) {
        launch(NetworkApp.class, args);
    }
}
```

---

## How Interception Works

```
Browser/WebView makes a request
        |
        v
+-------------------+
| Request Interceptor Chain (in registration order)
|  1. interceptor A  --> returns Proceed(request)   --> next interceptor
|  2. interceptor B  --> returns Block("reason")    --> STOP, return empty response
|  3. interceptor C  --> (skipped, B already decided)
+-------------------+
        |
        v  (if Proceed)
   Network call via wry/tao (powered by Tauri)
        |
        v
+-------------------+
| Response Interceptor Chain (in registration order)
|  1. interceptor X  --> modifies headers, returns response
|  2. interceptor Y  --> modifies body, returns response
+-------------------+
        |
        v
   Response delivered to WebView
```

Request interceptors short-circuit: the first interceptor to return `Block`, `Redirect`, or `MockResponse` wins, and subsequent interceptors are skipped. Response interceptors are chained: each receives the output of the previous one.

---

## Threading

All interceptors execute on virtual threads. You can safely perform blocking I/O (database lookups, HTTP calls, file reads) inside any interceptor without blocking the native event loop.

---

[Request Interception -->](request-interception.md)
