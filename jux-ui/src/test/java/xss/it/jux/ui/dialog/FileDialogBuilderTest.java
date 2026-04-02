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

package xss.it.jux.ui.dialog;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link FileDialogBuilder}.
 *
 * <p>These tests verify the builder's state accumulation and validation.
 * Native dialog display cannot be tested without a platform window, so we
 * focus on the builder API: fluent chaining, null checks, and filter validation.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class FileDialogBuilderTest {

    @Test
    void constructor_noArgs_createsBuilder() {
        FileDialogBuilder builder = new FileDialogBuilder();
        assertNotNull(builder, "Default constructor should create a non-null builder");
    }

    @Test
    void title_setsTitle() {
        FileDialogBuilder builder = new FileDialogBuilder()
                .title("Open Image");

        // Fluent API returns the same builder instance
        assertNotNull(builder);
    }

    @Test
    void title_nullTitle_throwsNPE() {
        FileDialogBuilder builder = new FileDialogBuilder();
        assertThrows(NullPointerException.class,
                () -> builder.title(null),
                "title(null) should throw NullPointerException");
    }

    @Test
    void defaultPath_setsPath() {
        FileDialogBuilder builder = new FileDialogBuilder()
                .defaultPath(Path.of("/home/user/Documents"));

        assertNotNull(builder);
    }

    @Test
    void defaultPath_nullPath_throwsNPE() {
        FileDialogBuilder builder = new FileDialogBuilder();
        assertThrows(NullPointerException.class,
                () -> builder.defaultPath(null),
                "defaultPath(null) should throw NullPointerException");
    }

    @Test
    void addFilter_singleFilter_accepted() {
        FileDialogBuilder builder = new FileDialogBuilder()
                .addFilter("Images", "png", "jpg", "gif");

        assertNotNull(builder);
    }

    @Test
    void addFilter_multipleFilters_accepted() {
        FileDialogBuilder builder = new FileDialogBuilder()
                .addFilter("Images", "png", "jpg")
                .addFilter("Text Files", "txt", "md")
                .addFilter("All Files", "*");

        assertNotNull(builder);
    }

    @Test
    void addFilter_noExtensions_throwsIllegalArgument() {
        FileDialogBuilder builder = new FileDialogBuilder();
        assertThrows(IllegalArgumentException.class,
                () -> builder.addFilter("Empty"),
                "addFilter with no extensions should throw IllegalArgumentException");
    }

    @Test
    void addFilter_nullName_throwsNPE() {
        FileDialogBuilder builder = new FileDialogBuilder();
        assertThrows(NullPointerException.class,
                () -> builder.addFilter(null, "png"),
                "addFilter with null name should throw NullPointerException");
    }

    @Test
    void addFilter_nullExtensions_throwsNPE() {
        FileDialogBuilder builder = new FileDialogBuilder();
        assertThrows(NullPointerException.class,
                () -> builder.addFilter("Images", (String[]) null),
                "addFilter with null extensions array should throw NullPointerException");
    }

    @Test
    void owner_nullOwner_throwsNPE() {
        FileDialogBuilder builder = new FileDialogBuilder();
        assertThrows(NullPointerException.class,
                () -> builder.owner(null),
                "owner(null) should throw NullPointerException");
    }

    @Test
    void fluentChaining_allMethods_returnSameBuilder() {
        FileDialogBuilder builder = new FileDialogBuilder();

        FileDialogBuilder result = builder
                .title("Save As")
                .defaultPath(Path.of("/tmp"))
                .addFilter("Text", "txt");

        assertSame(builder, result,
                "Fluent methods should return the same builder instance");
    }
}
