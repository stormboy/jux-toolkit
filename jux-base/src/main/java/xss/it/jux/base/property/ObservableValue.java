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
 * A read-only observable that wraps a value of type {@code T}.
 *
 * <p>Extends {@link Observable} with the ability to read the current value
 * and register {@link ChangeListener}s that receive the old and new values
 * whenever a change occurs.</p>
 *
 * <p>This is the read-only counterpart to {@link WritableValue}. Together
 * they form the basis for the {@link Property} interface which combines both.</p>
 *
 * @param <T> the type of the wrapped value
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface ObservableValue<T> extends Observable {

    /**
     * Returns the current value of this observable.
     *
     * @return the current value, may be {@code null} for object-typed observables
     */
    T getValue();

    /**
     * Adds a {@link ChangeListener} that is notified whenever the value changes.
     *
     * <p>The listener receives the observable, the old value, and the new value.
     * If the same listener is added more than once, it will be notified multiple
     * times per change.</p>
     *
     * @param listener the change listener to register, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    void addListener(ChangeListener<? super T> listener);

    /**
     * Removes a previously registered {@link ChangeListener}.
     *
     * <p>If the listener was registered more than once, only one registration
     * is removed. If the listener was never registered, this method is a no-op.</p>
     *
     * @param listener the change listener to remove, must not be {@code null}
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    void removeListener(ChangeListener<? super T> listener);
}
