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

package xss.it.jux.core.exception;

import java.util.Objects;

/**
 * Exception thrown when a component operation fails.
 *
 * <p>Captures the component class name and CSS selector involved in the failure,
 * providing diagnostic context for component-related errors in the Jux framework.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class JuxComponentException extends JuxException {

    private static final long serialVersionUID = 1L;

    /**
     * The fully qualified class name of the component that caused the error.
     */
    private final String componentClass;

    /**
     * The CSS selector associated with the component, if any.
     */
    private final String selector;

    /**
     * Constructs a new {@code JuxComponentException} with the specified message,
     * component class, and selector.
     *
     * @param message        the detail message describing the error
     * @param componentClass the fully qualified class name of the component
     * @param selector       the CSS selector associated with the component
     */
    public JuxComponentException(String message, String componentClass, String selector) {
        super(message);
        this.componentClass = Objects.requireNonNull(componentClass, "componentClass");
        this.selector = Objects.requireNonNull(selector, "selector");
    }

    /**
     * Constructs a new {@code JuxComponentException} with the specified message,
     * component class, selector, and underlying cause.
     *
     * @param message        the detail message describing the error
     * @param componentClass the fully qualified class name of the component
     * @param selector       the CSS selector associated with the component
     * @param cause          the underlying cause of this exception
     */
    public JuxComponentException(String message, String componentClass, String selector, Throwable cause) {
        super(message, cause);
        this.componentClass = Objects.requireNonNull(componentClass, "componentClass");
        this.selector = Objects.requireNonNull(selector, "selector");
    }

    /**
     * Returns the fully qualified class name of the component that caused the error.
     *
     * @return the component class name
     */
    public String getComponentClass() {
        return componentClass;
    }

    /**
     * Returns the CSS selector associated with the component.
     *
     * @return the CSS selector, or {@code null} if not applicable
     */
    public String getSelector() {
        return selector;
    }

    /**
     * Creates a new {@code JuxComponentException} for a component failure.
     *
     * @param clazz  the fully qualified class name of the component
     * @param sel    the CSS selector associated with the component
     * @param reason a human-readable description of the failure reason
     * @return a new {@code JuxComponentException} instance
     */
    public static JuxComponentException forComponent(String clazz, String sel, String reason) {
        String message = String.format("Component error [%s, selector='%s']: %s", clazz, sel, reason);
        return new JuxComponentException(message, clazz, sel);
    }
}
