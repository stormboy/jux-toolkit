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
 * Jux Robot — desktop automation API.
 *
 * <p>This package provides programmatic control over mouse, keyboard, and screen
 * operations. The main entry point is {@link xss.it.jux.robot.Robot}, which exposes
 * methods for:</p>
 * <ul>
 *   <li><strong>Mouse:</strong> movement, clicking, scrolling, dragging</li>
 *   <li><strong>Keyboard:</strong> key press/release, text entry</li>
 *   <li><strong>Screen:</strong> capture (full or region), pixel color, monitor info</li>
 * </ul>
 *
 * <p>All platform-specific work is delegated to native Rust code via Panama FFI.
 * <strong>No AWT or Swing classes are used.</strong></p>
 *
 * <h2>Quick Start</h2>
 * <pre>{@code
 * Robot robot = Robot.create();
 *
 * // Move mouse and click
 * robot.mouseMove(100, 200);
 * robot.mouseClick(MouseButton.LEFT);
 *
 * // Type text
 * robot.typeText("Hello, World!");
 *
 * // Capture screen
 * ScreenCapture capture = robot.captureScreen();
 * Color pixel = capture.pixelAt(50, 50);
 * capture.saveAsPng(Path.of("screenshot.png"));
 * }</pre>
 *
 * @see xss.it.jux.robot.Robot
 */
package xss.it.jux.robot;
