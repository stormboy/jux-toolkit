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

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import xss.it.jux.dom.Console;

/**
 * Implementation of {@link Console} that proxies to the browser's developer
 * {@code console} object via fire-and-forget JS evaluation.
 *
 * <p>All methods generate the appropriate {@code console.*(...)} JS call and
 * pass it to the write evaluator. None of them block.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
final class ConsoleImpl implements Console {

    /**
     * Fire-and-forget JS evaluator for all console operations.
     */
    private final Consumer<String> writeEval;

    /**
     * Constructs a new {@code ConsoleImpl}.
     *
     * @param writeEval the fire-and-forget JS evaluator; must not be {@code null}
     */
    ConsoleImpl(Consumer<String> writeEval) {
        this.writeEval = Objects.requireNonNull(writeEval, "writeEval");
    }

    /**
     * Formats arguments for a console call by quoting each as a JS string.
     *
     * @param args the arguments to format
     * @return the comma-separated quoted arguments
     */
    private String formatArgs(Object... args) {
        if (args == null || args.length == 0) return "";
        return Arrays.stream(args)
                .map(a -> a == null ? "'null'" : JsString.quote(String.valueOf(a)))
                .collect(Collectors.joining(","));
    }

    /** {@inheritDoc} */
    @Override
    public void log(Object... args) {
        writeEval.accept("console.log(%s)".formatted(formatArgs(args)));
    }

    /** {@inheritDoc} */
    @Override
    public void warn(Object... args) {
        writeEval.accept("console.warn(%s)".formatted(formatArgs(args)));
    }

    /** {@inheritDoc} */
    @Override
    public void error(Object... args) {
        writeEval.accept("console.error(%s)".formatted(formatArgs(args)));
    }

    /** {@inheritDoc} */
    @Override
    public void info(Object... args) {
        writeEval.accept("console.info(%s)".formatted(formatArgs(args)));
    }

    /** {@inheritDoc} */
    @Override
    public void debug(Object... args) {
        writeEval.accept("console.debug(%s)".formatted(formatArgs(args)));
    }

    /** {@inheritDoc} */
    @Override
    public void clear() {
        writeEval.accept("console.clear()");
    }

    /** {@inheritDoc} */
    @Override
    public void table(Object data) {
        writeEval.accept("console.table(%s)".formatted(
                data == null ? "null" : JsString.quote(String.valueOf(data))));
    }

    /** {@inheritDoc} */
    @Override
    public void time(String label) {
        Objects.requireNonNull(label, "label");
        writeEval.accept("console.time(%s)".formatted(JsString.quote(label)));
    }

    /** {@inheritDoc} */
    @Override
    public void timeEnd(String label) {
        Objects.requireNonNull(label, "label");
        writeEval.accept("console.timeEnd(%s)".formatted(JsString.quote(label)));
    }

    /** {@inheritDoc} */
    @Override
    public void group(String label) {
        Objects.requireNonNull(label, "label");
        writeEval.accept("console.group(%s)".formatted(JsString.quote(label)));
    }

    /** {@inheritDoc} */
    @Override
    public void groupEnd() {
        writeEval.accept("console.groupEnd()");
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "Console[]";
    }
}
