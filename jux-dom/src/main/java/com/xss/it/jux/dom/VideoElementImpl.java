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

package com.xss.it.jux.dom;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

import xss.it.jux.dom.Video;

/**
 * Typed element implementation for HTML {@code <video>} and {@code <audio>} media elements.
 *
 * <p>Extends {@link ElementImpl} to inherit all base DOM operations and additionally
 * implements {@link Video} with JS property reads/writes for media-specific properties.</p>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
final class VideoElementImpl extends ElementImpl implements Video {

    /**
     * Constructs a new typed video/audio element proxy.
     *
     * @param selector  the CSS selector; must not be {@code null} or blank
     * @param writeEval the fire-and-forget JS evaluator; must not be {@code null}
     * @param readEval  the blocking JS evaluator; must not be {@code null}
     * @param juxId     the unique jux ID; must not be {@code null}
     */
    VideoElementImpl(String selector, Consumer<String> writeEval,
                     Function<String, String> readEval, String juxId,
                     ListenerRegistry listenerRegistry) {
        super(selector, writeEval, readEval, juxId, listenerRegistry);
    }

    /** {@inheritDoc} */
    @Override
    public String getSrc() {
        return readEval().apply(JsExprBuilder.readProperty(selector(), "src"));
    }

    /** {@inheritDoc} */
    @Override
    public Video setSrc(String src) {
        Objects.requireNonNull(src, "src");
        writeEval().accept(JsExprBuilder.setProperty(selector(), "src", src));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Video play() {
        writeEval().accept(JsExprBuilder.callMethod(selector(), "play"));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public Video pause() {
        writeEval().accept(JsExprBuilder.callMethod(selector(), "pause"));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isPaused() {
        return "true".equals(readEval().apply(JsExprBuilder.readBoolProperty(selector(), "paused")));
    }

    /** {@inheritDoc} */
    @Override
    public double getCurrentTime() {
        String v = readEval().apply(JsExprBuilder.readDoubleProperty(selector(), "currentTime"));
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException _) {
            return 0.0;
        }
    }

    /** {@inheritDoc} */
    @Override
    public Video setCurrentTime(double time) {
        writeEval().accept(JsExprBuilder.setDoubleProperty(selector(), "currentTime", time));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public double getDuration() {
        String v = readEval().apply(JsExprBuilder.readDoubleProperty(selector(), "duration"));
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException _) {
            return Double.NaN;
        }
    }

    /** {@inheritDoc} */
    @Override
    public double getVolume() {
        String v = readEval().apply(JsExprBuilder.readDoubleProperty(selector(), "volume"));
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException _) {
            return 1.0;
        }
    }

    /** {@inheritDoc} */
    @Override
    public Video setVolume(double volume) {
        writeEval().accept(JsExprBuilder.setDoubleProperty(selector(), "volume", volume));
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isMuted() {
        return "true".equals(readEval().apply(JsExprBuilder.readBoolProperty(selector(), "muted")));
    }

    /** {@inheritDoc} */
    @Override
    public Video setMuted(boolean muted) {
        writeEval().accept(JsExprBuilder.setBoolProperty(selector(), "muted", muted));
        return this;
    }
}
