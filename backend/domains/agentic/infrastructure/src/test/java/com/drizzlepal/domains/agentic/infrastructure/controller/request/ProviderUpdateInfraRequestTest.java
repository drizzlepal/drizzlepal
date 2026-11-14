package com.drizzlepal.domains.agentic.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** 更新提供商请求测试。 */
class ProviderUpdateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldWork() {
        ProviderUpdateInfraRequest request = new ProviderUpdateInfraRequest();

        TestIo.input("name", "TestProvider");
        TestIo.input("baseUrl", "https://api.example.com");

        request.setName("TestProvider");
        request.setBaseUrl("https://api.example.com");
        request.setApiKey("sk-test");
        request.setDefaultModel("gpt-4");

        TestIo.output("name", request.getName());
        TestIo.output("baseUrl", request.getBaseUrl());
        TestIo.output("apiKey", request.getApiKey());
        TestIo.output("defaultModel", request.getDefaultModel());

        assertNotNull(request);
        assertEquals("TestProvider", request.getName());
        assertEquals("https://api.example.com", request.getBaseUrl());
        assertEquals("sk-test", request.getApiKey());
        assertEquals("gpt-4", request.getDefaultModel());
    }
}
