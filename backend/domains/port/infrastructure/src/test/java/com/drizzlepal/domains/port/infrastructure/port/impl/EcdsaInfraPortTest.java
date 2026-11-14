package com.drizzlepal.domains.port.infrastructure.port.impl;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;
import com.drizzlepal.domains.port.infrastructure.port.EcdsaInfraPort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link EcdsaInfraPort} 单元测试：ECDSA 签名/验签、密钥对生成。 */
class EcdsaInfraPortTest {

    private static final String TEST_DATA = "ECDSA signing test data";

    private EcdsaInfraPort port() {
        return new EcdsaInfraPort();
    }

    @Test
    void generateKeyPair_thenSignVerifyRoundtrip_shouldBeValid() throws Exception {
        EcdsaInfraPort port = port();
        Map<String, Object> genConfig = Map.of("encoding", "base64");
        Map<String, Object> keys = port.execute(Map.of("operation", "generateKeyPair"), genConfig);
        String publicKey = (String) keys.get("publicKey");
        String privateKey = (String) keys.get("privateKey");

        TestIo.input("data", TEST_DATA);
        Map<String, Object> signConfig = Map.of("privateKey", privateKey, "encoding", "base64");
        Map<String, Object> signed = port.execute(Map.of("data", TEST_DATA, "operation", "sign"), signConfig);
        String signature = (String) signed.get("data");

        TestIo.output("signature", signature);
        assertNotNull(signature);

        Map<String, Object> verifyConfig = Map.of("publicKey", publicKey, "encoding", "base64");
        Map<String, Object> verified = port
                .execute(Map.of("data", TEST_DATA, "signature", signature, "operation", "verify"), verifyConfig);
        TestIo.output("valid", verified.get("valid"));

        assertTrue((Boolean) verified.get("valid"));
    }

    @Test
    void verify_withTamperedData_shouldBeInvalid() throws Exception {
        EcdsaInfraPort port = port();
        Map<String, Object> genConfig = Map.of("encoding", "base64");
        Map<String, Object> keys = port.execute(Map.of("operation", "generateKeyPair"), genConfig);
        String publicKey = (String) keys.get("publicKey");
        String privateKey = (String) keys.get("privateKey");

        Map<String, Object> signConfig = Map.of("privateKey", privateKey, "encoding", "base64");
        Map<String, Object> signed = port.execute(Map.of("data", TEST_DATA, "operation", "sign"), signConfig);
        String signature = (String) signed.get("data");

        Map<String, Object> verifyConfig = Map.of("publicKey", publicKey, "encoding", "base64");
        Map<String, Object> verified = port
                .execute(Map.of("data", "tampered data", "signature", signature, "operation", "verify"), verifyConfig);

        TestIo.output("valid", verified.get("valid"));
        assertFalse((Boolean) verified.get("valid"));
    }

    @Test
    void sign_missingPrivateKey_shouldThrow() {
        EcdsaInfraPort port = port();
        Map<String, Object> config = Map.of("encoding", "base64");
        Map<String, Object> input = Map.of("data", TEST_DATA, "operation", "sign");

        TestIo.input("privateKey", "missing");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void verify_missingPublicKey_shouldThrow() {
        EcdsaInfraPort port = port();
        Map<String, Object> config = Map.of("encoding", "base64");
        Map<String, Object> input = Map.of("data", TEST_DATA, "signature", "someSig", "operation", "verify");

        TestIo.input("publicKey", "missing");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void sign_missingData_shouldThrow() {
        EcdsaInfraPort port = port();
        Map<String, Object> config = Map.of("encoding", "base64");
        Map<String, Object> input = Map.of("operation", "sign");

        TestIo.input("data", "missing");
        assertThrows(PortExecutionExceptionDomainException.class, () -> port.execute(input, config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void invalidCurve_shouldThrow() {
        EcdsaInfraPort port = port();
        Map<String, Object> config = Map.of("curve", "invalid-curve", "encoding", "base64");

        TestIo.input("curve", "invalid-curve");
        assertThrows(PortExecutionExceptionDomainException.class,
                () -> port.execute(Map.of("operation", "generateKeyPair"), config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void invalidOperation_shouldThrow() {
        EcdsaInfraPort port = port();
        Map<String, Object> config = Map.of("encoding", "base64");

        TestIo.input("operation", "invalid");
        assertThrows(PortExecutionExceptionDomainException.class,
                () -> port.execute(Map.of("operation", "invalid"), config));
        TestIo.output("result", "PortExecutionExceptionDomainException");
    }

    @Test
    void getCode_andGetName_shouldReturnExpected() {
        EcdsaInfraPort port = port();

        TestIo.input("port", "EcdsaInfraPort");
        TestIo.output("code", port.getCode());
        TestIo.output("name", port.getName());

        assertEquals("crypto.ecdsa", port.getCode());
        assertEquals("ECDSA 椭圆曲线签名", port.getName());
        assertTrue(port.getConfigSchema().contains("curve"));
    }
}
