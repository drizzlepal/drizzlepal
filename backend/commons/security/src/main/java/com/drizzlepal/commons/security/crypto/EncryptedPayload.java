package com.drizzlepal.commons.security.crypto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 加密载荷记录：RSA-OAEP 加密的 CEK + AES-GCM 加密的密码载荷。
 */
public class EncryptedPayload {

    /**
     * RSA-OAEP 加密的 CEK (Base64)。
     */
    private final String encryptedKey;

    /**
     * AES-GCM IV, 12 字节 (Base64)。
     */
    private final String iv;

    /**
     * 密文 (Base64)。
     */
    private final String ciphertext;

    /**
     * GCM 认证标签 (Base64)。
     */
    private final String tag;

    /**
     * 构造加密载荷。
     *
     * @param encryptedKey RSA-OAEP 加密的 CEK (Base64)
     * @param iv           AES-GCM IV, 12 字节 (Base64)
     * @param ciphertext   密文 (Base64)
     * @param tag          GCM 认证标签 (Base64)
     */
    @JsonCreator
    public EncryptedPayload(
            @JsonProperty("encryptedKey") String encryptedKey,
            @JsonProperty("iv") String iv,
            @JsonProperty("ciphertext") String ciphertext,
            @JsonProperty("tag") String tag) {
        this.encryptedKey = encryptedKey;
        this.iv = iv;
        this.ciphertext = ciphertext;
        this.tag = tag;
    }

    /**
     * 获取加密的 CEK。
     *
     * @return 加密的 CEK (Base64)
     */
    @JsonProperty("encryptedKey")
    public String encryptedKey() {
        return encryptedKey;
    }

    /**
     * 获取 IV。
     *
     * @return IV (Base64)
     */
    @JsonProperty("iv")
    public String iv() {
        return iv;
    }

    /**
     * 获取密文。
     *
     * @return 密文 (Base64)
     */
    @JsonProperty("ciphertext")
    public String ciphertext() {
        return ciphertext;
    }

    /**
     * 获取认证标签。
     *
     * @return 认证标签 (Base64)
     */
    @JsonProperty("tag")
    public String tag() {
        return tag;
    }
}