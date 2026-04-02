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

package xss.it.demo;

import xss.it.jux.dom.Document;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.ui.gui.Window;

import xss.it.demo.pages.*;

/**
 * Manages page navigation for the Showcase app.
 *
 * <p>Holds a reference to the {@link Document} and current page component.
 * Navigating to a new page auto-unmounts the previous one via
 * {@code document.setContent()}.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
public class ShowcaseRouter {

    /** The document for the current window. */
    private final Document document;

    /** The window reference, passed to pages that need it. */
    private final Window window;

    /** The currently mounted page component. */
    private JuxComponent currentPage;

    /**
     * Creates a new router.
     *
     * @param document the document to mount pages into
     * @param window   the window reference for pages that need it
     */
    public ShowcaseRouter(Document document, Window window) {
        this.document = document;
        this.window = window;
    }

    /**
     * Navigates to the specified page by ID.
     *
     * <p>The previous page is automatically unmounted by
     * {@code document.setContent()} which clears the mount point
     * before inserting the new component.</p>
     *
     * @param pageId the page identifier (e.g. "welcome", "properties")
     */
    public void navigateTo(String pageId) {
        currentPage = createPage(pageId);
        document.setContent("page-mount", currentPage);
        System.out.println("[Router] Navigated to: " + pageId);
    }

    /**
     * Creates the appropriate page component for the given ID.
     *
     * @param pageId the page identifier
     * @return a new JuxComponent for that page
     */
    JuxComponent createPage(String pageId) {
        return switch (pageId) {
            // Overview
            case "welcome" -> new WelcomePage();

            // jux-base
            case "properties" -> new PropertiesPage();
            case "bindings" -> new BindingsPage();
            case "collections" -> new CollectionsPage();
            case "json" -> new JsonPage();

            // jux-core
            case "platform" -> new PlatformPage();
            case "i18n" -> new I18nPage();

            // jux-dom
            case "document" -> new DocumentPage();
            case "element" -> new ElementPage();
            case "typed-elements" -> new TypedElementsPage();
            case "storage-console" -> new StorageConsolePage();
            case "transaction" -> new TransactionPage();
            case "component" -> new ComponentPage();

            // jux-dom events
            case "mouse-events" -> new MouseEventsPage();
            case "key-events" -> new KeyEventsPage();
            case "input-focus-events" -> new InputFocusEventsPage();
            case "drag-scroll-events" -> new DragScrollEventsPage();
            case "event-advanced" -> new EventAdvancedPage();

            // jux-ui
            case "window-props" -> new WindowPropsPage();
            case "window-events" -> new WindowEventsPage();
            case "custom-chrome" -> new CustomChromePage();
            case "ipc" -> new IpcPage();
            case "messaging" -> new MessagingPage();
            case "databind" -> new DatabindPage(window);
            case "devtools" -> new DevToolsPage(window);
            case "dialogs" -> new DialogsPage(window);
            case "multi-window" -> new MultiWindowPage(window);
            case "context-menu" -> new ContextMenuPage();
            case "tray" -> new TrayPage(window);
            case "notification" -> new NotificationPage();
            case "plugin" -> new PluginPage();

            // jux-net
            case "interceptors" -> new InterceptorsPage();
            case "network-events" -> new NetworkEventsPage();
            case "network-utils" -> new NetworkUtilsPage();

            // jux-robot
            case "robot" -> new RobotPage(window);

            // Special pages
            case "about" -> new AboutPage();

            default -> new WelcomePage();
        };
    }

    /**
     * Returns the currently mounted page component.
     *
     * @return the current page, or null if none
     */
    public JuxComponent getCurrentPage() {
        return currentPage;
    }
}
