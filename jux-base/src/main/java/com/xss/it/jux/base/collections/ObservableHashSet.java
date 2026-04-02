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

import xss.it.jux.base.collections.ObservableSet;
import xss.it.jux.base.collections.SetChangeListener;
import xss.it.jux.base.property.InvalidationListener;

import java.util.*;

/**
 * A fully observable {@link Set} implementation backed by a {@link HashSet}.
 *
 * <p>This class wraps a {@link HashSet} and delegates all standard set
 * operations to it. Every mutating method fires a per-element
 * {@link SetChangeListener.Change} notification followed by invalidation
 * notifications.</p>
 *
 * <p>This is the default implementation backing
 * {@link xss.it.jux.base.collections.JuxCollections#observableHashSet()}.</p>
 *
 * @param <E> the element type
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class ObservableHashSet<E> implements ObservableSet<E> {

    /**
     * The backing set that stores all elements.
     */
    private final HashSet<E> backing = new HashSet<>();

    /**
     * Registered invalidation listeners.
     */
    private final List<InvalidationListener> invalidationListeners = new ArrayList<>();

    /**
     * Registered set change listeners.
     */
    private final List<SetChangeListener<? super E>> changeListeners = new ArrayList<>();

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    /**
     * Creates an empty observable hash set.
     */
    public ObservableHashSet() {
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
    public void addListener(SetChangeListener<? super E> listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        changeListeners.add(listener);
    }

    /** {@inheritDoc} */
    @Override
    public void removeListener(SetChangeListener<? super E> listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        changeListeners.remove(listener);
    }

    // -------------------------------------------------------------------------
    // Notification helpers
    // -------------------------------------------------------------------------

    /**
     * Fires a {@link SimpleChange} representing an element addition to all
     * registered change listeners and then notifies all invalidation listeners.
     *
     * @param element the element that was added
     */
    private void fireAddChange(E element) {
        SimpleChange<E> change = new SimpleChange<>(this, element, null, true, false);

        for (SetChangeListener<? super E> listener : changeListeners) {
            listener.onChanged(change);
        }
        for (InvalidationListener listener : invalidationListeners) {
            listener.invalidated(this);
        }
    }

    /**
     * Fires a {@link SimpleChange} representing an element removal to all
     * registered change listeners and then notifies all invalidation listeners.
     *
     * @param element the element that was removed
     */
    private void fireRemoveChange(E element) {
        SimpleChange<E> change = new SimpleChange<>(this, null, element, false, true);

        for (SetChangeListener<? super E> listener : changeListeners) {
            listener.onChanged(change);
        }
        for (InvalidationListener listener : invalidationListeners) {
            listener.invalidated(this);
        }
    }

    // -------------------------------------------------------------------------
    // Mutating operations — each fires change notifications
    // -------------------------------------------------------------------------

    /**
     * Adds the specified element to this set if it is not already present,
     * and fires an addition change notification.
     *
     * @param e the element to add
     * @return {@code true} if this set did not already contain the element
     */
    @Override
    public boolean add(E e) {
        boolean added = backing.add(e);
        if (added) {
            fireAddChange(e);
        }
        return added;
    }

    /**
     * Adds all elements from the specified collection to this set. A separate
     * addition notification is fired for each element that was not already
     * present.
     *
     * @param c the collection whose elements are to be added
     * @return {@code true} if this set changed as a result
     * @throws NullPointerException if the specified collection is {@code null}
     */
    @Override
    public boolean addAll(Collection<? extends E> c) {
        boolean changed = false;
        for (E e : c) {
            if (backing.add(e)) {
                fireAddChange(e);
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Removes the specified element from this set if it is present, and fires
     * a removal change notification.
     *
     * @param o the element to remove
     * @return {@code true} if this set contained the element
     */
    @SuppressWarnings("unchecked")
    @Override
    public boolean remove(Object o) {
        boolean removed = backing.remove(o);
        if (removed) {
            fireRemoveChange((E) o);
        }
        return removed;
    }

    /**
     * Removes all elements in this set that are also contained in the
     * specified collection. A separate removal notification is fired for
     * each element that was actually removed.
     *
     * @param c the collection of elements to remove
     * @return {@code true} if this set changed as a result
     * @throws NullPointerException if the specified collection is {@code null}
     */
    @SuppressWarnings("unchecked")
    @Override
    public boolean removeAll(Collection<?> c) {
        boolean changed = false;
        for (Object o : c) {
            if (backing.remove(o)) {
                fireRemoveChange((E) o);
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Retains only the elements in this set that are also contained in the
     * specified collection. A separate removal notification is fired for
     * each element that was removed.
     *
     * @param c the collection of elements to retain
     * @return {@code true} if this set changed as a result
     * @throws NullPointerException if the specified collection is {@code null}
     */
    @Override
    public boolean retainAll(Collection<?> c) {
        // Collect elements to remove first to avoid ConcurrentModificationException
        List<E> toRemove = new ArrayList<>();
        for (E e : backing) {
            if (!c.contains(e)) {
                toRemove.add(e);
            }
        }

        boolean changed = false;
        for (E e : toRemove) {
            backing.remove(e);
            fireRemoveChange(e);
            changed = true;
        }
        return changed;
    }

    /**
     * Removes all elements from this set. A separate removal notification is
     * fired for each element that was present.
     */
    @Override
    public void clear() {
        if (backing.isEmpty()) {
            return;
        }
        // Capture elements before clearing to fire individual removal events
        List<E> snapshot = new ArrayList<>(backing);
        backing.clear();
        for (E e : snapshot) {
            fireRemoveChange(e);
        }
    }

    // -------------------------------------------------------------------------
    // Read-only Set operations — delegated to backing set
    // -------------------------------------------------------------------------

    /** {@inheritDoc} */
    @Override
    public int size() {
        return backing.size();
    }

    /** {@inheritDoc} */
    @Override
    public boolean isEmpty() {
        return backing.isEmpty();
    }

    /** {@inheritDoc} */
    @Override
    public boolean contains(Object o) {
        return backing.contains(o);
    }

    /** {@inheritDoc} */
    @Override
    public boolean containsAll(Collection<?> c) {
        return backing.containsAll(c);
    }

    /** {@inheritDoc} */
    @Override
    public Iterator<E> iterator() {
        return backing.iterator();
    }

    /** {@inheritDoc} */
    @Override
    public Object[] toArray() {
        return backing.toArray();
    }

    /** {@inheritDoc} */
    @Override
    public <T> T[] toArray(T[] a) {
        return backing.toArray(a);
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return backing.toString();
    }

    /** {@inheritDoc} */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o instanceof Set) {
            return backing.equals(o);
        }
        return false;
    }

    /** {@inheritDoc} */
    @Override
    public int hashCode() {
        return backing.hashCode();
    }

    // -------------------------------------------------------------------------
    // SimpleChange — single element-level change descriptor
    // -------------------------------------------------------------------------

    /**
     * A concrete {@link SetChangeListener.Change} representing a single
     * element-level modification to the set (addition or removal).
     *
     * @param <E> the element type
     */
    private static final class SimpleChange<E> extends SetChangeListener.Change<E> {

        /**
         * The element that was added, or {@code null} for removals.
         */
        private final E elementAdded;

        /**
         * The element that was removed, or {@code null} for additions.
         */
        private final E elementRemoved;

        /**
         * Whether an element was added.
         */
        private final boolean added;

        /**
         * Whether an element was removed.
         */
        private final boolean removed;

        /**
         * Constructs a new simple change descriptor.
         *
         * @param set            the source observable set
         * @param elementAdded   the added element (or {@code null})
         * @param elementRemoved the removed element (or {@code null})
         * @param added          whether an element was added
         * @param removed        whether an element was removed
         */
        SimpleChange(ObservableSet<E> set, E elementAdded, E elementRemoved,
                     boolean added, boolean removed) {
            super(set);
            this.elementAdded = elementAdded;
            this.elementRemoved = elementRemoved;
            this.added = added;
            this.removed = removed;
        }

        /** {@inheritDoc} */
        @Override
        public boolean wasAdded() {
            return added;
        }

        /** {@inheritDoc} */
        @Override
        public boolean wasRemoved() {
            return removed;
        }

        /** {@inheritDoc} */
        @Override
        public E getElementAdded() {
            return elementAdded;
        }

        /** {@inheritDoc} */
        @Override
        public E getElementRemoved() {
            return elementRemoved;
        }
    }
}
