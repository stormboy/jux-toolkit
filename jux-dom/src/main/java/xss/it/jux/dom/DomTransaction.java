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

package xss.it.jux.dom;

/**
 * A batched DOM-write context that queues mutations and applies them in a
 * single flush, reducing the number of round-trips to the browser engine.
 *
 * <p>Usage example:</p>
 * <pre>{@code
 *   DomTransaction tx = document.transaction();
 *   tx.element("#title").setInnerText("Hello");
 *   tx.byId("subtitle").addClass("active");
 *   tx.flush(); // all writes applied at once
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface DomTransaction {

    /**
     * Returns an {@link Element} proxy for the given CSS selector whose
     * mutations will be batched in this transaction.
     *
     * @param selector the CSS selector
     * @return an element proxy bound to this transaction
     */
    Element element(String selector);

    /**
     * Returns an {@link Element} proxy for the element with the given id
     * whose mutations will be batched in this transaction.
     *
     * @param id the element id
     * @return an element proxy bound to this transaction
     */
    Element byId(String id);

    /**
     * Flushes all queued mutations to the browser engine in a single batch.
     * After this call the transaction is considered complete and should not
     * be reused.
     */
    void flush();

    /**
     * Returns the number of mutations currently queued in this transaction.
     *
     * @return the pending mutation count
     */
    int pendingCount();
}
