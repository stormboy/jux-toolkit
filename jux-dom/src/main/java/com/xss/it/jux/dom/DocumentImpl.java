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

package com.xss.it.jux.dom;

import xss.it.jux.core.annotation.Component;
import xss.it.jux.core.exception.JuxDomException;
import xss.it.jux.core.i18n.I18n;
import xss.it.jux.dom.*;
import xss.it.jux.dom.component.JuxComponent;
import com.xss.it.jux.dom.html.HtmlElement;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Implementation of {@link Document} -- the root proxy for the browser's
 * {@code document} object.
 *
 * <p>Holds references to the JS evaluators (write + read) and creates
 * {@link Element} proxies via {@link DomFactory}.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class DocumentImpl implements Document {

    /**
     * Fire-and-forget JS evaluator for write operations.
     */
    private final Consumer<String> writeEval;

    /**
     * Blocking JS evaluator for read operations.
     */
    private final Function<String, String> readEval;

    /**
     * The directory on disk where extracted web resources live.
     * Component HTML templates are loaded from here using their
     * {@code @Component.path()} relative to this directory.
     */
    private volatile Path resourceDir;

    /**
     * The per-document listener registry for event handler management.
     * Each Document instance owns its own registry, ensuring isolation
     * between multiple windows.
     */
    private final ListenerRegistry listenerRegistry;

    /**
     * Lazily-initialised localStorage proxy.
     */
    private volatile LocalStorage localStorage;

    /**
     * Lazily-initialized console proxy.
     */
    private volatile Console console;

    /**
     * Constructs a new {@code DocumentImpl} with the given JS evaluators.
     *
     * @param writeEval   the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval    the blocking JS evaluator; must not be {@code null}
     */
    DocumentImpl(Consumer<String> writeEval, Function<String, String> readEval) {
        this.writeEval = Objects.requireNonNull(writeEval, "writeEval");
        this.readEval = Objects.requireNonNull(readEval, "readEval");
        this.listenerRegistry = new ListenerRegistry();
    }

    /**
     * Returns the per-document listener registry.
     * Used by {@link DomFactory} to access the dispatcher for event routing.
     *
     * @return the listener registry for this document
     */
    ListenerRegistry listenerRegistry() {
        return listenerRegistry;
    }

    /**
     * Sets the resource directory from which component templates are loaded.
     * Called by the framework after resources are extracted.
     *
     * @param resourceDir the extracted resource directory on disk
     */
    public void setResourceDir(Path resourceDir) {
        this.resourceDir = resourceDir;
    }

    // ═══════════════════════════════════════════════════════════════
    // SELECTION
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element select(String selector) {
        Objects.requireNonNull(selector, "selector");
        return new ElementImpl(selector, writeEval, readEval, listenerRegistry);
    }

    /** {@inheritDoc} */
    @Override
    public Element getElementById(String id) {
        Objects.requireNonNull(id, "id");
        return new ElementImpl("#" + id, writeEval, readEval, listenerRegistry);
    }

    /** {@inheritDoc} */
    @Override
    public Element querySelector(String selector) {
        Objects.requireNonNull(selector, "selector");
        return new ElementImpl(selector, writeEval, readEval, listenerRegistry);
    }

    // ═══════════════════════════════════════════════════════════════
    // JAVASCRIPT
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public void executeScript(String js) {
        Objects.requireNonNull(js, "js");
        writeEval.accept(js);
    }

    /** {@inheritDoc} */
    @Override
    public String evaluateScript(String js) {
        Objects.requireNonNull(js, "js");
        return readEval.apply(js);
    }

    /** {@inheritDoc} */
    @Override
    public void evaluateScript(String js, Consumer<String> callback) {
        Objects.requireNonNull(js, "js");
        Objects.requireNonNull(callback, "callback");
        Executors.newVirtualThreadPerTaskExecutor().submit(() -> {
            String result = readEval.apply(js);
            callback.accept(result);
        });
    }

    // ═══════════════════════════════════════════════════════════════
    // PAGE PROPERTIES
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public String getHtml() {
        String v = readEval.apply("document.documentElement.outerHTML");
        return v != null ? v : "";
    }

    /** {@inheritDoc} */
    @Override
    public String getTitle() {
        String v = readEval.apply("document.title");
        return v != null ? v : "";
    }

    /** {@inheritDoc} */
    @Override
    public void setTitle(String title) {
        Objects.requireNonNull(title, "title");
        writeEval.accept("document.title=%s".formatted(JsString.quote(title)));
    }

    // ═══════════════════════════════════════════════════════════════
    // SUBSYSTEMS
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public LocalStorage localStorage() {
        LocalStorage ls = localStorage;
        if (ls == null) {
            synchronized (this) {
                ls = localStorage;
                if (ls == null) {
                    ls = new LocalStorageImpl(writeEval, readEval);
                    localStorage = ls;
                }
            }
        }
        return ls;
    }

    /** {@inheritDoc} */
    @Override
    public Console console() {
        Console c = console;
        if (c == null) {
            synchronized (this) {
                c = console;
                if (c == null) {
                    c = new ConsoleImpl(writeEval);
                    console = c;
                }
            }
        }
        return c;
    }

    /** {@inheritDoc} */
    @Override
    public DomTransaction transaction() {
        DomWriteQueue queue = new DomWriteQueue();
        return new DomTransaction() {

            /** {@inheritDoc} */
            @Override
            public Element element(String selector) {
                Objects.requireNonNull(selector, "selector");
                return new TransactionalElement(selector, writeEval, readEval, queue, listenerRegistry);
            }

            /** {@inheritDoc} */
            @Override
            public Element byId(String id) {
                Objects.requireNonNull(id, "id");
                return element("#" + id);
            }

            /** {@inheritDoc} */
            @Override
            public void flush() {
                if (queue.pendingCount() == 0) return;
                writeEval.accept(queue.buildScript());
                queue.clear();
            }

            /** {@inheritDoc} */
            @Override
            public int pendingCount() {
                return queue.pendingCount();
            }
        };
    }

    // ═══════════════════════════════════════════════════════════════
    // ELEMENT CREATION
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element createElement(String tagName) {
        Objects.requireNonNull(tagName, "tagName");
        String juxId = "jux-" + UUID.randomUUID().toString().substring(0, 8);
        writeEval.accept(JsExprBuilder.createElement(tagName, juxId));
        return new ElementImpl("[data-jux-id=\"" + juxId + "\"]", writeEval, readEval, juxId, listenerRegistry);
    }

    // ═══════════════════════════════════════════════════════════════
    // DETACHED ELEMENT CREATION
    // ═══════════════════════════════════════════════════════════════

    /** {@inheritDoc} */
    @Override
    public Element create(String tagName) {
        Objects.requireNonNull(tagName, "tagName");
        return new HtmlElement(tagName);
    }

    // ═══════════════════════════════════════════════════════════════
    // COMPONENTS
    // ═══════════════════════════════════════════════════════════════

    /** Tracks which component is mounted in which container, for auto-unmount. */
    private final Map<String, JuxComponent> mountedComponents =
            new ConcurrentHashMap<>();

    /** {@inheritDoc} */
    @Override
    public void setContent(String containerId, JuxComponent component) {
        Objects.requireNonNull(containerId, "containerId");
        Objects.requireNonNull(component, "component");

        // Auto-unmount any existing component in this container
        JuxComponent existing = mountedComponents.get(containerId);
        if (existing != null && existing.isMounted()) {
            existing.unmount();
        }

        // Read @Component annotation for the template path
        var annotation = component.getClass().getAnnotation( Component.class);
        if (annotation == null) {
            throw JuxDomException.forSelector(containerId,
                    "Component class %s is not annotated with @Component"
                            .formatted(component.getClass().getName()));
        }

        // Load template from the extracted resource directory on disk
        String templatePath = annotation.path();
        String html = loadTemplateFromDisk(templatePath);

        // Get the container and mount
        Element container = getElementById(containerId);
        component.mount(container, this, html);
        mountedComponents.put(containerId, component);
    }

    /** {@inheritDoc} */
    @Override
    public void clearContent(String containerId) {
        Objects.requireNonNull(containerId, "containerId");

        JuxComponent existing = mountedComponents.remove(containerId);
        if (existing != null && existing.isMounted()) {
            existing.unmount();
        } else {
            getElementById(containerId).setInnerHtml("");
        }
    }

    /**
     * Loads an HTML template from the extracted resource directory on disk.
     * The {@code templatePath} from {@code @Component.path()} is resolved
     * relative to the resource directory.
     *
     * <p>If i18n is configured, {@code %{key}} placeholders in the template
     * are resolved before the HTML is returned.</p>
     *
     * @param templatePath the template path (e.g. "components/dashboard.html")
     * @return the HTML content with i18n placeholders resolved
     * @throws xss.it.jux.core.exception.JuxDomException if the file is not found or unreadable
     */
    private String loadTemplateFromDisk(String templatePath) {
        if (resourceDir == null) {
            throw JuxDomException.forSelector("",
                    "No resource directory set — call window.loadResources() before mounting components");
        }
        // Strip leading slash if present
        String relative = templatePath.startsWith("/") ? templatePath.substring(1) : templatePath;
        Path file = resourceDir.resolve(relative);

        if (!Files.exists(file)) {
            throw JuxDomException.forSelector("",
                    "Component template not found: " + file
                    + " (resourceDir=" + resourceDir + ", path=" + templatePath + ")");
        }
        try {
            String html = Files.readString(file, StandardCharsets.UTF_8);
            // Process i18n placeholders if configured
            return I18nProcessor.process(html, I18n.getInstanceOrNull());
        } catch (IOException e) {
            throw JuxDomException.forSelector("",
                    "Failed to read component template: " + file);
        }
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "Document[]";
    }
}
