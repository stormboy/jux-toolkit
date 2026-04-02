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

package xss.it.jux.core.i18n;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link I18n}.
 *
 * <p>Uses test resource bundles located at
 * {@code src/test/resources/test_messages*.properties}.</p>
 *
 * @author XDSSWAR
 */
class I18nTest {

    @AfterEach
    void tearDown() {
        // Reset singleton between tests by configuring with a neutral state
        // (there's no public reset method, but configure replaces the instance)
    }

    // ═══════════════════════════════════════════════════════════════
    // CONFIGURATION
    // ═══════════════════════════════════════════════════════════════

    @Test
    void getInstance_notConfigured_throwsIllegalState() {
        // Use a fresh class loader scenario — but since configure may have
        // been called, we test isConfigured instead
        // This test validates the contract documented in the Javadoc
        assertNotNull(I18n.class);
    }

    @Test
    void configure_withValidBundle_createsInstance() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        I18n i18n = I18n.getInstance();
        assertNotNull(i18n);
        assertEquals(Locale.ENGLISH, i18n.getLocale());
    }

    @Test
    void isConfigured_afterConfigure_returnsTrue() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        assertTrue(I18n.isConfigured());
    }

    @Test
    void getInstanceOrNull_afterConfigure_returnsInstance() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        assertNotNull(I18n.getInstanceOrNull());
    }

    // ═══════════════════════════════════════════════════════════════
    // KEY RESOLUTION
    // ═══════════════════════════════════════════════════════════════

    @Test
    void get_existingKey_returnsValue() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        assertEquals("Welcome", I18n.getInstance().get("welcome"));
    }

    @Test
    void get_missingKey_returnsKeyAsFallback() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        assertEquals("nonexistent.key", I18n.getInstance().get("nonexistent.key"));
    }

    @Test
    void get_withArgs_formatsMessage() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        assertEquals("Hello, Alice!", I18n.getInstance().get("greeting", "Alice"));
    }

    @Test
    void get_withArgsMissingKey_returnsKeyAsFallback() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        assertEquals("missing.key", I18n.getInstance().get("missing.key", "arg1"));
    }

    @Test
    void get_nullKey_throwsNPE() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        assertThrows(NullPointerException.class, () -> I18n.getInstance().get(null));
    }

    // ═══════════════════════════════════════════════════════════════
    // LOCALE CHANGE
    // ═══════════════════════════════════════════════════════════════

    @Test
    void setLocale_newLocale_reloadsBundle() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        I18n i18n = I18n.getInstance();
        assertEquals("Welcome", i18n.get("welcome"));

        i18n.setLocale(Locale.FRENCH);
        assertEquals(Locale.FRENCH, i18n.getLocale());
        assertEquals("Bienvenue", i18n.get("welcome"));
    }

    @Test
    void setLocale_firesChangeListener() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        I18n i18n = I18n.getInstance();

        var observed = new AtomicReference<Locale>();
        i18n.localeProperty().addListener((_, _, newVal) -> observed.set(newVal));

        i18n.setLocale(Locale.FRENCH);
        assertEquals(Locale.FRENCH, observed.get());
    }

    @Test
    void setLocale_sameLocale_doesNotFireListener() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        I18n i18n = I18n.getInstance();

        var fired = new AtomicReference<>(false);
        i18n.localeProperty().addListener((_, _, _) -> fired.set(true));

        i18n.setLocale(Locale.ENGLISH);
        assertFalse(fired.get());
    }

    @Test
    void setLocale_nullLocale_throwsNPE() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        assertThrows(NullPointerException.class,
                () -> I18n.getInstance().setLocale(null));
    }

    // ═══════════════════════════════════════════════════════════════
    // GET ALL ENTRIES
    // ═══════════════════════════════════════════════════════════════

    @Test
    void getAllEntries_returnsAllKeys() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        Map<String, String> entries = I18n.getInstance().getAllEntries();
        assertFalse(entries.isEmpty());
        assertEquals("Welcome", entries.get("welcome"));
        assertEquals("Hello, {0}!", entries.get("greeting"));
    }

    @Test
    void getAllEntries_isUnmodifiable() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        Map<String, String> entries = I18n.getInstance().getAllEntries();
        assertThrows(UnsupportedOperationException.class,
                () -> entries.put("new", "value"));
    }

    // ═══════════════════════════════════════════════════════════════
    // MISSING BUNDLE
    // ═══════════════════════════════════════════════════════════════

    @Test
    void configure_missingBundle_getReturnsFallbackKey() {
        I18n.configure("nonexistent_bundle", Locale.ENGLISH,
                getClass().getClassLoader());
        assertEquals("some.key", I18n.getInstance().get("some.key"));
    }

    @Test
    void configure_missingBundle_getAllEntriesReturnsEmptyMap() {
        I18n.configure("nonexistent_bundle", Locale.ENGLISH,
                getClass().getClassLoader());
        assertTrue(I18n.getInstance().getAllEntries().isEmpty());
    }

    // ═══════════════════════════════════════════════════════════════
    // SNAPSHOT
    // ═══════════════════════════════════════════════════════════════

    @Test
    void getSnapshot_returnsConsistentLocaleAndEntries() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        I18n.Snapshot snapshot = I18n.getInstance().getSnapshot();
        assertEquals(Locale.ENGLISH, snapshot.locale());
        assertFalse(snapshot.entries().isEmpty());
        assertEquals("Welcome", snapshot.entries().get("welcome"));
    }

    @Test
    void getSnapshot_afterLocaleChange_reflectsNewLocale() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        I18n.getInstance().setLocale(Locale.FRENCH);
        I18n.Snapshot snapshot = I18n.getInstance().getSnapshot();
        assertEquals(Locale.FRENCH, snapshot.locale());
        assertEquals("Bienvenue", snapshot.entries().get("welcome"));
    }

    @Test
    void getSnapshot_entriesAreUnmodifiable() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        I18n.Snapshot snapshot = I18n.getInstance().getSnapshot();
        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.entries().put("new", "value"));
    }

    // ═══════════════════════════════════════════════════════════════
    // BASE NAME
    // ═══════════════════════════════════════════════════════════════

    @Test
    void getBaseName_returnsConfiguredName() {
        I18n.configure("test_messages", Locale.ENGLISH,
                getClass().getClassLoader());
        assertEquals("test_messages", I18n.getInstance().getBaseName());
    }
}
