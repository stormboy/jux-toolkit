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

package xss.it.jux.ui.ipc;

/**
 * A handle to a registered message listener. Call {@link #remove()} to
 * unregister the listener so it no longer receives messages.
 *
 * <p>Returned by {@link xss.it.jux.ui.gui.Window#on(String, MessageHandler)}
 * and {@link xss.it.jux.ui.gui.Window#once(String, MessageHandler)}.</p>
 *
 * <h3>Example</h3>
 * <pre>{@code
 * MessageRegistration reg = window.on("updates", msg -> { ... });
 * // Later, stop listening:
 * reg.remove();
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 *
 * @see MessageHandler
 */
public interface MessageRegistration {

    /**
     * Removes this listener registration. After calling this method,
     * the associated handler will no longer receive messages.
     *
     * <p>Calling {@code remove()} multiple times is safe — subsequent
     * calls are no-ops.</p>
     */
    void remove();
}
