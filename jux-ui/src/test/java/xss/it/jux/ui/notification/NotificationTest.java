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
import xss.it.jux.ui.gui.Image;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link Notification} builder API.
 *
 * <p>These tests verify the builder's parameter validation and state management.
 * Actual native notification display is not tested here as it requires the
 * native library — integration tests cover that path.</p>
 *
 * @author XDSSWAR
 * Created on 03/30/2026
 * Project: jux-toolkit
 */
class NotificationTest {

    @Test
    void builder_nullTitle_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> Notification.builder(null, "body"));
    }

    @Test
    void builder_nullBody_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> Notification.builder("title", null));
    }

    @Test
    void builder_validArgs_returnsBuilder() {
        Notification.Builder builder = Notification.builder("title", "body");
        assertNotNull(builder);
    }

    @Test
    void getAppName_default_returnsJuxApplication() {
        Notification.Builder builder = Notification.builder("title", "body");
        assertEquals("Jux Application", builder.getAppName());
    }

    @Test
    void appName_customValue_updatesAppName() {
        Notification.Builder builder = Notification.builder("title", "body")
                .appName("My App");
        assertEquals("My App", builder.getAppName());
    }

    @Test
    void appName_null_throwsNPE() {
        Notification.Builder builder = Notification.builder("title", "body");
        assertThrows(NullPointerException.class, () -> builder.appName(null));
    }

    @Test
    void getTitle_returnsSetTitle() {
        Notification.Builder builder = Notification.builder("My Title", "body");
        assertEquals("My Title", builder.getTitle());
    }

    @Test
    void getBody_returnsSetBody() {
        Notification.Builder builder = Notification.builder("title", "My Body");
        assertEquals("My Body", builder.getBody());
    }

    @Test
    void getType_default_returnsInformation() {
        Notification.Builder builder = Notification.builder("title", "body");
        assertEquals(NotificationType.INFORMATION, builder.getType());
    }

    @Test
    void type_warning_updatesType() {
        Notification.Builder builder = Notification.builder("title", "body")
                .type(NotificationType.WARNING);
        assertEquals(NotificationType.WARNING, builder.getType());
    }

    @Test
    void type_error_updatesType() {
        Notification.Builder builder = Notification.builder("title", "body")
                .type(NotificationType.ERROR);
        assertEquals(NotificationType.ERROR, builder.getType());
    }

    @Test
    void type_null_throwsNPE() {
        Notification.Builder builder = Notification.builder("title", "body");
        assertThrows(NullPointerException.class, () -> builder.type(null));
    }

    @Test
    void getIcon_default_returnsNull() {
        Notification.Builder builder = Notification.builder("title", "body");
        assertNull(builder.getIcon());
    }

    @Test
    void icon_validImage_updatesIcon() {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47};
        Image img = Image.of(pngBytes);
        Notification.Builder builder = Notification.builder("title", "body")
                .icon(img);
        assertNotNull(builder.getIcon());
    }

    @Test
    void icon_null_throwsNPE() {
        Notification.Builder builder = Notification.builder("title", "body");
        assertThrows(NullPointerException.class, () -> builder.icon(null));
    }

    @Test
    void builder_chainingReturnsThis() {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47};
        Image img = Image.of(pngBytes);

        Notification.Builder builder = Notification.builder("title", "body");
        Notification.Builder chained = builder
                .type(NotificationType.WARNING)
                .icon(img);
        assertSame(builder, chained,
                "Builder methods should return the same instance for chaining");
    }

    @Test
    void builder_emptyTitle_isAllowed() {
        // Empty strings are valid — the OS notification system decides display
        Notification.Builder builder = Notification.builder("", "body");
        assertEquals("", builder.getTitle());
    }

    @Test
    void builder_emptyBody_isAllowed() {
        Notification.Builder builder = Notification.builder("title", "");
        assertEquals("", builder.getBody());
    }

    @Test
    void type_overwrite_lastWins() {
        Notification.Builder builder = Notification.builder("title", "body")
                .type(NotificationType.WARNING)
                .type(NotificationType.ERROR);
        assertEquals(NotificationType.ERROR, builder.getType(),
                "Last type set should win");
    }

    @Test
    void getSoundName_default_returnsNull() {
        Notification.Builder builder = Notification.builder("title", "body");
        assertNull(builder.getSoundName());
    }

    @Test
    void sound_true_setsDefault() {
        Notification.Builder builder = Notification.builder("title", "body")
                .sound(true);
        assertEquals("Default", builder.getSoundName());
    }

    @Test
    void sound_false_setsNull() {
        Notification.Builder builder = Notification.builder("title", "body")
                .sound(true)
                .sound(false);
        assertNull(builder.getSoundName(),
                "Setting sound(false) after sound(true) should clear sound");
    }

    @Test
    void sound_customName_setsSoundName() {
        Notification.Builder builder = Notification.builder("title", "body")
                .sound("Mail");
        assertEquals("Mail", builder.getSoundName());
    }

    @Test
    void sound_null_setsSilent() {
        Notification.Builder builder = Notification.builder("title", "body")
                .sound("IM")
                .sound((String) null);
        assertNull(builder.getSoundName());
    }

    @Test
    void sound_booleanChainingReturnsThis() {
        Notification.Builder builder = Notification.builder("title", "body");
        assertSame(builder, builder.sound(true));
    }

    @Test
    void sound_stringChainingReturnsThis() {
        Notification.Builder builder = Notification.builder("title", "body");
        assertSame(builder, builder.sound("Reminder"));
    }

    @Test
    void sound_enum_setsSoundName() {
        Notification.Builder builder = Notification.builder("title", "body")
                .sound(NotificationSound.MAIL);
        assertNotNull(builder.getSoundName());
    }

    @Test
    void sound_enumNull_throwsNPE() {
        Notification.Builder builder = Notification.builder("title", "body");
        assertThrows(NullPointerException.class, () -> builder.sound((NotificationSound) null));
    }

    @Test
    void sound_enumChainingReturnsThis() {
        Notification.Builder builder = Notification.builder("title", "body");
        assertSame(builder, builder.sound(NotificationSound.IM));
    }

    @Test
    void icon_overwrite_lastWins() {
        byte[] bytes1 = new byte[]{1, 2, 3};
        byte[] bytes2 = new byte[]{4, 5, 6};
        Image img1 = Image.of(bytes1);
        Image img2 = Image.of(bytes2);

        Notification.Builder builder = Notification.builder("title", "body")
                .icon(img1)
                .icon(img2);
        assertSame(img2, builder.getIcon(),
                "Last icon set should win");
    }
}
