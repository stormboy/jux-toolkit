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

package xss.it.jux.ui;

import java.net.URI;
import java.nio.file.Path;

/**
 * Defines where the webview should load its assets from.
 *
 * <p>This is a sealed interface with three permitted implementations, each
 * representing a different asset loading strategy:</p>
 * <ul>
 *   <li>{@link Classpath} — loads from the Java classpath (JAR resources)</li>
 *   <li>{@link Directory} — loads from a filesystem directory</li>
 *   <li>{@link DevServer} — proxies requests to a development server (e.g., Vite, Webpack)</li>
 * </ul>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * // Production: load from classpath /web/ root
 * AssetSource source = AssetSource.Classpath.atWebRoot();
 *
 * // Development: proxy to Vite dev server
 * AssetSource source = new AssetSource.DevServer(URI.create("http://localhost:5173"));
 *
 * // Load from a directory on disk
 * AssetSource source = new AssetSource.Directory(Path.of("./frontend/dist"));
 * }</pre>
 *
 * @author XDSSWAR
 * @since 1.0
 */
public sealed interface AssetSource permits AssetSource.Classpath, AssetSource.Directory, AssetSource.DevServer {

    /**
     * Loads assets from the Java classpath under the given prefix.
     *
     * <p>Resources are resolved via {@link ClassLoader#getResourceAsStream(String)}
     * using the specified prefix prepended to the request path. For example,
     * a prefix of {@code "/web"} and a request for {@code "/index.html"} resolves
     * to the classpath resource {@code "/web/index.html"}.</p>
     *
     * @param prefix the classpath prefix (e.g., {@code "/web"})
     */
    record Classpath(String prefix) implements AssetSource {

        /**
         * Creates a {@link Classpath} source at the standard {@code /web} root.
         *
         * <p>This is the conventional location for web assets in Jux applications.
         * Assets should be placed under {@code src/main/resources/web/} in the
         * project structure.</p>
         *
         * @return a new {@link Classpath} source with prefix {@code "/web"}
         */
        public static Classpath atWebRoot() {
            return new Classpath("/web");
        }
    }

    /**
     * Loads assets from a directory on the filesystem.
     *
     * <p>Request paths are resolved relative to the given root directory.
     * This is useful for loading assets from a build output directory
     * during development or for applications that need to serve files
     * from a user-specified location.</p>
     *
     * @param root the root directory containing the assets
     */
    record Directory(Path root) implements AssetSource {}

    /**
     * Proxies all asset requests to a development server.
     *
     * <p>When this source is active, the native layer forwards all asset
     * requests to the specified URL. This enables hot module replacement
     * (HMR) workflows with tools like Vite, Webpack Dev Server, or any
     * other local development server.</p>
     *
     * <p>Note: in this mode, asset resolution is handled entirely by the
     * native layer — the Java-side {@code AssetResolver} returns {@code null}
     * and the native proxy takes over.</p>
     *
     * @param url the base URL of the development server (e.g., {@code http://localhost:5173})
     */
    record DevServer(URI url) implements AssetSource {}
}
