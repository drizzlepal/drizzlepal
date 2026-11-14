package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** HTML 实体编解码执行器测试。 */
class HtmlEntityToolExecutorAppInfraPortTest {

    private final HtmlEntityToolExecutorAppInfraPort executor = new HtmlEntityToolExecutorAppInfraPort();

    @Test
    void encode_and_decode_roundtrip() {
        String text = "<div>&\"'</div> 中文";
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
    void decode_numericEntity() {
        Map<String, Object> params = java.util.Map.of("action", "decode", "text", "&#39;quoted&#x27;");
        TestIo.input("params", params);
        Map<String, Object> decoded = executor.execute(params);
        TestIo.output("result", decoded.get("result"));
        Assertions.assertEquals("'quoted'", decoded.get("result"));
    }

    @Test
    void unsupportedAction_throws() {
        Map<String, Object> params = java.util.Map.of("action", "invalid", "text", "x");
        TestIo.input("action", "invalid");
        org.junit.jupiter.api.Assertions.assertThrows(
                com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException.class,
                () -> executor.execute(params));
    }
}
