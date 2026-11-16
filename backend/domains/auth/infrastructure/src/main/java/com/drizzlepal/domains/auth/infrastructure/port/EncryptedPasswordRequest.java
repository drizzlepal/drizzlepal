package com.drizzlepal.domains.auth.infrastructure.port;

/**
 * 加密密码请求载荷。
 * 用于前端将密码通过 RSA-OAEP + AES-GCM 加密后传输给后端。
 */
public class EncryptedPasswordRequest {

    /**
     * RSA-OAEP 加密的 CEK (Content Encryption Key)，AES-256 密钥，Base64 编码。
     */
    public String encryptedKey;

    /**
     * AES-GCM 初始化向量，12 字节，Base64 编码。
     */
    public String iv;

    /**
     * AES-GCM 加密后的密文，Base64 编码。
     */
    public String ciphertext;

    /**
     * GCM 认证标签，Base64 编码。
     */
    public String tag;
}