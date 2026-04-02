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

package xss.it.jux.base.property;

/**
 * The root interface for all observable objects in the Jux property system.
 *
 * <p>An {@code Observable} allows registration of {@link InvalidationListener}s
 * that are notified whenever the observable becomes invalid — meaning its value
 * may have changed but has not necessarily been recomputed yet. This supports
 * lazy evaluation patterns where the actual value is only computed on demand.</p>
 *
 * <p>All observable values, properties, and observable collections implement
 * this interface.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface Observable {

    /**
     * Adds an {@link InvalidationListener} that will be notified whenever
     * this observable becomes invalid.
     *
     * <p>If the same listener instance is added more than once, it will be
     * notified multiple times. The listener is held by a strong reference,
     * so it will not be garbage collected while registered.</p>
     *
     * @param listener the listener to register, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    void addListener(InvalidationListener listener);

    /**
     * Removes a previously registered {@link InvalidationListener}.
     *
     * <p>If the listener was registered more than once, only one registration
     * is removed. If the listener was never registered, this method is a no-op.</p>
     *
     * @param listener the listener to remove, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    void removeListener(InvalidationListener listener);
}
