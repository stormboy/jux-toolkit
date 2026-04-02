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

import java.util.Objects;

/**
 * An immutable RGBA color value with components in the 0–255 range.
 *
 * <p>This record is used throughout the Robot API to represent pixel colors
 * from screen captures and pixel sampling. It provides conversion utilities
 * for common color formats (hex string, ARGB integer, RGBA integer).</p>
 *
 * @param red   the red component (0–255)
 * @param green the green component (0–255)
 * @param blue  the blue component (0–255)
 * @param alpha the alpha component (0–255, where 255 = fully opaque)
 *
 * @author XDSSWAR
 * Created on 04/02/2026
 * Project: jux-toolkit
 */
public record Color(int red, int green, int blue, int alpha) {

    /**
     * Compact constructor that validates all components are in the 0–255 range.
     *
     * @throws IllegalArgumentException if any component is outside 0–255
     */
    public Color {
        if (red < 0 || red > 255) {
            throw new IllegalArgumentException("red out of range [0, 255]: " + red);
        }
        if (green < 0 || green > 255) {
            throw new IllegalArgumentException("green out of range [0, 255]: " + green);
        }
        if (blue < 0 || blue > 255) {
            throw new IllegalArgumentException("blue out of range [0, 255]: " + blue);
        }
        if (alpha < 0 || alpha > 255) {
            throw new IllegalArgumentException("alpha out of range [0, 255]: " + alpha);
        }
    }

    /**
     * Creates a fully opaque color from RGB components.
     *
     * @param red   the red component (0–255)
     * @param green the green component (0–255)
     * @param blue  the blue component (0–255)
     * @return a new {@code Color} with alpha 255
     */
    public static Color rgb(int red, int green, int blue) {
        return new Color(red, green, blue, 255);
    }

    /**
     * Converts this color to a hex string in the format {@code #RRGGBBAA}.
     *
     * @return the hex representation (e.g. {@code "#FF0000FF"} for opaque red)
     */
    public String toHex() {
        return String.format("#%02X%02X%02X%02X", red, green, blue, alpha);
    }

    /**
     * Converts this color to a hex string in the format {@code #RRGGBB},
     * discarding the alpha channel.
     *
     * @return the hex representation without alpha (e.g. {@code "#FF0000"})
     */
    public String toHexRgb() {
        return String.format("#%02X%02X%02X", red, green, blue);
    }

    /**
     * Packs this color into a 32-bit ARGB integer.
     *
     * <p>Bit layout: {@code [AAAA AAAA | RRRR RRRR | GGGG GGGG | BBBB BBBB]}</p>
     *
     * @return the ARGB integer
     */
    public int toArgb() {
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    /**
     * Packs this color into a 32-bit RGBA integer.
     *
     * <p>Bit layout: {@code [RRRR RRRR | GGGG GGGG | BBBB BBBB | AAAA AAAA]}</p>
     *
     * @return the RGBA integer
     */
    public int toRgba() {
        return (red << 24) | (green << 16) | (blue << 8) | alpha;
    }

    /**
     * Creates a {@code Color} from a hex string.
     *
     * <p>Accepted formats: {@code "#RRGGBB"}, {@code "#RRGGBBAA"},
     * {@code "RRGGBB"}, {@code "RRGGBBAA"}.</p>
     *
     * @param hex the hex string
     * @return the parsed color
     * @throws NullPointerException     if {@code hex} is null
     * @throws IllegalArgumentException if the format is invalid
     */
    public static Color fromHex(String hex) {
        Objects.requireNonNull(hex, "hex");
        String h = hex.startsWith("#") ? hex.substring(1) : hex;

        return switch (h.length()) {
            case 6 -> new Color(
                    Integer.parseInt(h.substring(0, 2), 16),
                    Integer.parseInt(h.substring(2, 4), 16),
                    Integer.parseInt(h.substring(4, 6), 16),
                    255
            );
            case 8 -> new Color(
                    Integer.parseInt(h.substring(0, 2), 16),
                    Integer.parseInt(h.substring(2, 4), 16),
                    Integer.parseInt(h.substring(4, 6), 16),
                    Integer.parseInt(h.substring(6, 8), 16)
            );
            default -> throw new IllegalArgumentException(
                    "invalid hex color format: \"" + hex + "\" (expected 6 or 8 hex digits)"
            );
        };
    }

    /**
     * Creates a {@code Color} from a 32-bit ARGB integer.
     *
     * @param argb the ARGB integer
     * @return the color
     */
    public static Color fromArgb(int argb) {
        return new Color(
                (argb >> 16) & 0xFF,
                (argb >> 8) & 0xFF,
                argb & 0xFF,
                (argb >> 24) & 0xFF
        );
    }

    /**
     * Creates a {@code Color} from a 32-bit RGBA integer.
     *
     * @param rgba the RGBA integer
     * @return the color
     */
    public static Color fromRgba(int rgba) {
        return new Color(
                (rgba >> 24) & 0xFF,
                (rgba >> 16) & 0xFF,
                (rgba >> 8) & 0xFF,
                rgba & 0xFF
        );
    }

    @Override
    public String toString() {
        return "Color[r=" + red + ", g=" + green + ", b=" + blue + ", a=" + alpha + "]";
    }
}
