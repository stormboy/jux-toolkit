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

package xss.it.jux.ui.ipc;

import com.xss.it.jux.ui.databind.Databind;
import xss.it.jux.base.json.Json;
import xss.it.jux.base.json.JsonArray;
import xss.it.jux.base.json.JsonObject;
import xss.it.jux.base.json.JsonValue;

import java.util.Objects;
import java.util.Optional;

/**
 * A fire-and-forget message received from JavaScript via the bidirectional
 * messaging channel.
 *
 * <p>Provides typed access to the channel name and JSON payload using the
 * jux-base {@link Json} API. For direct access to the raw JSON, use
 * {@link #rawJson()}.</p>
 *
 * <p>This class is used in the fire-and-forget messaging context
 * ({@code __jux.send()} / {@code window.on()}) rather than the request/response
 * context ({@code __jux.invoke()} / {@code window.command()}).</p>
 *
 * <p>Thread-safe: instances are immutable after construction, and the internal
 * JSON parser uses double-checked locking for lazy initialization.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 *
 * @see MessageHandler
 * @see MessageRegistration
 */
public final class Message {

    /** The channel name this message was sent on. */
    private final String channel;

    /** The raw JSON payload string as received from JavaScript. */
    private final String rawJson;

    /** Lazily parsed JSON object from the payload. */
    private volatile JsonObject parsed;

    /**
     * Constructs a {@code Message} with the given channel and JSON payload.
     *
     * @param channel the channel name; must not be {@code null}
     * @param rawJson the raw JSON payload string
     */
    private Message(String channel, String rawJson) {
        this.channel = channel;
        this.rawJson = rawJson;
    }

    /**
     * Creates a {@code Message} for the given channel and JSON payload.
     *
     * @param channel the channel name; must not be {@code null}
     * @param json    the JSON payload string; {@code null} or empty is treated as {@code "{}"}
     * @return the message instance
     * @throws NullPointerException if {@code channel} is {@code null}
     */
    public static Message of(String channel, String json) {
        Objects.requireNonNull(channel, "channel");
        if (json == null || json.isEmpty()) {
            json = "{}";
        }
        return new Message(channel, json);
    }

    /**
     * Returns the channel name this message was sent on.
     *
     * @return the channel name
     */
    public String channel() {
        return channel;
    }

    /**
     * Returns the raw JSON payload string as received from JavaScript.
     *
     * @return the raw JSON string
     */
    public String rawJson() {
        return rawJson;
    }

    /**
     * Returns the parsed payload as a {@link JsonObject}.
     * Useful for accessing nested structures directly.
     *
     * @return the parsed JSON object
     */
    public JsonObject payload() {
        return ensureParsed();
    }

    /**
     * Gets a required string parameter by key from the JSON payload.
     *
     * @param key the JSON key
     * @return the string value
     * @throws IllegalArgumentException if the key is missing
     */
    public String getString(String key) {
        Objects.requireNonNull(key, "key");
        JsonValue val = ensureParsed().get(key);
        if (val == null || val.isNull()) {
            throw new IllegalArgumentException("Missing required parameter: " + key);
        }
        return val.isString() ? val.asString() : val.toString();
    }

    /**
     * Gets a required integer parameter by key from the JSON payload.
     *
     * @param key the JSON key
     * @return the integer value
     * @throws IllegalArgumentException if the key is missing or not a valid integer
     */
    public int getInt(String key) {
        Objects.requireNonNull(key, "key");
        JsonValue val = requireKey(key);
        return val.isNumber() ? val.asInt() : Integer.parseInt(val.isString() ? val.asString() : val.toString());
    }

    /**
     * Gets a required long parameter by key from the JSON payload.
     *
     * @param key the JSON key
     * @return the long value
     * @throws IllegalArgumentException if the key is missing or not a valid long
     */
    public long getLong(String key) {
        Objects.requireNonNull(key, "key");
        JsonValue val = requireKey(key);
        return val.isNumber() ? val.asLong() : Long.parseLong(val.isString() ? val.asString() : val.toString());
    }

    /**
     * Gets a required double parameter by key from the JSON payload.
     *
     * @param key the JSON key
     * @return the double value
     * @throws IllegalArgumentException if the key is missing or not a valid double
     */
    public double getDouble(String key) {
        Objects.requireNonNull(key, "key");
        JsonValue val = requireKey(key);
        return val.isNumber() ? val.asDouble() : Double.parseDouble(val.isString() ? val.asString() : val.toString());
    }

    /**
     * Gets a required boolean parameter by key from the JSON payload.
     *
     * @param key the JSON key
     * @return the boolean value
     * @throws IllegalArgumentException if the key is missing
     */
    public boolean getBoolean(String key) {
        Objects.requireNonNull(key, "key");
        JsonValue val = requireKey(key);
        return val.isBoolean() ? val.asBoolean() : Boolean.parseBoolean(val.isString() ? val.asString() : val.toString());
    }

