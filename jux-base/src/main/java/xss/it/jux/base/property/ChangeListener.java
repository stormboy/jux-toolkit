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
 * A listener that is notified whenever the value of an {@link ObservableValue} changes.
 *
 * <p>The listener receives three arguments: the observable that changed,
 * the previous value, and the new value. This enables precise reactive
 * programming with full knowledge of what changed.</p>
 *
 * <p>This is a {@link FunctionalInterface} and can be used as a lambda:</p>
 * <pre>{@code
 * property.addListener((obs, oldVal, newVal) -> {
 *     System.out.println("Changed from " + oldVal + " to " + newVal);
 * });
 * }</pre>
 *
 * @param <T> the type of the observed value
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@FunctionalInterface
public interface ChangeListener<T> {

    /**
     * Called when the value of an {@link ObservableValue} has changed.
     *
     * <p>This method is invoked on the same thread that performed the change.
     * Implementations should not throw exceptions — if a listener throws,
     * the remaining listeners are still notified but the exception is logged.</p>
     *
     * @param observable the {@code ObservableValue} whose value changed
     * @param oldValue   the previous value (may be {@code null} for object types)
     * @param newValue   the new value (may be {@code null} for object types)
     */
    void changed(ObservableValue<? extends T> observable, T oldValue, T newValue);
}
