package com.drizzlepal.commons.ai.discovery;

import java.util.List;

import com.drizzlepal.commons.ai.adapter.AiAdapterRegistry;
import com.drizzlepal.commons.ai.adapter.OpenAiAdapter;
import com.drizzlepal.commons.ai.adapter.AnthropicAdapter;
import com.drizzlepal.commons.ai.adapter.GeminiAdapter;
import com.drizzlepal.commons.ai.config.AiProperties;
import com.drizzlepal.commons.ai.config.ProviderProperties;
import com.drizzlepal.commons.ai.model.ModelCatalog;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ModelCatalogServiceTest {

    private ModelCatalogService catalogService;
    private AiProperties properties;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper();
        AiAdapterRegistry registry = new AiAdapterRegistry();
        registry.init(List.of(new OpenAiAdapter(mapper), new AnthropicAdapter(mapper), new GeminiAdapter(mapper)),
                List.of("openai", "anthropic", "google"));

        properties = new AiProperties();
        properties.setDefaultProvider("openai");

        ModelDiscoveryService discoveryService = new ModelDiscoveryService(registry, properties, mapper);
        catalogService = new ModelCatalogService(discoveryService, properties, mapper);
    }

    @Test
    void buildCatalogReturnsEmptyWhenNoProviders() {
        TestIo.input("providers", "empty");
        ModelCatalog catalog = catalogService.buildCatalog();
        TestIo.output("providersSize", catalog.getProviders().size());
        TestIo.output("generatedAt", catalog.getGeneratedAt());

        assertNotNull(catalog.getGeneratedAt());
        assertEquals(0, catalog.getProviders().size());
    }

    @Test
    void buildCatalogWithDisabledProviders() {
        ProviderProperties disabled = new ProviderProperties();
        disabled.setName("disabled");
        disabled.setType("openai");
        disabled.setEnabled(false);
        disabled.setBaseUrl("http://localhost");
        disabled.setApiKey("key");
        properties.getProviders().put("disabled", disabled);

        TestIo.input("providers", "1 disabled");
        ModelCatalog catalog = catalogService.buildCatalog();
        TestIo.output("providersSize", catalog.getProviders().size());

        assertEquals(0, catalog.getProviders().size());
    }

    @Test
    void refreshAndRenderSkipsWhenDisabled() {
        TestIo.input("catalogEnabled", "false");
        // Should not throw
        catalogService.refreshAndRender();
        TestIo.output("result", "no exception");
    }

    @Test
    void renderCatalogFileSkipsWhenDisabled() {
        TestIo.input("catalogEnabled", "false");
        catalogService.renderCatalogFile(null);
        TestIo.output("result", "no exception");
    }
}
