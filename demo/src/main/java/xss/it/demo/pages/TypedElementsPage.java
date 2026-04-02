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

package xss.it.demo.pages;

import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.*;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.MouseEvent;

/**
 * Typed Elements demo page for the Showcase.
 *
 * <p>Demonstrates all typed element interfaces accessed via
 * {@code element.as(Type.class)}: {@link Input},
 * {@link Anchor}, {@link Form}, {@link Select},
 * {@link Canvas}, {@link Video}, and {@link Image}.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/typed-elements.html")
public class TypedElementsPage extends JuxComponent {

    @Override
    protected void onMount(Element root, Document document) {
        // ── InputElement ─────────────────────────────────────────────────
        document.byId("btn-input-get").addEventHandler(MouseEvent.CLICK, e -> {
            Input input = document.byId("typed-input").as(Input.class);
            log(document, "getValue() => \"" + input.getValue() + "\"");
            log(document, "getType() => \"" + input.getType() + "\"");
            log(document, "getPlaceholder() => \"" + input.getPlaceholder() + "\"");
            log(document, "getMaxLength() => " + input.getMaxLength());
            log(document, "isReadOnly() => " + input.isReadOnly());
        });

        document.byId("btn-input-set").addEventHandler(MouseEvent.CLICK, e -> {
            Input input = document.byId("typed-input").as(Input.class);
            input.setValue("Set from Java!");
            log(document, "setValue('Set from Java!')");
        });

        document.byId("btn-input-type").addEventHandler(MouseEvent.CLICK, e -> {
            Input input = document.byId("typed-input").as(Input.class);
            String currentType = input.getType();
            String newType = "password".equals(currentType) ? "text" : "password";
            input.setType(newType);
            log(document, "setType('" + newType + "')");
        });

        document.byId("btn-input-readonly").addEventHandler(MouseEvent.CLICK, e -> {
            Input input = document.byId("typed-input").as(Input.class);
            boolean readOnly = input.isReadOnly();
            input.setReadOnly(!readOnly);
            log(document, "setReadOnly(" + !readOnly + ")");
        });

        document.byId("btn-input-select").addEventHandler(MouseEvent.CLICK, e -> {
            Input input = document.byId("typed-input").as(Input.class);
            input.select();
            log(document, "select() — text selected");
        });

        // ── Checkbox ─────────────────────────────────────────────────────
        document.byId("btn-checkbox-toggle").addEventHandler(MouseEvent.CLICK, e -> {
            Input cb = document.byId("typed-checkbox").as(Input.class);
            boolean checked = cb.isChecked();
            cb.setChecked(!checked);
            log(document, "setChecked(" + !checked + ") — was " + checked);
        });

        document.byId("btn-checkbox-read").addEventHandler(MouseEvent.CLICK, e -> {
            Input cb = document.byId("typed-checkbox").as(Input.class);
            log(document, "isChecked() => " + cb.isChecked());
        });

        // ── AnchorElement ────────────────────────────────────────────────
        document.byId("btn-anchor-get").addEventHandler(MouseEvent.CLICK, e -> {
            Anchor a = document.byId("typed-anchor").as(Anchor.class);
            log(document, "getHref() => \"" + a.getHref() + "\"");
            log(document, "getTarget() => \"" + a.getTarget() + "\"");
        });

        document.byId("btn-anchor-set").addEventHandler(MouseEvent.CLICK, e -> {
            Anchor a = document.byId("typed-anchor").as(Anchor.class);
            a.setHref("https://github.com/jux-toolkit");
            a.setTarget("_blank");
            log(document, "setHref('https://github.com/jux-toolkit'), setTarget('_blank')");
        });

        // ── FormElement ──────────────────────────────────────────────────
        document.byId("btn-form-get").addEventHandler(MouseEvent.CLICK, e -> {
            Form form = document.byId("typed-form").as(Form.class);
            log(document, "getAction() => \"" + form.getAction() + "\"");
            log(document, "getMethod() => \"" + form.getMethod() + "\"");
        });

        document.byId("btn-form-reset").addEventHandler(MouseEvent.CLICK, e -> {
            Form form = document.byId("typed-form").as(Form.class);
            form.reset();
            log(document, "form.reset()");
        });

        // ── SelectElement ────────────────────────────────────────────────
        document.byId("btn-select-get").addEventHandler(MouseEvent.CLICK, e -> {
            Select sel = document.byId("typed-select").as(Select.class);
            log(document, "getSelectedIndex() => " + sel.getSelectedIndex());
            log(document, "getSelectedValue() => \"" + sel.getSelectedValue() + "\"");
        });

        document.byId("btn-select-set").addEventHandler(MouseEvent.CLICK, e -> {
            Select sel = document.byId("typed-select").as(Select.class);
            int next = (sel.getSelectedIndex() + 1) % 4;
            sel.setSelectedIndex(next);
            log(document, "setSelectedIndex(" + next + ")");
        });

        // ── CanvasElement ────────────────────────────────────────────────
        document.byId("btn-canvas-info").addEventHandler(MouseEvent.CLICK, e -> {
            Canvas canvas = document.byId("typed-canvas").as(Canvas.class);
            log(document, "getCanvasWidth() => " + canvas.getCanvasWidth());
            log(document, "getCanvasHeight() => " + canvas.getCanvasHeight());
        });

        document.byId("btn-canvas-draw").addEventHandler(MouseEvent.CLICK, e -> {
            // Draw a simple gradient via JS
            document.executeScript(
                    "var c=document.getElementById('typed-canvas');"
                            + "var ctx=c.getContext('2d');"
                            + "var grd=ctx.createLinearGradient(0,0,200,0);"
                            + "grd.addColorStop(0,'#8b5cf6');"
                            + "grd.addColorStop(1,'#22d3ee');"
                            + "ctx.fillStyle=grd;"
                            + "ctx.fillRect(0,0,200,100);"
            );
            log(document, "Canvas drawn via executeScript (gradient)");
        });

        document.byId("btn-canvas-dataurl").addEventHandler(MouseEvent.CLICK, e -> {
            Canvas canvas = document.byId("typed-canvas").as(Canvas.class);
            String dataUrl = canvas.toDataURL("image/png");
            String preview = dataUrl != null && dataUrl.length() > 60
                    ? dataUrl.substring(0, 60) + "..." : dataUrl;
            log(document, "toDataURL('image/png') => " + preview);
        });

        document.byId("btn-canvas-resize").addEventHandler(MouseEvent.CLICK, e -> {
            Canvas canvas = document.byId("typed-canvas").as(Canvas.class);
            canvas.setCanvasWidth(300);
            canvas.setCanvasHeight(150);
            log(document, "setCanvasWidth(300), setCanvasHeight(150)");
        });

        // ── ImageElement ─────────────────────────────────────────────────
        document.byId("btn-img-info").addEventHandler(MouseEvent.CLICK, e -> {
            xss.it.jux.dom.Image img = document.byId("typed-image").as(xss.it.jux.dom.Image.class);
            log(document, "getSrc() => \"" + truncate(img.getSrc(), 60) + "\"");
            log(document, "getAlt() => \"" + img.getAlt() + "\"");
            log(document, "getNaturalWidth() => " + img.getNaturalWidth());
            log(document, "getNaturalHeight() => " + img.getNaturalHeight());
            log(document, "isComplete() => " + img.isComplete());
        });

        document.byId("btn-img-set").addEventHandler(MouseEvent.CLICK, e -> {
            xss.it.jux.dom.Image img = document.byId("typed-image").as(xss.it.jux.dom.Image.class);
            img.setSrc("https://picsum.photos/seed/jux/200/100");
            img.setAlt("Random image from picsum");
            log(document, "setSrc(picsum/200/100), setAlt('Random image from picsum')");
        });

        // ── Clear Log ────────────────────────────────────────────────────
        document.byId("btn-clear-typed-log").addEventHandler(MouseEvent.CLICK, e ->
                document.byId("typed-log").setInnerHtml(""));
    }

    /** Appends a timestamped entry to the log area. */
    private void log(Document document, String message) {
        String time = String.valueOf(System.currentTimeMillis() % 100000);
        document.byId("typed-log").appendHtml(
                document.create("div").className("log-entry").children(
                        document.create("span").className("log-time").text("[" + time + "]"),
                        document.create("span").text(" " + message)
                )
        );
        document.executeScript(
                "document.getElementById('typed-log').scrollTop = "
                        + "document.getElementById('typed-log').scrollHeight;");
    }

    private String truncate(String s, int max) {
        return (s != null && s.length() > max) ? s.substring(0, max) + "..." : (s != null ? s : "");
    }
}
