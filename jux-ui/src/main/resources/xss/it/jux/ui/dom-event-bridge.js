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

(function(){
    var _juxListeners = window._juxListeners || {};
    window._juxListeners = _juxListeners;

    window.__jux_dom_on = function(listenerId, selector, eventType, capture) {
        var el = document.querySelector(selector);
        if (!el) return;
        var jsType = eventType.toLowerCase();
        var handler = function(e) {
            var data = {type: eventType, selector: selector, timestamp: Date.now()};

            // Mouse event properties
            if (e instanceof MouseEvent) {
                data.clientX = e.clientX; data.clientY = e.clientY;
                data.offsetX = e.offsetX; data.offsetY = e.offsetY;
                data.pageX = e.pageX; data.pageY = e.pageY;
                data.button = e.button; data.buttons = e.buttons;
                data.ctrlKey = e.ctrlKey; data.shiftKey = e.shiftKey;
                data.altKey = e.altKey; data.metaKey = e.metaKey;
            }

            // Keyboard event properties
            if (e instanceof KeyboardEvent) {
                data.key = e.key; data.code = e.code;
                data.keyCode = e.keyCode; data.repeat = e.repeat;
                data.ctrlKey = e.ctrlKey; data.shiftKey = e.shiftKey;
                data.altKey = e.altKey; data.metaKey = e.metaKey;
            }

            // Input/change — read current value from element
            if (jsType === 'input' || jsType === 'change') {
                var t = e.target;
                data.value = (t.type === 'checkbox') ? String(t.checked) : (t.value || '');
            }

            // Focus events
            if (e instanceof FocusEvent && e.relatedTarget) {
                data.relatedTarget = e.relatedTarget.id
                    ? '#' + e.relatedTarget.id
                    : e.relatedTarget.tagName;
            }

            // Scroll events
            if (jsType === 'scroll') {
                data.scrollX = window.scrollX; data.scrollY = window.scrollY;
                data.scrollTop = e.target.scrollTop || 0;
                data.scrollLeft = e.target.scrollLeft || 0;
            }

            // Drag events — preventDefault on dragover/dragenter/drop so the
            // browser allows the element to act as a valid drop target.
            if (e instanceof DragEvent) {
                if (jsType === 'dragover' || jsType === 'dragenter' || jsType === 'drop') {
                    e.preventDefault();
                }
                data.clientX = e.clientX; data.clientY = e.clientY;
                if (e.dataTransfer) {
                    try {
                        data.dataTransferTypes = Array.from(e.dataTransfer.types || []);
                        if (jsType === 'drop') {
                            var dtData = {};
                            (e.dataTransfer.types || []).forEach(function(t) {
                                try { dtData[t] = e.dataTransfer.getData(t); } catch(_){}
                            });
                            data.dataTransferData = dtData;
                        }
                    } catch(_){}
                }
            }

            window.__jux.invoke('__jux_dom_event', {
                listenerId: listenerId,
                event: JSON.stringify(data)
            }).catch(function(){});
        };
        el.addEventListener(jsType, handler, !!capture);
        _juxListeners[listenerId] = {el: el, type: jsType, handler: handler, capture: !!capture};
    };

    window.__jux_dom_off = function(listenerId) {
        var entry = _juxListeners[listenerId];
        if (entry) {
            entry.el.removeEventListener(entry.type, entry.handler, entry.capture);
            delete _juxListeners[listenerId];
        }
    };
})();
