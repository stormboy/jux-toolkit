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
 * Jux Robot module — desktop automation via Rust FFI.
 *
 * <p>Provides programmatic mouse control, keyboard simulation, screen capture,
 * pixel color sampling, and display enumeration. All platform-specific work
 * is performed in native Rust code accessed through the Panama FFI layer.</p>
 *
 * <p><strong>No AWT/Swing dependency.</strong> This module does not use
 * {@code java.awt.Robot} or any Swing/AWT classes.</p>
 *
 * @see xss.it.jux.robot.Robot
 */
module xss.it.jux.robot {
    requires transitive xss.it.jux.core;

    exports xss.it.jux.robot;

    // com.xss.it.jux.robot is private — NOT exported
}
