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
import java.io.StringReader;

/**
 * A streaming JSON parser that reads input character-by-character and reports
 * all structural events to a {@link JsonHandler}.
 *
 * <p>The parser validates that the input conforms to the JSON grammar and
 * throws a {@link ParseException} on any syntax error, including the exact
 * {@link Location} of the problem.</p>
 *
 * <p>Example — building a custom handler:</p>
 * <pre>{@code
 * var handler = new JsonHandler<List<String>, Void>() {
 *     public List<String> startArray() { return new ArrayList<>(); }
 *     public void endString(String s) { ... }
 *     public void endArrayValue(List<String> list) { list.add(...); }
 * };
 * new JsonParser(handler).parse(input);
 * }</pre>
 *
 * <p>For simple parsing, use the convenience methods on {@link Json} instead.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * @see Json#parse(String)
 * @see Json#parse(Reader)
 */
public class JsonParser {

    /** Maximum nesting depth for arrays/objects to prevent stack overflow. */
    private static final int MAX_NESTING_LEVEL = 1000;

    private static final int MIN_BUFFER_SIZE = 10;
    private static final int DEFAULT_BUFFER_SIZE = 1024;

    private final JsonHandler<Object, Object> handler;
    private Reader reader;
    private char[] buffer;
    private int bufferOffset;
    private int index;
    private int fill;
    private int line;
    private int lineOffset;
    private int current;
    private StringBuilder captureBuffer;
    private int captureStart;
    private int nestingLevel;

    /**
     * Creates a new parser that reports events to the given handler.
     *
     * @param handler the handler to receive parser events
     * @throws NullPointerException if {@code handler} is {@code null}
     */
    @SuppressWarnings("unchecked")
    public JsonParser(JsonHandler<?, ?> handler) {
        if (handler == null) {
            throw new NullPointerException("handler is null");
        }
        this.handler = (JsonHandler<Object, Object>) handler;
        handler.parser = this;
    }

    /**
     * Parses the given string as a complete JSON value.
     *
     * @param string the JSON input string
     * @throws ParseException       if the input is not valid JSON
     * @throws NullPointerException if {@code string} is {@code null}
     */
    public void parse(String string) {
        if (string == null) {
            throw new NullPointerException("string is null");
        }
        int bufferSize = Math.max(MIN_BUFFER_SIZE, Math.min(DEFAULT_BUFFER_SIZE, string.length()));
        try {
            parse(new StringReader(string), bufferSize);
        } catch (IOException exception) {
            // StringReader does not throw IOException
            throw new RuntimeException(exception);
        }
    }

    /**
     * Reads the entire input from the given reader and parses it as JSON.
     *
     * <p>Characters are buffered internally, so wrapping the reader in a
     * {@code BufferedReader} is unnecessary.</p>
     *
     * @param reader the reader to read JSON from
     * @throws IOException          if an I/O error occurs
     * @throws ParseException       if the input is not valid JSON
     * @throws NullPointerException if {@code reader} is {@code null}
     */
    public void parse(Reader reader) throws IOException {
        parse(reader, DEFAULT_BUFFER_SIZE);
    }

    /**
     * Reads and parses JSON from the given reader using the specified buffer size.
     *
     * @param reader     the reader to read JSON from
     * @param buffersize the internal buffer size in characters
     * @throws IOException              if an I/O error occurs
     * @throws ParseException           if the input is not valid JSON
     * @throws NullPointerException     if {@code reader} is {@code null}
     * @throws IllegalArgumentException if {@code buffersize} is &le; 0
     */
    public void parse(Reader reader, int buffersize) throws IOException {
        if (reader == null) {
            throw new NullPointerException("reader is null");
        }
        if (buffersize <= 0) {
            throw new IllegalArgumentException("buffersize is zero or negative");
        }
        this.reader = reader;
        buffer = new char[buffersize];
        bufferOffset = 0;
        index = 0;
        fill = 0;
        line = 1;
        lineOffset = 0;
        current = 0;
        captureStart = -1;
        read();
        skipWhiteSpace();
        readValue();
        skipWhiteSpace();
        if (!isEndOfText()) {
            throw error("Unexpected character");
        }
    }

    private void readValue() throws IOException {
        switch (current) {
            case 'n' -> readNull();
            case 't' -> readTrue();
            case 'f' -> readFalse();
            case '"' -> readString();
            case '[' -> readArray();
            case '{' -> readObject();
            case '-', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9' -> readNumber();
            default -> throw expected("value");
        }
    }

    private void readArray() throws IOException {
        Object array = handler.startArray();
        read();
        if (++nestingLevel > MAX_NESTING_LEVEL) {
            throw error("Nesting too deep");
        }
        skipWhiteSpace();
        if (readChar(']')) {
            nestingLevel--;
            handler.endArray(array);
            return;
        }
        do {
            skipWhiteSpace();
            handler.startArrayValue(array);
            readValue();
            handler.endArrayValue(array);
            skipWhiteSpace();
        } while (readChar(','));
        if (!readChar(']')) {
            throw expected("',' or ']'");
        }
        nestingLevel--;
        handler.endArray(array);
    }

    private void readObject() throws IOException {
        Object object = handler.startObject();
        read();
        if (++nestingLevel > MAX_NESTING_LEVEL) {
            throw error("Nesting too deep");
        }
        skipWhiteSpace();
        if (readChar('}')) {
            nestingLevel--;
            handler.endObject(object);
            return;
        }
        do {
            skipWhiteSpace();
            handler.startObjectName(object);
            String name = readName();
            handler.endObjectName(object, name);
            skipWhiteSpace();
            if (!readChar(':')) {
                throw expected("':'");
            }
            skipWhiteSpace();
            handler.startObjectValue(object, name);
            readValue();
            handler.endObjectValue(object, name);
            skipWhiteSpace();
        } while (readChar(','));
        if (!readChar('}')) {
            throw expected("',' or '}'");
        }
        nestingLevel--;
        handler.endObject(object);
    }

