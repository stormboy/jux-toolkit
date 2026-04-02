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

package xss.it.jux.robot;

import com.xss.it.jux.robot.RobotNative;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Represents a registered system-wide (global) hotkey.
 *
 * <p>Global hotkeys fire even when the application window is <strong>not
 * focused</strong>. They are implemented via platform-native APIs:</p>
 * <ul>
 *   <li><strong>Windows:</strong> {@code RegisterHotKey} / {@code UnregisterHotKey}</li>
 *   <li><strong>macOS:</strong> Carbon {@code RegisterEventHotKey}</li>
 *   <li><strong>Linux:</strong> X11 {@code XGrabKey} (Wayland is not supported)</li>
 * </ul>
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * // Register Alt+X as a global hotkey
 * GlobalHotkey hotkey = GlobalHotkey.register(
 *         KeyCode.X,
 *         () -> System.out.println("Alt+X pressed globally!"),
 *         Modifier.ALT);
 *
 * // Later — unregister
 * hotkey.close();
 *
 * // Or use try-with-resources
 * try (GlobalHotkey hk = GlobalHotkey.register(KeyCode.F1, () -> {}, Modifier.CONTROL)) {
 *     // hotkey active within this block
 * }
 *
 * // Shutdown all hotkeys (e.g., on application exit)
 * GlobalHotkey.shutdownAll();
 * }</pre>
 *
 * <h2>Thread Safety</h2>
 * <p>All methods are thread-safe. Listeners are invoked on virtual threads,
 * not the platform thread. Use {@code Platform.runLater()} for UI updates.</p>
 *
 * <h2>Platform Limitations</h2>
 * <ul>
 *   <li>On <strong>Linux/Wayland</strong>, global hotkeys are not supported by
 *       the underlying native library — only X11 sessions work.</li>
 *   <li>Some key combinations may be reserved by the OS (e.g., Ctrl+Alt+Delete
 *       on Windows). Registration will fail with a {@code RuntimeException}.</li>
 *   <li>Registering the same key+modifier combination twice (from this process
 *       or another) will fail.</li>
 * </ul>
 *
 * @author XDSSWAR
 * Created on 04/02/2026
 * Project: jux-toolkit
 * @see HotkeyListener
 * @see Modifier
 * @see KeyCode
 */
@SuppressWarnings("restricted")
public final class GlobalHotkey implements AutoCloseable {

    // ── Static Infrastructure ──────────────────────────────────────

    /** Maps native hotkey ID → Java listener for dispatch. */
    private static final Map<Integer, HotkeyListener> LISTENERS = new ConcurrentHashMap<>();

    /** Ensures one-time initialization of the upcall stub and native callback. */
    private static final AtomicBoolean INITIALIZED = new AtomicBoolean(false);

    /**
     * The upcall stub kept alive in {@link Arena#global()} for the process lifetime.
     * Set during {@link #ensureInitialized()}.
     */
    private static volatile MemorySegment upcallStub;

    /**
     * Native callback target — invoked from the Rust hotkey listener thread.
     *
     * <p>Looks up the listener by ID and dispatches it on a virtual thread
     * to avoid blocking the native event loop.</p>
     *
     * @param hotkeyId the native hotkey ID
     * @param ctx      the opaque context pointer (unused — always NULL)
     */
    @SuppressWarnings("unused") // Called via upcall from native code
    static void nativeCallback(int hotkeyId, MemorySegment ctx) {
        HotkeyListener listener = LISTENERS.get(hotkeyId);
        if (listener != null) {
            Thread.startVirtualThread(listener::onHotkeyPressed);
        }
    }

    /**
     * Initializes the upcall stub and registers it with the native layer.
     * Thread-safe — only the first call performs initialization.
     */
    private static void ensureInitialized() {
        if (INITIALIZED.compareAndSet(false, true)) {
            try {
                MethodHandle mh = MethodHandles.lookup().findStatic(
                        GlobalHotkey.class, "nativeCallback",
                        MethodType.methodType(void.class, int.class, MemorySegment.class));
                FunctionDescriptor fd = FunctionDescriptor.ofVoid(
                        ValueLayout.JAVA_INT, ValueLayout.ADDRESS);
                upcallStub = Linker.nativeLinker().upcallStub(mh, fd, Arena.global());
                RobotNative.hotkeySetCallback(upcallStub);
            } catch (Exception e) {
                INITIALIZED.set(false);
                throw new RuntimeException("Failed to initialize global hotkey system", e);
            }
        }
    }

