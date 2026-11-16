package com.drizzlepal.commons.security.crypto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(SpringExtension.class)
@SpringBootTest(classes = AesGcmCrypto.class)
class AesGcmCryptoTest {

    @Autowired
    private AesGcmCrypto aesGcmCrypto;

    @Test
    void testGenerateKey() {
        SecretKey key = aesGcmCrypto.generateKey();
        assertNotNull(key);
        assertEquals("AES", key.getAlgorithm());
        assertEquals(256, key.getEncoded().length * 8);
    }

    @Test
    void testEncryptDecrypt() {
        SecretKey key = aesGcmCrypto.generateKey();
        byte[] iv = aesGcmCrypto.generateIv();
        String plaintext = "测试明文内容 Hello World! 🎉";

        String ciphertextWithTag = aesGcmCrypto.encrypt(key, iv, plaintext, null);
        assertNotNull(ciphertextWithTag);
        assertTrue(ciphertextWithTag.length() > 0);

        String decrypted = aesGcmCrypto.decrypt(key, iv, ciphertextWithTag, null);
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testEncryptDecryptWithAad() {
        SecretKey key = aesGcmCrypto.generateKey();
        byte[] iv = aesGcmCrypto.generateIv();
        String plaintext = "带 AAD 的加密测试";
        byte[] aad = "additional-auth-data".getBytes(StandardCharsets.UTF_8);

        String ciphertextWithTag = aesGcmCrypto.encrypt(key, iv, plaintext, aad);
        String decrypted = aesGcmCrypto.decrypt(key, iv, ciphertextWithTag, aad);
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testDifferentIvProducesDifferentCiphertext() {
        SecretKey key = aesGcmCrypto.generateKey();
        String plaintext = "相同明文";
        byte[] iv1 = aesGcmCrypto.generateIv();
        byte[] iv2 = aesGcmCrypto.generateIv();

        String ct1 = aesGcmCrypto.encrypt(key, iv1, plaintext, null);
        String ct2 = aesGcmCrypto.encrypt(key, iv2, plaintext, null);

        assertNotEquals(ct1, ct2, "相同明文使用不同 IV 应产生不同密文");
    }

    @Test
    void testSplitAndCombineCiphertextAndTag() {
        SecretKey key = aesGcmCrypto.generateKey();
        byte[] iv = aesGcmCrypto.generateIv();
        String plaintext = "分离测试";

        String ciphertextWithTag = aesGcmCrypto.encrypt(key, iv, plaintext, null);
        SplitResult split = aesGcmCrypto.splitCiphertextAndTag(ciphertextWithTag);
        assertNotNull(split.ciphertext());
        assertNotNull(split.tag());
        assertEquals(16, split.tag().length, "Tag 应为 16 字节");

        String recombined = aesGcmCrypto.combineCiphertextAndTag(split.ciphertext(), split.tag());
        assertEquals(ciphertextWithTag, recombined);

        String decrypted = aesGcmCrypto.decrypt(key, iv, recombined, null);
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testDecryptWithWrongKeyFails() {
        SecretKey key1 = aesGcmCrypto.generateKey();
        SecretKey key2 = aesGcmCrypto.generateKey();
        byte[] iv = aesGcmCrypto.generateIv();
        String plaintext = "错误密钥测试";

        String ciphertextWithTag = aesGcmCrypto.encrypt(key1, iv, plaintext, null);
        assertThrows(AesGcmCrypto.CryptoException.class, () -> {
            aesGcmCrypto.decrypt(key2, iv, ciphertextWithTag, null);
        });
    }

    @Test
    void testDecryptWithWrongIvFails() {
        SecretKey key = aesGcmCrypto.generateKey();
        byte[] iv1 = aesGcmCrypto.generateIv();
        byte[] iv2 = aesGcmCrypto.generateIv();
        String plaintext = "错误 IV 测试";

        String ciphertextWithTag = aesGcmCrypto.encrypt(key, iv1, plaintext, null);
        assertThrows(AesGcmCrypto.CryptoException.class, () -> {
            aesGcmCrypto.decrypt(key, iv2, ciphertextWithTag, null);
        });
    }

    @Test
    void testDecryptWithWrongAadFails() {
        SecretKey key = aesGcmCrypto.generateKey();
        byte[] iv = aesGcmCrypto.generateIv();
        String plaintext = "错误 AAD 测试";
        byte[] aad1 = "aad1".getBytes(StandardCharsets.UTF_8);
        byte[] aad2 = "aad2".getBytes(StandardCharsets.UTF_8);

        String ciphertextWithTag = aesGcmCrypto.encrypt(key, iv, plaintext, aad1);
        assertThrows(AesGcmCrypto.CryptoException.class, () -> {
            aesGcmCrypto.decrypt(key, iv, ciphertextWithTag, aad2);
        });
    }

    @Test
    void testEmptyPlaintext() {
        SecretKey key = aesGcmCrypto.generateKey();
        byte[] iv = aesGcmCrypto.generateIv();
        String plaintext = "";

        String ciphertextWithTag = aesGcmCrypto.encrypt(key, iv, plaintext, null);
        String decrypted = aesGcmCrypto.decrypt(key, iv, ciphertextWithTag, null);
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testLongPlaintext() {
        SecretKey key = aesGcmCrypto.generateKey();
        byte[] iv = aesGcmCrypto.generateIv();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10000; i++) {
            sb.append("长文本测试内容 ").append(i).append(" ");
        }
        String plaintext = sb.toString();

        String ciphertextWithTag = aesGcmCrypto.encrypt(key, iv, plaintext, null);
        String decrypted = aesGcmCrypto.decrypt(key, iv, ciphertextWithTag, null);
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testEncryptDecryptWithEmptyAad() {
        SecretKey key = aesGcmCrypto.generateKey();
        byte[] iv = aesGcmCrypto.generateIv();
        String plaintext = "空 AAD 测试";
        byte[] emptyAad = new byte[0];

        String ciphertextWithTag = aesGcmCrypto.encrypt(key, iv, plaintext, emptyAad);
        String decrypted = aesGcmCrypto.decrypt(key, iv, ciphertextWithTag, emptyAad);
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testSplitTooShortCiphertextFails() {
        String tooShort = java.util.Base64.getEncoder().encodeToString(new byte[8]);
        AesGcmCrypto.CryptoException ex = assertThrows(
                AesGcmCrypto.CryptoException.class,
                () -> aesGcmCrypto.splitCiphertextAndTag(tooShort));
        assertEquals("密文长度不足，无法分离 tag", ex.getMessage());
    }
}