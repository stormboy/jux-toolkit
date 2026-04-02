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
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Represents a JSON array — an ordered collection of {@link JsonValue}s.
 *
 * <p>Elements can be added via the overloaded {@code add(...)} methods and
 * replaced via the {@code set(int, ...)} methods. The array supports iteration
 * in document order via {@link #iterator()} or an enhanced for-loop:</p>
 * <pre>{@code
 * for (JsonValue value : jsonArray) {
 *     System.out.println(value);
 * }
 * }</pre>
 *
 * <p>This class is <strong>not thread-safe</strong>. External synchronization
 * is required if an instance is accessed concurrently.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 */
@SuppressWarnings("serial")
public class JsonArray extends JsonValue implements Iterable<JsonValue> {

    private final List<JsonValue> values;

    /**
     * Creates a new empty JSON array.
     */
    public JsonArray() {
        values = new ArrayList<>();
    }

    /**
     * Creates a new JSON array with a copy of the specified array's contents.
     *
     * @param array the array to copy, must not be {@code null}
     */
    public JsonArray(JsonArray array) {
        this(array, false);
    }

    private JsonArray(JsonArray array, boolean unmodifiable) {
        if (array == null) {
            throw new NullPointerException("array is null");
        }
        if (unmodifiable) {
            values = Collections.unmodifiableList(array.values);
        } else {
            values = new ArrayList<>(array.values);
        }
    }

    /**
     * Returns an unmodifiable view of the specified array. Attempts to
     * modify the returned array throw {@link UnsupportedOperationException}.
     *
     * @param array the array to wrap
     * @return an unmodifiable view of the array
     */
    public static JsonArray unmodifiableArray(JsonArray array) {
        return new JsonArray(array, true);
    }

    /**
     * Appends the JSON representation of the given {@code int} value.
     *
     * @param value the value to add
     * @return this array (for chaining)
     */
    public JsonArray add(int value) {
        values.add(Json.value(value));
        return this;
    }

    /**
     * Appends the JSON representation of the given {@code long} value.
     *
     * @param value the value to add
     * @return this array (for chaining)
     */
    public JsonArray add(long value) {
        values.add(Json.value(value));
        return this;
    }

    /**
     * Appends the JSON representation of the given {@code float} value.
     *
     * @param value the value to add
     * @return this array (for chaining)
     */
    public JsonArray add(float value) {
        values.add(Json.value(value));
        return this;
    }

    /**
     * Appends the JSON representation of the given {@code double} value.
     *
     * @param value the value to add
     * @return this array (for chaining)
     */
    public JsonArray add(double value) {
        values.add(Json.value(value));
        return this;
    }

    /**
     * Appends the JSON representation of the given {@code boolean} value.
     *
     * @param value the value to add
     * @return this array (for chaining)
     */
    public JsonArray add(boolean value) {
        values.add(Json.value(value));
        return this;
    }

    /**
     * Appends the JSON representation of the given string.
     *
     * @param value the string to add
     * @return this array (for chaining)
     */
    public JsonArray add(String value) {
        values.add(Json.value(value));
        return this;
    }

    /**
     * Appends the given JSON value.
     *
     * @param value the value to add, must not be {@code null}
     * @return this array (for chaining)
     * @throws NullPointerException if {@code value} is {@code null}
     */
    public JsonArray add(JsonValue value) {
        if (value == null) {
            throw new NullPointerException("value is null");
        }
        values.add(value);
        return this;
    }

    /**
     * Replaces the element at the given index with the JSON representation
     * of the specified {@code int} value.
     *
     * @param index the index to replace
     * @param value the new value
     * @return this array (for chaining)
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public JsonArray set(int index, int value) {
        values.set(index, Json.value(value));
        return this;
    }

    /**
     * Replaces the element at the given index with the JSON representation
     * of the specified {@code long} value.
     *
     * @param index the index to replace
     * @param value the new value
     * @return this array (for chaining)
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public JsonArray set(int index, long value) {
        values.set(index, Json.value(value));
        return this;
    }

    /**
     * Replaces the element at the given index with the JSON representation
     * of the specified {@code float} value.
     *
     * @param index the index to replace
     * @param value the new value
     * @return this array (for chaining)
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public JsonArray set(int index, float value) {
        values.set(index, Json.value(value));
        return this;
    }

    /**
     * Replaces the element at the given index with the JSON representation
     * of the specified {@code double} value.
     *
     * @param index the index to replace
     * @param value the new value
     * @return this array (for chaining)
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public JsonArray set(int index, double value) {
        values.set(index, Json.value(value));
        return this;
    }

    /**
     * Replaces the element at the given index with the JSON representation
     * of the specified {@code boolean} value.
     *
     * @param index the index to replace
     * @param value the new value
     * @return this array (for chaining)
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public JsonArray set(int index, boolean value) {
        values.set(index, Json.value(value));
        return this;
    }

    /**
     * Replaces the element at the given index with the JSON representation
     * of the specified string.
     *
     * @param index the index to replace
     * @param value the new string value
     * @return this array (for chaining)
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public JsonArray set(int index, String value) {
        values.set(index, Json.value(value));
        return this;
    }

    /**
     * Replaces the element at the given index with the specified JSON value.
     *
     * @param index the index to replace
     * @param value the new value, must not be {@code null}
     * @return this array (for chaining)
     * @throws IndexOutOfBoundsException if the index is out of range
     * @throws NullPointerException      if {@code value} is {@code null}
     */
    public JsonArray set(int index, JsonValue value) {
        if (value == null) {
            throw new NullPointerException("value is null");
        }
        values.set(index, value);
        return this;
    }

    /**
     * Removes the element at the specified index.
     *
     * @param index the index of the element to remove
     * @return this array (for chaining)
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public JsonArray remove(int index) {
        values.remove(index);
        return this;
    }

    /**
     * Returns the number of elements in this array.
     *
     * @return the element count
     */
    public int size() {
        return values.size();
    }

    /**
     * Returns {@code true} if this array contains no elements.
     *
     * @return {@code true} if empty
     */
    public boolean isEmpty() {
        return values.isEmpty();
    }

    /**
     * Returns the value at the specified index.
     *
     * @param index the element index
     * @return the value at the given index
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public JsonValue get(int index) {
        return values.get(index);
    }

    /**
     * Returns an unmodifiable list of all values in document order.
     *
     * @return an unmodifiable list view of this array's values
     */
    public List<JsonValue> values() {
        return Collections.unmodifiableList(values);
    }

    /**
     * Returns an iterator over the values in document order.
     * The returned iterator does not support {@link Iterator#remove()}.
     *
     * @return an unmodifiable iterator
     */
    @Override
    public Iterator<JsonValue> iterator() {
        final Iterator<JsonValue> iterator = values.iterator();
        return new Iterator<>() {
            public boolean hasNext() {
                return iterator.hasNext();
            }

            public JsonValue next() {
                return iterator.next();
            }

            public void remove() {
                throw new UnsupportedOperationException();
            }
        };
    }

    @Override
    void write(JsonWriter writer) throws IOException {
        writer.writeArrayOpen();
        Iterator<JsonValue> iterator = iterator();
        if (iterator.hasNext()) {
            iterator.next().write(writer);
            while (iterator.hasNext()) {
                writer.writeArraySeparator();
                iterator.next().write(writer);
            }
        }
        writer.writeArrayClose();
    }

    @Override
    public boolean isArray() {
        return true;
    }

    @Override
    public JsonArray asArray() {
        return this;
    }

    @Override
    public int hashCode() {
        return values.hashCode();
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
        JsonArray other = (JsonArray) object;
        return values.equals(other.values);
    }
}
