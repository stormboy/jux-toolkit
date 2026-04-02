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

/**
 * An immutable representation of a position in the parsed JSON text.
 *
 * <p>Instances are created by the {@link JsonParser} and attached to
 * {@link ParseException}s so callers can pinpoint exactly where a
 * syntax error occurred.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 */
public class Location {

    /** The absolute character offset from the start of the input, starting at 0. */
    public final int offset;

    /** The line number in the input, starting at 1. */
    public final int line;

    /** The column number within the line, starting at 1. */
    public final int column;

    /**
     * Creates a new location.
     *
     * @param offset the absolute character offset (0-based)
     * @param line   the line number (1-based)
     * @param column the column number (1-based)
     */
    Location(int offset, int line, int column) {
        this.offset = offset;
        this.column = column;
        this.line = line;
    }

    /**
     * Returns a human-readable string in the form {@code "line:column"}.
     *
     * @return the location as {@code "line:column"}
     */
    @Override
    public String toString() {
        return line + ":" + column;
    }

    @Override
    public int hashCode() {
        return offset;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        Location other = (Location) obj;
        return offset == other.offset && column == other.column && line == other.line;
    }
}
