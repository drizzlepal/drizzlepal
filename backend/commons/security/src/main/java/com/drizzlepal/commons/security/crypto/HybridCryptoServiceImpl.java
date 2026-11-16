package com.drizzlepal.commons.security.crypto;

import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.nio.charset.StandardCharsets;

/**
 * 混合加密服务实现：RSA-OAEP-SHA1 + AES-256-GCM。
 * <p>
 * 使用 JDK 默认 RSA/ECB/OAEPWithSHA-1AndMGF1Padding (SHA-1 for both OAEP hash and MGF1)。
 * 前端 Web Crypto API 配置为 SHA-1 以匹配 JDK 默认行为。
 * </p>
 */
@Service
public class HybridCryptoServiceImpl implements HybridCryptoService {

    /**
     * 加密密钥对持有者。
     */
    private final CryptoKeyPair keyPair;

    /**
     * 构造混合加密服务。
     */
    public HybridCryptoServiceImpl() {
        // 生成或加载 RSA 密钥对（生产环境应从配置中心/密钥管理系统加载）
        this.keyPair = generateOrLoadKeyPair();
    }

    /**
     * 生成 RSA 2048 位密钥对。
     * 生产环境应替换为持久化存储的密钥加载逻辑。
     *
     * @return 密钥对持有者
     */
    private CryptoKeyPair generateOrLoadKeyPair() {
        try {
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
            kpg.initialize(2048);
            return new CryptoKeyPair(kpg.generateKeyPair());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate RSA key pair", e);
        }
    }

    @Override
    public String getPublicKeyBase64() {
        return keyPair.getPublicKeyBase64();
    }

    @Override
    public String decryptPassword(String encryptedKey, String iv, String ciphertext, String tag) {
        try {
            // 1. RSA-OAEP 解密 CEK (AES-256 密钥)
            // 使用 JDK 默认 RSA/ECB/OAEPWithSHA-1AndMGF1Padding (SHA-1 for both OAEP hash and MGF1)
            Cipher rsaCipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-1AndMGF1Padding");
            rsaCipher.init(Cipher.DECRYPT_MODE, keyPair.getPrivateKey());
            byte[] cekBytes = rsaCipher.doFinal(Base64.getDecoder().decode(encryptedKey));

            // 2. AES-GCM 解密载荷
            byte[] ivBytes = Base64.getDecoder().decode(iv);
            GCMParameterSpec spec = new GCMParameterSpec(128, ivBytes);

            Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
            aes.init(Cipher.DECRYPT_MODE, new SecretKeySpec(cekBytes, "AES"), spec);

            // 组合 ciphertext + tag (AES-GCM 需要 ciphertext || tag)
            byte[] ciphertextBytes = Base64.getDecoder().decode(ciphertext);
            byte[] tagBytes = Base64.getDecoder().decode(tag);
            byte[] combined = ByteBuffer.allocate(ciphertextBytes.length + tagBytes.length)
                    .put(ciphertextBytes)
                    .put(tagBytes)
                    .array();

            byte[] plaintext = aes.doFinal(combined);
            return new String(plaintext, StandardCharsets.UTF_8);

        } catch (Exception e) {
            throw new CryptoException("密码解密失败: " + e.getMessage(), e);
        }
    }

    @Override
    public EncryptedPayload encryptPassword(String password) {
        try {
            // 1. 生成 CEK (AES-256)
            KeyGenerator kg = KeyGenerator.getInstance("AES");
            kg.init(256);
            java.security.Key cek = kg.generateKey();

            // 2. RSA-OAEP 加密 CEK (使用公钥) - 使用 JDK 默认
            Cipher rsaCipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-1AndMGF1Padding");
            rsaCipher.init(Cipher.ENCRYPT_MODE, keyPair.getPublicKey());
            byte[] encryptedKeyBytes = rsaCipher.doFinal(cek.getEncoded());

            // 3. AES-GCM 加密密码
            byte[] iv = java.security.SecureRandom.getInstanceStrong().generateSeed(12);
            Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec gcmSpec = new GCMParameterSpec(128, iv);
            aes.init(Cipher.ENCRYPT_MODE, cek, gcmSpec);
            byte[] ciphertextWithTag = aes.doFinal(password.getBytes(StandardCharsets.UTF_8));

            // 分离 ciphertext 和 tag
            byte[] ciphertext = new byte[ciphertextWithTag.length - 16];
            byte[] tag = new byte[16];
            System.arraycopy(ciphertextWithTag, 0, ciphertext, 0, ciphertext.length);
            System.arraycopy(ciphertextWithTag, ciphertext.length, tag, 0, 16);

            return new EncryptedPayload(
                    Base64.getEncoder().encodeToString(encryptedKeyBytes),
                    Base64.getEncoder().encodeToString(iv),
                    Base64.getEncoder().encodeToString(ciphertext),
                    Base64.getEncoder().encodeToString(tag)
            );

        } catch (Exception e) {
            throw new CryptoException("密码加密失败: " + e.getMessage(), e);
        }
    }

    /**
     * 加密异常。
     */
    public static class CryptoException extends RuntimeException {
        /**
         * 构造加密异常。
         *
         * @param message 异常消息
         * @param cause   原因
         */
        public CryptoException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}