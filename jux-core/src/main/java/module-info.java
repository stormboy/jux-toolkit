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

module xss.it.jux.core {
    requires transitive xss.it.jux.base;

    exports xss.it.jux.core.annotation;
    exports xss.it.jux.core.exception;
    exports xss.it.jux.core.i18n;

    // Export mem to jux.ui and jux.robot (handles are private)
    exports com.xss.it.jux.core.mem to xss.it.jux.ui, xss.it.jux.robot;
    // Export NativeLibraryLoader to jux.ui and jux.robot
    exports com.xss.it.jux.core to xss.it.jux.ui, xss.it.jux.robot;
}
