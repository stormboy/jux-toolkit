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

import org.junit.jupiter.api.Test;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.demo.pages.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link ShowcaseRouter} page creation logic.
 *
 * <p>Verifies that every page ID maps to the correct component class.
 * Does not test DOM mounting (requires a live webview).</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
class ShowcaseRouterTest {

    /** Creates a router with null document/window — only tests createPage(). */
    private final ShowcaseRouter router = new ShowcaseRouter(null, null);

    // ── Overview ──

    @Test
    void createPage_welcome_returnsWelcomePage() {
        assertInstanceOf(WelcomePage.class, router.createPage("welcome"));
    }

    // ── jux-base ──

    @Test
    void createPage_properties_returnsPropertiesPage() {
        assertInstanceOf(PropertiesPage.class, router.createPage("properties"));
    }

    @Test
    void createPage_bindings_returnsBindingsPage() {
        assertInstanceOf(BindingsPage.class, router.createPage("bindings"));
    }

    @Test
    void createPage_collections_returnsCollectionsPage() {
        assertInstanceOf(CollectionsPage.class, router.createPage("collections"));
    }

    @Test
    void createPage_json_returnsJsonPage() {
        assertInstanceOf(JsonPage.class, router.createPage("json"));
    }

    // ── jux-core ──

    @Test
    void createPage_platform_returnsPlatformPage() {
        assertInstanceOf(PlatformPage.class, router.createPage("platform"));
    }

    @Test
    void createPage_i18n_returnsI18nPage() {
        assertInstanceOf(I18nPage.class, router.createPage("i18n"));
    }

    // ── jux-dom ──

    @Test
    void createPage_document_returnsDocumentPage() {
        assertInstanceOf(DocumentPage.class, router.createPage("document"));
    }

    @Test
    void createPage_element_returnsElementPage() {
        assertInstanceOf(ElementPage.class, router.createPage("element"));
    }

    @Test
    void createPage_typedElements_returnsTypedElementsPage() {
        assertInstanceOf(TypedElementsPage.class, router.createPage("typed-elements"));
    }

    @Test
    void createPage_storageConsole_returnsStorageConsolePage() {
        assertInstanceOf(StorageConsolePage.class, router.createPage("storage-console"));
    }

    @Test
    void createPage_transaction_returnsTransactionPage() {
        assertInstanceOf(TransactionPage.class, router.createPage("transaction"));
    }

    @Test
    void createPage_component_returnsComponentPage() {
        assertInstanceOf(ComponentPage.class, router.createPage("component"));
    }

    // ── jux-dom events ──

    @Test
    void createPage_mouseEvents_returnsMouseEventsPage() {
        assertInstanceOf(MouseEventsPage.class, router.createPage("mouse-events"));
    }

    @Test
    void createPage_keyEvents_returnsKeyEventsPage() {
        assertInstanceOf(KeyEventsPage.class, router.createPage("key-events"));
    }

    @Test
    void createPage_inputFocusEvents_returnsInputFocusEventsPage() {
        assertInstanceOf(InputFocusEventsPage.class, router.createPage("input-focus-events"));
    }

    @Test
    void createPage_dragScrollEvents_returnsDragScrollEventsPage() {
        assertInstanceOf(DragScrollEventsPage.class, router.createPage("drag-scroll-events"));
    }

    @Test
    void createPage_eventAdvanced_returnsEventAdvancedPage() {
        assertInstanceOf(EventAdvancedPage.class, router.createPage("event-advanced"));
    }

    // ── jux-ui ──

    @Test
    void createPage_windowProps_returnsWindowPropsPage() {
        assertInstanceOf(WindowPropsPage.class, router.createPage("window-props"));
    }

    @Test
    void createPage_windowEvents_returnsWindowEventsPage() {
        assertInstanceOf(WindowEventsPage.class, router.createPage("window-events"));
    }

    @Test
    void createPage_customChrome_returnsCustomChromePage() {
        assertInstanceOf(CustomChromePage.class, router.createPage("custom-chrome"));
    }

    @Test
    void createPage_ipc_returnsIpcPage() {
        assertInstanceOf(IpcPage.class, router.createPage("ipc"));
    }

    @Test
    void createPage_devtools_returnsDevToolsPage() {
        assertInstanceOf(DevToolsPage.class, router.createPage("devtools"));
    }

    // ── jux-net ──

    @Test
    void createPage_interceptors_returnsInterceptorsPage() {
        assertInstanceOf(InterceptorsPage.class, router.createPage("interceptors"));
    }

    @Test
    void createPage_networkEvents_returnsNetworkEventsPage() {
        assertInstanceOf(NetworkEventsPage.class, router.createPage("network-events"));
    }

    @Test
    void createPage_networkUtils_returnsNetworkUtilsPage() {
        assertInstanceOf(NetworkUtilsPage.class, router.createPage("network-utils"));
    }

    // ── Default / unknown ──

    @Test
    void createPage_unknownId_returnsWelcomePage() {
        assertInstanceOf(WelcomePage.class, router.createPage("nonexistent"));
    }

    @Test
    void createPage_emptyString_returnsWelcomePage() {
        assertInstanceOf(WelcomePage.class, router.createPage(""));
    }

    @Test
    void createPage_allPagesAreJuxComponents() {
        String[] allPages = {
                "welcome", "properties", "bindings", "collections", "json",
                "platform", "i18n", "document", "element", "typed-elements",
                "storage-console", "transaction", "component",
                "mouse-events", "key-events", "input-focus-events",
                "drag-scroll-events", "event-advanced",
                "window-props", "window-events", "custom-chrome", "ipc", "devtools",
                "interceptors", "network-events", "network-utils"
        };
        for (String page : allPages) {
            JuxComponent comp = router.createPage(page);
            assertNotNull(comp, "Page '" + page + "' should not be null");
            assertInstanceOf(JuxComponent.class, comp, "Page '" + page + "' should be a JuxComponent");
        }
    }

    @Test
    void createPage_returnsNewInstanceEachTime() {
        JuxComponent first = router.createPage("welcome");
        JuxComponent second = router.createPage("welcome");
        assertNotSame(first, second, "Each call should create a new instance");
    }
}
