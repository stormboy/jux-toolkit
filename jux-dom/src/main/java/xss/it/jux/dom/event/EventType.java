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

package xss.it.jux.dom.event;

/**
 * A type-safe event type that supports hierarchy through a super-type chain.
 * Each {@code EventType} can optionally reference a parent (super) type,
 * enabling handlers registered for a parent type to receive events of any
 * child type.
 *
 * <p>This design mirrors the JavaFX {@code EventType} pattern, providing
 * compile-time type safety through the generic parameter {@code T}.</p>
 *
 * @param <T> the event class this type is associated with
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class EventType<T extends Event> {

    /**
     * The parent event type in the hierarchy, or {@code null} for root types.
     */
    private final EventType<? super T> superType;

    /**
     * The human-readable name of this event type.
     */
    private final String name;

    /**
     * Creates a root event type with no parent.
     *
     * @param name the name of this event type; must not be {@code null}
     */
    public EventType(String name) {
        this(null, name);
    }

    /**
     * Creates a child event type with the given parent.
     *
     * @param superType the parent event type, or {@code null} for a root type
     * @param name      the name of this event type; must not be {@code null}
     */
    public EventType(EventType<? super T> superType, String name) {
        if (name == null) {
            throw new IllegalArgumentException("EventType name must not be null");
        }
        this.superType = superType;
        this.name = name;
    }

    /**
     * Returns the parent event type, or {@code null} if this is a root type.
     *
     * @return the super type, or {@code null}
     */
    public EventType<? super T> getSuperType() {
        return superType;
    }

    /**
     * Returns the human-readable name of this event type.
     *
     * @return the name of this event type
     */
    public String getName() {
        return name;
    }

    /**
     * Returns a string representation of this event type, which is its name.
     *
     * @return the name of this event type
     */
    @Override
    public String toString() {
        return name;
    }
}
