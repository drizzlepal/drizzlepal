package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** 颜色格式转换执行器测试。 */
class ColorToolExecutorAppInfraPortTest {

    private final ColorToolExecutorAppInfraPort executor = new ColorToolExecutorAppInfraPort();

    @Test
    void hexRgb_convert() {
        Map<String, Object> params = java.util.Map.of("action", "convert", "color", "#ff0000");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("hex", result.get("hex"));
        TestIo.output("rgb", result.get("rgb"));
        Assertions.assertEquals("#ff0000", result.get("hex"));
        Assertions.assertEquals("rgb(255, 0, 0)", result.get("rgb"));
        Assertions.assertEquals(255, result.get("r"));
        Assertions.assertEquals(0, result.get("g"));
        Assertions.assertEquals(0, result.get("b"));
    }

    @Test
    void shorthandHex_expanded() {
        Map<String, Object> params = java.util.Map.of("action", "convert", "color", "#f00");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("hex", result.get("hex"));
        Assertions.assertEquals("#ff0000", result.get("hex"));
    }

    @Test
    void rgbString_parse() {
        Map<String, Object> params = java.util.Map.of("action", "convert", "color", "rgb(0,128,255)");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("hex", result.get("hex"));
        Assertions.assertEquals("#0080ff", result.get("hex"));
    }

    @Test
    void invalidColor_throws() {
        Map<String, Object> params = java.util.Map.of("action", "convert", "color", "not-a-color");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("无法解析颜色值"));
    }

    @Test
    void missingColor_throws() {
        Map<String, Object> params = java.util.Map.of("action", "convert");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("颜色值不能为空"));
    }
}
