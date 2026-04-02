/**
 * Hit-test bridge for custom chrome windows.
 *
 * Tracks which titlebar button the mouse is currently over and sends
 * the hit-test code to Java in real time via __jux.send. Used for
 * Java-side hover state tracking.
 *
 * Elements are annotated with data-jux-hit:
 *   - "minimize"  — minimize button
 *   - "maximize"  — maximize / restore button
 *   - "close"     — close button
 *
 * Snap layouts are handled natively by the WndProc (nfx approach)
 * returning HTMAXBUTTON from WM_NCHITTEST. No JS involvement needed.
 */
(function () {
    'use strict';

    var HIT_CODES = {
        'minimize': 8,
        'maximize': 9,
        'close':    20
    };

    var currentCode = 0;

    /**
     * Find the closest ancestor (or self) with data-jux-hit.
     */
    function findHitElement(el) {
        while (el && el !== document.documentElement) {
            if (el.hasAttribute && el.hasAttribute('data-jux-hit')) {
                return el;
            }
            el = el.parentElement;
        }
        return null;
    }

    /**
     * Send current hit code to Java.
     */
    function sendHit(code) {
        if (code !== currentCode) {
            currentCode = code;
            if (window.__jux && window.__jux.send) {
                window.__jux.send('__jux_chrome_hit', { code: code });
            }
        }
    }

    /* Track mouse movement over the entire document */
    document.addEventListener('mousemove', function (e) {
        var hitEl = findHitElement(e.target);
        if (hitEl) {
            var name = hitEl.getAttribute('data-jux-hit');
            var code = HIT_CODES[name];
            sendHit(code || 0);
        } else {
            sendHit(0);
        }
    }, true);

    /* Clear on mouse leave */
    document.addEventListener('mouseleave', function () {
        sendHit(0);
    }, true);
})();
