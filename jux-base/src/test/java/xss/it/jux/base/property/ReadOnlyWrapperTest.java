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

package xss.it.jux.base.property;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for {@link ReadOnlyObjectWrapper} and {@link ReadOnlyStringWrapper}.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
class ReadOnlyWrapperTest {

    @Nested
    class ReadOnlyObjectWrapperTests {

        @Test
        void getReadOnlyProperty_returnsNonNull() {
            ReadOnlyObjectWrapper<String> wrapper = new ReadOnlyObjectWrapper<>("test");
            ReadOnlyObjectProperty<String> readOnly = wrapper.getReadOnlyProperty();
            assertNotNull(readOnly);
        }

        @Test
        void getReadOnlyProperty_calledTwice_returnsSameInstance() {
            ReadOnlyObjectWrapper<String> wrapper = new ReadOnlyObjectWrapper<>("test");
            ReadOnlyObjectProperty<String> first = wrapper.getReadOnlyProperty();
            ReadOnlyObjectProperty<String> second = wrapper.getReadOnlyProperty();
            assertSame(first, second);
        }

        @Test
        void readOnlyProperty_getValue_matchesWrapper() {
            ReadOnlyObjectWrapper<Integer> wrapper = new ReadOnlyObjectWrapper<>(42);
            ReadOnlyObjectProperty<Integer> readOnly = wrapper.getReadOnlyProperty();
            assertEquals(42, readOnly.getValue());
        }

        @Test
        void readOnlyProperty_wrapperChanges_readOnlyUpdates() {
            ReadOnlyObjectWrapper<String> wrapper = new ReadOnlyObjectWrapper<>("initial");
            ReadOnlyObjectProperty<String> readOnly = wrapper.getReadOnlyProperty();

            wrapper.setValue("updated");
            assertEquals("updated", readOnly.getValue());
        }

        @Test
        void readOnlyProperty_listenersFireOnChange() {
            ReadOnlyObjectWrapper<String> wrapper = new ReadOnlyObjectWrapper<>("start");
            ReadOnlyObjectProperty<String> readOnly = wrapper.getReadOnlyProperty();

            AtomicBoolean changeFired = new AtomicBoolean(false);
            AtomicReference<String> capturedOld = new AtomicReference<>();
            AtomicReference<String> capturedNew = new AtomicReference<>();

            readOnly.addListener((ChangeListener<? super String>) (obs, oldVal, newVal) -> {
                changeFired.set(true);
                capturedOld.set(oldVal);
                capturedNew.set(newVal);
            });

            AtomicBoolean invalidationFired = new AtomicBoolean(false);
            readOnly.addListener((InvalidationListener) observable -> invalidationFired.set(true));

            wrapper.setValue("end");

            assertTrue(changeFired.get());
            assertEquals("start", capturedOld.get());
            assertEquals("end", capturedNew.get());
            assertTrue(invalidationFired.get());
        }

        @Test
        void readOnlyProperty_cannotSetValue() {
            ReadOnlyObjectWrapper<String> wrapper = new ReadOnlyObjectWrapper<>("test");
            ReadOnlyObjectProperty<String> readOnly = wrapper.getReadOnlyProperty();

            // ReadOnlyObjectProperty does not declare setValue, bind, unbind,
            // bindBidirectional, or unbindBidirectional. Verify that via reflection.
            Class<?> clazz = readOnly.getClass();
            for (Method method : clazz.getMethods()) {
                assertNotEquals("setValue", method.getName(),
                        "ReadOnlyObjectProperty should not expose setValue");
                assertNotEquals("bind", method.getName(),
                        "ReadOnlyObjectProperty should not expose bind");
                assertNotEquals("unbind", method.getName(),
                        "ReadOnlyObjectProperty should not expose unbind");
                assertNotEquals("bindBidirectional", method.getName(),
                        "ReadOnlyObjectProperty should not expose bindBidirectional");
                assertNotEquals("unbindBidirectional", method.getName(),
                        "ReadOnlyObjectProperty should not expose unbindBidirectional");
            }
        }
    }

    @Nested
    class ReadOnlyStringWrapperTests {

        @Test
        void getReadOnlyProperty_returnsNonNull() {
            ReadOnlyStringWrapper wrapper = new ReadOnlyStringWrapper("test");
            ReadOnlyStringProperty readOnly = wrapper.getReadOnlyProperty();
            assertNotNull(readOnly);
        }

        @Test
        void getReadOnlyProperty_calledTwice_returnsSameInstance() {
            ReadOnlyStringWrapper wrapper = new ReadOnlyStringWrapper("test");
            ReadOnlyStringProperty first = wrapper.getReadOnlyProperty();
            ReadOnlyStringProperty second = wrapper.getReadOnlyProperty();
            assertSame(first, second);
        }

        @Test
        void readOnlyProperty_getValue_matchesWrapper() {
            ReadOnlyStringWrapper wrapper = new ReadOnlyStringWrapper("hello");
            ReadOnlyStringProperty readOnly = wrapper.getReadOnlyProperty();
            assertEquals("hello", readOnly.getValue());
        }

        @Test
        void readOnlyProperty_wrapperChanges_readOnlyUpdates() {
            ReadOnlyStringWrapper wrapper = new ReadOnlyStringWrapper("initial");
            ReadOnlyStringProperty readOnly = wrapper.getReadOnlyProperty();

            wrapper.setValue("updated");
            assertEquals("updated", readOnly.getValue());
        }

        @Test
        void readOnlyProperty_listenersFireOnChange() {
            ReadOnlyStringWrapper wrapper = new ReadOnlyStringWrapper("start");
            ReadOnlyStringProperty readOnly = wrapper.getReadOnlyProperty();

            AtomicBoolean changeFired = new AtomicBoolean(false);
            AtomicReference<String> capturedOld = new AtomicReference<>();
            AtomicReference<String> capturedNew = new AtomicReference<>();

            readOnly.addListener((ChangeListener<? super String>) (obs, oldVal, newVal) -> {
                changeFired.set(true);
                capturedOld.set(oldVal);
                capturedNew.set(newVal);
            });

            AtomicBoolean invalidationFired = new AtomicBoolean(false);
            readOnly.addListener((InvalidationListener) observable -> invalidationFired.set(true));

            wrapper.setValue("end");

            assertTrue(changeFired.get());
            assertEquals("start", capturedOld.get());
            assertEquals("end", capturedNew.get());
            assertTrue(invalidationFired.get());
        }

        @Test
        void readOnlyProperty_cannotSetValue() {
            ReadOnlyStringWrapper wrapper = new ReadOnlyStringWrapper("test");
            ReadOnlyStringProperty readOnly = wrapper.getReadOnlyProperty();

            // ReadOnlyStringProperty does not declare setValue, bind, unbind,
            // bindBidirectional, or unbindBidirectional. Verify via reflection.
            Class<?> clazz = readOnly.getClass();
            for (Method method : clazz.getMethods()) {
                assertNotEquals("setValue", method.getName(),
                        "ReadOnlyStringProperty should not expose setValue");
                assertNotEquals("bind", method.getName(),
                        "ReadOnlyStringProperty should not expose bind");
                assertNotEquals("unbind", method.getName(),
                        "ReadOnlyStringProperty should not expose unbind");
                assertNotEquals("bindBidirectional", method.getName(),
                        "ReadOnlyStringProperty should not expose bindBidirectional");
                assertNotEquals("unbindBidirectional", method.getName(),
                        "ReadOnlyStringProperty should not expose unbindBidirectional");
            }
        }
    }
}