    /**
     * Gets a required parameter by key, deserialized to the given type.
     * Supports {@link String}, {@link Integer}, {@link Long}, {@link Double},
     * {@link Boolean}, {@link JsonValue}, {@link JsonObject}, and {@link JsonArray}.
     *
     * @param key  the JSON key
     * @param type the target Java type
     * @param <T>  the type parameter
     * @return the deserialized value
     * @throws IllegalArgumentException if the key is missing or type not supported
     */
    @SuppressWarnings("unchecked")
    public <T> T get(String key, Class<T> type) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(type, "type");
        if (type == JsonValue.class || type == JsonObject.class || type == JsonArray.class) {
            JsonValue val = requireKey(key);
            return (T) val;
        }
        if (type == String.class) return (T) getString(key);
        if (type == Integer.class || type == int.class) return (T) Integer.valueOf(getInt(key));
        if (type == Long.class || type == long.class) return (T) Long.valueOf(getLong(key));
        if (type == Double.class || type == double.class) return (T) Double.valueOf(getDouble(key));
        if (type == Boolean.class || type == boolean.class) return (T) Boolean.valueOf(getBoolean(key));
        // Fallback: deserialize via Jackson Databind (POJOs, records, enums, etc.)
        JsonValue val = requireKey(key);
        return Databind.fromJsonValue(val, type);
    }

    /**
     * Gets an optional parameter by key, deserialized to the given type.
     *
     * @param key  the JSON key
     * @param type the target Java type
     * @param <T>  the type parameter
     * @return the deserialized value, or empty if the key is missing or null
     */
    public <T> Optional<T> getOptional(String key, Class<T> type) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(type, "type");
        JsonValue val = ensureParsed().get(key);
        if (val == null || val.isNull()) {
            return Optional.empty();
        }
        try {
            return Optional.of(get(key, type));
        } catch (Exception _) {
            return Optional.empty();
        }
    }

    /**
     * Deserializes the entire payload as a typed Java object using Jackson Databind.
     *
     * <p>This is the primary method for receiving POJOs from JavaScript.
     * The entire JSON payload is deserialized into the given type.</p>
     *
     * <h3>Example</h3>
     * <pre>{@code
     * window.on("user:created", message -> {
     *     User user = message.as(User.class);
     *     System.out.println("New user: " + user.getName());
     * });
     * }</pre>
     *
     * @param type the target class; must not be {@code null}
     * @param <T>  the target type
     * @return the deserialized object
     * @throws xss.it.jux.core.exception.JuxRuntimeException if deserialization fails
     */
    public <T> T as(Class<T> type) {
        Objects.requireNonNull(type, "type");
        return Databind.fromJson(rawJson, type);
    }

    /**
     * Deserializes the entire payload as a generic typed Java object
     * using Jackson Databind.
     *
     * <p>Use this when the target type has generic parameters that would
     * be lost to type erasure with a plain {@link Class} token.</p>
     *
     * <h3>Example</h3>
     * <pre>{@code
     * window.on("data:loaded", message -> {
     *     Res<List<Item>> result = message.as(new TypeReference<Res<List<Item>>>() {});
     *     for (Item item : result.getData()) {
     *         processItem(item);
     *     }
     * });
     * }</pre>
     *
     * @param typeRef the type reference capturing the generic type; must not be {@code null}
     * @param <T>     the target type
     * @return the deserialized object
     * @throws xss.it.jux.core.exception.JuxRuntimeException if deserialization fails
     */
    public <T> T as(TypeReference<T> typeRef) {
        Objects.requireNonNull(typeRef, "typeRef");
        return Databind.fromJson(rawJson, typeRef.getType());
    }

    /**
     * Gets a required parameter by key, deserialized to a generic type
     * using Jackson Databind.
     *
     * <h3>Example</h3>
     * <pre>{@code
     * List<User> users = message.get("users", new TypeReference<List<User>>() {});
     * }</pre>
     *
     * @param key     the JSON key
     * @param typeRef the type reference capturing the generic type; must not be {@code null}
     * @param <T>     the target type
     * @return the deserialized value
     * @throws IllegalArgumentException if the key is missing or null
     * @throws xss.it.jux.core.exception.JuxRuntimeException if deserialization fails
     */
    public <T> T get(String key, TypeReference<T> typeRef) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(typeRef, "typeRef");
        JsonValue val = requireKey(key);
        return Databind.fromJsonValue(val, typeRef.getType());
    }

    /**
     * Gets an optional parameter by key, deserialized to a generic type.
     *
     * @param key     the JSON key
     * @param typeRef the type reference capturing the generic type; must not be {@code null}
     * @param <T>     the target type
     * @return the deserialized value, or empty if the key is missing or null
     */
    public <T> Optional<T> getOptional(String key, TypeReference<T> typeRef) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(typeRef, "typeRef");
        JsonValue val = ensureParsed().get(key);
        if (val == null || val.isNull()) {
            return Optional.empty();
        }
        try {
            return Optional.of(get(key, typeRef));
        } catch (Exception _) {
            return Optional.empty();
        }
    }

    /**
     * Returns the parsed JSON object, lazily initializing on first access.
     * Uses double-checked locking for thread safety.
     *
     * @return the parsed JSON object
     */
    private JsonObject ensureParsed() {
        JsonObject local = parsed;
        if (local == null) {
            synchronized (this) {
                local = parsed;
                if (local == null) {
                    try {
                        JsonValue value = Json.parse(rawJson);
                        local = value.isObject() ? value.asObject() : Json.object();
                    } catch (Exception _) {
                        // Malformed JSON — return empty object
                        local = Json.object();
                    }
                    parsed = local;
                }
            }
        }
        return local;
    }

    /**
     * Retrieves a required key from the parsed JSON, throwing if missing or null.
     *
     * @param key the JSON key
     * @return the non-null JSON value
     * @throws IllegalArgumentException if the key is missing or null
     */
    private JsonValue requireKey(String key) {
        JsonValue val = ensureParsed().get(key);
        if (val == null || val.isNull()) {
            throw new IllegalArgumentException("Missing required parameter: " + key);
        }
        return val;
    }

    @Override
    public String toString() {
        return "Message{channel='" + channel + "', rawJson='" + rawJson + "'}";
    }
}
