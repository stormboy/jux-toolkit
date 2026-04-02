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
 * Exception thrown when a native (JNI/FFI) operation fails.
 *
 * <p>Wraps platform-specific error codes and messages returned by the native layer,
 * providing a Java-friendly representation of low-level failures.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class JuxNativeException extends JuxException {

    private static final long serialVersionUID = 1L;

    /**
     * The native error code returned by the platform.
     */
    private final int errorCode;

    /**
     * The native error message returned by the platform.
     */
    private final String nativeMessage;

    /**
     * Constructs a new {@code JuxNativeException} with the specified error code and native message.
     *
     * @param errorCode     the native error code
     * @param nativeMessage the native error message
     */
    public JuxNativeException(int errorCode, String nativeMessage) {
        super(String.format("Native error [code=%d]: %s", errorCode, nativeMessage));
        this.errorCode = errorCode;
        this.nativeMessage = Objects.requireNonNull(nativeMessage, "nativeMessage");
    }

    /**
     * Constructs a new {@code JuxNativeException} with the specified error code, native message,
     * and underlying cause.
     *
     * @param errorCode     the native error code
     * @param nativeMessage the native error message
     * @param cause         the underlying cause of this exception
     */
    public JuxNativeException(int errorCode, String nativeMessage, Throwable cause) {
        super(String.format("Native error [code=%d]: %s", errorCode, nativeMessage), cause);
        this.errorCode = errorCode;
        this.nativeMessage = Objects.requireNonNull(nativeMessage, "nativeMessage");
    }

    /**
     * Returns the native error code.
     *
     * @return the native error code
     */
    public int getErrorCode() {
        return errorCode;
    }

    /**
     * Returns the native error message.
     *
     * @return the native error message
     */
    public String getNativeMessage() {
        return nativeMessage;
    }

    /**
     * Creates a new {@code JuxNativeException} from a native error code and message.
     *
     * @param code      the native error code
     * @param nativeMsg the native error message
     * @return a new {@code JuxNativeException} instance
     */
    public static JuxNativeException of(int code, String nativeMsg) {
        return new JuxNativeException(code, nativeMsg);
    }
}
