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

package xss.it.jux.base.json;

import java.io.IOException;
import java.io.Writer;

/**
 * Writes JSON tokens to a {@link Writer}. Handles string escaping according
 * to the JSON specification (RFC 7159), including proper escaping of control
 * characters and the Unicode line/paragraph separators U+2028 and U+2029.
 *
 * <p>Subclasses (e.g. the pretty-print writer in {@link PrettyPrint}) can
 * override the structural token methods to insert whitespace and indentation.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 */
class JsonWriter {

    /** Upper bound (inclusive) of the ASCII control character range. */
    private static final int CONTROL_CHARACTERS_END = 0x001f;

    // Pre-allocated escape sequences for common characters
    private static final char[] QUOT_CHARS = {'\\', '"'};
    private static final char[] BS_CHARS = {'\\', '\\'};
    private static final char[] LF_CHARS = {'\\', 'n'};
    private static final char[] CR_CHARS = {'\\', 'r'};
    private static final char[] TAB_CHARS = {'\\', 't'};
    private static final char[] UNICODE_2028_CHARS = {'\\', 'u', '2', '0', '2', '8'};
    private static final char[] UNICODE_2029_CHARS = {'\\', 'u', '2', '0', '2', '9'};
    private static final char[] HEX_DIGITS = {
        '0', '1', '2', '3', '4', '5', '6', '7',
        '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'
    };

    /** The underlying writer that receives the JSON output. */
    protected final Writer writer;

    /**
     * Creates a new JSON writer that writes to the given writer.
     *
     * @param writer the target writer
     */
    JsonWriter(Writer writer) {
        this.writer = writer;
    }

    /** Writes a literal token ({@code null}, {@code true}, or {@code false}). */
    protected void writeLiteral(String value) throws IOException {
        writer.write(value);
    }

    /** Writes a numeric value as its string representation. */
    protected void writeNumber(String string) throws IOException {
        writer.write(string);
    }

    /** Writes a string value enclosed in double quotes with proper escaping. */
    protected void writeString(String string) throws IOException {
        writer.write('"');
        writeJsonString(string);
        writer.write('"');
    }

    /** Writes the opening bracket of a JSON array: {@code [}. */
    protected void writeArrayOpen() throws IOException {
        writer.write('[');
    }

    /** Writes the closing bracket of a JSON array: {@code ]}. */
    protected void writeArrayClose() throws IOException {
        writer.write(']');
    }

    /** Writes the separator between array elements: {@code ,}. */
    protected void writeArraySeparator() throws IOException {
        writer.write(',');
    }

    /** Writes the opening brace of a JSON object: <code>{</code>. */
    protected void writeObjectOpen() throws IOException {
        writer.write('{');
    }

    /** Writes the closing brace of a JSON object: <code>}</code>. */
    protected void writeObjectClose() throws IOException {
        writer.write('}');
    }

    /** Writes an object member name enclosed in double quotes with proper escaping. */
    protected void writeMemberName(String name) throws IOException {
        writer.write('"');
        writeJsonString(name);
        writer.write('"');
    }

    /** Writes the separator between a member name and its value: {@code :}. */
    protected void writeMemberSeparator() throws IOException {
        writer.write(':');
    }

    /** Writes the separator between object members: {@code ,}. */
    protected void writeObjectSeparator() throws IOException {
        writer.write(',');
    }

    /**
     * Writes a string with all characters requiring escaping replaced by their
     * JSON escape sequences. This does not write the surrounding quotes.
     *
     * @param string the string to escape and write
     * @throws IOException if writing fails
     */
    protected void writeJsonString(String string) throws IOException {
        int length = string.length();
        int start = 0;
        for (int index = 0; index < length; index++) {
            char[] replacement = getReplacementChars(string.charAt(index));
            if (replacement != null) {
                writer.write(string, start, index - start);
                writer.write(replacement);
                start = index + 1;
            }
        }
        writer.write(string, start, length - start);
    }

    /**
     * Returns the escape sequence for the given character, or {@code null}
     * if the character does not need escaping.
     */
    private static char[] getReplacementChars(char ch) {
        if (ch > '\\') {
            if (ch < '\u2028' || ch > '\u2029') {
                return null;
            }
            return ch == '\u2028' ? UNICODE_2028_CHARS : UNICODE_2029_CHARS;
        }
        if (ch == '\\') {
            return BS_CHARS;
        }
        if (ch > '"') {
            return null;
        }
        if (ch == '"') {
            return QUOT_CHARS;
        }
        if (ch > CONTROL_CHARACTERS_END) {
            return null;
        }
        if (ch == '\n') {
            return LF_CHARS;
        }
        if (ch == '\r') {
            return CR_CHARS;
        }
        if (ch == '\t') {
            return TAB_CHARS;
        }
        return new char[]{'\\', 'u', '0', '0', HEX_DIGITS[ch >> 4 & 0x000f], HEX_DIGITS[ch & 0x000f]};
    }
}
