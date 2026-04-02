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
 * Exception thrown when an asset loading or resolution operation fails.
 *
 * <p>Captures the path of the asset that could not be loaded, providing
 * diagnostic context for resource resolution failures.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class JuxAssetException extends JuxException {

    private static final long serialVersionUID = 1L;

    /**
     * The path of the asset that caused the error.
     */
    private final String assetPath;

    /**
     * Constructs a new {@code JuxAssetException} with the specified message and asset path.
     *
     * @param message   the detail message describing the error
     * @param assetPath the path of the asset that caused the error
     */
    public JuxAssetException(String message, String assetPath) {
        super(message);
        this.assetPath = Objects.requireNonNull(assetPath, "assetPath");
    }

    /**
     * Constructs a new {@code JuxAssetException} with the specified message, asset path,
     * and underlying cause.
     *
     * @param message   the detail message describing the error
     * @param assetPath the path of the asset that caused the error
     * @param cause     the underlying cause of this exception
     */
    public JuxAssetException(String message, String assetPath, Throwable cause) {
        super(message, cause);
        this.assetPath = Objects.requireNonNull(assetPath, "assetPath");
    }

    /**
     * Returns the path of the asset that caused the error.
     *
     * @return the asset path
     */
    public String getAssetPath() {
        return assetPath;
    }

    /**
     * Creates a new {@code JuxAssetException} for a failed asset operation at the given path.
     *
     * @param path   the path of the asset that caused the error
     * @param reason a human-readable description of the failure reason
     * @return a new {@code JuxAssetException} instance
     */
    public static JuxAssetException forPath(String path, String reason) {
        String message = String.format("Asset error [%s]: %s", path, reason);
        return new JuxAssetException(message, path);
    }
}
