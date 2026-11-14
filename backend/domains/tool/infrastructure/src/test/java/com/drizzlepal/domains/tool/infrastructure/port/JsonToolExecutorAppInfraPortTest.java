package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** JSON 格式化/压缩/校验执行器测试。 */
class JsonToolExecutorAppInfraPortTest {

    private final JsonToolExecutorAppInfraPort executor = new JsonToolExecutorAppInfraPort();

    @Test
    void format_and_pretty() {
        Map<String, Object> params = java.util.Map.of("action", "format", "text",
                "{\"a\":1,\"b\":[1,2,3]}");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("result"));
        String formatted = (String) result.get("result");
        Assertions.assertTrue(formatted.contains("a"));
    }

    @Test
    void minify() {
        Map<String, Object> params = java.util.Map.of("action", "minify", "text",
                "{\"a\": 1, \"b\": [1, 2, 3]}");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("result"));
        Assertions.assertNotNull(result.get("result"));
    }

    @Test
    void validate() {
        Map<String, Object> params = java.util.Map.of("action", "validate", "text", "{\"a\":1}");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("valid", result.get("valid"));
        TestIo.output("type", result.get("type"));
        Assertions.assertEquals(true, result.get("valid"));
        Assertions.assertEquals("OBJECT", result.get("type"));
    }

    @Test
    void invalidJson_throws() {
        Map<String, Object> params = java.util.Map.of("action", "format", "text", "{invalid json");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("JSON 解析失败"));
    }

    @Test
    void unsupportedAction_throws() {
        Map<String, Object> params = java.util.Map.of("action", "invalid", "text", "{}");
        TestIo.input("action", "invalid");
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("不支持的动作"));
    }
}
