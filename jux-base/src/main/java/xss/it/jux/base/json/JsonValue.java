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
import java.io.Serializable;
import java.io.StringWriter;
import java.io.Writer;

/**
 * The abstract base class for all JSON values.
 *
 * <p>A {@code JsonValue} can be a JSON <strong>object</strong>, an <strong>array</strong>,
 * a <strong>number</strong>, a <strong>string</strong>, or one of the literals
 * <strong>true</strong>, <strong>false</strong>, and <strong>null</strong>.</p>
 *
 * <p>The literals are available as constants on {@link Json}: {@link Json#TRUE},
 * {@link Json#FALSE}, and {@link Json#NULL}.</p>
 *
 * <p>Use the type-checking methods ({@link #isObject()}, {@link #isArray()},
 * {@link #isString()}, {@link #isNumber()}, etc.) to determine the type, then
 * the conversion methods ({@link #asObject()}, {@link #asArray()},
 * {@link #asString()}, {@link #asInt()}, etc.) to extract the value.</p>
 *
 * <p>This class is <strong>not intended to be extended</strong> by client code.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 */
@SuppressWarnings("serial")
public abstract class JsonValue implements Serializable {

    /**
     * Package-private constructor prevents subclassing outside this package.
     */
    JsonValue() {
    }

    /**
     * Returns {@code true} if this value is a {@link JsonObject}.
     *
     * @return {@code true} if this value is a JSON object
     */
    public boolean isObject() {
        return false;
    }

    /**
     * Returns {@code true} if this value is a {@link JsonArray}.
     *
     * @return {@code true} if this value is a JSON array
     */
    public boolean isArray() {
        return false;
    }

    /**
     * Returns {@code true} if this value represents a JSON number.
     *
     * @return {@code true} if this value is a JSON number
     */
    public boolean isNumber() {
        return false;
    }

    /**
     * Returns {@code true} if this value represents a JSON string.
     *
     * @return {@code true} if this value is a JSON string
     */
    public boolean isString() {
        return false;
    }

    /**
     * Returns {@code true} if this value is a JSON boolean ({@code true} or {@code false}).
     *
     * @return {@code true} if this value is a JSON boolean
     */
    public boolean isBoolean() {
        return false;
    }

    /**
     * Returns {@code true} if this value is the JSON literal {@code true}.
     *
     * @return {@code true} if this value represents JSON {@code true}
     */
    public boolean isTrue() {
        return false;
    }

    /**
     * Returns {@code true} if this value is the JSON literal {@code false}.
     *
     * @return {@code true} if this value represents JSON {@code false}
     */
    public boolean isFalse() {
        return false;
    }

    /**
     * Returns {@code true} if this value is the JSON literal {@code null}.
     *
     * @return {@code true} if this value represents JSON {@code null}
     */
    public boolean isNull() {
        return false;
    }

    /**
     * Returns this value as a {@link JsonObject}.
     *
     * @return this value as a JSON object
     * @throws UnsupportedOperationException if this value is not a JSON object
     */
    public JsonObject asObject() {
        throw new UnsupportedOperationException("Not an object: " + toString());
    }

    /**
     * Returns this value as a {@link JsonArray}.
     *
     * @return this value as a JSON array
     * @throws UnsupportedOperationException if this value is not a JSON array
     */
    public JsonArray asArray() {
        throw new UnsupportedOperationException("Not an array: " + toString());
    }

    /**
     * Returns this value as a Java {@code int}.
     *
     * <p>The JSON number must not contain an exponent or fraction part,
     * and must be within the {@code Integer} range.</p>
     *
     * @return this value as an {@code int}
     * @throws UnsupportedOperationException if this value is not a JSON number
     * @throws NumberFormatException if the number cannot be parsed as an {@code int}
     */
    public int asInt() {
        throw new UnsupportedOperationException("Not a number: " + toString());
    }

