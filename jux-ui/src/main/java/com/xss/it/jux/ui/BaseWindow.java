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

package com.xss.it.jux.ui;

import com.xss.it.jux.dom.DomFactory;
import com.xss.it.jux.net.NetworkInterceptorChainImpl;
import com.xss.it.jux.ui.ffi.JuxLib;
import com.xss.it.jux.ui.handle.WebViewHandle;
import com.xss.it.jux.ui.handle.WindowAccessor;
import com.xss.it.jux.ui.handle.WindowHandle;
import com.xss.it.jux.ui.handle.WindowInitializer;
import com.xss.it.jux.ui.ipc.CommandDispatcher;
import com.xss.it.jux.ui.ipc.MessageDispatcher;
import xss.it.jux.ui.ipc.CommandHandler;
import xss.it.jux.ui.ipc.MessageHandler;
import xss.it.jux.ui.ipc.MessageRegistration;
import xss.it.jux.ui.ipc.TypeReference;
import xss.it.jux.ui.ipc.TypedMessageHandler;
import com.xss.it.jux.ui.js.JsLiteral;
import com.xss.it.jux.ui.js.JsonConverter;
import xss.it.jux.base.collections.JuxCollections;
import xss.it.jux.base.collections.ListChangeListener;
import xss.it.jux.base.collections.ObservableList;
import xss.it.jux.base.property.BooleanProperty;
import xss.it.jux.base.property.DoubleProperty;
import xss.it.jux.base.property.ReadOnlyBooleanProperty;
import xss.it.jux.base.property.ReadOnlyBooleanWrapper;
import xss.it.jux.base.property.ReadOnlyObjectProperty;
import xss.it.jux.base.property.ReadOnlyObjectWrapper;
import xss.it.jux.base.property.SimpleBooleanProperty;
import xss.it.jux.base.property.SimpleDoubleProperty;
import xss.it.jux.base.property.SimpleStringProperty;
import xss.it.jux.base.property.StringProperty;
import com.xss.it.jux.core.Platform;
import xss.it.jux.core.exception.JuxHandleException;
import xss.it.jux.core.i18n.I18n;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.event.EventType;
import xss.it.jux.net.NetworkInterceptorChain;
import xss.it.jux.ui.gui.HitSpot;
import xss.it.jux.ui.gui.HitTestRegion;
import xss.it.jux.ui.gui.Image;
import xss.it.jux.ui.gui.misc.Signals;
import xss.it.jux.ui.ipc.IpcResponse;
import com.xss.it.jux.ui.ipc.UpcallRegistry;
import xss.it.jux.dom.DomRect;
import xss.it.jux.ui.gui.WindowEventHandler;
import xss.it.jux.ui.gui.events.WindowEvent;

import java.io.IOException;
import java.io.InputStream;
import java.lang.foreign.MemorySegment;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.jar.JarFile;

/**
 * Abstract base class for all native window types in the Jux toolkit.
 *
 * <p>{@code BaseWindow} provides the core infrastructure shared by both
 * {@link xss.it.jux.ui.gui.Window Window} and
 * {@link xss.it.jux.ui.dialog.Dialog Dialog}: native handle management,
 * observable properties, webview initialization, content loading, IPC
 * messaging, event handling, and lifecycle management.</p>
 *
 * <p>This class lives in a non-exported package ({@code com.xss.it.jux.ui})
 * so its public methods are only accessible to module-internal code and
 * to public subclasses in exported packages. Application code interacts
 * with the concrete subclasses, never with {@code BaseWindow} directly.</p>
 *
 * <h3>Subclass hooks</h3>
 * <p>Subclasses can override the following protected hooks to customize
 * behavior:</p>
 * <ul>
 *   <li>{@link #onNativeEvent(int, String)} — called for native event tags
 *       that BaseWindow does not handle (e.g., state changes)</li>
 *   <li>{@link #onReady()} — called after document initialization on the
 *       Ready event, before {@code DOCUMENT_READY} fires</li>
 *   <li>{@link #requestClose()} — called when the window should close;
 *       default behavior is to call {@link #close()}</li>
 * </ul>
 *
 * <h3>Thread safety</h3>
 * <p>Property setters that modify the native window must be called on the
 * UI thread. Use {@link xss.it.jux.ui.Platform#runLater(Runnable)} or
 * {@link xss.it.jux.ui.Platform#runAndWait(Runnable)} to schedule work
 * from background threads.</p>
 *
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 */
public abstract class BaseWindow implements AutoCloseable {

    // Register the internal accessor so framework components in non-exported
    // packages (dialogs, menus) can obtain the native segment without a
    // public method on the subclass.
    static {
        WindowAccessor.setAccessor(BaseWindow::nativeWindowSegment);
        WindowAccessor.setHitTestAccessor(BaseWindow::hitTest);
        WindowAccessor.setMessageDispatcherAccessor(BaseWindow::messageDispatcher);
        WindowInitializer.setInitializer(BaseWindow::initHandle);
    }

    // ── Handles (private, never exposed) ────────────────────────

    /** The native window handle. Set by the constructor or by {@link #initHandle(WindowHandle)}. */
    private WindowHandle windowHandle;

    /** The native webview handle. Created lazily when the webview is initialized. */
    private volatile WebViewHandle webViewHandle;

    /**
     * Saved window pointer for registry unregistration after {@link #releaseWindowHandle()}.
     * When a subclass releases the handle (letting Rust free the memory), we still need the
     * original pointer value to unregister from {@link WindowRegistry} and
     * {@link com.xss.it.jux.ui.ipc.CommandDispatcher CommandDispatcher}.
     */
    private volatile long savedWindowPtr;

    /**
     * Saved webview pointer for registry unregistration after {@link #releaseWebViewHandle()}.
     */
    private volatile long savedWebViewPtr;

    /** The directory where web resources were extracted. Set by {@link #loadResources}. */
    private volatile Path resourceDir;

    /**
     * Per-window message dispatcher for fire-and-forget bidirectional messaging.
     * Manages channel-to-handler mappings and dispatches incoming messages from
     * JavaScript to registered handlers on virtual threads.
     */
    private final MessageDispatcher messageDispatcher = new MessageDispatcher();

    // ── Custom Chrome ────────────────────────────────────────────

    /** Whether custom chrome (borderless titlebar) is enabled. */
    private SimpleBooleanProperty customChrome;

    /**
     * The hit-test regions for custom chrome, evaluated on every
     * {@code WM_NCHITTEST}. Volatile snapshot — written by the app thread,
     * read by the native message thread.
     */
    private volatile List<HitTestRegion> hitTestRegions = List.of();

    /**
     * The title bar height in logical pixels. Used as a fallback when no
     * explicit hit-test region matches the point.
     */
    private volatile double titleBarHeight = 40.0;

    /** The upcall stub for the hit-test callback (kept alive for the process). */
    private volatile MemorySegment hitTestStub;

    /** The hit-test registration ID, or {@code 0} if no hit-test is registered. */
    private volatile long hitTestId;

    /** Guard to ensure {@link #close()} body executes at most once. */
    private final AtomicBoolean closeGuard = new AtomicBoolean(false);

    /** Virtual thread that polls chrome button positions from the DOM. */
    private volatile Thread chromePollingThread;

    /** User-defined hit-test spots for custom chrome buttons. */
    private final CopyOnWriteArrayList<HitSpot> hitSpots = new CopyOnWriteArrayList<>();

    /**
     * The DOM event bridge JavaScript, loaded once from the classpath resource
     * {@code dom-event-bridge.js} packaged alongside the Window class.
     *
     * <p>Defines {@code __jux_dom_on(listenerId, selector, eventType, capture)} which registers
     * a native DOM event listener and sends serialized event data back to Java via IPC, and
     * {@code __jux_dom_off(listenerId)} which removes a previously registered listener.
     * Injected into the webview during {@link #initDocument()}.</p>
     */
    private static final String DOM_EVENT_BRIDGE_JS = loadResource("/xss/it/jux/ui/dom-event-bridge.js");

    /**
     * The message bridge JavaScript, loaded once from the classpath resource
     * {@code message-bridge.js} packaged alongside the Window class.
     *
     * <p>Augments the existing {@code window.__jux} object with bidirectional
     * messaging methods: {@code __jux.send(channel, data)},
     * {@code __jux.on(channel, callback)}, {@code __jux.once(channel, callback)},
     * and the internal {@code __jux._dispatchMessage(channel, data)}.
     * Injected into the webview during {@link #initDocument()}.</p>
     */
    private static final String MESSAGE_BRIDGE_JS = loadResource("/xss/it/jux/ui/message-bridge.js");

    /**
     * The hit-test bridge JavaScript, loaded once from the classpath resource
     * {@code hit-test-bridge.js} packaged alongside the Window class.
     *
     * <p>Scans the DOM for elements annotated with {@code data-jux-hit} and
     * reports their bounding rectangles to Java via the {@code __jux_hit_regions}
     * message channel. The Java side converts these into {@link HitTestRegion}
     * instances for the native WM_NCHITTEST callback.</p>
     *
     * <p>Injected into the webview during {@link #initDocument()}.</p>
     */
    protected static final String HIT_TEST_BRIDGE_JS = loadResource("/xss/it/jux/ui/hit-test-bridge.js");

    /**
     * The i18n bridge JavaScript, loaded once from the classpath resource
     * {@code i18n-bridge.js} packaged alongside the Window class.
     *
     * <p>Augments {@code window.__jux} with {@code __jux.i18n.get(key)},
     * {@code __jux.i18n.setLocale(locale)}, and {@code __jux.i18n.getLocale()}.
     * Listens for {@code __jux_i18n_update} messages from Java and auto-updates
     * all DOM elements with {@code data-i18n} markers.</p>
     *
     * <p>Injected into the webview during {@link #initDocument()} when i18n
     * is configured.</p>
     */
    private static final String I18N_BRIDGE_JS = loadResource("/xss/it/jux/ui/i18n-bridge.js");

    /**
     * The network intercept bridge JavaScript, loaded once from the classpath
     * resource {@code net-intercept-bridge.js} packaged alongside the Window class.
     *
     * <p>Wraps {@code window.fetch()} and {@code XMLHttpRequest} to route every
     * outgoing request through Java's {@code NetworkInterceptorChain} via IPC.
     * Injected into the webview during {@link #initDocument()}.</p>
     */
    private static final String NET_INTERCEPT_BRIDGE_JS = loadResource("/xss/it/jux/ui/net-intercept-bridge.js");

