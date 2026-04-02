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

import org.junit.jupiter.api.Test;

import xss.it.jux.dom.*;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.Image;
import xss.it.jux.dom.Video;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for typed element casting via {@link Element#as(Class)} and
 * the typed element implementations ({@link InputElementImpl},
 * {@link FormElementImpl}, {@link ImageElementImpl}, etc.).
 */
class TypedElementTest {

    private final ListenerRegistry registry = new ListenerRegistry();

    // ── as() casting ────────────────────────────────────────────────

    @Test
    void as_inputClass_returnsInputInstance() {
        Element el = new ElementImpl("#field", js -> {}, js -> "", registry);

        Input input = el.as(Input.class);

        assertNotNull(input);
        assertInstanceOf(Input.class, input);
    }

    @Test
    void as_formClass_returnsFormInstance() {
        Element el = new ElementImpl("#myform", js -> {}, js -> "", registry);

        Form form = el.as(Form.class);

        assertNotNull(form);
        assertInstanceOf(Form.class, form);
    }

    @Test
    void as_imageClass_returnsImageInstance() {
        Element el = new ElementImpl("#pic", js -> {}, js -> "", registry);

        Image img = el.as(Image.class);

        assertNotNull(img);
        assertInstanceOf(Image.class, img);
    }

    @Test
    void as_canvasClass_returnsCanvasInstance() {
        Element el = new ElementImpl("#cvs", js -> {}, js -> "", registry);

        Canvas canvas = el.as(Canvas.class);

        assertNotNull(canvas);
        assertInstanceOf(Canvas.class, canvas);
    }

    @Test
    void as_anchorClass_returnsAnchorInstance() {
        Element el = new ElementImpl("#link", js -> {}, js -> "", registry);

        Anchor anchor = el.as(Anchor.class);

        assertNotNull(anchor);
        assertInstanceOf(Anchor.class, anchor);
    }

    @Test
    void as_selectClass_returnsSelectInstance() {
        Element el = new ElementImpl("#dropdown", js -> {}, js -> "", registry);

        Select select = el.as(Select.class);

        assertNotNull(select);
        assertInstanceOf(Select.class, select);
    }

    @Test
    void as_videoClass_returnsVideoInstance() {
        Element el = new ElementImpl("#player", js -> {}, js -> "", registry);

        Video video = el.as(Video.class);

        assertNotNull(video);
        assertInstanceOf(Video.class, video);
    }

    @Test
    void as_alreadyTyped_returnsSameInstance() {
        Element el = new ElementImpl("#field", js -> {}, js -> "", registry);
        Input input = el.as(Input.class);

        // Casting an already-typed element to the same type returns this
        Input same = input.as(Input.class);

        assertSame(input, same);
    }

    @Test
    void as_elementClass_returnsSameInstance() {
        Element el = new ElementImpl("#x", js -> {}, js -> "", registry);

        // Casting to Element itself should return this (isInstance check)
        Element same = el.as(Element.class);

        assertSame(el, same);
    }

    @Test
    void as_nullType_throwsNPE() {
        Element el = new ElementImpl("#x", js -> {}, js -> "", registry);

        assertThrows(NullPointerException.class, () -> el.as(null));
    }

    @Test
    void as_preservesSelector() {
        Element el = new ElementImpl("#field", js -> {}, js -> "", registry);

        Input input = el.as(Input.class);

        assertEquals("#field", input.selector());
    }

    @Test
    void as_preservesBaseElementMethods() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#field", captured::add, js -> "", registry);

        Input input = el.as(Input.class);
        input.addClass("highlighted");

        assertEquals(1, captured.size());
        assertTrue(captured.getFirst().contains("classList.add"));
    }

    // ── NthElement.as() ──────────────────────────────────────────────

    @Test
    void nthElement_as_throwsUnsupportedOperation() {
        Element el = new ElementImpl(".items", js -> {}, js -> "", registry);
        Element nth = el.nth(2);

        assertThrows(UnsupportedOperationException.class,
                () -> nth.as(Input.class));
    }

    // ── InputElementImpl read/write ──────────────────────────────────

    @Test
    void input_getValue_callsReadEvaluator() {
        Element el = new ElementImpl("#inp", js -> {}, js -> "hello", registry);

        Input input = el.as(Input.class);
        String val = input.getValue();

        assertEquals("hello", val);
    }

    @Test
    void input_setValue_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#inp", captured::add, js -> "", registry);

        Input input = el.as(Input.class);
        Input returned = input.setValue("world");

        assertSame(input, returned);
        assertEquals(1, captured.size());
        assertTrue(captured.getFirst().contains("'value'"));
        assertTrue(captured.getFirst().contains("'world'"));
    }

    @Test
    void input_getType_callsReadEvaluator() {
        Element el = new ElementImpl("#inp", js -> {}, js -> "text", registry);

        Input input = el.as(Input.class);

        assertEquals("text", input.getType());
    }

    @Test
    void input_setType_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#inp", captured::add, js -> "", registry);

        el.as(Input.class).setType("password");

        assertTrue(captured.getFirst().contains("'type'"));
        assertTrue(captured.getFirst().contains("'password'"));
    }

    @Test
    void input_isChecked_true_returnsTrue() {
        Element el = new ElementImpl("#cb", js -> {}, js -> "true", registry);

        assertTrue(el.as(Input.class).isChecked());
    }

    @Test
    void input_isChecked_false_returnsFalse() {
        Element el = new ElementImpl("#cb", js -> {}, js -> "false", registry);

        assertFalse(el.as(Input.class).isChecked());
    }

    @Test
    void input_setChecked_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#cb", captured::add, js -> "", registry);

        el.as(Input.class).setChecked(true);

        assertTrue(captured.getFirst().contains("'checked'"));
        assertTrue(captured.getFirst().contains("true"));
    }

    @Test
    void input_isReadOnly_returnsBoolean() {
        Element el = new ElementImpl("#inp", js -> {}, js -> "true", registry);

        assertTrue(el.as(Input.class).isReadOnly());
    }

    @Test
    void input_getMaxLength_returnsInt() {
        Element el = new ElementImpl("#inp", js -> {}, js -> "100", registry);

        assertEquals(100, el.as(Input.class).getMaxLength());
    }

    @Test
    void input_getMaxLength_invalidNumber_returnsNegativeOne() {
        Element el = new ElementImpl("#inp", js -> {}, js -> "", registry);

        assertEquals(-1, el.as(Input.class).getMaxLength());
    }

    @Test
    void input_select_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#inp", captured::add, js -> "", registry);

        el.as(Input.class).select();

        assertTrue(captured.getFirst().contains("el.select()"));
    }

    @Test
    void input_setValueNull_throwsNPE() {
        Element el = new ElementImpl("#inp", js -> {}, js -> "", registry);

        assertThrows(NullPointerException.class,
                () -> el.as(Input.class).setValue(null));
    }

    // ── FormElementImpl ─────────────────────────────────────────────

    @Test
    void form_getAction_callsReadEvaluator() {
        Element el = new ElementImpl("#frm", js -> {}, js -> "/submit", registry);

        assertEquals("/submit", el.as(Form.class).getAction());
    }

    @Test
    void form_setAction_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#frm", captured::add, js -> "", registry);

        el.as(Form.class).setAction("/api/save");

        assertTrue(captured.getFirst().contains("'action'"));
        assertTrue(captured.getFirst().contains("/api/save"));
    }

    @Test
    void form_getMethod_callsReadEvaluator() {
        Element el = new ElementImpl("#frm", js -> {}, js -> "POST", registry);

        assertEquals("POST", el.as(Form.class).getMethod());
    }

    @Test
    void form_submit_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#frm", captured::add, js -> "", registry);

        el.as(Form.class).submit();

        assertTrue(captured.getFirst().contains("el.submit()"));
    }

    @Test
    void form_reset_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#frm", captured::add, js -> "", registry);

        el.as(Form.class).reset();

        assertTrue(captured.getFirst().contains("el.reset()"));
    }

    // ── ImageElementImpl ────────────────────────────────────────────

    @Test
    void image_getSrc_callsReadEvaluator() {
        Element el = new ElementImpl("#pic", js -> {}, js -> "https://example.com/img.png", registry);

        assertEquals("https://example.com/img.png", el.as(Image.class).getSrc());
    }

    @Test
    void image_setSrc_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#pic", captured::add, js -> "", registry);

        el.as(Image.class).setSrc("new.png");

        assertTrue(captured.getFirst().contains("'src'"));
        assertTrue(captured.getFirst().contains("'new.png'"));
    }

    @Test
    void image_getAlt_callsReadEvaluator() {
        Element el = new ElementImpl("#pic", js -> {}, js -> "A photo", registry);

        assertEquals("A photo", el.as(Image.class).getAlt());
    }

    @Test
    void image_getNaturalWidth_returnsInt() {
        Element el = new ElementImpl("#pic", js -> {}, js -> "640", registry);

        assertEquals(640, el.as(Image.class).getNaturalWidth());
    }

    @Test
    void image_getNaturalHeight_invalidNumber_returnsZero() {
        Element el = new ElementImpl("#pic", js -> {}, js -> "", registry);

        assertEquals(0, el.as(Image.class).getNaturalHeight());
    }

    @Test
    void image_isComplete_returnsBoolean() {
        Element el = new ElementImpl("#pic", js -> {}, js -> "true", registry);

        assertTrue(el.as(Image.class).isComplete());
    }

    // ── CanvasElementImpl ───────────────────────────────────────────

    @Test
    void canvas_getCanvasWidth_returnsInt() {
        Element el = new ElementImpl("#cvs", js -> {}, js -> "300", registry);

        assertEquals(300, el.as(Canvas.class).getCanvasWidth());
    }

    @Test
    void canvas_setCanvasWidth_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#cvs", captured::add, js -> "", registry);

        el.as(Canvas.class).setCanvasWidth(400);

        assertTrue(captured.getFirst().contains("'width'"));
        assertTrue(captured.getFirst().contains("400"));
    }

    @Test
    void canvas_getCanvasHeight_returnsInt() {
        Element el = new ElementImpl("#cvs", js -> {}, js -> "200", registry);

        assertEquals(200, el.as(Canvas.class).getCanvasHeight());
    }

    @Test
    void canvas_toDataURL_callsReadEvaluator() {
        Element el = new ElementImpl("#cvs", js -> {},
                js -> "data:image/png;base64,abc", registry);

        String url = el.as(Canvas.class).toDataURL("image/png");

        assertEquals("data:image/png;base64,abc", url);
    }

    @Test
    void canvas_toDataURL_nullType_throwsNPE() {
        Element el = new ElementImpl("#cvs", js -> {}, js -> "", registry);

        assertThrows(NullPointerException.class,
                () -> el.as(Canvas.class).toDataURL(null));
    }

    // ── AnchorElementImpl ───────────────────────────────────────────

    @Test
    void anchor_getHref_callsReadEvaluator() {
        Element el = new ElementImpl("#link", js -> {}, js -> "https://example.com", registry);

        assertEquals("https://example.com", el.as(Anchor.class).getHref());
    }

    @Test
    void anchor_setHref_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#link", captured::add, js -> "", registry);

        el.as(Anchor.class).setHref("https://github.com");

        assertTrue(captured.getFirst().contains("'href'"));
        assertTrue(captured.getFirst().contains("github.com"));
    }

    @Test
    void anchor_getTarget_callsReadEvaluator() {
        Element el = new ElementImpl("#link", js -> {}, js -> "_blank", registry);

        assertEquals("_blank", el.as(Anchor.class).getTarget());
    }

    @Test
    void anchor_setTarget_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#link", captured::add, js -> "", registry);

        el.as(Anchor.class).setTarget("_self");

        assertTrue(captured.getFirst().contains("'target'"));
        assertTrue(captured.getFirst().contains("'_self'"));
    }

    // ── SelectElementImpl ───────────────────────────────────────────

    @Test
    void select_getSelectedIndex_returnsInt() {
        Element el = new ElementImpl("#sel", js -> {}, js -> "2", registry);

        assertEquals(2, el.as(Select.class).getSelectedIndex());
    }

    @Test
    void select_setSelectedIndex_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#sel", captured::add, js -> "", registry);

        el.as(Select.class).setSelectedIndex(3);

        assertTrue(captured.getFirst().contains("'selectedIndex'"));
        assertTrue(captured.getFirst().contains("3"));
    }

    @Test
    void select_getSelectedValue_callsReadEvaluator() {
        Element el = new ElementImpl("#sel", js -> {}, js -> "option-b", registry);

        assertEquals("option-b", el.as(Select.class).getSelectedValue());
    }

    @Test
    void select_isMultiple_returnsBoolean() {
        Element el = new ElementImpl("#sel", js -> {}, js -> "false", registry);

        assertFalse(el.as(Select.class).isMultiple());
    }

    @Test
    void select_setMultiple_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#sel", captured::add, js -> "", registry);

        el.as(Select.class).setMultiple(true);

        assertTrue(captured.getFirst().contains("'multiple'"));
        assertTrue(captured.getFirst().contains("true"));
    }

    // ── VideoElementImpl ────────────────────────────────────────────

    @Test
    void video_getSrc_callsReadEvaluator() {
        Element el = new ElementImpl("#vid", js -> {}, js -> "video.mp4", registry);

        assertEquals("video.mp4", el.as(Video.class).getSrc());
    }

    @Test
    void video_play_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#vid", captured::add, js -> "", registry);

        el.as(Video.class).play();

        assertTrue(captured.getFirst().contains("el.play()"));
    }

    @Test
    void video_pause_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#vid", captured::add, js -> "", registry);

        el.as(Video.class).pause();

        assertTrue(captured.getFirst().contains("el.pause()"));
    }

    @Test
    void video_isPaused_returnsBoolean() {
        Element el = new ElementImpl("#vid", js -> {}, js -> "true", registry);

        assertTrue(el.as(Video.class).isPaused());
    }

    @Test
    void video_getCurrentTime_returnsDouble() {
        Element el = new ElementImpl("#vid", js -> {}, js -> "12.5", registry);

        assertEquals(12.5, el.as(Video.class).getCurrentTime(), 0.001);
    }

    @Test
    void video_setCurrentTime_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#vid", captured::add, js -> "", registry);

        el.as(Video.class).setCurrentTime(30.0);

        assertTrue(captured.getFirst().contains("'currentTime'"));
        assertTrue(captured.getFirst().contains("30.0"));
    }

    @Test
    void video_getDuration_returnsDouble() {
        Element el = new ElementImpl("#vid", js -> {}, js -> "120.0", registry);

        assertEquals(120.0, el.as(Video.class).getDuration(), 0.001);
    }

    @Test
    void video_getDuration_nan_returnsNaN() {
        Element el = new ElementImpl("#vid", js -> {}, js -> "NaN", registry);

        assertTrue(Double.isNaN(el.as(Video.class).getDuration()));
    }

    @Test
    void video_getVolume_returnsDouble() {
        Element el = new ElementImpl("#vid", js -> {}, js -> "0.75", registry);

        assertEquals(0.75, el.as(Video.class).getVolume(), 0.001);
    }

    @Test
    void video_isMuted_returnsBoolean() {
        Element el = new ElementImpl("#vid", js -> {}, js -> "false", registry);

        assertFalse(el.as(Video.class).isMuted());
    }

    @Test
    void video_setMuted_callsWriteEvaluator() {
        List<String> captured = new ArrayList<>();
        Element el = new ElementImpl("#vid", captured::add, js -> "", registry);

        el.as(Video.class).setMuted(true);

        assertTrue(captured.getFirst().contains("'muted'"));
        assertTrue(captured.getFirst().contains("true"));
    }

    // ── Cross-type casting ──────────────────────────────────────────

    @Test
    void as_differentType_createsNewProxy() {
        Element el = new ElementImpl("#x", js -> {}, js -> "", registry);

        Input input = el.as(Input.class);
        Canvas canvas = input.as(Canvas.class);

        assertNotSame(input, canvas);
        assertInstanceOf(Canvas.class, canvas);
        assertEquals("#x", canvas.selector());
    }
}
