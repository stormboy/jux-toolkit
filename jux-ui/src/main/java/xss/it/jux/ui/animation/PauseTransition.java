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

package xss.it.jux.ui.animation;

import xss.it.jux.ui.Platform;

import java.time.Duration;
import java.util.Objects;

/**
 * A simple transition that waits for a specified duration, then executes
 * an action on the UI thread.
 *
 * <p>Modeled after the JavaFX {@code PauseTransition}, this class provides
 * a clean, declarative way to schedule a delayed action without manually
 * managing threads or timers. The pause runs on a virtual thread; the
 * {@code onFinished} callback is dispatched to the UI thread via
 * {@link Platform#runLater(Runnable)}.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * var pause = new PauseTransition(Duration.ofMillis(600));
 * pause.setOnFinished(() -> window.maximize());
 * pause.play();
 * }</pre>
 *
 * <p>A transition can only be played once. Calling {@link #play()} on a
 * transition that is already running or has finished is a no-op.</p>
 *
 * <p><b>Thread safety:</b> {@link #play()} may be called from any thread.
 * The {@code onFinished} callback always runs on the UI thread.</p>
 */
public final class PauseTransition {

    /** The duration to wait before firing the callback. */
    private final Duration duration;

    /** The action to run on the UI thread after the pause elapses. */
    private volatile Runnable onFinished;

    /** Guards against multiple play() calls. */
    private volatile boolean started;

    /**
     * Creates a new pause transition with the given duration.
     *
     * @param duration the delay before the {@code onFinished} action fires,
     *                 must not be {@code null} or negative
     * @throws NullPointerException     if {@code duration} is {@code null}
     * @throws IllegalArgumentException if {@code duration} is negative
     */
    public PauseTransition(Duration duration) {
        Objects.requireNonNull(duration, "duration");
        if (duration.isNegative()) {
            throw new IllegalArgumentException("duration must not be negative: " + duration);
        }
        this.duration = duration;
    }

    /**
     * Sets the action to execute on the UI thread after the pause completes.
     *
     * @param onFinished the callback, or {@code null} to clear it
     */
    public void setOnFinished(Runnable onFinished) {
        this.onFinished = onFinished;
    }

    /**
     * Returns the currently registered finish callback.
     *
     * @return the callback, or {@code null} if none has been set
     */
    public Runnable getOnFinished() {
        return onFinished;
    }

    /**
     * Returns the configured pause duration.
     *
     * @return the duration, never {@code null}
     */
    public Duration getDuration() {
        return duration;
    }

    /**
     * Starts the pause transition.
     *
     * <p>A virtual thread sleeps for the configured duration and then
     * dispatches the {@code onFinished} callback on the UI thread. If
     * the transition has already been started, this method is a no-op.</p>
     */
    public void play() {
        if (started) return;
        started = true;

        Thread.startVirtualThread(() -> {
            try {
                Thread.sleep(duration);
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
                return;
            }
            Runnable action = onFinished;
            if (action != null) {
                Platform.runLater(action);
            }
        });
    }
}
