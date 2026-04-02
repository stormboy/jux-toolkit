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

import org.junit.jupiter.api.Test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the {@link Component} annotation.
 *
 * @author XDSSWAR
 */
class ComponentAnnotationTest {

    // ── Annotated inner classes used for reflection-based tests ──────────

    @Component(path = "/components/sidebar.html", selector = "#sidebar")
    static class SidebarComponent {
    }

    @Component(path = "/components/header.html")
    static class HeaderComponent {
    }

    // ── Retention and Target ────────────────────────────────────────────

    @Test
    void component_hasRuntimeRetention() {
        Retention retention = Component.class.getAnnotation(Retention.class);
        assertNotNull(retention, "@Component must have a @Retention annotation");
        assertEquals(RetentionPolicy.RUNTIME, retention.value(),
                "@Component must have RUNTIME retention");
    }

    @Test
    void component_targetIsType() {
        Target target = Component.class.getAnnotation(Target.class);
        assertNotNull(target, "@Component must have a @Target annotation");
        ElementType[] types = target.value();
        assertEquals(1, types.length, "@Component should target exactly one element type");
        assertEquals(ElementType.TYPE, types[0], "@Component should target TYPE");
    }

    // ── path and selector values via reflection ─────────────────────────

    @Test
    void component_pathIsRequired() {
        Component annotation = SidebarComponent.class.getAnnotation(Component.class);
        assertNotNull(annotation, "SidebarComponent should be annotated with @Component");
        assertEquals("/components/sidebar.html", annotation.path(),
                "path() should return the value specified in the annotation");
    }

    @Test
    void component_selectorDefaultsToEmpty() {
        Component annotation = HeaderComponent.class.getAnnotation(Component.class);
        assertNotNull(annotation, "HeaderComponent should be annotated with @Component");
        assertEquals("/components/header.html", annotation.path());
        assertEquals("", annotation.selector(),
                "selector() should default to an empty string when not specified");
    }
}
