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

import xss.it.jux.base.binding.Bindings;
import xss.it.jux.base.binding.BooleanBinding;
import xss.it.jux.base.binding.IntegerBinding;
import xss.it.jux.base.binding.StringBinding;
import xss.it.jux.base.collections.JuxCollections;
import xss.it.jux.base.collections.ObservableList;
import xss.it.jux.base.property.SimpleBooleanProperty;
import xss.it.jux.base.property.SimpleStringProperty;
import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.InputEvent;
import xss.it.jux.dom.event.MouseEvent;

/**
 * Demonstrates property bindings from jux-base.
 *
 * <p>Covers unidirectional {@link xss.it.jux.base.property.Property#bind(xss.it.jux.base.property.ObservableValue)},
 * bidirectional {@link xss.it.jux.base.property.Property#bindBidirectional(xss.it.jux.base.property.Property)},
 * and computed bindings via {@link Bindings}.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/bindings.html")
public class BindingsPage extends JuxComponent {

    /** Item counter for the list demo. */
    private int itemCounter = 0;

    @Override
    protected void onMount(Element root, Document document) {

        // ── Bidirectional Binding ──
        SimpleStringProperty propA = new SimpleStringProperty("Hello");
        SimpleStringProperty propB = new SimpleStringProperty("Hello");
        propA.bindBidirectional(propB);

        document.byId("bind-bidi-a").setAttribute("value", propA.getValue());
        document.byId("bind-bidi-b").setAttribute("value", propB.getValue());
        document.byId("bind-bidi-display-a").setInnerText(propA.getValue());
        document.byId("bind-bidi-display-b").setInnerText(propB.getValue());

        propA.addListener((obs, oldVal, newVal) -> {
            document.byId("bind-bidi-display-a").setInnerText(newVal);
        });
        propB.addListener((obs, oldVal, newVal) -> {
            document.byId("bind-bidi-display-b").setInnerText(newVal);
        });

        document.byId("bind-bidi-a").addEventHandler(InputEvent.INPUT, e -> {
            propA.setValue(e.getValue());
            // Sync the other input field display
            document.byId("bind-bidi-b").setAttribute("value", propB.getValue());
        });
        document.byId("bind-bidi-b").addEventHandler(InputEvent.INPUT, e -> {
            propB.setValue(e.getValue());
            document.byId("bind-bidi-a").setAttribute("value", propA.getValue());
        });

        // ── Unidirectional Binding ──
        SimpleStringProperty source = new SimpleStringProperty("Source value");
        SimpleStringProperty mirror = new SimpleStringProperty();
        mirror.bind(source);

        document.byId("bind-uni-source").setAttribute("value", source.getValue());
        document.byId("bind-uni-mirror").setInnerText(mirror.getValue());
        document.byId("bind-uni-status").setInnerText("Bound");

        source.addListener((obs, oldVal, newVal) -> {
            document.byId("bind-uni-mirror").setInnerText(mirror.getValue());
        });

        document.byId("bind-uni-source").addEventHandler(InputEvent.INPUT, e -> {
            source.setValue(e.getValue());
        });

        document.byId("bind-uni-unbind").addEventHandler(MouseEvent.CLICK, e -> {
            mirror.unbind();
            document.byId("bind-uni-status").setInnerText("Unbound");
            document.byId("bind-uni-status").removeClass("text-emerald-400").addClass("text-red-400");
        });

        // ── createStringBinding (firstName + lastName -> fullName) ──
        SimpleStringProperty firstName = new SimpleStringProperty("John");
        SimpleStringProperty lastName = new SimpleStringProperty("Doe");

        StringBinding fullName = Bindings.createStringBinding(
                () -> firstName.getValue() + " " + lastName.getValue(),
                firstName, lastName
        );

        document.byId("bind-first-name").setAttribute("value", firstName.getValue());
        document.byId("bind-last-name").setAttribute("value", lastName.getValue());
        document.byId("bind-full-name").setInnerText(fullName.getValue());

        fullName.addListener((obs, oldVal, newVal) -> {
            document.byId("bind-full-name").setInnerText(newVal);
        });

        document.byId("bind-first-name").addEventHandler(InputEvent.INPUT, e -> {
            firstName.setValue(e.getValue());
        });
        document.byId("bind-last-name").addEventHandler(InputEvent.INPUT, e -> {
            lastName.setValue(e.getValue());
        });

        // ── Boolean Logic Bindings ──
        SimpleBooleanProperty boolA = new SimpleBooleanProperty(false);
        SimpleBooleanProperty boolB = new SimpleBooleanProperty(false);

        BooleanBinding andBinding = Bindings.and(boolA, boolB);
        BooleanBinding orBinding = Bindings.or(boolA, boolB);
        BooleanBinding notA = Bindings.not(boolA);

        updateBoolDisplay(document, boolA.getValue(), boolB.getValue(), andBinding, orBinding, notA);

        // Listeners to update display when any boolean changes
        Runnable updateBools = () -> updateBoolDisplay(document, boolA.getValue(), boolB.getValue(), andBinding, orBinding, notA);

        boolA.addListener((obs, oldVal, newVal) -> updateBools.run());
        boolB.addListener((obs, oldVal, newVal) -> updateBools.run());

        document.byId("bind-bool-a").addEventHandler(MouseEvent.CLICK, e -> {
            boolA.setValue(!boolA.getValue());
        });
        document.byId("bind-bool-b").addEventHandler(MouseEvent.CLICK, e -> {
            boolB.setValue(!boolB.getValue());
        });

        // ── size() / isEmpty() Bindings ──
        ObservableList<String> items = JuxCollections.observableArrayList();
        IntegerBinding sizeBinding = Bindings.size(items);
        BooleanBinding emptyBinding = Bindings.isEmpty(items);
        StringBinding sizeStr = Bindings.asString(sizeBinding);

        updateListDisplay(document, items, sizeBinding, emptyBinding);

        sizeBinding.addListener((obs, oldVal, newVal) -> {
            updateListDisplay(document, items, sizeBinding, emptyBinding);
        });

        document.byId("bind-list-add").addEventHandler(MouseEvent.CLICK, e -> {
            itemCounter++;
            items.add("Item #" + itemCounter);
        });

        document.byId("bind-list-remove").addEventHandler(MouseEvent.CLICK, e -> {
            if (!items.isEmpty()) {
                items.removeLast();
            }
        });

        document.byId("bind-list-clear").addEventHandler(MouseEvent.CLICK, e -> {
            items.clear();
        });
    }

    /**
     * Updates the boolean logic display section.
     */
    private void updateBoolDisplay(Document doc, boolean a, boolean b,
                                   BooleanBinding and, BooleanBinding or, BooleanBinding notA) {
        doc.byId("bind-bool-a-val").setInnerText(String.valueOf(a));
        doc.byId("bind-bool-b-val").setInnerText(String.valueOf(b));
        doc.byId("bind-and-result").setInnerText(String.valueOf(and.get()));
        doc.byId("bind-or-result").setInnerText(String.valueOf(or.get()));
        doc.byId("bind-not-result").setInnerText(String.valueOf(notA.get()));

        // Color coding
        setBoolColor(doc.byId("bind-bool-a-val"), a);
        setBoolColor(doc.byId("bind-bool-b-val"), b);
        setBoolColor(doc.byId("bind-and-result"), and.get());
        setBoolColor(doc.byId("bind-or-result"), or.get());
        setBoolColor(doc.byId("bind-not-result"), notA.get());
    }

    /**
     * Sets the text color of an element based on a boolean value.
     */
    private void setBoolColor(Element el, boolean value) {
        if (value) {
            el.removeClass("text-red-400").addClass("text-emerald-400");
        } else {
            el.removeClass("text-emerald-400").addClass("text-red-400");
        }
    }

    /**
     * Updates the list display, size, and isEmpty indicators.
     */
    private void updateListDisplay(Document doc, ObservableList<String> items,
                                   IntegerBinding sizeBinding, BooleanBinding emptyBinding) {
        doc.byId("bind-list-size").setInnerText(String.valueOf(sizeBinding.get()));
        doc.byId("bind-list-empty").setInnerText(String.valueOf(emptyBinding.get()));
        setBoolColor(doc.byId("bind-list-empty"), !emptyBinding.get());

        // Render items as tags
        Element container = doc.create("span");
        for (String item : items) {
            container.addChild(
                doc.create("span").className("inline-block", "px-2", "py-0.5", "mr-1.5", "mb-1.5", "rounded", "bg-violet-500/20", "text-violet-400", "text-xs").text(item)
            );
        }
        if (items.isEmpty()) {
            container.addChild(
                doc.create("span").className("text-gray-600", "text-xs", "italic").text("Empty list")
            );
        }
        doc.byId("bind-list-items").setInnerHtml(container);
    }
}
