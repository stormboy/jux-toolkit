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

package xss.it.jux.ui.menu;

import java.util.Objects;

/**
 * Event fired when a user interacts with a native menu item.
 *
 * <p>The {@code itemId} corresponds to the {@link MenuItem#id()} of the activated
 * item. For checkbox and radio items, {@code checked} reflects the item's state
 * <em>after</em> the interaction (i.e., the new toggled state).</p>
 *
 * <p>Menu events are dispatched on a virtual thread, so handlers may safely
 * perform blocking operations such as file I/O or network calls.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * menuEventHandler = event -> {
 *     switch (event.itemId()) {
 *         case "cut"   -> clipboard.cut();
 *         case "copy"  -> clipboard.copy();
 *         case "paste" -> clipboard.paste();
 *         case "bold"  -> editor.setBold(event.checked());
 *     }
 * };
 * }</pre>
 *
 * @param itemId  the unique identifier of the activated menu item
 * @param checked the checked state after activation (relevant for checkbox/radio items)
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
public record MenuEvent(String itemId, boolean checked) {

    /**
     * Validates that the item ID is not null.
     *
     * @throws NullPointerException if {@code itemId} is {@code null}
     */
    public MenuEvent {
        Objects.requireNonNull(itemId, "itemId must not be null");
    }
}
