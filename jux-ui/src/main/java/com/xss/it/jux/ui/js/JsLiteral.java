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

package com.xss.it.jux.ui.js;

import java.util.Objects;

/**
 * Safe JavaScript string literal escaping and quoting utilities.
 *
 * <p>All user-supplied text that is interpolated into JavaScript code
 * evaluated via the webview must pass through {@link #escape(String)}
 * or {@link #quote(String)} to prevent injection attacks and syntax
 * errors.</p>
 *
 * <p>This class mirrors the escaping logic of {@code com.xss.it.jux.dom.JsString}
 * but lives in the {@code jux-ui} module for use by {@code Window} and other
 * UI-layer classes that build JavaScript expressions.</p>
 *
 * <p>The following characters are escaped:</p>
 * <ul>
 *   <li>{@code '} (single quote) → {@code \'}</li>
 *   <li>{@code \} (backslash) → {@code \\}</li>
 *   <li>Newline → {@code \n}</li>
 *   <li>Carriage return → {@code \r}</li>
 *   <li>Tab → {@code \t}</li>
 *   <li>{@code </script>} tag → {@code <\/script>} (prevents injection)</li>
 *   <li>Unicode line separator (U+2028) → {@code \u2028}</li>
 *   <li>Unicode paragraph separator (U+2029) → {@code \u2029}</li>
 * </ul>
 *
 * <p>This class is internal to the {@code jux-ui} module and must not be
 * exposed in the public API.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
public final class JsLiteral {

    /** Private constructor to prevent instantiation. */
    private JsLiteral() {}

    /**
     * Escapes a string for safe embedding inside a JavaScript string literal.
     *
     * <p>Does <strong>not</strong> add surrounding quotes — use {@link #quote(String)}
     * if you need a complete JS string literal.</p>
     *
     * @param s the string to escape; must not be {@code null}
     * @return the escaped string (without quotes)
     * @throws NullPointerException if {@code s} is {@code null}
     */
    public static String escape(String s) {
        Objects.requireNonNull(s, "s");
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
                    // Prevent </script> injection in inline scripts
                    if (i + 7 < s.length()
                            && s.substring(i, i + 8).equalsIgnoreCase("</script")) {
                        sb.append("<\\/script");
                        i += 7;
                    } else {
                        sb.append(c);
                    }
                }
                case '\u2028' -> sb.append("\\u2028");
                case '\u2029' -> sb.append("\\u2029");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Wraps a string in single quotes with proper escaping for safe JS interpolation.
     *
     * <p>Example: {@code quote("it's")} → {@code 'it\'s'}</p>
     *
     * @param s the string to quote; must not be {@code null}
     * @return the quoted and escaped string wrapped in single quotes
     * @throws NullPointerException if {@code s} is {@code null}
     */
    public static String quote(String s) {
        return "'" + escape(s) + "'";
    }

    /**
     * Builds a safe JavaScript function call expression.
     *
     * <p>String arguments are escaped and single-quoted. Non-string arguments
     * (numbers, booleans, pre-built JSON) are interpolated verbatim.</p>
     *
     * <h3>Example</h3>
     * <pre>{@code
     * // Returns: window.__jux._dispatchMessage('user:login',{"name":"John"})
     * JsLiteral.call("window.__jux._dispatchMessage",
     *     "user:login",                    // String → escaped + quoted
     *     Json.object().add("name","John") // JsonValue → verbatim toString()
     * );
     * }</pre>
     *
     * @param function the function name or expression (e.g. {@code "window.__jux.emit"})
     * @param args     the arguments — {@link String} args are escaped/quoted,
     *                 all other types are converted via {@code toString()} verbatim
     * @return the complete JS function call expression
     * @throws NullPointerException if {@code function} is {@code null}
     */
    public static String call(String function, Object... args) {
        Objects.requireNonNull(function, "function");
        var sb = new StringBuilder(function);
        sb.append('(');
        for (int i = 0; i < args.length; i++) {
            if (i > 0) sb.append(',');
            Object arg = args[i];
            if (arg instanceof String s) {
                sb.append(quote(s));
            } else if (arg == null) {
                sb.append("null");
            } else {
                sb.append(arg);
            }
        }
        sb.append(')');
        return sb.toString();
    }

    /**
     * Wraps one or more JavaScript statements in an immediately-invoked function
     * expression (IIFE) for safe isolated execution.
     *
     * <p>Example: {@code iife("var x=1", "console.log(x)")} →
     * {@code (function(){var x=1;console.log(x);})()}</p>
     *
     * @param statements the JS statements to wrap
     * @return the IIFE expression
     */
    public static String iife(String... statements) {
        var sb = new StringBuilder("(function(){");
        for (String stmt : statements) {
            sb.append(stmt).append(';');
        }
        sb.append("})()");
        return sb.toString();
    }
}
