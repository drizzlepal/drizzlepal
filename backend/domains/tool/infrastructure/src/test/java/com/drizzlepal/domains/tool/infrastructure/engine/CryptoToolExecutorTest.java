package com.drizzlepal.domains.tool.infrastructure.engine;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;
import com.drizzlepal.domains.tool.infrastructure.port.AesToolExecutorAppInfraPort;
import com.drizzlepal.domains.tool.infrastructure.port.DesToolExecutorAppInfraPort;
import com.drizzlepal.domains.tool.infrastructure.port.RsaToolExecutorAppInfraPort;

/**
 * 对称/非对称加解密执行器测试：覆盖模式（CBC/GCM/ECB）、填充（PKCS5/NoPadding/PKCS1/OAEP）、 自定义 IV
 * 与密钥/IV 生成参数的往返语义。
 */
class CryptoToolExecutorAppPortTest {

    private final AesToolExecutorAppInfraPort aes = new AesToolExecutorAppInfraPort();

    private final DesToolExecutorAppInfraPort des = new DesToolExecutorAppInfraPort();

    private final RsaToolExecutorAppInfraPort rsa = new RsaToolExecutorAppInfraPort();

    private Map<String, Object> params(Object... kv) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            map.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return map;
    }

    private String roundtrip(ToolExecutorAppPort executor, Map<String, Object> encryptParams, String key) {
        Map<String, Object> encrypted = executor.execute(encryptParams);
        String ciphertext = String.valueOf(encrypted.get("result"));
        Map<String, Object> decryptParams = params("action", "decrypt", "text", ciphertext, "key", key);
        if (encryptParams.containsKey("mode")) {
            decryptParams.put("mode", encryptParams.get("mode"));
        }
        if (encryptParams.containsKey("padding")) {
            decryptParams.put("padding", encryptParams.get("padding"));
        }
        return String.valueOf(executor.execute(decryptParams).get("result"));
    }

    @Test
    void aesCbcRoundtrip_withDefaultPadding() {
        Map<String, Object> encrypt = params("action", "encrypt", "text", "你好 Drizzlepal", "key", "secret-key-0123");
        TestIo.input("params", encrypt);
        String decrypted = roundtrip(aes, encrypt, "secret-key-0123");
        TestIo.output("decrypted", decrypted);
        Assertions.assertEquals("你好 Drizzlepal", decrypted);
    }

    @Test
    void aesCbcNoPadding_requiresBlockAlignedPlaintext() {
        Map<String, Object> encrypt = params("action", "encrypt", "text", "0123456789abcdef", "key", "secret-key-0123",
                "padding", "NoPadding");
        TestIo.input("params", encrypt);
        String decrypted = roundtrip(aes, encrypt, "secret-key-0123");
        TestIo.output("decrypted", decrypted);
        Assertions.assertEquals("0123456789abcdef", decrypted);
    }

    @Test
    void aesCbcCustomIv_producesDeterministicCiphertext() {
        String iv = "00112233445566778899aabbccddeeff";
        Map<String, Object> encrypt = params("action", "encrypt", "text", "deterministic", "key", "secret-key-0123",
                "iv", iv);
        TestIo.input("iv", iv);
        Map<String, Object> first = aes.execute(encrypt);
        Map<String, Object> second = aes.execute(encrypt);
        TestIo.output("iv", first.get("iv"));
        Assertions.assertEquals(iv, first.get("iv"));
        Assertions.assertEquals(first.get("result"), second.get("result"));
    }

    @Test
    void aesGcmRoundtrip_withCustomIv() {
        String iv = "00112233445566778899aabb";
        Map<String, Object> encrypt = params("action", "encrypt", "text", "gcm-text", "key", "secret-key-0123", "mode",
                "GCM", "iv", iv);
        TestIo.input("params", encrypt);
        String decrypted = roundtrip(aes, encrypt, "secret-key-0123");
        TestIo.output("decrypted", decrypted);
        Assertions.assertEquals("gcm-text", decrypted);
    }

    @Test
    void aesEcbRoundtrip_hasNoIvField() {
        Map<String, Object> encrypt = params("action", "encrypt", "text", "ecb-text", "key", "secret-key-0123", "mode",
                "ECB");
        TestIo.input("params", encrypt);
        Map<String, Object> encrypted = aes.execute(encrypt);
        TestIo.output("encrypted", encrypted.get("result"));
        Assertions.assertNull(encrypted.get("iv"));
        String decrypted = roundtrip(aes, encrypt, "secret-key-0123");
        Assertions.assertEquals("ecb-text", decrypted);
    }

    @Test
    void desCbcAndEcbRoundtrip() {
        Map<String, Object> cbc = params("action", "encrypt", "text", "des-text", "key", "des-key12");
        TestIo.input("params", cbc);
        Assertions.assertEquals("des-text", roundtrip(des, cbc, "des-key12"));
        Map<String, Object> ecb = params("action", "encrypt", "text", "des-text", "key", "des-key12", "mode", "ECB");
        TestIo.output("ecbRoundtrip", roundtrip(des, ecb, "des-key12"));
        Assertions.assertEquals("des-text", roundtrip(des, ecb, "des-key12"));
    }

    @Test
    void invalidMode_isRejected() {
        Map<String, Object> encrypt = params("action", "encrypt", "text", "x", "key", "secret-key-0123", "mode", "CFB");
        TestIo.input("mode", "CFB");
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(ToolExecutionExceptionDomainException.class,
                () -> aes.execute(encrypt));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("mode"));
    }

    @Test
    void invalidIvLength_isRejected() {
        Map<String, Object> encrypt = params("action", "encrypt", "text", "x", "key", "secret-key-0123", "iv", "0011");
        TestIo.input("iv", "0011");
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(ToolExecutionExceptionDomainException.class,
                () -> aes.execute(encrypt));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("16 字节十六进制"));
    }

    @Test
    void rsaPkcs1AndOaepRoundtrip() {
        Map<String, Object> keygen = params("action", "keygen", "keySize", 1024);
        TestIo.input("keySize", 1024);
        Map<String, Object> keys = rsa.execute(keygen);
        TestIo.output("publicKeyPresent", keys.containsKey("publicKey"));
        String publicKey = String.valueOf(keys.get("publicKey"));
        String privateKey = String.valueOf(keys.get("privateKey"));
        for (String padding : new String[]{ "PKCS1", "OAEP" }) {
            Map<String, Object> encrypt = params("action", "encrypt", "text", "rsa-" + padding, "publicKey", publicKey,
                    "padding", padding);
            String ciphertext = String.valueOf(rsa.execute(encrypt).get("result"));
            Map<String, Object> decrypt = params("action", "decrypt", "text", ciphertext, "privateKey", privateKey,
                    "padding", padding);
            Assertions.assertEquals("rsa-" + padding, rsa.execute(decrypt).get("result"));
        }
    }

}
