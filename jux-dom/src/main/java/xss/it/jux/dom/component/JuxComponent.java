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

package xss.it.jux.dom.component;

import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Abstract base class for reusable Java-defined DOM components.
 *
 * <p>A {@code JuxComponent} pairs an HTML template file (declared via
 * {@link xss.it.jux.core.annotation.Component @Component}) with Java
 * logic that wires up event handlers and dynamic behavior. The template
 * is loaded from the extracted resource directory on disk.</p>
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * @Component(path = "components/dashboard.html")
 * public class DashboardPage extends JuxComponent {
 *     @Override
 *     protected void onMount(Element root, Document document) {
 *         document.byId("refresh-btn").addEventHandler(MouseEvent.CLICK, e -> {
 *             // update stats...
 *         });
 *     }
 * }
 *
 * // Mount into a container
 * doc.setContent("main-area", new DashboardPage());
 * }</pre>
 *
 * <h2>Lifecycle</h2>
 * <ol>
 *   <li>Application calls {@code doc.setContent("containerId", component)}</li>
 *   <li>Framework reads the HTML template from disk using {@code @Component.path()}</li>
 *   <li>Framework sets the container's innerHTML to the template</li>
 *   <li>Framework calls {@link #onMount(Element, Document)}</li>
 *   <li>When replaced or removed, {@link #onUnmount()} is called</li>
 * </ol>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class JuxComponent {

    /**
     * Creates a new component. Subclasses should call {@code super()}.
     */
    protected JuxComponent() {}

    /** The container element this component is mounted into. */
    private Element container;

    /** The document this component is mounted in. */
    private Document document;

    /** Whether this component is currently mounted. */
    private boolean mounted;

    /**
     * Called after the component's HTML template has been injected into the DOM.
     * Subclasses use this to register event handlers, populate dynamic
     * content, and set up property bindings.
     *
     * @param root     the container element holding this component's HTML
     * @param document the document this component lives in
     */
    protected abstract void onMount(Element root, Document document);

    /**
     * Called when this component is being removed from the DOM.
     * Override to clean up resources, listeners, or timers.
     * Default implementation does nothing.
     */
    protected void onUnmount() {
        // no-op by default
    }

    /**
     * Returns the container element this component is mounted into,
     * or {@code null} if not mounted.
     *
     * @return the container element, or {@code null}
     */
    public final Element getRoot() {
        return container;
    }

    /**
     * Returns the document this component is mounted in,
     * or {@code null} if not mounted.
     *
     * @return the document, or {@code null}
     */
    public final Document getDocument() {
        return document;
    }

    /**
     * Returns the document this component is mounted in as an {@link Optional}.
     * This is the null-safe variant of {@link #getDocument()} — prefer this in
     * event-handler lambdas and virtual threads where the component may have
     * been unmounted by the time the callback fires.
     *
     * @return an {@link Optional} containing the document, or empty if not mounted
     * @see #getDocument()
     */
    public final Optional<Document> document() {
        return Optional.ofNullable(document);
    }

    /**
     * Returns whether this component is currently mounted in the DOM.
     *
     * @return {@code true} if mounted
     */
    public final boolean isMounted() {
        return mounted;
    }

    /**
     * Unmounts this component from the DOM. Calls {@link #onUnmount()},
     * then clears the container's content.
     *
     * <p>If not currently mounted, this method has no effect.</p>
     */
    public final void unmount() {
        if (!mounted) {
            return;
        }
        mounted = false;
        onUnmount();
        if (container != null) {
            container.setInnerHtml("");
            container = null;
        }
        document = null;
    }

    /**
     * Mounts this component into the given container element with the
     * provided HTML content. Called by the framework.
     *
     * @param container the container element to mount into
     * @param document  the document instance
     * @param html      the HTML template content
     */
    public final void mount(Element container, Document document, String html) {
        this.container = container;
        this.document = document;
        this.mounted = true;

        // innerHTML doesn't execute <script> tags. Split the HTML into
        // markup and scripts, inject the markup, then eval each script.
        String markup = html.replaceAll("(?si)<script[^>]*>.*?</script>", "");
        container.setInnerHtml(markup);

        // Extract and execute script contents
        Matcher m = Pattern.compile("(?si)<script[^>]*>(.*?)</script>").matcher(html);
        while (m.find()) {
            String script = m.group(1).trim();
            if (!script.isEmpty()) {
                document.executeScript(script);
            }
        }

        onMount(container, document);
    }
}
