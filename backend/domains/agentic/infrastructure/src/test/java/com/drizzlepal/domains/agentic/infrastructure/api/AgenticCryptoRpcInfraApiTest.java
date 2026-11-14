package com.drizzlepal.domains.agentic.infrastructure.api;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.agentic.api.command.DecryptSecretRpcApiCommand;
import com.drizzlepal.domains.agentic.api.command.EncryptSecretRpcApiCommand;
import com.drizzlepal.domains.agentic.api.result.CryptoRpcApiResult;
import com.drizzlepal.domains.agentic.infrastructure.exception.AgenticCryptoOperationInfraException;
import com.drizzlepal.domains.agentic.infrastructure.exception.AgenticEncryptionKeyMissingInfraException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 跨域加解密门面实现测试。 */
class AgenticCryptoRpcInfraApiTest {

    private static final String VALID_KEY = "0123456789abcdef0123456789abcdef";

    @Test
    void encryptAndDecrypt_shouldRoundtrip() {
        AgenticCryptoRpcInfraApi api = new AgenticCryptoRpcInfraApi(VALID_KEY);

        TestIo.input("plaintext", "hello-world");
        TestIo.input("keyLength", VALID_KEY.length());

        CryptoRpcApiResult encrypted = api.encrypt(new EncryptSecretRpcApiCommand("hello-world"));
        CryptoRpcApiResult decrypted = api.decrypt(new DecryptSecretRpcApiCommand(encrypted.getValue()));

        TestIo.output("encryptedLength", encrypted.getValue().length());
        TestIo.output("decrypted", decrypted.getValue());

        assertNotNull(encrypted.getValue());
        assertEquals("hello-world", decrypted.getValue());
    }

    @Test
    void encrypt_withValidKey_shouldReturnBase64Ciphertext() {
        AgenticCryptoRpcInfraApi api = new AgenticCryptoRpcInfraApi(VALID_KEY);

        TestIo.input("plaintext", "test-encrypt");
        CryptoRpcApiResult result = api.encrypt(new EncryptSecretRpcApiCommand("test-encrypt"));

        TestIo.output("ciphertext", result.getValue());

        assertNotNull(result.getValue());
        assertEquals("test-encrypt", api.decrypt(new DecryptSecretRpcApiCommand(result.getValue())).getValue());
    }

    @Test
    void decrypt_withInvalidCiphertext_shouldThrowCryptoOperationException() {
        AgenticCryptoRpcInfraApi api = new AgenticCryptoRpcInfraApi(VALID_KEY);

        TestIo.input("invalidCiphertext", "not-base64!!!");

        AgenticCryptoOperationInfraException ex = assertThrows(AgenticCryptoOperationInfraException.class,
                () -> api.decrypt(new DecryptSecretRpcApiCommand("not-base64!!!")));

        TestIo.output("exceptionMessage", ex.getMessage());
        assertNotNull(ex.getMessage());
    }

    @Test
    void encrypt_withMissingKey_shouldThrowCryptoOperationException() {
        AgenticCryptoRpcInfraApi api = new AgenticCryptoRpcInfraApi("");

        TestIo.input("key", "");

        AgenticCryptoOperationInfraException ex = assertThrows(AgenticCryptoOperationInfraException.class,
                () -> api.encrypt(new EncryptSecretRpcApiCommand("any")));

        TestIo.output("exceptionMessage", ex.getMessage());
        assertNotNull(ex.getMessage());
        assertNotNull(ex.getCause());
    }

    @Test
    void encryptTwice_sameKey_shouldReuseDerivedKey() {
        AgenticCryptoRpcInfraApi api = new AgenticCryptoRpcInfraApi(VALID_KEY);

        TestIo.input("plaintext1", "first");
        TestIo.input("plaintext2", "second");

        CryptoRpcApiResult r1 = api.encrypt(new EncryptSecretRpcApiCommand("first"));
        CryptoRpcApiResult r2 = api.encrypt(new EncryptSecretRpcApiCommand("second"));

        TestIo.output("ciphertext1", r1.getValue());
        TestIo.output("ciphertext2", r2.getValue());

        assertNotNull(r1.getValue());
        assertNotNull(r2.getValue());
        assertEquals("first", api.decrypt(new DecryptSecretRpcApiCommand(r1.getValue())).getValue());
        assertEquals("second", api.decrypt(new DecryptSecretRpcApiCommand(r2.getValue())).getValue());
    }

    @Test
    void constructor_withValidKey_shouldNotThrow() {
        TestIo.input("key", VALID_KEY);

        AgenticCryptoRpcInfraApi api = assertDoesNotThrow(() -> new AgenticCryptoRpcInfraApi(VALID_KEY));

        TestIo.output("apiNotNull", api != null);
        assertNotNull(api);
    }
}
