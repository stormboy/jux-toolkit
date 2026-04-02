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

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Objects;

/**
 * Utility for loading embedded classpath resources and determining MIME types.
 *
 * <p>This class provides static helper methods for reading binary data from
 * the classpath and mapping file extensions to standard MIME types. It is
 * used internally by the asset serving infrastructure.</p>
 *
 * <p>All methods are thread-safe and stateless.</p>
 *
 * @author XDSSWAR
 * @since 1.0
 */
public final class EmbeddedAssets {

    /**
     * Mapping of lowercase file extensions to their MIME type strings.
     *
     * <p>Covers the most common web asset types: HTML, CSS, JavaScript,
     * images, fonts, and data formats.</p>
     */
    private static final Map<String, String> MIME_TYPES = Map.ofEntries(
            Map.entry("html", "text/html"),
            Map.entry("htm", "text/html"),
            Map.entry("css", "text/css"),
            Map.entry("js", "application/javascript"),
            Map.entry("mjs", "application/javascript"),
            Map.entry("json", "application/json"),
            Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("gif", "image/gif"),
            Map.entry("svg", "image/svg+xml"),
            Map.entry("ico", "image/x-icon"),
            Map.entry("woff", "font/woff"),
            Map.entry("woff2", "font/woff2"),
            Map.entry("ttf", "font/ttf"),
            Map.entry("otf", "font/otf"),
            Map.entry("wasm", "application/wasm"),
            Map.entry("xml", "application/xml"),
            Map.entry("txt", "text/plain"),
            Map.entry("webp", "image/webp")
    );

    /**
     * The default MIME type returned for unrecognized file extensions.
     */
    private static final String DEFAULT_MIME_TYPE = "application/octet-stream";

    /**
     * Private constructor — utility class, not instantiable.
     */
    private EmbeddedAssets() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Loads a resource from the classpath as a byte array.
     *
     * <p>The resource path should be an absolute classpath path starting with
     * {@code "/"} (e.g., {@code "/web/index.html"}). The resource is loaded
     * using this class's classloader.</p>
     *
     * @param resourcePath the absolute classpath resource path
     * @return the resource contents as a byte array
     * @throws IOException          if the resource cannot be read
     * @throws IllegalArgumentException if the resource is not found on the classpath
     * @throws NullPointerException if {@code resourcePath} is {@code null}
     */
    public static byte[] load(String resourcePath) throws IOException {
        Objects.requireNonNull(resourcePath, "resourcePath must not be null");
        try (InputStream in = EmbeddedAssets.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IllegalArgumentException(
                        "Resource not found on classpath: " + resourcePath
                );
            }
            return in.readAllBytes();
        }
    }

    /**
     * Returns the MIME type for a file path based on its extension.
     *
     * <p>The extension is extracted from the last {@code '.'} in the path.
     * If no extension is found or the extension is not recognized,
     * {@code "application/octet-stream"} is returned.</p>
     *
     * <h3>Supported extensions</h3>
     * <table>
     *   <tr><td>{@code .html}, {@code .htm}</td><td>{@code text/html}</td></tr>
     *   <tr><td>{@code .css}</td><td>{@code text/css}</td></tr>
     *   <tr><td>{@code .js}, {@code .mjs}</td><td>{@code application/javascript}</td></tr>
     *   <tr><td>{@code .json}</td><td>{@code application/json}</td></tr>
     *   <tr><td>{@code .png}</td><td>{@code image/png}</td></tr>
     *   <tr><td>{@code .jpg}, {@code .jpeg}</td><td>{@code image/jpeg}</td></tr>
     *   <tr><td>{@code .svg}</td><td>{@code image/svg+xml}</td></tr>
     *   <tr><td>{@code .woff2}</td><td>{@code font/woff2}</td></tr>
     *   <tr><td>{@code .ico}</td><td>{@code image/x-icon}</td></tr>
     *   <tr><td>{@code .txt}</td><td>{@code text/plain}</td></tr>
     *   <tr><td>{@code .wasm}</td><td>{@code application/wasm}</td></tr>
     * </table>
     *
     * @param path the file path or URI path to determine the MIME type for
     * @return the MIME type string, never {@code null}
     * @throws NullPointerException if {@code path} is {@code null}
     */
    public static String mimeTypeFor(String path) {
        Objects.requireNonNull(path, "path must not be null");

        int dotIdx = path.lastIndexOf('.');
        if (dotIdx < 0 || dotIdx == path.length() - 1) {
            return DEFAULT_MIME_TYPE;
        }

        String ext = path.substring(dotIdx + 1).toLowerCase();
        return MIME_TYPES.getOrDefault(ext, DEFAULT_MIME_TYPE);
    }
}
