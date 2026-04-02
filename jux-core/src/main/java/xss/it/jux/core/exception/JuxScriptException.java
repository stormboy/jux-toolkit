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
 * Runtime exception thrown when a JavaScript evaluation fails.
 *
 * <p>Captures the script that was being executed and the JavaScript error message,
 * providing diagnostic context for script execution failures in the Jux framework.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class JuxScriptException extends JuxRuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * The JavaScript source code that was being executed when the error occurred.
     */
    private final String script;

    /**
     * The JavaScript error message returned by the engine.
     */
    private final String jsError;

    /**
     * Constructs a new {@code JuxScriptException} with the specified message, script,
     * and JavaScript error.
     *
     * @param message the detail message describing the error
     * @param script  the JavaScript source code that failed
     * @param jsError the JavaScript error message
     */
    public JuxScriptException(String message, String script, String jsError) {
        super(message);
        this.script = Objects.requireNonNull(script, "script");
        this.jsError = jsError;
    }

    /**
     * Constructs a new {@code JuxScriptException} with the specified message, script,
     * JavaScript error, and underlying cause.
     *
     * @param message the detail message describing the error
     * @param script  the JavaScript source code that failed
     * @param jsError the JavaScript error message
     * @param cause   the underlying cause of this exception
     */
    public JuxScriptException(String message, String script, String jsError, Throwable cause) {
        super(message, cause);
        this.script = Objects.requireNonNull(script, "script");
        this.jsError = jsError;
    }

    /**
     * Returns the JavaScript source code that was being executed when the error occurred.
     *
     * @return the JavaScript source code
     */
    public String getScript() {
        return script;
    }

    /**
     * Returns the JavaScript error message returned by the engine.
     *
     * @return the JavaScript error message
     */
    public String getJsError() {
        return jsError;
    }

    /**
     * Creates a new {@code JuxScriptException} for a failed JavaScript evaluation.
     *
     * @param script  the JavaScript source code that failed
     * @param jsError the JavaScript error message
     * @return a new {@code JuxScriptException} instance
     */
    public static JuxScriptException forScript(String script, String jsError) {
        String message = String.format("JavaScript error: %s\nScript: %s", jsError, script);
        return new JuxScriptException(message, script, jsError);
    }
}
