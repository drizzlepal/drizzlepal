package com.drizzlepal.commons.ai.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModelCatalogTest {

    @Test
    void defaultConstructorCreatesEmptyCatalog() {
        ModelCatalog catalog = new ModelCatalog();
        assertNull(catalog.getGeneratedAt());
        assertTrue(catalog.getProviders().isEmpty());
    }

    @Test
    void settersRoundTrip() {
        ModelCatalog catalog = new ModelCatalog();
        catalog.setGeneratedAt("2024-01-01T00:00:00Z");
        List<ModelCatalog.ProviderModels> providers = new java.util.ArrayList<>();
        ModelCatalog.ProviderModels pm = new ModelCatalog.ProviderModels();
        pm.setName("openai");
        pm.setModels(java.util.List.of(new ModelInfo("openai", "gpt-4o")));
        providers.add(pm);
        catalog.setProviders(providers);

        assertEquals("2024-01-01T00:00:00Z", catalog.getGeneratedAt());
        assertEquals(1, catalog.getProviders().size());
        assertEquals("openai", catalog.getProviders().get(0).getName());
        assertEquals(1, catalog.getProviders().get(0).getModels().size());
    }

    @Test
    void providerModelsRoundTrip() {
        ModelCatalog.ProviderModels pm = new ModelCatalog.ProviderModels();
        pm.setName("anthropic");
        pm.setModels(java.util.List.of(new ModelInfo("anthropic", "claude-3")));
        assertEquals("anthropic", pm.getName());
        assertEquals(1, pm.getModels().size());
        assertEquals("claude-3", pm.getModels().get(0).getId());

        ModelCatalog.ProviderModels pm2 = new ModelCatalog.ProviderModels("google",
                java.util.List.of(new ModelInfo("google", "gemini-pro")));
        assertEquals("google", pm2.getName());
        assertEquals(1, pm2.getModels().size());
        assertEquals("gemini-pro", pm2.getModels().get(0).getId());
    }
}
