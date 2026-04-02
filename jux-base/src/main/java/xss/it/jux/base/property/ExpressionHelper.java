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

import java.util.Arrays;

/**
 * Internal helper that manages {@link InvalidationListener} and {@link ChangeListener}
 * lists for observable properties and expressions.
 *
 * <p>This class is the backbone of the Jux property notification system. It uses a
 * sealed class hierarchy with three specialized subclasses to minimize memory overhead
 * in the common cases:</p>
 * <ul>
 *   <li>{@link SingleInvalidation} — exactly one {@link InvalidationListener}, no arrays.</li>
 *   <li>{@link SingleChange} — exactly one {@link ChangeListener}, no arrays.</li>
 *   <li>{@link Generic} — arbitrary numbers of both listener types, backed by arrays
 *       with separate size tracking to avoid resizing on every add/remove.</li>
 * </ul>
 *
 * <p>All interaction goes through the static factory methods {@code addListener},
 * {@code removeListener}, and {@code fireValueChangedEvent}. The helper instance
 * returned by add/remove replaces the previous one — callers should always store the
 * returned reference:</p>
 * <pre>{@code
 * helper = ExpressionHelper.addListener(helper, this, listener);
 * }</pre>
 *
 * <p><strong>Thread safety:</strong> This class is intentionally <em>not</em>
 * thread-safe. Properties in Jux (like JavaFX) are designed for single-threaded use
 * from the application thread. No synchronization is performed.</p>
 *
 * <p><strong>Exception safety:</strong> When firing listeners, if any listener throws
 * an exception, the remaining listeners are still notified. Exceptions are silently
 * caught so they do not prevent other listeners from firing.</p>
 *
 * @param <T> the type of the observed value
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public sealed abstract class ExpressionHelper<T>
        permits ExpressionHelper.SingleInvalidation,
                ExpressionHelper.SingleChange,
                ExpressionHelper.Generic {

    /**
     * Logger for reporting exceptions thrown by listeners during notification.
     */
    private static final System.Logger LOG = System.getLogger("xss.it.jux.base.property");

    // -----------------------------------------------------------------------
    //  Static factory / convenience methods
    // -----------------------------------------------------------------------

    /**
     * Adds an {@link InvalidationListener} to the given helper, creating a new helper
     * if none exists yet.
     *
     * <p>If {@code helper} is {@code null}, a lightweight {@link SingleInvalidation}
     * instance is returned. If a helper already exists, it is asked to absorb the new
     * listener, potentially upgrading to a {@link Generic} instance.</p>
     *
     * @param <T>        the value type of the observable
     * @param helper     the current helper, may be {@code null} if no listeners exist yet
     * @param observable the observable value that owns this helper, must not be {@code null}
     * @param listener   the invalidation listener to add, must not be {@code null}
     * @return a non-{@code null} helper that includes the new listener
     * @throws NullPointerException if {@code observable} or {@code listener} is {@code null}
     */
    public static <T> ExpressionHelper<T> addListener(
            ExpressionHelper<T> helper,
            ObservableValue<T> observable,
            InvalidationListener listener) {
        if (observable == null) {
            throw new NullPointerException("observable must not be null");
        }
        if (listener == null) {
            throw new NullPointerException("listener must not be null");
        }
        if (helper == null) {
            return new SingleInvalidation<>(observable, listener);
        }
        return helper.addListener(listener);
    }

    /**
     * Removes an {@link InvalidationListener} from the given helper.
     *
     * <p>If the helper becomes empty after removal the method returns {@code null},
     * signalling that no helper needs to be stored any longer.</p>
     *
     * @param <T>      the value type of the observable
     * @param helper   the current helper, may be {@code null}
     * @param listener the invalidation listener to remove, must not be {@code null}
     * @return the updated helper, or {@code null} if no listeners remain
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    public static <T> ExpressionHelper<T> removeListener(
            ExpressionHelper<T> helper,
            InvalidationListener listener) {
        if (listener == null) {
            throw new NullPointerException("listener must not be null");
        }
        if (helper == null) {
            return null;
        }
        return helper.removeListener(listener);
    }

    /**
     * Adds a {@link ChangeListener} to the given helper, creating a new helper
     * if none exists yet.
     *
     * <p>If {@code helper} is {@code null}, a lightweight {@link SingleChange}
     * instance is returned. If a helper already exists, it is asked to absorb the new
     * listener, potentially upgrading to a {@link Generic} instance.</p>
     *
     * @param <T>        the value type of the observable
     * @param helper     the current helper, may be {@code null}
     * @param observable the observable value that owns this helper, must not be {@code null}
     * @param listener   the change listener to add, must not be {@code null}
     * @return a non-{@code null} helper that includes the new listener
     * @throws NullPointerException if {@code observable} or {@code listener} is {@code null}
     */
    public static <T> ExpressionHelper<T> addListener(
            ExpressionHelper<T> helper,
            ObservableValue<T> observable,
            ChangeListener<? super T> listener) {
        if (observable == null) {
            throw new NullPointerException("observable must not be null");
        }
        if (listener == null) {
            throw new NullPointerException("listener must not be null");
        }
        if (helper == null) {
            return new SingleChange<>(observable, listener);
        }
        return helper.addListener(listener);
    }

    /**
     * Removes a {@link ChangeListener} from the given helper.
     *
     * <p>If the helper becomes empty after removal the method returns {@code null},
     * signalling that no helper needs to be stored any longer.</p>
     *
     * @param <T>      the value type of the observable
     * @param helper   the current helper, may be {@code null}
     * @param listener the change listener to remove, must not be {@code null}
     * @return the updated helper, or {@code null} if no listeners remain
     * @throws NullPointerException if {@code listener} is {@code null}
     */
    public static <T> ExpressionHelper<T> removeListener(
            ExpressionHelper<T> helper,
            ChangeListener<? super T> listener) {
        if (listener == null) {
            throw new NullPointerException("listener must not be null");
        }
        if (helper == null) {
            return null;
        }
        return helper.removeListener(listener);
    }

    /**
     * Fires value-changed notifications on the given helper.
     *
     * <p>If the helper is {@code null} (no listeners registered), this method
     * does nothing. Otherwise it delegates to the helper's
     * {@link #fireValueChangedEvent()} method.</p>
     *
     * @param <T>    the value type of the observable
     * @param helper the current helper, may be {@code null}
     */
    public static <T> void fireValueChangedEvent(ExpressionHelper<T> helper) {
        if (helper != null) {
            helper.fireValueChangedEvent();
        }
    }

    // -----------------------------------------------------------------------
    //  Instance state and abstract contract
    // -----------------------------------------------------------------------

    /**
     * The observable value that owns this helper. Passed to listeners during
     * notification so they know which observable fired the event.
     */
    protected final ObservableValue<T> observable;

    /**
     * Creates a new helper bound to the given observable.
     *
     * @param observable the owning observable value, must not be {@code null}
     */
    protected ExpressionHelper(ObservableValue<T> observable) {
        this.observable = observable;
    }

    /**
     * Adds an {@link InvalidationListener} to this helper.
     *
     * <p>Subclasses may return a different helper instance (e.g. upgrading from
     * a single-listener helper to a {@link Generic} helper).</p>
     *
     * @param listener the listener to add, never {@code null}
     * @return the helper that should replace {@code this}
     */
    protected abstract ExpressionHelper<T> addListener(InvalidationListener listener);

    /**
     * Removes an {@link InvalidationListener} from this helper.
     *
     * <p>Returns {@code null} if no listeners remain after removal.</p>
     *
     * @param listener the listener to remove, never {@code null}
     * @return the helper that should replace {@code this}, or {@code null} if empty
     */
    protected abstract ExpressionHelper<T> removeListener(InvalidationListener listener);

    /**
     * Adds a {@link ChangeListener} to this helper.
     *
     * <p>Subclasses may return a different helper instance (e.g. upgrading from
     * a single-listener helper to a {@link Generic} helper).</p>
     *
     * @param listener the listener to add, never {@code null}
     * @return the helper that should replace {@code this}
     */
    protected abstract ExpressionHelper<T> addListener(ChangeListener<? super T> listener);

    /**
     * Removes a {@link ChangeListener} from this helper.
     *
     * <p>Returns {@code null} if no listeners remain after removal.</p>
     *
     * @param listener the listener to remove, never {@code null}
     * @return the helper that should replace {@code this}, or {@code null} if empty
     */
    protected abstract ExpressionHelper<T> removeListener(ChangeListener<? super T> listener);

    /**
     * Fires all registered listeners. Invalidation listeners fire first, then
     * change listeners. If any listener throws, the exception is logged and the
     * remaining listeners still fire.
     */
    protected abstract void fireValueChangedEvent();

    // ===================================================================
    //  SingleInvalidation — exactly one InvalidationListener, no arrays
    // ===================================================================

    /**
     * Optimized helper for the common case where only a single
     * {@link InvalidationListener} is registered and no {@link ChangeListener}s exist.
     *
     * <p>This avoids all array allocation. When a second listener of either type
     * is added, the helper upgrades itself to a {@link Generic} instance.</p>
     *
     * @param <T> the value type of the observable
     */
    static final class SingleInvalidation<T> extends ExpressionHelper<T> {

        /**
         * The sole invalidation listener managed by this helper.
         */
        private final InvalidationListener listener;

        /**
         * Creates a single-invalidation helper.
         *
         * @param observable the owning observable, must not be {@code null}
         * @param listener   the single invalidation listener, must not be {@code null}
         */
        SingleInvalidation(ObservableValue<T> observable, InvalidationListener listener) {
            super(observable);
            this.listener = listener;
        }

        /**
         * Upgrades to a {@link Generic} helper that holds both the existing
         * invalidation listener and the newly added one.
         *
         * @param listener the invalidation listener to add
         * @return a new {@link Generic} helper containing both listeners
         */
        @Override
        protected ExpressionHelper<T> addListener(InvalidationListener listener) {
            return new Generic<>(observable, this.listener, listener);
        }

        /**
         * Removes the invalidation listener if it matches.
         *
         * @param listener the listener to remove
         * @return {@code null} if the listener was removed (helper is now empty),
         *         or {@code this} if the listener did not match
         */
        @Override
        protected ExpressionHelper<T> removeListener(InvalidationListener listener) {
            if (this.listener.equals(listener)) {
                return null;
            }
            return this;
        }

        /**
         * Upgrades to a {@link Generic} helper that holds the existing
         * invalidation listener plus the new change listener.
         *
         * @param listener the change listener to add
         * @return a new {@link Generic} helper containing both listeners
         */
        @Override
        protected ExpressionHelper<T> addListener(ChangeListener<? super T> listener) {
            return new Generic<>(observable, this.listener, listener);
        }

        /**
         * No change listeners exist in this helper, so removal is always a no-op.
         *
         * @param listener the change listener to remove (ignored)
         * @return {@code this}, unchanged
         */
        @Override
        protected ExpressionHelper<T> removeListener(ChangeListener<? super T> listener) {
            return this;
        }

        /**
         * Fires the single invalidation listener. If the listener throws, the
         * exception is logged at {@link Level#WARNING}.
         */
        @Override
        protected void fireValueChangedEvent() {
            try {
                listener.invalidated(observable);
            } catch (Exception e) {
                LOG.log(System.Logger.Level.WARNING, "Listener threw exception", e);
            }
        }
    }

    // ===================================================================
    //  SingleChange — exactly one ChangeListener, no arrays
    // ===================================================================

    /**
     * Optimized helper for the common case where only a single
     * {@link ChangeListener} is registered and no {@link InvalidationListener}s exist.
     *
     * <p>This avoids all array allocation. The helper caches the current value
     * so it can supply the old value when a change fires. When a second listener
     * of either type is added, the helper upgrades to a {@link Generic} instance.</p>
     *
     * @param <T> the value type of the observable
     */
    static final class SingleChange<T> extends ExpressionHelper<T> {

        /**
         * The sole change listener managed by this helper.
         */
        private final ChangeListener<? super T> listener;

        /**
         * The most recently observed value from the observable, used to compute
         * the "old value" argument when firing the change listener.
         */
        private T currentValue;

        /**
         * Creates a single-change helper and snapshots the current value.
         *
         * @param observable the owning observable, must not be {@code null}
         * @param listener   the single change listener, must not be {@code null}
         */
        SingleChange(ObservableValue<T> observable, ChangeListener<? super T> listener) {
            super(observable);
            this.listener = listener;
            this.currentValue = observable.getValue();
        }

        /**
         * Upgrades to a {@link Generic} helper that holds both the new
         * invalidation listener and the existing change listener.
         *
         * @param listener the invalidation listener to add
         * @return a new {@link Generic} helper containing both listeners
         */
        @Override
        protected ExpressionHelper<T> addListener(InvalidationListener listener) {
            return new Generic<>(observable, listener, this.listener);
        }

        /**
         * No invalidation listeners exist in this helper, so removal is always a no-op.
         *
         * @param listener the invalidation listener to remove (ignored)
         * @return {@code this}, unchanged
         */
        @Override
        protected ExpressionHelper<T> removeListener(InvalidationListener listener) {
            return this;
        }

        /**
         * Upgrades to a {@link Generic} helper that holds both the existing
         * change listener and the newly added one.
         *
         * @param listener the change listener to add
         * @return a new {@link Generic} helper containing both listeners
         */
        @Override
        protected ExpressionHelper<T> addListener(ChangeListener<? super T> listener) {
            return new Generic<>(observable, this.listener, listener);
        }

        /**
         * Removes the change listener if it matches.
         *
         * @param listener the listener to remove
         * @return {@code null} if the listener was removed (helper is now empty),
         *         or {@code this} if the listener did not match
         */
        @Override
        protected ExpressionHelper<T> removeListener(ChangeListener<? super T> listener) {
            if (this.listener.equals(listener)) {
                return null;
            }
            return this;
        }

        /**
         * Fires the single change listener if the observable's current value
         * differs from the cached value. The cached value is updated after firing.
         *
         * <p>If the listener throws, the exception is logged at {@link Level#WARNING}.</p>
         */
        @Override
        protected void fireValueChangedEvent() {
            T oldValue = currentValue;
            currentValue = observable.getValue();
            if (!areEqual(oldValue, currentValue)) {
                try {
                    listener.changed(observable, oldValue, currentValue);
                } catch (Exception e) {
                    LOG.log(System.Logger.Level.WARNING, "Listener threw exception", e);
                }
            }
        }
    }

    // ===================================================================
    //  Generic — arrays of both listener types
    // ===================================================================

    /**
     * General-purpose helper that manages arrays of {@link InvalidationListener}s
     * and {@link ChangeListener}s.
     *
     * <p>Arrays are grown when full and compacted lazily — the {@code size} fields
     * track the logical length independently of the backing array length, so
     * removing a listener does not immediately shrink the array. This avoids
     * excessive allocation churn when listeners are rapidly added and removed.</p>
     *
     * <p>During notification the arrays are snapshot by length (not cloned) so that
     * listeners added or removed <em>during</em> a firing cycle do not affect the
     * current iteration. Structural changes take effect on the next fire.</p>
     *
     * @param <T> the value type of the observable
     */
    static final class Generic<T> extends ExpressionHelper<T> {

        /**
         * Backing array for invalidation listeners. May contain {@code null}
         * trailing slots beyond index {@link #invalidationSize} - 1.
         */
        private InvalidationListener[] invalidationListeners;

        /**
         * The number of active invalidation listeners in
         * {@link #invalidationListeners}. Always {@code <= invalidationListeners.length}.
         */
        private int invalidationSize;

        /**
         * Backing array for change listeners. May contain {@code null}
         * trailing slots beyond index {@link #changeSize} - 1.
         */
        private ChangeListener<? super T>[] changeListeners;

        /**
         * The number of active change listeners in {@link #changeListeners}.
         * Always {@code <= changeListeners.length}.
         */
        private int changeSize;

        /**
         * The most recently observed value from the observable, used to compute
         * the "old value" argument when firing change listeners.
         */
        private T currentValue;

        /**
         * {@code true} while {@link #fireValueChangedEvent()} is iterating
         * over the listener arrays. When locked, structural modifications
         * (add/remove) copy the arrays before mutating to avoid
         * {@link java.util.ConcurrentModificationException}-style issues.
         */
        private boolean locked;

        // ----- Constructors for upgrading from single-listener helpers -----

        /**
         * Creates a generic helper from two invalidation listeners.
         *
         * @param observable the owning observable
         * @param first      the first invalidation listener
         * @param second     the second invalidation listener
         */
        @SuppressWarnings({"unchecked", "rawtypes"})
        Generic(ObservableValue<T> observable,
                InvalidationListener first,
                InvalidationListener second) {
            super(observable);
            this.invalidationListeners = new InvalidationListener[]{first, second};
            this.invalidationSize = 2;
            this.changeListeners = new ChangeListener[0];
            this.changeSize = 0;
            this.currentValue = observable.getValue();
        }

        /**
         * Creates a generic helper from one invalidation listener and one change listener.
         *
         * @param observable           the owning observable
         * @param invalidationListener the invalidation listener
         * @param changeListener       the change listener
         */
        @SuppressWarnings({"unchecked", "rawtypes"})
        Generic(ObservableValue<T> observable,
                InvalidationListener invalidationListener,
                ChangeListener<? super T> changeListener) {
            super(observable);
            this.invalidationListeners = new InvalidationListener[]{invalidationListener};
            this.invalidationSize = 1;
            this.changeListeners = new ChangeListener[]{changeListener};
            this.changeSize = 1;
            this.currentValue = observable.getValue();
        }

        /**
         * Creates a generic helper from two change listeners.
         *
         * @param observable the owning observable
         * @param first      the first change listener
         * @param second     the second change listener
         */
        @SuppressWarnings({"unchecked", "rawtypes"})
        Generic(ObservableValue<T> observable,
                ChangeListener<? super T> first,
                ChangeListener<? super T> second) {
            super(observable);
            this.invalidationListeners = new InvalidationListener[0];
            this.invalidationSize = 0;
            this.changeListeners = new ChangeListener[]{first, second};
            this.changeSize = 2;
            this.currentValue = observable.getValue();
        }

        // ----- add / remove InvalidationListener -----

        /**
         * Adds an invalidation listener, growing the backing array if necessary.
         * If a fire cycle is in progress, the array is copied before mutation.
         *
         * @param listener the listener to add
         * @return {@code this} (the same generic helper, mutated in place)
         */
        @Override
        protected ExpressionHelper<T> addListener(InvalidationListener listener) {
            if (locked) {
                invalidationListeners = Arrays.copyOf(
                        invalidationListeners, invalidationSize + 1);
            } else if (invalidationSize == invalidationListeners.length) {
                invalidationListeners = Arrays.copyOf(
                        invalidationListeners, invalidationSize + (invalidationSize >> 1) + 1);
            }
            invalidationListeners[invalidationSize++] = listener;
            return this;
        }

        /**
         * Removes the first occurrence of the given invalidation listener.
         *
         * <p>If after removal the helper holds exactly one listener (of either type),
         * it downgrades to a {@link SingleInvalidation} or {@link SingleChange}
         * to save memory.</p>
         *
         * @param listener the listener to remove
         * @return the (possibly downgraded) helper, or {@code null} if empty
         */
        @Override
        protected ExpressionHelper<T> removeListener(InvalidationListener listener) {
            for (int i = 0; i < invalidationSize; i++) {
                if (invalidationListeners[i].equals(listener)) {
                    return removeInvalidationListenerAt(i);
                }
            }
            return this;
        }

        /**
         * Removes the invalidation listener at the given index, shifting subsequent
         * elements left. May downgrade to a single-listener helper.
         *
         * @param index the index of the listener to remove
         * @return the resulting helper
         */
        private ExpressionHelper<T> removeInvalidationListenerAt(int index) {
            int newInvSize = invalidationSize - 1;
            // Check if we can downgrade to a single-listener helper
            if (newInvSize == 0 && changeSize == 1) {
                return new SingleChange<>(observable, changeListeners[0]);
            }
            if (newInvSize == 1 && changeSize == 0) {
                InvalidationListener remaining = invalidationListeners[index == 0 ? 1 : 0];
                return new SingleInvalidation<>(observable, remaining);
            }
            if (newInvSize == 0 && changeSize == 0) {
                return null;
            }

            if (locked) {
                InvalidationListener[] copy = new InvalidationListener[invalidationListeners.length];
                System.arraycopy(invalidationListeners, 0, copy, 0, index);
                System.arraycopy(invalidationListeners, index + 1, copy, index, newInvSize - index);
                copy[newInvSize] = null;
                invalidationListeners = copy;
            } else {
                System.arraycopy(invalidationListeners, index + 1,
                        invalidationListeners, index, newInvSize - index);
                invalidationListeners[newInvSize] = null; // help GC
            }
            invalidationSize = newInvSize;
            return this;
        }

        // ----- add / remove ChangeListener -----

        /**
         * Adds a change listener, growing the backing array if necessary.
         * If a fire cycle is in progress, the array is copied before mutation.
         *
         * @param listener the listener to add
         * @return {@code this} (the same generic helper, mutated in place)
         */
        @SuppressWarnings("unchecked")
        @Override
        protected ExpressionHelper<T> addListener(ChangeListener<? super T> listener) {
            if (locked) {
                changeListeners = Arrays.copyOf(changeListeners, changeSize + 1);
            } else if (changeSize == changeListeners.length) {
                changeListeners = Arrays.copyOf(
                        changeListeners, changeSize + (changeSize >> 1) + 1);
            }
            changeListeners[changeSize++] = listener;
            return this;
        }

        /**
         * Removes the first occurrence of the given change listener.
         *
         * <p>If after removal the helper holds exactly one listener (of either type),
         * it downgrades to a {@link SingleInvalidation} or {@link SingleChange}
         * to save memory.</p>
         *
         * @param listener the listener to remove
         * @return the (possibly downgraded) helper, or {@code null} if empty
         */
        @Override
        protected ExpressionHelper<T> removeListener(ChangeListener<? super T> listener) {
            for (int i = 0; i < changeSize; i++) {
                if (changeListeners[i].equals(listener)) {
                    return removeChangeListenerAt(i);
                }
            }
            return this;
        }

        /**
         * Removes the change listener at the given index, shifting subsequent
         * elements left. May downgrade to a single-listener helper.
         *
         * @param index the index of the listener to remove
         * @return the resulting helper
         */
        private ExpressionHelper<T> removeChangeListenerAt(int index) {
            int newChgSize = changeSize - 1;
            // Check if we can downgrade to a single-listener helper
            if (invalidationSize == 0 && newChgSize == 1) {
                ChangeListener<? super T> remaining = changeListeners[index == 0 ? 1 : 0];
                return new SingleChange<>(observable, remaining);
            }
            if (invalidationSize == 1 && newChgSize == 0) {
                return new SingleInvalidation<>(observable, invalidationListeners[0]);
            }
            if (invalidationSize == 0 && newChgSize == 0) {
                return null;
            }

            if (locked) {
                @SuppressWarnings({"unchecked", "rawtypes"})
                ChangeListener<? super T>[] copy = new ChangeListener[changeListeners.length];
                System.arraycopy(changeListeners, 0, copy, 0, index);
                System.arraycopy(changeListeners, index + 1, copy, index, newChgSize - index);
                copy[newChgSize] = null;
                changeListeners = copy;
            } else {
                System.arraycopy(changeListeners, index + 1,
                        changeListeners, index, newChgSize - index);
                changeListeners[newChgSize] = null; // help GC
            }
            changeSize = newChgSize;
            return this;
        }

        // ----- fire -----

        /**
         * Fires all registered listeners: invalidation listeners first, then
         * change listeners (only if the value actually changed).
         *
         * <p>The {@link #locked} flag is set during iteration so that any structural
         * modifications triggered by listeners (add/remove) copy the arrays before
         * mutating, preventing corruption of the in-progress iteration.</p>
         *
         * <p>Each listener is invoked in its own try-catch block. If a listener throws,
         * the exception is logged and iteration continues with the next listener.</p>
         */
        @Override
        protected void fireValueChangedEvent() {
            // Snapshot sizes so concurrent adds don't extend the loop
            final int curInvSize = invalidationSize;
            final int curChgSize = changeSize;

            locked = true;
            try {
                // Fire invalidation listeners
                for (int i = 0; i < curInvSize; i++) {
                    try {
                        invalidationListeners[i].invalidated(observable);
                    } catch (Exception e) {
                        LOG.log(System.Logger.Level.WARNING, "Listener threw exception", e);
                    }
                }

                // Fire change listeners only if value actually changed
                if (curChgSize > 0) {
                    T oldValue = currentValue;
                    currentValue = observable.getValue();
                    if (!areEqual(oldValue, currentValue)) {
                        for (int i = 0; i < curChgSize; i++) {
                            try {
                                changeListeners[i].changed(observable, oldValue, currentValue);
                            } catch (Exception e) {
                                LOG.log(System.Logger.Level.WARNING, "Listener threw exception", e);
                            }
                        }
                    }
                }
            } finally {
                locked = false;
            }
        }
    }

    // -----------------------------------------------------------------------
    //  Utility
    // -----------------------------------------------------------------------

    /**
     * Null-safe equality check. Returns {@code true} if both values are
     * {@code null}, or if {@code a.equals(b)}.
     *
     * @param a the first value, may be {@code null}
     * @param b the second value, may be {@code null}
     * @return {@code true} if the values are considered equal
     */
    private static boolean areEqual(Object a, Object b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return a.equals(b);
    }
}
