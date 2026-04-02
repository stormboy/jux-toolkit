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
 * Jux I18n Bridge — bidirectional internationalization between Java and JavaScript.
 *
 * Augments window.__jux with:
 *   __jux.i18n.get(key)                — lookup from cached translation bundle
 *   __jux.i18n.getLocale()             — current locale string (e.g., "en", "es")
 *   __jux.i18n.setLocale(locale)       — request locale change (sends to Java)
 *   __jux.i18n.entries                 — full translation map (internal cache)
 *
 * Listens for:
 *   __jux_i18n_update  — Java pushes {locale, entries} after locale change
 *
 * On update, walks the DOM and re-translates all elements with data-i18n
 * and data-i18n-* attributes.
 */
(function _juxI18nBridge(_retries) {
    if (typeof _retries !== 'number') _retries = 0;

    if (typeof window.__jux === 'undefined' || window.__jux === null || typeof window.__jux.on !== 'function') {
        if (_retries < 200) {
            setTimeout(function() { _juxI18nBridge(_retries + 1); }, 5);
        }
        return;
    }

    // Already installed — skip
    if (window.__jux.i18n) return;

    /** Cached translations: key → localized string */
    var _entries = {};

    /** Current locale tag (e.g., "en", "fr_CA") */
    var _locale = '';

    /**
     * Cached set of i18n attribute suffixes discovered from the DOM.
     * Populated lazily on the first updateDom() call by scanning all
     * elements for data-i18n-* attributes. This avoids maintaining a
     * hardcoded list and ensures all custom attributes are covered.
     */
    var _discoveredAttrs = null;

    /**
     * Scans the DOM once to discover all data-i18n-* attribute names.
     * Returns an array of suffix strings (e.g., ["placeholder", "title"]).
     */
    function discoverAttrNames() {
        var names = {};
        var all = document.querySelectorAll('*');
        for (var i = 0; i < all.length; i++) {
            var attrs = all[i].attributes;
            for (var j = 0; j < attrs.length; j++) {
                var name = attrs[j].name;
                if (name.indexOf('data-i18n-') === 0) {
                    names[name.substring(10)] = true;
                }
            }
        }
        return Object.keys(names);
    }

    /**
     * Walks the DOM and updates all elements with data-i18n markers.
     *
     * - data-i18n="key"         → updates textContent
     * - data-i18n-{attr}="key"  → updates the named attribute (e.g., data-i18n-placeholder)
     */
    function updateDom() {
        // Update text content: [data-i18n]
        var textElements = document.querySelectorAll('[data-i18n]');
        for (var i = 0; i < textElements.length; i++) {
            var el = textElements[i];
            var key = el.getAttribute('data-i18n');
            if (key) {
                // Use the translated value, or fall back to the key itself
                el.textContent = (_entries[key] !== undefined) ? _entries[key] : key;
            }
        }

        // Discover attribute names lazily on first call, then cache
        if (_discoveredAttrs === null) {
            _discoveredAttrs = discoverAttrNames();
        }

        // Update attributes: [data-i18n-{attr}]
        // Query each discovered attribute name specifically
        for (var a = 0; a < _discoveredAttrs.length; a++) {
            var attrSuffix = _discoveredAttrs[a];
            var dataAttr = 'data-i18n-' + attrSuffix;
            var attrElements = document.querySelectorAll('[' + dataAttr + ']');
            for (var b = 0; b < attrElements.length; b++) {
                var attrKey = attrElements[b].getAttribute(dataAttr);
                if (attrKey) {
                    attrElements[b].setAttribute(attrSuffix,
                        (_entries[attrKey] !== undefined) ? _entries[attrKey] : attrKey);
                }
            }
        }
    }

    // Public API
    window.__jux.i18n = {
        /**
         * Looks up a translation key from the cached bundle.
         * Returns the key itself if not found.
         *
         * @param {string} key - the translation key
         * @returns {string} the translated string or the key
         */
        get: function(key) {
            if (_entries[key] !== undefined) {
                return _entries[key];
            }
            return key;
        },

        /**
         * Returns the current locale string.
         *
         * @returns {string} the locale (e.g., "en", "es")
         */
        getLocale: function() {
            return _locale;
        },

        /**
         * Requests a locale change. Sends the request to Java, which
         * reloads the bundle and pushes the update back via
         * __jux_i18n_update.
         *
         * @param {string} locale - the desired locale (e.g., "es", "fr_CA")
         * @returns {Promise} resolves when Java acknowledges the change
         */
        setLocale: function(locale) {
            return window.__jux.invoke('__jux_i18n_set_locale', {
                locale: locale
            });
        },

        /** Direct access to the cached entries map (read-only by convention). */
        get entries() {
            return _entries;
        }
    };

    // Listen for updates pushed from Java
    window.__jux.on('__jux_i18n_update', function(data) {
        if (data) {
            if (data.locale) {
                _locale = data.locale;
            }
            if (data.entries) {
                _entries = data.entries;
            }
            updateDom();
        }
    });

    /**
     * Invalidates the cached attribute names so the next updateDom()
     * re-discovers data-i18n-* attributes from the DOM. Call this after
     * dynamically mounting new components with i18n attributes.
     */
    window.__jux.i18n.invalidateAttrCache = function() {
        _discoveredAttrs = null;
    };
})();
