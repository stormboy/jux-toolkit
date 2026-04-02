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

package xss.it.jux.ui.gui;

import com.xss.it.jux.ui.BaseWindow;
import com.xss.it.jux.ui.WindowRegistry;
import com.xss.it.jux.ui.ffi.JuxLib;
import com.xss.it.jux.ui.handle.WindowAccessor;
import com.xss.it.jux.ui.handle.WindowHandle;
import com.xss.it.jux.ui.handle.WindowInitializer;
import com.xss.it.jux.ui.js.JsSnippets;
import com.xss.it.jux.ui.lifecycle.AppHandleHolder;
import xss.it.jux.base.collections.JuxCollections;
import xss.it.jux.base.collections.ObservableList;
import xss.it.jux.base.property.BooleanProperty;
import xss.it.jux.base.property.ObjectProperty;
import xss.it.jux.base.property.SimpleBooleanProperty;
import xss.it.jux.base.property.SimpleObjectProperty;
import xss.it.jux.ui.Platform;
import xss.it.jux.ui.animation.PauseTransition;
import xss.it.jux.ui.gui.events.WindowEvent;
import xss.it.jux.ui.gui.misc.Signals;
import xss.it.jux.ui.gui.misc.WindowState;

import java.lang.foreign.MemorySegment;
import java.time.Duration;
import java.util.Objects;

