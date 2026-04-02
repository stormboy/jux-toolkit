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
 * Represents a JSON string value. The string is stored in its unescaped
 * Java form; escaping is handled by {@link JsonWriter} during serialization.
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 */
@SuppressWarnings("serial")
class JsonString extends JsonValue {

    private final String string;

    /**
     * Creates a new JSON string value.
     *
     * @param string the string value (unescaped)
     * @throws NullPointerException if {@code string} is {@code null}
     */
    JsonString(String string) {
        if (string == null) {
            throw new NullPointerException("string is null");
        }
        this.string = string;
    }

    @Override
    void write(JsonWriter writer) throws IOException {
        writer.writeString(string);
    }

    @Override
    public boolean isString() {
        return true;
    }

    @Override
    public String asString() {
        return string;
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
        JsonString other = (JsonString) object;
        return string.equals(other.string);
    }
}
