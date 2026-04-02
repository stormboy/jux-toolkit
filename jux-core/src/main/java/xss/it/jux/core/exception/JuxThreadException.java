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

import java.util.Objects;

/**
 * Runtime exception thrown when an operation is invoked on the wrong thread.
 *
 * <p>Captures the expected and actual thread names to aid in diagnosing
 * thread-affinity violations in the Jux framework.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class JuxThreadException extends JuxRuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * The name of the thread on which the operation was expected to run.
     */
    private final String expectedThread;

    /**
     * The name of the thread on which the operation was actually invoked.
     */
    private final String actualThread;

    /**
     * Constructs a new {@code JuxThreadException} with the specified message,
     * expected thread, and actual thread.
     *
     * @param message        the detail message describing the error
     * @param expectedThread the expected thread name
     * @param actualThread   the actual thread name
     */
    public JuxThreadException(String message, String expectedThread, String actualThread) {
        super(message);
        this.expectedThread = Objects.requireNonNull(expectedThread, "expectedThread");
        this.actualThread = Objects.requireNonNull(actualThread, "actualThread");
    }

    /**
     * Constructs a new {@code JuxThreadException} with the specified message,
     * expected thread, actual thread, and underlying cause.
     *
     * @param message        the detail message describing the error
     * @param expectedThread the expected thread name
     * @param actualThread   the actual thread name
     * @param cause          the underlying cause of this exception
     */
    public JuxThreadException(String message, String expectedThread, String actualThread, Throwable cause) {
        super(message, cause);
        this.expectedThread = Objects.requireNonNull(expectedThread, "expectedThread");
        this.actualThread = Objects.requireNonNull(actualThread, "actualThread");
    }

    /**
     * Returns the name of the thread on which the operation was expected to run.
     *
     * @return the expected thread name
     */
    public String getExpectedThread() {
        return expectedThread;
    }

    /**
     * Returns the name of the thread on which the operation was actually invoked.
     *
     * @return the actual thread name
     */
    public String getActualThread() {
        return actualThread;
    }

    /**
     * Creates a new {@code JuxThreadException} indicating that an operation was
     * invoked on the wrong thread.
     *
     * @param expected the expected thread name
     * @param actual   the actual thread name
     * @return a new {@code JuxThreadException} instance
     */
    public static JuxThreadException wrongThread(String expected, String actual) {
        String message = String.format("Expected thread '%s' but running on '%s'", expected, actual);
        return new JuxThreadException(message, expected, actual);
    }
}
