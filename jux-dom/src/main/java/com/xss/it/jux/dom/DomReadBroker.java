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

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import xss.it.jux.core.exception.JuxDomException;

/**
 * Manages the synchronous read round-trip between Java and the JS runtime.
 *
 * <p>Lifecycle per read:</p>
 * <ol>
 *   <li>Caller generates a UUID-based read ID</li>
 *   <li>A {@link SynchronousQueue} is placed into the pending map</li>
 *   <li>The evaluator is invoked with the JS expression</li>
 *   <li>The calling virtual thread parks on {@code queue.poll(timeout)}</li>
 *   <li>When JS evaluates the expression and sends the result back via IPC,
 *       {@link #deliver(String, String)} wakes the parked thread</li>
 *   <li>Caller returns the result or throws {@link JuxDomException} on timeout</li>
 * </ol>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
final class DomReadBroker {

    /**
     * Maximum time in milliseconds to wait for a read result before timing out.
     */
    private static final long READ_TIMEOUT_MS = 5_000;

    /**
     * Map of pending read operations keyed by read ID.
     */
    private static final ConcurrentHashMap<String, SynchronousQueue<String>> pending =
            new ConcurrentHashMap<>();

    /**
     * Private constructor to prevent instantiation.
     */
    private DomReadBroker() {}

    /**
     * Executes a synchronous DOM read operation. Parks the calling virtual thread
     * until the result is delivered or the timeout expires.
     *
     * <p>Must <strong>never</strong> be called from the OS main thread.</p>
     *
     * @param readId       a unique identifier for this read operation
     * @param jsExpression the JS expression to evaluate
     * @param evaluator    the consumer that sends the JS expression for evaluation
     * @return the string result from JS, or {@code null} if JS returned null/undefined
     * @throws JuxDomException if the read times out or the thread is interrupted
     */
    static String execute(String readId, String jsExpression, Consumer<String> evaluator) {
        var queue = new SynchronousQueue<String>(true);
        pending.put(readId, queue);

        try {
            evaluator.accept(jsExpression);

            String result = queue.poll(READ_TIMEOUT_MS, TimeUnit.MILLISECONDS);
            if (result == null) {
                throw JuxDomException.forScript(jsExpression,
                        "DOM read timed out after %dms -- JS may not have responded"
                                .formatted(READ_TIMEOUT_MS));
            }
            return result.isEmpty() ? null : result;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw JuxDomException.forScript(jsExpression, "DOM read interrupted");
        } finally {
            pending.remove(readId);
        }
    }

    /**
     * Delivers a read result from the IPC handler, waking the parked thread.
     *
     * <p>Called when the JS runtime sends back the result for a pending read.
     * This method must return immediately.</p>
     *
     * @param readId the read ID that was used when the read was initiated
     * @param result the result value from JS evaluation
     */
    static void deliver(String readId, String result) {
        var queue = pending.remove(readId);
        if (queue != null) {
            try {
                // Use a timed offer to handle the case where the polling thread
                // hasn't started waiting yet. This ensures delivery succeeds even
                // if deliver() runs slightly before poll() in execute().
                queue.offer(result != null ? result : "", READ_TIMEOUT_MS, java.util.concurrent.TimeUnit.MILLISECONDS);
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * Generates a unique read ID based on a random UUID.
     *
     * @return a new unique read ID string
     */
    static String generateReadId() {
        return UUID.randomUUID().toString();
    }

    /**
     * Returns the number of pending reads. Intended for testing and diagnostics.
     *
     * @return the number of currently pending read operations
     */
    static int pendingCount() {
        return pending.size();
    }
}
