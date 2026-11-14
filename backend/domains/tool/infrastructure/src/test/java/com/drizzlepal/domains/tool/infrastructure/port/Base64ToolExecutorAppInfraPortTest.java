package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** Base64 编解码执行器测试。 */
class Base64ToolExecutorAppInfraPortTest {

    private final Base64ToolExecutorAppInfraPort executor = new Base64ToolExecutorAppInfraPort();

    @Test
    void encode_and_decode_roundtrip() {
        String text = "你好 Base64";
        Map<String, Object> encodeParams = java.util.Map.of("action", "encode", "text", text);
        TestIo.input("params", encodeParams);
        Map<String, Object> encoded = executor.execute(encodeParams);
        TestIo.output("result", encoded.get("result"));

        Map<String, Object> decodeParams = java.util.Map.of("action", "decode", "text", encoded.get("result"));
        TestIo.input("params", decodeParams);
        Map<String, Object> decoded = executor.execute(decodeParams);
        TestIo.output("result", decoded.get("result"));
        Assertions.assertEquals(text, decoded.get("result"));
    }

    @Test
    void decode_invalidBase64_throws() {
        Map<String, Object> params = java.util.Map.of("action", "decode", "text", "not valid base64!!!");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("Base64 解码失败"));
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
}
