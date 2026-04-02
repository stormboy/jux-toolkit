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

module xss.it.jux.ui {
    requires java.logging;
    requires java.desktop;
    requires transitive xss.it.jux.base;
    requires transitive xss.it.jux.core;
    requires transitive xss.it.jux.dom;
    requires transitive xss.it.jux.net;

    // Jackson Databind — POJO serialization/deserialization for IPC
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.datatype.jdk8;

    exports xss.it.jux.ui;
    exports xss.it.jux.ui.gui;
    exports xss.it.jux.ui.ipc;
    exports xss.it.jux.ui.gui.events;
    exports xss.it.jux.ui.gui.misc;
    exports xss.it.jux.ui.dialog;
    exports xss.it.jux.ui.menu;
    exports xss.it.jux.ui.tray;
    exports xss.it.jux.ui.notification;
    exports xss.it.jux.ui.plugin;
    exports xss.it.jux.ui.animation;

    // Private: com.xss.it.jux.ui.* NOT exported
}
