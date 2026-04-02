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

module xss.it.jux.net {
    requires transitive java.logging;
    requires transitive xss.it.jux.core;

    exports xss.it.jux.net;

    // Export impl to jux.ui for chain creation
    exports com.xss.it.jux.net to xss.it.jux.ui;
}
