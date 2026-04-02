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
 * Plugin system for extending Jux applications.
 *
 * <p>This package provides the {@link xss.it.jux.ui.plugin.Plugin} interface
 * that allows third-party code to hook into the Jux application lifecycle.
 * Plugins receive load/unload callbacks and can handle IPC commands routed
 * to them by name.</p>
 *
 * <p>Plugins are registered with the {@link xss.it.jux.ui.Application} and
 * participate in its lifecycle. Each plugin has a unique name used for
 * command routing and identification.</p>
 *
 * @since 1.0
 */
package xss.it.jux.ui.plugin;
