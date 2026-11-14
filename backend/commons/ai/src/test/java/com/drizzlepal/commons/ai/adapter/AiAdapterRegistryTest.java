package com.drizzlepal.commons.ai.adapter;

import java.util.List;

import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class AiAdapterRegistryTest {

    private AiAdapterRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new AiAdapterRegistry();
        ObjectMapper mapper = new ObjectMapper();
        List<AiAdapter> adapters = List.of(new OpenAiAdapter(mapper), new AnthropicAdapter(mapper),
                new GeminiAdapter(mapper));
        registry.init(adapters, List.of("openai", "anthropic", "google"));
    }

    @Test
    void resolvesOpenAiAdapter() {
        TestIo.input("type", "openai");
        AiAdapter adapter = registry.resolve("openai");
        TestIo.output("adapterClass", adapter != null ? adapter.getClass().getSimpleName() : null);
        assertNotNull(adapter);
        assertEquals("OpenAiAdapter", adapter.getClass().getSimpleName());
    }

    @Test
    void resolvesAnthropicAdapter() {
        TestIo.input("type", "anthropic");
        AiAdapter adapter = registry.resolve("anthropic");
        TestIo.output("adapterClass", adapter != null ? adapter.getClass().getSimpleName() : null);
        assertNotNull(adapter);
        assertEquals("AnthropicAdapter", adapter.getClass().getSimpleName());
    }

    @Test
    void resolvesGoogleAdapter() {
        TestIo.input("type", "google");
        AiAdapter adapter = registry.resolve("google");
        TestIo.output("adapterClass", adapter != null ? adapter.getClass().getSimpleName() : null);
        assertNotNull(adapter);
        assertEquals("GeminiAdapter", adapter.getClass().getSimpleName());
    }

    @Test
    void unknownTypeFallsBackToOpenAi() {
        TestIo.input("type", "deepseek");
        AiAdapter adapter = registry.resolve("deepseek");
        TestIo.output("adapterClass", adapter != null ? adapter.getClass().getSimpleName() : null);
        assertNotNull(adapter);
        assertEquals("OpenAiAdapter", adapter.getClass().getSimpleName());
    }

    @Test
    void nullTypeFallsBackToOpenAi() {
        TestIo.input("type", "null");
        AiAdapter adapter = registry.resolve(null);
        TestIo.output("adapterClass", adapter != null ? adapter.getClass().getSimpleName() : null);
        assertNotNull(adapter);
        assertEquals("OpenAiAdapter", adapter.getClass().getSimpleName());
    }

    @Test
    void initAndAllAdapters() {
        AiAdapterRegistry fresh = new AiAdapterRegistry();
        ObjectMapper mapper = new ObjectMapper();
        fresh.init(List.of(new OpenAiAdapter(mapper)), List.of("openai"));
        List<AiAdapter> all = fresh.allAdapters();
        assertEquals(1, all.size());
        assertEquals("OpenAiAdapter", all.get(0).getClass().getSimpleName());
    }
}
