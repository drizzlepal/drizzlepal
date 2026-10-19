package com.drizzlepal.commons.agent.tool;

import java.util.Map;

import com.drizzlepal.commons.test.TestIo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ToolRegistryTest {

    private ToolRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new ToolRegistry();
    }

    @Test
    void registerAndGetTool() {
        TestIo.input("toolName", "echo");
        Tool tool = new Tool() {
            @Override
            public String name() {
                return "echo";
            }

            @Override
            public String description() {
                return "Echo tool";
            }

            @Override
            public String execute(Map<String, Object> args) {
                return "ok";
            }
        };

        registry.register(tool);
        TestIo.output("registrySize", registry.size());

        assertEquals(1, registry.size());
        assertNotNull(registry.get("echo"));
        assertEquals("Echo tool", registry.get("echo").description());
    }

    @Test
    void returnsNullForUnknownTool() {
        TestIo.input("toolName", "nonexistent");
        assertNull(registry.get("nonexistent"));
        TestIo.output("result", "null");
    }

    @Test
    void registerAll() {
        TestIo.input("toolCount", 2);
        Tool t1 = new Tool() {
            @Override
            public String name() {
                return "t1";
            }

            @Override
            public String description() {
                return "Tool 1";
            }

            @Override
            public String execute(Map<String, Object> args) {
                return "";
            }
        };
        Tool t2 = new Tool() {
            @Override
            public String name() {
                return "t2";
            }

            @Override
            public String description() {
                return "Tool 2";
            }

            @Override
            public String execute(Map<String, Object> args) {
                return "";
            }
        };

        registry.registerAll(t1, t2);
        TestIo.output("registrySize", registry.size());

        assertEquals(2, registry.size());
    }

    @Test
    void toDefinitions() {
        TestIo.input("toolName", "search");
        Tool tool = new Tool() {
            @Override
            public String name() {
                return "search";
            }

            @Override
            public String description() {
                return "Search the web";
            }

            @Override
            public String execute(Map<String, Object> args) {
                return "";
            }
        };

        registry.register(tool);
        var definitions = registry.toDefinitions();
        TestIo.output("definitionsSize", definitions.size());

        assertEquals(1, definitions.size());
        assertEquals("search", definitions.get(0).getName());
        assertEquals("Search the web", definitions.get(0).getDescription());
    }
}
