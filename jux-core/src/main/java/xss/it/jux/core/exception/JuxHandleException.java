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
 * Runtime exception thrown when an operation is attempted on a closed native handle.
 *
 * <p>Indicates that a native resource (window, webview, etc.) has already been
 * released and its pointer is null.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class JuxHandleException extends JuxRuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * The type of native handle that was accessed after being closed.
     */
    private final String handleType;

    /**
     * Constructs a new {@code JuxHandleException} with the specified message and handle type.
     *
     * @param message    the detail message describing the error
     * @param handleType the type of native handle
     */
    public JuxHandleException(String message, String handleType) {
        super(message);
        this.handleType = handleType;
    }

    /**
     * Constructs a new {@code JuxHandleException} with the specified message, handle type,
     * and underlying cause.
     *
     * @param message    the detail message describing the error
     * @param handleType the type of native handle
     * @param cause      the underlying cause of this exception
     */
    public JuxHandleException(String message, String handleType, Throwable cause) {
        super(message, cause);
        this.handleType = handleType;
    }

    /**
     * Returns the type of native handle that was accessed after being closed.
     *
     * @return the handle type
     */
    public String getHandleType() {
        return handleType;
    }

    /**
     * Creates a new {@code JuxHandleException} indicating that a handle of the given type
     * has been closed and its pointer is null.
     *
     * @param type the type of the closed handle
     * @return a new {@code JuxHandleException} instance
     */
    public static JuxHandleException closed(String type) {
        String message = String.format("%s handle is closed (pointer is null)", type);
        return new JuxHandleException(message, type);
    }
}
