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

import com.xss.it.jux.ui.ffi.JuxLib;
import xss.it.jux.ui.gui.Window;

import java.lang.foreign.MemorySegment;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Builder for native file open and save dialogs.
 *
 * <p>Provides a fluent API to configure dialog title, default path, and file type
 * filters, then open the dialog via {@link #openFile()} or {@link #saveFile()}.</p>
 *
 * <p>Example usage:
 * <pre>{@code
 * Optional<Path> selected = new FileDialogBuilder()
 *     .title("Open Image")
 *     .defaultPath(Path.of(System.getProperty("user.home")))
 *     .addFilter("Images", "png", "jpg", "gif")
 *     .addFilter("All Files", "*")
 *     .openFile();
 *
 * selected.ifPresent(path -> System.out.println("Selected: " + path));
 * }</pre>
 *
 * <p>This class is not thread-safe. Build and invoke dialogs from a single thread
 * (typically a virtual thread dispatched via {@code Platform.runLater}).</p>
 *
 * @author XDSSWAR
 * @since 1.0
 */
public final class FileDialogBuilder {

    /** The owner window for modal behavior. May be {@code null}. */
    private Window owner;

    /** The dialog window title. May be {@code null} for the OS default. */
    private String title;

    /** The initial directory or file path. May be {@code null} for the OS default. */
    private String defaultPath;

    /** Accumulated file type filters, each as a (name, extensions) pair. */
    private final List<FilterEntry> filters = new ArrayList<>();

    /**
     * Creates a new {@code FileDialogBuilder} with no title, no default path,
     * and no filters configured.
     */
    public FileDialogBuilder() {
        // Default state — all fields null/empty
    }

    /**
     * Sets the owner window for this dialog. When set, the dialog appears as a
     * modal child of the specified window on platforms that support it.
     *
     * @param owner the owner window
     * @return this builder for method chaining
     * @throws NullPointerException if {@code owner} is {@code null}
     */
    public FileDialogBuilder owner(Window owner) {
        this.owner = Objects.requireNonNull(owner, "owner");
        return this;
    }

    /**
     * Sets the dialog window title.
     *
     * @param title the title to display in the dialog window
     * @return this builder for method chaining
     * @throws NullPointerException if {@code title} is {@code null}
     */
    public FileDialogBuilder title(String title) {
        this.title = Objects.requireNonNull(title, "title");
        return this;
    }

    /**
     * Sets the initial directory or file path that the dialog opens to.
     *
     * <p>If the path points to a file, the dialog opens in the parent directory
     * with that file pre-selected (behavior depends on the OS).</p>
     *
     * @param path the initial directory or file path
     * @return this builder for method chaining
     * @throws NullPointerException if {@code path} is {@code null}
     */
    public FileDialogBuilder defaultPath(Path path) {
        Objects.requireNonNull(path, "path");
        this.defaultPath = path.toString();
        return this;
    }

    /**
     * Adds a file type filter to the dialog.
     *
     * <p>Each filter appears as a selectable option in the dialog (e.g., "Images (*.png, *.jpg)").
     * Multiple filters can be added — the first one added is selected by default.</p>
     *
     * @param name       the human-readable filter name (e.g., "Images", "Text Files")
     * @param extensions the file extensions without dots (e.g., "png", "jpg", "txt")
     * @return this builder for method chaining
     * @throws NullPointerException     if {@code name} or {@code extensions} is {@code null}
     * @throws IllegalArgumentException if no extensions are provided
     */
    public FileDialogBuilder addFilter(String name, String... extensions) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(extensions, "extensions");
        if (extensions.length == 0) {
            throw new IllegalArgumentException("At least one extension is required");
        }
        filters.add(new FilterEntry(name, List.of(extensions)));
        return this;
    }

    /**
     * Opens a native file-open dialog configured with the current builder state.
     *
     * <p>This method blocks the calling thread until the user selects a file or
     * cancels the dialog. Use from a virtual thread to avoid blocking platform threads.</p>
     *
     * @return an {@link Optional} containing the selected file path, or empty if cancelled
     */
    public Optional<Path> openFile() {
        String filterString = buildFilterString();
        MemorySegment ownerSeg = owner != null ? com.xss.it.jux.ui.handle.WindowAccessor.getNativeSegment(owner) : null;
        String result = JuxLib.jux_dialog_open_file(ownerSeg, title, defaultPath, filterString);
        return result != null ? Optional.of(Path.of(result)) : Optional.empty();
    }

    /**
     * Opens a native file-save dialog configured with the current builder state.
     *
     * <p>This method blocks the calling thread until the user selects a save location or
     * cancels the dialog. Use from a virtual thread to avoid blocking platform threads.</p>
     *
     * @return an {@link Optional} containing the selected save path, or empty if cancelled
     */
    public Optional<Path> saveFile() {
        String filterString = buildFilterString();
        MemorySegment ownerSeg = owner != null ? com.xss.it.jux.ui.handle.WindowAccessor.getNativeSegment(owner) : null;
        String result = JuxLib.jux_dialog_save_file(ownerSeg, title, defaultPath, filterString);
        return result != null ? Optional.of(Path.of(result)) : Optional.empty();
    }

    /**
     * Builds the filter string in the format expected by the native C ABI.
     *
     * <p>Format: {@code "Name|ext1,ext2;Name2|ext3"} — semicolons separate filters,
     * pipes separate the name from extensions, commas separate extensions.</p>
     *
     * @return the formatted filter string, or {@code null} if no filters are configured
     */
    private String buildFilterString() {
        if (filters.isEmpty()) {
            return null;
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < filters.size(); i++) {
            if (i > 0) {
                sb.append(';');
            }
            FilterEntry entry = filters.get(i);
            sb.append(entry.name()).append('|');
            sb.append(String.join(",", entry.extensions()));
        }
        return sb.toString();
    }

    /**
     * Internal record holding a single file type filter entry.
     *
     * @param name       the human-readable name (e.g., "Images")
     * @param extensions the file extensions without dots (e.g., ["png", "jpg"])
     */
    private record FilterEntry(String name, List<String> extensions) {}
}