    // ── Properties ──────────────────────────────────────────────

    /** The window title property. */
    private SimpleStringProperty title;

    /** The window width property. */
    private SimpleDoubleProperty width;

    /** The window height property. */
    private SimpleDoubleProperty height;

    /** The window X position property. */
    private SimpleDoubleProperty x;

    /** The window Y position property. */
    private SimpleDoubleProperty y;

    /** The minimum width property. */
    private SimpleDoubleProperty minWidth;

    /** The minimum height property. */
    private SimpleDoubleProperty minHeight;

    /** Whether the window is resizable. */
    private SimpleBooleanProperty resizable;

    /** Whether the window can be minimized. */
    private SimpleBooleanProperty minimizable;

    /** Whether the window can be maximized. */
    private SimpleBooleanProperty maximizable;

    /** Whether the window has OS decorations. */
    private SimpleBooleanProperty decorated;

    /** Whether the window is always on top. */
    private SimpleBooleanProperty alwaysOnTop;

    /** Whether the window is visible. */
    private SimpleBooleanProperty visible;

    /** Whether DevTools are enabled. */
    private SimpleBooleanProperty devToolsEnabled;

    /** Whether the WebView2 status bar (resize overlay) is shown. */
    private SimpleBooleanProperty statusBarEnabled;

    /** The document property (read-only to external code). */
    private ReadOnlyObjectWrapper<Document> document;

    /** The window icon list. */
    private ObservableList<Image> icons;

    /** Whether the window currently has input focus (read-only). */
    private ReadOnlyBooleanWrapper focused;

    /**
     * Whether the window is currently showing (visible on screen).
     * Distinct from the {@code visible} property which represents the
     * <em>desired</em> state and may be buffered before the event loop starts.
     * This property reflects the <em>actual</em> visibility state.
     */
    private ReadOnlyBooleanWrapper showing;

    // ── Network ──────────────────────────────────────────────────

    /** The network interceptor chain for this window's webview traffic. */
    private final NetworkInterceptorChain networkChain = new NetworkInterceptorChainImpl();

    // ── Event Handlers ──────────────────────────────────────────

    /** Registered window event handlers, keyed by event type. */
    private final CopyOnWriteArrayList<EventHandlerEntry> eventHandlers = new CopyOnWriteArrayList<>();

    /** Handler called when the window is about to close. */
    private volatile Runnable onCloseRequest;

    // ── Event Loop State ─────────────────────────────────────────

    /**
     * Whether the native event loop is running. Before the loop starts,
     * visibility changes may need to be buffered by subclasses.
     */
    protected volatile boolean eventLoopRunning = false;

    /**
     * Guard flag to prevent feedback loops between native events and
     * property listeners. When {@code true}, property change listeners
     * skip calling native setters because the change originated from
     * a native event (resize, move, etc.).
     */
    private final ThreadLocal<Boolean> updatingFromNative = ThreadLocal.withInitial(() -> false);

    /**
     * Whether the current thread is applying a change that came from a native event, so property listeners must
     * not send it back to the native window.
     *
     * <p>Per thread: native events are handled on several threads at once (each on its own virtual thread), so a
     * single flag shared by them was cleared by one event while another was still setting properties. The
     * listeners then sent that event's remaining values back to the native window, which made a window being
     * resized with the mouse jump to the wrong size and back.</p>
     */
    protected boolean isUpdatingFromNative() {
        return updatingFromNative.get();
    }

    /**
     * Runs a property update that came from a native event: listeners on this thread see
     * {@link #isUpdatingFromNative()} and do not call native setters.
     */
    protected void fromNative(Runnable update) {
        boolean outer = updatingFromNative.get();
        updatingFromNative.set(true);
        try {
            update.run();
        } finally {
            updatingFromNative.set(outer);
        }
    }

    // ── Construction ────────────────────────────────────────────

    /**
     * Creates a new {@code BaseWindow}.
     *
     * <p>The native handle is injected later via {@link #initHandle(WindowHandle)}.
     * Subclasses should call {@code super()} from their constructors.</p>
     */
    @SuppressWarnings("this-escape")
    protected BaseWindow() {
        initProperties();
        // Handle and property listeners are set up later via initHandle()
    }

    /**
     * Injects the native window handle and sets up property-to-native
     * synchronization listeners.
     *
     * <p>Called by the framework after constructing a subclass via its
     * no-arg constructor. After this method returns, the window is fully
     * functional and all property setters will synchronize with the native
     * window.</p>
     *
     * @param handle the native window handle, must not be {@code null}
     * @throws IllegalStateException if the handle has already been set
     */
    @SuppressWarnings("exports")
    protected void initHandle(WindowHandle handle) {
        Objects.requireNonNull(handle, "handle must not be null");
        if (this.windowHandle != null) {
            throw new IllegalStateException("Window handle has already been initialized");
        }
        this.windowHandle = handle;
        setupPropertyListeners();
        // Register in the window registry for multi-window event routing
        WindowRegistry.register(handle.ptr(), this);
    }

    /**
     * Applies current property values to the native window. Called by
     * subclasses after lazy handle creation to sync properties that
     * were set before the native handle existed.
     */
    @SuppressWarnings("restricted")
    protected void syncPropertiesToNative() {
        MemorySegment seg = windowHandle.segment();
        String t = title.getValue();
        if (t != null && !t.isEmpty()) {
            JuxLib.jux_window_set_title(seg, t);
        }
        double w = width.get();
        double h = height.get();
        if (w > 0 && h > 0 && (w != 800.0 || h != 600.0)) {
            JuxLib.jux_window_set_inner_size(seg, w, h);
        }
        double mw = minWidth.get();
        double mh = minHeight.get();
        if (mw > 0 || mh > 0) {
            JuxLib.jux_window_set_min_inner_size(seg, mw, mh);
        }
        if (!resizable.getValue()) {
            JuxLib.jux_window_set_resizable(seg, false);
        }
        if (!minimizable.getValue()) {
            JuxLib.jux_window_set_minimizable(seg, false);
        }
        if (!maximizable.getValue()) {
            JuxLib.jux_window_set_maximizable(seg, false);
        }
        if (!decorated.getValue()) {
            JuxLib.jux_window_set_decorations(seg, false);
        }
        if (alwaysOnTop.getValue()) {
            JuxLib.jux_window_set_always_on_top(seg, true);
        }
    }

    /**
     * Initializes all observable properties with default values.
     * Called from both constructors.
     */
    @SuppressWarnings("restricted")
    private void initProperties() {
        this.title = new SimpleStringProperty(this, "title", "");
        this.width = new SimpleDoubleProperty(this, "width", 800.0);
        this.height = new SimpleDoubleProperty(this, "height", 600.0);
        this.x = new SimpleDoubleProperty(this, "x", 0.0);
        this.y = new SimpleDoubleProperty(this, "y", 0.0);
        this.minWidth = new SimpleDoubleProperty(this, "minWidth", 0.0);
        this.minHeight = new SimpleDoubleProperty(this, "minHeight", 0.0);
        this.resizable = new SimpleBooleanProperty(this, "resizable", true);
        this.minimizable = new SimpleBooleanProperty(this, "minimizable", true);
        this.maximizable = new SimpleBooleanProperty(this, "maximizable", true);
        this.customChrome = new SimpleBooleanProperty(this, "customChrome", false);
        this.decorated = new SimpleBooleanProperty(this, "decorated", true);
        this.alwaysOnTop = new SimpleBooleanProperty(this, "alwaysOnTop", false);
        this.visible = new SimpleBooleanProperty(this, "visible", false);
        this.devToolsEnabled = new SimpleBooleanProperty(this, "devToolsEnabled", false);
        this.statusBarEnabled = new SimpleBooleanProperty(this, "statusBarEnabled", false);
        // Sync status bar property changes to the native webview.
        // Use trySegment() for atomic liveness-check + segment creation,
        // eliminating the TOCTOU race between isAlive() and segment().
        this.statusBarEnabled.addListener((obs, oldVal, newVal) -> {
            WebViewHandle wv = webViewHandle;
            if (wv != null) {
                MemorySegment seg = wv.trySegment();
                if (seg != null) {
                    JuxLib.jux_webview_set_status_bar_enabled(seg, newVal);
                }
            }
        });
        this.focused = new ReadOnlyBooleanWrapper(this, "focused", false);
        this.showing = new ReadOnlyBooleanWrapper(this, "showing", false);
        this.document = new ReadOnlyObjectWrapper<>(this, "document", null);
        this.icons = JuxCollections.observableArrayList();
        this.icons.addListener((ListChangeListener<Image>) change -> {
            WindowHandle h = windowHandle;
            if (h != null) {
                MemorySegment seg = h.trySegment();
                if (seg != null) {
                    for (int i = 0, n = icons.size(); i < n; i++) {
                        JuxLib.jux_window_set_icon(seg, icons.get(i).getData());
                    }
                }
            }
        });
    }

