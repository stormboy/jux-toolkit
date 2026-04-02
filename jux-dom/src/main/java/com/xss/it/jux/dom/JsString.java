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

import java.util.Objects;

/**
 * Safe JavaScript string quoting and escaping utilities.
 *
 * <p>All user content interpolated into JS expressions must pass through
 * {@link #quote(String)} to prevent injection attacks. The {@link #escape(String)}
 * method performs the same escaping but without wrapping in quotes.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
final class JsString {

    /**
     * Private constructor to prevent instantiation.
     */
    private JsString() {}

    /**
     * Wraps a string in single quotes with proper escaping for safe JS interpolation.
     *
     * <p>Escapes the following characters:</p>
     * <ul>
     *   <li>{@code '} (single quote)</li>
     *   <li>{@code \} (backslash)</li>
     *   <li>Newlines ({@code \n})</li>
     *   <li>Carriage returns ({@code \r})</li>
     *   <li>Tabs ({@code \t})</li>
     *   <li>{@code </script>} tag (prevents script injection)</li>
     *   <li>Unicode line separator (U+2028)</li>
     *   <li>Unicode paragraph separator (U+2029)</li>
     * </ul>
     *
     * @param s the string to quote; must not be {@code null}
     * @return the quoted and escaped string wrapped in single quotes
     * @throws NullPointerException if {@code s} is {@code null}
     */
    static String quote(String s) {
        Objects.requireNonNull(s, "JsString.quote: input must not be null");
        return "'" + escape(s) + "'";
    }

    /**
     * Escapes a string for safe JS interpolation without wrapping in quotes.
     *
     * <p>Handles the same set of special characters as {@link #quote(String)}
     * but does not add surrounding quote characters.</p>
     *
     * @param s the string to escape; must not be {@code null}
     * @return the escaped string without surrounding quotes
     * @throws NullPointerException if {@code s} is {@code null}
     */
    static String escape(String s) {
        Objects.requireNonNull(s, "JsString.escape: input must not be null");

        var sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\'' -> sb.append("\\'");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '<' -> {
                    // Prevent closing tag injection (</script>, </style>, etc.)
                    // by escaping all "</" sequences as "<\/"
                    if (i + 1 < s.length() && s.charAt(i + 1) == '/') {
                        sb.append("<\\/");
                        i++; // skip the '/'
                    } else {
                        sb.append(c);
                    }
                }
                case '\u2028' -> sb.append("\\u2028"); // Line separator
                case '\u2029' -> sb.append("\\u2029"); // Paragraph separator
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}
