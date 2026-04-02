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
 * A listener that is notified when an {@link Observable} becomes invalid.
 *
 * <p>Unlike {@link ChangeListener}, an invalidation listener does not receive
 * the old and new values. It is a lightweight notification that the value
 * <em>may</em> have changed — useful for lazy evaluation patterns where
 * recomputation is deferred until the value is actually read.</p>
 *
 * <p>This is a {@link FunctionalInterface} and can be used as a lambda:</p>
 * <pre>{@code
 * observable.addListener(obs -> System.out.println("Invalidated!"));
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@FunctionalInterface
public interface InvalidationListener {

    /**
     * Called when the given {@link Observable} has been invalidated.
     *
     * <p>Implementations should avoid expensive computation in this callback.
     * If the actual new value is needed, use a {@link ChangeListener} instead.</p>
     *
     * @param observable the observable that was invalidated, never {@code null}
     */
    void invalidated(Observable observable);
}
