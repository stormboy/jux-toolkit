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
 * Internationalization (i18n) support for the Jux toolkit.
 *
 * <p>Provides {@link xss.it.jux.core.i18n.I18n}, a singleton that manages
 * the current {@link java.util.Locale} and resolves translation keys from
 * standard Java {@link java.util.ResourceBundle} property files.</p>
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * // Configure at application startup
 * I18n.configure("messages", Locale.ENGLISH);
 *
 * // Resolve keys
 * String welcome = I18n.getInstance().get("welcome.message");
 * String greeting = I18n.getInstance().get("greeting", "Alice");
 *
 * // Observe locale changes
 * I18n.getInstance().localeProperty().addListener((obs, oldLoc, newLoc) -> {
 *     System.out.println("Locale changed: " + oldLoc + " -> " + newLoc);
 * });
 * }</pre>
 *
 * <h2>HTML Template Integration</h2>
 * <p>In HTML templates loaded by {@code @Component}, use the {@code %{key}}
 * placeholder syntax. The framework resolves these before injection:</p>
 * <pre>{@code
 * <p>%{welcome.message}</p>
 * <input placeholder="%{search.hint}"/>
 * }</pre>
 *
 * @see xss.it.jux.core.i18n.I18n
 */
package xss.it.jux.core.i18n;
