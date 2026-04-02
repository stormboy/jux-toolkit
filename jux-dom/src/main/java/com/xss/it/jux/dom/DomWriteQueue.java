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

import java.util.ArrayList;
import java.util.List;

/**
 * Accumulates DOM write operations into a single JS script for batch flush.
 *
 * <p>Each write is appended as a JS statement. On flush, all statements are
 * wrapped in an IIFE (Immediately Invoked Function Expression) and evaluated
 * atomically, preventing intermediate render frames between mutations.</p>
 *
 * <p>This class is <strong>NOT</strong> thread-safe. One instance should be
 * used per transaction.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
final class DomWriteQueue {

    /**
     * The list of queued JS statements.
     */
    private final List<String> statements = new ArrayList<>();

    /**
     * Enqueues a JavaScript statement for later batch execution.
     *
     * @param jsStatement the JS statement to enqueue; must not be {@code null}
     */
    void enqueue(String jsStatement) {
        statements.add(jsStatement);
    }

    /**
     * Builds the final script that executes all queued operations atomically.
     *
     * <p>All statements are wrapped inside an IIFE to avoid polluting the
     * global scope and to ensure atomic execution.</p>
     *
     * @return the combined JS script wrapped in an IIFE
     */
    String buildScript() {
        var sb = new StringBuilder("(function(){");
        for (String stmt : statements) {
            sb.append(stmt).append(';');
        }
        sb.append("})();");
        return sb.toString();
    }

    /**
     * Returns the number of queued statements.
     *
     * @return the pending statement count
     */
    int pendingCount() {
        return statements.size();
    }

    /**
     * Clears all queued statements.
     */
    void clear() {
        statements.clear();
    }
}
