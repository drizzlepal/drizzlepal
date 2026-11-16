package com.drizzlepal.commons.security.crypto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(SpringExtension.class)
@SpringBootTest(classes = HybridCryptoServiceImpl.class)
class HybridCryptoServiceImplTest {

    @Autowired
    private HybridCryptoService hybridCryptoService;

    @Test
    void testGetPublicKeyBase64() {
        String publicKeyBase64 = hybridCryptoService.getPublicKeyBase64();
        assertNotNull(publicKeyBase64);
        assertTrue(publicKeyBase64.length() > 100); // SPKI 编码至少几百字符
    }

    @Test
    void testEncryptDecryptPassword() {
        String password = "TestPassword123!@#中文";
        EncryptedPayload payload = hybridCryptoService.encryptPassword(password);

        assertNotNull(payload.encryptedKey());
        assertNotNull(payload.iv());
        assertNotNull(payload.ciphertext());
        assertNotNull(payload.tag());

        String decrypted = hybridCryptoService.decryptPassword(
                payload.encryptedKey(), payload.iv(), payload.ciphertext(), payload.tag());
        assertEquals(password, decrypted);
    }

    @Test
    void testDecryptWithCorrectPayload() {
        // 使用 encryptPassword 生成载荷，再解密
        String password = "另一个测试密码 456";
        EncryptedPayload payload = hybridCryptoService.encryptPassword(password);

        String decrypted = hybridCryptoService.decryptPassword(
                payload.encryptedKey(), payload.iv(), payload.ciphertext(), payload.tag());
        assertEquals(password, decrypted);
    }

    @Test
    void testDecryptWithWrongEncryptedKeyFails() {
        String password = "密码";
        EncryptedPayload payload = hybridCryptoService.encryptPassword(password);

        // 篡改 encryptedKey
        String wrongEncryptedKey = payload.encryptedKey() + "X";
        assertThrows(HybridCryptoServiceImpl.CryptoException.class, () -> {
            hybridCryptoService.decryptPassword(wrongEncryptedKey, payload.iv(), payload.ciphertext(), payload.tag());
        });
    }

    @Test
    void testDecryptWithWrongIvFails() {
        String password = "密码";
        EncryptedPayload payload = hybridCryptoService.encryptPassword(password);

        // 篡改 IV
        String wrongIv = payload.iv() + "X";
        assertThrows(HybridCryptoServiceImpl.CryptoException.class, () -> {
            hybridCryptoService.decryptPassword(payload.encryptedKey(), wrongIv, payload.ciphertext(), payload.tag());
        });
    }

    @Test
    void testDecryptWithWrongCiphertextFails() {
        String password = "密码";
        EncryptedPayload payload = hybridCryptoService.encryptPassword(password);

        // 篡改 ciphertext
        String wrongCiphertext = payload.ciphertext() + "X";
        assertThrows(HybridCryptoServiceImpl.CryptoException.class, () -> {
            hybridCryptoService.decryptPassword(payload.encryptedKey(), payload.iv(), wrongCiphertext, payload.tag());
        });
    }

    @Test
    void testDecryptWithWrongTagFails() {
        String password = "密码";
        EncryptedPayload payload = hybridCryptoService.encryptPassword(password);

        // 篡改 tag
        String wrongTag = payload.tag() + "X";
        assertThrows(HybridCryptoServiceImpl.CryptoException.class, () -> {
            hybridCryptoService.decryptPassword(payload.encryptedKey(), payload.iv(), payload.ciphertext(), wrongTag);
        });
    }

    @Test
    void testEmptyPassword() {
        String password = "";
        EncryptedPayload payload = hybridCryptoService.encryptPassword(password);

        String decrypted = hybridCryptoService.decryptPassword(
                payload.encryptedKey(), payload.iv(), payload.ciphertext(), payload.tag());
        assertEquals(password, decrypted);
    }

    @Test
    void testLongPassword() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            sb.append("长密码测试 ").append(i).append(" ");
        }
        String password = sb.toString();

        EncryptedPayload payload = hybridCryptoService.encryptPassword(password);

        String decrypted = hybridCryptoService.decryptPassword(
                payload.encryptedKey(), payload.iv(), payload.ciphertext(), payload.tag());
        assertEquals(password, decrypted);
    }

    @Test
    void testSpecialCharactersPassword() {
        String password = "!@#$%^&*()_+-=[]{}|;':\",./<>?`~ 中文测试 \n\t\r";
        EncryptedPayload payload = hybridCryptoService.encryptPassword(password);

        String decrypted = hybridCryptoService.decryptPassword(
                payload.encryptedKey(), payload.iv(), payload.ciphertext(), payload.tag());
        assertEquals(password, decrypted);
    }

    @Test
    void testMultipleEncryptionsDifferentPayloads() {
        String password = "相同密码多次加密";

        EncryptedPayload payload1 = hybridCryptoService.encryptPassword(password);
        EncryptedPayload payload2 = hybridCryptoService.encryptPassword(password);

        // 每次加密生成的 CEK 和 IV 都不同，因此载荷应不同
        assertNotEquals(payload1.encryptedKey(), payload2.encryptedKey());
        assertNotEquals(payload1.iv(), payload2.iv());
        assertNotEquals(payload1.ciphertext(), payload2.ciphertext());
        assertNotEquals(payload1.tag(), payload2.tag());

        // 但都能正确解密
        String decrypted1 = hybridCryptoService.decryptPassword(
                payload1.encryptedKey(), payload1.iv(), payload1.ciphertext(), payload1.tag());
        String decrypted2 = hybridCryptoService.decryptPassword(
                payload2.encryptedKey(), payload2.iv(), payload2.ciphertext(), payload2.tag());

        assertEquals(password, decrypted1);
        assertEquals(password, decrypted2);
    }
}