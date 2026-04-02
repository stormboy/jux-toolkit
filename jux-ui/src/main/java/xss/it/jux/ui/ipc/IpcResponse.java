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
import xss.it.jux.base.json.JsonObject;
import xss.it.jux.base.json.JsonValue;

/**
 * Response from an IPC command handler.
 *
 * <p>Sealed interface — either {@link Ok} (success with JSON payload)
 * or {@link Err} (error message). Uses the Jux JSON API for safe
 * serialization. For pre-formatted JSON strings, use {@link Ok#raw(String)}.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * // Simple value
 * return IpcResponse.ok("Hello!");
 *
 * // Pre-formatted JSON
 * return IpcResponse.ok(Ok.raw("{\"users\": [...]}"));
 *
 * // JSON object
 * return IpcResponse.ok(Ok.raw(Json.object().add("count", 42).toString()));
 *
 * // Error
 * return IpcResponse.error("User not found");
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public sealed interface IpcResponse permits IpcResponse.Ok, IpcResponse.Err {

    /** A reusable {@code {"ok":true}} response for commands that simply succeed. */
    JsonObject OK_JSON = Json.object().add("ok", true);

    /**
     * Successful response with a JSON payload string.
     *
     * @param json the JSON string to send back to JavaScript
     */
    record Ok(String json) implements IpcResponse {

        /**
         * Creates an {@code Ok} response by wrapping a value in a
         * {@code {"result": ...}} JSON object. Strings, numbers, booleans,
         * and null are all handled safely via the Jux JSON API.
         *
         * @param value the value to serialize
         * @return the Ok response
         */
        public static Ok of(Object value) {
            JsonObject obj = Json.object();
            switch (value) {
                case null -> obj.add("result", Json.NULL);
                case String s -> obj.add("result", s);
                case Integer n -> obj.add("result", n);
                case Long n -> obj.add("result", n);
                case Float n -> obj.add("result", n);
                case Double n -> obj.add("result", n);
                case Boolean b -> obj.add("result", b);
                case JsonValue jv -> obj.add("result", jv);
                default -> obj.add("result", Databind.toJsonValue(value));
            }
            return new Ok(obj.toString());
        }

        /**
         * Creates an {@code Ok} response from a raw pre-formatted JSON string.
         *
         * @param json the pre-formatted JSON string
         * @return the Ok response
         */
        public static Ok raw(String json) {
            return new Ok(json);
        }
    }

    /**
     * Error response with a message string.
     *
     * @param message the error message sent back to JavaScript
     */
    record Err(String message) implements IpcResponse {}

    /**
     * Creates an {@code Ok} response from a value.
     *
     * @param value the value to serialize
     * @return the Ok response
     */
    static IpcResponse ok(Object value) {
        return Ok.of(value);
    }

    /**
     * Creates an error response from a message string.
     *
     * @param msg the error message
     * @return the Err response
     */
    static IpcResponse error(String msg) {
        return new Err(msg);
    }

    /**
     * Creates an error response from a throwable's message.
     *
     * @param t the throwable
     * @return the Err response
     */
    static IpcResponse error(Throwable t) {
        return new Err(t.getMessage());
    }
}