    /**
     * Sets up change listeners on properties to synchronize values with the
     * native window when they change.
     */
    private void setupPropertyListeners() {
        // All listeners use trySegment() for atomic liveness-check + segment
        // creation, eliminating the TOCTOU race between isAlive() and segment().

        title.addListener((obs, oldVal, newVal) -> {
            WindowHandle h = windowHandle;
            if (newVal != null && h != null) {
                MemorySegment seg = h.trySegment();
                if (seg != null) {
                    JuxLib.jux_window_set_title(seg, newVal);
                }
            }
        });

        width.addListener((obs, oldVal, newVal) -> {
            WindowHandle h = windowHandle;
            if (!isUpdatingFromNative() && h != null && newVal != null) {
                double w = newVal.doubleValue();
                if (Double.isNaN(w) || Double.isInfinite(w) || w < 0) return;
                MemorySegment seg = h.trySegment();
                if (seg != null) {
                    JuxLib.jux_window_set_inner_size(seg, w, height.get());
                }
            }
        });

        height.addListener((obs, oldVal, newVal) -> {
            WindowHandle h = windowHandle;
            if (!isUpdatingFromNative() && h != null && newVal != null) {
                double hVal = newVal.doubleValue();
                if (Double.isNaN(hVal) || Double.isInfinite(hVal) || hVal < 0) return;
                MemorySegment seg = h.trySegment();
                if (seg != null) {
                    JuxLib.jux_window_set_inner_size(seg, width.get(), hVal);
                }
            }
        });

        x.addListener((obs, oldVal, newVal) -> {
            WindowHandle h = windowHandle;
            if (!isUpdatingFromNative() && h != null && newVal != null) {
                double xVal = newVal.doubleValue();
                if (Double.isNaN(xVal) || Double.isInfinite(xVal)) return;
                MemorySegment seg = h.trySegment();
                if (seg != null) {
                    JuxLib.jux_window_set_position(seg, xVal, y.get());
                }
            }
        });

        y.addListener((obs, oldVal, newVal) -> {
            WindowHandle h = windowHandle;
            if (!isUpdatingFromNative() && h != null && newVal != null) {
                double yVal = newVal.doubleValue();
                if (Double.isNaN(yVal) || Double.isInfinite(yVal)) return;
                MemorySegment seg = h.trySegment();
                if (seg != null) {
                    JuxLib.jux_window_set_position(seg, x.get(), yVal);
                }
            }
        });

        minWidth.addListener((obs, oldVal, newVal) -> {
            WindowHandle h = windowHandle;
            if (h != null && newVal != null) {
                MemorySegment seg = h.trySegment();
                if (seg != null) {
                    JuxLib.jux_window_set_min_inner_size(
                        seg, newVal.doubleValue(), minHeight.get());
                }
            }
        });

        minHeight.addListener((obs, oldVal, newVal) -> {
            WindowHandle h = windowHandle;
            if (h != null && newVal != null) {
                MemorySegment seg = h.trySegment();
                if (seg != null) {
                    JuxLib.jux_window_set_min_inner_size(
                        seg, minWidth.get(), newVal.doubleValue());
                }
            }
        });

        resizable.addListener((obs, oldVal, newVal) -> {
            WindowHandle h = windowHandle;
            if (h != null && newVal != null) {
                MemorySegment seg = h.trySegment();
                if (seg != null) {
                    JuxLib.jux_window_set_resizable(seg, newVal);
                }
            }
        });

        minimizable.addListener((obs, oldVal, newVal) -> {
            WindowHandle h = windowHandle;
            if (h != null && newVal != null) {
                MemorySegment seg = h.trySegment();
                if (seg != null) {
                    JuxLib.jux_window_set_minimizable(seg, newVal);
                }
            }
        });

        maximizable.addListener((obs, oldVal, newVal) -> {
            WindowHandle h = windowHandle;
            if (h != null && newVal != null) {
                MemorySegment seg = h.trySegment();
                if (seg != null) {
                    JuxLib.jux_window_set_maximizable(seg, newVal);
                }
            }
        });

        decorated.addListener((obs, oldVal, newVal) -> {
            WindowHandle h = windowHandle;
            if (h != null && newVal != null) {
                MemorySegment seg = h.trySegment();
                if (seg != null) {
                    JuxLib.jux_window_set_decorations(seg, newVal);
                }
            }
        });

        alwaysOnTop.addListener((obs, oldVal, newVal) -> {
            WindowHandle h = windowHandle;
            if (h != null && newVal != null) {
                MemorySegment seg = h.trySegment();
                if (seg != null) {
                    JuxLib.jux_window_set_always_on_top(seg, newVal);
                }
            }
        });

        visible.addListener((obs, oldVal, newVal) -> {
            if (isUpdatingFromNative()) return;
            WindowHandle h = windowHandle;
            if (h != null && h.isAlive() && newVal != null) {
                onVisibilityChanged(newVal);
            }
        });
    }

    /**
     * Called when the visible property changes. Subclasses may override to
     * buffer visibility changes before the event loop starts.
     *
     * <p>The default implementation fires visibility lifecycle events
     * ({@link WindowEvent#WINDOW_SHOWING}/{@link WindowEvent#WINDOW_SHOWN} or
     * {@link WindowEvent#WINDOW_HIDING}/{@link WindowEvent#WINDOW_HIDDEN})
     * around the native visibility call. If the pre-event (SHOWING/HIDING) is
     * consumed, the visibility change is cancelled.</p>
     *
     * @param visible the new visibility state
     */
    protected void onVisibilityChanged(boolean visible) {
        // Use trySegment() for atomic liveness-check + segment creation,
        // eliminating the TOCTOU race between isAlive() and segment().
        WindowHandle h = windowHandle;
        if (h == null) return;
        MemorySegment seg = h.trySegment();
        if (seg == null) return;

        if (visible) {
            var showingEvent = new WindowEvent(WindowEvent.WINDOW_SHOWING);
            fireEvent(showingEvent);
            if (showingEvent.isConsumed()) {
                // Cancel: revert the property without triggering a re-entry
                fromNative(() -> this.visible.setValue(false));
                return;
            }
            if (!windowHandle.isAlive()) return; // re-check after events
            JuxLib.jux_window_set_visible(seg, true);
            showing.setValue(true);
            fireEvent(new WindowEvent(WindowEvent.WINDOW_SHOWN));
        } else {
            var hidingEvent = new WindowEvent(WindowEvent.WINDOW_HIDING);
            fireEvent(hidingEvent);
            if (hidingEvent.isConsumed()) {
                // Cancel: revert the property without triggering a re-entry
                fromNative(() -> this.visible.setValue(true));
                return;
            }
            if (!windowHandle.isAlive()) return; // re-check after events
            JuxLib.jux_window_set_visible(seg, false);
            showing.setValue(false);
            fireEvent(new WindowEvent(WindowEvent.WINDOW_HIDDEN));
        }
    }

    // ── WebView Initialization ──────────────────────────────────

    /**
     * Initializes the webview for this window.
     *
     * <p>Must be called on the UI thread. After initialization, the
     * {@link #documentProperty()} becomes available.</p>
     *
     * @param enableDevTools whether to enable developer tools
     */
    public void initWebView(boolean enableDevTools) {
        if (webViewHandle != null) {
            return; // already initialized
        }
        ensureAlive();
        var wvSegment = JuxLib.jux_webview_create(windowHandle.segment(), enableDevTools);
        webViewHandle = WebViewHandle.fromSegment(wvSegment);
        devToolsEnabled.setValue(enableDevTools);
        // Register webview→window mapping for per-window IPC routing
        WebViewRegistry.register(webViewHandle.ptr(), windowHandle.ptr());
        initDocumentIfReady();
    }

    /**
     * Adds the page bridges ({@link #initDocument()}) to a webview created after this window's Ready event. Ready
     * (tag 0) runs {@code initDocument()}, and for the primary window it fires once, when the event loop starts: a
     * webview created after that, for example once the app has loaded its services in the background, would
     * otherwise never get {@code __jux.on} or {@code _dispatchMessage}, so {@link #send} would reach no listener.
     */
    private void initDocumentIfReady() {
        if (eventLoopRunning) {
            initDocument();
        }
    }

    // ── Title ───────────────────────────────────────────────────

    /**
     * Returns the title property of this window.
     *
     * @return the title property
     */
    public StringProperty titleProperty() {
        return title;
    }

    /**
     * Returns the current title of this window.
     *
     * @return the window title
     */
    public String getTitle() {
        return title.getValue();
    }

    /**
     * Sets the title of this window.
     *
     * @param value the new title; must not be {@code null}
     */
    public void setTitle(String value) {
        title.setValue(value);
    }

    // ── Width ───────────────────────────────────────────────────

    /**
     * Returns the width property of this window.
     *
     * @return the width property
     */
    public DoubleProperty widthProperty() {
        return width;
    }

    /**
     * Returns the current width of this window.
     *
     * @return the width in logical pixels
     */
    public double getWidth() {
        return width.get();
    }

    /**
     * Sets the width of this window.
     *
     * @param value the new width in logical pixels
     */
    public void setWidth(double value) {
        width.set(value);
    }

    // ── Height ──────────────────────────────────────────────────

    /**
     * Returns the height property of this window.
     *
     * @return the height property
     */
    public DoubleProperty heightProperty() {
        return height;
    }

    /**
     * Returns the current height of this window.
     *
     * @return the height in logical pixels
     */
    public double getHeight() {
        return height.get();
    }

    /**
     * Sets the height of this window.
     *
     * @param value the new height in logical pixels
     */
    public void setHeight(double value) {
        height.set(value);
    }

    // ── Position ────────────────────────────────────────────────

    /**
     * Returns the X position property of this window.
     *
     * @return the X property
     */
    public DoubleProperty xProperty() {
        return x;
    }

    /**
     * Returns the current X position of this window.
     *
     * @return the X position in logical pixels
     */
    public double getX() {
        return x.get();
    }

    /**
     * Sets the X position of this window.
     *
     * @param value the new X position in logical pixels
     */
    public void setX(double value) {
        x.set(value);
    }

    /**
     * Returns the Y position property of this window.
     *
     * @return the Y property
     */
    public DoubleProperty yProperty() {
        return y;
    }

    /**
     * Returns the current Y position of this window.
     *
     * @return the Y position in logical pixels
     */
    public double getY() {
        return y.get();
    }

    /**
     * Sets the Y position of this window.
     *
     * @param value the new Y position in logical pixels
     */
    public void setY(double value) {
        y.set(value);
    }

    // ── Minimum Size ────────────────────────────────────────────

    /**
     * Returns the minimum width property of this window.
     *
     * @return the minimum width property
     */
    public DoubleProperty minWidthProperty() {
        return minWidth;
    }

    /**
     * Returns the current minimum width of this window.
     *
     * @return the minimum width in logical pixels
     */
    public double getMinWidth() {
        return minWidth.get();
    }

    /**
     * Sets the minimum width of this window.
     *
     * @param value the new minimum width in logical pixels
     */
    public void setMinWidth(double value) {
        minWidth.set(value);
    }

    /**
     * Returns the minimum height property of this window.
     *
     * @return the minimum height property
     */
    public DoubleProperty minHeightProperty() {
        return minHeight;
    }

