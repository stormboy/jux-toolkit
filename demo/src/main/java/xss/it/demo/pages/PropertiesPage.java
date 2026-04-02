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

import xss.it.jux.base.property.*;
import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.InputEvent;
import xss.it.jux.dom.event.MouseEvent;

/**
 * Demonstrates all observable property types from jux-base.
 *
 * <p>Shows {@link SimpleStringProperty}, {@link SimpleIntegerProperty},
 * {@link SimpleDoubleProperty}, {@link SimpleBooleanProperty},
 * {@link SimpleLongProperty}, {@link SimpleFloatProperty},
 * {@link SimpleObjectProperty}, {@link ReadOnlyStringWrapper},
 * {@link ChangeListener}, and {@link InvalidationListener}.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/properties.html")
public class PropertiesPage extends JuxComponent {

    /** Counter for log entries to keep the log ordered. */
    private int logCounter = 0;

    @Override
    protected void onMount(Element root, Document document) {
        Element logArea = document.byId("prop-log");

        // ── StringProperty ──
        SimpleStringProperty stringProp = new SimpleStringProperty("Hello, Jux!");
        document.byId("prop-string-value").setInnerText(stringProp.getValue());

        stringProp.addListener((obs, oldVal, newVal) -> {
            document.byId("prop-string-value").setInnerText(newVal);
            appendLog(logArea, "StringProperty", oldVal, newVal);
        });

        document.byId("prop-string-input").addEventHandler(InputEvent.INPUT, e -> {
            stringProp.setValue(e.getValue());
        });

        // ── IntegerProperty ──
        SimpleIntegerProperty intProp = new SimpleIntegerProperty(42);
        document.byId("prop-int-value").setInnerText(String.valueOf(intProp.get()));

        intProp.addListener((obs, oldVal, newVal) -> {
            document.byId("prop-int-value").setInnerText(String.valueOf(newVal));
            appendLog(logArea, "IntegerProperty", String.valueOf(oldVal), String.valueOf(newVal));
        });

        document.byId("prop-int-input").addEventHandler(InputEvent.INPUT, e -> {
            try {
                intProp.set(Integer.parseInt(e.getValue()));
            } catch (NumberFormatException ignored) {
                // Ignore invalid integer input
            }
        });

        // ── DoubleProperty ──
        SimpleDoubleProperty doubleProp = new SimpleDoubleProperty(3.14159);
        document.byId("prop-double-value").setInnerText(String.valueOf(doubleProp.get()));

        doubleProp.addListener((obs, oldVal, newVal) -> {
            document.byId("prop-double-value").setInnerText(String.valueOf(newVal));
            appendLog(logArea, "DoubleProperty", String.valueOf(oldVal), String.valueOf(newVal));
        });

        document.byId("prop-double-input").addEventHandler(InputEvent.INPUT, e -> {
            try {
                doubleProp.set(Double.parseDouble(e.getValue()));
            } catch (NumberFormatException ignored) {
                // Ignore invalid double input
            }
        });

        // ── BooleanProperty ──
        SimpleBooleanProperty boolProp = new SimpleBooleanProperty(false);
        updateBooleanDisplay(document, boolProp.getValue());

        boolProp.addListener((obs, oldVal, newVal) -> {
            updateBooleanDisplay(document, newVal);
            appendLog(logArea, "BooleanProperty", String.valueOf(oldVal), String.valueOf(newVal));
        });

        document.byId("prop-bool-toggle").addEventHandler(MouseEvent.CLICK, e -> {
            boolProp.setValue(!boolProp.getValue());
        });

        // ── LongProperty ──
        SimpleLongProperty longProp = new SimpleLongProperty(9_876_543_210L);
        document.byId("prop-long-value").setInnerText(String.valueOf(longProp.get()));

        longProp.addListener((obs, oldVal, newVal) -> {
            document.byId("prop-long-value").setInnerText(String.valueOf(newVal));
            appendLog(logArea, "LongProperty", String.valueOf(oldVal), String.valueOf(newVal));
        });

        document.byId("prop-long-input").addEventHandler(InputEvent.INPUT, e -> {
            try {
                longProp.set(Long.parseLong(e.getValue()));
            } catch (NumberFormatException ignored) {
                // Ignore invalid long input
            }
        });

        // ── FloatProperty ──
        SimpleFloatProperty floatProp = new SimpleFloatProperty(2.718f);
        document.byId("prop-float-value").setInnerText(String.valueOf(floatProp.get()));

        floatProp.addListener((obs, oldVal, newVal) -> {
            document.byId("prop-float-value").setInnerText(String.valueOf(newVal));
            appendLog(logArea, "FloatProperty", String.valueOf(oldVal), String.valueOf(newVal));
        });

        document.byId("prop-float-input").addEventHandler(InputEvent.INPUT, e -> {
            try {
                floatProp.set(Float.parseFloat(e.getValue()));
            } catch (NumberFormatException ignored) {
                // Ignore invalid float input
            }
        });

        // ── ObjectProperty ──
        SimpleObjectProperty<String> objProp = new SimpleObjectProperty<>("Jux Toolkit");
        document.byId("prop-obj-value").setInnerText(String.valueOf(objProp.getValue()));

        objProp.addListener((obs, oldVal, newVal) -> {
            document.byId("prop-obj-value").setInnerText(String.valueOf(newVal));
            appendLog(logArea, "ObjectProperty<String>", String.valueOf(oldVal), String.valueOf(newVal));
        });

        document.byId("prop-obj-input").addEventHandler(InputEvent.INPUT, e -> {
            objProp.setValue(e.getValue());
        });

        // ── ReadOnlyStringWrapper ──
        ReadOnlyStringWrapper readOnlyWrapper = new ReadOnlyStringWrapper("Immutable outside");
        ReadOnlyStringProperty readOnlyProp = readOnlyWrapper.getReadOnlyProperty();
        document.byId("prop-readonly-value").setInnerText(readOnlyProp.getValue());

        readOnlyProp.addListener((obs, oldVal, newVal) -> {
            document.byId("prop-readonly-value").setInnerText(newVal);
            appendLog(logArea, "ReadOnlyString", oldVal, newVal);
        });

        // Internal setValue works on the wrapper, but not on the read-only view
        document.byId("prop-readonly-btn").addEventHandler(MouseEvent.CLICK, e -> {
            readOnlyWrapper.setValue("Updated internally #" + (++logCounter));
        });

        // ── InvalidationListener demo ──
        SimpleStringProperty invalidProp = new SimpleStringProperty("Watch me");
        document.byId("prop-invalidation-value").setInnerText(invalidProp.getValue());

        invalidProp.addListener((InvalidationListener) observable -> {
            String current = invalidProp.getValue();
            document.byId("prop-invalidation-value").setInnerText(current);
            appendInvalidationLog(logArea, current);
        });

        document.byId("prop-invalidation-input").addEventHandler(InputEvent.INPUT, e -> {
            invalidProp.setValue(e.getValue());
        });

        // ── Clear log button ──
        document.byId("prop-log-clear").addEventHandler(MouseEvent.CLICK, e -> {
            logArea.setInnerHtml("");
            logCounter = 0;
        });
    }

    /**
     * Appends a change log entry showing old and new values.
     *
     * @param logArea  the log element
     * @param propName the property name label
     * @param oldVal   the previous value
     * @param newVal   the new value
     */
    private void appendLog(Element logArea, String propName, String oldVal, String newVal) {
        logCounter++;
        Document document = getDocument();
        logArea.appendHtml(
            document.create("div").className("log-entry").children(
                document.create("span").className("log-time").text("[" + logCounter + "]"),
                document.create("span").text(" "),
                document.create("span").className("log-label").text(propName),
                document.create("span").text(" "),
                document.create("span").className("log-old").text(oldVal),
                document.create("span").text(" \u2192 "),
                document.create("span").className("log-new").text(newVal)
            )
        );
    }

    /**
     * Appends an invalidation log entry.
     *
     * @param logArea the log element
     * @param current the current value after invalidation
     */
    private void appendInvalidationLog(Element logArea, String current) {
        logCounter++;
        Document document = getDocument();
        logArea.appendHtml(
            document.create("div").className("log-entry").children(
                document.create("span").className("log-time").text("[" + logCounter + "]"),
                document.create("span").text(" "),
                document.create("span").className("log-label").text("Invalidated"),
                document.create("span").text(" current = "),
                document.create("span").className("log-new").text(current)
            )
        );
    }

    /**
     * Updates the boolean display chip and toggle button text.
     *
     * @param document the document
     * @param value    the boolean value
     */
    private void updateBooleanDisplay(Document document, boolean value) {
        document.byId("prop-bool-value").setInnerText(String.valueOf(value));
        if (value) {
            document.byId("prop-bool-value").removeClass("text-red-400").addClass("text-emerald-400");
        } else {
            document.byId("prop-bool-value").removeClass("text-emerald-400").addClass("text-red-400");
        }
    }

}
