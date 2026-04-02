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
 * Context menu support — build and display native context menus.
 *
 * <p>This package provides a fluent API for constructing native platform
 * context menus and processing their events. Menus are built declaratively
 * via {@link xss.it.jux.ui.menu.ContextMenuBuilder} and produce
 * {@link xss.it.jux.ui.menu.ContextMenu} instances backed by native
 * OS menu resources.</p>
 *
 * <h3>Key types</h3>
 * <ul>
 *   <li>{@link xss.it.jux.ui.menu.MenuItem} — immutable descriptor for a single menu item</li>
 *   <li>{@link xss.it.jux.ui.menu.MenuEvent} — event fired when a menu item is activated</li>
 *   <li>{@link xss.it.jux.ui.menu.Menu} — base class wrapping a native menu handle</li>
 *   <li>{@link xss.it.jux.ui.menu.ContextMenu} — popup menu displayable at screen coordinates</li>
 *   <li>{@link xss.it.jux.ui.menu.ContextMenuBuilder} — fluent builder for context menus</li>
 *   <li>{@link xss.it.jux.ui.menu.ContextMenuRequest} — right-click context from the webview</li>
 * </ul>
 */
package xss.it.jux.ui.menu;
