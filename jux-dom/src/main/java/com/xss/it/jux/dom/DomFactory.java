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

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;

import xss.it.jux.base.json.Json;
import xss.it.jux.base.json.JsonObject;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;

/**
 * Factory for creating DOM API instances from the private implementation.
 *
 * <p>This is the bridge between the public API (interfaces in
 * {@code xss.it.jux.dom}) and the private implementations in
 * {@code com.xss.it.jux.dom}. It is exported to {@code xss.it.jux} modules
 * only.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class DomFactory {

    /**
     * Tracks all active per-document listener registries so that IPC event
     * dispatch can find the correct dispatcher for a given listener ID.
     * Entries are added when a Document is created and removed on cleanup.
     */
    private static final Set<ListenerRegistry> activeRegistries =
            ConcurrentHashMap.newKeySet();

    /**
     * Private constructor to prevent instantiation.
     */
    private DomFactory() {}

    /**
     * Creates a new {@link Document} proxy backed by the given JS evaluators.
     *
     * @param writeEvaluator the fire-and-forget JS evaluator for write operations;
     *                       must not be {@code null}
     * @param readEvaluator  the blocking JS evaluator for read operations;
     *                       must not be {@code null}
     * @return a new {@link Document} instance
     */
    public static Document createDocument(Consumer<String> writeEvaluator,
                                          Function<String, String> readEvaluator) {
        Objects.requireNonNull(writeEvaluator, "writeEvaluator");
        Objects.requireNonNull(readEvaluator, "readEvaluator");
        var doc = new DocumentImpl(writeEvaluator, readEvaluator);
        activeRegistries.add(doc.listenerRegistry());
        return doc;
    }

    /**
     * Creates a new {@link Element} proxy for the given CSS selector,
     * using the listener registry from the given document.
     *
     * @param selector  the CSS selector; must not be {@code null}
     * @param writeEval the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval  the blocking JS evaluator; must not be {@code null}
     * @param document  the owning document whose listener registry to use; must not be {@code null}
     * @return a new {@link Element} instance
     */
    public static Element createElement(String selector, Consumer<String> writeEval,
                                        Function<String, String> readEval, Document document) {
        Objects.requireNonNull(selector, "selector");
        Objects.requireNonNull(writeEval, "writeEval");
        Objects.requireNonNull(readEval, "readEval");
        Objects.requireNonNull(document, "document");
        ListenerRegistry registry = ((DocumentImpl) document).listenerRegistry();
        return new ElementImpl(selector, writeEval, readEval, registry);
    }

    /**
     * Creates a new {@link Element} proxy for the given CSS selector and jux ID,
     * using the listener registry from the given document.
     *
     * @param selector  the CSS selector; must not be {@code null}
     * @param writeEval the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval  the blocking JS evaluator; must not be {@code null}
     * @param juxId     the unique jux ID; must not be {@code null}
     * @param document  the owning document whose listener registry to use; must not be {@code null}
     * @return a new {@link Element} instance with the given jux ID
     */
    public static Element createElement(String selector, Consumer<String> writeEval,
                                        Function<String, String> readEval, String juxId,
                                        Document document) {
        Objects.requireNonNull(selector, "selector");
        Objects.requireNonNull(writeEval, "writeEval");
        Objects.requireNonNull(readEval, "readEval");
        Objects.requireNonNull(juxId, "juxId");
        Objects.requireNonNull(document, "document");
        ListenerRegistry registry = ((DocumentImpl) document).listenerRegistry();
        return new ElementImpl(selector, writeEval, readEval, juxId, registry);
    }

    /**
     * Delivers a read result from the IPC handler, waking the parked thread.
     *
     * <p>Called by the command dispatcher when the JS runtime sends back
     * a read result.</p>
     *
     * @param readId the read ID that identifies the pending read
     * @param result the string result from JS evaluation
     */
    public static void deliverReadResult(String readId, String result) {
        DomReadBroker.deliver(readId, result);
    }

    /**
     * Dispatches a DOM event from the IPC handler to the registered Java handler.
     *
     * <p>Called by the command dispatcher when the JS runtime fires a DOM event.
     * Routes the event to the correct per-document dispatcher by searching
     * all active registries.</p>
     *
     * @param listenerId the listener ID identifying the target handler
     * @param event      the DOM event to dispatch
     */
    public static void dispatchEvent(String listenerId,
                                     xss.it.jux.dom.event.DomEvent event) {
        for (ListenerRegistry registry : activeRegistries) {
            registry.dispatcher().dispatch(listenerId, event);
        }
    }

    /**
     * Generates a unique read ID for use with the read broker.
     *
     * @return a new unique read ID
     */
    public static String generateReadId() {
        return DomReadBroker.generateReadId();
    }

    /**
     * Executes a synchronous DOM read operation via the DomReadBroker.
     *
     * <p>Wraps the JS expression in a script that evaluates it and sends
     * the result back via {@code __jux.invoke('__jux_dom_read_result', ...)}.
     * Parks the calling virtual thread until the result arrives or times out.</p>
     *
     * @param readId    a unique read ID (from {@link #generateReadId()})
     * @param jsExpr    the JS expression to evaluate (e.g., {@code "document.title"})
     * @param evaluator the consumer that sends JS to the webview for evaluation
     * @return the result string, or {@code null} if JS returned null/undefined
     */
    public static String executeRead(String readId, String jsExpr, Consumer<String> evaluator) {
        // Build JS that evaluates the expression and posts the result back via IPC.
        // readId is quoted through JsString.quote() to prevent injection.
        // The expression is wrapped in JSON.stringify() so that any JS type
        // (string, number, boolean, null) is safely serialised as a string for transport.
        String quotedId = JsString.quote(readId);
        String wrappedJs = "(function(){" +
                "try{" +
                "var __r=JSON.stringify(" + jsExpr + ");" +
                "__jux.invoke('__jux_dom_read_result',{id:" + quotedId + ",result:__r||''});" +
                "}catch(__e){" +
                "__jux.invoke('__jux_dom_read_result',{id:" + quotedId + ",result:''});" +
                "}" +
                "})()";
        String raw = DomReadBroker.execute(readId, wrappedJs, evaluator);
        // Unwrap the JSON.stringify encoding applied on the JS side.
        // Strings arrive with surrounding quotes (e.g. "\"hello\"") that must be
        // stripped; "null" must map to Java null; numbers/booleans pass through.
        return unwrapJsonValue(raw);
    }

    /**
     * Unwraps a value that was encoded via {@code JSON.stringify()} on the JS side.
     * Uses the project's own {@link Json} parser to correctly decode strings,
     * nulls, numbers, and booleans.
     *
     * @param raw the raw string from the read broker, may be {@code null}
     * @return the unwrapped value, or {@code null}
     */
    private static String unwrapJsonValue(String raw) {
        if (raw == null) return null;
        if ("null".equals(raw)) return null;
        try {
            var value = Json.parse(raw);
            if (value.isNull()) return null;
            if (value.isString()) return value.asString();
            // Numbers, booleans — return their string representation
            return raw;
        } catch (Exception _) {
            // Not valid JSON — return as-is
            return raw;
        }
    }

    /**
     * Sets the resource directory on a Document for component template loading.
     *
     * @param doc         the document instance
     * @param resourceDir the extracted resource directory on disk
     */
    public static void setResourceDir(Document doc, java.nio.file.Path resourceDir) {
        if (doc instanceof DocumentImpl impl) {
            impl.setResourceDir(resourceDir);
        }
    }

    /**
     * Dispatches a DOM event received as a raw JSON string from the JS bridge.
     *
     * <p>Parses the JSON, extracts the {@code listenerId}, creates a typed
     * {@link xss.it.jux.dom.event.DomEvent} via {@link DomEventFactory}, and
     * dispatches it to the registered handler.</p>
     *
     * @param listenerId the listener ID from the JS bridge
     * @param eventJson  the JSON string containing the serialized event data
     */
    public static void dispatchEventFromJson(String listenerId, String eventJson) {
        try {
            JsonObject json = Json.parse(eventJson).asObject();
            var event = DomEventFactory.fromJson(json);
            for (ListenerRegistry registry : activeRegistries) {
                registry.dispatcher().dispatch(listenerId, event);
            }
        } catch (Exception _) {
        }
    }

    /**
     * Clears all listener registrations and event dispatchers for the
     * given document. Removes the document's registry from the active set.
     * Used during window close cleanup.
     *
     * @param doc the document to clean up; must not be {@code null}
     */
    public static void cleanup(Document doc) {
        Objects.requireNonNull(doc, "doc");
        if (doc instanceof DocumentImpl impl) {
            ListenerRegistry registry = impl.listenerRegistry();
            registry.clear();
            activeRegistries.remove(registry);
        }
    }

    /**
     * Clears all active listener registrations across all documents.
     * Used during full application shutdown.
     */
    public static void cleanup() {
        for (ListenerRegistry registry : activeRegistries) {
            registry.clear();
        }
        activeRegistries.clear();
    }
}
