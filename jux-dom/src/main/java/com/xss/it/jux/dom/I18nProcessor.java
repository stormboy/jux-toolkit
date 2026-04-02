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

package com.xss.it.jux.dom;

import xss.it.jux.core.i18n.I18n;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Processes i18n placeholders in HTML templates before they are injected
 * into the WebView.
 *
 * <h2>Placeholder Syntax</h2>
 * <p>Use {@code %{key}} in HTML templates to reference a translation key:</p>
 * <pre>{@code
 * <p>%{welcome.message}</p>
 * <input placeholder="%{search.hint}"/>
 * }</pre>
 *
 * <h2>Processing Rules</h2>
 * <ul>
 *   <li><b>Text content:</b> {@code <p>%{key}</p>} becomes
 *       {@code <p data-i18n="key">Resolved value</p>}</li>
 *   <li><b>Inside attributes:</b> {@code placeholder="%{key}"} becomes
 *       {@code data-i18n-placeholder="key" placeholder="Resolved value"}</li>
 *   <li><b>Missing keys:</b> The raw key is used as the displayed text
 *       (graceful fallback, never throws).</li>
 *   <li><b>HTML escaping:</b> Resolved values are HTML-escaped to prevent
 *       XSS injection.</li>
 * </ul>
 *
 * <h2>Data Attributes</h2>
 * <p>The processor injects {@code data-i18n} and {@code data-i18n-*} attributes
 * so the JavaScript i18n bridge can locate and update translated elements at
 * runtime when the locale changes.</p>
 *
 * @author XDSSWAR
 * @see I18n
 */
public final class I18nProcessor {

    /**
     * Pattern matching {@code %{key}} placeholders. The key may contain
     * word characters, dots, hyphens, and underscores.
     */
    private static final Pattern PLACEHOLDER = Pattern.compile("%\\{([\\w.\\-]+)}");

    /**
     * Pattern matching regions that must be protected from placeholder processing:
     * {@code <script>...</script>}, {@code <style>...</style>}, and HTML comments
     * {@code <!-- ... -->}. A {@code %{key}} inside any of these is not a
     * translation placeholder and must be left untouched.
     */
    private static final Pattern PROTECTED_BLOCK = Pattern.compile(
            "(?si)(?:<(script|style)[^>]*>.*?</\\1\\s*>)|(?:<!--.*?-->)"
    );

    /**
     * Pattern matching an HTML attribute containing a {@code %{key}} placeholder.
     * Captures: (1) attribute name, (2) translation key.
     * Handles both single and double quoted attribute values.
     */
    private static final Pattern ATTR_PLACEHOLDER = Pattern.compile(
            "(\\w[\\w\\-]*)\\s*=\\s*[\"']%\\{([\\w.\\-]+)}[\"']"
    );

    /**
     * Pattern matching opening HTML tags for data-i18n injection.
     * Captures the tag name and attributes section.
     */
    private static final Pattern OPENING_TAG = Pattern.compile(
            "<(\\w+)(\\s[^>]*)?>",
            Pattern.DOTALL
    );

