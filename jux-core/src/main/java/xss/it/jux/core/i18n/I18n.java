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

// @author XDSSWAR
// Created on 04/01/2026
// Project: jux-toolkit
package xss.it.jux.core.i18n;

import xss.it.jux.base.property.ReadOnlyObjectProperty;
import xss.it.jux.base.property.ReadOnlyObjectWrapper;

import java.text.MessageFormat;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Application-wide internationalization (i18n) singleton.
 *
 * <p>Manages the current {@link Locale} and resolves translation keys from
 * standard Java {@link ResourceBundle} property files. The locale is exposed
 * as an observable property so that UI components can react to language
 * changes in real time.</p>
 *
 * <h2>Setup</h2>
 * <pre>{@code
 * // In Application.init():
 * I18n.configure("messages", Locale.ENGLISH);
 * }</pre>
 *
 * <p>This loads {@code messages_en.properties} from the classpath. When the
 * locale is changed later, the bundle is automatically reloaded.</p>
 *
 * <h2>Key Resolution</h2>
 * <ul>
 *   <li>{@link #get(String)} — returns the translated string, or the raw key
 *       if missing (never throws).</li>
 *   <li>{@link #get(String, Object...)} — resolves with {@link MessageFormat}
 *       parameters. Falls back to the raw key on any error.</li>
 * </ul>
 *
 * <h2>Thread Safety</h2>
 * <p>All public methods are thread-safe. Bundle reloads are protected by a
 * read-write lock so concurrent reads do not block each other.</p>
 *
 * @author XDSSWAR
 * @see ResourceBundle
 * @see MessageFormat
 */
public final class I18n {

    /** Logger for missing key warnings during development. */
    private static final System.Logger LOGGER = System.getLogger(I18n.class.getName());

    /** The singleton instance, lazily created by {@link #configure}. */
    private static volatile I18n instance;

    /** The base name passed to {@link ResourceBundle#getBundle}. */
    private final String baseName;

    /**
     * The observable locale property. Changes trigger a bundle reload and
     * notify all listeners so the UI can update. Uses {@link ReadOnlyObjectWrapper}
     * so the public API exposes only a read-only view.
     */
    private final ReadOnlyObjectWrapper<Locale> locale;

    /** The currently loaded resource bundle. Guarded by {@link #lock}. */
    private volatile ResourceBundle bundle;

    /**
     * Read-write lock protecting {@link #bundle} during reloads. Readers
     * (key lookups) acquire the read lock; the locale-change listener
     * acquires the write lock to swap the bundle atomically.
     */
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    /**
     * The optional {@link ClassLoader} used to load resource bundles.
     * If {@code null}, the default class loader resolution is used.
     */
    private final ClassLoader classLoader;

    /**
     * Private constructor — use {@link #configure} to create the singleton.
     *
     * @param baseName    the base name for {@link ResourceBundle#getBundle}
     * @param locale      the initial locale
     * @param classLoader the class loader to use, or {@code null} for default
     */
    private I18n(String baseName, Locale locale, ClassLoader classLoader) {
        this.baseName = Objects.requireNonNull(baseName, "baseName");
        this.classLoader = classLoader;
        Objects.requireNonNull(locale, "locale");

        this.locale = new ReadOnlyObjectWrapper<>(this, "locale", locale);
        this.bundle = loadBundle(locale);

        // Re-load the bundle whenever the locale changes
        this.locale.addListener((_, _, newLocale) -> reloadBundle(newLocale));
    }

    // ═══════════════════════════════════════════════════════════════
    // CONFIGURATION
    // ═══════════════════════════════════════════════════════════════

    /**
     * Configures the global {@code I18n} singleton with the given base name
     * and initial locale. Must be called once during application startup,
     * typically in {@code Application.init()}.
     *
     * <p>If called more than once, the existing instance is replaced. Note that
     * listeners registered on the previous instance's {@link #localeProperty()}
     * will no longer fire. Call this method only once, in {@code Application.init()},
     * before any listeners are registered by the framework.</p>
     *
     * @param baseName the base name for {@link ResourceBundle#getBundle}
     *                 (e.g. {@code "messages"} loads {@code messages_en.properties})
     * @param locale   the initial locale; must not be {@code null}
     * @throws NullPointerException if any argument is {@code null}
     */
    public static void configure(String baseName, Locale locale) {
        configure(baseName, locale, null);
    }

    /**
     * Configures the global {@code I18n} singleton with a custom class loader.
     *
     * @param baseName    the base name for {@link ResourceBundle#getBundle}
     * @param locale      the initial locale; must not be {@code null}
     * @param classLoader the class loader to use for bundle loading, or
     *                    {@code null} to use the default resolution
     * @throws NullPointerException if {@code baseName} or {@code locale} is {@code null}
     */
    public static void configure(String baseName, Locale locale, ClassLoader classLoader) {
        instance = new I18n(baseName, locale, classLoader);
    }

    /**
     * Returns the global {@code I18n} singleton.
     *
     * @return the singleton instance
     * @throws IllegalStateException if {@link #configure} has not been called
     */
    public static I18n getInstance() {
        I18n i = instance;
        if (i == null) {
            throw new IllegalStateException(
                    "I18n not configured — call I18n.configure(baseName, locale) "
                    + "in Application.init() before using translations");
        }
        return i;
    }

    /**
     * Returns the global {@code I18n} singleton, or {@code null} if not yet
     * configured. Useful for framework internals that need to check whether
     * i18n is enabled without throwing.
     *
     * @return the singleton instance, or {@code null}
     */
    public static I18n getInstanceOrNull() {
        return instance;
    }

    /**
     * Returns whether the {@code I18n} singleton has been configured.
     *
     * @return {@code true} if {@link #configure} has been called
     */
    public static boolean isConfigured() {
        return instance != null;
    }

    // ═══════════════════════════════════════════════════════════════
    // LOCALE
    // ═══════════════════════════════════════════════════════════════

    /**
     * Returns the observable locale property. Add a {@link
     * xss.it.jux.base.property.ChangeListener ChangeListener} to react
     * to locale changes.
     *
     * @return the read-only locale property
     */
    public ReadOnlyObjectProperty<Locale> localeProperty() {
        return locale.getReadOnlyProperty();
    }

    /**
     * Returns the current locale.
     *
     * @return the current locale; never {@code null}
     */
    public Locale getLocale() {
        return locale.getValue();
    }

    /**
     * Changes the current locale. This triggers a bundle reload and fires
     * all change listeners on {@link #localeProperty()}.
     *
     * @param newLocale the new locale; must not be {@code null}
     * @throws NullPointerException if {@code newLocale} is {@code null}
     */
    public void setLocale(Locale newLocale) {
        Objects.requireNonNull(newLocale, "newLocale");
        locale.setValue(newLocale);
    }

    // ═══════════════════════════════════════════════════════════════
    // KEY RESOLUTION
    // ═══════════════════════════════════════════════════════════════

    /**
     * Resolves a translation key to its localized string.
     *
     * <p>If the key is not found in the current bundle, or if no bundle is
     * loaded, the raw key itself is returned. This method never throws.</p>
     *
     * @param key the translation key; must not be {@code null}
     * @return the localized string, or the raw key if not found
     * @throws NullPointerException if {@code key} is {@code null}
     */
    public String get(String key) {
        Objects.requireNonNull(key, "key");
        lock.readLock().lock();
        try {
            if (bundle == null) {
                return key;
            }
            return bundle.getString(key);
        } catch (MissingResourceException _) {
            LOGGER.log(System.Logger.Level.TRACE, "Missing i18n key: {0}", key);
            return key;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Resolves a translation key with {@link MessageFormat} parameters.
     *
     * <p>The resolved string is formatted using {@link MessageFormat#format}
     * with the provided arguments. If the key is missing or formatting fails,
     * the raw key is returned.</p>
     *
     * <p>Example bundle entry: {@code greeting=Hello, {0}! You have {1} messages.}</p>
     * <pre>{@code
     * i18n.get("greeting", "Alice", 5); // "Hello, Alice! You have 5 messages."
     * }</pre>
     *
     * @param key  the translation key; must not be {@code null}
     * @param args the format arguments
     * @return the formatted localized string, or the raw key on error
     * @throws NullPointerException if {@code key} is {@code null}
     */
    public String get(String key, Object... args) {
        Objects.requireNonNull(key, "key");
        lock.readLock().lock();
        try {
            if (bundle == null) {
                return key;
            }
            String pattern = bundle.getString(key);
            return MessageFormat.format(pattern, args);
        } catch (MissingResourceException | IllegalArgumentException _) {
            return key;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Returns all key-value entries from the current bundle as an
     * unmodifiable map. Used by the framework to push the full translation
     * set to the WebView for client-side lookups.
     *
     * <p>If no bundle is loaded, returns an empty map.</p>
     *
     * @return an unmodifiable map of all translation entries
     */
    public Map<String, String> getAllEntries() {
        lock.readLock().lock();
        try {
            return buildEntriesMap();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * An immutable snapshot of the current locale and all translation entries,
     * captured atomically under the read lock. Both values are from the same
     * point in time, so locale and entries are always consistent.
     *
     * @param locale  the locale at the time of capture; never {@code null}
     * @param entries all translation key-value pairs; unmodifiable, never {@code null}
     */
    public record Snapshot(Locale locale, Map<String, String> entries) {}

    /**
     * Returns an atomic snapshot of the current locale and all translation
     * entries. Both values are read under the same lock, guaranteeing
     * consistency even if a concurrent {@link #setLocale} is in progress.
     *
     * @return an immutable snapshot; never {@code null}
     */
    public Snapshot getSnapshot() {
        lock.readLock().lock();
        try {
            return new Snapshot(locale.getValue(), buildEntriesMap());
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Builds an unmodifiable map of all key-value entries from the current
     * bundle. Must be called while holding at least the read lock.
     *
     * @return an unmodifiable map, or an empty map if no bundle is loaded
     */
    private Map<String, String> buildEntriesMap() {
        if (bundle == null) {
            return Map.of();
        }
        Map<String, String> map = new LinkedHashMap<>();
        Enumeration<String> keys = bundle.getKeys();
        while (keys.hasMoreElements()) {
            String key = keys.nextElement();
            try {
                map.put(key, bundle.getString(key));
            } catch (MissingResourceException _) {
                // Skip broken entries
            }
        }
        return Collections.unmodifiableMap(map);
    }

    /**
     * Returns the base name used to load resource bundles.
     *
     * @return the base name (e.g. {@code "messages"})
     */
    public String getBaseName() {
        return baseName;
    }

    // ═══════════════════════════════════════════════════════════════
    // INTERNALS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Loads a resource bundle for the given locale.
     *
     * <p>{@link ResourceBundle#getBundle} already returns the correct bundle
     * for the requested locale, using its internal cache. We do not clear
     * the cache here — clearing is a JVM-global operation that would affect
     * other code using {@code ResourceBundle} in the same process.</p>
     *
     * @param loc the locale to load
     * @return the loaded bundle, or {@code null} if loading fails
     */
    private ResourceBundle loadBundle(Locale loc) {
        try {
            if (classLoader != null) {
                return ResourceBundle.getBundle(baseName, loc, classLoader);
            }
            return ResourceBundle.getBundle(baseName, loc);
        } catch (MissingResourceException _) {
            return null;
        }
    }

    /**
     * Reloads the bundle for the new locale under the write lock.
     *
     * @param newLocale the new locale
     */
    private void reloadBundle(Locale newLocale) {
        lock.writeLock().lock();
        try {
            bundle = loadBundle(newLocale);
        } finally {
            lock.writeLock().unlock();
        }
    }
}
