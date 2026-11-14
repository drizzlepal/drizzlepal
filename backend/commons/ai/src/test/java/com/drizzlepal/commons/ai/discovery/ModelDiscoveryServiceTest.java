package com.drizzlepal.commons.ai.discovery;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.ai.adapter.AiAdapterRegistry;
import com.drizzlepal.commons.ai.config.AiProperties;
import com.drizzlepal.commons.ai.config.ProviderProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModelDiscoveryServiceTest {

    @Test
    void discoverAllWithNoEnabledProvidersReturnsEmpty() {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        AiProperties properties = new AiProperties();
        properties.setProviders(new LinkedHashMap<>());
        ObjectMapper objectMapper = new ObjectMapper();
        ModelDiscoveryService service = new ModelDiscoveryService(registry, properties, objectMapper);
        assertTrue(service.discoverAll().isEmpty());
    }

    @Test
    void discoverProviderWithDisabledProviderReturnsEmpty() {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        AiProperties properties = new AiProperties();
        Map<String, ProviderProperties> providers = new LinkedHashMap<>();
        ProviderProperties pp = new ProviderProperties();
        pp.setEnabled(false);
        providers.put("openai", pp);
        properties.setProviders(providers);
        ObjectMapper objectMapper = new ObjectMapper();
        ModelDiscoveryService service = new ModelDiscoveryService(registry, properties, objectMapper);
        assertTrue(service.discoverProvider("openai").isEmpty());
    }

    @Test
    void discoverProviderWithUnknownProviderReturnsEmpty() {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        AiProperties properties = new AiProperties();
        properties.setProviders(new LinkedHashMap<>());
        ObjectMapper objectMapper = new ObjectMapper();
        ModelDiscoveryService service = new ModelDiscoveryService(registry, properties, objectMapper);
        assertTrue(service.discoverProvider("unknown").isEmpty());
    }

    @Test
    void getModelWithNoDataReturnsNull() {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        AiProperties properties = new AiProperties();
        properties.setProviders(new LinkedHashMap<>());
        ObjectMapper objectMapper = new ObjectMapper();
        ModelDiscoveryService service = new ModelDiscoveryService(registry, properties, objectMapper);
        assertNull(service.getModel("openai/gpt-4o"));
    }

    @Test
    void discoverAllWithEnabledProviderButNoAdapterReturnsEmpty() {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        // 不注册任何适配器，resolve 返回 null（无兜底）
        AiProperties properties = new AiProperties();
        Map<String, ProviderProperties> providers = new LinkedHashMap<>();
        ProviderProperties pp = new ProviderProperties();
        pp.setEnabled(true);
        pp.setType("unknown-type");
        providers.put("unknown", pp);
        properties.setProviders(providers);
        ObjectMapper objectMapper = new ObjectMapper();
        ModelDiscoveryService service = new ModelDiscoveryService(registry, properties, objectMapper);
        assertTrue(service.discoverAll().isEmpty());
    }

    @Test
    void discoverProviderWithEnabledProviderButNoAdapterReturnsEmpty() {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        AiProperties properties = new AiProperties();
        Map<String, ProviderProperties> providers = new LinkedHashMap<>();
        ProviderProperties pp = new ProviderProperties();
        pp.setEnabled(true);
        pp.setType("unknown-type");
        providers.put("unknown", pp);
        properties.setProviders(providers);
        ObjectMapper objectMapper = new ObjectMapper();
        ModelDiscoveryService service = new ModelDiscoveryService(registry, properties, objectMapper);
        assertTrue(service.discoverProvider("unknown").isEmpty());
    }

    @Test
    void discoverProviderCallsAdapterAndCatchesFailure() {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        ObjectMapper mapper = new ObjectMapper();
        registry.init(List.of(new com.drizzlepal.commons.ai.adapter.OpenAiAdapter(mapper)),
                List.of("openai"));
        AiProperties properties = new AiProperties();
        Map<String, ProviderProperties> providers = new LinkedHashMap<>();
        ProviderProperties pp = new ProviderProperties();
        pp.setEnabled(true);
        pp.setType("openai");
        pp.setBaseUrl("http://invalid");
        pp.setApiKey("key");
        providers.put("openai", pp);
        properties.setProviders(providers);
        ModelDiscoveryService service = new ModelDiscoveryService(registry, properties, mapper);
        // adapter.listModels 会联网失败，被 catch 后返回空
        assertTrue(service.discoverProvider("openai").isEmpty());
    }

    @Test
    void constructorStoresDependencies() {
        AiAdapterRegistry registry = new AiAdapterRegistry();
        AiProperties properties = new AiProperties();
        ObjectMapper objectMapper = new ObjectMapper();
        ModelDiscoveryService service = new ModelDiscoveryService(registry, properties, objectMapper);
        assertNotNull(service);
    }
}
