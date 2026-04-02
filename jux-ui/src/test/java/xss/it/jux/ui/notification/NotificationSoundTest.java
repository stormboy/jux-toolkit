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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link NotificationSound}.
 *
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 */
class NotificationSoundTest {

    @Test
    void default_getWindowsName_returnsDefault() {
        assertEquals("Default", NotificationSound.DEFAULT.getWindowsName());
    }

    @Test
    void im_getWindowsName_returnsIM() {
        assertEquals("IM", NotificationSound.IM.getWindowsName());
    }

    @Test
    void mail_getWindowsName_returnsMail() {
        assertEquals("Mail", NotificationSound.MAIL.getWindowsName());
    }

    @Test
    void reminder_getWindowsName_returnsReminder() {
        assertEquals("Reminder", NotificationSound.REMINDER.getWindowsName());
    }

    @Test
    void sms_getWindowsName_returnsSMS() {
        assertEquals("SMS", NotificationSound.SMS.getWindowsName());
    }

    @Test
    void alarm_getWindowsName_returnsAlarm() {
        assertEquals("Alarm", NotificationSound.ALARM.getWindowsName());
    }

    @Test
    void call_getWindowsName_returnsCall() {
        assertEquals("Call", NotificationSound.CALL.getWindowsName());
    }

    @Test
    void default_getLinuxName_returnsMessageNewInstant() {
        assertEquals("message-new-instant", NotificationSound.DEFAULT.getLinuxName());
    }

    @Test
    void mail_getLinuxName_returnsMessageNewEmail() {
        assertEquals("message-new-email", NotificationSound.MAIL.getLinuxName());
    }

    @Test
    void alarm_getLinuxName_returnsAlarmClockElapsed() {
        assertEquals("alarm-clock-elapsed", NotificationSound.ALARM.getLinuxName());
    }

    @Test
    void call_getLinuxName_returnsPhoneIncomingCall() {
        assertEquals("phone-incoming-call", NotificationSound.CALL.getLinuxName());
    }

    @Test
    void default_getMacName_returnsDefault() {
        assertEquals("Default", NotificationSound.DEFAULT.getMacName());
    }

    @Test
    void mail_getMacName_returnsGlass() {
        assertEquals("Glass", NotificationSound.MAIL.getMacName());
    }

    @Test
    void reminder_getMacName_returnsPing() {
        assertEquals("Ping", NotificationSound.REMINDER.getMacName());
    }

    @Test
    void alarm_getMacName_returnsSosumi() {
        assertEquals("Sosumi", NotificationSound.ALARM.getMacName());
    }

    @Test
    void call_getMacName_returnsPurr() {
        assertEquals("Purr", NotificationSound.CALL.getMacName());
    }

    @Test
    void getMacName_returnsNonNull() {
        for (NotificationSound sound : NotificationSound.values()) {
            assertNotNull(sound.getMacName(),
                    sound.name() + ".getMacName() should not return null");
        }
    }

    @Test
    void getSoundName_returnsNonNull() {
        for (NotificationSound sound : NotificationSound.values()) {
            assertNotNull(sound.getSoundName(),
                    sound.name() + ".getSoundName() should not return null");
        }
    }

    @Test
    void values_returnsNineEntries() {
        assertEquals(9, NotificationSound.values().length);
    }

    @Test
    void valueOf_default_returnsSameInstance() {
        assertSame(NotificationSound.DEFAULT, NotificationSound.valueOf("DEFAULT"));
    }

    @Test
    void valueOf_invalid_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> NotificationSound.valueOf("BEEP"));
    }
}
