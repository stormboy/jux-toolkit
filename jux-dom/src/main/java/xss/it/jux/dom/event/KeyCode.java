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

package xss.it.jux.dom.event;

import java.util.HashMap;
import java.util.Map;

/**
 * Type-safe enumeration of keyboard key codes, modeled after the
 * <a href="https://developer.mozilla.org/en-US/docs/Web/API/KeyboardEvent/key/Key_Values">
 * Web KeyboardEvent key values</a> and legacy numeric key codes.
 *
 * <p>Each constant carries both the DOM {@code key} string (e.g., {@code "Enter"})
 * and the legacy numeric {@code keyCode} (e.g., {@code 13}). This allows
 * type-safe comparisons in event handlers:</p>
 *
 * <pre>{@code
 * doc.byId("input").addEventHandler(KeyEvent.KEYDOWN, e -> {
 *     if (e.getKeyCode() == KeyCode.ENTER) {
 *         submitForm();
 *     }
 *     if (e.getKeyCode() == KeyCode.ESCAPE) {
 *         cancel();
 *     }
 *     if (e.getKeyCode() == KeyCode.S && e.isCtrlKey()) {
 *         save();
 *     }
 * });
 * }</pre>
 *
 * <p>You can also match by key name:</p>
 * <pre>{@code
 * KeyCode code = KeyCode.fromKey("Enter");   // KeyCode.ENTER
 * KeyCode code = KeyCode.fromKeyCode(13);    // KeyCode.ENTER
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
public enum KeyCode {

    // ── Modifier Keys ───────────────────────────────────────────────

    /** The Shift key. */
    SHIFT("Shift", 16),

    /** The Control key. */
    CONTROL("Control", 17),

    /** The Alt key (Option on macOS). */
    ALT("Alt", 18),

    /** The Meta key (Cmd on macOS, Win on Windows). */
    META("Meta", 91),

    /** The Caps Lock key. */
    CAPS_LOCK("CapsLock", 20),

    /** The Num Lock key. */
    NUM_LOCK("NumLock", 144),

    /** The Scroll Lock key. */
    SCROLL_LOCK("ScrollLock", 145),

    // ── Whitespace & Navigation ─────────────────────────────────────

    /** The Enter (Return) key. */
    ENTER("Enter", 13),

    /** The Tab key. */
    TAB("Tab", 9),

    /** The Space bar. */
    SPACE(" ", 32),

    /** The Backspace key. */
    BACKSPACE("Backspace", 8),

    /** The Delete key. */
    DELETE("Delete", 46),

    /** The Insert key. */
    INSERT("Insert", 45),

    /** The Escape key. */
    ESCAPE("Escape", 27),

    // ── Arrow Keys ──────────────────────────────────────────────────

    /** The left arrow key. */
    ARROW_LEFT("ArrowLeft", 37),

    /** The up arrow key. */
    ARROW_UP("ArrowUp", 38),

    /** The right arrow key. */
    ARROW_RIGHT("ArrowRight", 39),

    /** The down arrow key. */
    ARROW_DOWN("ArrowDown", 40),

    // ── Navigation ──────────────────────────────────────────────────

    /** The Home key. */
    HOME("Home", 36),

    /** The End key. */
    END("End", 35),

    /** The Page Up key. */
    PAGE_UP("PageUp", 33),

    /** The Page Down key. */
    PAGE_DOWN("PageDown", 34),

    // ── Function Keys ───────────────────────────────────────────────

    /** The F1 key. */
    F1("F1", 112),

    /** The F2 key. */
    F2("F2", 113),

    /** The F3 key. */
    F3("F3", 114),

    /** The F4 key. */
    F4("F4", 115),

    /** The F5 key. */
    F5("F5", 116),

    /** The F6 key. */
    F6("F6", 117),

    /** The F7 key. */
    F7("F7", 118),

    /** The F8 key. */
    F8("F8", 119),

    /** The F9 key. */
    F9("F9", 120),

    /** The F10 key. */
    F10("F10", 121),

    /** The F11 key. */
    F11("F11", 122),

    /** The F12 key. */
    F12("F12", 123),

    // ── Digit Keys (top row) ────────────────────────────────────────

    /** The 0 key. */
    DIGIT_0("0", 48),

    /** The 1 key. */
    DIGIT_1("1", 49),

    /** The 2 key. */
    DIGIT_2("2", 50),

    /** The 3 key. */
    DIGIT_3("3", 51),

    /** The 4 key. */
    DIGIT_4("4", 52),

    /** The 5 key. */
    DIGIT_5("5", 53),

    /** The 6 key. */
    DIGIT_6("6", 54),

    /** The 7 key. */
    DIGIT_7("7", 55),

    /** The 8 key. */
    DIGIT_8("8", 56),

    /** The 9 key. */
    DIGIT_9("9", 57),

    // ── Letter Keys ─────────────────────────────────────────────────

    /** The A key. */
    A("a", 65),

    /** The B key. */
    B("b", 66),

    /** The C key. */
    C("c", 67),

    /** The D key. */
    D("d", 68),

    /** The E key. */
    E("e", 69),

    /** The F key. */
    F("f", 70),

    /** The G key. */
    G("g", 71),

    /** The H key. */
    H("h", 72),

    /** The I key. */
    I("i", 73),

    /** The J key. */
    J("j", 74),

    /** The K key. */
    K("k", 75),

    /** The L key. */
    L("l", 76),

    /** The M key. */
    M("m", 77),

    /** The N key. */
    N("n", 78),

    /** The O key. */
    O("o", 79),

    /** The P key. */
    P("p", 80),

    /** The Q key. */
    Q("q", 81),

    /** The R key. */
    R("r", 82),

    /** The S key. */
    S("s", 83),

    /** The T key. */
    T("t", 84),

    /** The U key. */
    U("u", 85),

    /** The V key. */
    V("v", 86),

    /** The W key. */
    W("w", 87),

    /** The X key. */
    X("x", 88),

    /** The Y key. */
    Y("y", 89),

    /** The Z key. */
    Z("z", 90),

    // ── Numpad Keys ─────────────────────────────────────────────────

    /** Numpad 0. */
    NUMPAD_0("0", 96),

    /** Numpad 1. */
    NUMPAD_1("1", 97),

    /** Numpad 2. */
    NUMPAD_2("2", 98),

    /** Numpad 3. */
    NUMPAD_3("3", 99),

    /** Numpad 4. */
    NUMPAD_4("4", 100),

    /** Numpad 5. */
    NUMPAD_5("5", 101),

    /** Numpad 6. */
    NUMPAD_6("6", 102),

    /** Numpad 7. */
    NUMPAD_7("7", 103),

    /** Numpad 8. */
    NUMPAD_8("8", 104),

    /** Numpad 9. */
    NUMPAD_9("9", 105),

    /** Numpad multiply (*). */
    NUMPAD_MULTIPLY("*", 106),

    /** Numpad add (+). */
    NUMPAD_ADD("+", 107),

    /** Numpad subtract (-). */
    NUMPAD_SUBTRACT("-", 109),

    /** Numpad decimal (.). */
    NUMPAD_DECIMAL(".", 110),

    /** Numpad divide (/). */
    NUMPAD_DIVIDE("/", 111),

    // ── Punctuation & Symbol Keys ───────────────────────────────────

    /** The semicolon key (;). */
    SEMICOLON(";", 186),

    /** The equals key (=). */
    EQUALS("=", 187),

    /** The comma key (,). */
    COMMA(",", 188),

    /** The minus/hyphen key (-). */
    MINUS("-", 189),

    /** The period key (.). */
    PERIOD(".", 190),

    /** The forward slash key (/). */
    SLASH("/", 191),

    /** The backtick/grave accent key (`). */
    BACKQUOTE("`", 192),

    /** The open bracket key ([). */
    BRACKET_LEFT("[", 219),

    /** The backslash key (\). */
    BACKSLASH("\\", 220),

    /** The close bracket key (]). */
    BRACKET_RIGHT("]", 221),

    /** The single quote key ('). */
    QUOTE("'", 222),

    // ── Media & Special Keys ────────────────────────────────────────

    /** The Print Screen key. */
    PRINT_SCREEN("PrintScreen", 44),

    /** The Pause key. */
    PAUSE("Pause", 19),

    /** The Context Menu key. */
    CONTEXT_MENU("ContextMenu", 93),

    /** An unrecognized key. */
    UNDEFINED("Unidentified", 0);

    // ── Instance Fields ─────────────────────────────────────────────

    /** The DOM key value string (e.g., {@code "Enter"}, {@code "a"}). */
    private final String key;

    /** The legacy numeric key code (e.g., {@code 13} for Enter). */
    private final int code;

    // ── Lookup Tables (built once at class load) ────────────────────

    /** Lookup by legacy numeric key code. */
    private static final Map<Integer, KeyCode> BY_CODE = new HashMap<>();

    /** Lookup by DOM key string (case-insensitive). */
    private static final Map<String, KeyCode> BY_KEY = new HashMap<>();

    static {
        for (KeyCode kc : values()) {
            BY_CODE.putIfAbsent(kc.code, kc);
            BY_KEY.putIfAbsent(kc.key.toLowerCase(), kc);
        }
    }

    /**
     * Creates a KeyCode constant.
     *
     * @param key  the DOM key value string
     * @param code the legacy numeric key code
     */
    KeyCode(String key, int code) {
        this.key = key;
        this.code = code;
    }

    /**
     * Returns the DOM key value string (e.g., {@code "Enter"}, {@code "a"}).
     *
     * @return the key string
     */
    public String getKey() {
        return key;
    }

    /**
     * Returns the legacy numeric key code (e.g., {@code 13} for Enter).
     *
     * <p>This value can be compared directly with {@link KeyEvent#getKeyCode()}:</p>
     * <pre>{@code
     * if (event.getKeyCode() == KeyCode.ENTER.getCode()) { ... }
     * }</pre>
     *
     * @return the numeric key code
     */
    public int getCode() {
        return code;
    }

    /**
     * Matches this key code against a {@link KeyEvent}'s key code.
     *
     * <pre>{@code
     * if (KeyCode.ENTER.match(event)) { submitForm(); }
     * if (KeyCode.S.match(event) && event.isCtrlKey()) { save(); }
     * }</pre>
     *
     * @param event the key event to check; must not be {@code null}
     * @return {@code true} if this key code matches the event's key code
     */
    public boolean match(KeyEvent event) {
        return event.getKeyCode() == this.code;
    }

    /**
     * Looks up a {@code KeyCode} by its legacy numeric key code.
     *
     * @param keyCode the numeric key code
     * @return the matching {@code KeyCode}, or {@link #UNDEFINED} if not found
     */
    public static KeyCode fromKeyCode(int keyCode) {
        return BY_CODE.getOrDefault(keyCode, UNDEFINED);
    }

    /**
     * Looks up a {@code KeyCode} by its DOM key string (case-insensitive).
     *
     * @param key the DOM key string (e.g., {@code "Enter"}, {@code "a"})
     * @return the matching {@code KeyCode}, or {@link #UNDEFINED} if not found
     */
    public static KeyCode fromKey(String key) {
        if (key == null) return UNDEFINED;
        return BY_KEY.getOrDefault(key.toLowerCase(), UNDEFINED);
    }

    @Override
    public String toString() {
        return name() + "(key=\"" + key + "\", code=" + code + ")";
    }
}
