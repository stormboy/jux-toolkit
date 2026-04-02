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
import xss.it.jux.core.i18n.I18n;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.MouseEvent;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Internationalization demo page for the Showcase.
 *
 * <p>Demonstrates the i18n system: template-time {@code %{key}} placeholder
 * resolution, live bidirectional locale switching between Java and JavaScript,
 * and {@link java.text.MessageFormat} parameterized messages.</p>
 *
 * @author XDSSWAR
 * Created on 04/01/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/i18n.html")
public class I18nPage extends JuxComponent {

    /** The setup JS loaded once from the classpath. */
    private static final String SETUP_JS = loadSetupJs();

    @Override
    protected void onMount(Element root, Document document) {
        // Inject the setup script for logging and badge updates
        document.executeScript(SETUP_JS);

        // Language switch buttons — change locale via JS bridge
        document.byId("btn-en").addEventHandler(MouseEvent.CLICK,
                e -> I18n.getInstance().setLocale(Locale.ENGLISH));
        document.byId("btn-es").addEventHandler(MouseEvent.CLICK,
                e -> I18n.getInstance().setLocale(Locale.of("es")));
        document.byId("btn-fr").addEventHandler(MouseEvent.CLICK,
                e -> I18n.getInstance().setLocale(Locale.FRENCH));
        document.byId("btn-de").addEventHandler(MouseEvent.CLICK,
                e -> I18n.getInstance().setLocale(Locale.GERMAN));

        // Greet button — demonstrates MessageFormat parameters
        document.byId("btn-greet").addEventHandler(MouseEvent.CLICK, e -> {
            document().ifPresent(doc -> {
                String name = doc.evaluateScript(
                        "document.getElementById('greeting-name').value");
                if (name == null || name.isBlank()) name = "World";
                String greeting = I18n.getInstance().get("greeting", name);
                doc.byId("greeting-result").setInnerText(greeting);
            });
        });

        // Show initial greeting
        String initialGreeting = I18n.getInstance().get("greeting", "World");
        document.byId("greeting-result").setInnerText(initialGreeting);
    }

    /**
     * Loads the i18n setup JS from the classpath.
     *
     * @return the JS source code
     */
    private static String loadSetupJs() {
        try (InputStream in = I18nPage.class.getResourceAsStream(
                "/showcase-web/pages/i18n-setup.js")) {
            if (in == null) {
                throw new IllegalStateException("Missing i18n-setup.js");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }
}
