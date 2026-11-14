package com.drizzlepal.domains.port.infrastructure.port.impl;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;
import com.drizzlepal.domains.port.infrastructure.port.AesInfraPort;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link AesInfraPort} 单元测试：AES 对称加密/解密，GCM/CBC 模式，Base64/Hex 输出。 */
class AesPortTest {

    private static final String KEY_B64 = "MTIzNDU2Nzg5MGFiY2RlZg=="; // "1234567890abcdef" (16 字节)

    private AesInfraPort port() {
        return new AesInfraPort();
    }

    @Test
    void gcm_encryptDecryptRoundtrip_base64() {
        AesInfraPort port = port();
        Map<String, Object> config = Map.of("key", KEY_B64, "mode", "GCM", "outputEncoding", "base64");
        Map<String, Object> input = Map.of("data", "Hello, Drizzlepal!", "operation", "encrypt");

        Map<String, Object> enc = port.execute(input, config);
        String ciphertext = (String) enc.get("data");
        String iv = (String) enc.get("iv");

        Map<String, Object> decInput = Map.of("data", ciphertext, "operation", "decrypt");
        Map<String, Object> decConfig = Map.of("key", KEY_B64, "mode", "GCM", "iv", iv, "outputEncoding", "base64");
        Map<String, Object> dec = port.execute(decInput, decConfig);

        assertEquals("Hello, Drizzlepal!", dec.get("data"));
    }

    @Test
    void cbc_encryptDecryptRoundtrip_hex() {
        AesInfraPort port = port();
        // CBC 需要 16 字节 IV
        String ivB64 = "MTIzNDU2Nzg5MGFiY2RlZg=="; // "1234567890abcdef" (16 字节 base64)
        Map<String, Object> config = Map.of("key", KEY_B64, "mode", "CBC", "iv", ivB64, "outputEncoding", "hex");
        Map<String, Object> input = Map.of("data", "CBC mode test data", "operation", "encrypt");

        Map<String, Object> enc = port.execute(input, config);
        String ciphertext = (String) enc.get("data");

        Map<String, Object> decInput = Map.of("data", ciphertext, "operation", "decrypt");
        Map<String, Object> decConfig = Map.of("key", KEY_B64, "mode", "CBC", "iv", ivB64, "outputEncoding", "hex");
        Map<String, Object> dec = port.execute(decInput, decConfig);

        assertEquals("CBC mode test data", dec.get("data"));
    }

    @Test
    void encrypt_autoGeneratesIv_whenNotProvided() {
        AesInfraPort port = port();
        Map<String, Object> config = Map.of("key", KEY_B64, "mode", "GCM");
        Map<String, Object> input = Map.of("data", "auto iv test", "operation", "encrypt");

        Map<String, Object> enc = port.execute(input, config);

        assertNotNull(enc.get("iv"));
        assertNotNull(enc.get("data"));

        Map<String, Object> decConfig = Map.of("key", KEY_B64, "mode", "GCM", "iv", enc.get("iv"), "outputEncoding",
                "base64");
        Map<String, Object> dec = port.execute(Map.of("data", enc.get("data"), "operation", "decrypt"), decConfig);
        assertEquals("auto iv test", dec.get("data"));
    }

    @Test
    void missingKey_shouldThrow() {
        AesInfraPort port = port();
        Map<String, Object> config = Map.of("mode", "GCM");
        Map<String, Object> input = Map.of("data", "data", "operation", "encrypt");

        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
    }

    @Test
    void missingData_shouldThrow() {
        AesInfraPort port = port();
        Map<String, Object> config = Map.of("key", KEY_B64, "mode", "GCM");
        Map<String, Object> input = Map.of("operation", "encrypt");

        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
    }

    @Test
    void invalidKeyLength_shouldThrow() {
        AesInfraPort port = port();
        // 8 字节密钥，非法
        String shortKeyB64 = "aGVsbG8="; // "hello" (5 字节)
        Map<String, Object> config = Map.of("key", shortKeyB64, "mode", "GCM");
        Map<String, Object> input = Map.of("data", "data", "operation", "encrypt");

        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
    }

    @Test
    void cbc_wrongIvLength_shouldThrow() {
        AesInfraPort port = port();
        // 8 字节 IV，CBC 要求 16 字节
        String shortIvB64 = "aGVsbG8="; // 5 字节
        Map<String, Object> config = Map.of("key", KEY_B64, "mode", "CBC", "iv", shortIvB64, "outputEncoding", "base64");
        Map<String, Object> input = Map.of("data", "data", "operation", "encrypt");

        TestIo.input("ivLength", "short");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void decrypt_missingIv_shouldThrow() {
        AesInfraPort port = port();
        Map<String, Object> config = Map.of("key", KEY_B64, "mode", "GCM", "outputEncoding", "base64");
        Map<String, Object> input = Map.of("data", "ciphertext", "operation", "decrypt");

        TestIo.input("iv", "missing");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void getCode_andGetName_shouldReturnExpected() {
        AesInfraPort port = port();
        assertEquals("crypto.aes", port.getCode());
        assertEquals("AES 对称加密", port.getName());
        assertTrue(port.getConfigSchema().contains("mode"));
    }
}
