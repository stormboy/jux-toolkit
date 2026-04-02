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

package xss.it.demo.pages;

import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.MouseEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Network utilities demo page for the Showcase.
 *
 * <p>Demonstrates all seven {@code jux-net} utility builders:
 * {@code CacheControl}, {@code ContentFilter}, {@code CorsPolicy},
 * {@code DomainFilter}, {@code HeaderInjector}, {@code NetworkLogger},
 * and {@code UrlRewriter}. Each builder creates either a
 * {@code RequestInterceptor} or {@code ResponseInterceptor}.</p>
 *
 * <p>Includes interactive builder demos for {@code DomainFilter} and
 * {@code HeaderInjector} where users can configure parameters and see
 * the resulting output in real time.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/network-utils.html")
public class NetworkUtilsPage extends JuxComponent {

    /** Current domain filter mode: true=whitelist, false=blacklist. */
    private boolean domainWhitelist = true;

    /** List of domains in the interactive domain filter builder. */
    private final List<String> domainList = new ArrayList<>();

    /** Headers in the interactive header injector builder (name -> value). */
    private final Map<String, String> headerAddMap = new LinkedHashMap<>();

    /** Headers to remove in the interactive header injector builder. */
    private final List<String> headerRemoveList = new ArrayList<>();

    /** Counter for log entries. */
    private int logCounter = 0;

    @Override
    protected void onMount(Element root, Document document) {

        // ═══════════════════════════════════════════════════════════════
        // DomainFilter Interactive Builder
        // ═══════════════════════════════════════════════════════════════

        // Toggle whitelist/blacklist mode
        document.byId("btn-df-whitelist").addEventHandler(MouseEvent.CLICK, e -> {
            domainWhitelist = true;
            document.byId("btn-df-whitelist").setAttribute("class", "jux-btn jux-btn-accent jux-btn-sm");
            document.byId("btn-df-blacklist").setAttribute("class", "jux-btn jux-btn-sm");
            refreshDomainFilterOutput(document);
            log(document, "DomainFilter mode: Whitelist");
        });

        document.byId("btn-df-blacklist").addEventHandler(MouseEvent.CLICK, e -> {
            domainWhitelist = false;
            document.byId("btn-df-blacklist").setAttribute("class", "jux-btn jux-btn-danger jux-btn-sm");
            document.byId("btn-df-whitelist").setAttribute("class", "jux-btn jux-btn-sm");
            refreshDomainFilterOutput(document);
            log(document, "DomainFilter mode: Blacklist");
        });

        // Add domain
        document.byId("btn-df-add").addEventHandler(MouseEvent.CLICK, e -> {
            String domain = document.byId("df-domain-input").evaluate("el.value");
            if (domain != null && !domain.isBlank()) {
                domainList.add(domain.trim().toLowerCase());
                document.executeScript("document.getElementById('df-domain-input').value = ''");
                refreshDomainFilterOutput(document);
                log(document, "DomainFilter: added \"" + domain.trim() + "\"");
            }
        });

        // Clear domain list
        document.byId("btn-df-clear").addEventHandler(MouseEvent.CLICK, e -> {
            domainList.clear();
            refreshDomainFilterOutput(document);
            log(document, "DomainFilter: cleared all domains");
        });

        // ═══════════════════════════════════════════════════════════════
        // HeaderInjector Interactive Builder
        // ═══════════════════════════════════════════════════════════════

        // Add header
        document.byId("btn-hi-add").addEventHandler(MouseEvent.CLICK, e -> {
            String name = document.byId("hi-name-input").evaluate("el.value");
            String value = document.byId("hi-value-input").evaluate("el.value");
            if (name != null && !name.isBlank()) {
                if (value == null || value.isBlank()) {
                    value = "(empty)";
                }
                headerAddMap.put(name.trim(), value.trim());
                document.executeScript(
                        "document.getElementById('hi-name-input').value = '';"
                                + "document.getElementById('hi-value-input').value = '';");
                refreshHeaderInjectorOutput(document);
                log(document, "HeaderInjector: add \"" + name.trim() + ": " + value.trim() + "\"");
            }
        });

        // Remove header
        document.byId("btn-hi-remove").addEventHandler(MouseEvent.CLICK, e -> {
            String name = document.byId("hi-remove-input").evaluate("el.value");
            if (name != null && !name.isBlank()) {
                headerRemoveList.add(name.trim());
                document.executeScript("document.getElementById('hi-remove-input').value = ''");
                refreshHeaderInjectorOutput(document);
                log(document, "HeaderInjector: remove \"" + name.trim() + "\"");
            }
        });

        // Clear headers
        document.byId("btn-hi-clear").addEventHandler(MouseEvent.CLICK, e -> {
            headerAddMap.clear();
            headerRemoveList.clear();
            refreshHeaderInjectorOutput(document);
            log(document, "HeaderInjector: cleared all");
        });

        // ── Clear Log ──────────────────────────────────────────────────
        document.byId("btn-clear-nu-log").addEventHandler(MouseEvent.CLICK, e ->
                document.byId("nu-log").setInnerHtml(""));

        // Initial output render
        refreshDomainFilterOutput(document);
        refreshHeaderInjectorOutput(document);
    }

