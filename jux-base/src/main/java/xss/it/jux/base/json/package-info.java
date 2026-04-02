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

/**
 * Lightweight JSON parsing and serialization library for the Jux Toolkit.
 *
 * <p>This package provides a minimal, zero-dependency JSON API for creating,
 * parsing, and serializing JSON values. The API is designed for simplicity
 * and performance — no reflection, no annotations, no external dependencies.</p>
 *
 * <h2>Quick Start</h2>
 *
 * <p><strong>Parsing:</strong></p>
 * <pre>{@code
 * JsonObject object = Json.parse(string).asObject();
 * String name = object.getString("name", "default");
 * int age = object.getInt("age", 0);
 * }</pre>
 *
 * <p><strong>Building:</strong></p>
 * <pre>{@code
 * String json = Json.object()
 *     .add("name", "Jux")
 *     .add("version", 1)
 *     .add("active", true)
 *     .toString();
 * }</pre>
 *
 * <p><strong>Arrays:</strong></p>
 * <pre>{@code
 * JsonArray array = Json.array("alpha", "beta", "gamma");
 * }</pre>
 *
 * <h2>Key Classes</h2>
 * <ul>
 *   <li>{@link xss.it.jux.base.json.Json} — entry point with static factory and parse methods</li>
 *   <li>{@link xss.it.jux.base.json.JsonValue} — abstract base for all JSON values</li>
 *   <li>{@link xss.it.jux.base.json.JsonObject} — JSON object (name/value pairs)</li>
 *   <li>{@link xss.it.jux.base.json.JsonArray} — JSON array (ordered values)</li>
 *   <li>{@link xss.it.jux.base.json.JsonParser} — streaming SAX-style parser</li>
 * </ul>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 */
package xss.it.jux.base.json;
