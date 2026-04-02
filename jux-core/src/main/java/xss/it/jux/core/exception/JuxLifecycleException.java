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

package xss.it.jux.core.exception;

/**
 * Exception thrown when an operation violates the expected lifecycle state.
 *
 * <p>Captures the expected and actual states to aid in diagnosing lifecycle
 * ordering issues in the Jux framework.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class JuxLifecycleException extends JuxException {

    private static final long serialVersionUID = 1L;

    /**
     * The expected lifecycle state.
     */
    private final String expectedState;

    /**
     * The actual lifecycle state that was encountered.
     */
    private final String actualState;

    /**
     * Constructs a new {@code JuxLifecycleException} with the specified message,
     * expected state, and actual state.
     *
     * @param message       the detail message describing the error
     * @param expectedState the expected lifecycle state
     * @param actualState   the actual lifecycle state
     */
    public JuxLifecycleException(String message, String expectedState, String actualState) {
        super(message);
        this.expectedState = expectedState;
        this.actualState = actualState;
    }

    /**
     * Constructs a new {@code JuxLifecycleException} with the specified message,
     * expected state, actual state, and underlying cause.
     *
     * @param message       the detail message describing the error
     * @param expectedState the expected lifecycle state
     * @param actualState   the actual lifecycle state
     * @param cause         the underlying cause of this exception
     */
    public JuxLifecycleException(String message, String expectedState, String actualState, Throwable cause) {
        super(message, cause);
        this.expectedState = expectedState;
        this.actualState = actualState;
    }

    /**
     * Returns the expected lifecycle state.
     *
     * @return the expected state
     */
    public String getExpectedState() {
        return expectedState;
    }

    /**
     * Returns the actual lifecycle state that was encountered.
     *
     * @return the actual state
     */
    public String getActualState() {
        return actualState;
    }

    /**
     * Creates a new {@code JuxLifecycleException} for a lifecycle state mismatch.
     *
     * @param expected the expected lifecycle state
     * @param actual   the actual lifecycle state
     * @return a new {@code JuxLifecycleException} instance
     */
    public static JuxLifecycleException of(String expected, String actual) {
        String message = String.format("Lifecycle violation: expected state '%s' but was '%s'", expected, actual);
        return new JuxLifecycleException(message, expected, actual);
    }
}
