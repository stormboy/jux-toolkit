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

package com.xss.it.jux.ui.databind;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jdk8.Jdk8Module;

/**
 * Singleton holder for the pre-configured Jackson {@link ObjectMapper} used
 * throughout the Jux IPC layer.
 *
 * <p>The mapper is configured for maximum interoperability with JavaScript:</p>
 * <ul>
 *   <li>Unknown JSON properties are silently ignored on deserialization</li>
 *   <li>Empty beans serialize to {@code {}} instead of throwing</li>
 *   <li>{@code null} fields are omitted from serialized output</li>
 *   <li>{@link java.util.Optional} is supported via the JDK 8 module</li>
 * </ul>
 *
 * <p>This class is internal to {@code jux-ui} and must not be exposed
 * in any public API.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
public final class JuxObjectMapper {

    /** The shared, thread-safe {@link ObjectMapper} instance. */
    private static final ObjectMapper MAPPER = createMapper();

    /** Private constructor — not instantiable. */
    private JuxObjectMapper() {}

    /**
     * Returns the shared, pre-configured {@link ObjectMapper}.
     *
     * <p>This instance is thread-safe and should be reused across all
     * serialization and deserialization operations. Do not reconfigure
     * it — create a copy via {@code get().copy()} if custom settings
     * are needed.</p>
     *
     * @return the shared ObjectMapper
     */
    public static ObjectMapper get() {
        return MAPPER;
    }

    /**
     * Creates and configures the ObjectMapper with Jux defaults.
     *
     * @return the configured ObjectMapper
     */
    private static ObjectMapper createMapper() {
        return new ObjectMapper()
                .registerModule(new Jdk8Module())
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false)
                .setSerializationInclusion(JsonInclude.Include.NON_NULL);
    }
}
