package com.drizzlepal.commons.security.crypto;

import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-GCM 对称加密工具。
 * 提供密钥生成、加密、解密功能。
 */
@Component
public class AesGcmCrypto {

    /**
     * AES 密钥长度 (256 位)。
     */
    private static final int KEY_SIZE = 256;

    /**
     * IV 长度 (96 位，GCM 推荐)。
     */
    private static final int IV_SIZE = 12;

    /**
     * GCM 认证标签长度 (128 位 = 16 字节)。
     */
    private static final int TAG_SIZE = 16;

    /**
     * 安全随机数生成器。
     */
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * 生成 AES-256 密钥。
     *
     * @return AES 密钥
     */
    public SecretKey generateKey() {
        try {
            KeyGenerator kg = KeyGenerator.getInstance("AES");
            kg.init(KEY_SIZE, secureRandom);
            return kg.generateKey();
        } catch (Exception e) {
            throw new CryptoException("生成 AES 密钥失败", e);
        }
    }

    /**
     * 生成随机 IV。
     */
    public byte[] generateIv() {
        byte[] iv = new byte[IV_SIZE];
        secureRandom.nextBytes(iv);
        return iv;
    }

    /**
     * AES-GCM 加密。
     *
     * @param key       密钥
     * @param iv        初始化向量 (12 字节)
     * @param plaintext 明文
     * @param aad       附加认证数据 (可选)
     * @return 密文 || tag (Base64)
     */
    public String encrypt(SecretKey key, byte[] iv, String plaintext, byte[] aad) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec spec = new GCMParameterSpec(TAG_SIZE * 8, iv);
            cipher.init(Cipher.ENCRYPT_MODE, key, spec);
            if (aad != null && aad.length > 0) {
                cipher.updateAAD(aad);
            }
            byte[] ciphertextWithTag = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(ciphertextWithTag);
        } catch (Exception e) {
            throw new CryptoException("AES-GCM 加密失败", e);
        }
    }

    /**
     * AES-GCM 解密。
     *
     * @param key             密钥
     * @param iv              初始化向量 (12 字节)
     * @param ciphertextWithTag 密文 || tag (Base64)
     * @param aad             附加认证数据 (可选)
     * @return 明文
     */
    public String decrypt(SecretKey key, byte[] iv, String ciphertextWithTag, byte[] aad) {
        try {
            byte[] combined = Base64.getDecoder().decode(ciphertextWithTag);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec spec = new GCMParameterSpec(TAG_SIZE * 8, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);
            if (aad != null && aad.length > 0) {
                cipher.updateAAD(aad);
            }
            byte[] plaintext = cipher.doFinal(combined);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new CryptoException("AES-GCM 解密失败", e);
        }
    }

    /**
     * 分离密文和 tag。
     *
     * @param ciphertextWithTag 密文 || tag (Base64)
     * @return 分离后的密文和 tag
     */
    public SplitResult splitCiphertextAndTag(String ciphertextWithTag) {
        byte[] combined = Base64.getDecoder().decode(ciphertextWithTag);
        if (combined.length < TAG_SIZE) {
            throw new CryptoException("密文长度不足，无法分离 tag", null);
        }
        byte[] ciphertext = new byte[combined.length - TAG_SIZE];
        byte[] tag = new byte[TAG_SIZE];
        System.arraycopy(combined, 0, ciphertext, 0, ciphertext.length);
        System.arraycopy(combined, ciphertext.length, tag, 0, TAG_SIZE);
        return new SplitResult(ciphertext, tag);
    }

    /**
     * 组合密文和 tag。
     *
     * @param ciphertext 密文
     * @param tag        认证标签
     * @return 组合后的 Base64 字符串
     */
    public String combineCiphertextAndTag(byte[] ciphertext, byte[] tag) {
        byte[] combined = ByteBuffer.allocate(ciphertext.length + tag.length)
                .put(ciphertext)
                .put(tag)
                .array();
        return Base64.getEncoder().encodeToString(combined);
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