    private String readName() throws IOException {
        if (current != '"') {
            throw expected("name");
        }
        return readStringInternal();
    }

    private void readNull() throws IOException {
        handler.startNull();
        read();
        readRequiredChar('u');
        readRequiredChar('l');
        readRequiredChar('l');
        handler.endNull();
    }

    private void readTrue() throws IOException {
        handler.startBoolean();
        read();
        readRequiredChar('r');
        readRequiredChar('u');
        readRequiredChar('e');
        handler.endBoolean(true);
    }

    private void readFalse() throws IOException {
        handler.startBoolean();
        read();
        readRequiredChar('a');
        readRequiredChar('l');
        readRequiredChar('s');
        readRequiredChar('e');
        handler.endBoolean(false);
    }

    private void readRequiredChar(char ch) throws IOException {
        if (!readChar(ch)) {
            throw expected("'" + ch + "'");
        }
    }

    private void readString() throws IOException {
        handler.startString();
        handler.endString(readStringInternal());
    }

    private String readStringInternal() throws IOException {
        read();
        startCapture();
        while (current != '"') {
            if (current == '\\') {
                pauseCapture();
                readEscape();
                startCapture();
            } else if (current < 0x20) {
                throw expected("valid string character");
            } else {
                read();
            }
        }
        String string = endCapture();
        read();
        return string;
    }

    private void readEscape() throws IOException {
        read();
        switch (current) {
            case '"', '/', '\\' -> captureBuffer.append((char) current);
            case 'b' -> captureBuffer.append('\b');
            case 'f' -> captureBuffer.append('\f');
            case 'n' -> captureBuffer.append('\n');
            case 'r' -> captureBuffer.append('\r');
            case 't' -> captureBuffer.append('\t');
            case 'u' -> {
                char[] hexChars = new char[4];
                for (int i = 0; i < 4; i++) {
                    read();
                    if (!isHexDigit()) {
                        throw expected("hexadecimal digit");
                    }
                    hexChars[i] = (char) current;
                }
                captureBuffer.append((char) Integer.parseInt(new String(hexChars), 16));
            }
            default -> throw expected("valid escape sequence");
        }
        read();
    }

    private void readNumber() throws IOException {
        handler.startNumber();
        startCapture();
        readChar('-');
        int firstDigit = current;
        if (!readDigit()) {
            throw expected("digit");
        }
        if (firstDigit != '0') {
            while (readDigit()) {
                // consume remaining digits
            }
        }
        readFraction();
        readExponent();
        handler.endNumber(endCapture());
    }

    private boolean readFraction() throws IOException {
        if (!readChar('.')) {
            return false;
        }
        if (!readDigit()) {
            throw expected("digit");
        }
        while (readDigit()) {
            // consume remaining digits
        }
        return true;
    }

    private boolean readExponent() throws IOException {
        if (!readChar('e') && !readChar('E')) {
            return false;
        }
        if (!readChar('+')) {
            readChar('-');
        }
        if (!readDigit()) {
            throw expected("digit");
        }
        while (readDigit()) {
            // consume remaining digits
        }
        return true;
    }

    private boolean readChar(char ch) throws IOException {
        if (current != ch) {
            return false;
        }
        read();
        return true;
    }

    private boolean readDigit() throws IOException {
        if (!isDigit()) {
            return false;
        }
        read();
        return true;
    }

    private void skipWhiteSpace() throws IOException {
        while (isWhiteSpace()) {
            read();
        }
    }

    private void read() throws IOException {
        if (index == fill) {
            if (captureStart != -1) {
                captureBuffer.append(buffer, captureStart, fill - captureStart);
                captureStart = 0;
            }
            bufferOffset += fill;
            fill = reader.read(buffer, 0, buffer.length);
            index = 0;
            if (fill == -1) {
                current = -1;
                index++;
                return;
            }
        }
        if (current == '\n') {
            line++;
            lineOffset = bufferOffset + index;
        }
        current = buffer[index++];
    }

    private void startCapture() {
        if (captureBuffer == null) {
            captureBuffer = new StringBuilder();
        }
        captureStart = index - 1;
    }

    private void pauseCapture() {
        int end = current == -1 ? index : index - 1;
        captureBuffer.append(buffer, captureStart, end - captureStart);
        captureStart = -1;
    }

    private String endCapture() {
        int start = captureStart;
        int end = index - 1;
        captureStart = -1;
        if (captureBuffer.length() > 0) {
            captureBuffer.append(buffer, start, end - start);
            String captured = captureBuffer.toString();
            captureBuffer.setLength(0);
            return captured;
        }
        return new String(buffer, start, end - start);
    }

    /**
     * Returns the current position of the parser in the input.
     *
     * @return the current location
     */
    Location getLocation() {
        int offset = bufferOffset + index - 1;
        int column = offset - lineOffset + 1;
        return new Location(offset, line, column);
    }

    private ParseException expected(String expected) {
        if (isEndOfText()) {
            return error("Unexpected end of input");
        }
        return error("Expected " + expected);
    }

    private ParseException error(String message) {
        return new ParseException(message, getLocation());
    }

    private boolean isWhiteSpace() {
        return current == ' ' || current == '\t' || current == '\n' || current == '\r';
    }

    private boolean isDigit() {
        return current >= '0' && current <= '9';
    }

    private boolean isHexDigit() {
        return current >= '0' && current <= '9'
            || current >= 'a' && current <= 'f'
            || current >= 'A' && current <= 'F';
    }

    private boolean isEndOfText() {
        return current == -1;
    }
}
