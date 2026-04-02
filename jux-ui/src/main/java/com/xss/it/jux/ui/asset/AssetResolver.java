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

package com.xss.it.jux.ui.asset;

import xss.it.jux.ui.AssetSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Resolves asset URIs to binary data and MIME types based on an {@link AssetSource}.
 *
 * <p>This class is the internal bridge between webview asset requests and the
 * configured asset source. It handles classpath resource loading, filesystem
 * directory reads, and defers to the native layer for dev server proxying.</p>
 *
 * <h3>Resolution behavior by source type</h3>
 * <ul>
 *   <li>{@link AssetSource.Classpath} — loads from the classpath using
 *       {@link ClassLoader#getResourceAsStream(String)}</li>
 *   <li>{@link AssetSource.Directory} — reads from the filesystem using
 *       {@link Files#readAllBytes(Path)}</li>
 *   <li>{@link AssetSource.DevServer} — returns {@code null} (proxy handled
 *       at the native level)</li>
 * </ul>
 *
 * @author XDSSWAR
 * @since 1.0
 */
public final class AssetResolver {

    /**
     * The configured asset source determining where assets are loaded from.
     */
    private final AssetSource source;

    /**
     * Creates a new asset resolver backed by the given source.
     *
     * @param source the asset source to resolve against, must not be {@code null}
     * @throws NullPointerException if {@code source} is {@code null}
     */
    public AssetResolver(AssetSource source) {
        this.source = Objects.requireNonNull(source, "source must not be null");
    }

    /**
     * Resolves a URI path to its binary data and MIME type.
     *
     * <p>The URI should be an absolute path as requested by the webview
     * (e.g., {@code "/index.html"}, {@code "/css/style.css"}). Path traversal
     * sequences ({@code ".."}) are stripped for safety.</p>
     *
     * @param uri the request URI path to resolve
     * @return the resolved asset containing data and MIME type,
     *         or {@code null} if the asset cannot be found or the source
     *         is a {@link AssetSource.DevServer}
     * @throws IOException if an I/O error occurs while reading the asset
     * @throws NullPointerException if {@code uri} is {@code null}
     */
    public ResolvedAsset resolve(String uri) throws IOException {
        Objects.requireNonNull(uri, "uri must not be null");

        // Normalize the URI path — strip query strings and path traversal
        String normalized = normalizePath(uri);

        return switch (source) {
            case AssetSource.Classpath cp -> resolveClasspath(cp, normalized);
            case AssetSource.Directory dir -> resolveDirectory(dir, normalized);
            case AssetSource.DevServer _ -> null; // Proxy handled at native level
        };
    }

    /**
     * Returns the configured asset source.
     *
     * @return the asset source, never {@code null}
     */
    public AssetSource getSource() {
        return source;
    }

    /**
     * Resolves an asset from the Java classpath.
     *
     * @param cp         the classpath source with its prefix
     * @param normalized the normalized request path
     * @return the resolved asset, or {@code null} if not found
     * @throws IOException if reading the resource fails
     */
    private ResolvedAsset resolveClasspath(AssetSource.Classpath cp, String normalized) throws IOException {
        String resourcePath = cp.prefix() + normalized;
        try (InputStream in = getClass().getResourceAsStream(resourcePath)) {
            if (in == null) {
                return null;
            }
            byte[] data = in.readAllBytes();
            String mimeType = guessMimeType(normalized);
            return new ResolvedAsset(data, mimeType);
        }
    }

    /**
     * Resolves an asset from a filesystem directory.
     *
     * @param dir        the directory source with its root path
     * @param normalized the normalized request path
     * @return the resolved asset, or {@code null} if the file does not exist
     * @throws IOException if reading the file fails
     */
    private ResolvedAsset resolveDirectory(AssetSource.Directory dir, String normalized) throws IOException {
        // Strip leading slash for filesystem resolution
        String relative = normalized.startsWith("/") ? normalized.substring(1) : normalized;
        Path filePath = dir.root().resolve(relative).normalize();

        // Security: ensure the resolved path is still within the root directory
        if (!filePath.startsWith(dir.root().normalize())) {
            return null;
        }

        if (!Files.exists(filePath) || Files.isDirectory(filePath)) {
            return null;
        }

        byte[] data = Files.readAllBytes(filePath);
        String mimeType = guessMimeType(normalized);
        return new ResolvedAsset(data, mimeType);
    }

    /**
     * Normalizes a request path by removing query strings, fragments,
     * and path traversal sequences.
     *
     * @param uri the raw URI path
     * @return the cleaned path
     */
    private static String normalizePath(String uri) {
        // Strip query string and fragment
        String path = uri;
        int queryIdx = path.indexOf('?');
        if (queryIdx >= 0) {
            path = path.substring(0, queryIdx);
        }
        int fragIdx = path.indexOf('#');
        if (fragIdx >= 0) {
            path = path.substring(0, fragIdx);
        }

        // Remove path traversal sequences
        path = path.replace("..", "");

        // Ensure leading slash
        if (!path.startsWith("/")) {
            path = "/" + path;
        }

        return path;
    }

    /**
     * Guesses the MIME type of a file based on its extension.
     *
     * <p>Returns {@code "application/octet-stream"} for unrecognized extensions.</p>
     *
     * @param path the file path or URI path
     * @return the guessed MIME type, never {@code null}
     */
    private static String guessMimeType(String path) {
        int dotIdx = path.lastIndexOf('.');
        if (dotIdx < 0 || dotIdx == path.length() - 1) {
            return "application/octet-stream";
        }

        String ext = path.substring(dotIdx + 1).toLowerCase();
        return switch (ext) {
            case "html", "htm" -> "text/html";
            case "css" -> "text/css";
            case "js", "mjs" -> "application/javascript";
            case "json" -> "application/json";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "gif" -> "image/gif";
            case "svg" -> "image/svg+xml";
            case "ico" -> "image/x-icon";
            case "woff" -> "font/woff";
            case "woff2" -> "font/woff2";
            case "ttf" -> "font/ttf";
            case "otf" -> "font/otf";
            case "eot" -> "application/vnd.ms-fontobject";
            case "wasm" -> "application/wasm";
            case "xml" -> "application/xml";
            case "txt" -> "text/plain";
            case "mp3" -> "audio/mpeg";
            case "mp4" -> "video/mp4";
            case "webm" -> "video/webm";
            case "webp" -> "image/webp";
            case "pdf" -> "application/pdf";
            case "zip" -> "application/zip";
            default -> "application/octet-stream";
        };
    }

    /**
     * A resolved asset containing its binary data and MIME type.
     *
     * @param data     the raw bytes of the asset, never {@code null}
     * @param mimeType the MIME type of the asset (e.g., {@code "text/html"}), never {@code null}
     */
    public record ResolvedAsset(byte[] data, String mimeType) {

        /**
         * Creates a new resolved asset.
         *
         * @param data     the raw bytes of the asset
         * @param mimeType the MIME type of the asset
         * @throws NullPointerException if {@code data} or {@code mimeType} is {@code null}
         */
        public ResolvedAsset {
            Objects.requireNonNull(data, "data must not be null");
            Objects.requireNonNull(mimeType, "mimeType must not be null");
        }
    }
}