    /**
     * Refreshes the DomainFilter output preview.
     */
    private void refreshDomainFilterOutput(Document document) {
        // Display domain list
        if (domainList.isEmpty()) {
            document.byId("df-domain-list").setInnerHtml(
                document.create("span").className("text-gray-600", "text-xs", "italic").text("No domains added")
            );
        } else {
            Element container = document.create("span");
            for (String d : domainList) {
                container.addChild(
                    document.create("span").className("inline-block", "px-2", "py-0.5", "rounded", "bg-gray-800", "text-pink-400", "text-xs", "font-mono", "mr-1", "mb-1").text(d)
                );
            }
            document.byId("df-domain-list").setInnerHtml(container);
        }

        // Generate code preview
        String mode = domainWhitelist ? "whitelist" : "blacklist";
        String domainsStr = String.join("\", \"", domainList);
        String code;
        if (domainList.isEmpty()) {
            code = "DomainFilter." + mode + "(/* no domains */).build();";
        } else {
            code = "DomainFilter." + mode + "(\"" + domainsStr + "\")\n"
                    + "    .includeSubdomains(true)\n"
                    + "    .reason(\"Domain " + (domainWhitelist ? "not in whitelist" : "blocked by filter") + "\")\n"
                    + "    .build();";
        }
        document.byId("df-output-code").setInnerText(code);

        // Update behavior description
        String behavior;
        if (domainList.isEmpty()) {
            behavior = domainWhitelist
                    ? "Whitelist mode with no domains: all requests would be blocked."
                    : "Blacklist mode with no domains: all requests would be allowed.";
        } else {
            behavior = domainWhitelist
                    ? "Only requests to [" + String.join(", ", domainList)
                    + "] (and subdomains) are allowed. All others are blocked."
                    : "Requests to [" + String.join(", ", domainList)
                    + "] (and subdomains) are blocked. All others are allowed.";
        }
        document.byId("df-behavior").setInnerText(behavior);
    }

    /**
     * Refreshes the HeaderInjector output preview.
     */
    private void refreshHeaderInjectorOutput(Document document) {
        // Display header list
        Element container = document.create("div");
        if (headerAddMap.isEmpty() && headerRemoveList.isEmpty()) {
            container.addChild(
                document.create("span").className("text-gray-600", "text-xs", "italic").text("No headers configured")
            );
        } else {
            for (Map.Entry<String, String> entry : headerAddMap.entrySet()) {
                container.addChild(
                    document.create("div").className("flex", "items-center", "gap-2", "mb-1").children(
                        document.create("span").className("text-green-400", "text-xs").text("+"),
                        document.create("span").text(" "),
                        document.create("span").className("font-mono", "text-xs", "text-pink-400").text(entry.getKey()),
                        document.create("span").className("text-gray-600", "text-xs").text(":"),
                        document.create("span").text(" "),
                        document.create("span").className("text-gray-400", "text-xs").text(entry.getValue())
                    )
                );
            }
            for (String h : headerRemoveList) {
                container.addChild(
                    document.create("div").className("flex", "items-center", "gap-2", "mb-1").children(
                        document.create("span").className("text-red-400", "text-xs").text("-"),
                        document.create("span").text(" "),
                        document.create("span").className("font-mono", "text-xs", "text-gray-500", "line-through").text(h)
                    )
                );
            }
        }
        document.byId("hi-header-list").setInnerHtml(container);

        // Generate code preview
        StringBuilder code = new StringBuilder("HeaderInjector.builder()\n");
        for (Map.Entry<String, String> entry : headerAddMap.entrySet()) {
            code.append("    .add(\"").append(entry.getKey())
                    .append("\", \"").append(entry.getValue()).append("\")\n");
        }
        for (String h : headerRemoveList) {
            code.append("    .remove(\"").append(h).append("\")\n");
        }
        code.append("    .build();");
        document.byId("hi-output-code").setInnerText(code.toString());
    }

    /**
     * Appends a timestamped entry to the log area.
     */
    private void log(Document document, String message) {
        logCounter++;
        document.byId("nu-log").appendHtml(
            document.create("div").className("log-entry").children(
                document.create("span").className("log-time").text("[" + logCounter + "]"),
                document.create("span").text(" " + message)
            )
        );
        document.executeScript(
                "document.getElementById('nu-log').scrollTop = "
                        + "document.getElementById('nu-log').scrollHeight;");
    }
}
