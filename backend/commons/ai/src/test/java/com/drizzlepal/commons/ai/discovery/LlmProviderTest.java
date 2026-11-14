package com.drizzlepal.commons.ai.discovery;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.ai.discovery.LlmModel;

import static org.junit.jupiter.api.Assertions.*;

class LlmProviderTest {

    @Test
    void defaultConstructorCreatesEmptyProvider() {
        LlmProvider provider = new LlmProvider();
        assertNull(provider.getId());
        assertNull(provider.getName());
        assertNull(provider.getDoc());
        assertNull(provider.getApi());
        assertNull(provider.getEnv());
        assertNull(provider.getNpm());
        assertNull(provider.getModels());
    }

    @Test
    void settersAndGettersRoundTrip() {
        LlmProvider provider = new LlmProvider();
        provider.setId("openai");
        provider.setName("OpenAI");
        provider.setDoc("https://platform.openai.com/docs");
        provider.setApi("https://api.openai.com/v1");
        provider.setEnv(java.util.List.of("OPENAI_API_KEY"));
        provider.setNpm("openai");
        provider.setModels(java.util.Map.of("gpt-4o", new LlmModel()));

        assertEquals("openai", provider.getId());
        assertEquals("OpenAI", provider.getName());
        assertEquals("https://platform.openai.com/docs", provider.getDoc());
        assertEquals("https://api.openai.com/v1", provider.getApi());
        assertEquals(java.util.List.of("OPENAI_API_KEY"), provider.getEnv());
        assertEquals("openai", provider.getNpm());
        assertEquals(1, provider.getModels().size());
        assertTrue(provider.getModels().containsKey("gpt-4o"));
    }
}
