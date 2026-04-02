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

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Demonstrates the bidirectional messaging system: {@code window.on()} /
 * {@code window.send()} on the Java side and {@code __jux.on()} /
 * {@code __jux.send()} on the JS side.
 *
 * <p>The HTML template lives in {@code pages/messaging.html} and the
 * JS setup logic lives in {@code pages/messaging-setup.js}. This Java
 * component loads the JS file and injects it after the HTML is mounted.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/messaging.html")
public class MessagingPage extends JuxComponent {

    /** The JS setup script, loaded once from the classpath. */
    private static final String SETUP_JS = loadSetupJs();

    @Override
    protected void onMount(Element root, Document document) {
        // Inject the JS setup script — registers button handlers and
        // __jux.on() listeners for all the messaging demos.
        // At this point the message bridge is already loaded (initDocument
        // runs before DOCUMENT_READY), so __jux.send/on/once are available.
        document.executeScript(SETUP_JS);
    }

    /**
     * Loads the messaging setup JS from the classpath resource.
     */
    private static String loadSetupJs() {
        try (InputStream in = MessagingPage.class.getResourceAsStream(
                "/showcase-web/pages/messaging-setup.js")) {
            if (in == null) {
                throw new IllegalStateException("Missing classpath resource: messaging-setup.js");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }
}
