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

// @author XDSSWAR
// Created on 03/25/2026
// Project: jux-toolkit
package xss.it.jux.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a Java class as a DOM component backed by an HTML template.
 *
 * <p>Annotated classes are discovered by the Jux toolkit at runtime and
 * associated with a classpath HTML resource via {@link #path()}. An optional
 * {@link #selector()} may be provided to specify the CSS selector where the
 * component should be mounted in the DOM tree.</p>
 *
 * <h2>Usage</h2>
 * <p>Minimal component bound to an HTML template:</p>
 * <pre>{@code
 * @Component(path = "/components/sidebar.html")
 * public class Sidebar {
 *     // component logic
 * }
 * }</pre>
 *
 * <p>Component with an explicit mount point:</p>
 * <pre>{@code
 * @Component(path = "/components/sidebar.html", selector = "#sidebar")
 * public class Sidebar {
 *     // component logic — mounted into the element matching "#sidebar"
 * }
 * }</pre>
 *
 * @see xss.it.jux.core.annotation
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Documented
public @interface Component {
    /**
     * Classpath path to the HTML template for this component.
     * The path should start with "/" and refer to a resource on the classpath.
     *
     * <p>Example: {@code @Component(path = "/components/sidebar.html")}
     */
    String path();

    /**
     * Optional CSS selector where this component should be mounted in the DOM.
     * If empty, the component is responsible for managing its own mounting point.
     *
     * <p>Example: {@code @Component(path = "/comp.html", selector = "#sidebar")}
     */
    String selector() default "";
}
