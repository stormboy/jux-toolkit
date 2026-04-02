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
 * Runtime exception thrown when a DOM operation or script execution fails.
 *
 * <p>Captures the CSS selector or JavaScript expression involved in the failure,
 * providing diagnostic context for DOM-related errors in the Jux framework.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class JuxDomException extends JuxRuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * The CSS selector that was being queried when the error occurred.
     */
    private final String selector;

    /**
     * The JavaScript expression that was being evaluated when the error occurred.
     */
    private final String jsExpression;

    /**
     * Constructs a new {@code JuxDomException} with the specified message, selector,
     * and JavaScript expression.
     *
     * @param message      the detail message describing the error
     * @param selector     the CSS selector involved, or {@code null}
     * @param jsExpression the JavaScript expression involved, or {@code null}
     */
    public JuxDomException(String message, String selector, String jsExpression) {
        super(message);
        this.selector = selector; // nullable — forScript() uses null selector
        this.jsExpression = jsExpression;
    }

    /**
     * Constructs a new {@code JuxDomException} with the specified message, selector,
     * JavaScript expression, and underlying cause.
     *
     * @param message      the detail message describing the error
     * @param selector     the CSS selector involved, or {@code null}
     * @param jsExpression the JavaScript expression involved, or {@code null}
     * @param cause        the underlying cause of this exception
     */
    public JuxDomException(String message, String selector, String jsExpression, Throwable cause) {
        super(message, cause);
        this.selector = selector; // nullable — forScript() uses null selector
        this.jsExpression = jsExpression;
    }

    /**
     * Returns the CSS selector that was being queried when the error occurred.
     *
     * @return the CSS selector, or {@code null} if the error was not selector-related
     */
    public String getSelector() {
        return selector;
    }

    /**
     * Returns the JavaScript expression that was being evaluated when the error occurred.
     *
     * @return the JavaScript expression, or {@code null} if the error was not script-related
     */
    public String getJsExpression() {
        return jsExpression;
    }

    /**
     * Creates a new {@code JuxDomException} for a failed CSS selector query.
     *
     * @param sel    the CSS selector that failed
     * @param reason a human-readable description of the failure reason
     * @return a new {@code JuxDomException} instance
     */
    public static JuxDomException forSelector(String sel, String reason) {
        String message = String.format("DOM error for selector '%s': %s", sel, reason);
        return new JuxDomException(message, sel, null);
    }

    /**
     * Creates a new {@code JuxDomException} for a failed JavaScript expression.
     *
     * @param js     the JavaScript expression that failed
     * @param reason a human-readable description of the failure reason
     * @return a new {@code JuxDomException} instance
     */
    public static JuxDomException forScript(String js, String reason) {
        String message = String.format("DOM error for script '%s': %s", js, reason);
        return new JuxDomException(message, null, js);
    }
}
