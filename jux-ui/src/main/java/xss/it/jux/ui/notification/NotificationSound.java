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

import com.xss.it.jux.core.Platform;

/**
 * Predefined notification sounds available across platforms.
 *
 * <p>Each constant maps to a platform-specific sound name passed to the
 * native notification backend:</p>
 * <ul>
 *   <li><b>Windows:</b> WinRT toast sound names (e.g. {@code "Default"}, {@code "Mail"})</li>
 *   <li><b>macOS:</b> system sounds from {@code /System/Library/Sounds/}
 *       (e.g. {@code "Glass"}, {@code "Ping"}) or {@code "Default"} for
 *       {@code NSUserNotificationDefaultSoundName}</li>
 *   <li><b>Linux:</b> freedesktop sound theme names (e.g. {@code "message-new-instant"})</li>
 * </ul>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * Notification.builder("New Message", "You have 3 unread messages.")
 *     .sound(NotificationSound.MAIL)
 *     .show();
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 *
 * @see Notification.Builder#sound(NotificationSound)
 */
public enum NotificationSound {

    /** The default system notification sound. */
    DEFAULT("Default", "Default", "message-new-instant"),

    /** Instant message / chat notification sound. */
    IM("IM", "Tink", "message-new-instant"),

    /** New mail notification sound. */
    MAIL("Mail", "Glass", "message-new-email"),

    /** Reminder / calendar notification sound. */
    REMINDER("Reminder", "Ping", "alarm-clock-elapsed"),

    /** SMS / text message notification sound. */
    SMS("SMS", "Tink", "message-new-instant"),

    /** Alarm sound (plays once). */
    ALARM("Alarm", "Sosumi", "alarm-clock-elapsed"),

    /** Secondary alarm sound. */
    ALARM2("Alarm2", "Basso", "alarm-clock-elapsed"),

    /** Phone call notification sound. */
    CALL("Call", "Purr", "phone-incoming-call"),

    /** Secondary phone call notification sound. */
    CALL2("Call2", "Hero", "phone-incoming-call");

    /** The sound name used on Windows (WinRT toast sound). */
    private final String windowsName;

    /** The sound name used on macOS (system sound from /System/Library/Sounds/). */
    private final String macName;

    /** The sound name used on Linux (freedesktop sound theme). */
    private final String linuxName;

    /**
     * Constructs a notification sound with platform-specific names.
     *
     * @param windowsName the Windows WinRT sound name
     * @param macName     the macOS system sound name
     * @param linuxName   the Linux freedesktop sound theme name
     */
    NotificationSound(String windowsName, String macName, String linuxName) {
        this.windowsName = windowsName;
        this.macName = macName;
        this.linuxName = linuxName;
    }

    /**
     * Returns the platform-appropriate sound name for the current OS.
     *
     * <p>On Windows, returns the WinRT toast sound name.
     * On macOS, returns the system sound name.
     * On Linux, returns the freedesktop sound theme name.</p>
     *
     * @return the sound name string for the native notification backend
     */
    public String getSoundName() {
        return switch (Platform.getOS()) {
            case MACOS -> macName;
            case LINUX -> linuxName;
            case WINDOWS, UNKNOWN -> windowsName;
        };
    }

    /**
     * Returns the Windows WinRT sound name.
     *
     * @return the Windows sound name
     */
    public String getWindowsName() {
        return windowsName;
    }

    /**
     * Returns the macOS system sound name.
     *
     * <p>These correspond to files in {@code /System/Library/Sounds/} or
     * the special value {@code "Default"} which maps to
     * {@code NSUserNotificationDefaultSoundName}.</p>
     *
     * @return the macOS sound name
     */
    public String getMacName() {
        return macName;
    }

    /**
     * Returns the Linux freedesktop sound theme name.
     *
     * @return the Linux sound name
     */
    public String getLinuxName() {
        return linuxName;
    }
}
