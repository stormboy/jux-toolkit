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

package com.xss.it.jux.base.collections;

import xss.it.jux.base.collections.ListChangeListener;
import xss.it.jux.base.collections.ObservableList;
import xss.it.jux.base.property.InvalidationListener;

import java.util.*;

/**
 * A fully observable {@link ArrayList} implementation that fires
 * {@link ListChangeListener.Change} and {@link InvalidationListener}
 * notifications on every structural modification.
 *
 * <p>This class extends {@link ArrayList} directly so that all standard
 * {@link List} operations are available. Every mutating method is overridden
 * to capture the change, notify registered {@link ListChangeListener}s with
 * a detailed {@link SimpleChange} descriptor, and then notify all registered
 * {@link InvalidationListener}s.</p>
 *
 * <p>This is the default implementation backing
 * {@link xss.it.jux.base.collections.JuxCollections#observableArrayList()}.</p>
 *
 * @param <E> the element type
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class ObservableArrayList<E> extends ArrayList<E> implements ObservableList<E> {

    private static final long serialVersionUID = 1L;

    /**
     * Registered invalidation listeners. Stored as a simple list to preserve
     * insertion order and allow duplicate registrations.
     */
    private final transient List<InvalidationListener> invalidationListeners = new ArrayList<>();

    /**
     * Registered list change listeners. Stored as a simple list to preserve
     * insertion order and allow duplicate registrations.
     */
    private final transient List<ListChangeListener<? super E>> changeListeners = new ArrayList<>();

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    /**
     * Creates an empty observable array list.
     */
    public ObservableArrayList() {
        super();
    }

    // -------------------------------------------------------------------------
    // Listener management
    // -------------------------------------------------------------------------

    /** {@inheritDoc} */
    @Override
    public void addListener(InvalidationListener listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        invalidationListeners.add(listener);
    }

    /** {@inheritDoc} */
    @Override
    public void removeListener(InvalidationListener listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        invalidationListeners.remove(listener);
    }

    /** {@inheritDoc} */
    @Override
    public void addListener(ListChangeListener<? super E> listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        changeListeners.add(listener);
    }

    /** {@inheritDoc} */
    @Override
    public void removeListener(ListChangeListener<? super E> listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        changeListeners.remove(listener);
    }

    // -------------------------------------------------------------------------
    // Notification helpers
    // -------------------------------------------------------------------------

    /**
     * Fires a {@link SimpleChange} to all registered change listeners, then
     * notifies all invalidation listeners.
     *
     * @param from    the inclusive start index of the change
     * @param to      the exclusive end index of the change
     * @param added   the elements that were added (may be empty)
     * @param removed the elements that were removed (may be empty)
     */
    private void fireChange(int from, int to, List<E> added, List<E> removed) {
        // Build the change object once and reuse it for every listener
        SimpleChange<E> change = new SimpleChange<>(this, from, to, added, removed);

        // Notify all list change listeners
        for (ListChangeListener<? super E> listener : changeListeners) {
            change.reset();
            listener.onChanged(change);
        }

        // Notify all invalidation listeners
        for (InvalidationListener listener : invalidationListeners) {
            listener.invalidated(this);
        }
    }

    // -------------------------------------------------------------------------
    // Mutating operations — each fires exactly one change notification
    // -------------------------------------------------------------------------

    /**
     * Appends the specified element to the end of this list and fires a
     * change notification indicating a single addition.
     *
     * @param e the element to add
     * @return {@code true} (as specified by {@link Collection#add})
     */
    @Override
    public boolean add(E e) {
        int index = size();
        super.add(e);
        // Single element added at the end
        fireChange(index, index + 1, Collections.singletonList(e), Collections.emptyList());
        return true;
    }

    /**
     * Inserts the specified element at the specified position in this list
     * and fires a change notification indicating a single insertion.
     *
     * @param index   index at which the element is to be inserted
     * @param element the element to insert
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    @Override
    public void add(int index, E element) {
        super.add(index, element);
        // Single element inserted at the given index
        fireChange(index, index + 1, Collections.singletonList(element), Collections.emptyList());
    }

    /**
     * Appends all of the elements in the specified collection to the end of
     * this list and fires a single change notification for the entire batch.
     *
     * @param c the collection whose elements are to be added
     * @return {@code true} if this list changed as a result
     * @throws NullPointerException if the specified collection is {@code null}
     */
    @Override
    public boolean addAll(Collection<? extends E> c) {
        int from = size();
        boolean changed = super.addAll(c);
        if (changed) {
            List<E> added = new ArrayList<>(c.size());
            for (E e : c) {
                added.add(e);
            }
            fireChange(from, size(), Collections.unmodifiableList(added), Collections.emptyList());
        }
        return changed;
    }

    /**
     * Inserts all elements from the specified collection at the specified
     * position and fires a single change notification for the entire batch.
     *
     * @param index index at which to insert the first element
     * @param c     the collection whose elements are to be inserted
     * @return {@code true} if this list changed as a result
     * @throws IndexOutOfBoundsException if the index is out of range
     * @throws NullPointerException      if the specified collection is {@code null}
     */
    @Override
    public boolean addAll(int index, Collection<? extends E> c) {
        List<E> added = new ArrayList<>(c);
        boolean changed = super.addAll(index, c);
        if (changed) {
            fireChange(index, index + added.size(),
                    Collections.unmodifiableList(added), Collections.emptyList());
        }
        return changed;
    }

    /**
     * Replaces the element at the specified position with the specified element
     * and fires a change notification indicating a replacement.
     *
     * @param index   index of the element to replace
     * @param element the new element
     * @return the element previously at the specified position
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    @Override
    public E set(int index, E element) {
        E old = super.set(index, element);
        // Replacement: one element removed, one element added at the same position
        fireChange(index, index + 1,
                Collections.singletonList(element), Collections.singletonList(old));
        return old;
    }

    /**
     * Removes the first occurrence of the specified object from this list,
     * if present, and fires a change notification indicating a single removal.
     *
     * @param o the element to remove
     * @return {@code true} if the list contained the specified element
     */
    @Override
    public boolean remove(Object o) {
        int index = indexOf(o);
        if (index >= 0) {
            remove(index);
            return true;
        }
        return false;
    }

    /**
     * Removes the element at the specified position and fires a change
     * notification indicating a single removal.
     *
     * @param index the index of the element to remove
     * @return the element that was removed
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    @Override
    public E remove(int index) {
        E removed = super.remove(index);
        // Single element removed at the given index
        fireChange(index, index,
                Collections.emptyList(), Collections.singletonList(removed));
        return removed;
    }

    /**
     * Removes and returns the first element of this list and fires a change
     * notification indicating a single removal at index 0.
     *
     * @return the removed first element
     * @throws java.util.NoSuchElementException if this list is empty
     */
    @Override
    public E removeFirst() {
        return remove(0);
    }

    /**
     * Removes and returns the last element of this list and fires a change
     * notification indicating a single removal at the last index.
     *
     * @return the removed last element
     * @throws java.util.NoSuchElementException if this list is empty
     */
    @Override
    public E removeLast() {
        return remove(size() - 1);
    }

    /**
     * Removes all elements from this list and fires a single change
     * notification containing all removed elements.
     */
    @Override
    public void clear() {
        if (isEmpty()) {
            return;
        }
        // Capture all current elements before clearing
        List<E> removed = Collections.unmodifiableList(new ArrayList<>(this));
        super.clear();
        fireChange(0, 0, Collections.emptyList(), removed);
    }

    /**
     * Sorts this list using the given comparator and fires a change
     * notification indicating a full replacement (the old order removed,
     * the new order added).
     *
     * @param c the comparator to determine the order, or {@code null} for
     *          natural ordering
     */
    @Override
    public void sort(Comparator<? super E> c) {
        if (isEmpty()) {
            return;
        }
        // Capture the old order
        List<E> oldOrder = Collections.unmodifiableList(new ArrayList<>(this));
        super.sort(c);
        // Capture the new order
        List<E> newOrder = Collections.unmodifiableList(new ArrayList<>(this));
        // Only fire if the order actually changed
        if (!oldOrder.equals(newOrder)) {
            fireChange(0, size(), newOrder, oldOrder);
        }
    }

    /**
     * Clears this list and replaces its contents with the specified elements,
     * firing a single change notification.
     *
     * @param elements the new elements
     * @return {@code true} if the list changed as a result
     * @throws NullPointerException if {@code elements} is {@code null}
     */
    @Override
    @SafeVarargs
    @SuppressWarnings("varargs")
    public final boolean setAll(E... elements) {
        return setAll(Arrays.asList(elements));
    }

    /**
     * Clears this list and replaces its contents with the elements from the
     * specified collection, firing a single change notification.
     *
     * @param col the collection whose elements become the new content
     * @return {@code true} if the list changed as a result
     * @throws NullPointerException if {@code col} is {@code null}
     */
    @Override
    public boolean setAll(Collection<? extends E> col) {
        Objects.requireNonNull(col, "collection must not be null");

        // Capture old contents
        List<E> removed = Collections.unmodifiableList(new ArrayList<>(this));
        // Perform the swap without intermediate notifications
        super.clear();
        super.addAll(col);

        // Build added list
        List<E> added = Collections.unmodifiableList(new ArrayList<>(this));

        // Fire a single combined notification
        fireChange(0, size(), added, removed);
        return true;
    }

    // -------------------------------------------------------------------------
    // SimpleChange — single contiguous change descriptor
    // -------------------------------------------------------------------------

    /**
     * A concrete {@link ListChangeListener.Change} representing a single
     * contiguous modification to the list (addition, removal, or replacement).
     *
     * <p>This implementation contains exactly one sub-change, so {@link #next()}
     * returns {@code true} on the first call and {@code false} thereafter.</p>
     *
     * @param <E> the element type
     */
    private static final class SimpleChange<E> extends ListChangeListener.Change<E> {

        /**
         * The inclusive start index of the change range.
         */
        private final int from;

        /**
         * The exclusive end index of the change range.
         */
        private final int to;

        /**
         * The elements that were added during this change.
         */
        private final List<E> added;

        /**
         * The elements that were removed during this change.
         */
        private final List<E> removed;

        /**
         * Cursor state: {@code true} after {@link #next()} has been called
         * once (the single sub-change has been consumed).
         */
        private boolean consumed;

        /**
         * Constructs a new simple change descriptor.
         *
         * @param list    the source observable list
         * @param from    inclusive start index of the change
         * @param to      exclusive end index of the change
         * @param added   elements that were added (may be empty)
         * @param removed elements that were removed (may be empty)
         */
        SimpleChange(ObservableList<E> list, int from, int to,
                     List<E> added, List<E> removed) {
            super(list);
            this.from = from;
            this.to = to;
            this.added = added;
            this.removed = removed;
        }

        /** {@inheritDoc} */
        @Override
        public boolean next() {
            if (!consumed) {
                consumed = true;
                return true;
            }
            return false;
        }

        /** {@inheritDoc} */
        @Override
        public void reset() {
            consumed = false;
        }

        /** {@inheritDoc} */
        @Override
        public int getFrom() {
            return from;
        }

        /** {@inheritDoc} */
        @Override
        public int getTo() {
            return to;
        }

        /** {@inheritDoc} */
        @Override
        public List<E> getAddedSubList() {
            return added;
        }

        /** {@inheritDoc} */
        @Override
        public List<E> getRemoved() {
            return removed;
        }
    }
}
