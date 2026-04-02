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

package xss.it.demo.components;

import xss.it.jux.ui.Platform;
import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;

/**
 * Status bar component for the Showcase app.
 *
 * <p>Displays the current module, page, component count, and platform info
 * in a compact footer bar.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "components/statusbar.html")
public class ShowcaseStatusBar extends JuxComponent {

    @Override
    protected void onMount(Element root, Document document) {
        // Status bar is passive — updated externally
    }

    /**
     * Sets the displayed module name.
     *
     * @param module the module name
     */
    public void setModule(String module) {
        Document doc = getDocument();
        if (doc != null) {
            doc.byId("status-module").setInnerHtml(
                    doc.create("span").children(
                            doc.create("span").text("Module: "),
                            doc.create("span").className("text-gray-400").text(module)
                    )
            );
        }
    }

    /**
     * Sets the displayed page name.
     *
     * @param page the page display name
     */
    public void setPage(String page) {
        Document doc = getDocument();
        if (doc != null) {
            doc.byId("status-page").setInnerHtml(
                    doc.create("span").children(
                            doc.create("span").text("Page: "),
                            doc.create("span").className("text-gray-400").text(page)
                    )
            );
        }
    }

    /**
     * Sets the status text.
     *
     * @param text the status message
     */
    public void setStatus(String text) {
        Document doc = getDocument();
        if (doc != null) {
            doc.byId("status-text").setInnerText(text);
        }
    }

    /**
     * Sets the component count display.
     *
     * @param count the number of mounted components
     */
    public void setComponentCount(int count) {
        Document doc = getDocument();
        if (doc != null) {
            doc.byId("status-components").setInnerHtml(
                    doc.create("span").children(
                            doc.create("span").text("Components: "),
                            doc.create("span").className("text-violet-400").text(String.valueOf(count))
                    )
            );
        }
    }

    /**
     * Displays the current platform info (OS + Arch).
     */
    public void setPlatformInfo() {
        Document doc = getDocument();
        if (doc != null) {
            String info = Platform.getOS().name() + " / " + Platform.getArch().name();
            doc.byId("status-platform").setInnerText(info);
        }
    }
}