    /**
     * Returns the current minimum height of this window.
     *
     * @return the minimum height in logical pixels
     */
    public double getMinHeight() {
        return minHeight.get();
    }

    /**
     * Sets the minimum height of this window.
     *
     * @param value the new minimum height in logical pixels
     */
    public void setMinHeight(double value) {
        minHeight.set(value);
    }

    // ── Resizable ───────────────────────────────────────────────

    /**
     * Returns the resizable property of this window.
     *
     * @return the resizable property
     */
    public BooleanProperty resizableProperty() {
        return resizable;
    }

    /**
     * Returns whether this window is resizable.
     *
     * @return {@code true} if resizable
     */
    public boolean isResizable() {
        return resizable.getValue();
    }

    /**
     * Sets whether this window is resizable.
     *
     * @param value {@code true} to make the window resizable
     */
    public void setResizable(boolean value) {
        resizable.setValue(value);
    }

    // ── Minimizable ─────────────────────────────────────────────

    /**
     * Returns the minimizable property of this window.
     *
     * @return the minimizable property
     */
    public BooleanProperty minimizableProperty() {
        return minimizable;
    }

    /**
     * Returns whether this window can be minimized.
     *
     * @return {@code true} if the window can be minimized
     */
    public boolean isMinimizable() {
        return minimizable.getValue();
    }

    /**
     * Sets whether this window can be minimized.
     *
     * @param value {@code true} to allow minimizing the window
     */
    public void setMinimizable(boolean value) {
        minimizable.setValue(value);
    }

    // ── Maximizable ─────────────────────────────────────────────

    /**
     * Returns the maximizable property of this window.
     *
     * @return the maximizable property
     */
    public BooleanProperty maximizableProperty() {
        return maximizable;
    }

    /**
     * Returns whether this window can be maximized.
     *
     * @return {@code true} if the window can be maximized
     */
    public boolean isMaximizable() {
        return maximizable.getValue();
    }

    /**
     * Sets whether this window can be maximized.
     *
     * @param value {@code true} to allow maximizing the window
     */
    public void setMaximizable(boolean value) {
        maximizable.setValue(value);
    }

    // ── Custom Chrome ────────────────────────────────────────────

    /**
     * Returns the custom chrome property. When {@code true}, the native
     * titlebar is removed and the application can draw its own titlebar.
     *
     * @return the custom chrome property
     */
    public BooleanProperty customChromeProperty() {
        return customChrome;
    }

    /**
     * Returns whether custom chrome is enabled.
     *
     * @return {@code true} if the native titlebar has been removed
     */
    public boolean isCustomChrome() {
        return customChrome.getValue();
    }

    /**
     * Enables or disables custom chrome.
     *
     * <p>When enabled, the native titlebar is removed via a WndProc
     * subclass while preserving resize borders, DWM shadow, and
     * Windows 11 snap layouts.</p>
     *
     * @param enabled {@code true} to enable custom chrome
     */
    @SuppressWarnings("restricted")
    public void setCustomChrome(boolean enabled) {
        if (enabled == customChrome.getValue()) {
            return;
        }
        ensureAlive();
        if (enabled) {
            if (hitTestStub == null) {
                var reg = UpcallRegistry.createHitTestUpcallStub(this);
                hitTestId = reg.id();
                hitTestStub = reg.stub();
            }

            JuxLib.jux_window_install_custom_chrome(
                nativeWindowSegment(), hitTestStub, MemorySegment.NULL);

            WebViewHandle wv = webViewHandle();
            if (documentWrapper().getValue() != null && wv != null) {
                MemorySegment wvSeg = wv.trySegment();
                if (wvSeg != null) {
                    JuxLib.jux_webview_evaluate_script_main_thread(wvSeg, HIT_TEST_BRIDGE_JS);
                }
            }

            startChromePolling();
        }
        customChrome.setValue(enabled);
    }

    /**
     * Binds an HTML element to the native <b>close</b> button.
     *
     * @param elementId the HTML element {@code id}
     */
    public void setCloseControl(String elementId) {
        Objects.requireNonNull(elementId, "elementId");
        addHitSpot(HitSpot.close(elementId));
        registerChromeSignal(elementId, "close", Signals.CLOSE, this::requestClose);
    }

    /**
     * Binds an HTML element as the <b>drag region</b> (window caption).
     *
     * @param elementId the HTML element {@code id} of the drag region
     */
    public void setDragControl(String elementId) {
        Objects.requireNonNull(elementId, "elementId");
        addHitSpot(HitSpot.caption(elementId));

        String js = "(function(){" +
                "var e=document.getElementById('" + elementId + "');" +
                "if(e){" +
                "e.style.webkitAppRegion='drag';" +
                "e.style.appRegion='drag';" +
                "e.querySelectorAll('button,input,select,textarea,a,[data-jux-hit]')" +
                ".forEach(function(c){c.style.webkitAppRegion='no-drag';c.style.appRegion='no-drag'})" +
                "}" +
                "})()";
        Runnable inject = () -> {
            WebViewHandle wv = webViewHandle();
            if (wv != null) {
                MemorySegment seg = wv.trySegment();
                if (seg != null) {
                    JuxLib.jux_webview_evaluate_script_main_thread(seg, js);
                }
            }
        };

        if (documentWrapper().getValue() != null) {
            inject.run();
        }
        documentProperty().addListener((obs, oldDoc, newDoc) -> {
            if (newDoc != null) inject.run();
        });
    }

    /**
     * Registers the IPC command for a chrome control button and injects
     * the {@code data-jux-hit} attribute and {@code onclick} handler.
     *
     * @param elementId the HTML element ID
     * @param hitName   the {@code data-jux-hit} value
     * @param signal    the IPC signal name
     * @param action    the Java action to execute on click
     */
    protected void registerChromeSignal(String elementId, String hitName,
                                       String signal, Runnable action) {
        // Register per-window, NOT globally — prevents other windows from
        // triggering this window's close/minimize/maximize.
        CommandDispatcher.register(nativeWindowId(), signal, msg -> {
            action.run();
            return IpcResponse.Ok.raw(IpcResponse.OK_JSON.toString());
        });

        String js = "(function(){" +
                "var e=document.getElementById('" + elementId + "');" +
                "if(e){" +
                "e.setAttribute('data-jux-hit','" + hitName + "');" +
                "e.onclick=function(){if(window.__jux&&window.__jux.invoke)" +
                "window.__jux.invoke('" + signal + "',{})}" +
                "}" +
                "})()";
        Runnable inject = () -> {
            WebViewHandle wv = webViewHandle();
            if (wv != null) {
                MemorySegment seg = wv.trySegment();
                if (seg != null) {
                    JuxLib.jux_webview_evaluate_script_main_thread(seg, js);
                }
            }
        };

        if (documentWrapper().getValue() != null) {
            inject.run();
        }
        documentProperty().addListener((obs, oldDoc, newDoc) -> {
            if (newDoc != null) inject.run();
        });
    }

    /**
     * Adds a hit-test spot for custom chrome.
     *
     * @param spot the hit-test spot to add
     */
    public void addHitSpot(HitSpot spot) {
        Objects.requireNonNull(spot, "spot");
        hitSpots.addIfAbsent(spot);
    }

    /**
     * Removes a previously added hit-test spot.
     *
     * @param spot the hit-test spot to remove
     */
    public void removeHitSpot(HitSpot spot) {
        hitSpots.remove(spot);
    }

    /**
     * Returns an unmodifiable view of the current hit-test spots.
     *
     * @return the hit spots
     */
    public List<HitSpot> getHitSpots() {
        return List.copyOf(hitSpots);
    }

    /**
     * Sets the hit-test regions for custom chrome.
     *
     * @param regions the hit-test regions; must not be {@code null}
     */
    public void setHitTestRegions(List<HitTestRegion> regions) {
        Objects.requireNonNull(regions, "regions");
        this.hitTestRegions = List.copyOf(regions);
    }

    /**
     * Sets the title bar height in logical pixels.
     *
     * @param height the title bar height in logical pixels
     */
    public void setTitleBarHeight(double height) {
        this.titleBarHeight = height;
    }

    /**
     * Schedules a debounced update of hit-spot rects from the DOM.
     */
    private void updateHitSpots() {
        if (!isCustomChrome() || hitSpots.isEmpty()) return;

        Thread prev = chromePollingThread;
        if (prev != null) prev.interrupt();

        chromePollingThread = Thread.ofVirtual().name("jux-chrome-update").start(() -> {
            try {
                Thread.sleep(300);
            } catch (InterruptedException _) {
                return;
            }
            refreshHitSpotRects();
        });
    }

    /**
     * Reads the bounding rect of each hit spot from the DOM and caches it.
     */
    private void refreshHitSpotRects() {
        Document doc = getDocument();
        if (doc == null) return;

        for (HitSpot spot : hitSpots) {
            try {
                DomRect rect = doc.getElementById(spot.getElementId()).getBoundingRect();
                spot.updateRect(rect);

                if (spot.getHitResult() == HitTestRegion.HitTestResult.MAXIMIZE) {
                    JuxLib.jux_chrome_update_max_btn(
                        (int) rect.x(), (int) rect.y(),
                        (int) rect.width(), (int) rect.height());
                }
            } catch (Exception _) {
                // Element not found or DOM not ready — skip
            }
        }
    }

    /**
     * Starts the initial hit-spot rect refresh and hooks resize/state events.
     */
    private void startChromePolling() {
        documentProperty().addListener((obs, oldDoc, newDoc) -> {
            if (newDoc != null) updateHitSpots();
        });

        widthProperty().addListener((obs, oldW, newW) -> updateHitSpots());

        if (getDocument() != null) {
            updateHitSpots();
        }
    }

    // ── Decorated ───────────────────────────────────────────────

    /**
     * Returns the decorated property of this window.
     *
     * @return the decorated property
     */
    public BooleanProperty decoratedProperty() {
        return decorated;
    }

    /**
     * Returns whether this window has OS decorations.
     *
     * @return {@code true} if decorated
     */
    public boolean isDecorated() {
        return decorated.getValue();
    }

    /**
     * Sets whether this window has OS decorations.
     *
     * @param value {@code true} to show decorations
     */
    public void setDecorated(boolean value) {
        decorated.setValue(value);
    }

