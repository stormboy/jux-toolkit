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

import org.junit.jupiter.api.Test;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link TypeReference}.
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class TypeReferenceTest {

    @Test
    void constructor_simpleType_capturesClass() {
        TypeReference<String> ref = new TypeReference<String>() {};
        assertEquals(String.class, ref.getType());
    }

    @Test
    void constructor_parameterizedType_capturesFullType() {
        TypeReference<List<String>> ref = new TypeReference<List<String>>() {};
        Type type = ref.getType();
        assertInstanceOf(ParameterizedType.class, type);
        ParameterizedType pt = (ParameterizedType) type;
        assertEquals(List.class, pt.getRawType());
        assertEquals(String.class, pt.getActualTypeArguments()[0]);
    }

    @Test
    void constructor_nestedGeneric_capturesFullType() {
        TypeReference<Map<String, List<Integer>>> ref = new TypeReference<Map<String, List<Integer>>>() {};
        Type type = ref.getType();
        assertInstanceOf(ParameterizedType.class, type);
        ParameterizedType pt = (ParameterizedType) type;
        assertEquals(Map.class, pt.getRawType());
        assertEquals(2, pt.getActualTypeArguments().length);
    }

    @Test
    void getType_returnsNonNull() {
        TypeReference<Object> ref = new TypeReference<Object>() {};
        assertNotNull(ref.getType());
    }

    @Test
    void toString_includesTypeName() {
        TypeReference<List<String>> ref = new TypeReference<List<String>>() {};
        String str = ref.toString();
        assertTrue(str.startsWith("TypeReference<"));
        assertTrue(str.contains("List"));
    }
}
