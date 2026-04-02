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

package xss.it.jux.base.collections;

/**
 * A listener that receives notifications of changes to an {@link ObservableSet}.
 *
 * <p>Each notification is delivered as a {@link Change} object that describes
 * a single element-level modification (addition or removal) applied to the set.</p>
 *
 * <p>This is a {@link FunctionalInterface} and can be used as a lambda:</p>
 * <pre>{@code
 * set.addListener((SetChangeListener<String>) change -> {
 *     if (change.wasAdded()) {
 *         System.out.println("Added: " + change.getElementAdded());
 *     }
 *     if (change.wasRemoved()) {
 *         System.out.println("Removed: " + change.getElementRemoved());
 *     }
 * });
 * }</pre>
 *
 * @param <E> the element type of the observed set
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@FunctionalInterface
public interface SetChangeListener<E> {

    /**
     * Called after a change has been made to an {@link ObservableSet}.
     *
     * <p>The {@code change} object is only valid for the duration of this
     * callback. Callers must not retain a reference to it after returning.</p>
     *
     * @param change the change descriptor, never {@code null}
     */
    void onChanged(Change<? extends E> change);

    /**
     * Represents a single element-level change applied to an {@link ObservableSet}.
     *
     * <p>A change is either an addition ({@link #wasAdded()} is {@code true})
     * or a removal ({@link #wasRemoved()} is {@code true}), but never both
     * simultaneously for a set.</p>
     *
     * @param <E> the element type of the set
     */
    abstract class Change<E> {

        /**
         * The observable set that was changed.
         */
        private final ObservableSet<E> set;

        /**
         * Constructs a new {@code Change} associated with the given set.
         *
         * @param set the observable set that was modified, must not be {@code null}
         */
        protected Change(ObservableSet<E> set) {
            this.set = set;
        }

        /**
         * Returns the observable set that was changed.
         *
         * @return the source set, never {@code null}
         */
        public ObservableSet<E> getSet() {
            return set;
        }

        /**
         * Indicates whether an element was added to the set as part of this change.
         *
         * @return {@code true} if an element was added
         */
        public abstract boolean wasAdded();

        /**
         * Indicates whether an element was removed from the set as part of this change.
         *
         * @return {@code true} if an element was removed
         */
        public abstract boolean wasRemoved();

        /**
         * Returns the element that was added to the set, or {@code null} if
         * this change was a removal.
         *
         * @return the added element, or {@code null}
         */
        public abstract E getElementAdded();

        /**
         * Returns the element that was removed from the set, or {@code null} if
         * this change was an addition.
         *
         * @return the removed element, or {@code null}
         */
        public abstract E getElementRemoved();
    }
}
