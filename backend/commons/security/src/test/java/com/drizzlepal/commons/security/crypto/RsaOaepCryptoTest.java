package com.drizzlepal.commons.security.crypto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(SpringExtension.class)
@SpringBootTest(classes = RsaOaepCrypto.class)
class RsaOaepCryptoTest {

    @Autowired
    private RsaOaepCrypto rsaOaepCrypto;

    @Test
    void testGenerateKeyPair() {
        KeyPair keyPair = rsaOaepCrypto.generateKeyPair(2048);
        assertNotNull(keyPair);
        assertNotNull(keyPair.getPublic());
        assertNotNull(keyPair.getPrivate());
        assertTrue(keyPair.getPublic() instanceof RSAPublicKey);
        assertTrue(keyPair.getPrivate() instanceof RSAPrivateKey);
    }

    @Test
    void testGenerateKeyPair3072() {
        KeyPair keyPair = rsaOaepCrypto.generateKeyPair(3072);
        assertNotNull(keyPair);
    }

    @Test
    void testEncryptDecrypt() {
        KeyPair keyPair = rsaOaepCrypto.generateKeyPair(2048);
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();

        String plaintext = "这是一个 CEK 测试密钥内容";
        byte[] plaintextBytes = plaintext.getBytes();

        String ciphertextBase64 = rsaOaepCrypto.encrypt(publicKey, plaintextBytes);
        assertNotNull(ciphertextBase64);
        assertTrue(ciphertextBase64.length() > 0);

        byte[] decrypted = rsaOaepCrypto.decrypt(privateKey, ciphertextBase64);
        assertArrayEquals(plaintextBytes, decrypted);
    }

    @Test
    void testPublicKeyBase64RoundTrip() {
        KeyPair keyPair = rsaOaepCrypto.generateKeyPair(2048);
        RSAPublicKey originalPublic = (RSAPublicKey) keyPair.getPublic();

        String spkiBase64 = rsaOaepCrypto.getPublicKeyBase64(originalPublic);
        assertNotNull(spkiBase64);

        RSAPublicKey restored = rsaOaepCrypto.restorePublicKey(spkiBase64);
        assertNotNull(restored);
        assertArrayEquals(originalPublic.getEncoded(), restored.getEncoded());
    }

    @Test
    void testPrivateKeyBase64RoundTrip() {
        KeyPair keyPair = rsaOaepCrypto.generateKeyPair(2048);
        RSAPrivateKey originalPrivate = (RSAPrivateKey) keyPair.getPrivate();

        String pkcs8Base64 = Base64.getEncoder().encodeToString(originalPrivate.getEncoded());
        assertNotNull(pkcs8Base64);

        RSAPrivateKey restored = rsaOaepCrypto.restorePrivateKey(pkcs8Base64);
        assertNotNull(restored);
        assertArrayEquals(originalPrivate.getEncoded(), restored.getEncoded());
    }

    @Test
    void testEncryptWithWrongKeyFails() {
        KeyPair keyPair1 = rsaOaepCrypto.generateKeyPair(2048);
        KeyPair keyPair2 = rsaOaepCrypto.generateKeyPair(2048);
        RSAPublicKey publicKey1 = (RSAPublicKey) keyPair1.getPublic();
        RSAPrivateKey privateKey2 = (RSAPrivateKey) keyPair2.getPrivate();

        String plaintext = "错误密钥测试";
        String ciphertextBase64 = rsaOaepCrypto.encrypt(publicKey1, plaintext.getBytes());

        assertThrows(RsaOaepCrypto.CryptoException.class, () -> {
            rsaOaepCrypto.decrypt(privateKey2, ciphertextBase64);
        });
    }

    @Test
    void testEmptyPlaintext() {
        KeyPair keyPair = rsaOaepCrypto.generateKeyPair(2048);
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();

        String ciphertextBase64 = rsaOaepCrypto.encrypt(publicKey, new byte[0]);
        byte[] decrypted = rsaOaepCrypto.decrypt(privateKey, ciphertextBase64);
        assertArrayEquals(new byte[0], decrypted);
    }

    @Test
    void testMaxPlaintextSize() {
        // RSA-2048 OAEP-SHA256 最大加密数据: 256 - 2*32 - 2 = 190 字节
        KeyPair keyPair = rsaOaepCrypto.generateKeyPair(2048);
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();

        // 190 字节正好是最大值
        byte[] maxPlaintext = new byte[190];
        for (int i = 0; i < 190; i++) {
            maxPlaintext[i] = (byte) (i % 256);
        }

        String ciphertextBase64 = rsaOaepCrypto.encrypt(publicKey, maxPlaintext);
        byte[] decrypted = rsaOaepCrypto.decrypt(privateKey, ciphertextBase64);
        assertArrayEquals(maxPlaintext, decrypted);
    }

    @Test
    void testTooLargePlaintextFails() {
        KeyPair keyPair = rsaOaepCrypto.generateKeyPair(2048);
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();

        // 191 字节超出最大值
        byte[] tooLarge = new byte[191];
        assertThrows(RsaOaepCrypto.CryptoException.class, () -> {
            rsaOaepCrypto.encrypt(publicKey, tooLarge);
        });
    }

    @Test
    void testMultipleEncryptionsProduceDifferentCiphertext() {
        KeyPair keyPair = rsaOaepCrypto.generateKeyPair(2048);
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        String plaintext = "重复加密测试";

        String ct1 = rsaOaepCrypto.encrypt(publicKey, plaintext.getBytes());
        String ct2 = rsaOaepCrypto.encrypt(publicKey, plaintext.getBytes());

        // OAEP 包含随机因子，每次加密结果应不同
        assertNotEquals(ct1, ct2);
    }
}