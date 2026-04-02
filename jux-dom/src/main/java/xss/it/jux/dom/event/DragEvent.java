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

package xss.it.jux.dom.event;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a drag-and-drop DOM event.
 *
 * <p>A {@code DragEvent} carries the pointer coordinates at the time of the
 * drag operation, a list of MIME types available in the data transfer, and
 * the actual data keyed by MIME type.</p>
 *
 * <p>The drag-and-drop lifecycle consists of:
 * {@link #DRAGSTART} &rarr; {@link #DRAG} (continuous) &rarr;
 * {@link #DRAGEND}, with {@link #DRAGENTER}, {@link #DRAGOVER},
 * {@link #DRAGLEAVE}, and {@link #DROP} fired on potential drop targets.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class DragEvent extends DomEvent {

    /**
     * The common super-type for all drag events.
     */
    public static final EventType<DragEvent> ANY = new EventType<>(DomEvent.ANY, "DRAG_EVENT");

    /**
     * Event type for drag-start events.
     */
    public static final EventType<DragEvent> DRAGSTART = new EventType<>(ANY, "DRAGSTART");

    /**
     * Event type for drag events (fired continuously while dragging).
     */
    public static final EventType<DragEvent> DRAG = new EventType<>(ANY, "DRAG");

    /**
     * Event type for drag-end events.
     */
    public static final EventType<DragEvent> DRAGEND = new EventType<>(ANY, "DRAGEND");

    /**
     * Event type for drag-over events (fired on the drop target).
     */
    public static final EventType<DragEvent> DRAGOVER = new EventType<>(ANY, "DRAGOVER");

    /**
     * Event type for drag-enter events (fired when entering a drop target).
     */
    public static final EventType<DragEvent> DRAGENTER = new EventType<>(ANY, "DRAGENTER");

    /**
     * Event type for drag-leave events (fired when leaving a drop target).
     */
    public static final EventType<DragEvent> DRAGLEAVE = new EventType<>(ANY, "DRAGLEAVE");

    /**
     * Event type for drop events (fired on the drop target when the drag ends).
     */
    public static final EventType<DragEvent> DROP = new EventType<>(ANY, "DROP");

    /**
     * The horizontal coordinate relative to the viewport.
     */
    private final double clientX;

    /**
     * The vertical coordinate relative to the viewport.
     */
    private final double clientY;

    /**
     * An unmodifiable list of MIME types available in the data transfer.
     */
    private final List<String> dataTransferTypes;

    /**
     * A map from MIME type to the corresponding data transfer data.
     */
    private final Map<String, String> dataTransferData;

    /**
     * Creates a new drag event with all fields specified.
     *
     * @param eventType         the specific drag event type; must not be {@code null}
     * @param source            the object that originated this event; must not be {@code null}
     * @param targetSelector    the CSS selector identifying the target element
     * @param timestamp         the time in milliseconds since epoch when the event occurred
     * @param clientX           the horizontal coordinate relative to the viewport
     * @param clientY           the vertical coordinate relative to the viewport
     * @param dataTransferTypes the list of MIME types available in the data transfer
     * @param dataTransferData  a map from MIME type to the corresponding data
     */
    public DragEvent(EventType<DragEvent> eventType, Object source,
                     String targetSelector, long timestamp,
                     double clientX, double clientY,
                     List<String> dataTransferTypes,
                     Map<String, String> dataTransferData) {
        super(eventType, source, targetSelector, timestamp);
        this.clientX = clientX;
        this.clientY = clientY;
        this.dataTransferTypes = dataTransferTypes != null
                ? Collections.unmodifiableList(dataTransferTypes)
                : Collections.emptyList();
        this.dataTransferData = dataTransferData != null
                ? Collections.unmodifiableMap(new HashMap<>(dataTransferData))
                : Collections.emptyMap();
    }

    /**
     * Returns the horizontal coordinate relative to the viewport.
     *
     * @return the client X coordinate
     */
    public double getClientX() {
        return clientX;
    }

    /**
     * Returns the vertical coordinate relative to the viewport.
     *
     * @return the client Y coordinate
     */
    public double getClientY() {
        return clientY;
    }

    /**
     * Returns an unmodifiable list of MIME types available in the
     * data transfer.
     *
     * @return the data transfer MIME types; never {@code null}
     */
    public List<String> getDataTransferTypes() {
        return dataTransferTypes;
    }

    /**
     * Returns the data transfer data for the given MIME type.
     *
     * @param type the MIME type to look up (e.g., {@code "text/plain"})
     * @return the data associated with the given MIME type, or {@code null}
     *         if no data is available for that type
     */
    public String getDataTransferData(String type) {
        return dataTransferData.get(type);
    }
}
