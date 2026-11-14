package com.drizzlepal.domains.port.infrastructure.port.impl;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;
import com.drizzlepal.domains.port.infrastructure.port.ChaCha20InfraPort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link ChaCha20InfraPort} 单元测试：ChaCha20 流加密/解密。 */
class ChaCha20InfraPortTest {

    private static final String KEY_B64 = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="; // 32 字节 base64 (32 zero bytes)

    private ChaCha20InfraPort port() {
        return new ChaCha20InfraPort();
    }

    @Test
    void encryptDecryptRoundtrip_base64() {
        ChaCha20InfraPort port = port();
        Map<String, Object> config = Map.of("key", KEY_B64, "outputEncoding", "base64");
        Map<String, Object> input = Map.of("data", "ChaCha20 test data", "operation", "encrypt");

        TestIo.input("data", input.get("data"));
        Map<String, Object> enc = port.execute(input, config);
        String ciphertext = (String) enc.get("data");
        String nonce = (String) enc.get("nonce");

        TestIo.output("ciphertext", ciphertext);
        assertNotNull(ciphertext);
        assertNotNull(nonce);

        Map<String, Object> decConfig = Map.of("key", KEY_B64, "nonce", nonce, "outputEncoding", "base64");
        Map<String, Object> dec = port.execute(Map.of("data", ciphertext, "operation", "decrypt"), decConfig);
        TestIo.output("decrypted", dec.get("data"));

        assertEquals("ChaCha20 test data", dec.get("data"));
    }

    @Test
    void encryptDecryptRoundtrip_hex() {
        ChaCha20InfraPort port = port();
        String keyHex = "3031323334353637383930313233343536373839303132333435363738393031"; // 64 hex chars = 32 bytes
        Map<String, Object> config = Map.of("key", keyHex, "encoding", "hex", "outputEncoding", "hex");
        Map<String, Object> input = Map.of("data", "hex mode test", "operation", "encrypt");

        TestIo.input("data", input.get("data"));
        Map<String, Object> enc = port.execute(input, config);
        String ciphertext = (String) enc.get("data");
        String nonce = (String) enc.get("nonce");

        TestIo.output("ciphertext", ciphertext);
        assertNotNull(ciphertext);
        assertNotNull(nonce);

        Map<String, Object> decConfig = Map.of("key", keyHex, "encoding", "hex", "nonce", nonce, "outputEncoding", "hex");
        Map<String, Object> dec = port.execute(Map.of("data", ciphertext, "operation", "decrypt"), decConfig);
        TestIo.output("decrypted", dec.get("data"));

        assertEquals("hex mode test", dec.get("data"));
    }

    @Test
    void missingKey_shouldThrow() {
        ChaCha20InfraPort port = port();
        Map<String, Object> config = Map.of("outputEncoding", "base64");
        Map<String, Object> input = Map.of("data", "data", "operation", "encrypt");

        TestIo.input("config", "no key");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void missingData_shouldThrow() {
        ChaCha20InfraPort port = port();
        Map<String, Object> config = Map.of("key", KEY_B64, "outputEncoding", "base64");
        Map<String, Object> input = Map.of("operation", "encrypt");

        TestIo.input("data", "missing");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void invalidKeyLength_shouldThrow() {
        ChaCha20InfraPort port = port();
        String shortKeyB64 = "aGVsbG8="; // 5 字节，非法
        Map<String, Object> config = Map.of("key", shortKeyB64, "outputEncoding", "base64");
        Map<String, Object> input = Map.of("data", "data", "operation", "encrypt");

        TestIo.input("keyLength", "5 bytes");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void missingNonceForDecrypt_shouldThrow() {
        ChaCha20InfraPort port = port();
        Map<String, Object> config = Map.of("key", KEY_B64, "outputEncoding", "base64");
        Map<String, Object> input = Map.of("data", "ciphertext", "operation", "decrypt");

        TestIo.input("nonce", "missing");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void invalidNonceLength_shouldThrow() {
        ChaCha20InfraPort port = port();
        String badNonce = "aGVsbG8="; // 5 字节 nonce，非法
        Map<String, Object> config = Map.of("key", KEY_B64, "nonce", badNonce, "outputEncoding", "base64");
        Map<String, Object> input = Map.of("data", "data", "operation", "encrypt");

        TestIo.input("nonceLength", "5 bytes");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void getCode_andGetName_shouldReturnExpected() {
        ChaCha20InfraPort port = port();

        TestIo.input("port", "ChaCha20InfraPort");
        TestIo.output("code", port.getCode());
        TestIo.output("name", port.getName());

        assertEquals("crypto.chacha20", port.getCode());
        assertEquals("ChaCha20 对称加密", port.getName());
        assertTrue(port.getConfigSchema().contains("key"));
    }
}
