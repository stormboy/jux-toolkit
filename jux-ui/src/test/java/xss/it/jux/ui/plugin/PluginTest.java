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

package xss.it.jux.ui.plugin;

import org.junit.jupiter.api.Test;
import xss.it.jux.ui.ipc.InvokeMessage;
import xss.it.jux.ui.ipc.IpcResponse;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link Plugin} interface and its default methods.
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class PluginTest {

    /**
     * Minimal Plugin implementation for testing default method behavior.
     */
    private static class TestPlugin implements Plugin {

        private final AtomicBoolean loaded = new AtomicBoolean(false);
        private final AtomicBoolean unloaded = new AtomicBoolean(false);

        @Override
        public String name() {
            return "test-plugin";
        }

        @Override
        public void onLoad() {
            loaded.set(true);
        }

        boolean isLoaded() {
            return loaded.get();
        }

        boolean isUnloaded() {
            return unloaded.get();
        }
    }

    @Test
    void onCommand_default_returnsNotHandled() {
        Plugin plugin = new TestPlugin();
        InvokeMessage msg = InvokeMessage.parse("someCommand", "{}");

        IpcResponse response = plugin.onCommand(msg);

        assertInstanceOf(IpcResponse.Err.class, response,
                "Default onCommand should return an Err response");
        IpcResponse.Err err = (IpcResponse.Err) response;
        assertEquals("not handled", err.message(),
                "Default error message should be 'not handled'");
    }

    @Test
    void onUnload_default_noOp() {
        Plugin plugin = new TestPlugin();

        // Default onUnload should not throw
        assertDoesNotThrow(plugin::onUnload,
                "Default onUnload should complete without error");
    }

    @Test
    void name_returnsPluginName() {
        Plugin plugin = new TestPlugin();
        assertEquals("test-plugin", plugin.name());
    }

    @Test
    void onLoad_invoked_executesLogic() {
        TestPlugin plugin = new TestPlugin();
        assertFalse(plugin.isLoaded(), "Plugin should not be loaded initially");

        plugin.onLoad();

        assertTrue(plugin.isLoaded(), "Plugin should be loaded after onLoad()");
    }

    @Test
    void onCommand_overridden_returnsCustomResponse() {
        Plugin plugin = new Plugin() {
            @Override
            public String name() {
                return "custom";
            }

            @Override
            public void onLoad() {}

            @Override
            public IpcResponse onCommand(InvokeMessage msg) {
                return IpcResponse.ok("custom response");
            }
        };

        InvokeMessage msg = InvokeMessage.parse("test", "{}");
        IpcResponse response = plugin.onCommand(msg);

        assertInstanceOf(IpcResponse.Ok.class, response,
                "Overridden onCommand should return Ok response");
    }

    @Test
    void onUnload_overridden_executesCustomLogic() {
        AtomicBoolean unloaded = new AtomicBoolean(false);

        Plugin plugin = new Plugin() {
            @Override
            public String name() {
                return "cleanup-plugin";
            }

            @Override
            public void onLoad() {}

            @Override
            public void onUnload() {
                unloaded.set(true);
            }
        };

        plugin.onUnload();

        assertTrue(unloaded.get(), "Overridden onUnload should execute custom logic");
    }
}
