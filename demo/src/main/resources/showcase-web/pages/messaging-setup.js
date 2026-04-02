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
 * Messaging demo page setup — registers JS-side listeners and button handlers
 * for the bidirectional messaging demos.
 *
 * Injected by MessagingPage.onMount() via document.executeScript().
 * Waits for __jux.send to become available (message bridge may still be loading).
 */
(function _msgSetup() {
    if (typeof __jux === 'undefined' || typeof __jux.send !== 'function') {
        console.log('[messaging-setup] Waiting for __jux.send... (__jux exists: ' + (typeof __jux !== 'undefined') + ', send: ' + (typeof __jux !== 'undefined' ? typeof __jux.send : 'N/A') + ')');
        setTimeout(_msgSetup, 20);
        return;
    }
    console.log('[messaging-setup] Bridge ready, setting up demos');

    var logCounter = 0;
    var pingCount = 0;

    function appendLog(msg) {
        logCounter++;
        var log = document.getElementById('msg-log');
        if (!log) return;
        var entry = document.createElement('div');
        entry.className = 'log-entry';
        entry.innerHTML = '<span class="log-time">[' + logCounter + ']</span> ' + msg;
        log.appendChild(entry);
        log.scrollTop = log.scrollHeight;
    }

    // ── JS → Java: send button ──────────────────────────────────
    document.getElementById('msg-js-send-btn').addEventListener('click', function() {
        var input = document.getElementById('msg-js-input');
        var text = (input && input.value) || 'Hello from JS!';
        __jux.send('showcase:js-to-java', { text: text, ts: Date.now() });
        appendLog('JS sent on <span class="text-emerald-400">showcase:js-to-java</span>: ' + text);
    });

    // Listen for Java's confirmation that it received our message
    __jux.on('showcase:js-received', function(data) {
        var el = document.getElementById('msg-js-result');
        if (el) {
            el.textContent = 'Java got: "' + data.text + '" (javaTs: ' + data.javaTs + ')';
            el.classList.remove('text-gray-600');
            el.classList.add('text-emerald-400');
        }
        appendLog('<span class="text-emerald-400">Java confirmed</span> receipt of: ' + data.text);
    });

    // ── Java → JS: trigger button + listener ────────────────────
    __jux.on('showcase:java-to-js', function(data) {
        var el = document.getElementById('msg-java-result');
        if (el) {
            el.textContent = 'Received: ' + data.text + ' (ts: ' + data.ts + ')';
            el.classList.remove('text-gray-600');
            el.classList.add('text-cyan-400');
        }
        appendLog('<span class="text-cyan-400">Java sent</span>: ' + data.text);
    });

    document.getElementById('msg-java-send-btn').addEventListener('click', function() {
        var input = document.getElementById('msg-java-input');
        var text = (input && input.value) || 'Hello from Java!';
        __jux.invoke('showcase-trigger-send', { text: text });
        appendLog('Triggered Java send on <span class="text-cyan-400">showcase:java-to-js</span>');
    });

    // ── Once: JS → Java ─────────────────────────────────────────
    __jux.on('showcase:once-js-received', function(data) {
        var el = document.getElementById('msg-once-js-result');
        if (el) {
            el.textContent = 'Java once fired: "' + data.text + '"';
            el.classList.remove('text-gray-600');
            el.classList.add('text-emerald-400');
        }
    });

    document.getElementById('msg-once-js-btn').addEventListener('click', function() {
        __jux.send('showcase:once-js', { text: 'Once from JS', ts: Date.now() });
        appendLog('JS sent on <span class="text-amber-400">showcase:once-js</span> (Java listens once)');
    });

    // ── Once: Java → JS ─────────────────────────────────────────
    __jux.once('showcase:once-java', function(data) {
        var el = document.getElementById('msg-once-java-result');
        if (el) {
            el.textContent = 'Fired once: ' + data.text + ' (ts: ' + data.ts + ')';
            el.classList.remove('text-gray-600');
            el.classList.add('text-amber-400');
        }
        appendLog('<span class="text-amber-400">Java once</span> arrived: ' + data.text);
    });

    document.getElementById('msg-once-java-btn').addEventListener('click', function() {
        __jux.invoke('showcase-trigger-once', {});
        appendLog('Triggered Java once send on <span class="text-amber-400">showcase:once-java</span>');
    });

    // ── Ping-Pong ───────────────────────────────────────────────
    __jux.on('showcase:pong', function(data) {
        pingCount++;
        var counter = document.getElementById('msg-ping-counter');
        if (counter) counter.textContent = pingCount + ' round-trips';

        var log = document.getElementById('msg-ping-log');
        if (log) {
            var entry = document.createElement('div');
            entry.className = 'log-entry';
            var latency = Date.now() - data.originalTs;
            entry.innerHTML = '<span class="log-time">[pong]</span> '
                + '<span class="text-cyan-400">Java replied: ' + data.reply
                + ' (trip ' + pingCount + ', latency: ' + latency + 'ms)</span>';
            log.appendChild(entry);
            log.scrollTop = log.scrollHeight;
        }
    });

    document.getElementById('msg-ping-btn').addEventListener('click', function() {
        __jux.send('showcase:ping', { text: 'ping', ts: Date.now() });
        appendLog('JS sent <span class="text-violet-400">ping</span>');
    });

    // ── Clear log ───────────────────────────────────────────────
    document.getElementById('msg-log-clear').addEventListener('click', function() {
        var log = document.getElementById('msg-log');
        if (log) log.innerHTML = '';
        logCounter = 0;
    });
})();
