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

package com.xss.it.jux.ui.lifecycle;

import xss.it.jux.core.exception.JuxLifecycleException;

/**
 * Tracks and enforces the lifecycle state of a Jux application.
 *
 * <p>The application proceeds through an ordered sequence of states:</p>
 * <ol>
 *   <li>{@link State#CREATED} — the application object has been constructed</li>
 *   <li>{@link State#INITIALIZED} — {@code init()} has completed</li>
 *   <li>{@link State#STARTED} — {@code start(Window)} has been called</li>
 *   <li>{@link State#STOPPED} — {@code stop()} has been called, application is shut down</li>
 * </ol>
 *
 * <p>Transitions are strictly ordered — attempting to move to a state out of
 * sequence (e.g., from {@code CREATED} directly to {@code STARTED}) throws
 * a {@link JuxLifecycleException}.</p>
 *
 * <p>This class is thread-safe. The state field is {@code volatile} to ensure
 * visibility across threads, and the {@link #transition(State, State)} method
 * is synchronized to prevent concurrent transitions.</p>
 *
 * @author XDSSWAR
 * @since 1.0
 */
public final class AppLifecycle {

    /**
     * The lifecycle states of a Jux application.
     *
     * <p>States are ordered: {@code CREATED < INITIALIZED < STARTED < STOPPED}.
     * The ordinal values reflect this ordering.</p>
     */
    public enum State {
        /** The application object has been constructed but not yet initialized. */
        CREATED,
        /** The {@code init()} method has completed successfully. */
        INITIALIZED,
        /** The {@code start(Window)} method has been called; the application is running. */
        STARTED,
        /** The {@code stop()} method has been called; the application is shut down. */
        STOPPED
    }

    /**
     * The current lifecycle state. Volatile for cross-thread visibility.
     */
    private volatile State state = State.CREATED;

    /**
     * Creates a new lifecycle tracker in the {@link State#CREATED} state.
     */
    public AppLifecycle() {
        // Starts in CREATED state
    }

    /**
     * Transitions the lifecycle from an expected state to the next state.
     *
     * <p>If the current state does not match {@code expected}, a
     * {@link JuxLifecycleException} is thrown with details about the
     * expected and actual states.</p>
     *
     * <p>This method is synchronized to prevent concurrent transitions.</p>
     *
     * @param expected the state the lifecycle must currently be in
     * @param next     the state to transition to
     * @throws JuxLifecycleException if the current state does not match {@code expected}
     * @throws NullPointerException  if {@code expected} or {@code next} is {@code null}
     */
    public synchronized void transition(State expected, State next) throws JuxLifecycleException {
        if (expected == null) {
            throw new NullPointerException("expected state must not be null");
        }
        if (next == null) {
            throw new NullPointerException("next state must not be null");
        }
        if (state != expected) {
            throw new JuxLifecycleException(
                    "Cannot transition to " + next + ": expected current state " + expected
                            + " but was " + state,
                    expected.name(),
                    state.name()
            );
        }
        state = next;
    }

    /**
     * Returns the current lifecycle state.
     *
     * @return the current state, never {@code null}
     */
    public State current() {
        return state;
    }

    /**
     * Returns {@code true} if the current state is at least the given state.
     *
     * <p>State ordering is based on enum ordinal values:
     * {@code CREATED(0) < INITIALIZED(1) < STARTED(2) < STOPPED(3)}.</p>
     *
     * @param s the state to compare against
     * @return {@code true} if the current state's ordinal is greater than
     *         or equal to {@code s}'s ordinal
     * @throws NullPointerException if {@code s} is {@code null}
     */
    public boolean isAtLeast(State s) {
        if (s == null) {
            throw new NullPointerException("state must not be null");
        }
        return state.ordinal() >= s.ordinal();
    }
}
