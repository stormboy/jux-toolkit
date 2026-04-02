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
import java.io.Reader;

/**
 * The entry point to the Jux JSON API. Provides static factory methods for
 * creating JSON values, arrays, and objects, as well as methods for parsing
 * JSON text.
 *
 * <p><strong>Parsing:</strong></p>
 * <pre>{@code
 * JsonObject obj = Json.parse("{\"name\":\"Jux\"}").asObject();
 * JsonArray arr = Json.parse("[1,2,3]").asArray();
 * }</pre>
 *
 * <p><strong>Creating values:</strong></p>
 * <pre>{@code
 * Json.value(42)           // number
 * Json.value("hello")      // string
 * Json.value(true)         // boolean
 * Json.NULL                // null literal
 * }</pre>
 *
 * <p><strong>Building structures:</strong></p>
 * <pre>{@code
 * String json = Json.object()
 *     .add("name", "Jux")
 *     .add("version", 1)
 *     .toString();
 *
 * JsonArray array = Json.array("alpha", "beta", "gamma");
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 */
public final class Json {

    private Json() {
        // not meant to be instantiated
    }

    /** The JSON literal {@code null}. */
    public static final JsonValue NULL = new JsonLiteral("null");

    /** The JSON literal {@code true}. */
    public static final JsonValue TRUE = new JsonLiteral("true");

    /** The JSON literal {@code false}. */
    public static final JsonValue FALSE = new JsonLiteral("false");

    /**
     * Returns a JSON value representing the given {@code int}.
     *
     * @param value the int value
     * @return a JSON number value
     */
    public static JsonValue value(int value) {
        return new JsonNumber(Integer.toString(value, 10));
    }

    /**
     * Returns a JSON value representing the given {@code long}.
     *
     * @param value the long value
     * @return a JSON number value
     */
    public static JsonValue value(long value) {
        return new JsonNumber(Long.toString(value, 10));
    }

    /**
     * Returns a JSON value representing the given {@code float}.
     *
     * @param value the float value
     * @return a JSON number value
     * @throws IllegalArgumentException if the value is infinite or NaN
     */
    public static JsonValue value(float value) {
        if (Float.isInfinite(value) || Float.isNaN(value)) {
            throw new IllegalArgumentException("Infinite and NaN values not permitted in JSON");
        }
        return new JsonNumber(cutOffPointZero(Float.toString(value)));
    }

    /**
     * Returns a JSON value representing the given {@code double}.
     *
     * @param value the double value
     * @return a JSON number value
     * @throws IllegalArgumentException if the value is infinite or NaN
     */
    public static JsonValue value(double value) {
        if (Double.isInfinite(value) || Double.isNaN(value)) {
            throw new IllegalArgumentException("Infinite and NaN values not permitted in JSON");
        }
        return new JsonNumber(cutOffPointZero(Double.toString(value)));
    }

    /**
     * Returns a JSON value representing the given string, or {@link #NULL}
     * if the string is {@code null}.
     *
     * @param string the string value, or {@code null}
     * @return a JSON string value, or {@link #NULL}
     */
    public static JsonValue value(String string) {
        return string == null ? NULL : new JsonString(string);
    }

    /**
     * Returns a JSON value representing the given {@code boolean}.
     *
     * @param value the boolean value
     * @return {@link #TRUE} or {@link #FALSE}
     */
    public static JsonValue value(boolean value) {
        return value ? TRUE : FALSE;
    }

    /**
     * Creates a new empty JSON array.
     *
     * @return a new empty array
     */
    public static JsonArray array() {
        return new JsonArray();
    }

    /**
     * Creates a JSON array containing the given {@code int} values.
     *
     * @param values the values to include
     * @return a new array with the given values
     * @throws NullPointerException if {@code values} is {@code null}
     */
    public static JsonArray array(int... values) {
        if (values == null) {
            throw new NullPointerException("values is null");
        }
        JsonArray array = new JsonArray();
        for (int value : values) {
            array.add(value);
        }
        return array;
    }

    /**
     * Creates a JSON array containing the given {@code long} values.
     *
     * @param values the values to include
     * @return a new array with the given values
     * @throws NullPointerException if {@code values} is {@code null}
     */
    public static JsonArray array(long... values) {
        if (values == null) {
            throw new NullPointerException("values is null");
        }
        JsonArray array = new JsonArray();
        for (long value : values) {
            array.add(value);
        }
        return array;
    }

