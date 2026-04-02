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

package xss.it.jux.ui;

import xss.it.jux.base.json.Json;
import com.xss.it.jux.core.NativeLibraryLoader;
import com.xss.it.jux.dom.DomFactory;
import com.xss.it.jux.net.InterceptedRequestImpl;
import com.xss.it.jux.net.NetworkInterceptorChainImpl;
import xss.it.jux.core.i18n.I18n;
import xss.it.jux.net.RequestDecision;
import com.xss.it.jux.ui.ffi.JuxLib;
import com.xss.it.jux.ui.handle.AppHandle;
import com.xss.it.jux.ui.handle.WindowHandle;
import com.xss.it.jux.ui.handle.WindowInitializer;
import com.xss.it.jux.ui.ipc.CommandDispatcher;
import com.xss.it.jux.ui.ipc.UpcallRegistry;
import com.xss.it.jux.ui.arena.NativeArena;
import com.xss.it.jux.ui.lifecycle.AppHandleHolder;
import xss.it.jux.ui.gui.Window;
import xss.it.jux.ui.gui.misc.Signals;
import xss.it.jux.ui.ipc.IpcResponse;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The entry point for a Jux UI application.
 *
 * <p>Subclasses must implement {@link #start(Window)} which receives the
 * primary window. The lifecycle is:</p>
 * <ol>
 *   <li>{@link #init()} — called on the <strong>Jux-Launcher</strong> thread
 *       (not the UI thread) for pre-start setup such as database init,
 *       config loading, or network prefetch</li>
 *   <li>{@link #start(Window)} — called on the <strong>main (UI) thread</strong>
 *       with the primary window; configure and show the window here</li>
 *   <li>{@link #stop()} — called when the application is shutting down</li>
 * </ol>
 *
 * <h3>Type parameter</h3>
 * <p>The type parameter {@code W} allows subclasses to receive a custom
 * {@link Window} subclass in {@link #start(Window)}. The framework resolves
 * {@code W} from the generic superclass, instantiates it via its no-arg
 * constructor, and injects the native handle before calling {@code start()}.
 * If no type parameter is specified (raw type), a plain {@link Window} is used.</p>
 *
 * <h3>Basic example</h3>
 * <pre>{@code
 * public class MyApp extends Application<Window> {
 *
 *     @Override
 *     public void start(Window window) throws Exception {
 *         window.setTitle("My Jux App");
 *         window.setSize(1024, 768);
 *         window.initWebView(true);
 *         window.loadUrl("https://example.com");
 *         window.show();
 *     }
 *
 *     public static void main(String[] args) {
 *         launch(args);
 *     }
 * }
 * }</pre>
 *
 * <h3>Custom window example</h3>
 * <pre>{@code
 * public class DashboardWindow extends Window {
 *     private final DashboardService service = new DashboardService();
 *
 *     public void loadDashboard() {
 *         setTitle("Dashboard — " + service.getStatus());
 *         loadUrl(service.getDashboardUrl());
 *     }
 * }
 *
 * public class DashboardApp extends Application<DashboardWindow> {
 *
 *     @Override
 *     public void start(DashboardWindow window) throws Exception {
 *         window.initWebView(true);
 *         window.loadDashboard();  // custom method on DashboardWindow
 *         window.show();
 *     }
 *
 *     public static void main(String[] args) {
 *         launch(args);
 *     }
 * }
 * }</pre>
 *
 * @param <W> the window type — defaults to {@link Window} if not specified
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class Application<W extends Window> {

    /**
     * Creates a new Application instance. Subclasses must provide a no-arg constructor.
     */
    protected Application() {}

    /**
     * The host services instance for this application. Lazily initialized
     * on first call to {@link #getHostServices()}.
     */
    private volatile HostServices hostServices;

    /**
     * The application-level arguments passed to {@link #launch(Class, String...)}.
     */
    private static volatile String[] launchArgs;

    /**
     * Called before {@link #start(Window)} on the <strong>Jux-Launcher</strong>
     * thread — a separate thread from the UI thread.
     *
     * <p>Override this method to perform initialization that does not
     * require the UI toolkit (e.g., loading configuration, initializing
     * databases, prefetching network resources). Because this method runs
     * on a background thread, blocking I/O is safe and will not freeze
     * the UI.</p>
     *
     * <p><strong>Threading contract:</strong> This method is called on the
     * {@code Jux-Launcher} thread, never on the UI thread. Do not call
     * any UI methods (such as {@link com.xss.it.jux.core.Platform#runLater(Runnable)})
     * from this method — the toolkit is not yet initialized at this point.
     * {@link #getHostServices()} is safe to call here.</p>
     *
     * <p>The default implementation does nothing.</p>
     *
     * @throws Exception if initialization fails — this will abort the launch
     */
    public void init() throws Exception {
        // default: no-op
    }

    /**
     * The main entry point for the application. Called on the main (UI) thread
     * with the primary window after the toolkit has been initialized and
     * {@link #init()} has completed.
     *
     * <p>Implementations should configure the window (title, size, webview)
     * and show it. The window type matches the type parameter {@code W} —
     * if a custom {@link Window} subclass is specified, it is received here
     * with full access to custom methods.</p>
     *
     * @param window the primary window, typed as {@code W}
     * @throws Exception if startup fails
     */
    public abstract void start(W window) throws Exception;

    /**
     * Called when the application is shutting down. Override this method
     * to release resources, save state, etc.
     *
     * <p>The default implementation does nothing.</p>
     *
     * @throws Exception if cleanup fails
     */
    public void stop() throws Exception {
        // default: no-op
    }

    /**
     * Returns the arguments passed to {@link #launch(String...)}.
     *
     * @return the launch arguments, or an empty array if none
     */
    public static String[] getArgs() {
        String[] args = launchArgs;
        return args != null ? args.clone() : new String[0];
    }

    /**
     * Returns the host services for this application.
     *
     * <p>Host services provide access to the underlying host environment,
     * including the ability to open URIs in the default browser, resolve
     * relative URIs, and query the application's code base and document
     * base locations — modeled after JavaFX's {@code HostServices}.</p>
     *
     * <p>This method may be called from {@link #init()}, {@link #start(Window)},
     * or at any point during the application's lifecycle. The {@code HostServices}
     * instance is created lazily on the first call and cached for subsequent calls.</p>
     *
     * <h3>Example</h3>
     * <pre>{@code
     * @Override
     * public void start(Window window) throws Exception {
     *     HostServices host = getHostServices();
     *     host.showDocument("https://example.com");
     *
     *     String docBase = host.getDocumentBase();
     *     String asset = host.resolveURI(docBase, "assets/style.css");
     * }
     * }</pre>
     *
     * @return the host services instance, never {@code null}
     */
    @SuppressWarnings("unchecked")
    public final HostServices getHostServices() {
        HostServices hs = hostServices;
        if (hs == null) {
            synchronized (this) {
                hs = hostServices;
                if (hs == null) {
                    hs = new HostServices((Class<? extends Application<?>>) getClass());
                    hostServices = hs;
                }
            }
        }
        return hs;
    }

    /**
     * Launches the Jux UI application.
     *
     * <p>The application class is automatically determined from the calling
     * class using {@link StackWalker}. This method must be called from a
     * concrete subclass of {@code Application} — typically from {@code main()}.</p>
     *
     * <h3>Example</h3>
     * <pre>{@code
     * public class MyApp extends Application<Window> {
     *
     *     @Override
     *     public void start(Window window) throws Exception {
     *         window.setTitle("Hello");
     *         window.show();
     *     }
     *
     *     public static void main(String[] args) {
     *         launch(args);  // auto-detects MyApp.class
     *     }
     * }
     * }</pre>
     *
     * @param args the command-line arguments
     * @throws RuntimeException if launching fails or the caller is not an Application subclass
     * @see #launch(Class, String...)
     */
    public static void launch(String... args) {
        // Use StackWalker to resolve the calling class — same technique as JavaFX.
        Class<?> caller = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE)
                .getCallerClass();

        if (!Application.class.isAssignableFrom(caller)) {
            throw new RuntimeException(
                    "launch() must be called from a subclass of Application. " +
                    "Caller was: " + caller.getName()
            );
        }

        @SuppressWarnings("unchecked")
        Class<? extends Application<?>> appClass = (Class<? extends Application<?>>) caller;
        launch(appClass, args);
    }

    /**
     * Launches the Jux UI application with an explicit application class.
     *
     * <p>This method performs the following steps:</p>
     * <ol>
     *   <li>Loads the native library via {@link NativeLibraryLoader}</li>
     *   <li>Instantiates the application class via reflection</li>
     *   <li>Calls {@link #init()} on the <strong>Jux-Launcher</strong> thread
     *       (a separate thread from the UI thread), blocking the main thread
     *       until {@code init()} completes — this mirrors JavaFX's behavior
     *       where {@code init()} runs on the launcher thread so that
     *       blocking I/O (database setup, config loading, HTTP prefetch)
     *       does not freeze the native event loop</li>
     *   <li>Resolves the window type {@code W} from the generic superclass
     *       and creates the primary window — if {@code W} is a custom subclass,
     *       it is instantiated via its no-arg constructor and the native handle
     *       is injected via {@link Window#initHandle(WindowHandle)}</li>
     *   <li>Creates the native app handle and event loop proxy</li>
     *   <li>Sets up the UI thread executor on {@link com.xss.it.jux.core.Platform}</li>
     *   <li>Registers the IPC upcall handler</li>
     *   <li>Calls {@link #start(Window)} on the main (UI) thread</li>
     *   <li>Runs the native event loop (this call never returns)</li>
     * </ol>
     *
     * @param appClass the application class to launch
     * @param args     the command-line arguments
     * @throws RuntimeException if launching fails
     */
    @SuppressWarnings({"restricted", "unchecked"})
    public static void launch(Class<? extends Application<?>> appClass, String... args) {
        launchArgs = args;

        // 1. Ensure the native library is loaded
        try {
            NativeLibraryLoader.ensureLoaded();
        } catch (Throwable t) {
            throw new RuntimeException("Failed to load native library", t);
        }

        // 2. Instantiate the application class
        Application<? extends Window> app;
        try {
            app = appClass.getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            throw new RuntimeException("Failed to instantiate application class: " + appClass.getName(), e);
        }

        // 3. Call init() on the Jux-Launcher thread — NOT the UI thread.
        //    Like JavaFX, init() runs on a separate thread so that blocking
        //    operations (database init, file I/O, network prefetch) do not
        //    stall the OS main thread. The main thread waits for init() to
        //    complete before proceeding with native UI setup.
        CountDownLatch initLatch = new CountDownLatch(1);
        AtomicReference<Throwable> initError = new AtomicReference<>();

        Thread launcherThread = new Thread(() -> {
            try {
                app.init();
            } catch (Throwable t) {
                initError.set(t);
            } finally {
                initLatch.countDown();
            }
        }, "Jux-Launcher");
        launcherThread.setDaemon(false);
        launcherThread.start();

        try {
            initLatch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Main thread interrupted while waiting for Application.init()", e);
        }

        Throwable initFailure = initError.get();
        if (initFailure != null) {
            throw new RuntimeException("Application.init() failed", initFailure);
        }

        // 4. Create native app on the main thread
        MemorySegment appSegment = JuxLib.jux_app_create();
        MemorySegment proxySegment = JuxLib.jux_app_get_proxy(appSegment);
        AppHandle appHandle = new AppHandle(appSegment.address(), proxySegment.address());

        // 5. Create primary window on the main thread (before event loop starts)
        //    Resolve the window type W from the generic superclass and create it.
        //    If W is a custom subclass, instantiate via no-arg constructor and
        //    inject the native handle. If W is plain Window (or raw type), use
        //    the direct handle constructor.
        //
        //    NOTE: AppHandleHolder is set AFTER the primary window is created.
        //    This ensures that `new Window()` inside createTypedWindow does NOT
        //    auto-create a secondary native window — the primary window's handle
        //    is injected explicitly by the framework.
        MemorySegment winSegment = JuxLib.jux_window_create(appHandle.segment());
        WindowHandle winHandle = WindowHandle.fromSegment(winSegment);
        Window primaryWindow = createTypedWindow(appClass, winHandle);

        // 5b. Store the app handle so Dialog, Window, and other framework
        // components can create native windows at runtime without a direct
        // reference. Must be set AFTER primary window creation (see above).
        AppHandleHolder.set(appHandle);

        // 6. Set up Platform UI thread executor
        Thread uiThread = Thread.currentThread();
        com.xss.it.jux.core.Platform.setUiThreadExecutor(
            runnable -> {
                long runnableId = RunnableStore.store(runnable);
                try {
                    MemorySegment cbStub = RunnableStore.getCallbackStub();
                    MemorySegment ctxSeg = MemorySegment.ofAddress(runnableId);
                    JuxLib.jux_run_on_main_thread(proxySegment, cbStub, ctxSeg);
                } catch (Exception e) {
                    Runnable r = RunnableStore.take(runnableId);
                    if (r != null) r.run();
                }
            },
            uiThread
        );

        // 7. Register IPC upcall handler
        MemorySegment ipcStub = UpcallRegistry.createIpcUpcallStub();
        JuxLib.jux_ipc_set_handler(ipcStub, MemorySegment.NULL);

        // 7b. Register global menu event handler — dispatches native menu
        //     item clicks to Java-side Menu handlers via the static registry.
        MemorySegment menuStub = UpcallRegistry.createMenuEventUpcallStub();
        JuxLib.jux_menu_set_event_handler(MemorySegment.NULL, menuStub, MemorySegment.NULL);

        // 7c. Register global tray click handler — dispatches native tray
        //     icon clicks to Java-side TrayIcon.onAction handlers.
        MemorySegment trayStub = UpcallRegistry.createTrayClickUpcallStub();
        JuxLib.jux_tray_set_click_handler(trayStub, MemorySegment.NULL);

        // 8. Register internal IPC commands
        CommandDispatcher.register(Signals.DOM_READ_RESULT, msg -> {
            String id = msg.get("id", String.class);
            String result = msg.get("result", String.class);
            DomFactory.deliverReadResult(id, result);
            return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
        });

        // Snap overlay cursor: JS reads CSS `cursor` on hover and sends the
        // mapped cursor ID so the native overlay HWND shows the correct cursor.
        CommandDispatcher.register("__jux_set_snap_cursor", msg -> {
            int cursorId = msg.get("cursor", Integer.class);
            JuxLib.jux_chrome_set_snap_cursor(cursorId);
            return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
        });

        // DOM event bridge: JS fires events → IPC → Java dispatch
        CommandDispatcher.register(Signals.DOM_EVENT, msg -> {
            String listenerId = msg.get("listenerId", String.class);
            String eventData = msg.get("event", String.class);
            DomFactory.dispatchEventFromJson(listenerId, eventData);
            return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
        });

        // I18n: JS requests locale change → Java reloads bundle → pushes to all windows
        CommandDispatcher.register(Signals.I18N_SET_LOCALE, msg -> {
            String localeTag = msg.get("locale", String.class);
            I18n i18n = I18n.getInstanceOrNull();
            if (i18n != null && localeTag != null && !localeTag.isBlank()) {
                Locale newLocale = Locale.forLanguageTag(localeTag);
                // Reject if the tag couldn't be parsed into a meaningful locale
                if (!newLocale.getLanguage().isEmpty()) {
                    i18n.setLocale(newLocale);
                }
            }
            return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
        });

        // Network interception: JS wraps fetch/XHR → IPC → Java interceptor chain → decision
        CommandDispatcher.register(Signals.NET_INTERCEPT, msg -> {
            String proceedJson = Json.object().add("action", "proceed").toString();

            String url = msg.get("url", String.class);
            String method = msg.get("method", String.class);
            if (url == null || url.isBlank()) {
                return IpcResponse.Ok.raw(proceedJson);
            }
            if (method == null || method.isBlank()) {
                method = "GET";
            }
            String resourceType = msg.get("resourceType", String.class);

            long windowId = CommandDispatcher.currentWindowId();
            com.xss.it.jux.ui.BaseWindow win = com.xss.it.jux.ui.WindowRegistry.get(windowId);
            if (win == null) {
                return IpcResponse.Ok.raw(proceedJson);
            }

            URI uri;
            try {
                uri = URI.create(url);
            } catch (IllegalArgumentException _) {
                return IpcResponse.Ok.raw(proceedJson);
            }

            try {
                var chain = (NetworkInterceptorChainImpl) win.getNetworkInterceptorChain();
                var req = new InterceptedRequestImpl(
                        uri, method,
                        new LinkedHashMap<>(), null,
                        false, true, resourceType != null ? resourceType : "fetch");

                RequestDecision decision = chain.processRequest(req);

                return switch (decision) {
                    case RequestDecision.Block _ ->
                        IpcResponse.Ok.raw(Json.object().add("action", "block").toString());
                    case RequestDecision.Redirect r ->
                        IpcResponse.Ok.raw(Json.object()
                                .add("action", "redirect")
                                .add("url", r.targetUri().toString())
                                .toString());
                    case RequestDecision.MockResponse m ->
                        IpcResponse.Ok.raw(Json.object()
                                .add("action", "mock")
                                .add("status", m.statusCode())
                                .add("mime", m.mimeType())
                                .add("body", new String(m.body(), StandardCharsets.UTF_8))
                                .toString());
                    case RequestDecision.Proceed _ ->
                        IpcResponse.Ok.raw(proceedJson);
                };
            } catch (Exception _) {
                // Interceptor threw — let the request through
                return IpcResponse.Ok.raw(proceedJson);
            }
        });

        // I18n: listen for locale changes (from Java or JS) and broadcast to all windows
        I18n i18n = I18n.getInstanceOrNull();
        if (i18n != null) {
            i18n.localeProperty().addListener((_, _, _) -> {
                for (com.xss.it.jux.ui.BaseWindow win : com.xss.it.jux.ui.WindowRegistry.allIncludingDialogs()) {
                    win.pushI18nUpdate();
                }
            });
        }

        // 9. Register run-event callback (native → Java event bridge)
        // Multi-window: events are routed by window_id via WindowRegistry
        com.xss.it.jux.ui.WindowRegistry.setPrimary(primaryWindow);
        MemorySegment eventCallbackStub = createRunEventUpcallStub();
        JuxLib.jux_set_run_event_callback(eventCallbackStub, MemorySegment.NULL);

        // 10. Mark as initialized
        Platform.markInitialized();
        Platform.setExitHandler(() -> {
            // This handler runs on a VIRTUAL THREAD (from the native event
            // callback), NOT on the main event loop thread. All cleanup must
            // be safe to execute off the main thread.
            //
            // We must NOT call System.exit(0) here — the main thread is
            // blocked in jux_run_loop() (native code) and System.exit cannot
            // cleanly terminate a thread stuck in a native call, causing the
            // window to freeze. Instead, we:
            //   1. Clean up all Java-side resources
            //   2. Send CloseWindow(null) to the Rust event loop
            //   3. Let Rust set ControlFlow::Exit → tao calls
            //      std::process::exit(0) from the main thread

            // 0. Clear native HWND ownership for ALL dialogs BEFORE any
            //    destruction. On Windows, HWND ownership causes the OS to
            //    cascade WM_DESTROY to owned windows on the owner's thread.
            //    Since dialog WebView2 instances live on the dialog's own
            //    thread, receiving a destroy message on the wrong thread
            //    causes a use-after-free crash in WebView2.
            for (com.xss.it.jux.ui.BaseWindow d : com.xss.it.jux.ui.WindowRegistry.allDialogs()) {
                if (d.isAlive()) {
                    try {
                        java.lang.foreign.MemorySegment seg =
                                com.xss.it.jux.ui.handle.WindowAccessor.getNativeSegment(d);
                        if (seg != null) {
                            JuxLib.jux_window_set_owner(seg, java.lang.foreign.MemorySegment.NULL);
                        }
                    } catch (Exception _) { }
                }
            }
            // 1. Dismiss and dispose all open dialogs
            for (com.xss.it.jux.ui.BaseWindow d : com.xss.it.jux.ui.WindowRegistry.allDialogs()) {
                try { d.close(); } catch (Exception _) { }
                try { d.dispose(); } catch (Exception _) { }
            }
            // 2. Close and dispose all secondary windows
            com.xss.it.jux.ui.BaseWindow primary = com.xss.it.jux.ui.WindowRegistry.getPrimary();
            for (com.xss.it.jux.ui.BaseWindow w : com.xss.it.jux.ui.WindowRegistry.all()) {
                if (w != primary) {
                    try { w.close(); } catch (Exception _) { }
                    try { w.dispose(); } catch (Exception _) { }
                }
            }
            // 3. Release primary window handles — Rust will free the native
            //    resources when the main event loop processes CloseWindow(null).
            //    We must NOT call jux_window_destroy from this thread while
            //    the main event loop is still running — that causes a crash.
            if (primary != null) {
                primary.releaseWebViewHandle();
                primary.releaseWindowHandle();
                primary.dispose();
            }
            // 4. Prevent lazy window creation during stop() — clear the
            //    app handle so Window.ensureAlive() won't try to create
            //    new native windows while Rust is shutting down.
            AppHandleHolder.clear();
            // 4b. app.stop() — user cleanup BEFORE the process terminates.
            //     Must run before CloseWindow(null) because Rust may call
            //     std::process::exit immediately after processing it.
            try { app.stop(); } catch (Exception _) { }
            // 5. Send CloseWindow(null) to the main event loop. Rust:
            //    a) Tells secondary window threads to clean up
            //    b) Waits briefly for them to finish
            //    c) Clears all registrations
            //    d) Sets ControlFlow::Exit → tao calls std::process::exit(0)
            //       from the main thread, terminating the process cleanly.
            try {
                JuxLib.jux_window_close_async(java.lang.foreign.MemorySegment.NULL);
            } catch (Exception _) {
                // Last resort: Rust won't exit the loop, force terminate.
                // Safe here because all Java cleanup has already completed.
                System.exit(1);
            }
            appHandle.close();
        });

        // 11. Call start(window) on the MAIN THREAD — BEFORE event loop starts
        // This is the proven pattern: user configures window, loads content,
        // registers IPC commands. Window stays hidden until content is ready.
        try {
            // Safe cast — primaryWindow is the exact type W that app.start() expects
            ((Application<Window>) app).start(primaryWindow);
        } catch (Exception e) {
            throw new RuntimeException("Application.start() failed", e);
        }

        // 12. Run the native event loop — BLOCKS FOREVER
        // The event loop processes window events, resize, IPC, and fires the
        // Ready event (tag 0) which triggers window visibility via __jux_ready IPC.
        // Window shows when webview content finishes loading (no white flash).
        JuxLib.jux_run_loop(appHandle.segment());
    }

    /**
     * Resolves the window type {@code W} from the application's generic superclass
     * and creates an instance of it with the given native handle.
     *
     * <p>If {@code W} is a custom {@link Window} subclass, it is instantiated via
     * its no-arg constructor and the native handle is injected via
     * {@link Window#initHandle(WindowHandle)}. If {@code W} is plain {@link Window}
     * (or the application uses a raw type), the handle constructor is used directly.</p>
     *
     * @param appClass  the application class to inspect for the generic type parameter
     * @param winHandle the native window handle to inject
     * @return the created window instance
     * @throws RuntimeException if the window class cannot be instantiated
     */
    private static Window createTypedWindow(Class<? extends Application<?>> appClass, WindowHandle winHandle) {
        Class<? extends Window> windowClass = resolveWindowType(appClass);

        // Instantiate via no-arg constructor, then inject the native handle.
        // This works for both plain Window and custom subclasses.
        try {
            Window window = windowClass.getDeclaredConstructor().newInstance();
            WindowInitializer.initHandle(window, winHandle);
            return window;
        } catch (NoSuchMethodException e) {
            throw new RuntimeException(
                    "Custom Window subclass " + windowClass.getName() +
                    " must have a public no-arg constructor", e
            );
        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to instantiate custom Window subclass: " + windowClass.getName(), e
            );
        }
    }

    /**
     * Resolves the window type {@code W} from the application class's generic
     * superclass declaration.
     *
     * <p>Walks up the class hierarchy looking for the parameterized
     * {@code Application<W>} declaration. If found and {@code W} is a concrete
     * class, returns it. Otherwise, returns {@link Window} as the default.</p>
     *
     * @param appClass the application class to inspect
     * @return the resolved window class, never {@code null}
     */
    @SuppressWarnings("unchecked")
    private static Class<? extends Window> resolveWindowType(Class<? extends Application<?>> appClass) {
        // Walk the class hierarchy to find the Application<W> parameterization
        Class<?> current = appClass;
        while (current != null && current != Object.class) {
            Type genericSuper = current.getGenericSuperclass();
            if (genericSuper instanceof ParameterizedType pt) {
                Type rawType = pt.getRawType();
                if (rawType == Application.class) {
                    Type windowArg = pt.getActualTypeArguments()[0];
                    if (windowArg instanceof Class<?> wc && Window.class.isAssignableFrom(wc)) {
                        return (Class<? extends Window>) wc;
                    }
                    // W is a type variable or wildcard — fall back to Window
                    return Window.class;
                }
            }
            current = current.getSuperclass();
        }
        // Raw type or could not resolve — default to Window
        return Window.class;
    }
    // ── Native Event Callback ────────────────────────────────────

    /** Shared virtual thread executor for native event callbacks. */
    private static final java.util.concurrent.ExecutorService EVENT_EXECUTOR =
            java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor();

    /**
     * Native run-event callback invoked by the event loop for each native
     * window event. Routes the event to the correct window via
     * {@link com.xss.it.jux.ui.WindowRegistry}.
     *
     * <p>This method must match the C callback signature (multi-window ABI v2):
     * {@code void(uint64_t window_id, uint32_t event_tag, const char* payload, void* ctx)}</p>
     *
     * @param windowId   the native window pointer address (0 for global events)
     * @param eventTag   the native event tag (0=Ready, 1=CloseRequested, etc.)
     * @param payloadSeg the native string pointer for the payload
     * @param ctx        the context pointer (unused)
     */
    @SuppressWarnings({"unused", "restricted"})
    static void runEventCallback(long windowId, int eventTag, MemorySegment payloadSeg, MemorySegment ctx) {
        com.xss.it.jux.ui.BaseWindow window = com.xss.it.jux.ui.WindowRegistry.get(windowId);
        if (window == null) {
            return;
        }
        // Copy the native string now — the pointer is only valid during this upcall
        String payload = null;
        if (payloadSeg != null && !payloadSeg.equals(MemorySegment.NULL)) {
            payload = NativeArena.copyString(payloadSeg);
        }

        // Dispatch to a virtual thread so we never block the native event loop.
        final String eventPayload = payload;
        EVENT_EXECUTOR.execute(() -> window.fireNativeEvent(eventTag, eventPayload));
    }

    /**
     * Creates and registers the run-event upcall stub.
     *
     * <p>The stub signature matches (multi-window ABI v2):
     * {@code void(uint64_t window_id, uint32_t event_tag, MemorySegment payload, MemorySegment ctx)}</p>
     *
     * @return the upcall stub memory segment
     */
    @SuppressWarnings("restricted")
    private static MemorySegment createRunEventUpcallStub() {
        try {
            MethodHandle mh = MethodHandles.lookup().findStatic(
                    Application.class, "runEventCallback",
                    MethodType.methodType(void.class, long.class, int.class, MemorySegment.class, MemorySegment.class)
            );
            FunctionDescriptor fd = FunctionDescriptor.ofVoid(
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS
            );
            return UpcallRegistry.registerMisc(mh, fd);
        } catch (NoSuchMethodException | IllegalAccessException e) {
            throw new RuntimeException("Failed to create run-event upcall stub", e);
        }
    }

    /**
     * Thread-safe store for runnables that need to be posted to the native
     * event loop and executed on the main thread.
     */
    static final class RunnableStore {
        private static final ConcurrentHashMap<Long, Runnable> store =
            new ConcurrentHashMap<>();
        private static final AtomicLong counter =
            new AtomicLong();

        /** Cached upcall stub for the native callback. Created once, lives forever. */
        private static volatile MemorySegment callbackStub;

        /**
         * Stores a runnable and returns a unique ID.
         *
         * @param r the runnable
         * @return the unique ID
         */
        static long store(Runnable r) {
            long id = counter.incrementAndGet();
            store.put(id, r);
            return id;
        }

        /**
         * Retrieves and removes a runnable by its ID.
         *
         * @param id the runnable ID
         * @return the runnable, or {@code null} if not found
         */
        static Runnable take(long id) {
            return store.remove(id);
        }

        /**
         * The native callback function — invoked by the event loop with the
         * runnable ID encoded in the ctx pointer.
         *
         * @param ctx the context pointer containing the runnable ID
         */
        @SuppressWarnings("unused")
        static void nativeCallback(MemorySegment ctx) {
            long id = ctx.address();
            Runnable r = take(id);
            if (r != null) {
                try {
                    r.run();
                } catch (Exception e) {
                    throw new RuntimeException("Runnable on main thread failed", e);
                }
            }
        }

        /**
         * Returns a Panama upcall stub for the native callback.
         * Created once and cached — safe for the process lifetime.
         *
         * @return the upcall stub MemorySegment
         */
        @SuppressWarnings("restricted")
        static MemorySegment getCallbackStub() {
            if (callbackStub == null) {
                synchronized (RunnableStore.class) {
                    if (callbackStub == null) {
                        try {
                            MethodHandle mh = MethodHandles.lookup().findStatic(
                                RunnableStore.class, "nativeCallback",
                                MethodType.methodType(void.class, MemorySegment.class)
                            );
                            FunctionDescriptor fd = FunctionDescriptor.ofVoid(ValueLayout.ADDRESS);
                            callbackStub = Linker.nativeLinker().upcallStub(mh, fd, Arena.global());
                        } catch (Exception e) {
                            throw new RuntimeException("Failed to create RunnableStore callback stub", e);
                        }
                    }
                }
            }
            return callbackStub;
        }
    }
}