    private I18nProcessor() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Processes all {@code %{key}} placeholders in the given HTML string,
     * replacing them with resolved translations from the provided {@link I18n}
     * instance and injecting {@code data-i18n} marker attributes.
     *
     * <p>If {@code i18n} is {@code null} or the key is not found, the raw
     * key is used as the fallback value. This method never throws due to
     * missing translations.</p>
     *
     * @param html the raw HTML template; must not be {@code null}
     * @param i18n the i18n instance to resolve keys, or {@code null} to
     *             use raw keys as values
     * @return the processed HTML with resolved translations and data-i18n markers
     * @throws NullPointerException if {@code html} is {@code null}
     */
    public static String process(String html, I18n i18n) {
        Objects.requireNonNull(html, "html");

        // Fast path: no placeholders at all
        if (!html.contains("%{")) {
            return html;
        }

        // Phase 0: Protect <script> and <style> blocks from processing.
        // Replace them with unique sentinel tokens, process i18n, then restore.
        List<String> protectedBlocks = new ArrayList<>();
        Matcher blockMatcher = PROTECTED_BLOCK.matcher(html);
        StringBuilder stripped = new StringBuilder(html.length());
        int lastBlockEnd = 0;
        while (blockMatcher.find()) {
            stripped.append(html, lastBlockEnd, blockMatcher.start());
            String sentinel = "\u0000JUX_BLOCK_" + protectedBlocks.size() + "\u0000";
            protectedBlocks.add(blockMatcher.group());
            stripped.append(sentinel);
            lastBlockEnd = blockMatcher.end();
        }
        stripped.append(html, lastBlockEnd, html.length());
        html = stripped.toString();

        // Phase 1: Process attribute placeholders within opening tags.
        // e.g., placeholder="%{key}" → data-i18n-placeholder="key" placeholder="value"
        html = processAttributePlaceholders(html, i18n);

        // Phase 2: Process remaining text-content placeholders.
        // e.g., <p>%{key}</p> → <p data-i18n="key">value</p>
        html = processTextPlaceholders(html, i18n);

        // Phase 3: Restore protected blocks in a single pass.
        if (!protectedBlocks.isEmpty()) {
            StringBuilder restored = new StringBuilder(html.length() + 256);
            int pos = 0;
            while (pos < html.length()) {
                int sentinel = html.indexOf('\u0000', pos);
                if (sentinel < 0) {
                    restored.append(html, pos, html.length());
                    break;
                }
                restored.append(html, pos, sentinel);
                int sentinelEnd = html.indexOf('\u0000', sentinel + 1);
                if (sentinelEnd < 0) {
                    restored.append(html, sentinel, html.length());
                    break;
                }
                String token = html.substring(sentinel + 1, sentinelEnd);
                if (token.startsWith("JUX_BLOCK_")) {
                    try {
                        int idx = Integer.parseInt(token.substring("JUX_BLOCK_".length()));
                        if (idx >= 0 && idx < protectedBlocks.size()) {
                            restored.append(protectedBlocks.get(idx));
                        } else {
                            restored.append(html, sentinel, sentinelEnd + 1);
                        }
                    } catch (NumberFormatException _) {
                        restored.append(html, sentinel, sentinelEnd + 1);
                    }
                } else {
                    // Not our sentinel — preserve as-is
                    restored.append(html, sentinel, sentinelEnd + 1);
                }
                pos = sentinelEnd + 1;
            }
            html = restored.toString();
        }

        return html;
    }

    /**
     * Processes attribute-level placeholders within opening HTML tags.
     *
     * <p>For each opening tag, finds attributes whose value is a single
     * {@code %{key}} placeholder and replaces them with the resolved value
     * plus a {@code data-i18n-{attr}} marker.</p>
     *
     * @param html the HTML string to process
     * @param i18n the i18n instance, or {@code null}
     * @return the HTML with attribute placeholders resolved
     */
    private static String processAttributePlaceholders(String html, I18n i18n) {
        Matcher tagMatcher = OPENING_TAG.matcher(html);
        StringBuilder result = new StringBuilder(html.length() + 64);
        int lastEnd = 0;

        while (tagMatcher.find()) {
            String fullTag = tagMatcher.group();

            // Skip tags with no attributes or no placeholders
            if (!fullTag.contains("%{")) {
                result.append(html, lastEnd, tagMatcher.end());
                lastEnd = tagMatcher.end();
                continue;
            }

            // Process attribute placeholders within this tag
            String processedTag = processTagAttributes(fullTag, i18n);
            result.append(html, lastEnd, tagMatcher.start());
            result.append(processedTag);
            lastEnd = tagMatcher.end();
        }
        result.append(html, lastEnd, html.length());
        return result.toString();
    }

    /**
     * Processes all attribute placeholders within a single opening HTML tag.
     *
     * @param tag  the full opening tag string (e.g., {@code <input placeholder="%{key}">})
     * @param i18n the i18n instance, or {@code null}
     * @return the tag with attribute placeholders resolved and markers injected
     */
    private static String processTagAttributes(String tag, I18n i18n) {
        Matcher attrMatcher = ATTR_PLACEHOLDER.matcher(tag);
        StringBuilder sb = new StringBuilder(tag.length() + 32);
        int lastEnd = 0;

        while (attrMatcher.find()) {
            String attrName = attrMatcher.group(1);
            String key = attrMatcher.group(2);
            String resolved = resolve(i18n, key);

            sb.append(tag, lastEnd, attrMatcher.start());
            // Inject the data-i18n-{attr} marker before the resolved attribute
            sb.append("data-i18n-").append(attrName).append("=\"")
              .append(escapeHtmlAttr(key)).append("\" ");
            sb.append(attrName).append("=\"")
              .append(escapeHtmlAttr(resolved)).append("\"");
            lastEnd = attrMatcher.end();
        }
        sb.append(tag, lastEnd, tag.length());
        return sb.toString();
    }

