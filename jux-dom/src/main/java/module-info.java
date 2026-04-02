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

module xss.it.jux.dom {
    requires transitive xss.it.jux.base;
    requires transitive xss.it.jux.core;

    exports xss.it.jux.dom;
    exports xss.it.jux.dom.event;
    exports xss.it.jux.dom.component;

    // Export impl to jux-ui for Document creation
    exports com.xss.it.jux.dom to xss.it.jux.ui;

    // Export HTML builder internals to jux-ui for serialization support
    exports com.xss.it.jux.dom.html to xss.it.jux.ui;
}
