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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link I18nProcessor}.
 *
 * @author XDSSWAR
 */
class I18nProcessorTest {

    @BeforeEach
    void setUp() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
    }

    // ═══════════════════════════════════════════════════════════════
    // BASIC PLACEHOLDER REPLACEMENT
    // ═══════════════════════════════════════════════════════════════

    @Test
    void process_noPlaceholders_returnsUnchanged() {
        String html = "<p>Hello world</p>";
        assertEquals(html, I18nProcessor.process(html, I18n.getInstance()));
    }

    @Test
    void process_singleTextPlaceholder_resolvesValue() {
        String html = "<p>%{welcome}</p>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("Welcome"));
        assertTrue(result.contains("data-i18n=\"welcome\""));
    }

    @Test
    void process_missingKey_fallsBackToKey() {
        String html = "<p>%{nonexistent.key}</p>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("nonexistent.key"));
        assertTrue(result.contains("data-i18n=\"nonexistent.key\""));
    }

    @Test
    void process_nullI18n_usesKeyAsFallback() {
        String html = "<p>%{welcome}</p>";
        String result = I18nProcessor.process(html, null);
        assertTrue(result.contains("welcome"));
        assertTrue(result.contains("data-i18n=\"welcome\""));
    }

    // ═══════════════════════════════════════════════════════════════
    // ATTRIBUTE PLACEHOLDERS
    // ═══════════════════════════════════════════════════════════════

    @Test
    void process_attributePlaceholder_resolvesAndMarks() {
        String html = "<input placeholder=\"%{search.hint}\">";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("data-i18n-placeholder=\"search.hint\""));
        assertTrue(result.contains("placeholder=\"Search...\""));
    }

    @Test
    void process_singleQuotedAttribute_resolvesAndMarks() {
        String html = "<input placeholder='%{search.hint}'>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("data-i18n-placeholder=\"search.hint\""));
        assertTrue(result.contains("placeholder=\"Search...\""));
    }

    @Test
    void process_titleAttribute_resolvesAndMarks() {
        String html = "<div title=\"%{app.title}\">Content</div>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("data-i18n-title=\"app.title\""));
        assertTrue(result.contains("title=\"My Application\""));
    }

    // ═══════════════════════════════════════════════════════════════
    // MULTIPLE PLACEHOLDERS
    // ═══════════════════════════════════════════════════════════════

    @Test
    void process_multiplePlaceholders_allResolved() {
        String html = "<h1>%{welcome}</h1><button>%{button.save}</button>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("Welcome"));
        assertTrue(result.contains("Save"));
    }

    @Test
    void process_mixedAttributeAndText_bothResolved() {
        String html = "<input placeholder=\"%{search.hint}\"><p>%{welcome}</p>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("Search..."));
        assertTrue(result.contains("Welcome"));
    }

    // ═══════════════════════════════════════════════════════════════
    // HTML ESCAPING
    // ═══════════════════════════════════════════════════════════════

    @Test
    void escapeHtml_specialChars_allEscaped() {
        assertEquals("&amp;&lt;&gt;&quot;&#39;",
                I18nProcessor.escapeHtml("&<>\"'"));
    }

    @Test
    void escapeHtml_normalText_unchanged() {
        assertEquals("Hello world", I18nProcessor.escapeHtml("Hello world"));
    }

    @Test
    void escapeHtml_emptyString_returnsEmpty() {
        assertEquals("", I18nProcessor.escapeHtml(""));
    }

    @Test
    void escapeHtml_null_returnsEmptyString_compat() {
        assertEquals("", I18nProcessor.escapeHtml(null));
    }

    // ═══════════════════════════════════════════════════════════════
    // EDGE CASES
    // ═══════════════════════════════════════════════════════════════

    @Test
    void process_nullHtml_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> I18nProcessor.process(null, I18n.getInstance()));
    }

    @Test
    void process_emptyHtml_returnsEmpty() {
        assertEquals("", I18nProcessor.process("", I18n.getInstance()));
    }

    @Test
    void process_placeholderWithDots_resolves() {
        String html = "<p>%{app.title}</p>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("My Application"));
    }

    @Test
    void process_placeholderWithHyphens_resolves() {
        String html = "<p>%{some-key}</p>";
        // Key doesn't exist — should fall back to key name
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("some-key"));
    }

    @Test
    void process_placeholderInMixedContent_wrapsInSpan() {
        String html = "<p>Hello %{welcome} world</p>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("<span data-i18n=\"welcome\">Welcome</span>"));
    }

    @Test
    void process_multipleAttributesOnOneTag_allResolved() {
        String html = "<input placeholder=\"%{search.hint}\" title=\"%{app.title}\">";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("data-i18n-placeholder=\"search.hint\""));
        assertTrue(result.contains("data-i18n-title=\"app.title\""));
        assertTrue(result.contains("placeholder=\"Search...\""));
        assertTrue(result.contains("title=\"My Application\""));
    }

    // ═══════════════════════════════════════════════════════════════
    // LOCALE SWITCH
    // ═══════════════════════════════════════════════════════════════

    @Test
    void process_afterLocaleChange_usesNewTranslations() {
        String html = "<p>%{welcome}</p>";

        String enResult = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(enResult.contains("Welcome"));

        I18n.getInstance().setLocale(Locale.FRENCH);

        String frResult = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(frResult.contains("Bienvenue"));
    }

    // ═══════════════════════════════════════════════════════════════
    // SOLE CONTENT EDGE CASES
    // ═══════════════════════════════════════════════════════════════

    @Test
    void process_placeholderWithSiblingElement_wrapsInSpan() {
        // <br/> is a sibling — placeholder is NOT sole content
        String html = "<p>%{welcome}<br/></p>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("<span data-i18n=\"welcome\">"),
                "Should wrap in <span> when sibling elements exist, got: " + result);
    }

    @Test
    void process_placeholderWithSiblingSpan_wrapsInSpan() {
        String html = "<div>%{welcome}<span>extra</span></div>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("<span data-i18n=\"welcome\">"),
                "Should wrap in <span> when sibling elements exist, got: " + result);
    }

    @Test
    void process_placeholderAsSoleContent_injectsOnParent() {
        String html = "<p>%{welcome}</p>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("data-i18n=\"welcome\""));
        assertFalse(result.contains("<span data-i18n"),
                "Should NOT wrap in <span> when sole content, got: " + result);
    }

    // ═══════════════════════════════════════════════════════════════
    // SCRIPT/STYLE BLOCK PROTECTION
    // ═══════════════════════════════════════════════════════════════

    @Test
    void process_placeholderInsideScript_notProcessed() {
        String html = "<script>var x = '%{welcome}';</script><p>%{welcome}</p>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        // The script content should be untouched
        assertTrue(result.contains("var x = '%{welcome}'"),
                "Script content should not be processed, got: " + result);
        // But the <p> placeholder should be processed
        assertTrue(result.contains("Welcome"));
    }

    @Test
    void process_placeholderInsideStyle_notProcessed() {
        String html = "<style>.%{welcome} { color: red; }</style><p>%{welcome}</p>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains(".%{welcome}"),
                "Style content should not be processed, got: " + result);
        assertTrue(result.contains("Welcome"));
    }

    @Test
    void process_placeholderInsideComment_notProcessed() {
        String html = "<!-- %{welcome} --><p>%{welcome}</p>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        assertTrue(result.contains("<!-- %{welcome} -->"),
                "Comment content should not be processed, got: " + result);
        assertTrue(result.contains("Welcome"));
    }

    // ═══════════════════════════════════════════════════════════════
    // ESCAPE HTML NULL SAFETY
    // ═══════════════════════════════════════════════════════════════

    @Test
    void escapeHtml_null_returnsEmptyString() {
        assertEquals("", I18nProcessor.escapeHtml(null));
    }

    // ═══════════════════════════════════════════════════════════════
    // SENTINEL COLLISION
    // ═══════════════════════════════════════════════════════════════

    @Test
    void process_keyResemblingBlockSentinel_doesNotCollide() {
        // Key name looks like a sentinel but lacks the \u0000 prefix
        String html = "<p>%{JUX_BLOCK_0}</p>";
        String result = I18nProcessor.process(html, I18n.getInstance());
        // Should be treated as a normal key (missing → fallback to key name)
        assertTrue(result.contains("JUX_BLOCK_0"),
                "Sentinel-like key should be processed normally, got: " + result);
    }
}
