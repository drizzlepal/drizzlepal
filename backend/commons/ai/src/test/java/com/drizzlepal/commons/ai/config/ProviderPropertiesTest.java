package com.drizzlepal.commons.ai.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProviderPropertiesTest {

    @Test
    void defaultConstructorCreatesDefaults() {
        ProviderProperties props = new ProviderProperties();
        assertNull(props.getName());
        assertEquals("openai", props.getType());
        assertEquals("", props.getBaseUrl());
        assertEquals("", props.getApiKey());
        assertNull(props.getAdapterClass());
        assertTrue(props.isEnabled());
    }

    @Test
    void settersRoundTrip() {
        ProviderProperties props = new ProviderProperties();
        props.setName("my-openai");
        props.setType("anthropic");
        props.setBaseUrl("https://api.example.com/v1");
        props.setApiKey("sk-test");
        props.setAdapterClass("com.example.CustomAdapter");
        props.setEnabled(false);

        assertEquals("my-openai", props.getName());
        assertEquals("anthropic", props.getType());
        assertEquals("https://api.example.com/v1", props.getBaseUrl());
        assertEquals("sk-test", props.getApiKey());
        assertEquals("com.example.CustomAdapter", props.getAdapterClass());
        assertFalse(props.isEnabled());
    }
}
