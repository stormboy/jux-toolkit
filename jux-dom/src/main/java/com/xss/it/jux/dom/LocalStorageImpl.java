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

package com.xss.it.jux.dom;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

import xss.it.jux.dom.LocalStorage;

/**
 * Implementation of {@link LocalStorage} that proxies to the browser's
 * {@code window.localStorage} via JS evaluation.
 *
 * <p>Read methods ({@link #getItem(String)}, {@link #length()}, {@link #key(int)})
 * use the blocking read evaluator. Write methods ({@link #setItem(String, String)},
 * {@link #removeItem(String)}, {@link #clear()}) use fire-and-forget.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
final class LocalStorageImpl implements LocalStorage {

    /**
     * Fire-and-forget JS evaluator for write operations.
     */
    private final Consumer<String> writeEval;

    /**
     * Blocking JS evaluator for read operations.
     */
    private final Function<String, String> readEval;

    /**
     * Constructs a new {@code LocalStorageImpl}.
     *
     * @param writeEval the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval  the blocking JS evaluator; must not be {@code null}
     */
    LocalStorageImpl(Consumer<String> writeEval, Function<String, String> readEval) {
        this.writeEval = Objects.requireNonNull(writeEval, "writeEval");
        this.readEval = Objects.requireNonNull(readEval, "readEval");
    }

    /** {@inheritDoc} */
    @Override
    public String getItem(String key) {
        Objects.requireNonNull(key, "key");
        return readEval.apply("localStorage.getItem(%s)".formatted(JsString.quote(key)));
    }

    /** {@inheritDoc} */
    @Override
    public void setItem(String key, String value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        writeEval.accept("localStorage.setItem(%s,%s)".formatted(
                JsString.quote(key), JsString.quote(value)));
    }

    /** {@inheritDoc} */
    @Override
    public void removeItem(String key) {
        Objects.requireNonNull(key, "key");
        writeEval.accept("localStorage.removeItem(%s)".formatted(JsString.quote(key)));
    }

    /** {@inheritDoc} */
    @Override
    public void clear() {
        writeEval.accept("localStorage.clear()");
    }

    /** {@inheritDoc} */
    @Override
    public int length() {
        String v = readEval.apply("localStorage.length");
        if (v == null) return 0;
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** {@inheritDoc} */
    @Override
    public String key(int index) {
        return readEval.apply("localStorage.key(%d)".formatted(index));
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "LocalStorage[]";
    }
}
