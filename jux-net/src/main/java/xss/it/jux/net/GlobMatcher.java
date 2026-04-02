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

package xss.it.jux.net;

import java.util.regex.Pattern;

/**
 * Safe glob-to-regex pattern matching utility. Properly escapes all regex
 * metacharacters except {@code *} (any sequence) and {@code ?} (single char),
 * preventing ReDoS (Regular Expression Denial of Service) attacks.
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
public final class GlobMatcher {

    private GlobMatcher() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Tests whether the given text matches the glob pattern.
     * {@code *} matches any sequence of characters, {@code ?} matches exactly one character.
     * All other characters are treated as literals (regex metacharacters are escaped).
     *
     * @param text    the text to match
     * @param pattern the glob pattern
     * @return {@code true} if the text matches the pattern
     */
    public static boolean matches(String text, String pattern) {
        StringBuilder regex = new StringBuilder("^");
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            switch (c) {
                case '*' -> regex.append(".*");
                case '?' -> regex.append('.');
                default -> regex.append(Pattern.quote(String.valueOf(c)));
            }
        }
        regex.append('$');
        return Pattern.compile(regex.toString()).matcher(text).matches();
    }
}
