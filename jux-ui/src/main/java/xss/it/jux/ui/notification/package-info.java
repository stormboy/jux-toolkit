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

/**
 * OS-level desktop notification support.
 *
 * <p>This package provides the {@link xss.it.jux.ui.notification.Notification}
 * builder API for displaying native desktop notifications with support for
 * app branding (name + icon), notification type/urgency, inline images,
 * and cross-platform sounds.</p>
 *
 * <p>On Windows, notifications use WinRT toast notifications with a registered
 * Application User Model ID (AUMID) — showing your app name and icon instead
 * of default system branding. On macOS, Notification Center is used. On Linux,
 * libnotify/D-Bus with urgency levels.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * Notification.builder("Download Complete", "Your file has been saved.")
 *     .appName("My App")
 *     .appIcon(Image.of("/icons/app.ico"))
 *     .icon(Image.of("/icons/download.png"))
 *     .sound(NotificationSound.MAIL)
 *     .show();
 * }</pre>
 *
 * @see xss.it.jux.ui.notification.Notification
 * @see xss.it.jux.ui.notification.NotificationType
 * @see xss.it.jux.ui.notification.NotificationSound
 */
package xss.it.jux.ui.notification;
