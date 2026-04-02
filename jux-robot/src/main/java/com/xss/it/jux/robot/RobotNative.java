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

package com.xss.it.jux.robot;

import com.xss.it.jux.core.NativeLibraryLoader;
import xss.it.jux.robot.Color;
import xss.it.jux.robot.MousePosition;
import xss.it.jux.robot.ScreenCapture;
import xss.it.jux.robot.ScreenInfo;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.lang.foreign.StructLayout;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Panama FFI bindings for the Jux Robot native functions.
 *
 * <p>All {@code jux_robot_*} symbols are resolved at class-load time via
 * {@link SymbolLookup} and invoked through {@link MethodHandle} downcall stubs.
 * No JNI is used — this is pure Panama.</p>
 *
 * <p>This class mirrors the pattern established by {@code JuxLib} in the
 * {@code jux-ui} module. It is internal to the {@code jux-robot} module and
 * must not be used directly by application code.</p>
 *
 * @author XDSSWAR
 * Created on 04/02/2026
 * Project: jux-toolkit
 */
@SuppressWarnings("restricted")
public final class RobotNative {

    /** The system native linker. */
    private static final Linker LINKER = Linker.nativeLinker();

    /**
     * The JuxResult struct layout: {@code { int32_t code; padding(4); pointer message }}.
     * Matches the Rust {@code JuxResult} repr(C) layout.
     */
    private static final StructLayout RESULT_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("code"),
            MemoryLayout.paddingLayout(4),
            ValueLayout.ADDRESS.withName("message")
    );

    /** The native symbol lookup, initialized in the static block. */
    private static final SymbolLookup LOOKUP;

    /**
     * Private constructor — utility class, not instantiable.
     */
    private RobotNative() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // ── Library Loading ─────────────────────────────────────────

    static {
        NativeLibraryLoader.ensureLoaded();
        LOOKUP = SymbolLookup.loaderLookup();
        initHandles();
    }

    /**
     * Resolves a native symbol and creates a downcall method handle.
     *
     * @param name the native function name (e.g. {@code "jux_robot_mouse_move"})
     * @param fd   the function descriptor describing the signature
     * @return the downcall method handle
     * @throws UnsatisfiedLinkError if the symbol is not found
     */
    private static MethodHandle downcall(String name, FunctionDescriptor fd) {
        MemorySegment symbol = LOOKUP.find(name)
                .orElseThrow(() -> new UnsatisfiedLinkError("Symbol not found: " + name));
        return LINKER.downcallHandle(symbol, fd);
    }

    // ── Method Handles ──────────────────────────────────────────

    // Mouse
    private static MethodHandle h_mouse_move;
    private static MethodHandle h_mouse_move_smooth;
    private static MethodHandle h_mouse_click;
    private static MethodHandle h_mouse_double_click;
    private static MethodHandle h_mouse_press;
    private static MethodHandle h_mouse_release;
    private static MethodHandle h_mouse_scroll;
    private static MethodHandle h_mouse_drag;
    private static MethodHandle h_mouse_position;

    // Keyboard
    private static MethodHandle h_key_press;
    private static MethodHandle h_key_release;
    private static MethodHandle h_key_type;
    private static MethodHandle h_type_text;

    // Screen
    private static MethodHandle h_capture_screen;
    private static MethodHandle h_capture_region;
    private static MethodHandle h_free_capture;
    private static MethodHandle h_pixel_color;
    private static MethodHandle h_screen_count;
    private static MethodHandle h_screen_info;
    private static MethodHandle h_encode_png;
    private static MethodHandle h_save_png;
    private static MethodHandle h_save_jpeg;
    private static MethodHandle h_save_bmp;

    // Hotkey
    private static MethodHandle h_hotkey_set_callback;
    private static MethodHandle h_hotkey_register;
    private static MethodHandle h_hotkey_unregister;
    private static MethodHandle h_hotkey_unregister_all;

    // Utility
    private static MethodHandle h_delay;

    // Free string (reuse from main lib for error messages)
    private static MethodHandle h_free_string;

    /**
     * Initializes all downcall method handles after the native library is loaded.
     */
    private static void initHandles() {
        // ── Mouse ───────────────────────────────────────────────
        h_mouse_move = downcall("jux_robot_mouse_move",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));

        h_mouse_move_smooth = downcall("jux_robot_mouse_move_smooth",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));

        h_mouse_click = downcall("jux_robot_mouse_click",
                FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.JAVA_INT));

        h_mouse_double_click = downcall("jux_robot_mouse_double_click",
                FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.JAVA_INT));

        h_mouse_press = downcall("jux_robot_mouse_press",
                FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.JAVA_INT));

        h_mouse_release = downcall("jux_robot_mouse_release",
                FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.JAVA_INT));

        h_mouse_scroll = downcall("jux_robot_mouse_scroll",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));

        h_mouse_drag = downcall("jux_robot_mouse_drag",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                        ValueLayout.JAVA_INT));

        h_mouse_position = downcall("jux_robot_mouse_position",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS));

        // ── Keyboard ────────────────────────────────────────────
        h_key_press = downcall("jux_robot_key_press",
                FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.JAVA_INT));

        h_key_release = downcall("jux_robot_key_release",
                FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.JAVA_INT));

        h_key_type = downcall("jux_robot_key_type",
                FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.JAVA_INT));

        h_type_text = downcall("jux_robot_type_text",
                FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));

        // ── Screen ──────────────────────────────────────────────
        h_capture_screen = downcall("jux_robot_capture_screen",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.JAVA_INT,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS));

        h_capture_region = downcall("jux_robot_capture_region",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS));

        h_free_capture = downcall("jux_robot_free_capture",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));

        h_pixel_color = downcall("jux_robot_pixel_color",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS));

        h_screen_count = downcall("jux_robot_screen_count",
                FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.ADDRESS));

        h_screen_info = downcall("jux_robot_screen_info",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.JAVA_INT,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS));

        h_encode_png = downcall("jux_robot_encode_png",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS));

        h_save_png = downcall("jux_robot_save_png",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                        ValueLayout.ADDRESS));

        h_save_jpeg = downcall("jux_robot_save_jpeg",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_BYTE));

        h_save_bmp = downcall("jux_robot_save_bmp",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                        ValueLayout.ADDRESS));

        // ── Hotkey ───────────────────────────────────────────────
        h_hotkey_set_callback = downcall("jux_robot_hotkey_set_callback",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS));

        h_hotkey_register = downcall("jux_robot_hotkey_register",
                FunctionDescriptor.of(RESULT_LAYOUT,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

        h_hotkey_unregister = downcall("jux_robot_hotkey_unregister",
                FunctionDescriptor.of(RESULT_LAYOUT, ValueLayout.JAVA_INT));

        h_hotkey_unregister_all = downcall("jux_robot_hotkey_unregister_all",
                FunctionDescriptor.of(RESULT_LAYOUT));

        // ── Utility ─────────────────────────────────────────────
        h_delay = downcall("jux_robot_delay",
                FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT));

        h_free_string = downcall("jux_free_string",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    }

    // ── Result Helpers ──────────────────────────────────────────

    /** Maximum length when reading a C string from native memory. */
    private static final long MAX_STRING_LENGTH = 16L * 1024 * 1024;

    /**
     * Extracts the error code from a {@code JuxResult} segment.
     *
     * @param result the result struct segment
     * @return 0 on success, non-zero on error
     */
    private static int resultCode(MemorySegment result) {
        return result.get(ValueLayout.JAVA_INT, 0);
    }

    /**
     * Extracts and frees the error message from a {@code JuxResult}.
     *
     * @param result the result struct segment
     * @return the error message, or {@code null} if success
     */
    private static String resultMessage(MemorySegment result) {
        MemorySegment msgPtr = result.get(ValueLayout.ADDRESS, 8);
        if (msgPtr.equals(MemorySegment.NULL)) {
            return null;
        }
        String msg = msgPtr.reinterpret(MAX_STRING_LENGTH).getString(0);
        // Free the native string
        try {
            h_free_string.invokeExact(msgPtr);
        } catch (Throwable t) {
            // Best effort — swallow
        }
        return msg;
    }

    /**
     * Checks a {@code JuxResult} and throws if it indicates failure.
     *
     * @param result  the result struct segment
     * @param context description for error messages
     * @throws RuntimeException if the result code is non-zero
     */
    private static void checkResult(MemorySegment result, String context) {
        int code = resultCode(result);
        if (code != 0) {
            String msg = resultMessage(result);
            throw new RuntimeException(context + ": " + (msg != null ? msg : "error code " + code));
        }
    }

    // ── Mouse Operations ────────────────────────────────────────

    /**
     * Moves the mouse cursor to absolute screen coordinates.
     *
     * @param x horizontal position in logical pixels
     * @param y vertical position in logical pixels
     */
    public static void mouseMove(int x, int y) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_mouse_move.invokeExact(
                    (SegmentAllocator) arena, x, y);
            checkResult(result, "jux_robot_mouse_move");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("mouseMove failed", t); }
    }

    /**
     * Moves the mouse smoothly over the given duration.
     *
     * @param x          target x coordinate
     * @param y          target y coordinate
     * @param durationMs animation duration in milliseconds
     */
    public static void mouseMoveSmoothly(int x, int y, int durationMs) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_mouse_move_smooth.invokeExact(
                    (SegmentAllocator) arena, x, y, durationMs);
            checkResult(result, "jux_robot_mouse_move_smooth");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("mouseMoveSmoothly failed", t); }
    }

    /**
     * Clicks a mouse button at the current cursor position.
     *
     * @param button the native button code (0=left, 1=right, 2=middle)
     */
    public static void mouseClick(int button) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_mouse_click.invokeExact(
                    (SegmentAllocator) arena, button);
            checkResult(result, "jux_robot_mouse_click");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("mouseClick failed", t); }
    }

    /**
     * Double-clicks a mouse button at the current cursor position.
     *
     * @param button the native button code
     */
    public static void mouseDoubleClick(int button) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_mouse_double_click.invokeExact(
                    (SegmentAllocator) arena, button);
            checkResult(result, "jux_robot_mouse_double_click");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("mouseDoubleClick failed", t); }
    }

    /**
     * Presses a mouse button down (without releasing).
     *
     * @param button the native button code
     */
    public static void mousePress(int button) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_mouse_press.invokeExact(
                    (SegmentAllocator) arena, button);
            checkResult(result, "jux_robot_mouse_press");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("mousePress failed", t); }
    }

    /**
     * Releases a previously pressed mouse button.
     *
     * @param button the native button code
     */
    public static void mouseRelease(int button) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_mouse_release.invokeExact(
                    (SegmentAllocator) arena, button);
            checkResult(result, "jux_robot_mouse_release");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("mouseRelease failed", t); }
    }

    /**
     * Scrolls the mouse wheel.
     *
     * @param deltaX horizontal scroll (positive = right)
     * @param deltaY vertical scroll (positive = down)
     */
    public static void mouseScroll(int deltaX, int deltaY) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_mouse_scroll.invokeExact(
                    (SegmentAllocator) arena, deltaX, deltaY);
            checkResult(result, "jux_robot_mouse_scroll");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("mouseScroll failed", t); }
    }

    /**
     * Drags the mouse from one position to another.
     *
     * @param fromX  start x
     * @param fromY  start y
     * @param toX    end x
     * @param toY    end y
     * @param button the native button code
     */
    public static void mouseDrag(int fromX, int fromY, int toX, int toY, int button) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_mouse_drag.invokeExact(
                    (SegmentAllocator) arena, fromX, fromY, toX, toY, button);
            checkResult(result, "jux_robot_mouse_drag");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("mouseDrag failed", t); }
    }

    /**
     * Returns the current mouse cursor position.
     *
     * @return the cursor position
     */
    public static MousePosition mousePosition() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outX = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment outY = arena.allocate(ValueLayout.JAVA_INT);

            MemorySegment result = (MemorySegment) h_mouse_position.invokeExact(
                    (SegmentAllocator) arena, outX, outY);
            checkResult(result, "jux_robot_mouse_position");

            return new MousePosition(
                    outX.get(ValueLayout.JAVA_INT, 0),
                    outY.get(ValueLayout.JAVA_INT, 0)
            );
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("mousePosition failed", t); }
    }

    // ── Keyboard Operations ─────────────────────────────────────

    /**
     * Presses a key down (without releasing).
     *
     * @param keycode the native key code
     */
    public static void keyPress(int keycode) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_key_press.invokeExact(
                    (SegmentAllocator) arena, keycode);
            checkResult(result, "jux_robot_key_press");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("keyPress failed", t); }
    }

    /**
     * Releases a previously pressed key.
     *
     * @param keycode the native key code
     */
    public static void keyRelease(int keycode) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_key_release.invokeExact(
                    (SegmentAllocator) arena, keycode);
            checkResult(result, "jux_robot_key_release");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("keyRelease failed", t); }
    }

    /**
     * Types a key (press then release).
     *
     * @param keycode the native key code
     */
    public static void keyType(int keycode) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_key_type.invokeExact(
                    (SegmentAllocator) arena, keycode);
            checkResult(result, "jux_robot_key_type");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("keyType failed", t); }
    }

    /**
     * Types an entire string, handling Unicode and keyboard layout translation.
     *
     * @param text the text to type
     */
    public static void typeText(String text) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment textSeg = arena.allocateFrom(text);
            MemorySegment result = (MemorySegment) h_type_text.invokeExact(
                    (SegmentAllocator) arena, textSeg);
            checkResult(result, "jux_robot_type_text");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("typeText failed", t); }
    }

    // ── Screen Operations ───────────────────────────────────────

    /**
     * Captures the full screen of the given monitor.
     *
     * @param monitorIndex zero-based monitor index (-1 for primary)
     * @return the screen capture
     */
    public static ScreenCapture captureScreen(int monitorIndex) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outWidth = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment outHeight = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment outData = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment outLen = arena.allocate(ValueLayout.JAVA_LONG);

            MemorySegment result = (MemorySegment) h_capture_screen.invokeExact(
                    (SegmentAllocator) arena, monitorIndex,
                    outWidth, outHeight, outData, outLen);
            checkResult(result, "jux_robot_capture_screen");

            int w = outWidth.get(ValueLayout.JAVA_INT, 0);
            int h = outHeight.get(ValueLayout.JAVA_INT, 0);
            MemorySegment dataPtr = outData.get(ValueLayout.ADDRESS, 0);
            long len = outLen.get(ValueLayout.JAVA_LONG, 0);

            // Copy RGBA data to a Java byte array
            byte[] pixels = dataPtr.reinterpret(len).toArray(ValueLayout.JAVA_BYTE);

            // Free native buffer
            h_free_capture.invokeExact(dataPtr, len);

            return new ScreenCapture(w, h, pixels);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("captureScreen failed", t); }
    }

    /**
     * Captures a rectangular region of the primary screen.
     *
     * @param x the left edge
     * @param y the top edge
     * @param w the width
     * @param h the height
     * @return the screen capture of the region
     */
    public static ScreenCapture captureRegion(int x, int y, int w, int h) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outWidth = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment outHeight = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment outData = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment outLen = arena.allocate(ValueLayout.JAVA_LONG);

            MemorySegment result = (MemorySegment) h_capture_region.invokeExact(
                    (SegmentAllocator) arena, x, y, w, h,
                    outWidth, outHeight, outData, outLen);
            checkResult(result, "jux_robot_capture_region");

            int rw = outWidth.get(ValueLayout.JAVA_INT, 0);
            int rh = outHeight.get(ValueLayout.JAVA_INT, 0);
            MemorySegment dataPtr = outData.get(ValueLayout.ADDRESS, 0);
            long len = outLen.get(ValueLayout.JAVA_LONG, 0);

            byte[] pixels = dataPtr.reinterpret(len).toArray(ValueLayout.JAVA_BYTE);

            h_free_capture.invokeExact(dataPtr, len);

            return new ScreenCapture(rw, rh, pixels);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("captureRegion failed", t); }
    }

    /**
     * Returns the pixel color at the given screen coordinates.
     *
     * @param x horizontal coordinate in physical pixels
     * @param y vertical coordinate in physical pixels
     * @return the color at that position
     */
    public static Color pixelColor(int x, int y) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outR = arena.allocate(ValueLayout.JAVA_BYTE);
            MemorySegment outG = arena.allocate(ValueLayout.JAVA_BYTE);
            MemorySegment outB = arena.allocate(ValueLayout.JAVA_BYTE);
            MemorySegment outA = arena.allocate(ValueLayout.JAVA_BYTE);

            MemorySegment result = (MemorySegment) h_pixel_color.invokeExact(
                    (SegmentAllocator) arena, x, y, outR, outG, outB, outA);
            checkResult(result, "jux_robot_pixel_color");

            return new Color(
                    Byte.toUnsignedInt(outR.get(ValueLayout.JAVA_BYTE, 0)),
                    Byte.toUnsignedInt(outG.get(ValueLayout.JAVA_BYTE, 0)),
                    Byte.toUnsignedInt(outB.get(ValueLayout.JAVA_BYTE, 0)),
                    Byte.toUnsignedInt(outA.get(ValueLayout.JAVA_BYTE, 0))
            );
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("pixelColor failed", t); }
    }

    /**
     * Returns information about all connected monitors.
     *
     * @return an unmodifiable list of screen info records
     */
    public static List<ScreenInfo> screens() {
        try (Arena arena = Arena.ofConfined()) {
            // Get monitor count
            MemorySegment outCount = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment countResult = (MemorySegment) h_screen_count.invokeExact(
                    (SegmentAllocator) arena, outCount);
            checkResult(countResult, "jux_robot_screen_count");
            int count = outCount.get(ValueLayout.JAVA_INT, 0);

            // Fetch info for each monitor
            List<ScreenInfo> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                MemorySegment outX = arena.allocate(ValueLayout.JAVA_INT);
                MemorySegment outY = arena.allocate(ValueLayout.JAVA_INT);
                MemorySegment outW = arena.allocate(ValueLayout.JAVA_INT);
                MemorySegment outH = arena.allocate(ValueLayout.JAVA_INT);
                MemorySegment outScale = arena.allocate(ValueLayout.JAVA_DOUBLE);
                MemorySegment outPrimary = arena.allocate(ValueLayout.JAVA_INT);

                MemorySegment infoResult = (MemorySegment) h_screen_info.invokeExact(
                        (SegmentAllocator) arena, i,
                        outX, outY, outW, outH, outScale, outPrimary);
                checkResult(infoResult, "jux_robot_screen_info[" + i + "]");

                list.add(new ScreenInfo(
                        i,
                        outX.get(ValueLayout.JAVA_INT, 0),
                        outY.get(ValueLayout.JAVA_INT, 0),
                        outW.get(ValueLayout.JAVA_INT, 0),
                        outH.get(ValueLayout.JAVA_INT, 0),
                        outScale.get(ValueLayout.JAVA_DOUBLE, 0),
                        outPrimary.get(ValueLayout.JAVA_INT, 0) != 0
                ));
            }

            return Collections.unmodifiableList(list);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("screens failed", t); }
    }

    // ── Image Encoding ───────────────────────────────────────────

    /**
     * Encodes RGBA pixel data as PNG in memory (no file I/O).
     *
     * <p>This is significantly faster than saving to a temp file for small
     * images (e.g., magnifier frames), and produces a compact PNG byte array
     * suitable for base64 encoding and data URLs.</p>
     *
     * @param data   the RGBA pixel data
     * @param width  the image width
     * @param height the image height
     * @return the PNG-encoded bytes
     */
    public static byte[] encodePng(byte[] data, int width, int height) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment dataSeg = arena.allocate(data.length);
            dataSeg.copyFrom(MemorySegment.ofArray(data));
            MemorySegment outPng = arena.allocate(ValueLayout.ADDRESS);
            MemorySegment outLen = arena.allocate(ValueLayout.JAVA_LONG);

            MemorySegment result = (MemorySegment) h_encode_png.invokeExact(
                    (SegmentAllocator) arena,
                    dataSeg, (long) data.length,
                    width, height,
                    outPng, outLen);
            checkResult(result, "jux_robot_encode_png");

            MemorySegment pngPtr = outPng.get(ValueLayout.ADDRESS, 0);
            long pngLen = outLen.get(ValueLayout.JAVA_LONG, 0);

            // Copy PNG bytes to Java array
            byte[] pngBytes = pngPtr.reinterpret(pngLen).toArray(ValueLayout.JAVA_BYTE);

            // Free native buffer (same allocator pattern as capture)
            h_free_capture.invokeExact(pngPtr, pngLen);

            return pngBytes;
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("encodePng failed", t); }
    }

    // ── Image Save Operations ───────────────────────────────────

    /**
     * Saves RGBA pixel data as a PNG file via the native image crate.
     *
     * @param data   the RGBA pixel data
     * @param width  the image width
     * @param height the image height
     * @param path   the file path to save to
     */
    public static void savePng(byte[] data, int width, int height, String path) {
        saveImage(data, width, height, path, h_save_png, (byte) 0, "jux_robot_save_png");
    }

    /**
     * Saves RGBA pixel data as a JPEG file via the native image crate.
     *
     * @param data    the RGBA pixel data
     * @param width   the image width
     * @param height  the image height
     * @param path    the file path to save to
     * @param quality JPEG quality (1–100)
     */
    public static void saveJpeg(byte[] data, int width, int height, String path, int quality) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment dataSeg = arena.allocate(data.length);
            dataSeg.copyFrom(MemorySegment.ofArray(data));
            MemorySegment pathSeg = arena.allocateFrom(path);

            MemorySegment result = (MemorySegment) h_save_jpeg.invokeExact(
                    (SegmentAllocator) arena,
                    dataSeg, (long) data.length,
                    width, height,
                    pathSeg, (byte) quality);
            checkResult(result, "jux_robot_save_jpeg");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("saveJpeg failed", t); }
    }

    /**
     * Saves RGBA pixel data as a BMP file via the native image crate.
     *
     * @param data   the RGBA pixel data
     * @param width  the image width
     * @param height the image height
     * @param path   the file path to save to
     */
    public static void saveBmp(byte[] data, int width, int height, String path) {
        saveImage(data, width, height, path, h_save_bmp, (byte) 0, "jux_robot_save_bmp");
    }

    /**
     * Internal helper for PNG and BMP save operations (same signature).
     */
    private static void saveImage(byte[] data, int width, int height, String path,
                                  MethodHandle handle, byte unusedQuality, String context) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment dataSeg = arena.allocate(data.length);
            dataSeg.copyFrom(MemorySegment.ofArray(data));
            MemorySegment pathSeg = arena.allocateFrom(path);

            MemorySegment result = (MemorySegment) handle.invokeExact(
                    (SegmentAllocator) arena,
                    dataSeg, (long) data.length,
                    width, height,
                    pathSeg);
            checkResult(result, context);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(context + " failed", t); }
    }

    // ── Hotkey Operations ───────────────────────────────────────

    /**
     * Sets the global hotkey callback function pointer.
     *
     * <p>Must be called once before registering any hotkeys. The callback
     * receives the hotkey ID on every hotkey event from the native listener
     * thread.</p>
     *
     * @param callbackStub the upcall stub for the Java callback
     */
    public static void hotkeySetCallback(MemorySegment callbackStub) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_hotkey_set_callback.invokeExact(
                    (SegmentAllocator) arena, callbackStub, MemorySegment.NULL);
            checkResult(result, "jux_robot_hotkey_set_callback");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("hotkeySetCallback failed", t); }
    }

    /**
     * Registers a global hotkey and returns its native ID.
     *
     * @param keycode   the Java {@code KeyCode.nativeCode()} value (1–123)
     * @param modifiers bitmask (1=SHIFT, 2=CONTROL, 4=ALT, 8=META)
     * @return the assigned hotkey ID
     */
    public static int hotkeyRegister(int keycode, int modifiers) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outId = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment result = (MemorySegment) h_hotkey_register.invokeExact(
                    (SegmentAllocator) arena, keycode, modifiers, outId);
            checkResult(result, "jux_robot_hotkey_register");
            return outId.get(ValueLayout.JAVA_INT, 0);
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("hotkeyRegister failed", t); }
    }

    /**
     * Unregisters a previously registered global hotkey.
     *
     * @param hotkeyId the ID returned by {@link #hotkeyRegister(int, int)}
     */
    public static void hotkeyUnregister(int hotkeyId) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_hotkey_unregister.invokeExact(
                    (SegmentAllocator) arena, hotkeyId);
            checkResult(result, "jux_robot_hotkey_unregister");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("hotkeyUnregister failed", t); }
    }

    /**
     * Unregisters all global hotkeys and clears the callback.
     */
    public static void hotkeyUnregisterAll() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = (MemorySegment) h_hotkey_unregister_all.invokeExact(
                    (SegmentAllocator) arena);
            checkResult(result, "jux_robot_hotkey_unregister_all");
        } catch (RuntimeException e) { throw e; }
        catch (Throwable t) { throw new RuntimeException("hotkeyUnregisterAll failed", t); }
    }

    // ── Utility ─────────────────────────────────────────────────

    /**
     * Sleeps for the specified number of milliseconds.
     *
     * @param millis the duration in milliseconds
     */
    public static void delay(int millis) {
        try {
            h_delay.invokeExact(millis);
        } catch (Throwable t) {
            throw new RuntimeException("delay failed", t);
        }
    }
}
