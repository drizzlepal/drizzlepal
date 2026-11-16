package com.drizzlepal.commons.security.crypto;

/**
 * AES-GCM 分离结果：密文和认证标签。
 */
public class SplitResult {

    /**
     * 密文。
     */
    private final byte[] ciphertext;

    /**
     * 认证标签。
     */
    private final byte[] tag;

    /**
     * 构造分离结果。
     *
     * @param ciphertext 密文
     * @param tag        认证标签
     */
    public SplitResult(byte[] ciphertext, byte[] tag) {
        this.ciphertext = ciphertext;
        this.tag = tag;
    }

    /**
     * 获取密文。
     *
     * @return 密文
     */
    public byte[] ciphertext() {
        return ciphertext;
    }

    /**
     * 获取认证标签。
     *
     * @return 认证标签
     */
    public byte[] tag() {
        return tag;
    }
}