/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 *
 * Jux Toolkit is dual-licensed:
 *   - AGPL-3.0 for open-source use (see LICENSE)
 *   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
 *
 * Unless you have a commercial license, you must comply with the AGPL-3.0.
 */

/**
 * Jux Network Intercept Bridge — routes fetch(), XMLHttpRequest, and
 * navigator.sendBeacon() through Java's NetworkInterceptorChain via IPC.
 *
 * Wraps:
 *   window.fetch()              — async interception before each request
 *   XMLHttpRequest.prototype    — captures open() args, intercepts on send()
 *   navigator.sendBeacon()      — intercepts beacon/analytics requests
 *
 * For each outgoing request, calls:
 *   __jux.invoke('__jux_net_intercept', {url, method, resourceType})
 *
 * Java returns: {action: "proceed"} | {action: "block"} |
 *               {action: "redirect", url: "..."} |
 *               {action: "mock", status, mime, body}
 */
(function _juxNetInterceptBridge(_retries) {
    if (typeof _retries !== 'number') _retries = 0;

    if (typeof window.__jux === 'undefined' || window.__jux === null || typeof window.__jux.invoke !== 'function') {
        if (_retries < 200) {
            setTimeout(function() { _juxNetInterceptBridge(_retries + 1); }, 5);
        }
        return;
    }

    // Already installed — skip
    if (window.__jux._netInterceptInstalled) return;
    window.__jux._netInterceptInstalled = true;

    /**
     * Returns true if this URL is an internal IPC call that must not be
     * intercepted (avoids infinite recursion). Only skips the exact IPC
     * command used by this bridge.
     */
    function isIpcCall(url) {
        // Also skips raw frame streams (FrameStream): a frame each display refresh must not wait on IPC.
        return typeof url === 'string'
            && (url.indexOf('__jux_net_intercept') !== -1 || url.indexOf('/__jux/frames/') !== -1);
    }

    // ── Wrap fetch() ────────────────────────────────────────────────
    var _originalFetch = window.fetch;

    window.fetch = function(input, init) {
        var url;
        var method = 'GET';

        if (typeof input === 'string') {
            url = input;
        } else if (input instanceof Request) {
            url = input.url;
            method = input.method || 'GET';
        } else if (input instanceof URL) {
            url = input.toString();
        } else {
            return _originalFetch.apply(this, arguments);
        }

        if (init && init.method) {
            method = init.method;
        }

        if (isIpcCall(url)) {
            return _originalFetch.apply(this, arguments);
        }

        var args = arguments;
        var self = this;

        return window.__jux.invoke('__jux_net_intercept', {
            url: url,
            method: method,
            resourceType: 'fetch'
        }).then(function(decision) {
            if (!decision || decision.action === 'proceed') {
                return _originalFetch.apply(self, args);
            }
            if (decision.action === 'block') {
                return new Response('', { status: 403, statusText: 'Blocked' });
            }
            if (decision.action === 'redirect' && decision.url) {
                return _originalFetch.call(self, decision.url, init);
            }
            if (decision.action === 'mock') {
                return new Response(decision.body || '', {
                    status: decision.status || 200,
                    headers: { 'Content-Type': decision.mime || 'text/plain' }
                });
            }
            return _originalFetch.apply(self, args);
        }).catch(function() {
            return _originalFetch.apply(self, args);
        });
    };

    // ── Wrap XMLHttpRequest ─────────────────────────────────────────
    var _XHROpen = XMLHttpRequest.prototype.open;
    var _XHRSend = XMLHttpRequest.prototype.send;

    XMLHttpRequest.prototype.open = function(method, url) {
        this._juxMethod = method;
        this._juxUrl = url;
        return _XHROpen.apply(this, arguments);
    };

    XMLHttpRequest.prototype.send = function(body) {
        var xhr = this;
        var url = xhr._juxUrl;
        var method = xhr._juxMethod || 'GET';
        var sendArgs = arguments;

        if (!url || isIpcCall(url)) {
            return _XHRSend.apply(xhr, sendArgs);
        }

        var urlStr = (typeof url === 'string') ? url : url.toString();

        window.__jux.invoke('__jux_net_intercept', {
            url: urlStr,
            method: method,
            resourceType: 'xhr'
        }).then(function(decision) {
            if (!decision || decision.action === 'proceed') {
                _XHRSend.apply(xhr, sendArgs);
            } else if (decision.action === 'block') {
                xhr.abort();
            } else if (decision.action === 'redirect' && decision.url) {
                _XHROpen.call(xhr, method, decision.url);
                _XHRSend.apply(xhr, sendArgs);
            } else {
                _XHRSend.apply(xhr, sendArgs);
            }
        }).catch(function() {
            _XHRSend.apply(xhr, sendArgs);
        });
    };

    // ── Wrap navigator.sendBeacon() ─────────────────────────────────
    if (navigator.sendBeacon) {
        var _originalSendBeacon = navigator.sendBeacon.bind(navigator);

        navigator.sendBeacon = function(url, data) {
            if (isIpcCall(url)) {
                return _originalSendBeacon(url, data);
            }

            // sendBeacon is fire-and-forget, so we intercept synchronously
            // by checking the IPC and falling back to original on error.
            window.__jux.invoke('__jux_net_intercept', {
                url: url,
                method: 'POST',
                resourceType: 'beacon'
            }).then(function(decision) {
                if (!decision || decision.action === 'proceed') {
                    _originalSendBeacon(url, data);
                } else if (decision.action === 'redirect' && decision.url) {
                    _originalSendBeacon(decision.url, data);
                }
                // block and mock: simply don't send
            }).catch(function() {
                // IPC failed — drop the beacon (consistent with block behavior)
            });

            // Return true immediately (sendBeacon is async in our wrapper)
            return true;
        };
    }
})();
