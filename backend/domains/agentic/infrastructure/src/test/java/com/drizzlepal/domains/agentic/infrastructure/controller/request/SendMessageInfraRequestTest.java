package com.drizzlepal.domains.agentic.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** 发送消息请求测试。 */
class SendMessageInfraRequestTest {

    @Test
    void gettersAndSetters_shouldWork() {
        SendMessageInfraRequest request = new SendMessageInfraRequest();

        TestIo.input("providerId", "provider-1");
        TestIo.input("model", "gpt-4");
        TestIo.input("content", "你好");

        request.setProviderId("provider-1");
        request.setModel("gpt-4");
        request.setContent("你好");

        TestIo.output("providerId", request.getProviderId());
        TestIo.output("model", request.getModel());
        TestIo.output("content", request.getContent());

        assertNotNull(request);
        assertEquals("provider-1", request.getProviderId());
        assertEquals("gpt-4", request.getModel());
        assertEquals("你好", request.getContent());
    }
}