    /**
     * Returns this value as a Java {@code long}.
     *
     * <p>The JSON number must not contain an exponent or fraction part,
     * and must be within the {@code Long} range.</p>
     *
     * @return this value as a {@code long}
     * @throws UnsupportedOperationException if this value is not a JSON number
     * @throws NumberFormatException if the number cannot be parsed as a {@code long}
     */
    public long asLong() {
        throw new UnsupportedOperationException("Not a number: " + toString());
    }

    /**
     * Returns this value as a Java {@code float}.
     *
     * <p>If the JSON number is out of the {@code Float} range,
     * {@link Float#POSITIVE_INFINITY} or {@link Float#NEGATIVE_INFINITY} is returned.</p>
     *
     * @return this value as a {@code float}
     * @throws UnsupportedOperationException if this value is not a JSON number
     */
    public float asFloat() {
        throw new UnsupportedOperationException("Not a number: " + toString());
    }

    /**
     * Returns this value as a Java {@code double}.
     *
     * <p>If the JSON number is out of the {@code Double} range,
     * {@link Double#POSITIVE_INFINITY} or {@link Double#NEGATIVE_INFINITY} is returned.</p>
     *
     * @return this value as a {@code double}
     * @throws UnsupportedOperationException if this value is not a JSON number
     */
    public double asDouble() {
        throw new UnsupportedOperationException("Not a number: " + toString());
    }

    /**
     * Returns this value as a Java {@code String}.
     *
     * @return the string represented by this value
     * @throws UnsupportedOperationException if this value is not a JSON string
     */
    public String asString() {
        throw new UnsupportedOperationException("Not a string: " + toString());
    }

    /**
     * Returns this value as a Java {@code boolean}.
     *
     * @return this value as a {@code boolean}
     * @throws UnsupportedOperationException if this value is not a JSON boolean
     */
    public boolean asBoolean() {
        throw new UnsupportedOperationException("Not a boolean: " + toString());
    }

    /**
     * Writes this value to the given writer in minimal form (no extra whitespace).
     *
     * @param writer the writer to write to
     * @throws IOException if an I/O error occurs
     */
    public void writeTo(Writer writer) throws IOException {
        writeTo(writer, WriterConfig.MINIMAL);
    }

    /**
     * Writes this value to the given writer using the specified formatting.
     *
     * @param writer the writer to write to
     * @param config the output format configuration
     * @throws IOException if an I/O error occurs
     * @throws NullPointerException if {@code writer} or {@code config} is {@code null}
     */
    public void writeTo(Writer writer, WriterConfig config) throws IOException {
        if (writer == null) {
            throw new NullPointerException("writer is null");
        }
        if (config == null) {
            throw new NullPointerException("config is null");
        }
        WritingBuffer buffer = new WritingBuffer(writer, 128);
        write(config.createWriter(buffer));
        buffer.flush();
    }

    /**
     * Returns the JSON string for this value in minimal form.
     *
     * <p>The result is guaranteed to be valid JSON input for {@link Json#parse(String)}
     * and to produce a value equal to this object.</p>
     *
     * @return a minimal JSON string representation
     */
    @Override
    public String toString() {
        return toString(WriterConfig.MINIMAL);
    }

    /**
     * Returns the JSON string for this value using the given formatting.
     *
     * @param config the output format configuration
     * @return a formatted JSON string representation
     */
    public String toString(WriterConfig config) {
        StringWriter writer = new StringWriter();
        try {
            writeTo(writer, config);
        } catch (IOException exception) {
            // StringWriter does not throw IOException
            throw new RuntimeException(exception);
        }
        return writer.toString();
    }

    @Override
    public boolean equals(Object object) {
        return super.equals(object);
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }

    /**
     * Writes this value's JSON representation to the given writer.
     * Implemented by each concrete value type.
     *
     * @param writer the JSON writer to write to
     * @throws IOException if writing fails
     */
    abstract void write(JsonWriter writer) throws IOException;
}