    // ── Always On Top ───────────────────────────────────────────

    /**
     * Returns the always-on-top property of this window.
     *
     * @return the always-on-top property
     */
    public BooleanProperty alwaysOnTopProperty() {
        return alwaysOnTop;
    }

    /**
     * Returns whether this window is always on top.
     *
     * @return {@code true} if always on top
     */
    public boolean isAlwaysOnTop() {
        return alwaysOnTop.getValue();
    }

    /**
     * Sets whether this window is always on top.
     *
     * @param value {@code true} to keep on top
     */
    public void setAlwaysOnTop(boolean value) {
        alwaysOnTop.setValue(value);
    }

    // ── Visible ─────────────────────────────────────────────────

    /**
     * Returns the visible property of this window.
     *
     * @return the visible property
     */
    public BooleanProperty visibleProperty() {
        return visible;
    }

    /**
     * Returns whether this window is visible.
     *
     * @return {@code true} if visible
     */
    public boolean isVisible() {
        return visible.getValue();
    }

    /**
     * Sets whether this window is visible.
     *
     * @param value {@code true} to show the window
     */
    public void setVisible(boolean value) {
        visible.setValue(value);
    }

    // ── Document ────────────────────────────────────────────────

    /**
     * Returns the read-only document property of this window.
     *
     * <p>The document becomes available after the webview has been initialized
     * via {@link #initWebView(boolean)}. Before initialization, the value
     * is {@code null}.</p>
     *
     * @return the document property
     */
    public ReadOnlyObjectProperty<Document> documentProperty() {
        return document.getReadOnlyProperty();
    }

    /**
     * Returns the document for this window's webview.
     *
     * @return the document, or {@code null} if the webview is not yet initialized
     * @see #document()
     */
    public Document getDocument() {
        return document.getValue();
    }

    /**
     * Returns the document for this window's webview as an {@link Optional}.
     *
     * <p>This is the preferred way to access the document when the webview
     * may not be initialized yet (e.g., from background threads or callbacks
     * that can fire before the document is ready).</p>
     *
     * @return an {@link Optional} containing the document, or empty if
     *         the webview is not yet initialized
     */
    public Optional<Document> document() {
        return Optional.ofNullable(document.getValue());
    }

    /**
     * Returns the directory where web resources were extracted by
     * {@link #loadResources}, or {@code null} if not yet loaded.
     *
     * <p>Component templates use this path to resolve their HTML files
     * from disk instead of from the classpath.</p>
     *
     * @return the resource directory path, or {@code null}
     */
    public Path getResourceDir() {
        return resourceDir;
    }

    // ── DevTools ────────────────────────────────────────────────

    /**
     * Returns the DevTools enabled property.
     *
     * @return the DevTools enabled property
     */
    public BooleanProperty devToolsEnabledProperty() {
        return devToolsEnabled;
    }

    /**
     * Opens the developer tools for the webview.
     *
     * @throws JuxHandleException if the webview is not initialized
     */
    public void openDevTools() {
        WebViewHandle wv = requireWebView();
        JuxLib.jux_webview_open_devtools(wv.segment());
    }

    /**
     * Closes the developer tools for the webview.
     *
     * @throws JuxHandleException if the webview is not initialized
     */
    public void closeDevTools() {
        WebViewHandle wv = requireWebView();
        JuxLib.jux_webview_close_devtools(wv.segment());
    }

    /**
     * Toggles the developer tools for the webview.
     *
     * @throws JuxHandleException if the webview is not initialized
     */
    public void toggleDevTools() {
        WebViewHandle wv = requireWebView();
        if (JuxLib.jux_webview_is_devtools_open(wv.segment())) {
            JuxLib.jux_webview_close_devtools(wv.segment());
        } else {
            JuxLib.jux_webview_open_devtools(wv.segment());
        }
    }

    // ── Status Bar ──────────────────────────────────────────────

    /**
     * Returns the status bar enabled property.
     *
     * <p>The status bar is the WebView2 overlay in the bottom-left corner that
     * shows page dimensions ("width x height") during window resize and link
     * URLs on hover. Disabled by default. On non-Windows platforms this property
     * has no effect.</p>
     *
     * @return the status bar enabled property
     */
    public BooleanProperty statusBarEnabledProperty() {
        return statusBarEnabled;
    }

    /**
     * Returns whether the WebView2 status bar is enabled.
     *
     * @return true if the status bar is enabled
     */
    public boolean isStatusBarEnabled() {
        return statusBarEnabled.getValue();
    }

    /**
     * Enables or disables the WebView2 status bar.
     *
     * @param enabled true to show the status bar, false to hide it
     */
    public void setStatusBarEnabled(boolean enabled) {
        statusBarEnabled.setValue(enabled);
    }

    // ── Icons ───────────────────────────────────────────────────

    /**
     * Returns the observable list of window icons.
     *
     * <p>Add {@link Image} instances to set the window icon. The first
     * image in the list is used as the primary icon.</p>
     *
     * @return the icon list
     */
    public ObservableList<Image> getIcons() {
        return icons;
    }

    // ── Focused ──────────────────────────────────────────────────

    /**
     * Returns the read-only focused property. This property is {@code true}
     * when the window has input focus.
     *
     * @return the focused property
     */
    public ReadOnlyBooleanProperty focusedProperty() {
        return focused.getReadOnlyProperty();
    }

    /**
     * Returns whether this window currently has input focus.
     *
     * @return {@code true} if focused
     */
    public boolean isFocused() {
        return focused.getValue();
    }

    // ── Showing ─────────────────────────────────────────────────

    /**
     * Returns the read-only showing property. This property is {@code true}
     * when the window is actually visible on screen.
     *
     * <p>Unlike the {@link #visibleProperty()} which represents the
     * <em>desired</em> state (and may be buffered before the event loop
     * starts), this property reflects the <em>actual</em> visibility
     * state — it is updated after the native window has been shown or
     * hidden.</p>
     *
     * @return the showing property
     */
    public ReadOnlyBooleanProperty showingProperty() {
        return showing.getReadOnlyProperty();
    }

    /**
     * Returns whether this window is currently showing (visible on screen).
     *
     * @return {@code true} if the window is showing
     */
    public boolean isShowing() {
        return showing.getValue();
    }

    /**
     * Sets the showing state. Called internally by the framework after the
     * native window has been shown or hidden. Subclasses that override
     * {@link #onVisibilityChanged(boolean)} and apply deferred visibility
     * must call this to keep the showing property in sync.
     *
     * @param value {@code true} if the window is now showing
     */
    protected void setShowingState(boolean value) {
        showing.setValue(value);
    }

    // ── Content Loading ─────────────────────────────────────────

    /**
     * Loads web resources from the classpath, extracting them to a temporary
     * directory and serving them via the {@code jux://} custom protocol.
     *
     * @param classpathPrefix the classpath prefix (e.g., "/web")
     * @param entryFile       the entry HTML file (e.g., "index.html")
     */
    public void loadResources(String classpathPrefix, String entryFile) {
        loadResources(null, classpathPrefix, entryFile);
    }

    /**
     * Loads web resources from the classpath, extracting them to an
     * application-specific directory under {@code ~/.jux-toolkit/resources/}.
     *
     * @param appPrefix       an application-specific prefix for resource isolation,
     *                        or {@code null} for no prefix
     * @param classpathPrefix the classpath prefix (e.g., "/web")
     * @param entryFile       the entry HTML file (e.g., "index.html")
     */
    public void loadResources(String appPrefix, String classpathPrefix, String entryFile) {
        Objects.requireNonNull(classpathPrefix, "classpathPrefix");
        Objects.requireNonNull(entryFile, "entryFile");
        try {
            Path dir = extractResources(appPrefix, classpathPrefix);
            this.resourceDir = dir;
            boolean isWindows = Platform.isWindows();
            String url = isWindows
                ? "http://jux.localhost/" + entryFile
                : "jux://localhost/" + entryFile;

            if (webViewHandle == null) {
                ensureAlive();
                var wvSegment = JuxLib.jux_webview_create_with_assets(
                    windowHandle.segment(), devToolsEnabled.getValue(),
                    dir.toAbsolutePath().toString(), url);
                webViewHandle = WebViewHandle.fromSegment(wvSegment);
                // Register webview→window mapping for per-window IPC routing
                WebViewRegistry.register(webViewHandle.ptr(), windowHandle.ptr());
                initDocumentIfReady();
            } else {
                JuxLib.jux_webview_load_url(webViewHandle.segment(), url);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to extract resources from " + classpathPrefix, e);
        }
    }

    /**
     * Extracts classpath resources under the given prefix to a local directory.
     *
     * @param appPrefix application prefix for isolation, or {@code null}
     * @param prefix    the classpath resource prefix (e.g., "/web")
     * @return the root directory where resources were extracted
     * @throws IOException if extraction fails
     */
    private Path extractResources(String appPrefix, String prefix) throws IOException {
        String dirName = prefix.replace("/", "").replace("\\", "");
        if (dirName.isEmpty()) dirName = "web";
        Path base = Platform.juxHome().resolve("resources");
        if (appPrefix != null && !appPrefix.isBlank()) {
            base = base.resolve(appPrefix.strip());
        }
        Path dir = base.resolve(dirName);
        Path hashFile = dir.resolve(".hash");

        String scanPrefix = prefix.startsWith("/") ? prefix.substring(1) : prefix;
        if (!scanPrefix.endsWith("/")) scanPrefix += "/";

        var sourceFiles = new ArrayList<ResourceEntry>();
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) cl = getClass().getClassLoader();

        var roots = cl.getResources(scanPrefix);
        while (roots.hasMoreElements()) {
            var root = roots.nextElement();
            String protocol = root.getProtocol();

            if ("file".equals(protocol)) {
                Path rootPath;
                try { rootPath = Path.of(root.toURI()); }
                catch (URISyntaxException e) { continue; }
                if (Files.isDirectory(rootPath)) {
                    try (var walk = Files.walk(rootPath)) {
                        for (Path file : walk.filter(Files::isRegularFile).toList()) {
                            String relative = rootPath.relativize(file).toString().replace('\\', '/');
                            byte[] data = Files.readAllBytes(file);
                            sourceFiles.add(new ResourceEntry(relative, data));
                        }
                    }
                }
            } else if ("jar".equals(protocol)) {
                String jarUrl = root.toString();
                int bangIndex = jarUrl.indexOf("!");
                if (bangIndex < 0) continue;
                String jarPath = jarUrl.substring("jar:file:".length(), bangIndex);
                try (var jarFile = new JarFile(jarPath)) {
                    var entries = jarFile.entries();
                    while (entries.hasMoreElements()) {
                        var entry = entries.nextElement();
                        String name = entry.getName();
                        if (!entry.isDirectory() && name.startsWith(scanPrefix)) {
                            String relative = name.substring(scanPrefix.length());
                            byte[] data = jarFile.getInputStream(entry).readAllBytes();
                            sourceFiles.add(new ResourceEntry(relative, data));
                        }
                    }
                }
            }
        }

        sourceFiles.sort(Comparator.comparing(ResourceEntry::relative));
        MessageDigest digest = newSha256();
        for (ResourceEntry entry : sourceFiles) {
            digest.update(entry.relative().getBytes());
            digest.update(entry.data());
        }
        String currentHash = HexFormat.of().formatHex(digest.digest());

        if (Files.exists(hashFile)) {
            String storedHash = Files.readString(hashFile).strip();
            if (currentHash.equals(storedHash)) {
                return dir;
            }
        }

        Files.createDirectories(dir);
        Path normalizedDir = dir.toAbsolutePath().normalize();
        for (ResourceEntry entry : sourceFiles) {
            Path target = normalizedDir.resolve(entry.relative).normalize();
            if (!target.startsWith(normalizedDir)) {
                throw new IOException("Path traversal detected in resource: " + entry.relative);
            }
            Files.createDirectories(target.getParent());
            Files.write(target, entry.data);
        }

        Files.writeString(hashFile, currentHash);
        return dir;
    }

