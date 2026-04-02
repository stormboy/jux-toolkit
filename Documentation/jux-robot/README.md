# jux-robot -- Desktop Automation

[< Back to Documentation Index](../README.md)

---

## Overview

The `jux-robot` module provides cross-platform desktop automation for Jux Toolkit applications -- programmatic mouse control, keyboard simulation, screen capture, pixel color sampling, and display enumeration. **No AWT or Swing classes are used.** All platform-specific work is performed in native Rust code via the Panama FFI layer.

Under the hood, `jux-robot` uses the [enigo](https://crates.io/crates/enigo) crate for cross-platform mouse/keyboard simulation and the [xcap](https://crates.io/crates/xcap) crate for screen capture and monitor enumeration. Image encoding (PNG, JPEG, BMP) is handled by the Rust `image` crate.

**Module coordinates:** `xss.it.jux.robot`
**Java module name:** `xss.it.jux.robot`
**Dependencies:** `xss.it.jux.core` (transitive)

---

## Package Layout

| Package | Visibility | Contents |
|---|---|---|
| `xss.it.jux.robot` | **Public** | `Robot`, `MouseButton`, `KeyCode`, `MousePosition`, `ScreenInfo`, `Color`, `ScreenCapture` |
| `com.xss.it.jux.robot` | Private | `RobotNative` (Panama FFI downcall handles for `jux_robot_*` native symbols) |

---

## Core Types at a Glance

| Type | Kind | Purpose |
|---|---|---|
| `Robot` | final class | Main entry point -- factory `create()`, all operations as instance methods |
| `MouseButton` | enum | `LEFT`, `RIGHT`, `MIDDLE` with native code mapping |
| `KeyCode` | enum | ~123 platform-agnostic key codes (letters, digits, F-keys, modifiers, nav, numpad, media, system) |
| `MousePosition` | record | `(int x, int y)` -- cursor position in logical screen coordinates |
| `ScreenInfo` | record | `(int index, int x, int y, int width, int height, double scaleFactor, boolean primary)` |
| `Color` | record | `(int red, int green, int blue, int alpha)` with hex/ARGB/RGBA conversions |
| `ScreenCapture` | final class | Screenshot data (RGBA pixels); `pixelAt()`, `subRegion()`, `toPngBytes()`, `saveAsPng/Jpeg/Bmp(Path)` |
| `MouseCaptureBox` | final class | Live magnifier -- continuously captures a region centered on the cursor at configurable FPS |
| `MouseCaptureBox.Frame` | record | Single magnifier frame: capture, cursor position, center color; `toBase64Png()`, save methods |
| `MouseCaptureBox.Builder` | class | Builder: `captureSize(w, h)`, `frameRate(fps)` |

---

## Quick Start

```java
import xss.it.jux.robot.*;
import java.nio.file.Path;
import java.time.Duration;

// Create a robot instance
Robot robot = Robot.create();

// Move the mouse and click
robot.mouseMove(500, 300);
robot.mouseClick(MouseButton.LEFT);

// Smooth mouse movement (ease-in-out animation)
robot.mouseMoveSmoothly(800, 600, Duration.ofMillis(500));

// Scroll the mouse wheel
robot.mouseScroll(0, -3);  // scroll up 3 notches

// Drag and drop
robot.mouseDrag(100, 100, 400, 400, MouseButton.LEFT);

// Get mouse position
MousePosition pos = robot.mousePosition();
System.out.println("Mouse at: " + pos.x() + ", " + pos.y());
```

---

## Mouse Operations

| Method | Description |
|---|---|
| `mouseMove(int x, int y)` | Move cursor to absolute coordinates |
| `mouseMoveSmoothly(int x, int y, Duration)` | Animated movement with ease-in-out |
| `mouseClick(MouseButton)` | Click (press + release) |
| `mouseDoubleClick(MouseButton)` | Double-click |
| `mousePress(MouseButton)` | Press button down |
| `mouseRelease(MouseButton)` | Release button |
| `mouseScroll(int deltaX, int deltaY)` | Scroll wheel (H + V) |
| `mouseDrag(int fromX, int fromY, int toX, int toY, MouseButton)` | Drag from A to B |
| `mousePosition()` | Get current cursor position |

### Coordinate System

Coordinates are in **logical (unscaled) screen pixels** using the virtual desktop coordinate system. On multi-monitor setups, coordinates may be negative (for monitors to the left or above the primary).

---

## Keyboard Operations

| Method | Description |
|---|---|
| `keyPress(KeyCode)` | Press a key down (hold) |
| `keyRelease(KeyCode)` | Release a key |
| `keyType(KeyCode)` | Press + release a key |
| `typeText(String)` | Type a text string with Unicode support |

### Key Codes vs Text

`KeyCode` represents **physical key positions**, not characters. For typing text, always prefer `typeText(String)` which handles keyboard layout translation and Unicode correctly.

```java
// Key combinations (Ctrl+C)
robot.keyPress(KeyCode.CONTROL_LEFT);
robot.keyType(KeyCode.C);
robot.keyRelease(KeyCode.CONTROL_LEFT);

// Typing text -- preferred for character input
robot.typeText("Hello, World!");
```

### KeyCode Categories

| Range | Category | Examples |
|---|---|---|
| A-Z | Letters | `KeyCode.A` through `KeyCode.Z` |
| DIGIT_0-9 | Digits | `KeyCode.DIGIT_0` through `KeyCode.DIGIT_9` |
| F1-F24 | Function keys | `KeyCode.F1` through `KeyCode.F24` |
| SHIFT_LEFT, etc. | Modifiers | `SHIFT_LEFT/RIGHT`, `CONTROL_LEFT/RIGHT`, `ALT_LEFT/RIGHT`, `META_LEFT/RIGHT` |
| UP, DOWN, etc. | Navigation | `UP`, `DOWN`, `LEFT`, `RIGHT`, `HOME`, `END`, `PAGE_UP`, `PAGE_DOWN` |
| ENTER, TAB, etc. | Editing | `ENTER`, `TAB`, `BACKSPACE`, `DELETE`, `ESCAPE`, `SPACE`, `INSERT` |
| COMMA, etc. | Symbols | `COMMA`, `PERIOD`, `SLASH`, `SEMICOLON`, `QUOTE`, `BRACKET_LEFT/RIGHT`, `BACKSLASH`, `MINUS`, `EQUALS`, `GRAVE` |
| NUMPAD_0-9 | Numpad | `NUMPAD_0` through `NUMPAD_9`, `NUMPAD_ADD`, `NUMPAD_SUBTRACT`, `NUMPAD_MULTIPLY`, `NUMPAD_DIVIDE`, `NUMPAD_DECIMAL`, `NUMPAD_ENTER` |
| VOLUME_UP, etc. | Media | `VOLUME_UP`, `VOLUME_DOWN`, `VOLUME_MUTE`, `MEDIA_PLAY_PAUSE`, `MEDIA_NEXT`, `MEDIA_PREVIOUS`, `MEDIA_STOP` |
| PRINT_SCREEN, etc. | System | `PRINT_SCREEN`, `PAUSE`, `CONTEXT_MENU` |

---

## Screen Operations

### Screen Capture

```java
// Capture the entire primary screen
ScreenCapture capture = robot.captureScreen();

// Capture a specific monitor
ScreenCapture monitor1 = robot.captureScreen(1);

// Capture a region of the primary screen
ScreenCapture region = robot.captureRegion(100, 100, 500, 400);
```

### Pixel Inspection

```java
// Get pixel color at screen coordinates
Color c = robot.pixelColor(500, 300);
System.out.println("Color: " + c.toHex());

// Inspect pixels from a capture
Color pixel = capture.pixelAt(100, 200);

// Extract a sub-region
ScreenCapture subRegion = capture.subRegion(50, 50, 200, 200);
```

### In-Memory Encoding

```java
// Encode to PNG bytes in memory (no file I/O -- fast for small images)
byte[] pngBytes = capture.toPngBytes();

// Use for data URLs, network transfer, etc.
String dataUrl = "data:image/png;base64," + Base64.getEncoder().encodeToString(pngBytes);
```

### Saving Images

```java
// Save as PNG (lossless)
capture.saveAsPng(Path.of("screenshot.png"));

// Save as JPEG with quality
capture.saveAsJpeg(Path.of("screenshot.jpg"), 90);

// Save as BMP
capture.saveAsBmp(Path.of("screenshot.bmp"));
```

### Monitor Enumeration

```java
List<ScreenInfo> monitors = robot.screens();
for (ScreenInfo info : monitors) {
    System.out.printf("Monitor %d: %dx%d at (%d,%d), scale=%.1f%s%n",
        info.index(), info.width(), info.height(),
        info.x(), info.y(), info.scaleFactor(),
        info.primary() ? " [primary]" : "");
}
```

---

## Color Utilities

The `Color` record provides conversion utilities:

```java
// Create colors
Color red = Color.rgb(255, 0, 0);
Color transparent = new Color(0, 0, 255, 128);

// Conversions
String hex = red.toHex();          // "#FF0000FF"
String hexRgb = red.toHexRgb();    // "#FF0000"
int argb = red.toArgb();            // 0xFFFF0000
int rgba = red.toRgba();            // 0xFF0000FF

// Parse
Color fromHex = Color.fromHex("#FF8000");
Color fromArgb = Color.fromArgb(0xFFFF0000);
```

---

## Utility

```java
// Pause execution (no InterruptedException to handle)
robot.delay(Duration.ofMillis(500));
```

---

## MouseCaptureBox -- Live Magnifier

`MouseCaptureBox` continuously captures a rectangular region of the screen centered on the mouse cursor, producing a stream of `Frame` objects at a configurable frame rate. Each frame contains the captured image, cursor position, and the pixel color under the cursor.

### Basic Usage

```java
MouseCaptureBox box = MouseCaptureBox.builder()
    .captureSize(80, 80)    // 80x80 logical pixels around cursor
    .frameRate(20)          // 20 frames per second
    .build();

box.start(robot, (frame, error) -> {
    if (frame != null) {
        // High-quality PNG for display
        String pngBase64 = frame.toBase64Png();
        System.out.println("Cursor at: " + frame.cursorPosition());
        System.out.println("Center color: " + frame.centerColor());

        // Or save the frame to disk
        frame.saveAsPng(Path.of("frame.png"));
    }
});

// Later:
box.stop();
```

### Frame Data

Each `Frame` provides:

| Method | Description |
|---|---|
| `capture()` | The underlying `ScreenCapture` (full pixel data access) |
| `cursorPosition()` | `MousePosition` at capture time |
| `centerColor()` | `Color` of the pixel under the cursor (may be null on monitor edges) |
| `width()` / `height()` | Physical pixel dimensions of the capture |
| `pixels()` | Raw RGBA byte array |
| `toBase64Rgba()` | Base64-encoded raw RGBA (for Canvas `ImageData`) |
| `toBase64Png()` | Base64-encoded PNG (high quality, compact, for `<img>` data URLs) |
| `saveAsPng(Path)` | Save frame to PNG file |
| `saveAsJpeg(Path, quality)` | Save frame to JPEG file |
| `saveAsBmp(Path)` | Save frame to BMP file |

### Configuration

| Builder Method | Default | Range | Description |
|---|---|---|---|
| `captureSize(w, h)` | 80x80 | 10--500 | Capture region in logical pixels |
| `frameRate(fps)` | 20 | 1--60 | Target frames per second |

### Use Cases

- **Pixel-level inspection** -- zoom into UI elements at 4x--10x magnification
- **Color picking** -- real-time color sampling under the cursor with hex/RGB values
- **Accessibility tools** -- magnified view for users who need screen enlargement
- **QA/testing** -- verify pixel-perfect rendering by inspecting screen output

---

## Threading

Robot methods may be called from **any thread**. The native Rust layer uses a global `Mutex` to serialize access to the underlying input simulation library. There is no requirement to call from the OS main thread (unlike `jux-ui` window operations).

---

## Memory Model

Screen captures are **value types** -- the RGBA pixel data is copied from native memory into a Java `byte[]` immediately at capture time, and the native buffer is freed. There are no native handles to manage; `ScreenCapture` instances are plain Java objects subject to normal garbage collection.

---

## Native FFI Contract

All native functions live in `c-abi/src/robot/` and follow the `jux_robot_*` naming convention. They return `JuxResult` for fallible operations and use the same error handling pattern as the rest of the Jux native layer.
