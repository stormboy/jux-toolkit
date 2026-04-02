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

/**
 * The type (urgency/category) of an OS notification.
 *
 * <p>Notification types map to platform-specific urgency levels and may
 * affect the notification's visual appearance, sound, and behavior:</p>
 * <ul>
 *   <li>{@link #INFORMATION} — general informational notification (default)</li>
 *   <li>{@link #WARNING} — a warning that may require user attention</li>
 *   <li>{@link #ERROR} — an error condition the user should be aware of</li>
 * </ul>
 *
 * <h3>Platform mapping</h3>
 * <table>
 *   <tr><th>Type</th><th>Windows</th><th>macOS</th><th>Linux</th></tr>
 *   <tr><td>INFORMATION</td><td>Info toast</td><td>Standard</td><td>Low urgency</td></tr>
 *   <tr><td>WARNING</td><td>Warning toast</td><td>Standard</td><td>Normal urgency</td></tr>
 *   <tr><td>ERROR</td><td>Error toast</td><td>Standard</td><td>Critical urgency</td></tr>
 * </table>
 *
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 *
 * @see Notification
 */
public enum NotificationType {

    /**
     * General informational notification. This is the default type.
     * Displayed with standard styling and normal priority.
     */
    INFORMATION(0),

    /**
     * Warning notification indicating something that may require attention.
     * May display with a warning icon or elevated priority on some platforms.
     */
    WARNING(1),

    /**
     * Error notification indicating a failure or error condition.
     * May display with an error icon or critical priority on some platforms.
     */
    ERROR(2);

    /** The native wire code passed to the C ABI layer. */
    private final int code;

    /**
     * Constructs a notification type with the given native code.
     *
     * @param code the native wire code
     */
    NotificationType(int code) {
        this.code = code;
    }

    /**
     * Returns the native wire code for this notification type.
     *
     * <p>Used internally by the FFI layer to pass the type to the native
     * notification backend.</p>
     *
     * @return the native code (0 = info, 1 = warning, 2 = error)
     */
    public int getCode() {
        return code;
    }
}