/**
 * A top-level native window with an embedded webview.
 *
 * <p>{@code Window} is the primary UI surface in the Jux toolkit. It extends
 * {@link BaseWindow} with window state management (maximize, minimize,
 * fullscreen), custom chrome (borderless titlebar with snap layout support),
 * context menu control, browser accelerator keys, and event loop buffering.</p>
 *
 * <h3>Property-driven API</h3>
 * <p>Window properties like title, width, height, and visibility are exposed
 * as observable properties. Changes to these properties are automatically
 * synchronized with the native window on the UI thread.</p>
 *
 * <h3>Document access</h3>
 * <p>The embedded webview exposes a {@link xss.it.jux.dom.Document Document}
 * via {@link #documentProperty()}. The document provides DOM manipulation,
 * JavaScript evaluation, and component mounting capabilities.</p>
 *
 * <h3>IPC</h3>
 * <p>Register command handlers via {@link #command(String, xss.it.jux.ui.ipc.CommandHandler)}
 * to handle messages from JavaScript running in the webview.</p>
 *
 * <h3>Thread safety</h3>
 * <p>Property setters that modify the native window must be called on the UI
 * thread. Use {@link xss.it.jux.ui.Platform#runLater(Runnable)} or
 * {@link xss.it.jux.ui.Platform#runAndWait(Runnable)} to schedule work
 * from background threads.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@SuppressWarnings("exports")
public class Window extends BaseWindow {

    // ── Global Window List ──────────────────────────────────────

    /**
     * Observable list of all currently showing {@code Window} instances.
     * Maintained internally — windows are added after {@link WindowEvent#WINDOW_SHOWN}
     * and removed after {@link WindowEvent#WINDOW_HIDDEN} or on close.
     */
    private static final ObservableList<Window> showingWindows =
            JuxCollections.observableArrayList();

    /**
     * Unmodifiable view of the showing windows list, returned by
     * {@link #getWindows()}.
     */
    private static final ObservableList<Window> unmodifiableShowingWindows =
            JuxCollections.unmodifiableObservableList(showingWindows);

    /**
     * Returns an unmodifiable observable list of all currently showing
     * {@code Window} instances in the application.
     *
     * <p>The list is updated automatically as windows are shown and hidden.
     * Register a {@link xss.it.jux.base.collections.ListChangeListener
     * ListChangeListener} to be notified when windows appear or disappear.</p>
     *
     * <p>This list includes only {@code Window} instances — dialogs are
     * not included.</p>
     *
     * @return an unmodifiable observable list of showing windows
     */
    public static ObservableList<Window> getWindows() {
        return unmodifiableShowingWindows;
    }

    // ── Owner ───────────────────────────────────────────────────

    /**
     * The optional owner window. When set, this window stays in front of
     * the owner in the Z-order (via native HWND ownership on Windows).
     */
    private volatile Window owner;

    // ── Window State ────────────────────────────────────────────

    /** The consolidated window state (NORMAL, MAXIMIZED, ICONIFIED, FULL_SCREEN). */
    private SimpleObjectProperty<WindowState> windowState;

    // ── Event Loop State ─────────────────────────────────────────

    /**
     * Buffered visibility request set before the event loop starts.
     * {@code null} means no pending change. Applied on the Ready event.
     */
    private volatile Boolean pendingVisible = null;

    /**
     * Buffered window state request set before the event loop starts.
     * {@code null} means no pending change. Applied on the Ready event.
     */
    private volatile WindowState pendingWindowState = null;

    /**
     * Whether the default browser context menu (Reload, Inspect, etc.) is enabled.
     * Default is {@code true}. Set to {@code false} to suppress the native browser
     * right-click menu.
     */
    private SimpleBooleanProperty defaultContextMenuEnabled;

    /**
     * Whether browser accelerator keys (F5 reload, Ctrl+R, etc.) are enabled.
     * Default is {@code true}.
     */
    private SimpleBooleanProperty browserAcceleratorKeysEnabled;

    // ── Construction ────────────────────────────────────────────

    /**
     * Creates a new {@code Window} with its own native window and
     * event loop thread.
     *
     * <p>If the application has been launched (i.e., the native toolkit is
     * initialized), the constructor automatically creates a native window
     * on a dedicated OS thread. The returned window is fully functional —
     * set its title, size, and content, then call {@link #show()}.</p>
     *
     * <p>If the toolkit is not yet initialized (e.g., during
     * {@link xss.it.jux.ui.Application Application} bootstrap), the window
     * is created without a native handle. The framework injects the handle
     * later via {@link #initHandle(WindowHandle)}.</p>
     *
     * <h3>Example</h3>
     * <pre>{@code
     * Thread.ofVirtual().start(() -> {
     *     var win = new Window();
     *     win.setTitle("My Window");
     *     win.setSize(800, 600);
     *     win.initWebView(true);
     *     win.loadHtml("<html>...</html>");
     *     win.show();
     * });
     * }</pre>
     *
     * <p><strong>Threading:</strong> when creating a secondary window at
     * runtime, the constructor blocks the calling thread while the native
     * window is created. Call it from a virtual thread or background
     * thread — never from the UI thread.</p>
     */
    @SuppressWarnings("this-escape")
    public Window() {
        super();
        initWindowProperties();
    }

    /**
     * {@inheritDoc}
     *
     * <p>For secondary windows created via {@code new Window()}, this
     * method lazily creates the native window on a dedicated OS thread
     * the first time any operation requires the handle (setTitle, setSize,
     * show, initWebView, etc.).</p>
     */
    @Override
    @SuppressWarnings("restricted")
    protected void ensureAlive() {
        // Synchronized to prevent two threads from creating two native
        // windows for the same Window object (e.g., concurrent show() calls).
        synchronized (this) {
            if (!isAlive() && AppHandleHolder.isInitialized()) {
                var appHandle = AppHandleHolder.get();
                var winSegment = JuxLib.jux_window_create_on_thread(appHandle.segment());
                var winHandle = WindowHandle.fromSegment(winSegment);
                WindowInitializer.initHandle(this, winHandle);
                // Push property values that were set before the native handle
                // existed (e.g., setTitle, setSize called on a new Window()
                // before the first ensureAlive trigger). Only needed for lazy
                // secondary windows — the primary window gets its properties
                // set after initHandle via start(), so listeners handle it.
                syncPropertiesToNative();
                // Apply owner if set before the handle existed
                if (owner != null && owner.isAlive()) {
                    MemorySegment ownerSeg = WindowAccessor.getNativeSegment(owner);
                    if (ownerSeg != null) {
                        JuxLib.jux_window_set_owner(nativeWindowSegment(), ownerSeg);
                        WindowRegistry.registerOwnership(nativeWindowId(), ownerSeg.address());
                    }
                }
            }
        }
        super.ensureAlive();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Also sets up window-specific property listeners for state
     * management and event loop buffering.</p>
     */
    @Override
    protected void initHandle(WindowHandle handle) {
        super.initHandle(handle);
        setupWindowListeners();
    }

    /**
     * Initializes window-specific properties with default values.
     */
    private void initWindowProperties() {
        this.windowState = new SimpleObjectProperty<>(this, "windowState", WindowState.NORMAL);
        this.defaultContextMenuEnabled = new SimpleBooleanProperty(this, "defaultContextMenuEnabled", true);
        this.browserAcceleratorKeysEnabled = new SimpleBooleanProperty(this, "browserAcceleratorKeysEnabled", true);

        // Maintain the global showing windows list based on actual visibility.
        // Synchronized to prevent ConcurrentModificationException when
        // multiple windows show/hide concurrently from different threads.
        showingProperty().addListener((obs, wasShowing, isNowShowing) -> {
            synchronized (showingWindows) {
                if (isNowShowing) {
                    if (!showingWindows.contains(this)) {
                        showingWindows.add(this);
                    }
                } else {
                    showingWindows.remove(this);
                }
            }
        });
    }

    /**
     * Sets up change listeners for window-specific properties.
     */
    private void setupWindowListeners() {
        // windowState drives native state when set programmatically.
        windowState.addListener((obs, oldState, newState) -> {
            if (updatingFromNative || !isAlive() || newState == null) {
                return;
            }
            if (!eventLoopRunning) {
                pendingWindowState = newState;
                return;
            }
            applyWindowState(oldState, newState);
        });
    }

    // ── Owner ───────────────────────────────────────────────────

    /**
     * Returns the owner window, or {@code null} if this window has no owner.
     *
     * @return the owner window, or {@code null}
     */
    public Window getOwner() {
        return owner;
    }

    /**
     * Sets the owner window. When set, this window stays in front of the
     * owner in the Z-order via native HWND ownership on Windows.
     *
     * <p>Pass {@code null} to clear ownership. The owner can be changed
     * at any time, including after the window is showing.</p>
     *
     * <p>When this window is closed, the owner→child relationship is
     * automatically cleaned up.</p>
     *
     * @param owner the owner window, or {@code null} to clear
     */
    @SuppressWarnings("restricted")
    public void setOwner(Window owner) {
        Window old = this.owner;
        this.owner = owner;

        if (isAlive()) {
            // Unregister old ownership
            if (old != null) {
                WindowRegistry.unregisterOwnership(nativeWindowId());
            }
            // Register new ownership (native HWND + Java registry)
            if (owner != null && owner.isAlive()) {
                MemorySegment ownerSeg = WindowAccessor.getNativeSegment(owner);
                if (ownerSeg != null) {
                    JuxLib.jux_window_set_owner(nativeWindowSegment(), ownerSeg);
                    WindowRegistry.registerOwnership(nativeWindowId(), ownerSeg.address());
                }
            } else {
                JuxLib.jux_window_set_owner(nativeWindowSegment(), MemorySegment.NULL);
            }
        }
    }

    // ── Visibility (override with buffering) ────────────────────

    /**
     * {@inheritDoc}
     *
     * <p>Before the event loop starts, visibility changes are buffered
     * and applied when the Ready event fires.</p>
     */
    @Override
    protected void onVisibilityChanged(boolean visible) {
        if (!isAlive()) return;
        if (eventLoopRunning) {
            super.onVisibilityChanged(visible);
        } else {
            pendingVisible = visible;
        }
    }

    /**
     * Shows the window. If the webview has not been initialized yet,
     * it is automatically initialized with DevTools enabled based on
     * the {@link #devToolsEnabledProperty()}.
     */
    public void show() {
        if (webViewHandle() == null) {
            initWebView(devToolsEnabledProperty().getValue());
        }
        setVisible(true);
        // Secondary windows (created at runtime via new Window()) have their
        // own event loop thread but never receive the native Ready event
        // (tag 0) — that only fires for the primary window in jux_run_loop.
        // Simulate it so the Document proxy is initialized and buffered
        // visibility/state are applied via onReady().
        // Skip for the primary window — it gets Ready naturally from Rust
        // after the webview content finishes loading (no premature show).
        if (getDocument() == null && this != WindowRegistry.getPrimary()) {
            fireNativeEvent(0, null);
        }
    }

    /**
     * Hides the window. Equivalent to {@code setVisible(false)}.
     */
    public void hide() {
        setVisible(false);
    }

    // ── Window State ─────────────────────────────────────────────

    /**
     * Returns the window state property.
     *
     * @return the window state property
     */
    public ObjectProperty<WindowState> windowStateProperty() {
        return windowState;
    }

    /**
     * Returns the current window state.
     *
     * @return the current {@link WindowState}
     */
    public WindowState getWindowState() {
        return windowState.getValue();
    }

    /**
     * Sets the window state, driving the native window to the given state.
     *
     * @param state the desired state
     */
    public void setWindowState(WindowState state) {
        windowState.setValue(state);
    }

    /**
     * Returns whether this window is in fullscreen mode.
     *
     * @return {@code true} if fullscreen
     */
    public boolean isFullscreen() {
        return windowState.getValue() == WindowState.FULL_SCREEN;
    }

    /**
     * Sets whether this window is in fullscreen mode.
     *
     * @param value {@code true} for fullscreen, {@code false} to restore
     */
    public void setFullscreen(boolean value) {
        setWindowState(value ? WindowState.FULL_SCREEN : WindowState.NORMAL);
    }

    /**
     * Returns whether this window is currently maximized.
     *
     * @return {@code true} if maximized
     */
    public boolean isMaximized() {
        return windowState.getValue() == WindowState.MAXIMIZED;
    }

    /**
     * Returns whether this window is currently minimized (iconified).
     *
     * @return {@code true} if minimized
     */
    public boolean isMinimized() {
        return windowState.getValue() == WindowState.ICONIFIED;
    }

    /**
     * Minimizes (iconifies) the window.
     */
    public void minimize() {
        setWindowState(WindowState.ICONIFIED);
    }

    /**
     * Maximizes the window, or restores it if already maximized.
     */
    public void maximize() {
        if (getWindowState() == WindowState.MAXIMIZED) {
            setWindowState(WindowState.NORMAL);
        } else {
            setWindowState(WindowState.MAXIMIZED);
        }
    }

    /**
     * Applies a window state transition to the native window.
     * Must only be called when the event loop is running.
     */
    @SuppressWarnings("restricted")
    private void applyWindowState(WindowState oldState, WindowState newState) {
        MemorySegment seg = nativeWindowSegment();
        switch (newState) {
            case NORMAL -> {
                if (oldState == WindowState.MAXIMIZED) {
                    JuxLib.jux_window_maximize_async(seg);
                } else if (oldState == WindowState.ICONIFIED) {
                    JuxLib.jux_window_set_visible(seg, true);
                } else if (oldState == WindowState.FULL_SCREEN) {
                    JuxLib.jux_window_set_fullscreen(seg, false);
                }
            }
            case MAXIMIZED -> JuxLib.jux_window_maximize_async(seg);
            case ICONIFIED -> JuxLib.jux_window_minimize_async(seg);
            case FULL_SCREEN -> JuxLib.jux_window_set_fullscreen(seg, true);
        }
    }

    /**
     * Defers the maximize transition for a custom-chrome window.
     *
     * <p>Shows the window in its normal state first, then schedules a
     * maximize after a 600ms pause. This avoids a broken opening
     * animation that occurs when a custom-chrome window is maximized
     * before it has been shown on screen.</p>
     */
    private void deferMaximize() {
        var pause = new PauseTransition(Duration.ofMillis(60));
        pause.setOnFinished(() -> {
            if (isAlive()) {
                applyWindowState(WindowState.NORMAL, WindowState.MAXIMIZED);
            }
        });
        pause.play();
    }

    // ── requestClose (with implicitExit) ────────────────────────

    /**
     * Requests the window to close.
     *
     * <p>Before closing, all dialogs owned by this window are dismissed.
     * This prevents orphaned dialogs and avoids native HWND cascading
     * destruction issues on Windows.</p>
     *
     * <p><b>Primary window:</b> respects the
     * {@link xss.it.jux.ui.Platform#isImplicitExit()} setting.
     * When {@code implicitExit} is {@code true} (default), closing the
     * primary window exits the application. When {@code false}, the
     * primary window is hidden instead (for system tray apps).</p>
     *
     * <p><b>Secondary windows:</b> always close normally. A secondary
     * window closing never triggers application exit.</p>
     */
    @Override
    public void requestClose() {
        // Dismiss all dialogs owned by this window before closing.
        // Dialog.close() delegates to dismiss(), which unblocks any
        // thread waiting in showAndWait() and triggers clean disposal.
        dismissOwnedDialogs();

        if (this == WindowRegistry.getPrimary()) {
            if (Platform.isImplicitExit()) {
                // Primary window close + implicitExit → exit app
                Platform.exit();
            } else {
                // Primary window close + !implicitExit → hide (tray icon pattern)
                hide();
            }
        } else {
            // Secondary window — just close, never exit
            close();
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>Also clears native HWND ownership before destroying the window
     * to prevent the OS from cascading {@code WM_DESTROY} to child windows
     * on the wrong thread.</p>
     */
    @Override
    @SuppressWarnings("restricted")
    public void close() {
        // Clear ownership before destruction
        if (owner != null && isAlive()) {
            try {
                JuxLib.jux_window_set_owner(nativeWindowSegment(), MemorySegment.NULL);
            } catch (Exception _) { }
            WindowRegistry.unregisterOwnership(nativeWindowId());
            owner = null;
        }
        super.close();
    }

    /**
     * Dismisses all dialogs that are owned by this window.
     *
     * <p>First clears native HWND ownership for every child
     * <b>synchronously</b>, then closes each one. Clearing ownership
     * before any destruction is critical on Windows: HWND ownership
     * causes the OS to cascade {@code WM_DESTROY} to owned windows on
     * the <em>owner's</em> thread. Since dialog WebView2 instances were
     * created on the dialog's own thread, receiving a destroy message
     * on the wrong thread causes a WebView2 use-after-free crash.</p>
     */
    @SuppressWarnings("restricted")
    private void dismissOwnedDialogs() {
        var childPtrs = WindowRegistry.getChildren(nativeWindowId());
        if (childPtrs.isEmpty()) return;

        // Phase 1: clear native HWND ownership for ALL children first.
        // This MUST complete before any window destruction so that
        // Windows does not cascade WM_DESTROY to owned dialog HWNDs.
        for (long childPtr : childPtrs) {
            try {
                JuxLib.jux_window_set_owner(
                        MemorySegment.ofAddress(childPtr), MemorySegment.NULL);
            } catch (Exception _) {
                // Best-effort — the dialog may already be partially torn down
            }
        }

        // Phase 2: dismiss (close) each child dialog.
        for (long childPtr : childPtrs) {
            BaseWindow child = WindowRegistry.get(childPtr);
            if (child != null) {
                try { child.close(); } catch (Exception _) { }
            }
        }
    }

    // ── startDrag ───────────────────────────────────────────────

    /**
     * Initiates a window drag from the current mouse position.
     */
    public void startDrag() {
        ensureAlive();
        JuxLib.jux_window_drag_async(nativeWindowSegment());
    }

    // ── Window-specific Chrome Controls ────────────────────────────

    /**
     * Binds an HTML element to the native <b>minimize</b> button.
     *
     * @param elementId the HTML element {@code id}
     */
    public void setMinimizeControl(String elementId) {
        Objects.requireNonNull(elementId, "elementId");
        addHitSpot(HitSpot.minimize(elementId));
        registerChromeSignal(elementId, "minimize", Signals.MINIMIZE, this::minimize);
    }

    /**
     * Binds an HTML element to the native <b>maximize / restore</b> button.
     *
     * @param elementId the HTML element {@code id}
     */
    public void setMaximizeControl(String elementId) {
        Objects.requireNonNull(elementId, "elementId");
        addHitSpot(HitSpot.maximize(elementId));
        registerChromeSignal(elementId, "maximize", Signals.MAXIMIZE, this::maximize);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Also hooks window state changes for hit-spot updates.</p>
     */
    @Override
    public void setCustomChrome(boolean enabled) {
        super.setCustomChrome(enabled);
        if (enabled) {
            windowState.addListener((obs, oldS, newS) -> updateChromeHitSpots());
        }
    }

    /**
     * Triggers a debounced hit-spot refresh on state changes.
     */
    private void updateChromeHitSpots() {
        if (isCustomChrome() && !getHitSpots().isEmpty()) {
            // The base class startChromePolling hooks width and document.
            // Window also needs to refresh on state changes.
            widthProperty().getValue(); // trigger is in base, this is just for clarity
        }
    }

    // ── Default Context Menu ──────────────────────────────────────

    /**
     * The property controlling whether the browser's default context menu is shown.
     *
     * @return the default context menu enabled property
     */
    public BooleanProperty defaultContextMenuEnabledProperty() {
        return defaultContextMenuEnabled;
    }

    /**
     * Returns whether the browser's default context menu is enabled.
     *
     * @return {@code true} if the browser context menu is shown on right-click
     */
    public boolean isDefaultContextMenuEnabled() {
        return defaultContextMenuEnabled.getValue();
    }

    /**
     * Enables or disables the browser's default context menu.
     *
     * @param enabled {@code true} to show the browser menu, {@code false} to suppress it
     */
    public void setDefaultContextMenuEnabled(boolean enabled) {
        defaultContextMenuEnabled.setValue(enabled);
        evaluateJsAsync(enabled ? JsSnippets.CONTEXT_MENU_ENABLE : JsSnippets.CONTEXT_MENU_DISABLE);
    }

    // ── Browser Accelerator Keys ──────────────────────────────────

    /**
     * The property controlling whether browser accelerator keys are active.
     *
     * @return the browser accelerator keys enabled property
     */
    public BooleanProperty browserAcceleratorKeysEnabledProperty() {
        return browserAcceleratorKeysEnabled;
    }

    /**
     * Returns whether browser accelerator keys are enabled.
     *
     * @return {@code true} if browser shortcuts like F5, Ctrl+R are active
     */
    public boolean isBrowserAcceleratorKeysEnabled() {
        return browserAcceleratorKeysEnabled.getValue();
    }

    /**
     * Enables or disables browser accelerator keys (F5, Ctrl+R, Ctrl+L, etc.).
     *
     * @param enabled {@code true} to allow browser shortcuts, {@code false} to block them
     */
    public void setBrowserAcceleratorKeysEnabled(boolean enabled) {
        browserAcceleratorKeysEnabled.setValue(enabled);
        evaluateJsAsync(enabled ? JsSnippets.ACCELERATOR_KEYS_ENABLE : JsSnippets.ACCELERATOR_KEYS_DISABLE);
    }

    // ── Native Event Hooks ──────────────────────────────────────

    /**
     * Handles window state native events (Maximized, Minimized, Restored,
     * Fullscreen).
     */
    @Override
    protected void onNativeEvent(int eventTag, String payload) {
        switch (eventTag) {
            case 13 -> { // Maximized
                updatingFromNative = true;
                try {
                    windowState.setValue(WindowState.MAXIMIZED);
                } finally {
                    updatingFromNative = false;
                }
                fireEvent(new WindowEvent(WindowEvent.MAXIMIZED));
            }
            case 14 -> { // Minimized
                updatingFromNative = true;
                try {
                    windowState.setValue(WindowState.ICONIFIED);
                } finally {
                    updatingFromNative = false;
                }
                fireEvent(new WindowEvent(WindowEvent.MINIMIZED));
            }
            case 15 -> { // Restored
                updatingFromNative = true;
                try {
                    windowState.setValue(WindowState.NORMAL);
                } finally {
                    updatingFromNative = false;
                }
                fireEvent(new WindowEvent(WindowEvent.RESTORED));
            }
            case 16 -> { // Fullscreen
                updatingFromNative = true;
                try {
                    windowState.setValue(WindowState.FULL_SCREEN);
                } finally {
                    updatingFromNative = false;
                }
                fireEvent(new WindowEvent(WindowEvent.FULLSCREEN));
            }
            default -> {
                // Unknown event tag — ignore
            }
        }
    }

    /**
     * Called after document initialization on the Ready event.
     * Creates the snap layout overlay and applies buffered state.
     */
    @Override
    @SuppressWarnings("restricted")
    protected void onReady() {
        super.onReady();
        // Snapshot and clear pending refs atomically — prevents double
        // application if onReady() is somehow called again, and ensures
        // the pending state is consistent during the apply sequence.
        Boolean pendingVis = pendingVisible;
        WindowState pendingState = pendingWindowState;
        pendingVisible = null;
        pendingWindowState = null;

        // Apply buffered window state FIRST (no events fired). This
        // ensures state is consistent before visibility events fire —
        // if a WINDOW_SHOWN handler calls hide(), the window state is
        // already correct and won't cause re-entrancy issues.
        //
        // Special case: when custom chrome is enabled and the pending
        // state is MAXIMIZED, we defer the maximize by 600ms. Opening
        // a custom-chrome window directly in the maximized state causes
        // a visually broken animation on Windows. By showing it in
        // NORMAL state first and then maximizing after a short delay,
        // the native animation plays correctly.
        if (pendingState != null && isAlive()) {
            if (isCustomChrome() && pendingState == WindowState.MAXIMIZED) {
                deferMaximize();
            } else {
                applyWindowState(WindowState.NORMAL, pendingState);
            }
        }

        // Apply buffered visibility — fire lifecycle events that were
        // deferred because the event loop was not running yet.
        if (pendingVis != null && isAlive()) {
            if (pendingVis) {
                var showingEvent = new WindowEvent(WindowEvent.WINDOW_SHOWING);
                fireEvent(showingEvent);
                if (!showingEvent.isConsumed() && isAlive()) {
                    JuxLib.jux_window_set_visible(nativeWindowSegment(), true);
                    setShowingState(true);
                    fireEvent(new WindowEvent(WindowEvent.WINDOW_SHOWN));
                }
            } else {
                var hidingEvent = new WindowEvent(WindowEvent.WINDOW_HIDING);
                fireEvent(hidingEvent);
                if (!hidingEvent.isConsumed() && isAlive()) {
                    JuxLib.jux_window_set_visible(nativeWindowSegment(), false);
                    setShowingState(false);
                    fireEvent(new WindowEvent(WindowEvent.WINDOW_HIDDEN));
                }
            }
        }
    }

}
