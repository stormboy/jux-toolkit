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
 * Jux Message Bridge — bidirectional fire-and-forget messaging between Java and JavaScript.
 *
 * Augments the existing window.__jux object with:
 *   __jux.send(channel, data)             — send a fire-and-forget message to Java
 *   __jux.on(channel, callback)           — listen for messages from Java, returns unlisten function
 *   __jux.once(channel, callback)         — one-time listener, returns unlisten function
 *   __jux._dispatchMessage(channel, data) — internal, called by Java's window.send()
 *
 * This script is injected during initDocument() after the DOM event bridge.
 * If window.__jux is not yet available (timing edge case), it retries until ready.
 */
(function _juxMsgBridge() {
    if (typeof window.__jux === 'undefined' || typeof window.__jux.invoke !== 'function') {
        setTimeout(_juxMsgBridge, 5);
        return;
    }

    // Already installed — skip
    if (typeof window.__jux.send === 'function') return;

    var _msgListeners = {};
    var _msgNextId = 1;

    // Listen for messages from Java
    window.__jux.on = function(channel, callback) {
        if (!_msgListeners[channel]) _msgListeners[channel] = {};
        var id = _msgNextId++;
        _msgListeners[channel][id] = callback;
        return function() {
            if (_msgListeners[channel]) {
                delete _msgListeners[channel][id];
            }
        };
    };

    // One-time listener
    window.__jux.once = function(channel, callback) {
        var unlisten = window.__jux.on(channel, function(data) {
            unlisten();
            callback(data);
        });
        return unlisten;
    };

    // Send fire-and-forget message to Java
    window.__jux.send = function(channel, data) {
        var payload = (data !== undefined && data !== null) ? JSON.stringify(data) : '{}';
        window.__jux.invoke('__jux_message', {
            channel: channel,
            data: payload
        }).catch(function() {});
    };

    // Internal dispatch called by Java's window.send()
    window.__jux._dispatchMessage = function(channel, data) {
        var handlers = _msgListeners[channel];
        if (handlers) {
            var ids = Object.keys(handlers);
            for (var i = 0; i < ids.length; i++) {
                try {
                    handlers[ids[i]](data);
                } catch (e) {
                    console.error('[jux] Message handler error on channel "' + channel + '":', e);
                }
            }
        }
    };
})();
