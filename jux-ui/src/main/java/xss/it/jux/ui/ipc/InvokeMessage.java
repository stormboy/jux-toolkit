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

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Parsed IPC invoke message from JavaScript.
 *
 * <p>Provides typed access to the command name and JSON payload.
 * For POJO deserialization, use {@link #as(Class)} or {@link #as(TypeReference)}
 * which leverage Jackson Databind internally. For raw access, use {@link #rawJson()}.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class InvokeMessage {

    /**
     * The command name.
     */
    private final String command;

    /**
     * The raw JSON payload string as received from JavaScript.
     */
    private final String rawJson;

    /**
     * Lazily parsed top-level JSON key-value pairs.
     */
    private volatile Map<String, String> parsed;

    /**
     * Constructs an {@code InvokeMessage} with the given command and JSON payload.
     *
     * @param command the command name; must not be {@code null}
     * @param rawJson the raw JSON payload string
     */
    private InvokeMessage(String command, String rawJson) {
        this.command = command;
        this.rawJson = rawJson;
    }

    /**
     * Parses a command name and JSON payload string into an {@code InvokeMessage}.
     *
     * @param command the command name; must not be {@code null}
     * @param json    the JSON payload string; {@code null} or empty is treated as {@code "{}"}
     * @return the parsed message
     * @throws NullPointerException if {@code command} is {@code null}
     */
    public static InvokeMessage parse(String command, String json) {
        Objects.requireNonNull(command, "command");
        if (json == null || json.isEmpty()) {
            json = "{}";
        }
        return new InvokeMessage(command, json);
    }

    /**
     * Returns the command name.
     *
     * @return the command name
     */
    public String command() {
        return command;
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
     * Gets a required string parameter by key from the JSON payload.
     *
     * @param key the JSON key
     * @return the string value
     * @throws IllegalArgumentException if the key is missing
     */
    public String getString(String key) {
        Objects.requireNonNull(key, "key");
        String val = ensureParsed().get(key);
        if (val == null) {
            throw new IllegalArgumentException("Missing required parameter: " + key);
        }
        return val;
    }

    /**
     * Gets a required integer parameter by key from the JSON payload.
     *
     * @param key the JSON key
     * @return the integer value
     * @throws IllegalArgumentException if the key is missing or not a valid integer
     */
    public int getInt(String key) {
        return Integer.parseInt(getString(key));
    }

    /**
     * Gets a required boolean parameter by key from the JSON payload.
     *
     * @param key the JSON key
     * @return the boolean value
     * @throws IllegalArgumentException if the key is missing
     */
    public boolean getBoolean(String key) {
        return Boolean.parseBoolean(getString(key));
    }

    /**
     * Gets a required parameter by key, deserialized to the given type.
     * Supports {@link String}, {@link Integer}, {@link Long}, {@link Double}, {@link Boolean}.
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
        String val = getString(key);
        if (type == String.class) return (T) val;
        if (type == Integer.class || type == int.class) return (T) Integer.valueOf(val);
        if (type == Long.class || type == long.class) return (T) Long.valueOf(val);
        if (type == Double.class || type == double.class) return (T) Double.valueOf(val);
        if (type == Boolean.class || type == boolean.class) return (T) Boolean.valueOf(val);
        // Fallback: deserialize via Jackson Databind (POJOs, records, enums, etc.)
        // For nested objects/arrays, val is the raw JSON string preserved by the parser
        return Databind.fromJson(val, type);
    }

    /**
     * Gets an optional parameter by key, deserialized to the given type.
     *
     * @param key  the JSON key
     * @param type the target Java type
     * @param <T>  the type parameter
     * @return the deserialized value, or empty if the key is missing
     */
    public <T> Optional<T> getOptional(String key, Class<T> type) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(type, "type");
        String val = ensureParsed().get(key);
        if (val == null || "null".equals(val)) {
            return Optional.empty();
        }
        try {
            return Optional.of(get(key, type));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    /**
     * Deserializes the entire payload as a typed Java object using Jackson Databind.
     *
     * <p>This is the primary method for receiving POJOs from JavaScript
     * in a request/response (command) context. The entire JSON payload is
     * deserialized into the given type.</p>
     *
     * <h3>Example</h3>
     * <pre>{@code
     * window.command("createUser", msg -> {
     *     User user = msg.as(User.class);
     *     userService.save(user);
     *     return IpcResponse.ok("Created user: " + user.getName());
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
     * window.command("bulkCreate", msg -> {
     *     List<User> users = msg.as(new TypeReference<List<User>>() {});
     *     userService.saveAll(users);
     *     return IpcResponse.ok("Created " + users.size() + " users");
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
     * Map<String, List<Integer>> data = msg.get("data",
     *     new TypeReference<Map<String, List<Integer>>>() {});
     * }</pre>
     *
     * @param key     the JSON key
     * @param typeRef the type reference capturing the generic type; must not be {@code null}
     * @param <T>     the target type
     * @return the deserialized value
     * @throws IllegalArgumentException if the key is missing
     * @throws xss.it.jux.core.exception.JuxRuntimeException if deserialization fails
     */
    public <T> T get(String key, TypeReference<T> typeRef) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(typeRef, "typeRef");
        String val = getString(key);
        return Databind.fromJson(val, typeRef.getType());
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
        String val = ensureParsed().get(key);
        if (val == null || "null".equals(val)) {
            return Optional.empty();
        }
        try {
            return Optional.of(get(key, typeRef));
        } catch (Exception _) {
            return Optional.empty();
        }
    }

    /**
     * Ensures the JSON payload has been parsed into a map of top-level key-value pairs.
     * Uses double-checked locking for thread safety.
     *
     * @return the parsed map
     */
    private Map<String, String> ensureParsed() {
        Map<String, String> local = parsed;
        if (local == null) {
            synchronized (this) {
                local = parsed;
                if (local == null) {
                    local = parseSimpleJson(rawJson);
                    parsed = local;
                }
            }
        }
        return local;
    }

    /**
     * Minimal JSON parser for flat key-value objects. Extracts top-level
     * string, number, boolean, and null values. Nested objects/arrays are
     * returned as raw JSON strings.
     *
     * @param json the JSON string to parse
     * @return a map of key-value pairs
     */
    private static Map<String, String> parseSimpleJson(String json) {
        Map<String, String> map = new LinkedHashMap<>();
        if (json == null || json.isBlank()) {
            return map;
        }
        String trimmed = json.strip();
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            return map;
        }
        String inner = trimmed.substring(1, trimmed.length() - 1).strip();
        if (inner.isEmpty()) {
            return map;
        }

        int i = 0;
        int len = inner.length();
        while (i < len) {
            // skip whitespace
            while (i < len && Character.isWhitespace(inner.charAt(i))) i++;
            if (i >= len) break;

            // parse key
            if (inner.charAt(i) != '"') break;
            int keyStart = i + 1;
            int keyEnd = findClosingQuote(inner, keyStart);
            if (keyEnd < 0) break;
            String key = inner.substring(keyStart, keyEnd);
            i = keyEnd + 1;

            // skip colon
            while (i < len && Character.isWhitespace(inner.charAt(i))) i++;
            if (i >= len || inner.charAt(i) != ':') break;
            i++;
            while (i < len && Character.isWhitespace(inner.charAt(i))) i++;
            if (i >= len) break;

            // parse value
            char ch = inner.charAt(i);
            String value;
            if (ch == '"') {
                int valStart = i + 1;
                int valEnd = findClosingQuote(inner, valStart);
                if (valEnd < 0) break;
                value = unescapeJsonString(inner.substring(valStart, valEnd));
                i = valEnd + 1;
            } else if (ch == '{' || ch == '[') {
                int end = findMatchingBrace(inner, i);
                if (end < 0) break;
                value = inner.substring(i, end + 1);
                i = end + 1;
            } else {
                int valStart = i;
                while (i < len && inner.charAt(i) != ',' && inner.charAt(i) != '}') i++;
                value = inner.substring(valStart, i).strip();
            }

            map.put(key, value);

            // skip comma
            while (i < len && Character.isWhitespace(inner.charAt(i))) i++;
            if (i < len && inner.charAt(i) == ',') i++;
        }

        return map;
    }

    /**
     * Finds the closing quote in a JSON string, handling escape sequences.
     *
     * @param s     the string to search
     * @param start the position after the opening quote
     * @return the position of the closing quote, or -1 if not found
     */
    private static int findClosingQuote(String s, int start) {
        for (int i = start; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\') {
                i++; // skip escaped character
            } else if (c == '"') {
                return i;
            }
        }
        return -1;
    }

    /**
     * Finds the matching closing brace or bracket.
     *
     * @param s     the string to search
     * @param start the position of the opening brace or bracket
     * @return the position of the closing brace or bracket, or -1 if not found
     */
    private static int findMatchingBrace(String s, int start) {
        char open = s.charAt(start);
        char close = (open == '{') ? '}' : ']';
        int depth = 1;
        boolean inString = false;
        for (int i = start + 1; i < s.length(); i++) {
            char c = s.charAt(i);
            if (inString) {
                if (c == '\\') {
                    i++;
                } else if (c == '"') {
                    inString = false;
                }
            } else {
                if (c == '"') {
                    inString = true;
                } else if (c == open) {
                    depth++;
                } else if (c == close) {
                    depth--;
                    if (depth == 0) return i;
                }
            }
        }
        return -1;
    }

    /**
     * Unescapes a JSON string, handling all standard JSON escape sequences
     * including {@code \\uXXXX} unicode escapes per RFC 8259.
     *
     * @param s the escaped string
     * @return the unescaped string
     */
    private static String unescapeJsonString(String s) {
        if (s.indexOf('\\') < 0) return s;
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(++i);
                switch (next) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'u' -> {
                        // \\uXXXX unicode escape (RFC 8259)
                        if (i + 4 < s.length()) {
                            String hex = s.substring(i + 1, i + 5);
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                                i += 4;
                            } catch (NumberFormatException _) {
                                sb.append('\\');
                                sb.append(next);
                            }
                        } else {
                            sb.append('\\');
                            sb.append(next);
                        }
                    }
                    default -> { sb.append('\\'); sb.append(next); }
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
