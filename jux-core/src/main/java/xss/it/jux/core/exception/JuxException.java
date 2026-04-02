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
 * Base checked exception for the Jux toolkit.
 *
 * <p>All domain-specific checked exceptions in the Jux framework extend this class,
 * providing a consistent hierarchy for error handling across the toolkit.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class JuxException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new {@code JuxException} with the specified detail message.
     *
     * @param message the detail message describing the error
     */
    public JuxException(String message) {
        super(message);
    }

    /**
     * Constructs a new {@code JuxException} with the specified detail message and cause.
     *
     * @param message the detail message describing the error
     * @param cause   the underlying cause of this exception
     */
    public JuxException(String message, Throwable cause) {
        super(message, cause);
    }
}
