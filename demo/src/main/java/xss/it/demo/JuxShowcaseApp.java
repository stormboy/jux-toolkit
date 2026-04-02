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

import xss.it.jux.base.json.Json;
import xss.it.jux.core.i18n.I18n;
import xss.it.jux.ui.Platform;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.ui.Application;
import xss.it.jux.ui.gui.Image;
import xss.it.jux.ui.gui.Window;
import xss.it.jux.ui.gui.events.WindowEvent;
import xss.it.jux.ui.gui.misc.WindowState;
import xss.it.jux.ui.ipc.IpcResponse;

import xss.it.jux.dom.event.MouseEvent;
import xss.it.jux.ui.gui.MouseButton;
import xss.it.jux.ui.menu.ContextMenuBuilder;
import xss.it.jux.ui.tray.TrayEvent;
import xss.it.jux.ui.tray.TrayIcon;
import xss.it.demo.components.ContextMenu;
import xss.it.demo.components.ShowcaseSidebar;
import xss.it.demo.components.ShowcaseStatusBar;
import xss.it.demo.pages.DatabindModels;

import java.util.List;
import java.util.Locale;

/**
 * Jux Toolkit Showcase — the comprehensive demo application.
 *
 * <p>Demonstrates every feature across all five Jux modules:
 * jux-base (properties, bindings, collections, JSON),
 * jux-core (platform, annotations, exceptions),
 * jux-dom (document, elements, events, components),
 * jux-ui (window, IPC, chrome, devtools),
 * and jux-net (interceptors, network events, utilities).</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
public class JuxShowcaseApp extends Application<Window> {

    /** The sidebar navigation component. */
    private ShowcaseSidebar sidebar;

    /** The bottom status bar component. */
    private ShowcaseStatusBar statusBar;

    /** The page router managing content area. */
    private ShowcaseRouter router;

    /** The system tray icon — stored to prevent GC. */
    private TrayIcon trayIcon;

    /** The tray context menu — stored to prevent GC while attached. */
    private xss.it.jux.ui.menu.ContextMenu trayMenu;

    @Override
    public void init() throws Exception {
        System.out.println("[Showcase] Initializing...");
        I18n.configure("messages", Locale.ENGLISH);
    }

    @Override
    public void start(Window window) throws Exception {
        window.setTitle("Jux Toolkit Showcase");
        window.setSize(1280, 820);
        window.center();
        window.setIcon(Image.of("/icons/logo.png"));

        // Custom chrome — frameless window with our own titlebar
        window.setCustomChrome(true);
        window.setTitleBarHeight(40);
        window.setDragControl("titlebar");
        window.setMinimizeControl("btn-min");
        window.setMaximizeControl("btn-max");
        window.setCloseControl("btn-close");


        // Register showcase-specific IPC commands
        registerShowcaseCommands(window);

        // Register messaging demos (window.on / window.send)
        registerMessagingDemos(window);

        // Push window state changes to JS
        window.windowStateProperty().addListener((obs, oldState, newState) ->
                window.emit("window-state", Json.object().add("state", newState.name()).toString()));

        // When document is ready, mount components and show default page
        window.addEventHandler(WindowEvent.DOCUMENT_READY, e -> {
            // Disable browser defaults now that the webview is ready
            window.setDefaultContextMenuEnabled(false);
            window.setBrowserAcceleratorKeysEnabled(false);

            Document doc = window.getDocument();
            router = new ShowcaseRouter(doc, window);

            // Mount persistent components
            sidebar = new ShowcaseSidebar();
            sidebar.setOnNavigate(page -> {
                router.navigateTo(page);
                updateStatusBar(page);
            });
            doc.setContent("sidebar-mount", sidebar);

            statusBar = new ShowcaseStatusBar();
            doc.setContent("statusbar-mount", statusBar);
            statusBar.setPlatformInfo();

            // Set up custom context menu
            setupContextMenu(doc, window);

            // Navigate to welcome page
            router.navigateTo("welcome");
            updateStatusBar("welcome");
        });

        // System tray — implicitExit=false so closing hides instead of exiting
        //Platform.setImplicitExit(false);
        setupTrayIcon(window);

        // Load the showcase UI
        window.loadResources("showcase", "/showcase-web", "index.html");

        window.setWindowState(WindowState.MAXIMIZED);
        window.show();
        //window.openDevTools();
    }

    /**
     * Creates a system tray icon with a context menu containing
     * "Show Window" and "Exit" actions.
     */
    private void setupTrayIcon(Window window) {
        Image icon = Image.of("/icons/logo.png");
        byte[] logoBytes = icon.getData();

        trayIcon = new TrayIcon(icon, "Jux Toolkit Showcase");

        trayMenu = new ContextMenuBuilder()
                .item("show", "Show Window", logoBytes)
                .item("devtools", "Open DevTools", logoBytes)
                .separator()
                .item("about", "About Jux Toolkit", logoBytes)
                .separator()
                .item("exit", "Exit", logoBytes)
                .build();

        trayMenu.setOnItemClick(event -> {
            switch (event.itemId()) {
                case "show" -> Platform.runLater(window::show);
                case "devtools" -> Platform.runLater(window::openDevTools);
                case "about" -> Platform.runLater(() -> {
                    window.show();
                    if (router != null) router.navigateTo("about");
                });
                case "exit" -> Platform.exit();
            }
        });

        trayIcon.setMenu(trayMenu);
        trayIcon.setOnEvent(event -> {
            if (event instanceof TrayEvent.DoubleClick(MouseButton button)
                    && button == MouseButton.LEFT) {
                Platform.runLater(window::show);
            }
        });
    }

    /**
     * Registers showcase-specific IPC commands for demo pages.
     */
    private void registerShowcaseCommands(Window window) {
        // Echo command — IPC demo page uses this
        window.command("showcase-echo", msg -> {
            String message = msg.get("message", String.class);
            return IpcResponse.Ok.raw(Json.object()
                    .add("echo", message)
                    .add("timestamp", System.currentTimeMillis())
                    .toString());
        });

        // Get platform info
        window.command("showcase-get-platform", msg -> {
            return IpcResponse.Ok.raw(Json.object()
                    .add("os", Platform.getOS().name())
                    .add("arch", Platform.getArch().name())
                    .add("isWindows", Platform.isWindows())
                    .add("isMacOS", Platform.isMacOS())
                    .add("isLinux", Platform.isLinux())
                    .toString());
        });

        // DevTools commands (must dispatch to main thread)
        window.command("showcase-open-devtools", msg -> {
            Platform.runLater(window::openDevTools);
            return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
        });
        window.command("showcase-close-devtools", msg -> {
            Platform.runLater(window::closeDevTools);
            return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
        });
        window.command("showcase-toggle-devtools", msg -> {
            Platform.runLater(window::toggleDevTools);
            return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
        });

        // Emit test — pushes an event from Java to JS
        window.command("showcase-emit-test", msg -> {
            String data = msg.get("data", String.class);
            window.emit("showcase-pushed", Json.object()
                    .add("data", data)
                    .add("fromJava", true)
                    .add("time", System.currentTimeMillis())
                    .toString());
            return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
        });

        // Get window properties — for WindowProps demo page
        window.command("showcase-get-window-props", msg ->
                IpcResponse.Ok.raw(Json.object()
                        .add("title", window.getTitle())
                        .add("width", window.getWidth())
                        .add("height", window.getHeight())
                        .add("x", window.getX())
                        .add("y", window.getY())
                        .add("focused", window.isFocused())
                        .add("windowState", window.windowStateProperty().getValue().name())
                        .toString()));

        // Set window property — for interactive demos
        window.command("showcase-set-title", msg -> {
            String title = msg.get("title", String.class);
            Platform.runLater(() -> window.setTitle(title));
            return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
        });

        window.command("showcase-set-size", msg -> {
            double w = msg.get("width", Double.class);
            double h = msg.get("height", Double.class);
            Platform.runLater(() -> window.setSize(w, h));
            return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
        });

        // ── Databind Demo Commands ───────────────────────────────────

        // JS -> Java POJO: deserialize with msg.as(), enrich, return as POJO
        window.command("showcase-databind-user", msg -> {
            DatabindModels.User user = msg.as(DatabindModels.User.class);
            user.setGreeting("Hello, " + user.getName() + "! You are " + user.getAge() + " years old.");
            System.out.println("[Databind] Received User: " + user);
            return IpcResponse.ok(user);
        });

        // Java -> JS POJO: create a nested POJO and return it
        window.command("showcase-databind-order", msg -> {
            DatabindModels.User customer = new DatabindModels.User("Jane Doe", 28);
            DatabindModels.Order order = new DatabindModels.Order();
            order.setId(42);
            order.setCustomer(customer);
            order.setItems(java.util.List.of("Widget A", "Gadget B", "Thingamajig C"));
            order.setStatus("shipped");
            System.out.println("[Databind] Returning Order #" + order.getId());
            return IpcResponse.ok(order);
        });

        // Record round-trip: deserialize into record, compute, return POJO
        window.command("showcase-databind-point", msg -> {
            DatabindModels.Point point = msg.as(DatabindModels.Point.class);
            double distance = Math.sqrt(point.x() * point.x() + point.y() * point.y());
            System.out.println("[Databind] Point(" + point.x() + ", " + point.y() + ") -> distance=" + distance);
            return IpcResponse.ok(new DatabindModels.PointResult(
                    point.x(), point.y(), Math.round(distance * 1000.0) / 1000.0));
        });
    }

    /**
     * Registers messaging demo handlers using the bidirectional on/send API.
     */
    private void registerMessagingDemos(Window window) {
        // JS → Java: listen for messages on 'showcase:js-to-java'
        window.on("showcase:js-to-java", msg -> {
            String text = msg.getString("text");
            long ts = msg.getLong("ts");
            System.out.println("[Messaging] Received from JS: " + text + " (ts=" + ts + ")");
            // Push confirmation back to JS so the UI can show it was received
            window.send("showcase:js-received", java.util.Map.of(
                    "text", text,
                    "ts", ts,
                    "javaTs", System.currentTimeMillis()
            ));
        });

        // JS → Java → JS confirmation: update the JS-side result display
        // (This is done via a JS listener registered in MessagingPage)

        // Trigger Java → JS send via an IPC command (so JS button can trigger it)
        window.command("showcase-trigger-send", msg -> {
            String text = msg.get("text", String.class);
            window.send("showcase:java-to-js", java.util.Map.of(
                    "text", text,
                    "ts", System.currentTimeMillis()
            ));
            return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
        });

        // Once demo: Java listens once for 'showcase:once-js'
        window.once("showcase:once-js", msg -> {
            String text = msg.getString("text");
            System.out.println("[Messaging] Once from JS: " + text);
            // Send confirmation back
            window.send("showcase:once-js-received", java.util.Map.of(
                    "text", text,
                    "fired", true
            ));
        });

        // Once demo: trigger Java to send once to JS
        window.command("showcase-trigger-once", msg -> {
            window.send("showcase:once-java", java.util.Map.of(
                    "text", "Once from Java!",
                    "ts", System.currentTimeMillis()
            ));
            return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
        });

        // ── Databind Typed Messaging Demo ─────────────────────────────
        // Receives a User POJO (auto-deserialized), enriches it, sends back
        window.on("showcase:databind-user", DatabindModels.User.class, user -> {
            System.out.println("[Databind Messaging] Received typed User: " + user);
            user.setName(user.getName().toUpperCase());
            user.setAge(user.getAge() + 1);
            window.send("showcase:databind-response", user);
        });

        // Ping-pong: Java listens for pings and sends pongs
        window.on("showcase:ping", msg -> {
            String text = msg.getString("text");
            long ts = msg.getLong("ts");
            System.out.println("[Messaging] Ping received: " + text);
            // Reply with pong
            window.send("showcase:pong", java.util.Map.of(
                    "reply", "pong!",
                    "originalTs", ts,
                    "javaTs", System.currentTimeMillis()
            ));
        });
    }

    /**
     * Sets up the custom context menu using the {@link ContextMenu} controller.
     */
    private void setupContextMenu(Document doc, Window window) {
        new ContextMenu(doc, "ctx-menu")
                .onItem("ctx-toggle-theme", () -> doc.byId("btn-theme").click())
                .onItem("ctx-toggle-devtools", () -> Platform.runLater(window::openDevTools))
                .onItem("ctx-reload", () -> router.navigateTo("welcome"))
                .onItem("ctx-about", () -> router.navigateTo("about"))
                .attachTo(doc.select("body"));
    }

    /**
     * Updates the status bar to reflect the current page and module.
     */
    private void updateStatusBar(String page) {
        if (statusBar == null || !statusBar.isMounted()) return;

        String module = switch (page) {
            case "welcome" -> "Overview";
            case "properties", "bindings", "collections", "json" -> "jux-base";
            case "platform", "i18n" -> "jux-core";
            case "document", "element", "typed-elements", "storage-console",
                 "transaction", "component" -> "jux-dom";
            case "mouse-events", "key-events", "input-focus-events",
                 "drag-scroll-events", "event-advanced" -> "jux-dom (Events)";
            case "window-props", "window-events", "custom-chrome", "ipc", "messaging", "databind", "devtools" -> "jux-ui";
            case "interceptors", "network-events", "network-utils" -> "jux-net";
            default -> "—";
        };

        String displayName = page.replace("-", " ");
        displayName = displayName.substring(0, 1).toUpperCase() + displayName.substring(1);

        statusBar.setModule(module);
        statusBar.setPage(displayName);
        statusBar.setStatus("Viewing: " + displayName);
    }

    @Override
    public void stop() throws Exception {
        System.out.println("[Showcase] Shutting down...");
    }

    static void main(String[] args) {
        launch(args);
    }
}
