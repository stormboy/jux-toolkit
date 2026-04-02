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
 * Runtime exception thrown when a property or component is in an invalid state.
 *
 * <p>Captures the property name and a description of why the state is invalid,
 * providing diagnostic context for state-related errors in the Jux framework.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class JuxStateException extends JuxRuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * The name of the property that is in an invalid state.
     */
    private final String propertyName;

    /**
     * A description of why the state is invalid.
     */
    private final String reason;

    /**
     * Constructs a new {@code JuxStateException} with the specified message,
     * property name, and reason.
     *
     * @param message      the detail message describing the error
     * @param propertyName the name of the property in an invalid state
     * @param reason       the reason the state is invalid
     */
    public JuxStateException(String message, String propertyName, String reason) {
        super(message);
        this.propertyName = propertyName;
        this.reason = reason;
    }

    /**
     * Constructs a new {@code JuxStateException} with the specified message,
     * property name, reason, and underlying cause.
     *
     * @param message      the detail message describing the error
     * @param propertyName the name of the property in an invalid state
     * @param reason       the reason the state is invalid
     * @param cause        the underlying cause of this exception
     */
    public JuxStateException(String message, String propertyName, String reason, Throwable cause) {
        super(message, cause);
        this.propertyName = propertyName;
        this.reason = reason;
    }

    /**
     * Returns the name of the property that is in an invalid state.
     *
     * @return the property name
     */
    public String getPropertyName() {
        return propertyName;
    }

    /**
     * Returns the reason the state is invalid.
     *
     * @return the reason description
     */
    public String getReason() {
        return reason;
    }

    /**
     * Creates a new {@code JuxStateException} for an invalid property state.
     *
     * @param name   the name of the property in an invalid state
     * @param reason a human-readable description of why the state is invalid
     * @return a new {@code JuxStateException} instance
     */
    public static JuxStateException forProperty(String name, String reason) {
        String message = String.format("Invalid state for property '%s': %s", name, reason);
        return new JuxStateException(message, name, reason);
    }
}
