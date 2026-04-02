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

package com.xss.it.jux.dom;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import xss.it.jux.dom.DomRect;

/**
 * Parses a JSON string produced by {@code getBoundingClientRect()} into a
 * {@link DomRect} record.
 *
 * <p>Uses simple regex extraction to avoid pulling in a JSON library for
 * this single use case.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
final class DomRectParser {

    /**
     * Pattern matching a numeric JSON field value.
     */
    private static final Pattern NUM = Pattern.compile("\"?(\\w+)\"?\\s*:\\s*(-?[\\d.]+)");

    /**
     * Private constructor to prevent instantiation.
     */
    private DomRectParser() {}

    /**
     * Parses a JSON string into a {@link DomRect}.
     *
     * @param json the JSON string containing x, y, width, height, top, right, bottom, left
     * @return the parsed {@link DomRect}
     */
    static DomRect parse(String json) {
        double x = 0, y = 0, w = 0, h = 0, top = 0, right = 0, bottom = 0, left = 0;
        Matcher m = NUM.matcher(json);
        while (m.find()) {
            String key = m.group(1);
            double val = Double.parseDouble(m.group(2));
            switch (key) {
                case "x" -> x = val;
                case "y" -> y = val;
                case "width" -> w = val;
                case "height" -> h = val;
                case "top" -> top = val;
                case "right" -> right = val;
                case "bottom" -> bottom = val;
                case "left" -> left = val;
                default -> { /* ignore unknown fields */ }
            }
        }
        return new DomRect(x, y, w, h, top, right, bottom, left);
    }
}
