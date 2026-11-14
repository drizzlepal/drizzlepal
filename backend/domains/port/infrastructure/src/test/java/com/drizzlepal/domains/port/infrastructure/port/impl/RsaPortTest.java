package com.drizzlepal.domains.port.infrastructure.port.impl;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;
import com.drizzlepal.domains.port.infrastructure.port.RsaInfraPort;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link RsaInfraPort} 单元测试：RSA 加密/解密、签名/验签、密钥对生成。 */
class RsaPortTest {

    private static final String TEST_DATA = "RSA signing and encryption test data";

    private RsaInfraPort port() {
        return new RsaInfraPort();
    }

    @Test
    void generateKeyPair_thenEncryptDecryptRoundtrip_oaep() throws Exception {
        RsaInfraPort port = port();
        Map<String, Object> genConfig = Map.of("keySize", 2048, "encoding", "base64");
        Map<String, Object> keys = port.execute(Map.of("operation", "generateKeyPair"), genConfig);
        String publicKey = (String) keys.get("publicKey");
        String privateKey = (String) keys.get("privateKey");

        Map<String, Object> encConfig = Map.of("publicKey", publicKey, "encoding", "base64", "algorithm",
                "RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        Map<String, Object> enc = port.execute(Map.of("data", TEST_DATA, "operation", "encrypt"), encConfig);
        String ciphertext = (String) enc.get("data");

        Map<String, Object> decConfig = Map.of("privateKey", privateKey, "encoding", "base64", "algorithm",
                "RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        Map<String, Object> dec = port.execute(Map.of("data", ciphertext, "operation", "decrypt"), decConfig);

        assertEquals(TEST_DATA, dec.get("data"));
    }

    @Test
    void signAndVerifyRoundtrip_shouldBeValid() throws Exception {
        RsaInfraPort port = port();
        Map<String, Object> genConfig = Map.of("keySize", 2048, "encoding", "base64");
        Map<String, Object> keys = port.execute(Map.of("operation", "generateKeyPair"), genConfig);
        String publicKey = (String) keys.get("publicKey");
        String privateKey = (String) keys.get("privateKey");

        Map<String, Object> signConfig = Map.of("privateKey", privateKey, "encoding", "base64");
        Map<String, Object> signed = port.execute(Map.of("data", TEST_DATA, "operation", "sign"), signConfig);
        String signature = (String) signed.get("data");

        Map<String, Object> verifyConfig = Map.of("publicKey", publicKey, "encoding", "base64");
        Map<String, Object> verified = port
                .execute(Map.of("data", TEST_DATA, "signature", signature, "operation", "verify"), verifyConfig);

        assertTrue((Boolean) verified.get("valid"));
    }

    @Test
    void verify_withTamperedData_shouldBeInvalid() throws Exception {
        RsaInfraPort port = port();
        Map<String, Object> genConfig = Map.of("keySize", 2048, "encoding", "base64");
        Map<String, Object> keys = port.execute(Map.of("operation", "generateKeyPair"), genConfig);
        String publicKey = (String) keys.get("publicKey");
        String privateKey = (String) keys.get("privateKey");

        Map<String, Object> signConfig = Map.of("privateKey", privateKey, "encoding", "base64");
        Map<String, Object> signed = port.execute(Map.of("data", TEST_DATA, "operation", "sign"), signConfig);
        String signature = (String) signed.get("data");

        Map<String, Object> verifyConfig = Map.of("publicKey", publicKey, "encoding", "base64");
        Map<String, Object> verified = port
                .execute(Map.of("data", "tampered data", "signature", signature, "operation", "verify"), verifyConfig);

        assertFalse((Boolean) verified.get("valid"));
    }

    @Test
    void encrypt_missingPublicKey_shouldThrow() {
        RsaInfraPort port = port();
        Map<String, Object> config = Map.of("encoding", "base64");
        Map<String, Object> input = Map.of("data", TEST_DATA, "operation", "encrypt");

        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
    }

    @Test
    void sign_missingPrivateKey_shouldThrow() {
        RsaInfraPort port = port();
        Map<String, Object> config = Map.of("encoding", "base64");
        Map<String, Object> input = Map.of("data", TEST_DATA, "operation", "sign");

        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
    }

    @Test
    void invalidOperation_shouldThrow() {
        RsaInfraPort port = port();
        Map<String, Object> config = Map.of("encoding", "base64");

        TestIo.input("operation", "invalid");
        assertThrows(PortExecutionExceptionDomainException.class,
                () -> port.execute(Map.of("operation", "invalid"), config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void encrypt_missingData_shouldThrow() {
        RsaInfraPort port = port();
        Map<String, Object> config = Map.of("publicKey", "dummy", "encoding", "base64");
        Map<String, Object> input = Map.of("operation", "encrypt");

        TestIo.input("data", "missing");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void decrypt_missingPrivateKey_shouldThrow() {
        RsaInfraPort port = port();
        Map<String, Object> config = Map.of("encoding", "base64");
        Map<String, Object> input = Map.of("data", "ciphertext", "operation", "decrypt");

        TestIo.input("privateKey", "missing");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void sign_missingData_shouldThrow() {
        RsaInfraPort port = port();
        Map<String, Object> config = Map.of("encoding", "base64");
        Map<String, Object> input = Map.of("operation", "sign");

        TestIo.input("data", "missing");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void verify_missingSignature_shouldThrow() {
        RsaInfraPort port = port();
        Map<String, Object> config = Map.of("publicKey", "dummy", "encoding", "base64");
        Map<String, Object> input = Map.of("data", TEST_DATA, "operation", "verify");

        TestIo.input("signature", "missing");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void verify_missingData_shouldThrow() {
        RsaInfraPort port = port();
        Map<String, Object> config = Map.of("publicKey", "dummy", "encoding", "base64");
        Map<String, Object> input = Map.of("signature", "sig", "operation", "verify");

        TestIo.input("data", "missing");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void getCode_andGetName_shouldReturnExpected() {
        RsaInfraPort port = port();
        assertEquals("crypto.rsa", port.getCode());
        assertEquals("RSA 非对称加密/签名", port.getName());
    }
}
