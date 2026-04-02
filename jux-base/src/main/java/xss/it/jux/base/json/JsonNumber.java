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

/**
 * Represents a JSON number value. The number is stored internally as its
 * original string representation to avoid precision loss during parsing.
 * Conversion to Java numeric types happens on demand via the {@code as*} methods.
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 */
@SuppressWarnings("serial")
class JsonNumber extends JsonValue {

    private final String string;

    /**
     * Creates a new JSON number from its string representation.
     *
     * @param string the numeric string (e.g. {@code "42"}, {@code "3.14"}, {@code "1e10"})
     * @throws NullPointerException if {@code string} is {@code null}
     */
    JsonNumber(String string) {
        if (string == null) {
            throw new NullPointerException("string is null");
        }
        this.string = string;
    }

    @Override
    public String toString() {
        return string;
    }

    @Override
    void write(JsonWriter writer) throws IOException {
        writer.writeNumber(string);
    }

    @Override
    public boolean isNumber() {
        return true;
    }

    @Override
    public int asInt() {
        return Integer.parseInt(string, 10);
    }

    @Override
    public long asLong() {
        return Long.parseLong(string, 10);
    }

    @Override
    public float asFloat() {
        return Float.parseFloat(string);
    }

    @Override
    public double asDouble() {
        return Double.parseDouble(string);
    }

    @Override
    public int hashCode() {
        return string.hashCode();
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (object == null) {
            return false;
        }
        if (getClass() != object.getClass()) {
            return false;
        }
        JsonNumber other = (JsonNumber) object;
        return string.equals(other.string);
    }
}
