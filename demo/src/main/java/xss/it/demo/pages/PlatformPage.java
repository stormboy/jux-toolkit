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

import xss.it.jux.ui.Platform;
import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;

/**
 * Platform information page for the Showcase.
 *
 * <p>Demonstrates {@link Platform} detection methods, the {@code @Component}
 * and {@code @JuxThread} annotations, and the full Jux exception hierarchy.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/platform.html")
public class PlatformPage extends JuxComponent {

    @Override
    protected void onMount(Element root, Document document) {
        // ── Live Platform Detection ──────────────────────────────────────
        document.byId("plat-os").setInnerText(Platform.getOS().name());
        document.byId("plat-arch").setInnerText(Platform.getArch().name());
        document.byId("plat-is-windows").setInnerText(String.valueOf(Platform.isWindows()));
        document.byId("plat-is-macos").setInnerText(String.valueOf(Platform.isMacOS()));
        document.byId("plat-is-linux").setInnerText(String.valueOf(Platform.isLinux()));
        document.byId("plat-lib-name").setInnerText(Platform.nativeLibraryName());
        try {
            document.byId("plat-jux-home").setInnerText(Platform.juxHome().toString());
        } catch (Exception ex) {
            document.byId("plat-jux-home").setInnerText("Error: " + ex.getMessage());
        }

        // ── OS badge styling ─────────────────────────────────────────────
        String osName = Platform.getOS().name();
        String badgeColor = switch (Platform.getOS()) {
            case WINDOWS -> "bg-blue-500/20 text-blue-400";
            case MACOS -> "bg-gray-500/20 text-gray-300";
            case LINUX -> "bg-orange-500/20 text-orange-400";
            default -> "bg-gray-500/20 text-gray-500";
        };
        document.byId("plat-os-badge").setInnerText(osName);
        document.byId("plat-os-badge").setAttribute("class",
                "px-3 py-1 rounded-full text-xs font-medium " + badgeColor);

        // ── Arch badge ───────────────────────────────────────────────────
        String archColor = switch (Platform.getArch()) {
            case X86_64 -> "bg-cyan-500/20 text-cyan-400";
            case AARCH64 -> "bg-pink-500/20 text-pink-400";
            default -> "bg-gray-500/20 text-gray-500";
        };
        document.byId("plat-arch-badge").setInnerText(Platform.getArch().name());
        document.byId("plat-arch-badge").setAttribute("class",
                "px-3 py-1 rounded-full text-xs font-medium " + archColor);

        // ── Exception hierarchy tree ─────────────────────────────────────
        // Build the tree dynamically so it stays in sync
        document.byId("exception-tree").setInnerHtml(buildExceptionTree(document));
    }

    /**
     * Builds a tree visualization of the Jux exception hierarchy using the builder API.
     *
     * @param doc the document for creating elements
     * @return the root element of the exception tree
     */
    private Element buildExceptionTree(Document doc) {
        return doc.create("div").className("space-y-1", "text-[13px]", "font-mono").children(
                // Checked exceptions header
                doc.create("div").className("text-amber-400", "font-semibold").children(
                        doc.create("span").text("JuxException "),
                        doc.create("span").className("text-gray-500", "text-[11px]").text("(checked)")
                ),
                // Checked exception children
                doc.create("div").className("ml-4", "space-y-1").children(
                        exceptionEntry(doc, "text-cyan-400", "JuxNativeException", "errorCode(), nativeMessage()"),
                        exceptionEntry(doc, "text-cyan-400", "JuxIpcException", "command(), payload()"),
                        exceptionEntry(doc, "text-cyan-400", "JuxAssetException", "assetPath()"),
                        exceptionEntry(doc, "text-cyan-400", "JuxLifecycleException", "expectedState(), actualState()"),
                        exceptionEntry(doc, "text-cyan-400", "JuxNetworkException", "requestUri(), statusCode()"),
                        exceptionEntry(doc, "text-cyan-400", "JuxComponentException", "componentClass(), selector()")
                ),
                // Unchecked exceptions header
                doc.create("div").className("mt-3", "text-red-400", "font-semibold").children(
                        doc.create("span").text("JuxRuntimeException "),
                        doc.create("span").className("text-gray-500", "text-[11px]").text("(unchecked)")
                ),
                // Unchecked exception children
                doc.create("div").className("ml-4", "space-y-1").children(
                        exceptionEntry(doc, "text-pink-400", "JuxThreadException", "expectedThread(), actualThread()"),
                        exceptionEntry(doc, "text-pink-400", "JuxHandleException", "handleType()"),
                        exceptionEntry(doc, "text-pink-400", "JuxDomException", "selector(), jsExpression()"),
                        exceptionEntry(doc, "text-pink-400", "JuxScriptException", "script(), jsError()"),
                        exceptionEntry(doc, "text-pink-400", "JuxStateException", "propertyName(), reason()")
                )
        );
    }

    /**
     * Creates a single exception entry row for the exception tree.
     *
     * @param doc       the document for creating elements
     * @param colorClass the CSS color class for the exception name
     * @param name      the exception class name
     * @param methods   the exception-specific methods summary
     * @return the element for this entry
     */
    private Element exceptionEntry(Document doc, String colorClass, String name, String methods) {
        return doc.create("div").className(colorClass).children(
                doc.create("span").text(name + " "),
                doc.create("span").className("text-gray-600", "text-[11px]").text(methods)
        );
    }
}
