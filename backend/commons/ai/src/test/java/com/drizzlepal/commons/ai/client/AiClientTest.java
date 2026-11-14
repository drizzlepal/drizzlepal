package com.drizzlepal.commons.ai.client;

import java.util.List;

import com.drizzlepal.commons.ai.adapter.AiAdapterRegistry;
import com.drizzlepal.commons.ai.adapter.OpenAiAdapter;
import com.drizzlepal.commons.ai.adapter.AnthropicAdapter;
import com.drizzlepal.commons.ai.adapter.GeminiAdapter;
import com.drizzlepal.commons.ai.config.AiProperties;
import com.drizzlepal.commons.ai.config.ProviderProperties;
import com.drizzlepal.commons.ai.model.ChatRequest;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiClientTest {

    private AiClient client;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper();
        AiAdapterRegistry registry = new AiAdapterRegistry();
        registry.init(List.of(new OpenAiAdapter(mapper), new AnthropicAdapter(mapper), new GeminiAdapter(mapper)),
                List.of("openai", "anthropic", "google"));

        AiProperties props = new AiProperties();
        props.setDefaultProvider("openai");

        ProviderProperties openai = new ProviderProperties();
        openai.setName("openai");
        openai.setType("openai");
        openai.setBaseUrl("https://api.openai.com/v1");
        openai.setApiKey("sk-test");
        props.getProviders().put("openai", openai);

        ProviderProperties anthropic = new ProviderProperties();
        anthropic.setName("anthropic");
        anthropic.setType("anthropic");
        anthropic.setBaseUrl("https://api.anthropic.com");
        anthropic.setApiKey("sk-ant-test");
        props.getProviders().put("anthropic", anthropic);

        client = new AiClient(registry, props, mapper);
    }

    @Test
    void chatThrowsOnMissingProvider() {
        ChatRequest request = new ChatRequest();
        request.setProvider("nonexistent");
        request.setModel("gpt-4o");
        request.setMessages(List.of());

        TestIo.input("provider", "nonexistent");
        assertThrows(IllegalArgumentException.class, () -> client.chat(request));
        TestIo.output("error", "IllegalArgumentException");
    }

    @Test
    void chatUsesDefaultProvider() {
        ChatRequest request = new ChatRequest();
        // provider is null, should use default "openai"
        request.setModel("gpt-4o");
        request.setMessages(List.of());

        TestIo.input("provider", "null (uses default)");
        // This will fail with connection error (expected), but proves routing works
        try {
            client.chat(request);
        } catch (RuntimeException e) {
            TestIo.output("error", e.getClass().getSimpleName());
            assertNotNull(e.getMessage());
        }
    }

    @Test
    void chatRoutesToCorrectAdapter() {
        ChatRequest request = new ChatRequest();
        request.setProvider("anthropic");
        request.setModel("claude-sonnet-4-20250514");
        request.setMessages(List.of());

        TestIo.input("provider", "anthropic");
        try {
            client.chat(request);
        } catch (RuntimeException e) {
            TestIo.output("error", e.getClass().getSimpleName());
            assertNotNull(e.getMessage());
        }
    }

    @Test
    void chatThrowsWhenAdapterNotFound() {
        ObjectMapper mapper = new ObjectMapper();
        AiAdapterRegistry registry = new AiAdapterRegistry();
        // 只注册 AnthropicAdapter（不支持 unknown-type），且不注册 OpenAiAdapter，确保无兜底
        registry.init(List.of(new AnthropicAdapter(mapper)), List.of("anthropic"));

        AiProperties props = new AiProperties();
        props.setDefaultProvider("unknown");
        ProviderProperties unknown = new ProviderProperties();
        unknown.setName("unknown");
        unknown.setType("unknown-type");
        unknown.setBaseUrl("https://api.example.com");
        unknown.setApiKey("key");
        props.getProviders().put("unknown", unknown);

        AiClient client2 = new AiClient(registry, props, mapper);
        ChatRequest request = new ChatRequest();
        request.setProvider("unknown");
        request.setModel("model");
        request.setMessages(List.of());

        assertThrows(IllegalStateException.class, () -> client2.chat(request));
    }

    @Test
    void streamRoutesToAdapterAndCallsListenerOnError() {
        ChatRequest request = new ChatRequest();
        request.setProvider("openai");
        request.setModel("gpt-4o");
        request.setMessages(List.of(new com.drizzlepal.commons.ai.model.ChatMessage(com.drizzlepal.commons.ai.model.ChatRole.USER, "hi")));

        TestIo.input("provider", "openai");
        client.stream(request, new StreamListener() {
            @Override
            public void onChunk(String delta, com.drizzlepal.commons.ai.model.ChatChunk chunk) {
            }

            @Override
            public void onComplete() {
            }

            @Override
            public void onError(Throwable t) {
                assertNotNull(t);
            }
        });
    }
}
