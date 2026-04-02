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

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

/**
 * Captures a generic type parameter at compile time, surviving type erasure
 * at runtime. This is necessary for deserializing generic types like
 * {@code Res<Pojo>} or {@code List<User>} from JSON.
 *
 * <p>Usage — always create an anonymous subclass:</p>
 * <pre>{@code
 * // Capture the type Res<Pojo>
 * TypeReference<Res<Pojo>> ref = new TypeReference<Res<Pojo>>() {};
 *
 * // Use with Message deserialization
 * window.on("channel", new TypeReference<Res<Pojo>>() {}, res -> {
 *     Pojo pojo = res.getObj();
 * });
 *
 * // Use with InvokeMessage deserialization
 * window.command("getUser", msg -> {
 *     List<User> users = msg.as(new TypeReference<List<User>>() {});
 *     return IpcResponse.ok(users);
 * });
 * }</pre>
 *
 * <p>This class is modeled after Jackson's {@code TypeReference} but does not
 * expose any Jackson types. Internally, the framework converts it to the
 * appropriate Jackson type for deserialization.</p>
 *
 * @param <T> the captured type
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
public abstract class TypeReference<T> {

    /** The captured generic type. */
    private final Type type;

    /**
     * Constructs a new {@code TypeReference}, capturing the generic type
     * parameter from the anonymous subclass.
     *
     * @throws IllegalArgumentException if this class is instantiated without
     *         a type parameter (i.e., not as an anonymous subclass)
     */
    protected TypeReference() {
        Type superclass = getClass().getGenericSuperclass();
        if (!(superclass instanceof ParameterizedType parameterized)) {
            throw new IllegalArgumentException(
                    "TypeReference must be created with a type parameter: new TypeReference<MyType>() {}");
        }
        this.type = parameterized.getActualTypeArguments()[0];
    }

    /**
     * Returns the captured generic type.
     *
     * @return the type, never {@code null}
     */
    public Type getType() {
        return type;
    }

    @Override
    public String toString() {
        return "TypeReference<" + type.getTypeName() + ">";
    }
}
