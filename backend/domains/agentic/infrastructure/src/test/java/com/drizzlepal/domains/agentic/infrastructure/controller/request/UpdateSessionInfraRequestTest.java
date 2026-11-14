package com.drizzlepal.domains.agentic.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** 更新会话请求测试。 */
class UpdateSessionInfraRequestTest {

    @Test
    void gettersAndSetters_shouldWork() {
        UpdateSessionInfraRequest request = new UpdateSessionInfraRequest();

        TestIo.input("title", "新标题");
        TestIo.input("model", "gpt-4");

        request.setTitle("新标题");
        request.setModel("gpt-4");

        TestIo.output("title", request.getTitle());
        TestIo.output("model", request.getModel());

        assertNotNull(request);
        assertEquals("新标题", request.getTitle());
        assertEquals("gpt-4", request.getModel());
    }
}
