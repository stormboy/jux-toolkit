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

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import java.util.Objects;

/**
 * Provides host services for a Jux application, modeled after JavaFX's
 * {@code HostServices}.
 *
 * <p>Host services include opening URIs in the user's default browser,
 * resolving relative URIs against a base, and querying the application's
 * code base and document base locations.</p>
 *
 * <p>This class is {@code final} — it cannot be subclassed. All methods
 * are {@code final} to ensure consistent behavior across the framework.
 * An instance is obtained via {@link Application#getHostServices()}.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * public class MyApp extends Application {
 *
 *     @Override
 *     public void start(Window window) throws Exception {
 *         HostServices host = getHostServices();
 *
 *         // Open a URL in the default browser
 *         host.showDocument("https://example.com");
 *
 *         // Resolve a relative path against the document base
 *         String imageUri = host.resolveURI(host.getDocumentBase(), "images/icon.png");
 *
 *         // Get the application's code base (JAR location)
 *         String codeBase = host.getCodeBase();
 *
 *         window.setTitle("My App");
 *         window.show();
 *     }
 * }
 * }</pre>
 *
 * <p><strong>Thread safety:</strong> All methods are safe to call from any
 * thread. {@link #showDocument(String)} may block briefly while delegating
 * to the OS.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 * @see Application#getHostServices()
 */
public final class HostServices {

    /**
     * The application class that owns these host services.
     * Used to resolve the code base from the application's protection domain.
     */
    private final Class<? extends Application<?>> appClass;

    /**
     * Creates a new HostServices instance for the given application class.
     *
     * @param appClass the application class, used for code base resolution
     * @throws NullPointerException if {@code appClass} is {@code null}
     */
    HostServices(Class<? extends Application<?>> appClass) {
        this.appClass = Objects.requireNonNull(appClass, "appClass must not be null");
    }

    /**
     * Returns the code base URI for this application.
     *
     * <p>The code base is the location of the application class — typically
     * the directory containing the JAR file, or the root of the class output
     * directory when running from an IDE.</p>
     *
     * <p>If the code base cannot be determined (e.g., the class was loaded by
     * a custom classloader without a {@link CodeSource}), an empty string is
     * returned.</p>
     *
     * @return the code base URI string, or an empty string if unavailable
     */
    public String getCodeBase() {
        try {
            ProtectionDomain pd = appClass.getProtectionDomain();
            if (pd == null) {
                return "";
            }
            CodeSource cs = pd.getCodeSource();
            if (cs == null) {
                return "";
            }
            URL location = cs.getLocation();
            if (location == null) {
                return "";
            }
            // If the code source is a JAR file, return the parent directory.
            // If it's a directory (IDE / exploded build), return it as-is.
            URI locationUri = location.toURI();
            String path = locationUri.getPath();
            if (path != null && (path.endsWith(".jar") || path.endsWith(".jar!/"))) {
                // Return the directory containing the JAR
                URI parent = locationUri.resolve(".");
                return parent.toString();
            }
            return locationUri.toString();
        } catch (URISyntaxException _) {
            return "";
        }
    }

    /**
     * Returns the document base URI for this application.
     *
     * <p>For desktop applications, this is the URI of the current working
     * directory — the directory from which the application was launched.
     * This is useful for resolving relative asset paths.</p>
     *
     * <p>Unlike JavaFX's browser-embedded mode, Jux applications always run
     * as standalone desktop applications, so the document base is always
     * the working directory.</p>
     *
     * @return the document base URI string (always ends with {@code /})
     */
    public String getDocumentBase() {
        return new File(System.getProperty("user.dir")).toURI().toString();
    }

    /**
     * Resolves a relative URI against a base URI.
     *
     * <p>This method follows standard URI resolution semantics as defined by
     * <a href="https://www.rfc-editor.org/rfc/rfc3986#section-5">RFC 3986 §5</a>.
     * It is useful for constructing absolute URIs from a base (such as
     * {@link #getDocumentBase()} or {@link #getCodeBase()}) and a relative path.</p>
     *
     * <h4>Examples</h4>
     * <pre>{@code
     * HostServices host = getHostServices();
     *
     * // Resolve against document base
     * String abs = host.resolveURI(host.getDocumentBase(), "assets/style.css");
     * // → "file:///home/user/myapp/assets/style.css"
     *
     * // Resolve against an arbitrary base
     * String img = host.resolveURI("https://cdn.example.com/v2/", "images/logo.png");
     * // → "https://cdn.example.com/v2/images/logo.png"
     * }</pre>
     *
     * @param base the base URI string to resolve against
     * @param rel  the relative URI string to resolve
     * @return the resolved absolute URI string
     * @throws NullPointerException     if {@code base} or {@code rel} is {@code null}
     * @throws IllegalArgumentException if {@code base} or {@code rel} cannot be
     *                                  parsed as valid URIs
     */
    public String resolveURI(String base, String rel) {
        Objects.requireNonNull(base, "base must not be null");
        Objects.requireNonNull(rel, "rel must not be null");
        try {
            URI baseUri = new URI(base);
            URI resolved = baseUri.resolve(rel);
            return resolved.toString();
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException(
                    "Invalid URI: base=\"" + base + "\", rel=\"" + rel + "\"", e
            );
        }
    }

    /**
     * Opens the specified URI in the user's default web browser or
     * application handler.
     *
     * <p>This is a fire-and-forget operation — it does not wait for the
     * browser to open or load the page. If the URI cannot be opened (e.g.,
     * no default browser is configured, or the URI scheme is unsupported),
     * an {@link IOException} is thrown.</p>
     *
     * <p>The URI can use any scheme that the OS supports, including
     * {@code http:}, {@code https:}, {@code mailto:}, {@code file:}, etc.</p>
     *
     * <h4>Examples</h4>
     * <pre>{@code
     * HostServices host = getHostServices();
     *
     * // Open a web page
     * host.showDocument("https://example.com");
     *
     * // Open a mailto link
     * host.showDocument("mailto:support@example.com?subject=Help");
     *
     * // Open a local file in the default handler
     * host.showDocument("file:///home/user/readme.pdf");
     * }</pre>
     *
     * @param uri the URI string to open
     * @throws NullPointerException     if {@code uri} is {@code null}
     * @throws IllegalArgumentException if {@code uri} is empty or cannot be
     *                                  parsed as a valid URI
     * @throws IOException              if the document cannot be shown (e.g., no
     *                                  default browser, unsupported platform, or
     *                                  Desktop API is unavailable)
     */
    public void showDocument(String uri) throws IOException {
        Objects.requireNonNull(uri, "uri must not be null");
        if (uri.isBlank()) {
            throw new IllegalArgumentException("uri must not be empty or blank");
        }

        URI parsed;
        try {
            parsed = new URI(uri);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Invalid URI: \"" + uri + "\"", e);
        }

        if (!Desktop.isDesktopSupported()) {
            throw new IOException(
                    "Desktop API is not supported on this platform; cannot open: " + uri
            );
        }

        Desktop desktop = Desktop.getDesktop();
        if (!desktop.isSupported(Desktop.Action.BROWSE)) {
            throw new IOException(
                    "BROWSE action is not supported on this platform; cannot open: " + uri
            );
        }

        desktop.browse(parsed);
    }

    /**
     * Returns a string representation of this HostServices instance.
     *
     * @return a descriptive string including the application class name
     */
    @Override
    public String toString() {
        return "HostServices[appClass=" + appClass.getName() + "]";
    }
}
