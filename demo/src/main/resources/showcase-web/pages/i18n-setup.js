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
 * I18n demo page setup script.
 *
 * Handles language switch button clicks and locale change logging.
 */
(function() {
    var logArea = document.getElementById('i18n-log');
    var activeLocaleEl = document.getElementById('active-locale');

    /**
     * Appends a timestamped entry to the locale change log.
     */
    function log(msg) {
        if (!logArea) return;
        var time = new Date().toLocaleTimeString();
        var entry = document.createElement('div');
        entry.className = 'log-entry';
        entry.innerHTML = '<span style="color:#6b7280">[' + time + ']</span> ' + msg;
        logArea.appendChild(entry);
        logArea.scrollTop = logArea.scrollHeight;
    }

    /**
     * Updates the active locale badge.
     */
    function updateBadge(locale) {
        if (activeLocaleEl) {
            activeLocaleEl.textContent = locale;
        }
    }

    // Listen for i18n updates from Java to log and update badge
    if (window.__jux && window.__jux.on) {
        window.__jux.on('__jux_i18n_update', function(data) {
            if (data && data.locale) {
                updateBadge(data.locale);
                var count = data.entries ? Object.keys(data.entries).length : 0;
                log('Locale changed to <span style="color:#f59e0b">' + data.locale +
                    '</span> — <span style="color:#22d3ee">' + count + ' keys</span> loaded');
            }
        });
    }

    // Update badge with current locale on load
    if (window.__jux && window.__jux.i18n) {
        var current = window.__jux.i18n.getLocale();
        if (current) {
            updateBadge(current);
        }
    }

    log('I18n demo page mounted');
})();
