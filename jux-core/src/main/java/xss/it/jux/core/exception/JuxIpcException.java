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
 * Exception thrown when an inter-process communication (IPC) operation fails.
 *
 * <p>Captures the command that was being executed and the payload involved,
 * providing diagnostic context for IPC failures between the Java host and
 * the native or browser process.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class JuxIpcException extends JuxException {

    private static final long serialVersionUID = 1L;

    /**
     * The IPC command that was being executed when the error occurred.
     */
    private final String command;

    /**
     * The payload that was being sent or received during the IPC operation.
     */
    private final String payload;

    /**
     * Constructs a new {@code JuxIpcException} with the specified message, command, and payload.
     *
     * @param message the detail message describing the error
     * @param command the IPC command that failed
     * @param payload the payload involved in the IPC operation
     */
    public JuxIpcException(String message, String command, String payload) {
        super(message);
        this.command = Objects.requireNonNull(command, "command");
        this.payload = payload;
    }

    /**
     * Constructs a new {@code JuxIpcException} with the specified message, command, payload,
     * and underlying cause.
     *
     * @param message the detail message describing the error
     * @param command the IPC command that failed
     * @param payload the payload involved in the IPC operation
     * @param cause   the underlying cause of this exception
     */
    public JuxIpcException(String message, String command, String payload, Throwable cause) {
        super(message, cause);
        this.command = Objects.requireNonNull(command, "command");
        this.payload = payload;
    }

    /**
     * Returns the IPC command that was being executed when the error occurred.
     *
     * @return the IPC command name
     */
    public String getCommand() {
        return command;
    }

    /**
     * Returns the payload involved in the IPC operation.
     *
     * @return the IPC payload, or {@code null} if no payload was involved
     */
    public String getPayload() {
        return payload;
    }

    /**
     * Creates a new {@code JuxIpcException} for a failed IPC command.
     *
     * @param cmd    the IPC command that failed
     * @param reason a human-readable description of the failure reason
     * @return a new {@code JuxIpcException} instance
     */
    public static JuxIpcException forCommand(String cmd, String reason) {
        String message = String.format("IPC error for command '%s': %s", cmd, reason);
        return new JuxIpcException(message, cmd, null);
    }
}
