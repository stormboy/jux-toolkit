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

import java.io.Writer;

/**
 * Controls the formatting of JSON output. Use one of the predefined constants
 * or obtain a custom configuration from {@link PrettyPrint}.
 *
 * <p>Example usage:</p>
 * <pre>{@code
 * // Minimal (default) — no extra whitespace
 * String compact = jsonValue.toString(WriterConfig.MINIMAL);
 *
 * // Pretty-printed with 2-space indentation
 * String pretty = jsonValue.toString(WriterConfig.PRETTY_PRINT);
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 */
public abstract class WriterConfig {

    /** Creates a new {@code WriterConfig}. */
    protected WriterConfig() {}

    /**
     * Writes JSON in its minimal form without any additional whitespace.
     * This is the default configuration.
     */
    public static WriterConfig MINIMAL = new WriterConfig() {
        @Override
        JsonWriter createWriter(Writer writer) {
            return new JsonWriter(writer);
        }
    };

    /**
     * Writes JSON in pretty-printed form with each value on a separate line
     * and an indentation of two spaces.
     */
    public static WriterConfig PRETTY_PRINT = PrettyPrint.indentWithSpaces(2);

    /**
     * Creates a {@link JsonWriter} configured for this output format.
     *
     * @param writer the underlying writer to write JSON to
     * @return a configured JSON writer
     */
    abstract JsonWriter createWriter(Writer writer);
}
