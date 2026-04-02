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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link JsLiteral} — JavaScript string escaping and expression building.
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
class JsLiteralTest {

    // ── escape() ──────────────────────────────────────────────────

    @Test
    void escape_plainString_unchanged() {
        assertEquals("hello", JsLiteral.escape("hello"));
    }

    @Test
    void escape_singleQuote_escaped() {
        assertEquals("it\\'s", JsLiteral.escape("it's"));
    }

    @Test
    void escape_backslash_escaped() {
        assertEquals("a\\\\b", JsLiteral.escape("a\\b"));
    }

    @Test
    void escape_newline_escaped() {
        assertEquals("line1\\nline2", JsLiteral.escape("line1\nline2"));
    }

    @Test
    void escape_carriageReturn_escaped() {
        assertEquals("a\\rb", JsLiteral.escape("a\rb"));
    }

    @Test
    void escape_tab_escaped() {
        assertEquals("a\\tb", JsLiteral.escape("a\tb"));
    }

    @Test
    void escape_scriptTag_escaped() {
        assertEquals("x<\\/script>y", JsLiteral.escape("x</script>y"));
    }

    @Test
    void escape_scriptTagCaseInsensitive_escaped() {
        // The replacement is always lowercase "<\/script" regardless of input case
        assertEquals("x<\\/script>y", JsLiteral.escape("x</SCRIPT>y"));
    }

    @Test
    void escape_unicodeLineSeparator_escaped() {
        assertEquals("a\\u2028b", JsLiteral.escape("a\u2028b"));
    }

    @Test
    void escape_unicodeParagraphSeparator_escaped() {
        assertEquals("a\\u2029b", JsLiteral.escape("a\u2029b"));
    }

    @Test
    void escape_emptyString_returnsEmpty() {
        assertEquals("", JsLiteral.escape(""));
    }

    @Test
    void escape_null_throwsNpe() {
        assertThrows(NullPointerException.class, () -> JsLiteral.escape(null));
    }

    @Test
    void escape_multipleSpecialChars_allEscaped() {
        assertEquals("it\\'s a\\\\path\\nhere", JsLiteral.escape("it's a\\path\nhere"));
    }

    // ── quote() ───────────────────────────────────────────────────

    @Test
    void quote_simpleString_wrappedInQuotes() {
        assertEquals("'hello'", JsLiteral.quote("hello"));
    }

    @Test
    void quote_specialChars_escapedAndWrapped() {
        assertEquals("'it\\'s'", JsLiteral.quote("it's"));
    }

    @Test
    void quote_emptyString_emptyQuotes() {
        assertEquals("''", JsLiteral.quote(""));
    }

    @Test
    void quote_null_throwsNpe() {
        assertThrows(NullPointerException.class, () -> JsLiteral.quote(null));
    }

    // ── call() ────────────────────────────────────────────────────

    @Test
    void call_noArgs_emptyParens() {
        assertEquals("foo()", JsLiteral.call("foo"));
    }

    @Test
    void call_stringArg_quotedAndEscaped() {
        assertEquals("foo('bar')", JsLiteral.call("foo", "bar"));
    }

    @Test
    void call_stringArgWithQuote_escaped() {
        assertEquals("foo('it\\'s')", JsLiteral.call("foo", "it's"));
    }

    @Test
    void call_numericArg_verbatim() {
        assertEquals("foo(42)", JsLiteral.call("foo", 42));
    }

    @Test
    void call_booleanArg_verbatim() {
        assertEquals("foo(true)", JsLiteral.call("foo", true));
    }

    @Test
    void call_nullArg_literalNull() {
        assertEquals("foo(null)", JsLiteral.call("foo", (Object) null));
    }

    @Test
    void call_multipleArgs_commaSeparated() {
        assertEquals("f('a',42,true)", JsLiteral.call("f", "a", 42, true));
    }

    @Test
    void call_mixedStringAndNonString_correctFormatting() {
        assertEquals("window.__jux._dispatchMessage('user:login',{\"name\":\"John\"})",
                JsLiteral.call("window.__jux._dispatchMessage",
                        "user:login",
                        xss.it.jux.base.json.Json.object().add("name", "John")));
    }

    @Test
    void call_nullFunction_throwsNpe() {
        assertThrows(NullPointerException.class, () -> JsLiteral.call(null));
    }

    // ── iife() ────────────────────────────────────────────────────

    @Test
    void iife_singleStatement_wrapsInIife() {
        assertEquals("(function(){var x=1;})()", JsLiteral.iife("var x=1"));
    }

    @Test
    void iife_multipleStatements_semicolonSeparated() {
        assertEquals("(function(){var x=1;console.log(x);})()",
                JsLiteral.iife("var x=1", "console.log(x)"));
    }

    @Test
    void iife_noStatements_emptyIife() {
        assertEquals("(function(){})()", JsLiteral.iife());
    }
}
