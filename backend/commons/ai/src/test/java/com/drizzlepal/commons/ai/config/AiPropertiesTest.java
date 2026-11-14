package com.drizzlepal.commons.ai.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class AiPropertiesTest {

    @Test
    void defaultConstructorShouldHaveDefaults() {
        AiProperties props = new AiProperties();
        TestIo.output("defaultProvider", props.getDefaultProvider());
        TestIo.output("providersSize", props.getProviders().size());
        TestIo.output("catalogEnabled", props.getCatalog().isEnabled());
        assertEquals("openai", props.getDefaultProvider());
        assertTrue(props.getProviders().isEmpty());
        assertFalse(props.getCatalog().isEnabled());
        assertEquals("ai-model-catalog.json", props.getCatalog().getOutputPath());
    }

    @Test
    void settersShouldWork() {
        AiProperties props = new AiProperties();
        props.setDefaultProvider("anthropic");
        Map<String, ProviderProperties> providers = new LinkedHashMap<>();
        providers.put("openai", new ProviderProperties());
        props.setProviders(providers);
        AiProperties.Catalog catalog = new AiProperties.Catalog();
        catalog.setEnabled(true);
        catalog.setOutputPath("/tmp/catalog.json");
        props.setCatalog(catalog);

        TestIo.output("defaultProvider", props.getDefaultProvider());
        TestIo.output("providersSize", props.getProviders().size());
        TestIo.output("catalogEnabled", props.getCatalog().isEnabled());
        TestIo.output("outputPath", props.getCatalog().getOutputPath());

        assertEquals("anthropic", props.getDefaultProvider());
        assertEquals(1, props.getProviders().size());
        assertTrue(props.getCatalog().isEnabled());
        assertEquals("/tmp/catalog.json", props.getCatalog().getOutputPath());
    }

    @Test
    void catalogDefaultValues() {
        AiProperties.Catalog catalog = new AiProperties.Catalog();
        TestIo.output("enabled", catalog.isEnabled());
        TestIo.output("outputPath", catalog.getOutputPath());
        assertFalse(catalog.isEnabled());
        assertEquals("ai-model-catalog.json", catalog.getOutputPath());
    }

}
