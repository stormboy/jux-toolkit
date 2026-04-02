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
import java.io.Writer;

/**
 * A lightweight writing buffer that reduces the number of write operations
 * performed on the underlying writer by batching characters into an internal
 * array.
 *
 * <p>This implementation is <strong>not thread-safe</strong>. It deliberately
 * deviates from the standard {@link Writer} contract — it does not flush or
 * close the wrapped writer, nor does it verify that the wrapped writer is open.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 */
class WritingBuffer extends Writer {

    private final Writer writer;
    private final char[] buffer;
    private int fill = 0;

    /**
     * Creates a new writing buffer with a default buffer size of 16 characters.
     *
     * @param writer the underlying writer to buffer writes to
     */
    WritingBuffer(Writer writer) {
        this(writer, 16);
    }

    /**
     * Creates a new writing buffer with the specified buffer size.
     *
     * @param writer     the underlying writer to buffer writes to
     * @param bufferSize the size of the internal character buffer
     */
    WritingBuffer(Writer writer, int bufferSize) {
        this.writer = writer;
        buffer = new char[bufferSize];
    }

    @Override
    public void write(int c) throws IOException {
        if (fill > buffer.length - 1) {
            flush();
        }
        buffer[fill++] = (char) c;
    }

    @Override
    public void write(char[] cbuf, int off, int len) throws IOException {
        if (fill > buffer.length - len) {
            flush();
            if (len > buffer.length) {
                writer.write(cbuf, off, len);
                return;
            }
        }
        System.arraycopy(cbuf, off, buffer, fill, len);
        fill += len;
    }

    @Override
    public void write(String str, int off, int len) throws IOException {
        if (fill > buffer.length - len) {
            flush();
            if (len > buffer.length) {
                writer.write(str, off, len);
                return;
            }
        }
        str.getChars(off, off + len, buffer, fill);
        fill += len;
    }

    /**
     * Flushes the internal buffer to the wrapped writer but does
     * <strong>not</strong> flush the wrapped writer itself.
     */
    @Override
    public void flush() throws IOException {
        writer.write(buffer, 0, fill);
        fill = 0;
    }

    /**
     * No-op — does not close or flush the wrapped writer.
     */
    @Override
    public void close() throws IOException {
        // intentionally empty
    }
}
