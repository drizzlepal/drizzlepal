package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolCodeNotFoundExceptionDomainException;

/** 工具执行路由端口测试。 */
class ToolExecutionInfraPortTest {

    @Test
    void execute_routesToExecutor() {
        ToolExecutorAppPort fake = new ToolExecutorAppPort() {
            @Override
            public String code() {
                return "fake-tool";
            }

            @Override
            public Map<String, Object> execute(Map<String, Object> params) {
                return new HashMap<>(java.util.Map.of("routed", true));
            }
        };
        ToolExecutionInfraPort port = new ToolExecutionInfraPort(List.of(fake));

        TestIo.input("code", "fake-tool");
        Map<String, Object> result = port.execute("fake-tool", java.util.Map.of("k", "v"));
        TestIo.output("result", result.get("routed"));
        Assertions.assertTrue((Boolean) result.get("routed"));
    }

    @Test
    void execute_nullParams_usesEmptyMap() {
        ToolExecutorAppPort fake = new ToolExecutorAppPort() {
            @Override
            public String code() {
                return "fake-tool";
            }

            @Override
            public Map<String, Object> execute(Map<String, Object> params) {
                Assertions.assertNotNull(params);
                return java.util.Map.of();
            }
        };
        ToolExecutionInfraPort port = new ToolExecutionInfraPort(List.of(fake));

        TestIo.input("code", "fake-tool");
        Map<String, Object> result = port.execute("fake-tool", null);
        TestIo.output("result", result);
        Assertions.assertNotNull(result);
    }

    @Test
    void unknownCode_throws() {
        ToolExecutionInfraPort port = new ToolExecutionInfraPort(List.of());

        TestIo.input("code", "no-such-tool");
        ToolCodeNotFoundExceptionDomainException ex = Assertions.assertThrows(
                ToolCodeNotFoundExceptionDomainException.class, () -> port.execute("no-such-tool", null));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("no-such-tool"));
    }
}