    /**
     * Processes text-content placeholders that appear between tags.
     *
     * <p>When a {@code %{key}} appears inside element text content, the
     * resolved value replaces the placeholder. If the placeholder is the
     * <em>only</em> content of its immediate parent tag, a {@code data-i18n}
     * attribute is injected into that parent tag for runtime updates.</p>
     *
     * <p>When a placeholder appears among mixed content (text + placeholders),
     * it is wrapped in a {@code <span data-i18n="key">value</span>} so the
     * i18n bridge can still target it individually.</p>
     *
     * @param html the HTML string to process
     * @param i18n the i18n instance, or {@code null}
     * @return the HTML with text placeholders resolved
     */
    private static String processTextPlaceholders(String html, I18n i18n) {
        Matcher m = PLACEHOLDER.matcher(html);
        StringBuilder result = new StringBuilder(html.length() + 64);
        int lastEnd = 0;

        while (m.find()) {
            String key = m.group(1);
            String resolved = resolve(i18n, key);

            // Check if this placeholder is the sole content of a parent tag.
            // Look backwards for ">" and forwards for "</" — if nothing but
            // whitespace separates us from both, inject data-i18n on the parent.
            boolean isSoleContent = isSoleContentOfParent(html, m.start(), m.end());

            if (isSoleContent) {
                // Inject data-i18n into the preceding opening tag
                int tagClose = html.lastIndexOf('>', m.start());
                if (tagClose >= lastEnd) {
                    // Append everything before the ">" of the parent tag
                    result.append(html, lastEnd, tagClose);
                    result.append(" data-i18n=\"").append(escapeHtmlAttr(key)).append("\"");
                    result.append(html, tagClose, m.start());
                    result.append(escapeHtml(resolved));
                    lastEnd = m.end();
                    continue;
                }
            }

            // Mixed content or can't determine parent — wrap in <span>
            result.append(html, lastEnd, m.start());
            result.append("<span data-i18n=\"").append(escapeHtmlAttr(key)).append("\">")
                  .append(escapeHtml(resolved)).append("</span>");
            lastEnd = m.end();
        }
        result.append(html, lastEnd, html.length());
        return result.toString();
    }

    /**
     * Checks whether the placeholder at the given position is the sole
     * content of its immediate parent element (nothing but optional
     * whitespace between the parent's {@code >} and {@code <}).
     *
     * @param html  the full HTML string
     * @param start the start index of the placeholder
     * @param end   the end index of the placeholder
     * @return {@code true} if the placeholder is the only content
     */
    private static boolean isSoleContentOfParent(String html, int start, int end) {
        // Look backwards from placeholder start for ">"
        int i = start - 1;
        while (i >= 0 && Character.isWhitespace(html.charAt(i))) {
            i--;
        }
        if (i < 0 || html.charAt(i) != '>') {
            return false;
        }
        // Make sure the preceding ">" belongs to an opening tag, not a closing tag
        int tagStart = html.lastIndexOf('<', i);
        if (tagStart < 0 || tagStart >= i) {
            return false;
        }
        if (tagStart + 1 < html.length() && html.charAt(tagStart + 1) == '/') {
            return false;
        }

        // Look forwards from placeholder end for the closing tag "</"
        int j = end;
        while (j < html.length() && Character.isWhitespace(html.charAt(j))) {
            j++;
        }
        // Must be a closing tag — if it's an opening or self-closing tag
        // (e.g., <br/>, <span>), the placeholder is mixed content
        return j + 1 < html.length() && html.charAt(j) == '<' && html.charAt(j + 1) == '/';
    }

    /**
     * Resolves a translation key using the provided {@link I18n} instance.
     * Returns the raw key if {@code i18n} is {@code null} or the key is missing.
     *
     * @param i18n the i18n instance, or {@code null}
     * @param key  the translation key
     * @return the resolved value, or the raw key as fallback
     */
    private static String resolve(I18n i18n, String key) {
        if (i18n == null) {
            return key;
        }
        return i18n.get(key);
    }

    /**
     * Escapes a string for safe inclusion in HTML text content.
     *
     * @param s the string to escape
     * @return the HTML-escaped string
     */
    static String escapeHtml(String s) {
        if (s == null) {
            return "";
        }
        if (s.isEmpty()) {
            return s;
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Escapes a string for safe inclusion in an HTML attribute value.
     * Same as {@link #escapeHtml} — both contexts need the same escaping.
     *
     * @param s the string to escape
     * @return the escaped string
     */
    static String escapeHtmlAttr(String s) {
        return escapeHtml(s);
    }
}
