package com.drizzlepal.domains.port.infrastructure.port.impl;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;
import com.drizzlepal.domains.port.infrastructure.port.KeyGenInfraPort;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link KeyGenInfraPort} 单元测试：对称密钥/密钥对生成。 */
class KeyGenPortTest {

    private KeyGenInfraPort port() {
        return new KeyGenInfraPort();
    }

    @Test
    void generateAesKey_base64() {
        KeyGenInfraPort port = port();
        Map<String, Object> config = Map.of("algorithm", "AES", "keySize", 256, "encoding", "base64");
        Map<String, Object> result = port.execute(Map.of("operation", "generateKey"), config);

        String key = (String) result.get("key");
        assertNotNull(key);
        assertTrue(key.length() > 0);
    }

    @Test
    void generateAesKey_hex() {
        KeyGenInfraPort port = port();
        Map<String, Object> config = Map.of("algorithm", "AES", "keySize", 128, "encoding", "hex");
        Map<String, Object> result = port.execute(Map.of("operation", "generateKey"), config);

        String key = (String) result.get("key");
        assertNotNull(key);
        // 十六进制：128 位 = 16 字节 = 32 个 hex 字符
        assertEquals(32, key.length());
    }

    @Test
    void generateRsaKeyPair() {
        KeyGenInfraPort port = port();
        Map<String, Object> config = Map.of("algorithm", "RSA", "keySize", 2048, "encoding", "base64");
        Map<String, Object> result = port.execute(Map.of("operation", "generateKeyPair"), config);

        assertNotNull(result.get("publicKey"));
        assertNotNull(result.get("privateKey"));
        assertEquals(2048, result.get("keySize"));
    }

    @Test
    void generateEcKeyPair() {
        KeyGenInfraPort port = port();
        Map<String, Object> config = Map.of("algorithm", "EC", "curve", "secp256r1", "encoding", "base64");
        Map<String, Object> result = port.execute(Map.of("operation", "generateKeyPair"), config);

        assertNotNull(result.get("publicKey"));
        assertNotNull(result.get("privateKey"));
        assertEquals("secp256r1", result.get("curve"));
    }

    @Test
    void generateMultipleSymmetricKeys() {
        KeyGenInfraPort port = port();
        Map<String, Object> config = Map.of("algorithm", "AES", "keySize", 256, "encoding", "base64");
        Map<String, Object> result = port.execute(Map.of("operation", "generateKey", "count", 3), config);

        Object keys = result.get("keys");
        assertNotNull(keys);
        assertTrue(keys instanceof Object[]);
        assertEquals(3, ((Object[]) keys).length);
    }

    @Test
    void unsupportedAlgorithm_shouldThrow() {
        KeyGenInfraPort port = port();
        Map<String, Object> config = Map.of("algorithm", "DES");

        assertThrows(PortExecutionExceptionDomainException.class,
                () -> port.execute(Map.of("operation", "generateKey"), config));
    }

    @Test
    void invalidAesKeySize_shouldThrow() {
        KeyGenInfraPort port = port();
        Map<String, Object> config = Map.of("algorithm", "AES", "keySize", 512);

        assertThrows(PortExecutionExceptionDomainException.class,
                () -> port.execute(Map.of("operation", "generateKey"), config));
    }

    @Test
    void generateDesedeKey() {
        KeyGenInfraPort port = port();
        Map<String, Object> config = Map.of("algorithm", "DESEDE", "keySize", 168, "encoding", "base64");
        Map<String, Object> result = port.execute(Map.of("operation", "generateKey"), config);

        String key = (String) result.get("key");
        assertNotNull(key);
        assertTrue(key.length() > 0);
    }

    @Test
    void generateHmacSha256Key() {
        KeyGenInfraPort port = port();
        Map<String, Object> config = Map.of("algorithm", "HmacSHA256", "keySize", 256, "encoding", "base64");
        Map<String, Object> result = port.execute(Map.of("operation", "generateKey"), config);

        String key = (String) result.get("key");
        assertNotNull(key);
    }

    @Test
    void invalidDesedeKeySize_shouldThrow() {
        KeyGenInfraPort port = port();
        Map<String, Object> config = Map.of("algorithm", "DESEDE", "keySize", 128);

        TestIo.input("keySize", "128");
        assertThrows(PortExecutionExceptionDomainException.class,
                () -> port.execute(Map.of("operation", "generateKey"), config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void invalidHmacKeySize_shouldThrow() {
        KeyGenInfraPort port = port();
        Map<String, Object> config = Map.of("algorithm", "HmacSHA256", "keySize", 128);

        TestIo.input("keySize", "128");
        assertThrows(PortExecutionExceptionDomainException.class,
                () -> port.execute(Map.of("operation", "generateKey"), config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void invalidRsaKeySize_shouldThrow() {
        KeyGenInfraPort port = port();
        Map<String, Object> config = Map.of("algorithm", "RSA", "keySize", 512);

        TestIo.input("keySize", "512");
        assertThrows(PortExecutionExceptionDomainException.class,
                () -> port.execute(Map.of("operation", "generateKeyPair"), config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void invalidEcCurve_shouldThrow() {
        KeyGenInfraPort port = port();
        Map<String, Object> config = Map.of("algorithm", "EC", "curve", "invalid");

        TestIo.input("curve", "invalid");
        assertThrows(PortExecutionExceptionDomainException.class,
                () -> port.execute(Map.of("operation", "generateKeyPair"), config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void getCode_andGetName_shouldReturnExpected() {
        KeyGenInfraPort port = port();
        assertEquals("crypto.keygen", port.getCode());
        assertEquals("密钥生成", port.getName());
    }
}
