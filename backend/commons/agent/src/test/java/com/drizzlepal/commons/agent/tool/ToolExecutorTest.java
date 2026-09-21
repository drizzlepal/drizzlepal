package com.drizzlepal.commons.agent.tool;

import java.util.Map;

import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ToolExecutorTest {

    private ToolExecutor executor;
    private ToolRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new ToolRegistry();
        executor = new ToolExecutor(registry, new ObjectMapper());
    }

    @Test
    void executeRegisteredTool() {
        TestIo.input("toolName", "add");
        registry.register(new Tool() {
            @Override
            public String name() {
                return "add";
            }

            @Override
            public String description() {
                return "Add two numbers";
            }

            @Override
            public String execute(Map<String, Object> args) {
                int a = ((Number) args.get("a")).intValue();
                int b = ((Number) args.get("b")).intValue();
                return String.valueOf(a + b);
            }
        });

        String result = executor.execute("add", "{\"a\":3,\"b\":5}");
        TestIo.output("result", result);
        assertEquals("8", result);
    }

    @Test
    void returnsErrorForUnknownTool() {
        TestIo.input("toolName", "unknown");
        String result = executor.execute("unknown", "{}");
        TestIo.output("result", result);
        assertEquals("{\"error\":\"tool not found: unknown\"}", result);
    }

    @Test
    void returnsErrorOnToolException() {
        TestIo.input("toolName", "fail");
        registry.register(new Tool() {
            @Override
            public String name() {
                return "fail";
            }

            @Override
            public String description() {
                return "Always fails";
            }

            @Override
            public String execute(Map<String, Object> args) {
                throw new RuntimeException("boom");
            }
        });

        String result = executor.execute("fail", "{}");
        TestIo.output("resultContains", result.contains("RuntimeException"));
        assertEquals(true, result.contains("RuntimeException"));
    }

    @Test
    void handlesEmptyArguments() {
        TestIo.input("toolName", "noop");
        registry.register(new Tool() {
            @Override
            public String name() {
                return "noop";
            }

            @Override
            public String description() {
                return "No-op tool";
            }

            @Override
            public String execute(Map<String, Object> args) {
                return "done";
            }
        });

        String result = executor.execute("noop", null);
        TestIo.output("result", result);
        assertEquals("done", result);
    }
}
