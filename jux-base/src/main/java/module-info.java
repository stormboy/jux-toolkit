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

module xss.it.jux.base {
    requires java.logging;

    exports xss.it.jux.base.property;
    exports xss.it.jux.base.collections;
    exports xss.it.jux.base.binding;
    exports xss.it.jux.base.json;
    // Do NOT export com.xss.it.jux.base.* (private)
}
