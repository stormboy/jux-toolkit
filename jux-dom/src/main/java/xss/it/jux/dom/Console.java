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

package xss.it.jux.dom;

/**
 * Proxy interface for the browser's developer {@code console} object,
 * allowing Java code to emit log messages, warnings, errors, and use
 * grouping and timing utilities.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface Console {

    /**
     * Logs one or more objects at the default log level.
     *
     * @param args the objects to log
     */
    void log(Object... args);

    /**
     * Logs one or more objects at the warning level.
     *
     * @param args the objects to log as warnings
     */
    void warn(Object... args);

    /**
     * Logs one or more objects at the error level.
     *
     * @param args the objects to log as errors
     */
    void error(Object... args);

    /**
     * Logs one or more objects at the informational level.
     *
     * @param args the objects to log as info
     */
    void info(Object... args);

    /**
     * Logs one or more objects at the debug level.
     *
     * @param args the objects to log at debug level
     */
    void debug(Object... args);

    /**
     * Clears the console output.
     */
    void clear();

    /**
     * Displays the given object as a table in the console.
     *
     * @param data the object to display in tabular form
     */
    void table(Object data);

    /**
     * Starts a timer with the given label. Use {@link #timeEnd(String)}
     * with the same label to print the elapsed time.
     *
     * @param label the timer label; must not be {@code null}
     */
    void time(String label);

    /**
     * Stops the timer with the given label and prints the elapsed time
     * to the console.
     *
     * @param label the timer label that was passed to {@link #time(String)}
     */
    void timeEnd(String label);

    /**
     * Creates a new inline group in the console, indenting subsequent
     * messages until {@link #groupEnd()} is called.
     *
     * @param label the group label
     */
    void group(String label);

    /**
     * Exits the current inline group in the console.
     */
    void groupEnd();
}
