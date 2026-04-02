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

/**
 * Builds JavaScript expressions for DOM read and write operations.
 *
 * <p>All output is parameterised through {@link JsString#quote(String)} so that
 * no user content is interpolated unsafely.</p>
 *
 * <p>Write methods produce per-element statements intended to run inside a
 * {@code querySelectorAll(...).forEach(el => { ... })} loop. The {@code el}
 * variable is assumed to be in scope.</p>
 *
 * <p>Read methods produce complete expressions that use {@code querySelector}
 * to target the first matching element.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
final class JsExprBuilder {

    /**
     * Private constructor to prevent instantiation.
     */
    private JsExprBuilder() {}

    // ── Write expressions (per-element, reference "el") ─────────────

    /**
     * Sets an attribute on the element.
     *
     * @param selector the CSS selector
     * @param name     the attribute name
     * @param value    the attribute value
     * @return the JS expression targeting all matching elements
     */
    static String setAttribute(String selector, String name, String value) {
        return writeAll(selector, "el.setAttribute(%s,%s)".formatted(
                JsString.quote(name), JsString.quote(value)));
    }

    /**
     * Removes an attribute from the element.
     *
     * @param selector the CSS selector
     * @param name     the attribute name
     * @return the JS expression targeting all matching elements
     */
    static String removeAttribute(String selector, String name) {
        return writeAll(selector, "el.removeAttribute(%s)".formatted(JsString.quote(name)));
    }

    /**
     * Adds a CSS class to the element.
     *
     * @param selector  the CSS selector
     * @param className the class name to add
     * @return the JS expression targeting all matching elements
     */
    static String addClass(String selector, String className) {
        return writeAll(selector, "el.classList.add(%s)".formatted(JsString.quote(className)));
    }

    /**
     * Removes a CSS class from the element.
     *
     * @param selector  the CSS selector
     * @param className the class name to remove
     * @return the JS expression targeting all matching elements
     */
    static String removeClass(String selector, String className) {
        return writeAll(selector, "el.classList.remove(%s)".formatted(JsString.quote(className)));
    }

    /**
     * Toggles a CSS class on the element.
     *
     * @param selector  the CSS selector
     * @param className the class name to toggle
     * @return the JS expression targeting all matching elements
     */
    static String toggleClass(String selector, String className) {
        return writeAll(selector, "el.classList.toggle(%s)".formatted(JsString.quote(className)));
    }

    /**
     * Sets a CSS style property on the element.
     *
     * @param selector the CSS selector
     * @param prop     the CSS property name
     * @param value    the CSS property value
     * @return the JS expression targeting all matching elements
     */
    static String setStyle(String selector, String prop, String value) {
        return writeAll(selector, "el.style.setProperty(%s,%s)".formatted(
                JsString.quote(prop), JsString.quote(value)));
    }

    /**
     * Removes a CSS style property from the element.
     *
     * @param selector the CSS selector
     * @param prop     the CSS property name
     * @return the JS expression targeting all matching elements
     */
    static String removeStyle(String selector, String prop) {
        return writeAll(selector, "el.style.removeProperty(%s)".formatted(JsString.quote(prop)));
    }

    /**
     * Sets the inner HTML of the element.
     *
     * @param selector the CSS selector
     * @param html     the HTML content
     * @return the JS expression targeting all matching elements
     */
    static String setInnerHtml(String selector, String html) {
        return writeAll(selector, "el.innerHTML=%s".formatted(JsString.quote(html)));
    }

    /**
     * Sets the inner text of the element.
     *
     * @param selector the CSS selector
     * @param text     the text content
     * @return the JS expression targeting all matching elements
     */
    static String setInnerText(String selector, String text) {
        return writeAll(selector, "el.innerText=%s".formatted(JsString.quote(text)));
    }

    /**
     * Sets the outer HTML of the element.
     *
     * @param selector the CSS selector
     * @param html     the HTML content
     * @return the JS expression targeting all matching elements
     */
    static String setOuterHtml(String selector, String html) {
        return writeAll(selector, "el.outerHTML=%s".formatted(JsString.quote(html)));
    }

    /**
     * Sets a JavaScript property on the element to a string value.
     *
     * @param selector the CSS selector
     * @param prop     the property name
     * @param value    the property value
     * @return the JS expression targeting all matching elements
     */
    static String setProperty(String selector, String prop, String value) {
        return writeAll(selector, "el[%s]=%s".formatted(
                JsString.quote(prop), JsString.quote(value)));
    }

    /**
     * Sets a JavaScript boolean property on the element.
     *
     * @param selector the CSS selector
     * @param prop     the property name
     * @param value    the boolean value
     * @return the JS expression targeting all matching elements
     */
    static String setBoolProperty(String selector, String prop, boolean value) {
        return writeAll(selector, "el[%s]=%s".formatted(JsString.quote(prop), value));
    }

    /**
     * Focuses the element.
     *
     * @param selector the CSS selector
     * @return the JS expression targeting all matching elements
     */
    static String focus(String selector) {
        return writeAll(selector, "el.focus()");
    }

    /**
     * Removes focus from the element.
     *
     * @param selector the CSS selector
     * @return the JS expression targeting all matching elements
     */
    static String blur(String selector) {
        return writeAll(selector, "el.blur()");
    }

    /**
     * Simulates a click on the element.
     *
     * @param selector the CSS selector
     * @return the JS expression targeting all matching elements
     */
    static String click(String selector) {
        return writeAll(selector, "el.click()");
    }

    /**
     * Scrolls the element into view.
     *
     * @param selector the CSS selector
     * @return the JS expression targeting all matching elements
     */
    static String scrollIntoView(String selector) {
        return writeAll(selector, "el.scrollIntoView({behavior:'smooth',block:'start'})");
    }

    /**
     * Removes the element from the DOM.
     *
     * @param selector the CSS selector
     * @return the JS expression targeting all matching elements
     */
    static String remove(String selector) {
        return writeAll(selector, "el.remove()");
    }

    /**
     * Appends HTML content to the end of the element.
     *
     * @param selector the CSS selector
     * @param html     the HTML content to append
     * @return the JS expression targeting all matching elements
     */
    static String appendHtml(String selector, String html) {
        return writeAll(selector, "el.insertAdjacentHTML('beforeend',%s)".formatted(
                JsString.quote(html)));
    }

    /**
     * Prepends HTML content to the beginning of the element.
     *
     * @param selector the CSS selector
     * @param html     the HTML content to prepend
     * @return the JS expression targeting all matching elements
     */
    static String prependHtml(String selector, String html) {
        return writeAll(selector, "el.insertAdjacentHTML('afterbegin',%s)".formatted(
                JsString.quote(html)));
    }

    /**
     * Inserts HTML content before the element.
     *
     * @param selector the CSS selector
     * @param html     the HTML content to insert
     * @return the JS expression targeting all matching elements
     */
    static String insertBefore(String selector, String html) {
        return writeAll(selector, "el.insertAdjacentHTML('beforebegin',%s)".formatted(
                JsString.quote(html)));
    }

    /**
     * Inserts HTML content after the element.
     *
     * @param selector the CSS selector
     * @param html     the HTML content to insert
     * @return the JS expression targeting all matching elements
     */
    static String insertAfter(String selector, String html) {
        return writeAll(selector, "el.insertAdjacentHTML('afterend',%s)".formatted(
                JsString.quote(html)));
    }

    /**
     * Sets the visibility of the element via a hidden class.
     *
     * @param selector the CSS selector
     * @param visible  {@code true} to show, {@code false} to hide
     * @return the JS expression targeting all matching elements
     */
    static String setVisible(String selector, boolean visible) {
        return visible
                ? writeAll(selector, "el.style.removeProperty('display')")
                : writeAll(selector, "el.style.setProperty('display','none')");
    }

    /**
     * Sets the disabled property of the element.
     *
     * @param selector the CSS selector
     * @param disabled {@code true} to disable, {@code false} to enable
     * @return the JS expression targeting all matching elements
     */
    static String setDisabled(String selector, boolean disabled) {
        return writeAll(selector, "el.disabled=%s".formatted(disabled));
    }

    /**
     * Sets the id attribute on the element.
     *
     * @param selector the CSS selector
     * @param id       the id value
     * @return the JS expression targeting all matching elements
     */
    static String setId(String selector, String id) {
        return writeAll(selector, "el.id=%s".formatted(JsString.quote(id)));
    }

    // ── Read expressions (querySelector -- first match only) ────────

    /**
     * Reads the tag name from the first matching element.
     *
     * @param selector the CSS selector
     * @return the JS expression that returns the tag name
     */
    static String readTagName(String selector) {
        return "(document.querySelector(%s)||{}).tagName??''".formatted(JsString.quote(selector));
    }

    /**
     * Reads the id attribute from the first matching element.
     *
     * @param selector the CSS selector
     * @return the JS expression that returns the id
     */
    static String readId(String selector) {
        return "(document.querySelector(%s)||{}).id??''".formatted(JsString.quote(selector));
    }

    /**
     * Reads an attribute value from the first matching element.
     *
     * @param selector the CSS selector
     * @param name     the attribute name
     * @return the JS expression that returns the attribute value
     */
    static String readAttribute(String selector, String name) {
        return "(()=>{const el=document.querySelector(%s);return el?el.getAttribute(%s):null;})()"
                .formatted(JsString.quote(selector), JsString.quote(name));
    }

    /**
     * Checks whether the first matching element has the specified attribute.
     *
     * @param selector the CSS selector
     * @param name     the attribute name
     * @return the JS expression that returns a boolean
     */
    static String readHasAttribute(String selector, String name) {
        return "(()=>{const el=document.querySelector(%s);return el?el.hasAttribute(%s):false;})()"
                .formatted(JsString.quote(selector), JsString.quote(name));
    }

    /**
     * Reads the className string from the first matching element.
     *
     * @param selector the CSS selector
     * @return the JS expression that returns the className
     */
    static String readClassName(String selector) {
        return "(document.querySelector(%s)||{}).className??''".formatted(JsString.quote(selector));
    }

    /**
     * Reads an inline style property from the first matching element.
     *
     * @param selector the CSS selector
     * @param prop     the CSS property name
     * @return the JS expression that returns the style value
     */
    static String readStyle(String selector, String prop) {
        return "(()=>{const el=document.querySelector(%s);return el?el.style.getPropertyValue(%s):'';})()"
                .formatted(JsString.quote(selector), JsString.quote(prop));
    }

    /**
     * Reads the inner text from the first matching element.
     *
     * @param selector the CSS selector
     * @return the JS expression that returns the inner text
     */
    static String readInnerText(String selector) {
        return "(document.querySelector(%s)||{}).innerText??''".formatted(JsString.quote(selector));
    }

    /**
     * Reads the inner HTML from the first matching element.
     *
     * @param selector the CSS selector
     * @return the JS expression that returns the inner HTML
     */
    static String readInnerHtml(String selector) {
        return "(document.querySelector(%s)||{}).innerHTML??''".formatted(JsString.quote(selector));
    }

    /**
     * Reads the outer HTML from the first matching element.
     *
     * @param selector the CSS selector
     * @return the JS expression that returns the outer HTML
     */
    static String readOuterHtml(String selector) {
        return "(document.querySelector(%s)||{}).outerHTML??''".formatted(JsString.quote(selector));
    }

    /**
     * Checks whether the first matching element has a given CSS class.
     *
     * @param selector the CSS selector
     * @param cls      the class name to check
     * @return the JS expression that returns a boolean
     */
    static String readHasClass(String selector, String cls) {
        return "(document.querySelector(%s)||{classList:{contains:()=>false}}).classList.contains(%s)"
                .formatted(JsString.quote(selector), JsString.quote(cls));
    }

    /**
     * Reads the visibility state of the first matching element.
     *
     * @param selector the CSS selector
     * @return the JS expression that returns a boolean
     */
    static String readVisible(String selector) {
        return "(()=>{const el=document.querySelector(%s);return el?el.style.display!=='none':false;})()"
                .formatted(JsString.quote(selector));
    }

    /**
     * Reads the disabled state of the first matching element.
     *
     * @param selector the CSS selector
     * @return the JS expression that returns a boolean
     */
    static String readDisabled(String selector) {
        return "!!(document.querySelector(%s)||{}).disabled".formatted(JsString.quote(selector));
    }

    /**
     * Reads the bounding rectangle of the first matching element.
     *
     * @param selector the CSS selector
     * @return the JS expression that returns a JSON string
     */
    static String readBoundingRect(String selector) {
        return """
            JSON.stringify((()=>{
              const el=document.querySelector(%s);
              if(!el) return {x:0,y:0,width:0,height:0,top:0,right:0,bottom:0,left:0};
              const r=el.getBoundingClientRect();
              return {x:r.x,y:r.y,width:r.width,height:r.height,\
            top:r.top,right:r.right,bottom:r.bottom,left:r.left};
            })())""".formatted(JsString.quote(selector));
    }

    /**
     * Checks whether at least one element matches the selector.
     *
     * @param selector the CSS selector
     * @return the JS expression that returns a boolean
     */
    static String readExists(String selector) {
        return "document.querySelector(%s)!==null".formatted(JsString.quote(selector));
    }

    /**
     * Counts the number of elements matching the selector.
     *
     * @param selector the CSS selector
     * @return the JS expression that returns an integer
     */
    static String readCount(String selector) {
        return "document.querySelectorAll(%s).length".formatted(JsString.quote(selector));
    }

    /**
     * Evaluates a custom JS expression with the first matching element as {@code el}.
     *
     * @param selector     the CSS selector
     * @param jsExpression the JS expression to evaluate (may reference {@code el})
     * @return the JS expression wrapping the custom evaluation
     */
    static String readEvaluate(String selector, String jsExpression) {
        return "(()=>{const el=document.querySelector(%s);if(!el)return null;return %s;})()"
                .formatted(JsString.quote(selector), jsExpression);
    }

    // ── Children operations ────────────────────────────────────────

    /**
     * Generates JS to create a new element and store it in a global registry.
     * The element gets a data-jux-id attribute for later lookup.
     *
     * @param tagName the HTML tag name
     * @param juxId   the unique jux ID
     * @return the JS expression
     */
    static String createElement(String tagName, String juxId) {
        return "(function(){" +
            "var el=document.createElement(" + JsString.quote(tagName) + ");" +
            "el.setAttribute('data-jux-id'," + JsString.quote(juxId) + ");" +
            "window.__jux_elements=window.__jux_elements||{};" +
            "window.__jux_elements[" + JsString.quote(juxId) + "]=el;" +
            "})()";
    }

    /**
     * Generates JS to append a child element (by jux-id) to a parent (by selector).
     *
     * @param parentSelector the CSS selector for the parent
     * @param childJuxId     the jux ID of the child
     * @return the JS expression
     */
    static String appendChild(String parentSelector, String childJuxId) {
        return "(function(){" +
            "var p=document.querySelector(" + JsString.quote(parentSelector) + ");" +
            "var c=window.__jux_elements&&window.__jux_elements[" + JsString.quote(childJuxId) + "]" +
            "||document.querySelector('[data-jux-id=\"" + JsString.escape(childJuxId) + "\"]');" +
            "if(p&&c)p.appendChild(c);" +
            "})()";
    }

    /**
     * Generates JS to remove a child element (by jux-id) from its parent.
     *
     * @param childJuxId the jux ID of the child
     * @return the JS expression
     */
    static String removeChild(String childJuxId) {
        return "(function(){" +
            "var c=document.querySelector('[data-jux-id=\"" + JsString.escape(childJuxId) + "\"]');" +
            "if(c&&c.parentNode)c.parentNode.removeChild(c);" +
            "})()";
    }

    /**
     * Generates JS to insert a child before a reference sibling.
     *
     * @param parentSelector the CSS selector for the parent
     * @param childJuxId     the jux ID of the child to insert
     * @param refChildJuxId  the jux ID of the reference sibling
     * @return the JS expression
     */
    static String insertChildBefore(String parentSelector, String childJuxId, String refChildJuxId) {
        return "(function(){" +
            "var p=document.querySelector(" + JsString.quote(parentSelector) + ");" +
            "var c=window.__jux_elements&&window.__jux_elements[" + JsString.quote(childJuxId) + "]" +
            "||document.querySelector('[data-jux-id=\"" + JsString.escape(childJuxId) + "\"]');" +
            "var ref=document.querySelector('[data-jux-id=\"" + JsString.escape(refChildJuxId) + "\"]');" +
            "if(p&&c)p.insertBefore(c,ref);" +
            "})()";
    }

    // ── Typed property read expressions ──────────────────────────────

    /**
     * Reads a JavaScript property (not an HTML attribute) as a string.
     *
     * @param selector the CSS selector
     * @param prop     the JS property name (e.g. {@code "value"}, {@code "type"})
     * @return the JS expression that returns the property value as a string
     */
    static String readProperty(String selector, String prop) {
        return "(()=>{const el=document.querySelector(%s);return el?String(el[%s]??''):'';})()".formatted(
                JsString.quote(selector), JsString.quote(prop));
    }

    /**
     * Reads a boolean JavaScript property.
     *
     * @param selector the CSS selector
     * @param prop     the JS property name (e.g. {@code "checked"}, {@code "readOnly"})
     * @return the JS expression that returns {@code "true"} or {@code "false"}
     */
    static String readBoolProperty(String selector, String prop) {
        return "(()=>{const el=document.querySelector(%s);return el?String(!!el[%s]):'false';})()".formatted(
                JsString.quote(selector), JsString.quote(prop));
    }

    /**
     * Reads an integer JavaScript property.
     *
     * @param selector the CSS selector
     * @param prop     the JS property name (e.g. {@code "maxLength"}, {@code "selectedIndex"})
     * @return the JS expression that returns the property value as a string number
     */
    static String readIntProperty(String selector, String prop) {
        return "(()=>{const el=document.querySelector(%s);return el?String(el[%s]??0):'0';})()".formatted(
                JsString.quote(selector), JsString.quote(prop));
    }

    /**
     * Reads a double JavaScript property.
     *
     * @param selector the CSS selector
     * @param prop     the JS property name (e.g. {@code "currentTime"}, {@code "volume"})
     * @return the JS expression that returns the property value as a string number
     */
    static String readDoubleProperty(String selector, String prop) {
        return "(()=>{const el=document.querySelector(%s);return el?String(el[%s]??0):'0';})()".formatted(
                JsString.quote(selector), JsString.quote(prop));
    }

    /**
     * Sets an integer JavaScript property on the element.
     *
     * @param selector the CSS selector
     * @param prop     the property name
     * @param value    the integer value
     * @return the JS expression targeting all matching elements
     */
    static String setIntProperty(String selector, String prop, int value) {
        return writeAll(selector, "el[%s]=%d".formatted(JsString.quote(prop), value));
    }

    /**
     * Sets a double JavaScript property on the element.
     *
     * @param selector the CSS selector
     * @param prop     the property name
     * @param value    the double value
     * @return the JS expression targeting all matching elements
     */
    static String setDoubleProperty(String selector, String prop, double value) {
        return writeAll(selector, "el[%s]=%s".formatted(JsString.quote(prop), value));
    }

    /**
     * Allowed DOM method names that can be called via {@link #callMethod}.
     * This whitelist prevents arbitrary JavaScript injection through method names.
     */
    private static final java.util.Set<String> ALLOWED_METHODS = java.util.Set.of(
            "click", "focus", "blur", "select", "submit", "reset",
            "play", "pause", "scrollIntoView", "remove"
    );

    /**
     * Calls a no-argument method on the element. The method name must be in the
     * {@link #ALLOWED_METHODS} whitelist to prevent JavaScript injection.
     *
     * @param selector the CSS selector
     * @param method   the method name (e.g. {@code "select"}, {@code "submit"}, {@code "play"})
     * @return the JS expression targeting all matching elements
     * @throws IllegalArgumentException if the method name is not in the whitelist
     */
    static String callMethod(String selector, String method) {
        if (!ALLOWED_METHODS.contains(method)) {
            throw new IllegalArgumentException("Disallowed DOM method: " + method);
        }
        return writeAll(selector, "el.%s()".formatted(method));
    }

    /**
     * Calls {@code toDataURL(type)} on a canvas element and returns the result.
     *
     * @param selector the CSS selector
     * @param type     the MIME type (e.g. {@code "image/png"})
     * @return the JS expression that returns the data URL string
     */
    static String readToDataURL(String selector, String type) {
        return "(()=>{const el=document.querySelector(%s);return el&&el.toDataURL?el.toDataURL(%s):'';})()".formatted(
                JsString.quote(selector), JsString.quote(type));
    }

    // ── Internal helpers ────────────────────────────────────────────

    /**
     * Wraps a per-element JS statement into a {@code querySelectorAll(...).forEach} call.
     *
     * @param selector    the CSS selector
     * @param jsStatement the JS statement using {@code el}
     * @return the complete JS expression targeting all matching elements
     */
    private static String writeAll(String selector, String jsStatement) {
        return "document.querySelectorAll(%s).forEach(el=>{%s})"
                .formatted(JsString.quote(selector), jsStatement);
    }
}
