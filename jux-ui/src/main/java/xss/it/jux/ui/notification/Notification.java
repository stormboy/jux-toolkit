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

package xss.it.jux.ui.notification;

import com.xss.it.jux.ui.ffi.JuxLib;
import xss.it.jux.ui.gui.Image;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.Objects;

/**
 * A native OS desktop notification with app branding, icons, type, and sound.
 *
 * <p>{@code Notification} sends a notification to the operating system's
 * notification system — WinRT toast notifications on Windows (with proper
 * AUMID registration for custom app branding), Notification Center on macOS,
 * and libnotify/D-Bus on Linux. Notifications are fire-and-forget: once
 * shown, they are managed entirely by the OS.</p>
 *
 * <h3>Usage</h3>
 * <p>Use the {@link Builder} to construct and show a notification:</p>
 * <pre>{@code
 * // Full-featured notification with app branding, icon, and sound
 * Notification.builder("Download Complete", "report.pdf saved successfully.")
 *     .appName("My App")
 *     .appIcon(Image.of("/icons/app.ico"))
 *     .type(NotificationType.INFORMATION)
 *     .icon(Image.of("/icons/download.png"))
 *     .sound(NotificationSound.MAIL)
 *     .show();
 *
 * // Simple notification with default sound
 * Notification.builder("Warning", "Disk space is low.")
 *     .type(NotificationType.WARNING)
 *     .sound(true)
 *     .show();
 * }</pre>
 *
 * <h3>App branding (Windows)</h3>
 * <p>On Windows, the first call to {@link Builder#show()} with an
 * {@link Builder#appName(String) appName} and {@link Builder#appIcon(Image) appIcon}
 * automatically creates a Start Menu shortcut with a registered AUMID. This
 * ensures the notification header shows your app name and icon instead of
 * the default "Windows PowerShell" branding.</p>
 *
 * <h3>Thread safety</h3>
 * <p>The {@link Builder#show()} method is safe to call from any thread,
 * including virtual threads. The native notification call is synchronous
 * and typically completes quickly.</p>
 *
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 *
 * @see Builder
 * @see NotificationType
 * @see NotificationSound
 * @see Image
 */
@SuppressWarnings("restricted")
public final class Notification {

    /**
     * Private constructor — use {@link #builder(String, String)} to create notifications.
     */
    private Notification() {
        throw new UnsupportedOperationException("Use Notification.builder() to create notifications");
    }

    /**
     * Creates a new notification builder with the required title and body.
     *
     * <p>The notification type defaults to {@link NotificationType#INFORMATION}.</p>
     *
     * @param title the notification title; must not be {@code null}
     * @param body  the notification body text; must not be {@code null}
     * @return a new builder
     * @throws NullPointerException if {@code title} or {@code body} is {@code null}
     */
    public static Builder builder(String title, String body) {
        return new Builder(title, body);
    }

    /**
     * Builder for constructing and showing OS notifications.
     *
     * <p>A builder is created via {@link Notification#builder(String, String)}
     * with the required title and body. Optional properties (type, icon) can be
     * set before calling {@link #show()} to display the notification.</p>
     *
     * <p>Builders are single-use: after {@link #show()} is called, the builder
     * should be discarded.</p>
     */
    public static final class Builder {

        /** Default application name used in notifications. */
        private static final String DEFAULT_APP_NAME = "Jux Application";

        /** The application name shown in the notification header. */
        private String appName = DEFAULT_APP_NAME;

        /** The notification title. */
        private final String title;

        /** The notification body text. */
        private final String body;

        /** The notification type/urgency level. */
        private NotificationType type = NotificationType.INFORMATION;

        /** Optional icon image, or {@code null} for no icon. */
        private Image icon;

        /** The sound name to play, or {@code null} for silent. */
        private String soundName;

        /** App identity icon (ICO format) for the notification header, or {@code null}. */
        private Image appIcon;

        /**
         * Constructs a builder with the required title and body.
         *
         * @param title the notification title
         * @param body  the notification body text
         */
        Builder(String title, String body) {
            this.title = Objects.requireNonNull(title, "title must not be null");
            this.body = Objects.requireNonNull(body, "body must not be null");
        }

        /**
         * Sets the application name displayed in the notification header.
         *
         * <p>On Windows, this controls the text shown at the top of the toast
         * notification (replacing the default "Windows PowerShell" branding).
         * On Linux, it is used for notification grouping. Defaults to
         * {@code "Jux Application"} if not set.</p>
         *
         * @param appName the application name; must not be {@code null}
         * @return this builder
         * @throws NullPointerException if {@code appName} is {@code null}
         */
        public Builder appName(String appName) {
            this.appName = Objects.requireNonNull(appName, "appName must not be null");
            return this;
        }

        /**
         * Sets the application identity icon shown in the notification header.
         *
         * <p>On Windows, this icon is used in the Start Menu shortcut that
         * identifies the app for toast notifications. ICO format is recommended.
         * If not set, Windows uses the default executable icon (typically Java).</p>
         *
         * <p>This icon is separate from the notification body icon set via
         * {@link #icon(Image)} — it controls the app branding in the header.</p>
         *
         * @param appIcon the app identity icon (ICO recommended); must not be {@code null}
         * @return this builder
         * @throws NullPointerException if {@code appIcon} is {@code null}
         */
        public Builder appIcon(Image appIcon) {
            this.appIcon = Objects.requireNonNull(appIcon, "appIcon must not be null");
            return this;
        }

