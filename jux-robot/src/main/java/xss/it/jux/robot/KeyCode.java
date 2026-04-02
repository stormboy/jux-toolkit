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

package xss.it.jux.robot;

/**
 * Platform-agnostic key codes for use with {@link Robot} keyboard operations.
 *
 * <p>Each constant carries a numeric {@link #nativeCode()} that is sent to the
 * native Rust layer, which translates it to the appropriate platform-specific
 * key identifier. The codes represent <em>physical key positions</em>, not
 * characters — for typing text strings, use {@link Robot#typeText(String)}
 * instead.</p>
 *
 * <p>The native codes are in sync with the Rust {@code map_keycode()} function
 * in {@code c-abi/src/robot/keyboard.rs}.</p>
 *
 * @author XDSSWAR
 * Created on 04/02/2026
 * Project: jux-toolkit
 */
public enum KeyCode {

    // ── Letters (1–26) ──────────────────────────────────────────

    /** The A key. */
    A(1),
    /** The B key. */
    B(2),
    /** The C key. */
    C(3),
    /** The D key. */
    D(4),
    /** The E key. */
    E(5),
    /** The F key. */
    F(6),
    /** The G key. */
    G(7),
    /** The H key. */
    H(8),
    /** The I key. */
    I(9),
    /** The J key. */
    J(10),
    /** The K key. */
    K(11),
    /** The L key. */
    L(12),
    /** The M key. */
    M(13),
    /** The N key. */
    N(14),
    /** The O key. */
    O(15),
    /** The P key. */
    P(16),
    /** The Q key. */
    Q(17),
    /** The R key. */
    R(18),
    /** The S key. */
    S(19),
    /** The T key. */
    T(20),
    /** The U key. */
    U(21),
    /** The V key. */
    V(22),
    /** The W key. */
    W(23),
    /** The X key. */
    X(24),
    /** The Y key. */
    Y(25),
    /** The Z key. */
    Z(26),

    // ── Digits (27–36) ─────────────────────────────────────────

    /** The 0 key (top row). */
    DIGIT_0(27),
    /** The 1 key (top row). */
    DIGIT_1(28),
    /** The 2 key (top row). */
    DIGIT_2(29),
    /** The 3 key (top row). */
    DIGIT_3(30),
    /** The 4 key (top row). */
    DIGIT_4(31),
    /** The 5 key (top row). */
    DIGIT_5(32),
    /** The 6 key (top row). */
    DIGIT_6(33),
    /** The 7 key (top row). */
    DIGIT_7(34),
    /** The 8 key (top row). */
    DIGIT_8(35),
    /** The 9 key (top row). */
    DIGIT_9(36),

    // ── Function keys (37–60) ──────────────────────────────────

    /** Function key F1. */
    F1(37),
    /** Function key F2. */
    F2(38),
    /** Function key F3. */
    F3(39),
    /** Function key F4. */
    F4(40),
    /** Function key F5. */
    F5(41),
    /** Function key F6. */
    F6(42),
    /** Function key F7. */
    F7(43),
    /** Function key F8. */
    F8(44),
    /** Function key F9. */
    F9(45),
    /** Function key F10. */
    F10(46),
    /** Function key F11. */
    F11(47),
    /** Function key F12. */
    F12(48),
    /** Function key F13. */
    F13(49),
    /** Function key F14. */
    F14(50),
    /** Function key F15. */
    F15(51),
    /** Function key F16. */
    F16(52),
    /** Function key F17. */
    F17(53),
    /** Function key F18. */
    F18(54),
    /** Function key F19. */
    F19(55),
    /** Function key F20. */
    F20(56),
    /** Function key F21. */
    F21(57),
    /** Function key F22. */
    F22(58),
    /** Function key F23. */
    F23(59),
    /** Function key F24. */
    F24(60),

    // ── Modifiers (61–68) ──────────────────────────────────────

    /** Left Shift key. */
    SHIFT_LEFT(61),
    /** Right Shift key. */
    SHIFT_RIGHT(62),
    /** Left Control key. */
    CONTROL_LEFT(63),
    /** Right Control key. */
    CONTROL_RIGHT(64),
    /** Left Alt key (Option on macOS). */
    ALT_LEFT(65),
    /** Right Alt key (AltGr on some layouts, Option on macOS). */
    ALT_RIGHT(66),
    /** Left Meta key (Windows key / Command on macOS). */
    META_LEFT(67),
    /** Right Meta key (Windows key / Command on macOS). */
    META_RIGHT(68),

