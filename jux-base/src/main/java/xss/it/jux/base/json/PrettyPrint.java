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
import java.util.Arrays;

/**
 * A {@link WriterConfig} that produces human-readable JSON output by inserting
 * whitespace between values, after commas, and after colons.
 *
 * <p>Example usage:</p>
 * <pre>{@code
 * // Pretty-print with 4-space indentation
 * jsonValue.writeTo(writer, PrettyPrint.indentWithSpaces(4));
 *
 * // Single-line with spaces between elements (no newlines)
 * jsonValue.writeTo(writer, PrettyPrint.singleLine());
 *
 * // Tab indentation
 * jsonValue.writeTo(writer, PrettyPrint.indentWithTabs());
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 */
public class PrettyPrint extends WriterConfig {

    private final char[] indentChars;

    /**
     * Creates a new pretty-print configuration with the given indentation characters.
     *
     * @param indentChars the characters to use for one level of indentation,
     *                    or {@code null} for single-line mode (spaces only, no newlines)
     */
    protected PrettyPrint(char[] indentChars) {
        this.indentChars = indentChars;
    }

    /**
     * Returns a configuration that inserts spaces between values but does
     * <strong>not</strong> break lines. Useful for slightly more readable
     * single-line output.
     *
     * @return a single-line pretty-print configuration
     */
    public static PrettyPrint singleLine() {
        return new PrettyPrint(null);
    }

    /**
     * Returns a configuration that prints every value on a separate line,
     * indented with the given number of spaces per nesting level.
     *
     * @param number the number of spaces per indentation level (must be &ge; 0)
     * @return a pretty-print configuration with space indentation
     * @throws IllegalArgumentException if {@code number} is negative
     */
    public static PrettyPrint indentWithSpaces(int number) {
        if (number < 0) {
            throw new IllegalArgumentException("number is negative");
        }
        char[] chars = new char[number];
        Arrays.fill(chars, ' ');
        return new PrettyPrint(chars);
    }

    /**
     * Returns a configuration that prints every value on a separate line,
     * indented with one tab character per nesting level.
     *
     * @return a pretty-print configuration with tab indentation
     */
    public static PrettyPrint indentWithTabs() {
        return new PrettyPrint(new char[]{'\t'});
    }

    @Override
    JsonWriter createWriter(Writer writer) {
        return new PrettyPrintWriter(writer, indentChars);
    }

    /**
     * A specialized JSON writer that inserts newlines and indentation
     * between structural tokens.
     */
    private static class PrettyPrintWriter extends JsonWriter {

        private final char[] indentChars;
        private int indent;

        private PrettyPrintWriter(Writer writer, char[] indentChars) {
            super(writer);
            this.indentChars = indentChars;
        }

        @Override
        protected void writeArrayOpen() throws IOException {
            indent++;
            writer.write('[');
            writeNewLine();
        }

        @Override
        protected void writeArrayClose() throws IOException {
            indent--;
            writeNewLine();
            writer.write(']');
        }

        @Override
        protected void writeArraySeparator() throws IOException {
            writer.write(',');
            if (!writeNewLine()) {
                writer.write(' ');
            }
        }

        @Override
        protected void writeObjectOpen() throws IOException {
            indent++;
            writer.write('{');
            writeNewLine();
        }

        @Override
        protected void writeObjectClose() throws IOException {
            indent--;
            writeNewLine();
            writer.write('}');
        }

        @Override
        protected void writeMemberSeparator() throws IOException {
            writer.write(':');
            writer.write(' ');
        }

        @Override
        protected void writeObjectSeparator() throws IOException {
            writer.write(',');
            if (!writeNewLine()) {
                writer.write(' ');
            }
        }

        /**
         * Writes a newline followed by the current indentation.
         *
         * @return {@code true} if a newline was written, {@code false} if
         *         this is single-line mode (no indent chars)
         */
        private boolean writeNewLine() throws IOException {
            if (indentChars == null) {
                return false;
            }
            writer.write('\n');
            for (int i = 0; i < indent; i++) {
                writer.write(indentChars);
            }
            return true;
        }
    }
}