        /**
         * Sets the notification type (urgency level).
         *
         * <p>The type affects the visual appearance and priority of the
         * notification on platforms that support urgency levels. Defaults
         * to {@link NotificationType#INFORMATION} if not set.</p>
         *
         * @param type the notification type; must not be {@code null}
         * @return this builder
         * @throws NullPointerException if {@code type} is {@code null}
         * @see NotificationType
         */
        public Builder type(NotificationType type) {
            this.type = Objects.requireNonNull(type, "type must not be null");
            return this;
        }

        /**
         * Sets the notification icon.
         *
         * <p>The icon is displayed alongside the notification in the OS
         * notification area. PNG format is recommended. If no icon is set,
         * the OS may display a default application icon or no icon at all.</p>
         *
         * @param icon the icon image (PNG recommended); must not be {@code null}
         * @return this builder
         * @throws NullPointerException if {@code icon} is {@code null}
         */
        public Builder icon(Image icon) {
            this.icon = Objects.requireNonNull(icon, "icon must not be null");
            return this;
        }

        /**
         * Enables or disables the notification sound using the default sound.
         *
         * <p>When {@code true}, the OS plays the default notification sound.
         * Equivalent to calling {@link #sound(String)} with {@code "Default"}.
         * When {@code false}, the notification is silent (default).</p>
         *
         * @param enabled {@code true} to play the default sound, {@code false} for silent
         * @return this builder
         */
        public Builder sound(boolean enabled) {
            this.soundName = enabled ? "Default" : null;
            return this;
        }

        /**
         * Sets the notification sound from a {@link NotificationSound} constant.
         *
         * <p>The sound is automatically mapped to the correct platform-specific
         * name (WinRT on Windows, freedesktop on Linux).</p>
         *
         * @param sound the notification sound; must not be {@code null}
         * @return this builder
         * @throws NullPointerException if {@code sound} is {@code null}
         * @see NotificationSound
         */
        public Builder sound(NotificationSound sound) {
            this.soundName = Objects.requireNonNull(sound, "sound must not be null").getSoundName();
            return this;
        }

        /**
         * Sets a custom notification sound by raw platform-specific name.
         *
         * <p>Available sound names are platform-dependent:</p>
         * <ul>
         *   <li><b>Windows:</b> {@code "Default"}, {@code "IM"}, {@code "Mail"},
         *       {@code "Reminder"}, {@code "SMS"}, {@code "Alarm"} through
         *       {@code "Alarm10"}, {@code "Call"} through {@code "Call10"}</li>
         *   <li><b>Linux:</b> freedesktop sound names (e.g. {@code "message-new-instant"})</li>
         *   <li><b>macOS:</b> system sound names</li>
         * </ul>
         *
         * <p>Pass {@code null} to make the notification silent (default).
         * Prefer {@link #sound(NotificationSound)} for cross-platform usage.</p>
         *
         * @param soundName the platform-specific sound name, or {@code null} for silent
         * @return this builder
         */
        public Builder sound(String soundName) {
            this.soundName = soundName;
            return this;
        }

        /**
         * Returns the application name set on this builder.
         *
         * @return the application name (never {@code null})
         */
        public String getAppName() {
            return appName;
        }

        /**
         * Returns the title set on this builder.
         *
         * @return the notification title
         */
        public String getTitle() {
            return title;
        }

        /**
         * Returns the body text set on this builder.
         *
         * @return the notification body
         */
        public String getBody() {
            return body;
        }

        /**
         * Returns the notification type set on this builder.
         *
         * @return the notification type (never {@code null})
         */
        public NotificationType getType() {
            return type;
        }

        /**
         * Returns the icon set on this builder, or {@code null} if none.
         *
         * @return the icon, or {@code null}
         */
        public Image getIcon() {
            return icon;
        }

        /**
         * Returns the sound name set on this builder, or {@code null} if silent.
         *
         * @return the sound name, or {@code null}
         */
        public String getSoundName() {
            return soundName;
        }

        /**
         * Sends the notification to the operating system.
         *
         * <p>This method delegates to the native layer via Panama FFI.
         * If an icon was set, its raw bytes are passed to the native side
         * which writes them to a temporary file for the notification backend.
         * The temporary file is cleaned up after the notification is shown.</p>
         *
         * @throws RuntimeException if the native notification call fails
         */
        public void show() {
            int typeCode = type.getCode();
            try (Arena arena = Arena.ofConfined()) {
                // Notification body icon (PNG)
                MemorySegment iconSeg = MemorySegment.NULL;
                long iconLen = 0;
                if (icon != null) {
                    byte[] data = icon.getData();
                    iconSeg = arena.allocateFrom(ValueLayout.JAVA_BYTE, data);
                    iconLen = data.length;
                }

                // App identity icon (ICO) for the notification header
                MemorySegment appIconSeg = MemorySegment.NULL;
                long appIconLen = 0;
                if (appIcon != null) {
                    byte[] data = appIcon.getData();
                    appIconSeg = arena.allocateFrom(ValueLayout.JAVA_BYTE, data);
                    appIconLen = data.length;
                }

                JuxLib.jux_notification_show(
                        appName, title, body, typeCode, soundName,
                        iconSeg, iconLen, appIconSeg, appIconLen);
            }
        }
    }
}
