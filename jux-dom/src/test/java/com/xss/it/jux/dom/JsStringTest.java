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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link JsString}.
 */
class JsStringTest {

    @Test
    void escape_simpleString_noChange() {
        assertEquals("hello", JsString.escape("hello"));
    }

    @Test
    void escape_singleQuotes_escaped() {
        assertEquals("it\\'s", JsString.escape("it's"));
    }

    @Test
    void escape_backslash_escaped() {
        assertEquals("a\\\\b", JsString.escape("a\\b"));
    }

    @Test
    void escape_newlines_escaped() {
        assertEquals("line1\\nline2", JsString.escape("line1\nline2"));
    }

    @Test
    void escape_carriageReturn_escaped() {
        assertEquals("line1\\rline2", JsString.escape("line1\rline2"));
    }

    @Test
    void escape_tab_escaped() {
        assertEquals("col1\\tcol2", JsString.escape("col1\tcol2"));
    }

    @Test
    void quote_wrapsInSingleQuotes() {
        String result = JsString.quote("hello");

        assertEquals("'hello'", result);
    }

    @Test
    void quote_escapesInternal() {
        String result = JsString.quote("it's");

        assertEquals("'it\\'s'", result);
    }

    // ── </script> injection prevention ──

    @Test
    void escape_scriptCloseTag_escapesForwardSlash() {
        String result = JsString.escape("</script>");

        assertEquals("<\\/script>", result);
    }

    @Test
    void escape_scriptCloseTagMixedCase_escapesForwardSlash() {
        String result = JsString.escape("</Script>");

        // All "</" sequences are escaped, preserving original casing after the slash
        assertEquals("<\\/Script>", result);
    }

    @Test
    void escape_scriptCloseTagInMiddle_onlyEscapesTag() {
        String result = JsString.escape("before</script>after");

        assertEquals("before<\\/script>after", result);
    }

    @Test
    void escape_scriptCloseTagWithoutClosingBracket_escapesForwardSlash() {
        // Even without '>' the </script prefix is dangerous and should be escaped
        String result = JsString.escape("</script");

        assertEquals("<\\/script", result);
    }

    @Test
    void escape_lessThanNotScript_preserved() {
        assertEquals("<div>", JsString.escape("<div>"));
    }

    @Test
    void escape_lessThanAtEnd_preserved() {
        assertEquals("x<", JsString.escape("x<"));
    }

    // ── Unicode line/paragraph separators ──

    @Test
    void escape_unicodeLineSeparator_escaped() {
        assertEquals("\\u2028", JsString.escape("\u2028"));
    }

    @Test
    void escape_unicodeParagraphSeparator_escaped() {
        assertEquals("\\u2029", JsString.escape("\u2029"));
    }

    // ── Null safety ──

    @Test
    void escape_null_throwsNPE() {
        assertThrows(NullPointerException.class, () -> JsString.escape(null));
    }

    @Test
    void quote_null_throwsNPE() {
        assertThrows(NullPointerException.class, () -> JsString.quote(null));
    }

    // ── Empty string ──

    @Test
    void escape_emptyString_returnsEmpty() {
        assertEquals("", JsString.escape(""));
    }

    @Test
    void quote_emptyString_returnsEmptyQuoted() {
        assertEquals("''", JsString.quote(""));
    }

    // ── Combined special characters ──

    @Test
    void escape_multipleSpecialChars_allEscaped() {
        String input = "line1\nline2\ttab\r\nquote'slash\\";
        String result = JsString.escape(input);

        assertEquals("line1\\nline2\\ttab\\r\\nquote\\'slash\\\\", result);
    }

    @Test
    void quote_multipleSpecialChars_wrappedAndEscaped() {
        String result = JsString.quote("it's a\nnew line");

        assertEquals("'it\\'s a\\nnew line'", result);
    }
}
