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
 * Tests for {@link NotificationType}.
 *
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 */
class NotificationTypeTest {

    @Test
    void information_getCode_returnsZero() {
        assertEquals(0, NotificationType.INFORMATION.getCode());
    }

    @Test
    void warning_getCode_returnsOne() {
        assertEquals(1, NotificationType.WARNING.getCode());
    }

    @Test
    void error_getCode_returnsTwo() {
        assertEquals(2, NotificationType.ERROR.getCode());
    }

    @Test
    void values_returnsThreeEntries() {
        NotificationType[] values = NotificationType.values();
        assertEquals(3, values.length, "NotificationType should have exactly 3 entries");
    }

    @Test
    void valueOf_information_returnsSameInstance() {
        assertSame(NotificationType.INFORMATION, NotificationType.valueOf("INFORMATION"));
    }

    @Test
    void valueOf_warning_returnsSameInstance() {
        assertSame(NotificationType.WARNING, NotificationType.valueOf("WARNING"));
    }

    @Test
    void valueOf_error_returnsSameInstance() {
        assertSame(NotificationType.ERROR, NotificationType.valueOf("ERROR"));
    }

    @Test
    void valueOf_invalid_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> NotificationType.valueOf("DEBUG"));
    }

    @Test
    void codes_areUnique() {
        NotificationType[] values = NotificationType.values();
        long distinctCodes = java.util.Arrays.stream(values)
                .mapToInt(NotificationType::getCode)
                .distinct()
                .count();
        assertEquals(values.length, distinctCodes,
                "All notification type codes should be unique");
    }
}
