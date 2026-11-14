package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** URL 编解码执行器测试。 */
class UrlToolExecutorAppInfraPortTest {

    private final UrlToolExecutorAppInfraPort executor = new UrlToolExecutorAppInfraPort();

    @Test
    void encode_and_decode_roundtrip() {
        Map<String, Object> encodeParams = java.util.Map.of("action", "encode", "text", "hello world&foo=bar");
        TestIo.input("params", encodeParams);
        Map<String, Object> encoded = executor.execute(encodeParams);
        TestIo.output("result", encoded.get("result"));
        Assertions.assertEquals("hello+world%26foo%3Dbar", encoded.get("result"));

        Map<String, Object> decodeParams = java.util.Map.of("action", "decode", "text", "hello+world%26foo%3Dbar");
        TestIo.input("params", decodeParams);
        Map<String, Object> decoded = executor.execute(decodeParams);
        TestIo.output("result", decoded.get("result"));
        Assertions.assertEquals("hello world&foo=bar", decoded.get("result"));
    }

    @Test
    void decode_invalidEscape_throws() {
        Map<String, Object> params = java.util.Map.of("action", "decode", "text", "%XX");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("URL 解码失败"));
    }

    @Test
    void unsupportedAction_throws() {
        Map<String, Object> params = java.util.Map.of("action", "invalid", "text", "x");
        TestIo.input("action", "invalid");
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("不支持的动作"));
    }

    @Test
    void missingText_throws() {
        Map<String, Object> params = java.util.Map.of("action", "encode");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("文本不能为空"));
    }
}
