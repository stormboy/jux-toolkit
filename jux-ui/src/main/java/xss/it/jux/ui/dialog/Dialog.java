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

package xss.it.jux.ui.dialog;

import com.xss.it.jux.ui.BaseWindow;
import com.xss.it.jux.ui.WindowRegistry;
import com.xss.it.jux.ui.ffi.JuxLib;
import com.xss.it.jux.ui.handle.WebViewHandle;
import com.xss.it.jux.ui.handle.WindowAccessor;
import com.xss.it.jux.ui.handle.WindowHandle;
import com.xss.it.jux.ui.handle.WindowInitializer;
import com.xss.it.jux.ui.lifecycle.AppHandleHolder;
import xss.it.jux.base.property.ReadOnlyObjectProperty;
import xss.it.jux.base.property.ReadOnlyObjectWrapper;
import xss.it.jux.base.property.SimpleObjectProperty;
import xss.it.jux.ui.gui.Window;

import java.lang.foreign.MemorySegment;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A dialog window that can return a typed result.
 *
 * <p>{@code Dialog} extends {@link BaseWindow} to provide a modal-style
 * window with an optional owner and a typed result value. The dialog
 * creates its own native window and can block the calling thread via
 * {@link #showAndWait()} until the user closes it or sets a result.</p>
 *
 * <h3>Basic usage</h3>
 * <pre>{@code
 * Dialog<String> dialog = new Dialog<>(ownerWindow);
 * dialog.setTitle("Enter Name");
 * dialog.setSize(400, 300);
 * dialog.loadHtml("<html>...</html>");
 *
 * dialog.command("submit", msg -> {
 *     String name = msg.get("name", String.class);
 *     dialog.setResult(name);
 *     dialog.dismiss();
 *     return IpcResponse.ok("ok");
 * });
 *
 * Optional<String> name = dialog.showAndWait();
 * name.ifPresent(n -> System.out.println("User entered: " + n));
 * }</pre>
 *
 * <h3>Owner relationship</h3>
 * <p>If an owner {@link Window} is provided, the dialog is conceptually
 * associated with that window. The owner reference is available via
 * {@link #getOwner()} for application logic (e.g., centering the dialog
 * relative to the owner). The owner is optional — a {@code null} owner
 * creates an independent dialog. The owner is an <strong>init-once</strong>
 * property — it cannot be changed after the dialog has been shown.</p>
 *
 * <h3>Modality</h3>
 * <p>Dialogs support three modality types via {@link Modality}:</p>
 * <ul>
 *   <li>{@link Modality#NONE} — the dialog does not block any window (default)</li>
 *   <li>{@link Modality#WINDOW_MODAL} — blocks input to the owner window only</li>
 *   <li>{@link Modality#APPLICATION_MODAL} — blocks input to all application windows</li>
 * </ul>
 * <p>Modality is set at construction via
 * {@link #Dialog(Window, Modality)} and is immutable.</p>
 *
 * <h3>Dialog vs Window</h3>
 * <p>Dialogs are intentionally simpler than {@link Window} — they do not
 * support window state management (maximize, minimize, fullscreen) or
 * custom chrome. If you need a full-featured secondary window with state
 * management, use a {@link Window} instead.</p>
 *
 * <h3>Result model</h3>
 * <p>The dialog carries a result of type {@code T}, exposed via
 * {@link #resultProperty()}. Call {@link #setResult(Object)} from an
 * IPC handler or event callback to set the result before closing.
 * {@link #showAndWait()} returns {@code Optional.empty()} if the dialog
 * is closed without setting a result.</p>
 *
 * <h3>Thread safety</h3>
 * <p>{@link #showAndWait()} blocks the calling thread (typically a virtual
 * thread) until the dialog closes. Property setters must be called on the
 * UI thread, same as {@link Window}.</p>
 *
 * @param <T> the type of the dialog result
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 */
@SuppressWarnings("exports")
public class Dialog<T> extends BaseWindow {

    /** The owner window, or {@code null} if this dialog has no owner. */
    private volatile Window owner;

    /** The modality type for this dialog. Set at construction, immutable. */
    private final Modality modality;

    /** The dialog result property. */
    private final SimpleObjectProperty<T> result;

    /**
     * Read-only wrapper for the result property, exposed to external code
     * via {@link #resultProperty()}.
     */
    private final ReadOnlyObjectWrapper<T> resultWrapper;

    /**
     * Latch that is counted down when the dialog closes, unblocking
     * any thread waiting in {@link #showAndWait()}.
     */
    private final CountDownLatch closeLatch = new CountDownLatch(1);

    /** Whether this dialog has been disposed. Atomic to prevent concurrent double-dispose. */
    private final AtomicBoolean disposed = new AtomicBoolean(false);

    /** Whether this dialog has been shown at least once. Used for init-once guards. */
    private volatile boolean shown = false;

    /**
     * Windows that were disabled by this dialog's modality on {@link #show()}.
     * Only these windows are re-enabled on {@link #dismiss()}, which ensures
     * nested modals work correctly — each dialog only re-enables what it
     * personally disabled.
     *
     * <p>Uses {@link CopyOnWriteArrayList} for thread safety — dismiss()
     * and dispose() can race from different threads. Stores
     * {@link DisabledEntry} pairs so we can check {@code isAlive()} before
     * calling the FFI function, preventing dangling-pointer crashes.</p>
     */
    private final List<DisabledEntry> disabledWindows = new CopyOnWriteArrayList<>();

    /**
     * A window that was disabled by this dialog's modality. Stores both
     * the native segment (for the FFI call) and the Java window reference
     * (for the alive check).
     */
    private record DisabledEntry(MemorySegment segment, BaseWindow window) {}

    // ── Construction ────────────────────────────────────────────

    /**
     * Creates a new dialog with no owner and {@link Modality#NONE}.
     *
     * <p>The {@link xss.it.jux.ui.Application Application} must have been
     * launched before creating a dialog.</p>
     */
    @SuppressWarnings({"restricted", "this-escape"})
    public Dialog() {
        this(null, Modality.NONE);
    }

    /**
     * Creates a new dialog with an optional owner window and
     * {@link Modality#NONE}.
     *
     * <p>If {@code owner} is not {@code null}, the dialog is associated
     * with that window for application-level logic (e.g., positioning).</p>
     *
     * @param owner the owner window, or {@code null} for no owner
     */
    @SuppressWarnings({"restricted", "this-escape"})
    public Dialog(Window owner) {
        this(owner, Modality.NONE);
    }

    /**
     * Creates a new dialog with an optional owner window and the specified
     * modality type.
     *
     * <p>If {@code owner} is not {@code null}, the dialog is associated
     * with that window for application-level logic (e.g., positioning).
     * When {@code modality} is {@link Modality#WINDOW_MODAL}, the owner
     * window is disabled while this dialog is showing. When
     * {@link Modality#APPLICATION_MODAL}, all application windows are
     * disabled.</p>
     *
     * <p>The owner and modality are immutable after the dialog has been
     * shown — calling {@link #setOwner(Window)} after {@link #show()}
     * throws {@link IllegalStateException}.</p>
     *
     * @param owner    the owner window, or {@code null} for no owner
     * @param modality the modality type; must not be {@code null}
     */
    @SuppressWarnings({"restricted", "this-escape"})
    public Dialog(Window owner, Modality modality) {
        super();
        this.owner = owner;
        this.modality = Objects.requireNonNull(modality, "modality");
        this.result = new SimpleObjectProperty<>(this, "result", null);
        this.resultWrapper = new ReadOnlyObjectWrapper<>(this, "result", null);
        // Sync the internal result to the read-only wrapper
        this.result.addListener((obs, oldVal, newVal) -> resultWrapper.setValue(newVal));

        // Create a native window on a dedicated OS thread with its own event
        // loop. tao does not allow window creation inside the main event loop
        // (re-entrancy), so each secondary window gets its own thread + loop.
        var appHandle = AppHandleHolder.get();
        var winSegment = JuxLib.jux_window_create_on_thread(appHandle.segment());
        var winHandle = WindowHandle.fromSegment(winSegment);
        WindowInitializer.initHandle(this, winHandle);

        // Move this dialog from the main window registry to the dialog registry.
        // Dialogs must NEVER participate in app lifecycle management — closing a
        // dialog must never close the primary window or exit the application.
        WindowRegistry.registerDialog(nativeWindowId(), this);

        // Establish native HWND ownership so the dialog stays in front of
        // its owner in the Z-order. On Windows this uses SetWindowLongPtrW
        // with GWLP_HWNDPARENT. The owner→child relationship is also tracked
        // in WindowRegistry so the owner can auto-dismiss its dialogs on close.
        if (owner != null && owner.isAlive()) {
            MemorySegment ownerSeg = WindowAccessor.getNativeSegment(owner);
            if (ownerSeg != null) {
                JuxLib.jux_window_set_owner(nativeWindowSegment(), ownerSeg);
                WindowRegistry.registerOwnership(nativeWindowId(), ownerSeg.address());
            }
        }

        // Dialogs are fixed-size by default: not resizable, not minimizable,
        // not maximizable. Use setResizable(true) after construction to
        // allow resizing if needed.
        setResizable(false);
        setMinimizable(false);
        setMaximizable(false);
    }

    // ── Owner ───────────────────────────────────────────────────

    /**
     * Returns the owner window of this dialog, or {@code null} if
     * this dialog has no owner.
     *
     * @return the owner window, or {@code null}
     */
    public Window getOwner() {
        return owner;
    }

    /**
     * Sets the owner window for this dialog.
     *
     * <p>The owner is used for application-level logic such as centering
     * the dialog relative to the parent window. On Windows, native HWND
     * ownership is established so the dialog stays in front of the owner.
     * Pass {@code null} to clear the owner.</p>
     *
     * <p><strong>Init-once constraint:</strong> this method must be called
     * before the dialog is shown. Once {@link #show()} or
     * {@link #showAndWait()} has been called, the owner cannot be changed
     * and this method throws {@link IllegalStateException}.</p>
     *
     * @param owner the owner window, or {@code null} for no owner
     * @throws IllegalStateException if the dialog has already been shown
     */
    @SuppressWarnings("restricted")
    public void setOwner(Window owner) {
        synchronized (this) {
            if (shown) {
                throw new IllegalStateException(
                        "Cannot change owner after the dialog has been shown");
            }
            Window old = this.owner;
            this.owner = owner;

            if (!disposed.get() && isAlive()) {
                // Unregister old ownership
                if (old != null) {
                    WindowRegistry.unregisterOwnership(nativeWindowId());
                }
                // Register new ownership (native + Java-side)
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
    }

    // ── Modality ───────────────────────────────────────────────

    /**
     * Returns the modality type of this dialog.
     *
     * <p>The modality is set at construction time and is immutable.</p>
     *
     * @return the modality type, never {@code null}
     */
    public Modality getModality() {
        return modality;
    }

    // ── Result ──────────────────────────────────────────────────

    /**
     * Returns the read-only result property.
     *
     * <p>The result is set via {@link #setResult(Object)} and becomes
     * available after the dialog closes.</p>
     *
     * @return the result property
     */
    public ReadOnlyObjectProperty<T> resultProperty() {
        return resultWrapper.getReadOnlyProperty();
    }

    /**
     * Returns the current result value, or {@code null} if no result
     * has been set.
     *
     * @return the result, or {@code null}
     */
    public T getResult() {
        return result.getValue();
    }

    /**
     * Sets the dialog result.
     *
     * <p>This is typically called from an IPC command handler or event
     * callback before closing the dialog.</p>
     *
     * @param value the result value; may be {@code null}
     */
    public void setResult(T value) {
        result.setValue(value);
    }

    // ── Positioning ──────────────────────────────────────────────

    /**
     * Centers this dialog on the same monitor as its owner window.
     *
     * <p>If no owner is set, the dialog is centered on its own
     * (primary) monitor, matching the default {@link #center()} behavior.</p>
     */
    @SuppressWarnings("restricted")
    @Override
    public void center() {
        ensureAlive();
        MemorySegment ownerSeg = (owner != null && owner.isAlive())
                ? WindowAccessor.getNativeSegment(owner)
                : MemorySegment.NULL;
        JuxLib.jux_window_center_on_owner(nativeWindowSegment(), ownerSeg);
    }

    // ── Show / Hide / Close ─────────────────────────────────────

    /**
     * Shows the dialog. If the webview has not been initialized yet,
     * it is automatically initialized.
     *
     * <p>On first show, the dialog simulates the Ready event to
     * initialize the Document proxy and JS bridges, since the dialog's
     * webview does not receive the native Ready event from the event loop.</p>
     *
     * <p>If the dialog has a modality other than {@link Modality#NONE},
     * the appropriate windows are disabled when this method is called:
     * {@link Modality#WINDOW_MODAL} disables the owner window;
     * {@link Modality#APPLICATION_MODAL} disables all application windows.</p>
     */
    @SuppressWarnings("restricted")
    public void show() {
        if (disposed.get()) {
            throw new IllegalStateException("Dialog has been disposed and cannot be reused");
        }
        synchronized (this) { shown = true; }

        // Apply modality — disable windows BEFORE showing the dialog
        applyModality();

        if (webViewHandle() == null) {
            initWebView(devToolsEnabledProperty().getValue());
        }
        setVisible(true);
        // Trigger document initialization if not already done.
        // The native Ready event (tag 0) only fires for the primary window,
        // so dialogs must simulate it after the webview content is loaded.
        if (getDocument() == null) {
            fireNativeEvent(0, null);
        }
    }

    /**
     * Hides the dialog. Equivalent to {@code setVisible(false)}.
     */
    public void hide() {
        setVisible(false);
    }

    /**
     * Shows the dialog and blocks the calling thread until it is closed.
     *
     * <p>Returns the result set via {@link #setResult(Object)}, or
     * {@link Optional#empty()} if the dialog was closed without setting
     * a result.</p>
     *
     * <p>This method should be called from a virtual thread or background
     * thread — calling it from the UI thread will deadlock.</p>
     *
     * @return the dialog result, or empty if closed without a result
     */
    public Optional<T> showAndWait() {
        if (disposed.get()) {
            throw new IllegalStateException("Dialog has been disposed and cannot be reused");
        }
        show();
        // Only block if the latch hasn't already been counted down.
        // dismiss() can race with show() from another thread — if
        // the latch is already at 0, awaiting would return immediately
        // anyway, but this makes the intent explicit.
        if (closeLatch.getCount() > 0) {
            try {
                closeLatch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        T val = result.getValue();
        // Dispose directly — dismiss() already cleared pending IPC requests
        // for this webview, so there is no race with in-flight responses.
        dispose();
        return Optional.ofNullable(val);
    }

    /**
     * Dismisses the dialog: hides it, restores modality (re-enables
     * blocked windows), and signals any thread waiting in
     * {@link #showAndWait()} to unblock and receive the result.
     *
     * <p>Call this from an IPC handler after setting the result via
     * {@link #setResult(Object)}. The IPC response is sent back to
     * JavaScript before native resources are freed, so both sides
     * receive their data safely.</p>
     *
     * <p>A dismiss never exits the application or affects the
     * primary window.</p>
     */
    @SuppressWarnings("restricted")
    public void dismiss() {
        // Guard against concurrent or repeated dismiss calls
        if (disposed.get() || closeLatch.getCount() == 0) {
            return;
        }
        // Re-enable windows that were disabled by this dialog's modality.
        // Must happen BEFORE hiding so the owner can receive focus back.
        restoreModality();

        // Clear all pending IPC requests for this webview BEFORE unblocking
        // showAndWait(). The result is already captured in Java via setResult(),
        // so sending a response back to the dialog's webview is unnecessary.
        // This prevents dispose() from racing with in-flight IPC responses
        // that would dereference a freed webview pointer.
        WebViewHandle wv = webViewHandle();
        if (wv != null && wv.isAlive()) {
            JuxLib.jux_ipc_clear_pending(wv.segment());
        }
        hide();
        closeLatch.countDown();
    }

    // ── Modality ─────────────────────────────────────────────────

    /**
     * Disables windows according to this dialog's modality type.
     *
     * <p>{@link Modality#WINDOW_MODAL}: disables only the owner window.
     * {@link Modality#APPLICATION_MODAL}: disables all regular windows.
     * {@link Modality#NONE}: does nothing.</p>
     *
     * <p>The disabled windows are tracked in {@link #disabledWindows}
     * so that {@link #restoreModality()} can re-enable exactly the
     * windows this dialog disabled — critical for nested modals.</p>
     */
    @SuppressWarnings("restricted")
    private void applyModality() {
        if (modality == Modality.NONE) return;

        if (modality == Modality.WINDOW_MODAL) {
            if (owner != null && owner.isAlive()) {
                MemorySegment ownerSeg = WindowAccessor.getNativeSegment(owner);
                if (ownerSeg != null) {
                    JuxLib.jux_window_set_enabled(ownerSeg, false);
                    disabledWindows.add(new DisabledEntry(ownerSeg, owner));
                }
            }
        } else if (modality == Modality.APPLICATION_MODAL) {
            for (BaseWindow w : WindowRegistry.all()) {
                if (w != this && w.isAlive()) {
                    MemorySegment seg = WindowAccessor.getNativeSegment(w);
                    if (seg != null) {
                        JuxLib.jux_window_set_enabled(seg, false);
                        disabledWindows.add(new DisabledEntry(seg, w));
                    }
                }
            }
        }
    }

    /**
     * Re-enables windows that were disabled by {@link #applyModality()}.
     * Only re-enables the specific windows this dialog disabled, so
     * nested modal dialogs work correctly. Checks {@code isAlive()}
     * before the FFI call to avoid dereferencing freed native memory.
     */
    @SuppressWarnings("restricted")
    private void restoreModality() {
        for (DisabledEntry entry : disabledWindows) {
            try {
                if (entry.window().isAlive()) {
                    JuxLib.jux_window_set_enabled(entry.segment(), true);
                }
            } catch (Exception _) {
                // Best-effort — the window may already be torn down
            }
        }
        disabledWindows.clear();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Dialogs do not support {@code close()} directly — use
     * {@link #dismiss()} instead. This override delegates to
     * {@code dismiss()} to prevent accidental misuse.</p>
     */
    @Override
    public void close() {
        dismiss();
    }

    /**
     * Handles a native close request (e.g., user clicks the X button).
     * Delegates to {@link #dismiss()}. A dialog close never triggers
     * application exit.
     */
    @Override
    public void requestClose() {
        dismiss();
    }

    /**
     * Disposes native resources and exits the secondary event loop thread.
     *
     * <p>The native {@code CloseWindow} event is sent to the dialog's own
     * event loop, which reclaims the native window on the correct OS thread.
     * Java relinquishes ownership of the window handle to avoid a double-free
     * race between {@code jux_window_destroy} and the event loop teardown.</p>
     */
    @Override
    @SuppressWarnings("restricted")
    public void dispose() {
        // Atomic guard — only the first thread to call dispose() proceeds.
        // Prevents double-free when the showAndWait() disposal thread and
        // the Platform.exit() handler race to dispose the same dialog.
        if (!disposed.compareAndSet(false, true)) {
            return;
        }

        // Safety net: re-enable any windows still disabled by this dialog's
        // modality, in case dismiss() was not called (e.g., Platform.exit()).
        restoreModality();

        // Clear native ownership before destruction to prevent the Windows
        // window manager from cascading destroy messages to this dialog
        // when the owner window is destroyed later.
        if (owner != null && isAlive()) {
            try {
                JuxLib.jux_window_set_owner(nativeWindowSegment(), MemorySegment.NULL);
            } catch (Exception _) {
                // Best-effort — the window may already be partially torn down
            }
        }
        WindowRegistry.unregisterOwnership(nativeWindowId());
        owner = null;

        if (isAlive()) {
            try {
                super.close(); // sends CloseWindow → secondary loop thread exits
            } catch (Exception _) {
            }
            // The Rust event loop thread now owns both the JuxWebView and JuxWindow
            // and will free them when it processes CloseWindow. Release the Java-side
            // handles so the PointerRegistry GC safety net and super.dispose() do not
            // call the native destructors on memory that the event loop thread will free.
            releaseWebViewHandle();
            releaseWindowHandle();
        }
        // super.dispose() unregisters from Java registries using the saved pointer
        // values, then closes handles (which see ptr=0 and skip destructors).
        super.dispose();
    }
}
