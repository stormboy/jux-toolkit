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
import java.io.ObjectInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Represents a JSON object — an ordered set of name/value pairs where names
 * are strings and values are {@link JsonValue}s.
 *
 * <p>Members can be added using the {@code add(String, ...)} methods (fast,
 * does not check for duplicates) or modified using the {@code set(String, ...)}
 * methods (searches for existing members first). Prefer {@code add} when
 * constructing new objects from scratch.</p>
 *
 * <p>This class preserves insertion order and supports iteration:</p>
 * <pre>{@code
 * for (JsonObject.Member member : jsonObject) {
 *     String name = member.getName();
 *     JsonValue value = member.getValue();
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
public class JsonObject extends JsonValue implements Iterable<JsonObject.Member> {

    private final List<String> names;
    private final List<JsonValue> values;
    private transient HashIndexTable table;

    /**
     * Creates a new empty JSON object.
     */
    public JsonObject() {
        names = new ArrayList<>();
        values = new ArrayList<>();
        table = new HashIndexTable();
    }

    /**
     * Creates a new JSON object with a copy of the specified object's members.
     *
     * @param object the object to copy, must not be {@code null}
     */
    public JsonObject(JsonObject object) {
        this(object, false);
    }

    private JsonObject(JsonObject object, boolean unmodifiable) {
        if (object == null) {
            throw new NullPointerException("object is null");
        }
        if (unmodifiable) {
            names = Collections.unmodifiableList(object.names);
            values = Collections.unmodifiableList(object.values);
        } else {
            names = new ArrayList<>(object.names);
            values = new ArrayList<>(object.values);
        }
        table = new HashIndexTable();
        updateHashIndex();
    }

    /**
     * Returns an unmodifiable view of the specified object. Attempts to
     * modify the returned object throw {@link UnsupportedOperationException}.
     *
     * @param object the object to wrap
     * @return an unmodifiable view
     */
    public static JsonObject unmodifiableObject(JsonObject object) {
        return new JsonObject(object, true);
    }

    // ── add methods (fast, no duplicate check) ──────────────────────────

    /**
     * Appends a new member with the given name and {@code int} value.
     * Does <strong>not</strong> prevent duplicate names.
     *
     * @param name  the member name
     * @param value the member value
     * @return this object (for chaining)
     */
    public JsonObject add(String name, int value) {
        add(name, Json.value(value));
        return this;
    }

    /**
     * Appends a new member with the given name and {@code long} value.
     *
     * @param name  the member name
     * @param value the member value
     * @return this object (for chaining)
     */
    public JsonObject add(String name, long value) {
        add(name, Json.value(value));
        return this;
    }

    /**
     * Appends a new member with the given name and {@code float} value.
     *
     * @param name  the member name
     * @param value the member value
     * @return this object (for chaining)
     */
    public JsonObject add(String name, float value) {
        add(name, Json.value(value));
        return this;
    }

    /**
     * Appends a new member with the given name and {@code double} value.
     *
     * @param name  the member name
     * @param value the member value
     * @return this object (for chaining)
     */
    public JsonObject add(String name, double value) {
        add(name, Json.value(value));
        return this;
    }

    /**
     * Appends a new member with the given name and {@code boolean} value.
     *
     * @param name  the member name
     * @param value the member value
     * @return this object (for chaining)
     */
    public JsonObject add(String name, boolean value) {
        add(name, Json.value(value));
        return this;
    }

    /**
     * Appends a new member with the given name and string value.
     *
     * @param name  the member name
     * @param value the member value
     * @return this object (for chaining)
     */
    public JsonObject add(String name, String value) {
        add(name, Json.value(value));
        return this;
    }

    /**
     * Appends a new member with the given name and JSON value.
     *
     * @param name  the member name, must not be {@code null}
     * @param value the member value, must not be {@code null}
     * @return this object (for chaining)
     * @throws NullPointerException if {@code name} or {@code value} is {@code null}
     */
    public JsonObject add(String name, JsonValue value) {
        if (name == null) {
            throw new NullPointerException("name is null");
        }
        if (value == null) {
            throw new NullPointerException("value is null");
        }
        table.add(name, names.size());
        names.add(name);
        values.add(value);
        return this;
    }

    // ── set methods (slower, updates existing or appends) ───────────────

    /**
     * Sets the value of the member with the given name. If no member with
     * this name exists, a new member is appended. If multiple members share
     * the name, only the last one is updated.
     *
     * @param name  the member name
     * @param value the new value
     * @return this object (for chaining)
     */
    public JsonObject set(String name, int value) {
        set(name, Json.value(value));
        return this;
    }

    /** @see #set(String, int) */
    public JsonObject set(String name, long value) {
        set(name, Json.value(value));
        return this;
    }

    /** @see #set(String, int) */
    public JsonObject set(String name, float value) {
        set(name, Json.value(value));
        return this;
    }

    /** @see #set(String, int) */
    public JsonObject set(String name, double value) {
        set(name, Json.value(value));
        return this;
    }

    /** @see #set(String, int) */
    public JsonObject set(String name, boolean value) {
        set(name, Json.value(value));
        return this;
    }

    /** @see #set(String, int) */
    public JsonObject set(String name, String value) {
        set(name, Json.value(value));
        return this;
    }

    /**
     * Sets the value of the member with the given name. If no member with
     * this name exists, a new member is appended. If multiple members share
     * the name, only the last one is updated.
     *
     * @param name  the member name, must not be {@code null}
     * @param value the new value, must not be {@code null}
     * @return this object (for chaining)
     * @throws NullPointerException if {@code name} or {@code value} is {@code null}
     */
    public JsonObject set(String name, JsonValue value) {
        if (name == null) {
            throw new NullPointerException("name is null");
        }
        if (value == null) {
            throw new NullPointerException("value is null");
        }
        int index = indexOf(name);
        if (index != -1) {
            values.set(index, value);
        } else {
            table.add(name, names.size());
            names.add(name);
            values.add(value);
        }
        return this;
    }

    // ── query methods ───────────────────────────────────────────────────

    /**
     * Removes the member with the given name. If multiple members share
     * the name, only the last one is removed.
     *
     * @param name the member name to remove
     * @return this object (for chaining)
     * @throws NullPointerException if {@code name} is {@code null}
     */
    public JsonObject remove(String name) {
        if (name == null) {
            throw new NullPointerException("name is null");
        }
        int index = indexOf(name);
        if (index != -1) {
            table.remove(index);
            names.remove(index);
            values.remove(index);
        }
        return this;
    }

    /**
     * Returns {@code true} if this object contains a member with the given name.
     *
     * @param name the name to check
     * @return {@code true} if the member exists
     */
    public boolean contains(String name) {
        return names.contains(name);
    }

    /**
     * Copies all members from the specified object into this object,
     * replacing any existing members with the same names.
     *
     * @param object the object to merge from
     * @return this object (for chaining)
     * @throws NullPointerException if {@code object} is {@code null}
     */
    public JsonObject merge(JsonObject object) {
        if (object == null) {
            throw new NullPointerException("object is null");
        }
        for (Member member : object) {
            this.set(member.name, member.value);
        }
        return this;
    }

    /**
     * Returns the value of the member with the specified name, or
     * {@code null} if no such member exists.
     *
     * @param name the member name
     * @return the value, or {@code null}
     * @throws NullPointerException if {@code name} is {@code null}
     */
    public JsonValue get(String name) {
        if (name == null) {
            throw new NullPointerException("name is null");
        }
        int index = indexOf(name);
        return index != -1 ? values.get(index) : null;
    }

    /**
     * Returns the {@code int} value of the named member, or the default if missing.
     *
     * @param name         the member name
     * @param defaultValue the fallback value
     * @return the member's int value, or {@code defaultValue}
     */
    public int getInt(String name, int defaultValue) {
        JsonValue value = get(name);
        return value != null ? value.asInt() : defaultValue;
    }

    /**
     * Returns the {@code long} value of the named member, or the default if missing.
     *
     * @param name         the member name
     * @param defaultValue the fallback value
     * @return the member's long value, or {@code defaultValue}
     */
    public long getLong(String name, long defaultValue) {
        JsonValue value = get(name);
        return value != null ? value.asLong() : defaultValue;
    }

    /**
     * Returns the {@code float} value of the named member, or the default if missing.
     *
     * @param name         the member name
     * @param defaultValue the fallback value
     * @return the member's float value, or {@code defaultValue}
     */
    public float getFloat(String name, float defaultValue) {
        JsonValue value = get(name);
        return value != null ? value.asFloat() : defaultValue;
    }

    /**
     * Returns the {@code double} value of the named member, or the default if missing.
     *
     * @param name         the member name
     * @param defaultValue the fallback value
     * @return the member's double value, or {@code defaultValue}
     */
    public double getDouble(String name, double defaultValue) {
        JsonValue value = get(name);
        return value != null ? value.asDouble() : defaultValue;
    }

    /**
     * Returns the {@code boolean} value of the named member, or the default if missing.
     *
     * @param name         the member name
     * @param defaultValue the fallback value
     * @return the member's boolean value, or {@code defaultValue}
     */
    public boolean getBoolean(String name, boolean defaultValue) {
        JsonValue value = get(name);
        return value != null ? value.asBoolean() : defaultValue;
    }

    /**
     * Returns the {@code String} value of the named member, or the default if missing.
     *
     * @param name         the member name
     * @param defaultValue the fallback value
     * @return the member's string value, or {@code defaultValue}
     */
    public String getString(String name, String defaultValue) {
        JsonValue value = get(name);
        return value != null ? value.asString() : defaultValue;
    }

    /**
     * Returns the number of members in this object.
     *
     * @return the member count
     */
    public int size() {
        return names.size();
    }

    /**
     * Returns {@code true} if this object contains no members.
     *
     * @return {@code true} if empty
     */
    public boolean isEmpty() {
        return names.isEmpty();
    }

    /**
     * Returns an unmodifiable list of the member names in document order.
     *
     * @return the member names
     */
    public List<String> names() {
        return Collections.unmodifiableList(names);
    }

    /**
     * Returns an iterator over the members in document order.
     * The iterator does not support {@link Iterator#remove()}.
     *
     * @return an unmodifiable member iterator
     */
    @Override
    public Iterator<Member> iterator() {
        final Iterator<String> namesIterator = names.iterator();
        final Iterator<JsonValue> valuesIterator = values.iterator();
        return new Iterator<>() {
            public boolean hasNext() {
                return namesIterator.hasNext();
            }

            public Member next() {
                String name = namesIterator.next();
                JsonValue value = valuesIterator.next();
                return new Member(name, value);
            }

            public void remove() {
                throw new UnsupportedOperationException();
            }
        };
    }

    @Override
    void write(JsonWriter writer) throws IOException {
        writer.writeObjectOpen();
        Iterator<String> namesIterator = names.iterator();
        Iterator<JsonValue> valuesIterator = values.iterator();
        if (namesIterator.hasNext()) {
            writer.writeMemberName(namesIterator.next());
            writer.writeMemberSeparator();
            valuesIterator.next().write(writer);
            while (namesIterator.hasNext()) {
                writer.writeObjectSeparator();
                writer.writeMemberName(namesIterator.next());
                writer.writeMemberSeparator();
                valuesIterator.next().write(writer);
            }
        }
        writer.writeObjectClose();
    }

    @Override
    public boolean isObject() {
        return true;
    }

    @Override
    public JsonObject asObject() {
        return this;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = 31 * result + names.hashCode();
        result = 31 * result + values.hashCode();
        return result;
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
        JsonObject other = (JsonObject) obj;
        return names.equals(other.names) && values.equals(other.values);
    }

    int indexOf(String name) {
        int index = table.get(name);
        if (index != -1 && name.equals(names.get(index))) {
            return index;
        }
        return names.lastIndexOf(name);
    }

    private synchronized void readObject(ObjectInputStream inputStream)
        throws IOException, ClassNotFoundException {
        inputStream.defaultReadObject();
        table = new HashIndexTable();
        updateHashIndex();
    }

    private void updateHashIndex() {
        int size = names.size();
        for (int i = 0; i < size; i++) {
            table.add(names.get(i), i);
        }
    }

    // ── Member inner class ──────────────────────────────────────────────

    /**
     * Represents a single name/value pair in a {@link JsonObject}.
     */
    public static class Member {

        private final String name;
        private final JsonValue value;

        Member(String name, JsonValue value) {
            this.name = name;
            this.value = value;
        }

        /**
         * Returns the name of this member.
         *
         * @return the member name, never {@code null}
         */
        public String getName() {
            return name;
        }

        /**
         * Returns the value of this member.
         *
         * @return the member value, never {@code null}
         */
        public JsonValue getValue() {
            return value;
        }

        @Override
        public int hashCode() {
            int result = 1;
            result = 31 * result + name.hashCode();
            result = 31 * result + value.hashCode();
            return result;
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
            Member other = (Member) object;
            return name.equals(other.name) && value.equals(other.value);
        }
    }

    // ── HashIndexTable (compact hash for fast name lookups) ─────────────

    /**
     * A compact, byte-based hash table that maps member names to their index
     * in the names/values lists. Supports up to 254 entries (index 0–253).
     * Collisions fall back to {@code names.lastIndexOf()}.
     */
    static class HashIndexTable {

        // Must be a power of two
        private final byte[] hashTable = new byte[32];

        HashIndexTable() {
        }

        HashIndexTable(HashIndexTable original) {
            System.arraycopy(original.hashTable, 0, hashTable, 0, hashTable.length);
        }

        void add(String name, int index) {
            int slot = hashSlotFor(name);
            if (index < 0xff) {
                // Store index + 1; 0 means "empty slot"
                hashTable[slot] = (byte) (index + 1);
            } else {
                hashTable[slot] = 0;
            }
        }

        void remove(int index) {
            for (int i = 0; i < hashTable.length; i++) {
                if ((hashTable[i] & 0xff) == index + 1) {
                    hashTable[i] = 0;
                } else if ((hashTable[i] & 0xff) > index + 1) {
                    hashTable[i]--;
                }
            }
        }

        int get(Object name) {
            int slot = hashSlotFor(name);
            // Subtract 1; 0 means "empty"
            return (hashTable[slot] & 0xff) - 1;
        }

        private int hashSlotFor(Object element) {
            return element.hashCode() & hashTable.length - 1;
        }
    }
}
