package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** 十六进制编解码执行器测试。 */
class HexToolExecutorAppInfraPortTest {

    private final HexToolExecutorAppInfraPort executor = new HexToolExecutorAppInfraPort();

    @Test
    void encode_and_decode_roundtrip() {
        String text = "Hello Hex";
        Map<String, Object> encodeParams = java.util.Map.of("action", "encode", "text", text);
        TestIo.input("params", encodeParams);
        Map<String, Object> encoded = executor.execute(encodeParams);
        TestIo.output("result", encoded.get("result"));
        Assertions.assertEquals("48656c6c6f20486578", encoded.get("result"));

        Map<String, Object> decodeParams = java.util.Map.of("action", "decode", "text", "48656c6c6f20486578");
        TestIo.input("params", decodeParams);
        Map<String, Object> decoded = executor.execute(decodeParams);
        TestIo.output("result", decoded.get("result"));
        Assertions.assertEquals(text, decoded.get("result"));
    }

    @Test
    void decode_with0xPrefix_andSpaces() {
        Map<String, Object> params = java.util.Map.of("action", "decode", "text", "0x 48 65 6c");
        TestIo.input("params", params);
        Map<String, Object> decoded = executor.execute(params);
        TestIo.output("result", decoded.get("result"));
        Assertions.assertEquals("Hel", decoded.get("result"));
    }

    @Test
    void decode_invalidHex_throws() {
        Map<String, Object> params = java.util.Map.of("action", "decode", "text", "ZZ");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("十六进制解码失败"));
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
