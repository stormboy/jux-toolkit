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
 * Internal POJO databinding layer powered by Jackson Databind.
 *
 * <p>This package wraps a pre-configured Jackson {@code ObjectMapper} and provides
 * bridge utilities that convert between Java objects and the jux-base
 * {@link xss.it.jux.base.json.JsonValue} tree. All Jackson types are confined
 * to this package — no Jackson imports appear in any public API.</p>
 *
 * <p><strong>Not exported.</strong> This package is internal to {@code jux-ui}.</p>
 *
 * @see com.xss.it.jux.ui.databind.JuxObjectMapper
 * @see com.xss.it.jux.ui.databind.Databind
 */
package com.xss.it.jux.ui.databind;
