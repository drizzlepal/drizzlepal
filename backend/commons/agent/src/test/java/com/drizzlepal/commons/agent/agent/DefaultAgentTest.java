package com.drizzlepal.commons.agent.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.agent.session.Session;
import com.drizzlepal.commons.agent.tool.Tool;
import com.drizzlepal.commons.agent.tool.ToolExecutor;
import com.drizzlepal.commons.agent.tool.ToolRegistry;
import com.drizzlepal.commons.ai.client.AiClient;
import com.drizzlepal.commons.ai.model.ChatRequest;
import com.drizzlepal.commons.ai.model.ChatResponse;
import com.drizzlepal.commons.ai.model.ToolCallRequest;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultAgentTest {

    private ToolRegistry registry;
    private ToolExecutor executor;
    private AgentConfig config;

    @BeforeEach
    void setUp() {
        registry = new ToolRegistry();
        executor = new ToolExecutor(registry, new ObjectMapper());
        config = new AgentConfig("test-provider", "test-model");
        config.setMaxIterations(5);
    }

    @Test
    void runWithoutTools() {
        TestIo.input("scenario", "simple-text-response");
        // Stub AiClient: 返回纯文本响应（无工具调用）
        AiClient stubClient = new StubAiClient(List.of(createTextResponse("Hello!")));

        DefaultAgent agent = new DefaultAgent(stubClient, registry, executor, config, null);
        AgentResult result = agent.run("Hi", null);

        TestIo.input("resultText", result.getText());
        assertEquals("Hello!", result.getText());
        assertFalse(result.isMaxIterationsReached());
        assertTrue(result.isCompleted());
        assertEquals(1, result.getIterations());
        assertNotNull(result.getSession());
        assertEquals(2, result.getSession().size()); // user + assistant
        TestIo.output("resultText", result.getText());
        TestIo.output("iterations", result.getIterations());
    }

    @Test
    void runWithToolCall() {
        TestIo.input("scenario", "tool-call-then-text");
        registry.register(new Tool() {
            @Override
            public String name() {
                return "get_weather";
            }

            @Override
            public String description() {
                return "Get weather";
            }

            @Override
            public String execute(Map<String, Object> args) {
                return "{\"temp\":22}";
            }
        });

        // 第一次调用返回 tool_call，第二次返回纯文本
        AiClient stubClient = new StubAiClient(
                List.of(createToolCallResponse("tc-1", "get_weather", "{\"city\":\"Beijing\"}"),
                        createTextResponse("The weather in Beijing is 22°C.")));

        DefaultAgent agent = new DefaultAgent(stubClient, registry, executor, config, null);
        AgentResult result = agent.run("What's the weather?", null);

        TestIo.input("resultText", result.getText());
        assertEquals("The weather in Beijing is 22°C.", result.getText());
        assertEquals(2, result.getIterations());
        assertTrue(result.isCompleted());
        TestIo.output("resultText", result.getText());
        TestIo.output("iterations", result.getIterations());
    }

    @Test
    void maxIterationsReached() {
        TestIo.input("scenario", "max-iterations");
        config.setMaxIterations(2);

        registry.register(new Tool() {
            @Override
            public String name() {
                return "loop_tool";
            }

            @Override
            public String description() {
                return "Loops forever";
            }

            @Override
            public String execute(Map<String, Object> args) {
                return "ok";
            }
        });

        // 每次都返回 tool_call，永不停止
        AiClient stubClient = new StubAiClient(List.of(createToolCallResponse("tc-1", "loop_tool", "{}"),
                createToolCallResponse("tc-2", "loop_tool", "{}")));

        DefaultAgent agent = new DefaultAgent(stubClient, registry, executor, config, null);
        AgentResult result = agent.run("Do something", null);

        TestIo.input("maxIterReached", result.isMaxIterationsReached());
        assertTrue(result.isMaxIterationsReached());
        assertFalse(result.isCompleted());
        assertEquals(2, result.getIterations());
        TestIo.output("maxIterReached", result.isMaxIterationsReached());
        TestIo.output("iterations", result.getIterations());
    }

    @Test
    void listenerReceivesEvents() {
        TestIo.input("scenario", "listener-events");
        List<String> events = new ArrayList<>();

        AiClient stubClient = new StubAiClient(List.of(createTextResponse("Done")));

        AgentRunListener listener = new AgentRunListener() {
            @Override
            public void onTextDelta(String delta) {
                events.add("text:" + delta);
            }

            @Override
            public void onToolCallStart(String toolName, String arguments) {
                events.add("tool-start:" + toolName);
            }

            @Override
            public void onToolCallEnd(String toolName, String result) {
                events.add("tool-end:" + toolName);
            }

            @Override
            public void onIterationEnd(int iteration, boolean hasMoreToolCalls) {
                events.add("iter-end:" + iteration);
            }

            @Override
            public void onComplete(AgentResult result) {
                events.add("complete");
            }

            @Override
            public void onError(Throwable error) {
                events.add("error:" + error.getMessage());
            }
        };

        DefaultAgent agent = new DefaultAgent(stubClient, registry, executor, config, null);
        agent.run("Hi", null, listener);

        TestIo.input("eventCount", events.size());
        assertTrue(events.contains("text:Done"));
        assertTrue(events.contains("iter-end:1"));
        assertTrue(events.contains("complete"));
        TestIo.output("events", events.toString());
    }

    // --- 测试辅助：Stub AiClient ---

    private static class StubAiClient extends AiClient {

        private final List<ChatResponse> responses;
        private int callIndex = 0;

        StubAiClient(List<ChatResponse> responses) {
            // AiClient 需要 registry/properties/objectMapper，但 stub 不实际使用
            super(new com.drizzlepal.commons.ai.adapter.AiAdapterRegistry(), createStubProperties(),
                    new ObjectMapper());
            this.responses = responses;
        }

        @Override
        public ChatResponse chat(ChatRequest request) {
            if (callIndex < responses.size()) {
                return responses.get(callIndex++);
            }
            throw new RuntimeException("StubAiClient: no more responses");
        }

        private static com.drizzlepal.commons.ai.config.AiProperties createStubProperties() {
            com.drizzlepal.commons.ai.config.AiProperties props = new com.drizzlepal.commons.ai.config.AiProperties();
            props.getProviders().put("test-provider", new com.drizzlepal.commons.ai.config.ProviderProperties());
            return props;
        }
    }

    private ChatResponse createTextResponse(String content) {
        ChatResponse resp = new ChatResponse();
        resp.setContent(content);
        resp.setModel("test-model");
        return resp;
    }

    private ChatResponse createToolCallResponse(String id, String name, String args) {
        ChatResponse resp = new ChatResponse();
        resp.setModel("test-model");
        resp.setToolCalls(List.of(new ToolCallRequest(id, name, args)));
        return resp;
    }
}