    // ── Navigation (69–76) ─────────────────────────────────────

    /** Home key. */
    HOME(69),
    /** End key. */
    END(70),
    /** Page Up key. */
    PAGE_UP(71),
    /** Page Down key. */
    PAGE_DOWN(72),
    /** Up arrow key. */
    UP(73),
    /** Down arrow key. */
    DOWN(74),
    /** Left arrow key. */
    LEFT(75),
    /** Right arrow key. */
    RIGHT(76),

    // ── Editing (77–83) ────────────────────────────────────────

    /** Backspace key. */
    BACKSPACE(77),
    /** Delete key. */
    DELETE(78),
    /** Insert key (Help on some macOS keyboards). */
    INSERT(79),
    /** Tab key. */
    TAB(80),
    /** Enter / Return key. */
    ENTER(81),
    /** Escape key. */
    ESCAPE(82),
    /** Space bar. */
    SPACE(83),

    // ── Symbols (84–94) ────────────────────────────────────────

    /** Comma key ({@code ,}). */
    COMMA(84),
    /** Period key ({@code .}). */
    PERIOD(85),
    /** Forward slash key ({@code /}). */
    SLASH(86),
    /** Semicolon key ({@code ;}). */
    SEMICOLON(87),
    /** Apostrophe / single quote key ({@code '}). */
    QUOTE(88),
    /** Left square bracket key ({@code [}). */
    BRACKET_LEFT(89),
    /** Right square bracket key ({@code ]}). */
    BRACKET_RIGHT(90),
    /** Backslash key ({@code \}). */
    BACKSLASH(91),
    /** Minus / hyphen key ({@code -}). */
    MINUS(92),
    /** Equals key ({@code =}). */
    EQUALS(93),
    /** Grave accent / backtick key ({@code `}). */
    GRAVE(94),

    // ── Lock keys (95–97) ──────────────────────────────────────

    /** Caps Lock key. */
    CAPS_LOCK(95),
    /** Num Lock key. */
    NUM_LOCK(96),
    /** Scroll Lock key. */
    SCROLL_LOCK(97),

    // ── Numpad (98–113) ────────────────────────────────────────

    /** Numpad 0 key. */
    NUMPAD_0(98),
    /** Numpad 1 key. */
    NUMPAD_1(99),
    /** Numpad 2 key. */
    NUMPAD_2(100),
    /** Numpad 3 key. */
    NUMPAD_3(101),
    /** Numpad 4 key. */
    NUMPAD_4(102),
    /** Numpad 5 key. */
    NUMPAD_5(103),
    /** Numpad 6 key. */
    NUMPAD_6(104),
    /** Numpad 7 key. */
    NUMPAD_7(105),
    /** Numpad 8 key. */
    NUMPAD_8(106),
    /** Numpad 9 key. */
    NUMPAD_9(107),
    /** Numpad plus key. */
    NUMPAD_ADD(108),
    /** Numpad minus key. */
    NUMPAD_SUBTRACT(109),
    /** Numpad multiply key. */
    NUMPAD_MULTIPLY(110),
    /** Numpad divide key. */
    NUMPAD_DIVIDE(111),
    /** Numpad decimal point key. */
    NUMPAD_DECIMAL(112),
    /** Numpad Enter key. */
    NUMPAD_ENTER(113),

    // ── Media (114–120) ────────────────────────────────────────

    /** Volume up key. */
    VOLUME_UP(114),
    /** Volume down key. */
    VOLUME_DOWN(115),
    /** Volume mute key. */
    VOLUME_MUTE(116),
    /** Media play/pause key. */
    MEDIA_PLAY_PAUSE(117),
    /** Media next track key. */
    MEDIA_NEXT(118),
    /** Media previous track key. */
    MEDIA_PREVIOUS(119),
    /** Media stop key. */
    MEDIA_STOP(120),

    // ── System (121–123) ───────────────────────────────────────

    /** Print Screen key. */
    PRINT_SCREEN(121),
    /** Pause / Break key. */
    PAUSE(122),
    /** Context menu key (application key). */
    CONTEXT_MENU(123);

    /** The native code sent to the Rust FFI layer. */
    private final int nativeCode;

    /**
     * Creates a key code with the given native code.
     *
     * @param nativeCode the native code for this key
     */
    KeyCode(int nativeCode) {
        this.nativeCode = nativeCode;
    }

    /**
     * Returns the native code for this key, sent directly to the Rust layer.
     *
     * @return the platform-agnostic native key code
     */
    public int nativeCode() {
        return nativeCode;
    }
}
