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

package xss.it.jux.net;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A builder for creating response interceptors that filter responses
 * based on their MIME type. Supports wildcard patterns (e.g., {@code "image/*"}).
 *
 * <p>Example — block JavaScript execution:</p>
 * <pre>{@code
 * chain.addResponseInterceptor("no-scripts",
 *     ContentFilter.blockMimeTypes("application/javascript", "text/javascript").build()
 * );
 * }</pre>
 *
 * <p>Example — allow only HTML and images:</p>
 * <pre>{@code
 * chain.addResponseInterceptor("content-gate",
 *     ContentFilter.allowOnlyMimeTypes("text/html", "image/*").build()
 * );
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
public final class ContentFilter {

    /**
     * Whether the filter operates in block mode (true) or allow-only mode (false).
     */
    private final boolean blockMode;

    /**
     * Exact MIME types to match.
     */
    private final Set<String> exactTypes = new LinkedHashSet<>();

    /**
     * Prefix patterns for wildcard matching (e.g., "image/" from "image/*").
     */
    private final List<String> prefixPatterns = new ArrayList<>();

    /**
     * Private constructor.
     *
     * @param blockMode true for block mode, false for allow-only mode
     * @param mimeTypes the MIME types to match
     */
    private ContentFilter(boolean blockMode, String... mimeTypes) {
        this.blockMode = blockMode;
        for (String type : mimeTypes) {
            Objects.requireNonNull(type, "mimeType");
            String lower = type.toLowerCase().trim();
            if (lower.endsWith("/*")) {
                // Wildcard — store as prefix (e.g., "image/" from "image/*")
                prefixPatterns.add(lower.substring(0, lower.length() - 1));
            } else {
                exactTypes.add(lower);
            }
        }
    }

    /**
     * Creates a filter that blocks responses with the specified MIME types.
     * Blocked responses are replaced with an empty body and 204 status.
     *
     * @param mimeTypes the MIME types to block (supports {@code "type/*"} wildcards)
     * @return a new builder instance
     */
    public static ContentFilter blockMimeTypes(String... mimeTypes) {
        return new ContentFilter(true, mimeTypes);
    }

    /**
     * Creates a filter that allows only responses with the specified MIME types.
     * All other responses are replaced with an empty body and 204 status.
     *
     * @param mimeTypes the MIME types to allow (supports {@code "type/*"} wildcards)
     * @return a new builder instance
     */
    public static ContentFilter allowOnlyMimeTypes(String... mimeTypes) {
        return new ContentFilter(false, mimeTypes);
    }

    /**
     * Builds a {@link ResponseInterceptor} that filters responses based on
     * the configured MIME types.
     *
     * @return a response interceptor implementing the content filter
     */
    public ResponseInterceptor build() {
        Set<String> exact = Set.copyOf(exactTypes);
        List<String> prefixes = List.copyOf(prefixPatterns);
        boolean block = this.blockMode;

        return response -> {
            String mime = response.getMimeType();
            if (mime == null) mime = "";
            mime = mime.toLowerCase().trim();

            // Strip parameters (e.g., "text/html; charset=utf-8" → "text/html")
            int semi = mime.indexOf(';');
            if (semi >= 0) mime = mime.substring(0, semi).trim();

            boolean matches = matchesMime(mime, exact, prefixes);

            boolean shouldBlock = block ? matches : !matches;

            if (shouldBlock) {
                response.setBody(new byte[0]);
                response.setStatusCode(204);
                response.setMimeType("text/plain");
            }

            return response;
        };
    }

    /**
     * Checks whether a MIME type matches the exact set or any prefix pattern.
     */
    private static boolean matchesMime(String mime, Set<String> exact, List<String> prefixes) {
        if (exact.contains(mime)) return true;
        for (String prefix : prefixes) {
            if (mime.startsWith(prefix)) return true;
        }
        return false;
    }
}
