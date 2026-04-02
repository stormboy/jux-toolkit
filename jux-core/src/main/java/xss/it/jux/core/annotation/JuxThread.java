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

package xss.it.jux.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Indicates that the annotated method must be called on the Jux UI thread.
 *
 * <p>The Jux UI thread is the OS main thread that runs the native event loop
 * (tao/AppKit/Win32/GTK). It is always a <strong>platform thread</strong>,
 * never a virtual thread.</p>
 *
 * <p>Methods annotated with {@code @JuxThread} should guard themselves with
 * {@link com.xss.it.jux.core.Platform#checkJuxThread()} at entry:</p>
 * <pre>{@code
 * @JuxThread
 * public void setTitle(String title) {
 *     Platform.checkJuxThread();
 *     // ... native call
 * }
 * }</pre>
 *
 * <p>If a method must be called from a background thread, use
 * {@link com.xss.it.jux.core.Platform#runLater(Runnable)} to delegate to the
 * UI thread.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.CONSTRUCTOR})
@Documented
public @interface JuxThread {
}
