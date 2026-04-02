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
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.InputEvent;
import xss.it.jux.dom.event.MouseEvent;
import xss.it.jux.ui.gui.Image;
import xss.it.jux.ui.notification.Notification;
import xss.it.jux.ui.notification.NotificationSound;
import xss.it.jux.ui.notification.NotificationType;

/**
 * Demonstrates the native OS notification API from jux-ui.
 *
 * <p>Shows how to send desktop notifications with different urgency levels
 * ({@link NotificationType}), optional icons, and optional sound via the
 * {@link Notification} builder API.</p>
 *
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/notification.html")
public class NotificationPage extends JuxComponent {

    /** The app identity icon (ICO) used in notification headers. */
    private static final Image APP_ICON = Image.of("/icons/logo.ico");

    /** Counter for log entries. */
    private int logCounter = 0;

    /** Java-side tracking of the sound toggle (avoids synchronous DOM reads). */
    private volatile boolean soundEnabled = false;

    @Override
    protected void onMount(Element root, Document document) {
        Element logArea = document.byId("notif-log");

        // ── Sound Toggle ──────────────────────────────────────────────
        document.byId("notif-sound-toggle").addEventHandler(InputEvent.CHANGE, e -> {
            soundEnabled = !soundEnabled;
            appendLog(logArea, "Sound " + (soundEnabled ? "enabled" : "disabled"));
        });

        // ── Notification Type Buttons ──────────────────────────────────
        document.byId("notif-info-btn").addEventHandler(MouseEvent.CLICK, e -> {
            boolean withSound = soundEnabled;
            Thread.startVirtualThread(() -> {
                var builder = Notification.builder("Jux Information", "This is an informational notification from Jux Toolkit.")
                        .appName("Jux Showcase")
                        .appIcon(APP_ICON)
                        .type(NotificationType.INFORMATION);
                if (withSound) builder.sound(NotificationSound.DEFAULT);
                builder.show();
                appendLog(logArea, "Sent INFORMATION notification" + (withSound ? " (sound: Default)" : ""));
            });
        });

        document.byId("notif-warn-btn").addEventHandler(MouseEvent.CLICK, e -> {
            boolean withSound = soundEnabled;
            Thread.startVirtualThread(() -> {
                var builder = Notification.builder("Jux Warning", "This is a warning notification — something needs attention.")
                        .appName("Jux Showcase")
                        .appIcon(APP_ICON)
                        .type(NotificationType.WARNING);
                if (withSound) builder.sound(NotificationSound.REMINDER);
                builder.show();
                appendLog(logArea, "Sent WARNING notification" + (withSound ? " (sound: Reminder)" : ""));
            });
        });

        document.byId("notif-error-btn").addEventHandler(MouseEvent.CLICK, e -> {
            boolean withSound = soundEnabled;
            Thread.startVirtualThread(() -> {
                var builder = Notification.builder("Jux Error", "This is an error notification — something went wrong!")
                        .appName("Jux Showcase")
                        .appIcon(APP_ICON)
                        .type(NotificationType.ERROR);
                if (withSound) builder.sound(NotificationSound.ALARM);
                builder.show();
                appendLog(logArea, "Sent ERROR notification" + (withSound ? " (sound: Alarm)" : ""));
            });
        });

        // ── Notification with Icon ─────────────────────────────────────
        document.byId("notif-icon-btn").addEventHandler(MouseEvent.CLICK, e -> {
            boolean withSound = soundEnabled;
            Thread.startVirtualThread(() -> {
                var builder = Notification.builder("Jux Showcase", "Notification with a custom icon from classpath resources.")
                        .appName("Jux Showcase")
                        .appIcon(APP_ICON)
                        .type(NotificationType.INFORMATION)
                        .icon(Image.of("/icons/logo.png"));
                if (withSound) builder.sound(NotificationSound.MAIL);
                builder.show();
                appendLog(logArea, "Sent notification with icon" + (withSound ? " (sound: Mail)" : ""));
            });
        });

        // ── Clear log ──────────────────────────────────────────────────
        document.byId("notif-log-clear").addEventHandler(MouseEvent.CLICK, e -> {
            logArea.setInnerHtml("");
            logCounter = 0;
        });
    }

    /**
     * Appends a timestamped entry to the log area.
     *
     * @param logArea the log element
     * @param message the message to append
     */
    private void appendLog(Element logArea, String message) {
        logCounter++;
        Document document = getDocument();
        logArea.appendHtml(
                document.create("div").className("log-entry").children(
                        document.create("span").className("log-time").text("[" + logCounter + "]"),
                        document.create("span").text(" " + message)
                )
        );
    }
}
