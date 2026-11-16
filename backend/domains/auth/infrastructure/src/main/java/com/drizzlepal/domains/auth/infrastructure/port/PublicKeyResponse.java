package com.drizzlepal.domains.auth.infrastructure.port;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 公钥响应。
 * 包含 RSA 公钥的 Base64 编码 (SPKI 格式) 及相关元数据。
 */
public class PublicKeyResponse {

    /**
     * 公钥 Base64 编码字符串 (SPKI 格式)。
     */
    @JsonProperty("publicKey")
    private String publicKey;

    /**
     * 算法标识。
     */
    @JsonProperty("algorithm")
    private String algorithm = "RSA-OAEP-256";

    /**
     * 密钥格式。
     */
    @JsonProperty("keyFormat")
    private String keyFormat = "SPKI";

    /**
     * 默认构造函数。
     */
    public PublicKeyResponse() {}

    /**
     * 构造函数。
     *
     * @param publicKey 公钥 Base64 字符串
     */
    public PublicKeyResponse(String publicKey) {
        this.publicKey = publicKey;
    }

    /**
     * 获取公钥。
     *
     * @return 公钥 Base64 字符串
     */
    public String getPublicKey() {
        return publicKey;
    }

    /**
     * 设置公钥。
     *
     * @param publicKey 公钥 Base64 字符串
     */
    public void setPublicKey(String publicKey) {
        this.publicKey = publicKey;
    }

    /**
     * 获取算法标识。
     *
     * @return 算法名称
     */
    public String getAlgorithm() {
        return algorithm;
    }

    /**
     * 设置算法标识。
     *
     * @param algorithm 算法名称
     */
    public void setAlgorithm(String algorithm) {
        this.algorithm = algorithm;
    }

    /**
     * 获取密钥格式。
     *
     * @return 密钥格式
     */
    public String getKeyFormat() {
        return keyFormat;
    }

    /**
     * 设置密钥格式。
     *
     * @param keyFormat 密钥格式
     */
    public void setKeyFormat(String keyFormat) {
        this.keyFormat = keyFormat;
    }
}