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
 * Welcome/landing page for the Showcase.
 *
 * <p>Shows an architecture overview, platform info, and module quick-links.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/welcome.html")
public class WelcomePage extends JuxComponent {

    @Override
    protected void onMount(Element root, Document document) {
        // Show live platform info
        document.byId("w-os").setInnerText(Platform.getOS().name());
        document.byId("w-arch").setInnerText(Platform.getArch().name());
    }
}