    /** A classpath resource entry with its relative path and content bytes. */
    private record ResourceEntry(String relative, byte[] data) {}

    /** Creates a SHA-256 MessageDigest. */
    private static MessageDigest newSha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    /** URL schemes allowed by {@link #loadUrl(String)}. */
    private static final Set<String> ALLOWED_URL_SCHEMES =
            Set.of("http", "https", "jux", "data", "about");

    /**
     * Loads a URL in the webview. Only {@code http}, {@code https}, {@code jux},
     * {@code data}, and {@code about} schemes are allowed.
     *
     * @param url the URL to load
     * @throws IllegalArgumentException if the URL scheme is not allowed
     * @throws JuxHandleException       if the webview is not initialized
     */
    public void loadUrl(String url) {
        Objects.requireNonNull(url, "url");
        String lower = url.strip().toLowerCase();
        if (lower.startsWith("javascript:")) {
            throw new IllegalArgumentException("javascript: URLs are not allowed");
        }
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            if (scheme != null && !ALLOWED_URL_SCHEMES.contains(scheme.toLowerCase())) {
                throw new IllegalArgumentException("URL scheme not allowed: " + scheme);
            }
        } catch (IllegalArgumentException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("URL scheme")) throw e;
        }
        WebViewHandle wv = requireWebView();
        JuxLib.jux_webview_load_url(wv.segment(), url);
    }

    /**
     * Loads HTML content in the webview.
     *
     * @param html the HTML string to load
     * @throws JuxHandleException if the webview is not initialized
     */
    public void loadHtml(String html) {
        Objects.requireNonNull(html, "html");
        WebViewHandle wv = requireWebView();
        JuxLib.jux_webview_load_html(wv.segment(), html);
    }

    /**
     * Evaluates JavaScript in the webview.
     *
     * @param js the JavaScript code to evaluate
     * @throws JuxHandleException if the webview is not initialized
     */
    public void evaluateJs(String js) {
        Objects.requireNonNull(js, "js");
        WebViewHandle wv = requireWebView();
        JuxLib.jux_webview_evaluate_script(wv.segment(), js);
    }

    /**
     * Evaluates JavaScript in the webview from any thread (thread-safe).
     *
     * @param js the JavaScript code to evaluate
     * @throws JuxHandleException if the webview is not initialized
     */
    public void evaluateJsAsync(String js) {
        Objects.requireNonNull(js, "js");
        WebViewHandle wv = requireWebView();
        JuxLib.jux_webview_evaluate_script_main_thread(wv.segment(), js);
    }

    // ── Window Operations ───────────────────────────────────────

    /**
     * Requests focus for this window, bringing it to the foreground.
     */
    public void requestFocus() {
        ensureAlive();
        JuxLib.jux_window_request_focus(windowHandle.segment());
    }

    /**
     * Releases focus from this window.
     *
     * <p>On Windows this sets the foreground window to the desktop, effectively
     * removing keyboard focus from the window without minimizing it.
     * On Linux/X11 this lowers the window in the stacking order.
     * On macOS and Wayland this is currently a no-op.</p>
     */
    public void releaseFocus() {
        ensureAlive();
        JuxLib.jux_window_release_focus(windowHandle.segment());
    }

    /**
     * Centers the window on its current monitor.
     */
    public void center() {
        ensureAlive();
        JuxLib.jux_window_center(windowHandle.segment());
    }

    /**
     * Sets the size of this window.
     *
     * @param width  the width in logical pixels
     * @param height the height in logical pixels
     */
    public void setSize(double width, double height) {
        ensureAlive();
        this.width.set(width);
        this.height.set(height);
    }

    /**
     * Sets the position of this window.
     *
     * @param x the X position in logical pixels
     * @param y the Y position in logical pixels
     */
    public void setPosition(double x, double y) {
        ensureAlive();
        this.x.set(x);
        this.y.set(y);
    }

    /**
     * Sets the window icon from an {@link Image}.
     *
     * @param image the icon image
     */
    public void setIcon(Image image) {
        Objects.requireNonNull(image, "image");
        ensureAlive();
        JuxLib.jux_window_set_icon(windowHandle.segment(), image.getData());
    }

    // ── IPC ─────────────────────────────────────────────────────

    /**
     * Registers a command handler for IPC invocations from JavaScript.
     *
     * @param name    the command name (must match the JS invoke call)
     * @param handler the handler to invoke
     * @throws NullPointerException if {@code name} or {@code handler} is {@code null}
     */
    public void command(String name, CommandHandler<?> handler) {
        CommandDispatcher.register(nativeWindowId(), name, handler);
    }

    // ── Messaging (bidirectional fire-and-forget) ────────────────

    /**
     * Registers a listener for messages sent from JavaScript on the given channel.
     *
     * @param channel the message channel name; must not be {@code null}
     * @param handler the handler to invoke; must not be {@code null}
     * @return a registration that can be used to remove the handler
     */
    public MessageRegistration on(String channel, MessageHandler handler) {
        return messageDispatcher.on(channel, handler);
    }

    /**
     * Registers a one-time listener for messages on the given channel.
     *
     * @param channel the message channel name; must not be {@code null}
     * @param handler the handler to invoke; must not be {@code null}
     * @return a registration that can be used to remove the handler before it fires
     */
    public MessageRegistration once(String channel, MessageHandler handler) {
        return messageDispatcher.once(channel, handler);
    }

    /**
     * Registers a typed listener for messages. The JSON payload is automatically
     * deserialized to the given type.
     *
     * @param channel the message channel name; must not be {@code null}
     * @param type    the POJO class to deserialize to; must not be {@code null}
     * @param handler the typed handler; must not be {@code null}
     * @param <T>     the payload type
     * @return a registration that can be used to remove the handler
     */
    public <T> MessageRegistration on(String channel, Class<T> type, TypedMessageHandler<T> handler) {
        return messageDispatcher.on(channel, type, handler);
    }

    /**
     * Registers a typed listener with generic type support.
     *
     * @param channel the message channel name; must not be {@code null}
     * @param typeRef the type reference for generic types; must not be {@code null}
     * @param handler the typed handler; must not be {@code null}
     * @param <T>     the payload type
     * @return a registration that can be used to remove the handler
     */
    public <T> MessageRegistration on(String channel, TypeReference<T> typeRef, TypedMessageHandler<T> handler) {
        return messageDispatcher.on(channel, typeRef, handler);
    }

    /**
     * Registers a one-time typed listener.
     *
     * @param channel the message channel name; must not be {@code null}
     * @param type    the POJO class to deserialize to; must not be {@code null}
     * @param handler the typed handler; must not be {@code null}
     * @param <T>     the payload type
     * @return a registration that can be used to remove the handler before it fires
     */
    public <T> MessageRegistration once(String channel, Class<T> type, TypedMessageHandler<T> handler) {
        return messageDispatcher.once(channel, type, handler);
    }

    /**
     * Registers a one-time typed listener with generic type support.
     *
     * @param channel the message channel name; must not be {@code null}
     * @param typeRef the type reference for generic types; must not be {@code null}
     * @param handler the typed handler; must not be {@code null}
     * @param <T>     the payload type
     * @return a registration that can be used to remove the handler before it fires
     */
    public <T> MessageRegistration once(String channel, TypeReference<T> typeRef, TypedMessageHandler<T> handler) {
        return messageDispatcher.once(channel, typeRef, handler);
    }

    /**
     * Sends a fire-and-forget message to JavaScript on the given channel.
     *
     * @param channel the message channel name; must not be {@code null}
     * @param data    the payload to send; may be {@code null}
     */
    public void send(String channel, Object data) {
        Objects.requireNonNull(channel, "channel");
        WebViewHandle wv = webViewHandle;
        if (wv != null) {
            MemorySegment seg = wv.trySegment();
            if (seg != null) {
                String js = JsLiteral.call("window.__jux._dispatchMessage",
                        channel, JsonConverter.toJsonValue(data));
                JuxLib.jux_webview_evaluate_script_main_thread(seg, js);
            }
        }
    }

    /**
     * Returns the per-window message dispatcher. Used internally for routing
     * messages from the global {@code __jux_message} command to this window.
     *
     * @return the message dispatcher for this window
     */
    protected MessageDispatcher messageDispatcher() {
        return messageDispatcher;
    }

    // ── Event Handlers ──────────────────────────────────────────

    /**
     * Sets the handler called when the window close is requested.
     *
     * @param handler the close request handler, or {@code null} to remove
     */
    public void setOnCloseRequest(Runnable handler) {
        this.onCloseRequest = handler;
    }

    /**
     * Returns the current close request handler.
     *
     * @return the handler, or {@code null} if none set
     */
    public Runnable getOnCloseRequest() {
        return onCloseRequest;
    }

    /**
     * Registers a handler for the given window event type.
     *
     * @param eventType the event type to listen for
     * @param handler   the handler to invoke when the event fires
     */
    public void addEventHandler(EventType<WindowEvent> eventType, WindowEventHandler handler) {
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(handler, "handler");
        eventHandlers.add(new EventHandlerEntry(eventType, handler));
    }

    /**
     * Removes a previously registered handler for the given event type.
     *
     * @param eventType the event type
     * @param handler   the handler to remove
     */
    public void removeEventHandler(EventType<WindowEvent> eventType, WindowEventHandler handler) {
        eventHandlers.removeIf(e -> e.type == eventType && e.handler == handler);
    }

    /**
     * Fires a {@link WindowEvent} to all registered handlers whose event type
     * matches or is a parent of the given event's type.
     *
     * @param event the event to fire
     */
    protected void fireEvent(WindowEvent event) {
        EventType<?> firedType = event.getEventType();
        for (EventHandlerEntry entry : eventHandlers) {
            EventType<?> check = firedType;
            while (check != null) {
                if (check == entry.type) {
                    try {
                        entry.handler.handle(event);
                    } catch (Exception _) {
                    }
                    break;
                }
                check = check.getSuperType();
            }
        }
    }

    // ── Native Event Bridge ─────────────────────────────────────

    /** This window's native events, run in the order they arrived. */
    private final NativeEventQueue nativeEvents = new NativeEventQueue("jux-window-events");

    /**
     * Queues a native event for {@link #fireNativeEvent(int, String)} without blocking the caller (the native event
     * loop). This window's events run one at a time, in the order they were queued, so a later Resized never
     * overtakes an earlier one.
     *
     * @param eventTag the native event tag
     * @param payload  the event payload string, or {@code null}
     */
    public void queueNativeEvent(int eventTag, String payload) {
        nativeEvents.submit(() -> fireNativeEvent(eventTag, payload));
    }

    /**
     * Called by the event loop callback when a native event arrives.
     * Maps native event tags to {@link WindowEvent} types and updates
     * observable properties accordingly.
     *
     * <p>This method handles core events (Ready, CloseRequested, Resized,
     * Focused, Moved) and delegates state-related events (Maximized,
     * Minimized, Restored, Fullscreen) to {@link #onNativeEvent(int, String)}.</p>
     *
     * @param eventTag the native event tag
     * @param payload  the event payload string, or {@code null}
     */
    public void fireNativeEvent(int eventTag, String payload) {
        switch (eventTag) {
            case 0 -> { // Ready — page loaded, event loop is running
                eventLoopRunning = true;
                initDocument();
                onReady();
                fireEvent(new WindowEvent(WindowEvent.DOCUMENT_READY));
            }
            case 1 -> { // CloseRequested
                var closeEvent = new WindowEvent(WindowEvent.CLOSE_REQUEST);
                Runnable handler = onCloseRequest;
                if (handler != null) {
                    handler.run();
                }
                fireEvent(closeEvent);

                if (!closeEvent.isConsumed()) {
                    requestClose();
                }
            }
            case 10 -> { // Resized
                if (payload != null && !payload.isEmpty()) {
                    String[] parts = payload.split(",");
                    if (parts.length >= 2) {
                        try {
                            double w = Double.parseDouble(parts[0].trim());
                            double h = Double.parseDouble(parts[1].trim());
                            fromNative(() -> {
                                width.set(w);
                                height.set(h);
                            });
                        } catch (NumberFormatException ignored) {}
                    }
                }
                fireEvent(new WindowEvent(WindowEvent.RESIZED));
            }
            case 11 -> { // Focused
                boolean isFocused = "true".equalsIgnoreCase(payload);
                focused.setValue(isFocused);
                fireEvent(new WindowEvent(
                        isFocused ? WindowEvent.FOCUSED : WindowEvent.UNFOCUSED));
            }
            case 12 -> { // Moved
                if (payload != null && !payload.isEmpty()) {
                    String[] parts = payload.split(",");
                    if (parts.length >= 2) {
                        try {
                            double nx = Double.parseDouble(parts[0].trim());
                            double ny = Double.parseDouble(parts[1].trim());
                            fromNative(() -> {
                                x.set(nx);
                                y.set(ny);
                            });
                        } catch (NumberFormatException ignored) {}
                    }
                }
                fireEvent(new WindowEvent(WindowEvent.MOVED));
            }
            default -> onNativeEvent(eventTag, payload);
        }
    }

    /**
     * Hook for subclasses to handle native event tags that {@code BaseWindow}
     * does not process. Called for tags 13 (Maximized), 14 (Minimized),
     * 15 (Restored), 16 (Fullscreen), and any future unknown tags.
     *
     * <p>The default implementation does nothing.</p>
     *
     * @param eventTag the native event tag
     * @param payload  the event payload string, or {@code null}
     */
    protected void onNativeEvent(int eventTag, String payload) {
        // default: no-op — subclasses override for state events
    }

    /**
     * Hook called after document initialization on the Ready event (tag 0),
     * before the {@code DOCUMENT_READY} event fires.
     *
     * <p>Subclasses override this to perform post-ready setup such as
     * creating snap layout overlays or applying buffered state.</p>
     *
     * <p>The default implementation does nothing.</p>
     */
    @SuppressWarnings("restricted")
    protected void onReady() {
        if (isCustomChrome()) {
            JuxLib.jux_chrome_create_overlay();
        }
    }

    /**
     * Called when the window should close. Subclasses override to customize
     * close behavior (e.g., checking implicitExit, signaling a latch).
     *
     * <p>The default implementation calls {@link #close()}.</p>
     */
    public void requestClose() {
        close();
    }

    /**
     * Initializes the {@link Document} proxy after the webview content is ready.
     */
    private void initDocument() {
        WebViewHandle wv = webViewHandle;
        if (wv == null) return;
        MemorySegment wvSeg = wv.trySegment();
        if (wvSeg == null) return;
        if (document.getValue() != null) {
            return;
        }

        JuxLib.jux_webview_evaluate_script_main_thread(wvSeg, DOM_EVENT_BRIDGE_JS);
        JuxLib.jux_webview_evaluate_script_main_thread(wvSeg, MESSAGE_BRIDGE_JS);
        // Inject network intercept bridge (wraps fetch/XHR for interceptor chain)
        JuxLib.jux_webview_evaluate_script_main_thread(wvSeg, NET_INTERCEPT_BRIDGE_JS);
        // Inject i18n bridge if i18n is configured
        if (I18n.isConfigured()) {
            JuxLib.jux_webview_evaluate_script_main_thread(wvSeg, I18N_BRIDGE_JS);
        }
        MessageDispatcher.installReservedCommand(() -> messageDispatcher);

        onDocumentInit(wv);

        Document doc = DomFactory.createDocument(
                js -> {
                    WebViewHandle w = webViewHandle;
                    if (w != null) {
                        MemorySegment seg = w.trySegment();
                        if (seg != null) {
                            JuxLib.jux_webview_evaluate_script_main_thread(seg, js);
                        }
                    }
                },
                js -> {
                    String readId = DomFactory.generateReadId();
                    return DomFactory.executeRead(readId, js, wrappedJs -> {
                        WebViewHandle w = webViewHandle;
                        if (w != null) {
                            MemorySegment seg = w.trySegment();
                            if (seg != null) {
                                JuxLib.jux_webview_evaluate_script_main_thread(seg, wrappedJs);
                            }
                        }
                    });
                }
        );
        if (resourceDir != null) {
            DomFactory.setResourceDir(doc, resourceDir);
        }
        document.setValue(doc);

        // Push initial i18n translations to the WebView
        pushI18nUpdate();
    }

    /**
     * Pushes the current i18n translations and locale to this window's
     * WebView via the {@code __jux_i18n_update} message channel.
     *
     * <p>Called after document initialization and whenever the locale changes.
     * If i18n is not configured, this method does nothing.</p>
     */
    public void pushI18nUpdate() {
        I18n i18n = I18n.getInstanceOrNull();
        if (i18n == null) {
            return;
        }
        // Atomic snapshot ensures locale and entries are consistent
        I18n.Snapshot snapshot = i18n.getSnapshot();
        Map<String, Object> payload = Map.of(
                "locale", snapshot.locale().toLanguageTag(),
                "entries", snapshot.entries()
        );
        send(Signals.I18N_UPDATE, payload);
    }

    /**
     * Hook called during document initialization, after the DOM event bridge
     * and message bridge have been injected but before the Document proxy
     * is created. Subclasses can inject additional JavaScript here.
     *
     * <p>The default implementation does nothing.</p>
     *
     * @param wv the active webview handle
     */
    @SuppressWarnings({"exports", "restricted"})
    protected void onDocumentInit(WebViewHandle wv) {
        // Inject the hit-test bridge if custom chrome is enabled
        if (isCustomChrome() && wv != null) {
            MemorySegment seg = wv.trySegment();
            if (seg != null) {
                JuxLib.jux_webview_evaluate_script_main_thread(seg, HIT_TEST_BRIDGE_JS);
            }
        }
    }

    // ── Emit (Java → JS events) ─────────────────────────────────

    /**
     * Emits a named event to the webview's JavaScript.
     *
     * @param event   the event name
     * @param payload the payload object (will be JSON-serialized)
     */
    public void emit(String event, Object payload) {
        Objects.requireNonNull(event, "event");
        WebViewHandle wv = webViewHandle;
        if (wv != null) {
            MemorySegment seg = wv.trySegment();
            if (seg != null) {
                String escapedEvent = JsLiteral.escape(event);
                String escapedPayload = JsLiteral.escape(
                        payload != null ? payload.toString() : "null");
                String js = com.xss.it.jux.ui.js.JsSnippets.emitEvent(escapedEvent, escapedPayload);
                JuxLib.jux_webview_evaluate_script_main_thread(seg, js);
            }
        }
    }

    // ── Network Interceptor Chain ───────────────────────────────

    /**
     * Returns the network interceptor chain for this window.
     *
     * @return the network interceptor chain
     */
    public NetworkInterceptorChain getNetworkInterceptorChain() {
        return networkChain;
    }

    // ── Hit Test (default) ──────────────────────────────────────

    /**
     * Hit-test callback invoked by the native WndProc. Returns the hit-test
     * code for the given client-relative DIP coordinates.
     *
     * <p>The default implementation returns {@link HitTestRegion.HitTestResult#CLIENT CLIENT}
     * for all points. {@link xss.it.jux.ui.gui.Window Window} overrides this
     * with full custom chrome hit-test logic.</p>
     *
     * @param px              the x-coordinate in DIP (client-relative)
     * @param py              the y-coordinate in DIP (client-relative)
     * @param isOnResizeBorder {@code true} if the point is on the top resize border
     * @return the hit-test code
     */
    protected int hitTest(double px, double py, boolean isOnResizeBorder) {
        try {
            if (isOnResizeBorder) {
                return HitTestRegion.HitTestResult.TOP.getCode();
            }

            boolean isOnTitleBar = py < titleBarHeight;

            if (isOnTitleBar) {
                // Check hit spots — first match wins
                for (HitSpot spot : hitSpots) {
                    if (spot.contains(px, py)) {
                        return spot.getHitResult().getCode();
                    }
                }

                // Check static regions as fallback
                List<HitTestRegion> regions = this.hitTestRegions;
                for (int i = 0, n = regions.size(); i < n; i++) {
                    HitTestRegion r = regions.get(i);
                    if (r.result() != HitTestRegion.HitTestResult.CAPTION
                            && r.contains(px, py)) {
                        return r.result().getCode();
                    }
                }

                // On titlebar but not on a button — draggable caption
                return HitTestRegion.HitTestResult.CAPTION.getCode();
            }

            // Below titlebar — normal client area
            return HitTestRegion.HitTestResult.CLIENT.getCode();

        } catch (Exception e) {
            return isOnResizeBorder
                ? HitTestRegion.HitTestResult.TOP.getCode()
                : HitTestRegion.HitTestResult.CLIENT.getCode();
        }
    }

    // ── Lifecycle ───────────────────────────────────────────────

    /**
     * Closes this window and releases all native resources.
     *
     * <p>This is a <strong>destructive</strong> operation — the native
     * window is destroyed and cannot be re-shown. Use {@link #setVisible(boolean)
     * setVisible(false)} (or a subclass's {@code hide()} method) to temporarily
     * hide a window while keeping it alive.</p>
     *
     * <p>If the window is currently showing, fires
     * {@link WindowEvent#WINDOW_HIDING} and {@link WindowEvent#WINDOW_HIDDEN}
     * before destroying the native resources.</p>
     */
    @Override
    @SuppressWarnings("restricted")
    public void close() {
        // Ensure only one thread executes the close body — prevents the
        // TOCTOU race where two concurrent close() calls both pass the
        // isAlive() check and then one operates on a freed handle.
        if (!closeGuard.compareAndSet(false, true)) {
            return;
        }
        if (windowHandle == null || !windowHandle.isAlive()) {
            return;
        }
        // Clear all pending IPC requests for this webview BEFORE closing.
        // In-flight IPC handlers on virtual threads hold stale webview
        // pointers — if they call jux_ipc_respond after the native window
        // is destroyed, the access violation crashes the JVM.
        WebViewHandle wv = webViewHandle;
        if (wv != null) {
            MemorySegment wvSeg = wv.trySegment();
            if (wvSeg != null) {
                JuxLib.jux_ipc_clear_pending(wvSeg);
            }
        }
        // Use trySegment() to atomically check liveness + get segment,
        // eliminating the TOCTOU race if another thread disposes the handle.
        MemorySegment seg = windowHandle.trySegment();
        if (seg == null) return;
        // Fire visibility events if the window is currently showing
        if (showing.getValue()) {
            fireEvent(new WindowEvent(WindowEvent.WINDOW_HIDING));
            showing.setValue(false);
            fireEvent(new WindowEvent(WindowEvent.WINDOW_HIDDEN));
        }
        if (windowHandle.isAlive()) {
            JuxLib.jux_window_close_async(seg);
        }
        // Release Java-side handles so this window cannot be double-closed.
        // The Rust event loop thread now owns the native resources and will
        // free them when it processes the CloseWindow event. Releasing here
        // makes isAlive() return false, preventing the exit handler from
        // sending a second close to already-freed memory.
        releaseWebViewHandle();
        releaseWindowHandle();
    }

    /**
     * Returns the native window handle as a {@link MemorySegment}.
     *
     * <p><strong>Internal API</strong> — accessed by framework components
     * via {@link WindowAccessor}.</p>
     *
     * @return the native window segment
     * @throws IllegalStateException if the window handle is closed
     */
    @SuppressWarnings("restricted")
    protected MemorySegment nativeWindowSegment() {
        return windowHandle.segment();
    }

    /**
     * Returns the native window pointer address. Used internally for
     * per-window IPC routing and registry lookups.
     *
     * @return the native pointer address, or {@code 0} if not initialized
     */
    protected long nativeWindowId() {
        return windowHandle != null ? windowHandle.ptr() : 0L;
    }

    /**
     * Relinquishes ownership of the native window handle without calling
     * the destructor. Used by {@link xss.it.jux.ui.dialog.Dialog Dialog}
     * when the native event loop thread takes responsibility for freeing
     * the window on {@code CloseWindow}.
     *
     * <p>After this call, {@link #isAlive()} returns {@code false} and
     * {@link #dispose()} will skip the native destruction.</p>
     */
    public void releaseWindowHandle() {
        if (windowHandle != null) {
            savedWindowPtr = windowHandle.ptr();
            windowHandle.release();
        }
    }

    /**
     * Relinquishes ownership of the native webview handle without calling
     * the destructor. Used together with {@link #releaseWindowHandle()} when
     * the native event loop thread takes responsibility for freeing both
     * the webview and the window.
     */
    public void releaseWebViewHandle() {
        if (webViewHandle != null) {
            savedWebViewPtr = webViewHandle.ptr();
            webViewHandle.release();
        }
    }

    /**
     * Returns the current webview handle, or {@code null} if not initialized.
     * Exposed to subclasses for custom chrome and other webview interactions.
     *
     * @return the webview handle, or {@code null}
     */
    protected WebViewHandle webViewHandle() {
        return webViewHandle;
    }

    /**
     * Returns the internal document wrapper. Exposed to subclasses so they
     * can read the current document value directly.
     *
     * @return the document wrapper
     */
    protected ReadOnlyObjectWrapper<Document> documentWrapper() {
        return document;
    }

    /**
     * Disposes of all native resources. Called after the event loop exits.
     *
     * <p>Handles that have been {@linkplain WindowHandle#release() released}
     * (pointer already zeroed) are still unregistered from Java-side
     * registries using the saved pointer values.</p>
     */
    public void dispose() {
        // Clean up chrome state — unregister from hit-test map to prevent
        // memory leaks and callbacks firing on this disposed window.
        long htId = hitTestId;
        if (htId != 0) {
            UpcallRegistry.unregisterHitTestWindow(htId);
            hitTestId = 0;
        }
        hitTestRegions = List.of();
        hitTestStub = null;

        // Snapshot pointer values before any close/release zeros them.
        // Needed for registry unregistration when handles were pre-released
        // (e.g., Dialog delegates native cleanup to the Rust event loop thread).
        long wvPtr = webViewHandle != null ? webViewHandle.ptr() : 0L;
        long winPtr = windowHandle != null ? windowHandle.ptr() : 0L;

        // Fall back to saved values if handles were already released
        if (wvPtr == 0L && savedWebViewPtr != 0L) {
            wvPtr = savedWebViewPtr;
        }
        if (winPtr == 0L && savedWindowPtr != 0L) {
            winPtr = savedWindowPtr;
        }

        // Unregister from Java-side registries
        if (wvPtr != 0L) {
            WebViewRegistry.unregister(wvPtr);
        }
        if (winPtr != 0L) {
            CommandDispatcher.unregisterWindow(winPtr);
            WindowRegistry.unregister(winPtr);
        }

        Document doc = document != null ? document.getValue() : null;
        if (doc != null) {
            DomFactory.cleanup(doc);
        } else {
            DomFactory.cleanup();
        }
        if (webViewHandle != null) {
            webViewHandle.close();
            webViewHandle = null;
        }
        if (windowHandle != null && windowHandle.isAlive()) {
            windowHandle.close();
        }
    }

    /**
     * Returns {@code true} if the window's native handle is still alive.
     *
     * @return {@code true} if the window is alive
     */
    public boolean isAlive() {
        return windowHandle != null && windowHandle.isAlive();
    }

    // ── Internals ───────────────────────────────────────────────

    /**
     * Ensures the window handle is alive, throwing if it has been closed.
     *
     * @throws JuxHandleException if the window has been closed
     */
    protected void ensureAlive() {
        if (windowHandle == null || !windowHandle.isAlive()) {
            throw JuxHandleException.closed("Window");
        }
    }

    /**
     * Returns the webview handle, auto-initializing if needed.
     *
     * @return the webview handle
     * @throws JuxHandleException if the webview cannot be initialized
     */
    protected WebViewHandle requireWebView() {
        if (webViewHandle == null) {
            initWebView(devToolsEnabled.getValue());
        }
        WebViewHandle wv = webViewHandle;
        if (wv == null || !wv.isAlive()) {
            throw JuxHandleException.closed("WebView");
        }
        return wv;
    }

    /**
     * Internal record pairing an event type with its handler.
     *
     * @param type    the event type
     * @param handler the handler
     */
    private record EventHandlerEntry(EventType<WindowEvent> type, WindowEventHandler handler) {}

    /**
     * Loads a classpath resource and returns its content as a string.
     *
     * @param name the resource path
     * @return the resource content as a UTF-8 string
     * @throws ExceptionInInitializerError if the resource cannot be found or read
     */
    private static String loadResource(String name) {
        try (InputStream in = BaseWindow.class.getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException("Missing classpath resource: " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }
}