    /**
     * Creates a JSON array containing the given {@code float} values.
     *
     * @param values the values to include
     * @return a new array with the given values
     * @throws NullPointerException if {@code values} is {@code null}
     */
    public static JsonArray array(float... values) {
        if (values == null) {
            throw new NullPointerException("values is null");
        }
        JsonArray array = new JsonArray();
        for (float value : values) {
            array.add(value);
        }
        return array;
    }

    /**
     * Creates a JSON array containing the given {@code double} values.
     *
     * @param values the values to include
     * @return a new array with the given values
     * @throws NullPointerException if {@code values} is {@code null}
     */
    public static JsonArray array(double... values) {
        if (values == null) {
            throw new NullPointerException("values is null");
        }
        JsonArray array = new JsonArray();
        for (double value : values) {
            array.add(value);
        }
        return array;
    }

    /**
     * Creates a JSON array containing the given {@code boolean} values.
     *
     * @param values the values to include
     * @return a new array with the given values
     * @throws NullPointerException if {@code values} is {@code null}
     */
    public static JsonArray array(boolean... values) {
        if (values == null) {
            throw new NullPointerException("values is null");
        }
        JsonArray array = new JsonArray();
        for (boolean value : values) {
            array.add(value);
        }
        return array;
    }

    /**
     * Creates a JSON array containing the given strings.
     *
     * @param strings the strings to include
     * @return a new array with the given strings
     * @throws NullPointerException if {@code strings} is {@code null}
     */
    public static JsonArray array(String... strings) {
        if (strings == null) {
            throw new NullPointerException("values is null");
        }
        JsonArray array = new JsonArray();
        for (String value : strings) {
            array.add(value);
        }
        return array;
    }

    /**
     * Creates a new empty JSON object.
     *
     * @return a new empty object
     */
    public static JsonObject object() {
        return new JsonObject();
    }

    /**
     * Parses the given string as a JSON value.
     *
     * @param string the JSON input string
     * @return the parsed JSON value
     * @throws ParseException       if the input is not valid JSON
     * @throws NullPointerException if {@code string} is {@code null}
     */
    public static JsonValue parse(String string) {
        if (string == null) {
            throw new NullPointerException("string is null");
        }
        DefaultHandler handler = new DefaultHandler();
        new JsonParser(handler).parse(string);
        return handler.getValue();
    }

    /**
     * Reads and parses JSON from the given reader.
     *
     * <p>Characters are buffered internally, so wrapping the reader in a
     * {@code BufferedReader} is unnecessary.</p>
     *
     * @param reader the reader to read JSON from
     * @return the parsed JSON value
     * @throws IOException          if an I/O error occurs
     * @throws ParseException       if the input is not valid JSON
     * @throws NullPointerException if {@code reader} is {@code null}
     */
    public static JsonValue parse(Reader reader) throws IOException {
        if (reader == null) {
            throw new NullPointerException("reader is null");
        }
        DefaultHandler handler = new DefaultHandler();
        new JsonParser(handler).parse(reader);
        return handler.getValue();
    }

    /**
     * Strips a trailing ".0" from a number string. This normalizes
     * {@code "42.0"} to {@code "42"} for cleaner integer representation.
     */
    private static String cutOffPointZero(String string) {
        if (string.endsWith(".0")) {
            return string.substring(0, string.length() - 2);
        }
        return string;
    }

    /**
     * Default handler that builds a {@link JsonValue} tree from parser events.
     */
    static class DefaultHandler extends JsonHandler<JsonArray, JsonObject> {

        protected JsonValue value;

        @Override
        public JsonArray startArray() {
            return new JsonArray();
        }

        @Override
        public JsonObject startObject() {
            return new JsonObject();
        }

        @Override
        public void endNull() {
            value = NULL;
        }

        @Override
        public void endBoolean(boolean bool) {
            value = bool ? TRUE : FALSE;
        }

        @Override
        public void endString(String string) {
            value = new JsonString(string);
        }

        @Override
        public void endNumber(String string) {
            value = new JsonNumber(string);
        }

        @Override
        public void endArray(JsonArray array) {
            value = array;
        }

        @Override
        public void endObject(JsonObject object) {
            value = object;
        }

        @Override
        public void endArrayValue(JsonArray array) {
            array.add(value);
        }

        @Override
        public void endObjectValue(JsonObject object, String name) {
            object.add(name, value);
        }

        JsonValue getValue() {
            return value;
        }
    }
}