    // ── Instance State ─────────────────────────────────────────────

    /** The native hotkey ID assigned by the Rust layer. */
    private final int nativeId;

    /** The primary key of this hotkey. */
    private final KeyCode key;

    /** The modifier keys for this hotkey (immutable). */
    private final Set<Modifier> modifiers;

    /** Whether this hotkey has been unregistered. */
    private volatile boolean closed = false;

    /**
     * Private constructor — use {@link #register(KeyCode, HotkeyListener, Modifier...)}.
     *
     * @param nativeId  the native hotkey ID
     * @param key       the primary key
     * @param modifiers the modifier set
     */
    private GlobalHotkey(int nativeId, KeyCode key, Set<Modifier> modifiers) {
        this.nativeId = nativeId;
        this.key = key;
        this.modifiers = Set.copyOf(modifiers);
    }

    // ── Factory ────────────────────────────────────────────────────

    /**
     * Registers a global hotkey that fires system-wide.
     *
     * <p>The listener is invoked on a virtual thread whenever the key
     * combination is pressed, regardless of which window has focus.</p>
     *
     * @param key       the primary key (must not be a modifier key)
     * @param listener  the callback to invoke on hotkey press
     * @param modifiers zero or more modifier keys (Shift, Ctrl, Alt, Meta)
     * @return a {@code GlobalHotkey} handle — call {@link #close()} to unregister
     * @throws NullPointerException if any argument is null
     * @throws RuntimeException     if the combination is already registered or
     *                              the OS refuses the registration
     */
    public static GlobalHotkey register(
            KeyCode key,
            HotkeyListener listener,
            Modifier... modifiers) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(listener, "listener");
        Objects.requireNonNull(modifiers, "modifiers");

        ensureInitialized();

        int mask = Modifier.toBitmask(modifiers);
        int id = RobotNative.hotkeyRegister(key.nativeCode(), mask);
        LISTENERS.put(id, listener);
        return new GlobalHotkey(id, key, Set.of(modifiers));
    }

    // ── Accessors ──────────────────────────────────────────────────

    /**
     * Returns the primary key of this hotkey.
     *
     * @return the key code
     */
    public KeyCode key() {
        return key;
    }

    /**
     * Returns the modifier keys for this hotkey.
     *
     * @return an unmodifiable set of modifiers
     */
    public Set<Modifier> modifiers() {
        return modifiers;
    }

    /**
     * Returns whether this hotkey is still registered.
     *
     * @return {@code true} if active, {@code false} if closed
     */
    public boolean isRegistered() {
        return !closed;
    }

    // ── Lifecycle ──────────────────────────────────────────────────

    /**
     * Unregisters this global hotkey.
     *
     * <p>After this call, the hotkey will no longer fire. Calling {@code close()}
     * multiple times is safe — subsequent calls are no-ops.</p>
     *
     * <p>This method is idempotent and never throws.</p>
     */
    @Override
    public void close() {
        if (!closed) {
            closed = true;
            LISTENERS.remove(nativeId);
            try {
                RobotNative.hotkeyUnregister(nativeId);
            } catch (RuntimeException _) {
                // Best effort — the hotkey may have been unregistered already
            }
        }
    }

    /**
     * Shuts down the entire global hotkey subsystem.
     *
     * <p>Unregisters all hotkeys, clears all listeners, and resets the native
     * callback. Typically called during application shutdown.</p>
     */
    public static void shutdownAll() {
        LISTENERS.clear();
        if (INITIALIZED.getAndSet(false)) {
            try {
                RobotNative.hotkeyUnregisterAll();
            } catch (RuntimeException _) {
                // Best effort on shutdown
            }
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("GlobalHotkey[");
        for (Modifier m : modifiers) {
            sb.append(m.name()).append('+');
        }
        sb.append(key.name());
        sb.append(closed ? " (closed)" : " (active)");
        sb.append(']');
        return sb.toString();
    }
}
