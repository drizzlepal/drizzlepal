package com.drizzlepal.domains.port.infrastructure.port.impl;

import org.junit.jupiter.api.Test;

import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;
import com.drizzlepal.domains.port.infrastructure.port.EncodingInfraPort;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** {@link EncodingInfraPort} 单元测试：Base64/Hex/URL/Plain 编解码互转。 */
class EncodingPortTest {

    private EncodingInfraPort port() {
        return new EncodingInfraPort();
    }

    @Test
    void plainToBase64_encode() {
        EncodingInfraPort port = port();
        Map<String, Object> config = Map.of("inputEncoding", "plain", "outputEncoding", "base64", "charset", "UTF-8");
        Map<String, Object> result = port.execute(Map.of("data", "Hello World", "operation", "encode"), config);

        assertEquals("SGVsbG8gV29ybGQ=", result.get("data"));
    }

    @Test
    void base64ToPlain_decode() {
        EncodingInfraPort port = port();
        Map<String, Object> config = Map.of("inputEncoding", "base64", "outputEncoding", "plain", "charset", "UTF-8");
        Map<String, Object> result = port.execute(Map.of("data", "SGVsbG8gV29ybGQ=", "operation", "decode"), config);

        assertEquals("Hello World", result.get("data"));
    }

    @Test
    void plainToHex_encode() {
        EncodingInfraPort port = port();
        Map<String, Object> config = Map.of("inputEncoding", "plain", "outputEncoding", "hex", "charset", "UTF-8");
        Map<String, Object> result = port.execute(Map.of("data", "Hi", "operation", "encode"), config);

        assertEquals("4869", result.get("data"));
    }

    @Test
    void hexToPlain_decode() {
        EncodingInfraPort port = port();
        Map<String, Object> config = Map.of("inputEncoding", "hex", "outputEncoding", "plain", "charset", "UTF-8");
        Map<String, Object> result = port.execute(Map.of("data", "4869", "operation", "decode"), config);

        assertEquals("Hi", result.get("data"));
    }

    @Test
    void plainToUrl_encode() {
        EncodingInfraPort port = port();
        Map<String, Object> config = Map.of("inputEncoding", "plain", "outputEncoding", "url", "charset", "UTF-8");
        Map<String, Object> result = port.execute(Map.of("data", "a b&c=d", "operation", "encode"), config);

        assertEquals("a+b%26c%3Dd", result.get("data"));
    }

    @Test
    void urlToPlain_decode() {
        EncodingInfraPort port = port();
        Map<String, Object> config = Map.of("inputEncoding", "url", "outputEncoding", "plain", "charset", "UTF-8");
        Map<String, Object> result = port.execute(Map.of("data", "a+b%26c%3Dd", "operation", "decode"), config);

        assertEquals("a b&c=d", result.get("data"));
    }

    @Test
    void missingData_shouldThrow() {
        EncodingInfraPort port = port();
        Map<String, Object> config = Map.of("inputEncoding", "plain", "outputEncoding", "base64");
        Map<String, Object> input = Map.of("operation", "encode");

        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
    }

    @Test
    void invalidInputEncoding_shouldThrow() {
        EncodingInfraPort port = port();
        Map<String, Object> config = Map.of("inputEncoding", "unknown", "outputEncoding", "base64");

        assertThrows(PortExecutionExceptionDomainException.class,
                () -> port.execute(Map.of("data", "x", "operation", "encode"), config));
    }

    @Test
    void getCode_andGetName_shouldReturnExpected() {
        EncodingInfraPort port = port();
        assertEquals("encoding.transform", port.getCode());
        assertEquals("编码转换", port.getName());
    }
}
