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

package com.xss.it.jux.ui.databind;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import xss.it.jux.base.json.Json;
import xss.it.jux.base.json.JsonValue;
import xss.it.jux.core.exception.JuxRuntimeException;

import java.lang.reflect.Type;
import java.util.Objects;

/**
 * Facade for POJO serialization and deserialization in the Jux IPC layer.
 *
 * <p>Bridges between Java objects and both JSON strings and jux-base
 * {@link JsonValue} trees. All Jackson operations are routed through the
 * shared {@link JuxObjectMapper} instance.</p>
 *
 * <p>This class is internal to {@code jux-ui}. Users interact with it
 * indirectly through {@code IpcResponse.ok(pojo)}, {@code Message.as(type)},
 * {@code InvokeMessage.as(type)}, and typed {@code Window.on()} overloads.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
public final class Databind {

    /** Private constructor — not instantiable. */
    private Databind() {}

    // ── Serialization ───────────────────────────────────────────────────

    /**
     * Serializes a Java object to a JSON string using Jackson.
     *
     * @param obj the object to serialize; may be {@code null}
     * @return the JSON string representation
     * @throws JuxRuntimeException if serialization fails
     */
    public static String toJson(Object obj) {
        if (obj == null) return "null";
        try {
            return JuxObjectMapper.get().writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new JuxRuntimeException("Failed to serialize object to JSON: " + e.getMessage(), e);
        }
    }

    /**
     * Serializes a Java object to a jux-base {@link JsonValue}.
     *
     * <p>The object is first serialized to a JSON string via Jackson,
     * then parsed into the jux-base JSON tree. This ensures proper
     * handling of all Jackson-supported types (records, POJOs, enums,
     * collections, Optional, etc.).</p>
     *
     * @param obj the object to serialize; may be {@code null}
     * @return the jux-base JSON value
     * @throws JuxRuntimeException if serialization fails
     */
    public static JsonValue toJsonValue(Object obj) {
        if (obj == null) return Json.NULL;
        String json = toJson(obj);
        return Json.parse(json);
    }

    // ── Deserialization by Class ────────────────────────────────────────

    /**
     * Deserializes a JSON string to a typed Java object.
     *
     * @param json the JSON string; must not be {@code null}
     * @param type the target class; must not be {@code null}
     * @param <T>  the target type
     * @return the deserialized object
     * @throws JuxRuntimeException if deserialization fails
     */
    public static <T> T fromJson(String json, Class<T> type) {
        Objects.requireNonNull(json, "json");
        Objects.requireNonNull(type, "type");
        try {
            return JuxObjectMapper.get().readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new JuxRuntimeException(
                    "Failed to deserialize JSON to " + type.getSimpleName() + ": " + e.getMessage(), e);
        }
    }

    /**
     * Deserializes a jux-base {@link JsonValue} to a typed Java object.
     *
     * @param value the JSON value; must not be {@code null}
     * @param type  the target class; must not be {@code null}
     * @param <T>   the target type
     * @return the deserialized object
     * @throws JuxRuntimeException if deserialization fails
     */
    public static <T> T fromJsonValue(JsonValue value, Class<T> type) {
        Objects.requireNonNull(value, "value");
        return fromJson(value.toString(), type);
    }

    // ── Deserialization by Type (for generics) ─────────────────────────

    /**
     * Deserializes a JSON string to a typed Java object using a
     * {@link java.lang.reflect.Type} for generic support.
     *
     * <p>This is used internally when a {@code TypeReference<T>} is provided
     * by the user, allowing deserialization of generic types like
     * {@code Res<Pojo>} or {@code List<User>}.</p>
     *
     * @param json the JSON string; must not be {@code null}
     * @param type the target type (may be parameterized); must not be {@code null}
     * @param <T>  the target type
     * @return the deserialized object
     * @throws JuxRuntimeException if deserialization fails
     */
    @SuppressWarnings("unchecked")
    public static <T> T fromJson(String json, Type type) {
        Objects.requireNonNull(json, "json");
        Objects.requireNonNull(type, "type");
        try {
            ObjectMapper mapper = JuxObjectMapper.get();
            JavaType javaType = mapper.getTypeFactory().constructType(type);
            return (T) mapper.readValue(json, javaType);
        } catch (JsonProcessingException e) {
            throw new JuxRuntimeException(
                    "Failed to deserialize JSON to " + type.getTypeName() + ": " + e.getMessage(), e);
        }
    }

    /**
     * Deserializes a jux-base {@link JsonValue} to a typed Java object
     * using a {@link java.lang.reflect.Type} for generic support.
     *
     * @param value the JSON value; must not be {@code null}
     * @param type  the target type (may be parameterized); must not be {@code null}
     * @param <T>   the target type
     * @return the deserialized object
     * @throws JuxRuntimeException if deserialization fails
     */
    public static <T> T fromJsonValue(JsonValue value, Type type) {
        Objects.requireNonNull(value, "value");
        return fromJson(value.toString(), type);
    }
}
