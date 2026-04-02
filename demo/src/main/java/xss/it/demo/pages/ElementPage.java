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
import xss.it.jux.dom.Document;
import xss.it.jux.dom.DomRect;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.MouseEvent;

/**
 * Element API demo page for the Showcase.
 *
 * <p>Comprehensive playground demonstrating every method on the
 * {@link Element} interface: identity, attributes, CSS classes, inline
 * styles, content, DOM manipulation, state, focus, geometry, and
 * sub-selection.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/element.html")
public class ElementPage extends JuxComponent {

    @Override
    protected void onMount(Element root, Document document) {
        Element playground = document.byId("el-playground");

        // ── Identity ─────────────────────────────────────────────────────
        document.byId("btn-get-tagname").addEventHandler(MouseEvent.CLICK, e -> {
            String tag = playground.getTagName();
            log(document, "getTagName() => " + tag);
        });

        document.byId("btn-get-id").addEventHandler(MouseEvent.CLICK, e -> {
            String id = playground.getId();
            log(document, "getId() => \"" + id + "\"");
        });

        document.byId("btn-set-id").addEventHandler(MouseEvent.CLICK, e -> {
            String newId = document.byId("input-set-id").evaluate("el.value");
            if (newId == null || newId.isBlank()) newId = "el-playground";
            playground.setId(newId);
            log(document, "setId('" + newId + "')");
        });

        // ── Attributes ───────────────────────────────────────────────────
        document.byId("btn-set-attr").addEventHandler(MouseEvent.CLICK, e -> {
            String name = document.byId("attr-name").evaluate("el.value");
            String value = document.byId("attr-value").evaluate("el.value");
            if (name == null || name.isBlank()) { name = "data-demo"; value = "hello"; }
            if (value == null) value = "";
            playground.setAttribute(name, value);
            log(document, "setAttribute('" + name + "', '" + value + "')");
        });

        document.byId("btn-get-attr").addEventHandler(MouseEvent.CLICK, e -> {
            String name = document.byId("attr-name").evaluate("el.value");
            if (name == null || name.isBlank()) name = "data-demo";
            String val = playground.getAttribute(name);
            log(document, "getAttribute('" + name + "') => " + (val != null ? "\"" + val + "\"" : "null"));
        });

        document.byId("btn-remove-attr").addEventHandler(MouseEvent.CLICK, e -> {
            String name = document.byId("attr-name").evaluate("el.value");
            if (name == null || name.isBlank()) name = "data-demo";
            playground.removeAttribute(name);
            log(document, "removeAttribute('" + name + "')");
        });

        document.byId("btn-has-attr").addEventHandler(MouseEvent.CLICK, e -> {
            String name = document.byId("attr-name").evaluate("el.value");
            if (name == null || name.isBlank()) name = "data-demo";
            boolean has = playground.hasAttribute(name);
            log(document, "hasAttribute('" + name + "') => " + has);
        });

        // ── CSS Classes ──────────────────────────────────────────────────
        document.byId("btn-add-class").addEventHandler(MouseEvent.CLICK, e -> {
            String cls = document.byId("class-input").evaluate("el.value");
            if (cls == null || cls.isBlank()) cls = "pulse-border";
            playground.addClass(cls);
            log(document, "addClass('" + cls + "')");
        });

        document.byId("btn-remove-class").addEventHandler(MouseEvent.CLICK, e -> {
            String cls = document.byId("class-input").evaluate("el.value");
            if (cls == null || cls.isBlank()) cls = "pulse-border";
            playground.removeClass(cls);
            log(document, "removeClass('" + cls + "')");
        });

        document.byId("btn-toggle-class").addEventHandler(MouseEvent.CLICK, e -> {
            String cls = document.byId("class-input").evaluate("el.value");
            if (cls == null || cls.isBlank()) cls = "pulse-border";
            playground.toggleClass(cls);
            log(document, "toggleClass('" + cls + "')");
        });

        document.byId("btn-has-class").addEventHandler(MouseEvent.CLICK, e -> {
            String cls = document.byId("class-input").evaluate("el.value");
            if (cls == null || cls.isBlank()) cls = "pulse-border";
            boolean has = playground.hasClass(cls);
            log(document, "hasClass('" + cls + "') => " + has);
        });

        document.byId("btn-get-classname").addEventHandler(MouseEvent.CLICK, e -> {
            String cn = playground.getClassName();
            log(document, "getClassName() => \"" + cn + "\"");
        });

        // ── Inline Styles ────────────────────────────────────────────────
        document.byId("btn-set-style").addEventHandler(MouseEvent.CLICK, e -> {
            String prop = document.byId("style-prop").evaluate("el.value");
            String val = document.byId("style-value").evaluate("el.value");
            if (prop == null || prop.isBlank()) { prop = "background"; val = "rgba(139,92,246,0.2)"; }
            if (val == null) val = "";
            playground.setStyle(prop, val);
            log(document, "setStyle('" + prop + "', '" + val + "')");
        });

        document.byId("btn-get-style").addEventHandler(MouseEvent.CLICK, e -> {
            String prop = document.byId("style-prop").evaluate("el.value");
            if (prop == null || prop.isBlank()) prop = "background";
            String val = playground.getStyle(prop);
            log(document, "getStyle('" + prop + "') => " + (val != null ? "\"" + val + "\"" : "null"));
        });

        document.byId("btn-remove-style").addEventHandler(MouseEvent.CLICK, e -> {
            String prop = document.byId("style-prop").evaluate("el.value");
            if (prop == null || prop.isBlank()) prop = "background";
            playground.removeStyle(prop);
            log(document, "removeStyle('" + prop + "')");
        });

        // ── Content ──────────────────────────────────────────────────────
        document.byId("btn-set-innerhtml").addEventHandler(MouseEvent.CLICK, e -> {
            String html = document.byId("content-input").evaluate("el.value");
            if (html == null || html.isBlank()) {
                playground.setInnerHtml(
                        document.create("strong").className("text-violet-400").text("New HTML!"));
            } else {
                playground.setInnerHtml(html);
            }
            log(document, "setInnerHtml(...)");
        });

        document.byId("btn-get-innerhtml").addEventHandler(MouseEvent.CLICK, e -> {
            String html = playground.getInnerHtml();
            log(document, "getInnerHtml() => \"" + truncate(html, 80) + "\"");
        });

        document.byId("btn-set-innertext").addEventHandler(MouseEvent.CLICK, e -> {
            String text = document.byId("content-input").evaluate("el.value");
            if (text == null || text.isBlank()) text = "Plain text content";
            playground.setInnerText(text);
            log(document, "setInnerText('" + text + "')");
        });

        document.byId("btn-get-innertext").addEventHandler(MouseEvent.CLICK, e -> {
            String text = playground.getInnerText();
            log(document, "getInnerText() => \"" + truncate(text, 80) + "\"");
        });

        // ── DOM Manipulation ─────────────────────────────────────────────
        document.byId("btn-append").addEventHandler(MouseEvent.CLICK, e -> {
            playground.appendHtml(
                document.create("div").className("text-emerald-400", "text-xs", "mt-1").text("Appended item")
            );
            log(document, "appendHtml(...)");
        });

        document.byId("btn-prepend").addEventHandler(MouseEvent.CLICK, e -> {
            playground.prependHtml(
                document.create("div").className("text-amber-400", "text-xs", "mb-1").text("Prepended item")
            );
            log(document, "prependHtml(...)");
        });

        document.byId("btn-remove-child").addEventHandler(MouseEvent.CLICK, e -> {
            Element last = playground.find("div:last-child");
            if (last != null && last.exists()) {
                last.remove();
                log(document, "Last child removed via remove()");
            } else {
                log(document, "No child elements to remove");
            }
        });

        // ── State ────────────────────────────────────────────────────────
        document.byId("btn-toggle-visible").addEventHandler(MouseEvent.CLICK, e -> {
            boolean visible = playground.isVisible();
            playground.setVisible(!visible);
            log(document, "setVisible(" + !visible + ") — was " + visible);
        });

        document.byId("btn-toggle-disabled").addEventHandler(MouseEvent.CLICK, e -> {
            boolean disabled = playground.isDisabled();
            playground.setDisabled(!disabled);
            log(document, "setDisabled(" + !disabled + ") — was " + disabled);
        });

        // ── Focus ────────────────────────────────────────────────────────
        document.byId("btn-focus").addEventHandler(MouseEvent.CLICK, e -> {
            document.byId("focus-target").focus();
            log(document, "focus() on #focus-target");
        });

        document.byId("btn-blur").addEventHandler(MouseEvent.CLICK, e -> {
            document.byId("focus-target").blur();
            log(document, "blur() on #focus-target");
        });

        document.byId("btn-click").addEventHandler(MouseEvent.CLICK, e -> {
            document.byId("click-target").click();
            log(document, "click() on #click-target (programmatic)");
        });

        document.byId("btn-scroll-into").addEventHandler(MouseEvent.CLICK, e -> {
            document.byId("scroll-target").scrollIntoView();
            log(document, "scrollIntoView() on #scroll-target");
        });

        // Click target handler
        document.byId("click-target").addEventHandler(MouseEvent.CLICK, e ->
                log(document, "Click target received click event!"));

        // ── Geometry ─────────────────────────────────────────────────────
        document.byId("btn-get-rect").addEventHandler(MouseEvent.CLICK, e -> {
            DomRect rect = playground.getBoundingRect();
            String info = String.format("x=%.0f y=%.0f w=%.0f h=%.0f top=%.0f right=%.0f bottom=%.0f left=%.0f",
                    rect.x(), rect.y(), rect.width(), rect.height(),
                    rect.top(), rect.right(), rect.bottom(), rect.left());
            log(document, "getBoundingRect() => " + info);
            document.byId("rect-display").setInnerText(info);
        });

        // ── Query ────────────────────────────────────────────────────────
        document.byId("btn-exists").addEventHandler(MouseEvent.CLICK, e -> {
            boolean exists = playground.exists();
            log(document, "exists() => " + exists);
        });

        document.byId("btn-count").addEventHandler(MouseEvent.CLICK, e -> {
            int count = document.select(".el-count-item").count();
            log(document, "select('.el-count-item').count() => " + count);
        });

        // ── Sub-selection ────────────────────────────────────────────────
        document.byId("btn-find").addEventHandler(MouseEvent.CLICK, e -> {
            Element found = playground.find(".sub-item");
            int count = found.count();
            log(document, "playground.find('.sub-item') => " + count + " element(s)");
        });

        document.byId("btn-nth").addEventHandler(MouseEvent.CLICK, e -> {
            Element second = document.select(".el-count-item").nth(1);
            String text = second.getInnerText();
            log(document, "select('.el-count-item').nth(1) => \"" + text + "\"");
        });

        document.byId("btn-foreach").addEventHandler(MouseEvent.CLICK, e -> {
            final int[] idx = {0};
            document.select(".el-count-item").forEach(el -> {
                el.setInnerText("Item #" + idx[0]);
                idx[0]++;
            });
            log(document, "forEach() — updated " + idx[0] + " elements");
        });

        // ── Reset ────────────────────────────────────────────────────────
        document.byId("btn-reset-playground").addEventHandler(MouseEvent.CLICK, e -> {
            playground.setInnerHtml(
                document.create("div").children(
                    document.create("div").className("sub-item", "text-gray-400", "text-sm").text("Default playground content"),
                    document.create("div").className("sub-item", "el-count-item", "text-gray-500", "text-xs").text("Countable A"),
                    document.create("div").className("sub-item", "el-count-item", "text-gray-500", "text-xs").text("Countable B"),
                    document.create("div").className("sub-item", "el-count-item", "text-gray-500", "text-xs").text("Countable C")
                )
            );
            playground.removeStyle("background");
            playground.removeStyle("border-color");
            playground.setVisible(true);
            playground.setDisabled(false);
            log(document, "Playground reset to default");
        });

        // ── Clear Log ────────────────────────────────────────────────────
        document.byId("btn-clear-el-log").addEventHandler(MouseEvent.CLICK, e ->
                document.byId("el-log").setInnerHtml(""));
    }

    /**
     * Appends a timestamped entry to the log area.
     */
    private void log(Document document, String message) {
        String time = String.valueOf(System.currentTimeMillis() % 100000);
        document.byId("el-log").appendHtml(
            document.create("div").className("log-entry").children(
                document.create("span").className("log-time").text("[" + time + "]"),
                document.create("span").text(" " + message)
            )
        );
        document.executeScript(
                "document.getElementById('el-log').scrollTop = "
                        + "document.getElementById('el-log').scrollHeight;");
    }

    /** Truncates a string with ellipsis. */
    private String truncate(String s, int max) {
        return (s != null && s.length() > max) ? s.substring(0, max) + "..." : (s != null ? s : "");
    }
}
