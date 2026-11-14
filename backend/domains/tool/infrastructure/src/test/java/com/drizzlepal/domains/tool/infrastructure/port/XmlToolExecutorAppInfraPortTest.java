package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** XML 格式化/压缩/校验执行器测试。 */
class XmlToolExecutorAppInfraPortTest {

    private final XmlToolExecutorAppInfraPort executor = new XmlToolExecutorAppInfraPort();

    @Test
    void format_and_pretty() {
        Map<String, Object> params = java.util.Map.of("action", "format", "text",
                "<root><child>text</child></root>");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("result"));
        String formatted = (String) result.get("result");
        Assertions.assertTrue(formatted.contains("<root"));
        Assertions.assertTrue(formatted.contains("child"));
    }

    @Test
    void minify() {
        Map<String, Object> params = java.util.Map.of("action", "minify", "text",
                "<root><child>text</child></root>");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("result"));
        Assertions.assertNotNull(result.get("result"));
    }

    @Test
    void validate() {
        Map<String, Object> params = java.util.Map.of("action", "validate", "text",
                "<root><child>text</child></root>");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("valid", result.get("valid"));
        TestIo.output("root", result.get("root"));
        Assertions.assertEquals(true, result.get("valid"));
        Assertions.assertEquals("root", result.get("root"));
    }

    @Test
    void invalidXml_throws() {
        Map<String, Object> params = java.util.Map.of("action", "format", "text", "<root><child></root");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("XML 解析失败"));
    }

    @Test
    void unsupportedAction_throws() {
        Map<String, Object> params = java.util.Map.of("action", "invalid", "text", "<root/>");
        TestIo.input("action", "invalid");
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("不支持的动作"));
    }
}
