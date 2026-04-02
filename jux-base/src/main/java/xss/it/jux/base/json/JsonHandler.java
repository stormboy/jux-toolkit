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

/**
 * A SAX-style handler for JSON parser events. Instances are passed to a
 * {@link JsonParser} which calls the handler methods as it reads through
 * the JSON input.
 *
 * <p>The default implementations of all methods are no-ops. Subclasses should
 * override only the methods they are interested in. Use {@link #getLocation()}
 * to query the current parser position at any point during parsing.</p>
 *
 * <p>The {@code start*} methods are called when the parser reaches the first
 * character of the element. The {@code end*} methods are called after the last
 * character has been consumed:</p>
 * <pre>
 * ["lorem ipsum"]
 *  ^            ^
 *  startString  endString
 * </pre>
 *
 * <p>Subclasses that build a tree representation can return handler objects
 * from {@link #startArray()} and {@link #startObject()}. These objects are then
 * passed back to all subsequent events for that array/object, enabling
 * incremental construction.</p>
 *
 * @param <A> the type of handler objects used for JSON arrays
 * @param <O> the type of handler objects used for JSON objects
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * @see JsonParser
 */
public abstract class JsonHandler<A, O> {

    /** Creates a new {@code JsonHandler}. */
    protected JsonHandler() {}

    /** Back-reference to the parser, set when parsing begins. */
    JsonParser parser;

    /**
     * Returns the current position of the parser in the input text.
     *
     * @return the current parser location
     */
    protected Location getLocation() {
        return parser.getLocation();
    }

    /**
     * Called at the beginning of a {@code null} literal.
     */
    public void startNull() {
    }

    /**
     * Called after the complete {@code null} literal has been read.
     */
    public void endNull() {
    }

    /**
     * Called at the beginning of a boolean literal ({@code true} or {@code false}).
     */
    public void startBoolean() {
    }

    /**
     * Called after a boolean literal has been fully read.
     *
     * @param value the parsed boolean value
     */
    public void endBoolean(boolean value) {
    }

    /**
     * Called at the opening double-quote of a string.
     */
    public void startString() {
    }

    /**
     * Called after the closing double-quote of a string.
     *
     * @param string the parsed (unescaped) string
     */
    public void endString(String string) {
    }

    /**
     * Called at the first character of a number.
     */
    public void startNumber() {
    }

    /**
     * Called after the last character of a number.
     *
     * @param string the raw number string as it appeared in the input
     */
    public void endNumber(String string) {
    }

    /**
     * Called at the opening bracket ({@code [}) of an array.
     *
     * @return a handler object for this array, or {@code null} if not needed
     */
    public A startArray() {
        return null;
    }

    /**
     * Called after the closing bracket ({@code ]}) of an array.
     *
     * @param array the handler object returned from {@link #startArray()},
     *              or {@code null} if none was provided
     */
    public void endArray(A array) {
    }

    /**
     * Called before each array element value is parsed.
     *
     * @param array the handler object returned from {@link #startArray()}
     */
    public void startArrayValue(A array) {
    }

    /**
     * Called after each array element value has been fully parsed.
     *
     * @param array the handler object returned from {@link #startArray()}
     */
    public void endArrayValue(A array) {
    }

    /**
     * Called at the opening brace (<code>{</code>) of an object.
     *
     * @return a handler object for this object, or {@code null} if not needed
     */
    public O startObject() {
        return null;
    }

    /**
     * Called after the closing brace (<code>}</code>) of an object.
     *
     * @param object the handler object returned from {@link #startObject()}
     */
    public void endObject(O object) {
    }

    /**
     * Called at the opening quote of an object member name.
     *
     * @param object the handler object returned from {@link #startObject()}
     */
    public void startObjectName(O object) {
    }

    /**
     * Called after the closing quote of an object member name.
     *
     * @param object the handler object returned from {@link #startObject()}
     * @param name   the parsed member name
     */
    public void endObjectName(O object, String name) {
    }

    /**
     * Called before the value of an object member is parsed.
     *
     * @param object the handler object returned from {@link #startObject()}
     * @param name   the member name
     */
    public void startObjectValue(O object, String name) {
    }

    /**
     * Called after the value of an object member has been fully parsed.
     *
     * @param object the handler object returned from {@link #startObject()}
     * @param name   the member name
     */
    public void endObjectValue(O object, String name) {
    }
}
