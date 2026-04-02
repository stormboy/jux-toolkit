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

package xss.it.jux.base.json;

/**
 * An unchecked exception thrown when the JSON parser encounters invalid input.
 *
 * <p>The exception carries a {@link Location} that pinpoints the exact
 * character position of the error in the input text.</p>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 */
@SuppressWarnings("serial")
public class ParseException extends RuntimeException {

    private final Location location;

    /**
     * Creates a new parse exception.
     *
     * @param message  a description of the error
     * @param location the position in the input where the error occurred
     */
    ParseException(String message, Location location) {
        super(message + " at " + location);
        this.location = location;
    }

    /**
     * Returns the location at which the error occurred.
     *
     * @return the error location, never {@code null}
     */
    public Location getLocation() {
        return location;
    }
}
