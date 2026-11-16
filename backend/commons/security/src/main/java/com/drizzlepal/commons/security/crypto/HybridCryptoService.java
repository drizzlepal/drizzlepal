package com.drizzlepal.commons.security.crypto;

/**
 * 混合加密服务接口：RSA-OAEP + AES-GCM。
 * 用于应用层密码加密传输，防止明文泄露。
 */
public interface HybridCryptoService {

    /**
     * 获取公钥 Base64 (SPKI 格式)。
     */
    String getPublicKeyBase64();

    /**
     * 解密前端加密的密码载荷。
     *
     * @param encryptedKey   RSA-OAEP 加密的 CEK (Base64)
     * @param iv             AES-GCM IV, 12 字节 (Base64)
     * @param ciphertext     密文 (Base64)
     * @param tag            GCM 认证标签 (Base64)
     * @return 明文密码
     */
    String decryptPassword(String encryptedKey, String iv, String ciphertext, String tag);

    /**
     * 加密密码（仅用于测试，生产环境由前端完成）。
     */
    EncryptedPayload encryptPassword(String password);
}