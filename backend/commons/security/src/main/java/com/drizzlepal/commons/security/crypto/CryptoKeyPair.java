package com.drizzlepal.commons.security.crypto;

import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

/**
 * 加密密钥对持有者。
 */
public class CryptoKeyPair {

    /**
     * RSA 公钥。
     */
    private final RSAPublicKey publicKey;

    /**
     * RSA 私钥。
     */
    private final RSAPrivateKey privateKey;

    /**
     * 构造密钥对持有者。
     *
     * @param keyPair RSA 密钥对
     */
    public CryptoKeyPair(KeyPair keyPair) {
        this.publicKey = (RSAPublicKey) keyPair.getPublic();
        this.privateKey = (RSAPrivateKey) keyPair.getPrivate();
    }

    /**
     * 获取公钥。
     *
     * @return RSA 公钥
     */
    public RSAPublicKey getPublicKey() {
        return publicKey;
    }

    /**
     * 获取私钥。
     *
     * @return RSA 私钥
     */
    public RSAPrivateKey getPrivateKey() {
        return privateKey;
    }

    /**
     * 获取公钥 SPKI 格式 Base64 编码。
     *
     * @return 公钥 Base64 字符串
     */
    public String getPublicKeyBase64() {
        return java.util.Base64.getEncoder().encodeToString(publicKey.getEncoded());
    }
}