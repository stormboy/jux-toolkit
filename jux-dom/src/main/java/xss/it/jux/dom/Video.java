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

package xss.it.jux.dom;

/**
 * Typed interface for HTML {@code <video>} and {@code <audio>} media elements,
 * providing playback control and media property access.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface Video extends Element {

    /**
     * Returns the {@code src} attribute of this media element.
     *
     * @return the media source URL
     */
    String getSrc();

    /**
     * Sets the {@code src} attribute of this media element.
     *
     * @param src the media source URL; must not be {@code null}
     * @return this element for fluent chaining
     */
    Video setSrc(String src);

    /**
     * Starts playback of this media element.
     *
     * @return this element for fluent chaining
     */
    Video play();

    /**
     * Pauses playback of this media element.
     *
     * @return this element for fluent chaining
     */
    Video pause();

    /**
     * Returns whether playback is currently paused.
     *
     * @return {@code true} if the media is paused
     */
    boolean isPaused();

    /**
     * Returns the current playback position in seconds.
     *
     * @return the current time in seconds
     */
    double getCurrentTime();

    /**
     * Sets the current playback position in seconds.
     *
     * @param time the time in seconds to seek to
     * @return this element for fluent chaining
     */
    Video setCurrentTime(double time);

    /**
     * Returns the total duration of the media in seconds, or {@code NaN}
     * if the duration is not yet known.
     *
     * @return the duration in seconds
     */
    double getDuration();

    /**
     * Returns the current audio volume, ranging from {@code 0.0} (silent)
     * to {@code 1.0} (maximum).
     *
     * @return the volume level
     */
    double getVolume();

    /**
     * Sets the audio volume.
     *
     * @param volume the volume level, from {@code 0.0} to {@code 1.0}
     * @return this element for fluent chaining
     */
    Video setVolume(double volume);

    /**
     * Returns whether the audio is currently muted.
     *
     * @return {@code true} if the media is muted
     */
    boolean isMuted();

    /**
     * Sets the muted state of this media element.
     *
     * @param muted {@code true} to mute, {@code false} to unmute
     * @return this element for fluent chaining
     */
    Video setMuted(boolean muted);
}
