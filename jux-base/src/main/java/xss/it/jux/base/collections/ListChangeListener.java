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

import java.util.List;

/**
 * A listener that receives notifications of changes to an {@link ObservableList}.
 *
 * <p>Each notification is delivered as a {@link Change} object that describes
 * one or more contiguous modifications (additions, removals, replacements)
 * that were applied to the list in a single logical operation.</p>
 *
 * <p>This is a {@link FunctionalInterface} and can be used as a lambda:</p>
 * <pre>{@code
 * list.addListener((ListChangeListener<String>) change -> {
 *     while (change.next()) {
 *         if (change.wasAdded()) {
 *             System.out.println("Added: " + change.getAddedSubList());
 *         }
 *         if (change.wasRemoved()) {
 *             System.out.println("Removed: " + change.getRemoved());
 *         }
 *     }
 * });
 * }</pre>
 *
 * @param <E> the element type of the observed list
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@FunctionalInterface
public interface ListChangeListener<E> {

    /**
     * Called after a change has been made to an {@link ObservableList}.
     *
     * <p>The {@code change} object is only valid for the duration of this
     * callback. Callers must not retain a reference to it after returning.</p>
     *
     * @param change the change descriptor, never {@code null}
     */
    void onChanged(Change<? extends E> change);

    /**
     * Represents a single report of one or more contiguous changes applied
     * to an {@link ObservableList}.
     *
     * <p>A {@code Change} may describe multiple sub-changes. Use {@link #next()}
     * to iterate through them and {@link #reset()} to rewind to the beginning.</p>
     *
     * <p>For each sub-change, inspect the kind of modification using
     * {@link #wasAdded()}, {@link #wasRemoved()}, {@link #wasReplaced()},
     * {@link #wasPermutated()}, and {@link #wasUpdated()}.</p>
     *
     * @param <E> the element type of the list
     */
    abstract class Change<E> {

        /**
         * The observable list that was changed.
         */
        private final ObservableList<E> list;

        /**
         * Constructs a new {@code Change} associated with the given list.
         *
         * @param list the observable list that was modified, must not be {@code null}
         */
        protected Change(ObservableList<E> list) {
            this.list = list;
        }

        /**
         * Advances the cursor to the next sub-change within this change report.
         *
         * <p>Must be called before accessing any sub-change properties. Returns
         * {@code false} when there are no more sub-changes.</p>
         *
         * @return {@code true} if there is another sub-change to inspect
         */
        public abstract boolean next();

        /**
         * Resets the cursor so that {@link #next()} will start from the first
         * sub-change again.
         */
        public abstract void reset();

        /**
         * Returns the observable list that was changed.
         *
         * @return the source list, never {@code null}
         */
        public ObservableList<E> getList() {
            return list;
        }

        /**
         * Returns the start index (inclusive) of the current sub-change range
         * within the list.
         *
         * @return the inclusive start index
         */
        public abstract int getFrom();

        /**
         * Returns the end index (exclusive) of the current sub-change range
         * within the list.
         *
         * @return the exclusive end index
         */
        public abstract int getTo();

        /**
         * Returns an unmodifiable list of elements that were added during the
         * current sub-change.
         *
         * @return the added elements, never {@code null} (may be empty)
         */
        public abstract List<E> getAddedSubList();

        /**
         * Returns an unmodifiable list of elements that were removed during the
         * current sub-change.
         *
         * @return the removed elements, never {@code null} (may be empty)
         */
        public abstract List<E> getRemoved();

        /**
         * Indicates whether elements were added in the current sub-change.
         *
         * @return {@code true} if at least one element was added
         */
        public boolean wasAdded() {
            return !getAddedSubList().isEmpty();
        }

        /**
         * Indicates whether elements were removed in the current sub-change.
         *
         * @return {@code true} if at least one element was removed
         */
        public boolean wasRemoved() {
            return !getRemoved().isEmpty();
        }

        /**
         * Indicates whether this sub-change is a replacement — elements were
         * both removed and added at the same position.
         *
         * @return {@code true} if the sub-change is a replacement
         */
        public boolean wasReplaced() {
            return wasAdded() && wasRemoved();
        }

        /**
         * Indicates whether this sub-change is a permutation (reordering).
         *
         * <p>The default implementation returns {@code false}. Subclasses that
         * support permutation changes should override this method.</p>
         *
         * @return {@code true} if the sub-change is a permutation
         */
        public boolean wasPermutated() {
            return false;
        }

        /**
         * Indicates whether this sub-change is an in-place update of existing
         * elements (e.g., an element's observable property changed).
         *
         * <p>The default implementation returns {@code false}. Subclasses that
         * support update notifications should override this method.</p>
         *
         * @return {@code true} if the sub-change is an in-place update
         */
        public boolean wasUpdated() {
            return false;
        }

        /**
         * Returns the number of elements that were added in the current sub-change.
         *
         * @return the number of added elements
         */
        public int getAddedSize() {
            return getAddedSubList().size();
        }

        /**
         * Returns the number of elements that were removed in the current sub-change.
         *
         * @return the number of removed elements
         */
        public int getRemovedSize() {
            return getRemoved().size();
        }
    }
}
